package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.ZipInputStream

/**
 * Parses real Excel (.xlsx) files natively using ZipInputStream + XmlPullParser,
 * as well as UTF-8 / BOM CSV and TSV files, with zip-bomb and row-limit protections.
 */
object ExcelImportUtil {
    private const val MAX_ZIP_ENTRIES = 60
    private const val MAX_XML_BYTES = 12 * 1024 * 1024 // 12 MB safety cap
    private const val MAX_ROWS = 2000

    fun parseSpreadsheetUri(context: Context, uri: Uri, displayName: String): Result<List<ParsedAccountRow>> {
        return readRawRowsFromUri(context, uri, displayName).map { mapRowsToAccounts(it) }
    }

    fun parseSalarySpreadsheetUri(context: Context, uri: Uri, displayName: String): Result<List<ParsedSalaryRow>> {
        return readRawRowsFromUri(context, uri, displayName).map { mapRowsToSalaries(it) }
    }

    private fun readRawRowsFromUri(context: Context, uri: Uri, displayName: String): Result<List<List<String>>> {
        return try {
            val lower = displayName.lowercase()
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val rawRows = if (lower.endsWith(".xlsx")) {
                    parseXlsxStream(stream)
                } else if (lower.endsWith(".csv") || lower.endsWith(".tsv") || lower.endsWith(".txt")) {
                    parseCsvStream(stream, if (lower.endsWith(".tsv")) '\t' else null)
                } else {
                    // Sniff ZIP magic header for .xlsx renamed files
                    val buffered = stream.buffered()
                    buffered.mark(4)
                    val header = ByteArray(4)
                    val read = buffered.read(header)
                    buffered.reset()
                    if (read >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()) {
                        parseXlsxStream(buffered)
                    } else {
                        parseCsvStream(buffered, null)
                    }
                }
                Result.success(rawRows)
            } ?: Result.failure(IllegalStateException("تعذر فتح الملف المحدد"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun parseCsvText(csvContent: String, forcedDelimiter: Char? = null): List<ParsedAccountRow> {
        val rows = parseCsvStream(csvContent.byteInputStream(Charsets.UTF_8), forcedDelimiter)
        return mapRowsToAccounts(rows)
    }

    private fun parseCsvStream(input: InputStream, forcedDelimiter: Char?): List<List<String>> {
        val reader = BufferedReader(InputStreamReader(input, Charsets.UTF_8))
        val lines = mutableListOf<String>()
        var line: String?
        var count = 0
        while (reader.readLine().also { line = it } != null && count < MAX_ROWS + 5) {
            val cleaned = if (count == 0) line!!.removePrefix("\uFEFF") else line!!
            if (cleaned.isNotBlank()) {
                lines.add(cleaned)
                count++
            }
        }
        if (lines.isEmpty()) return emptyList()
        val delimiter = forcedDelimiter ?: detectDelimiter(lines.first())
        return lines.map { splitCsvLine(it, delimiter) }
    }

    private fun detectDelimiter(firstLine: String): Char {
        val commas = firstLine.count { it == ',' }
        val semis = firstLine.count { it == ';' }
        val tabs = firstLine.count { it == '\t' }
        return when {
            tabs >= commas && tabs >= semis && tabs > 0 -> '\t'
            semis > commas -> ';'
            else -> ','
        }
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }

    internal fun parseXlsxStream(input: InputStream): List<List<String>> {
        val sharedStrings = mutableListOf<String>()
        var sheetXmlBytes: ByteArray? = null
        var entriesSeen = 0

        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entriesSeen++
                if (entriesSeen > MAX_ZIP_ENTRIES) {
                    throw IllegalArgumentException("ملف Excel يحتوي على عدد مفرط من الملفات الداخلية")
                }
                val entryName = entry.name.replace("\\", "/")
                when {
                    entryName == "xl/sharedStrings.xml" -> {
                        val bytes = readCappedBytes(zip, MAX_XML_BYTES)
                        sharedStrings.addAll(parseSharedStrings(bytes))
                    }
                    entryName == "xl/worksheets/sheet1.xml" -> {
                        sheetXmlBytes = readCappedBytes(zip, MAX_XML_BYTES)
                    }
                    sheetXmlBytes == null && entryName.startsWith("xl/worksheets/sheet") && entryName.endsWith(".xml") -> {
                        sheetXmlBytes = readCappedBytes(zip, MAX_XML_BYTES)
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val xml = sheetXmlBytes ?: throw IllegalArgumentException("تعذر العثور على ورقة بيانات داخل ملف Excel (.xlsx)")
        return parseWorksheetXml(xml, sharedStrings)
    }

    private fun readCappedBytes(input: InputStream, maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("حجم ورقة Excel يتجاوز الحد المسموح به للأمان")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val strings = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(xmlBytes.inputStream(), "UTF-8")

        var inSi = false
        var inText = false
        val current = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            inSi = true
                            current.clear()
                        }
                        "t" -> if (inSi) inText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inText) current.append(parser.text ?: "")
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> inText = false
                        "si" -> {
                            strings.add(current.toString())
                            inSi = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return strings
    }

    private fun parseWorksheetXml(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(xmlBytes.inputStream(), "UTF-8")

        var currentRow: MutableMap<Int, String>? = null
        var currentColIndex = -1
        var currentCellType = ""
        var inValue = false
        var inInlineText = false
        val cellBuffer = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && rows.size < MAX_ROWS + 5) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> currentRow = sortedMapOf()
                        "c" -> {
                            val cellRef = parser.getAttributeValue(null, "r") ?: ""
                            currentColIndex = columnIndexFromRef(cellRef, currentRow?.size ?: 0)
                            currentCellType = parser.getAttributeValue(null, "t") ?: ""
                            cellBuffer.clear()
                        }
                        "v" -> inValue = true
                        "t" -> if (currentCellType == "inlineStr") inInlineText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inValue || inInlineText) cellBuffer.append(parser.text ?: "")
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> inValue = false
                        "t" -> inInlineText = false
                        "c" -> {
                            val raw = cellBuffer.toString().trim()
                            val value = when (currentCellType) {
                                "s" -> raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: ""
                                else -> raw
                            }
                            if (currentColIndex >= 0) {
                                currentRow?.put(currentColIndex, value.trim())
                            }
                            cellBuffer.clear()
                        }
                        "row" -> {
                            val rowMap = currentRow
                            if (rowMap != null && rowMap.values.any { it.isNotBlank() }) {
                                val maxCol = rowMap.keys.maxOrNull() ?: 0
                                val list = MutableList(maxCol + 1) { idx -> rowMap[idx] ?: "" }
                                rows.add(list)
                            }
                            currentRow = null
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun columnIndexFromRef(ref: String, fallback: Int): Int {
        val letters = ref.takeWhile { it.isLetter() }.uppercase()
        if (letters.isEmpty()) return fallback
        var index = 0
        for (ch in letters) {
            index = index * 26 + (ch - 'A' + 1)
        }
        return (index - 1).coerceAtLeast(0)
    }

    private fun mapRowsToAccounts(rawRows: List<List<String>>): List<ParsedAccountRow> {
        if (rawRows.isEmpty()) return emptyList()
        val firstRow = rawRows.first().map { it.lowercase().trim() }
        val hasHeader = firstRow.any {
            it.contains("اسم") || it.contains("name") || it.contains("student") ||
                it.contains("login") || it.contains("user") || it.contains("رقم") ||
                it.contains("قسم") || it.contains("كلي") || it.contains("مستخدم") ||
                it.contains("كلمة") || it.contains("password") || it.contains("code")
        }

        val nameIdx: Int
        val codeIdx: Int
        val deptIdx: Int
        val roleIdx: Int
        val userIdx: Int
        val passIdx: Int
        val dataRows: List<List<String>>

        if (hasHeader) {
            nameIdx = findColumn(firstRow, listOf("الاسم", "اسم الطالب", "اسم الشخص", "fullname", "full_name", "name")) ?: 0
            codeIdx = findColumn(firstRow, listOf("الرقم", "رقم جامعي", "الرقم الجامعي", "الرقم الوظيفي", "id", "code", "student_id")) ?: -1
            deptIdx = findColumn(firstRow, listOf("القسم", "الكلية", "department", "college", "dept")) ?: -1
            roleIdx = findColumn(firstRow, listOf("الصفة", "الدور", "role", "type", "نوع")) ?: -1
            userIdx = findColumn(firstRow, listOf("المستخدم", "اسم المستخدم", "login", "username", "user")) ?: -1
            passIdx = findColumn(firstRow, listOf("المرور", "كلمة المرور", "باسورد", "password", "pass")) ?: -1
            dataRows = rawRows.drop(1)
        } else {
            // Default order without header: Name | Code | Department | Role | Login | Password
            nameIdx = 0
            codeIdx = 1
            deptIdx = 2
            roleIdx = 3
            userIdx = 4
            passIdx = 5
            dataRows = rawRows
        }

        val parsed = mutableListOf<ParsedAccountRow>()
        dataRows.take(MAX_ROWS).forEachIndexed { idx, cols ->
            val fullName = cols.getOrNull(nameIdx)?.trim().orEmpty()
            if (fullName.isBlank()) return@forEachIndexed
            val memberCode = if (codeIdx >= 0) cols.getOrNull(codeIdx)?.trim().orEmpty() else ""
            val dept = if (deptIdx >= 0) cols.getOrNull(deptIdx)?.trim().orEmpty() else ""
            val roleStr = if (roleIdx >= 0) cols.getOrNull(roleIdx)?.trim().orEmpty() else ""
            val reqUser = if (userIdx >= 0) cols.getOrNull(userIdx)?.trim().orEmpty() else ""
            val reqPass = if (passIdx >= 0) cols.getOrNull(passIdx)?.trim().orEmpty() else ""

            val role = when {
                roleStr.contains("موظف") || roleStr.contains("تدريسي") || roleStr.equals("employee", true) || roleStr.equals("staff", true) -> UserRole.EMPLOYEE
                roleStr.contains("مدير") || roleStr.equals("admin", true) -> UserRole.EMPLOYEE // Never bulk-escalate to ADMIN from spreadsheets
                else -> UserRole.STUDENT
            }

            val warning = when {
                roleStr.contains("مدير") || roleStr.equals("admin", true) -> "تم تحويل الصفة إلى موظف للأمان"
                else -> null
            }

            parsed.add(
                ParsedAccountRow(
                    rowNumber = idx + if (hasHeader) 2 else 1,
                    fullName = fullName,
                    memberCode = memberCode.ifBlank { "STU-${2026000 + idx + 1}" },
                    department = dept.ifBlank { "كلية هندسة تكنولوجيا المعلومات" },
                    role = role,
                    requestedUsername = reqUser,
                    requestedPassword = reqPass,
                    jobTitle = if (role == UserRole.EMPLOYEE) "موظف جامعي" else "طالب جامعي",
                    warning = warning
                )
            )
        }
        return parsed
    }

    private fun findColumn(headers: List<String>, candidates: List<String>): Int? {
        for (candidate in candidates) {
            val idx = headers.indexOfFirst { it.contains(candidate, ignoreCase = true) }
            if (idx >= 0) return idx
        }
        return null
    }

    /**
     * Generates a realistic sample batch of 500 Arabic student rows so the admin can
     * immediately preview and test 500-account bulk auto-provisioning inside the app.
     */
    fun generateSample500Students(count: Int = 500): List<ParsedAccountRow> {
        val firstNames = listOf(
            "أحمد", "محمد", "علي", "حسين", "مصطفى", "يوسف", "عمر", "حسن", "زيد", "كرار",
            "سارة", "فاطمة", "زينب", "مريم", "نور", "هبة", "رنا", "آية", "شهد", "تبارك",
            "عبد الله", "حيدر", "سجاد", "أمير", "مازن", "طارق", "وليد", "مهند", "باسم", "ليث"
        )
        val fatherNames = listOf(
            "كريم", "جاسم", "عبد الستار", "كاظم", "شاكر", "طالب", "محمود", "إبراهيم", "سالم", "ناصر",
            "فاضل", "هادي", "رشيد", "خالد", "صادق", "عمار", "رحيم", "مهدي", "قاسم", "جبار"
        )
        val grandNames = listOf(
            "الحسيني", "العزاوي", "الجبوري", "الشمري", "التميمي", "الساعدي", "الخفاجي", "الموسوي",
            "الربيعي", "العبيدي", "البياتي", "الكناني", "العاني", "الدليمي", "الزبيدي"
        )
        val departments = listOf(
            "هندسة البرمجيات",
            "الأمن السيبراني",
            "الذكاء الاصطناعي",
            "هندسة الشبكات والاتصالات",
            "معلوماتية الأعمال",
            "تحليلات البيانات",
            "نظم المعلومات الإدارية"
        )

        return (1..count).map { i ->
            val f = firstNames[(i * 7) % firstNames.size]
            val m = fatherNames[(i * 11 + 3) % fatherNames.size]
            val g = grandNames[(i * 13 + 5) % grandNames.size]
            val dept = departments[i % departments.size]
            ParsedAccountRow(
                rowNumber = i + 1,
                fullName = "$f $m $g",
                memberCode = String.format("2026%04d", i),
                department = dept,
                role = UserRole.STUDENT,
                requestedUsername = "",
                requestedPassword = "",
                jobTitle = "طالب - $dept"
            )
        }
    }

    /**
     * Generates a UTF-8 with BOM CSV file so Microsoft Excel displays Arabic columns accurately.
     */
    fun buildCredentialsCsv(credentials: List<GeneratedCredential>): String {
        val sb = StringBuilder()
        sb.append("\uFEFF") // UTF-8 BOM for Microsoft Excel Arabic support
        sb.append("ت,الاسم الكامل,الرقم الجامعي/الوظيفي,القسم/الكلية,الصفة,اسم المستخدم (Login),كلمة المرور (Password)\n")
        credentials.forEachIndexed { idx, c ->
            sb.append(idx + 1).append(',')
            sb.append(SecurityUtil.escapeCsvCell(c.fullName)).append(',')
            sb.append(SecurityUtil.escapeCsvCell(c.memberCode)).append(',')
            sb.append(SecurityUtil.escapeCsvCell(c.department)).append(',')
            sb.append(SecurityUtil.escapeCsvCell(c.role.arabicLabel)).append(',')
            sb.append(SecurityUtil.escapeCsvCell(c.username)).append(',')
            sb.append(SecurityUtil.escapeCsvCell(c.tempPassword)).append('\n')
        }
        return sb.toString()
    }

    fun buildSampleTemplateCsv(): String {
        val sb = StringBuilder()
        sb.append("\uFEFF")
        sb.append("الاسم الكامل,الرقم الجامعي,القسم,الصفة,اسم المستخدم,كلمة المرور\n")
        sb.append("أحمد كريم جاسم,20260001,هندسة البرمجيات,طالب,,\n")
        sb.append("سارة علي محمود,20260002,الأمن السيبراني,طالب,,\n")
        sb.append("مصطفى حيدر شاكر,20260003,الذكاء الاصطناعي,موظف,,\n")
        return sb.toString()
    }

    private fun mapRowsToSalaries(rawRows: List<List<String>>): List<ParsedSalaryRow> {
        if (rawRows.isEmpty()) return emptyList()
        val firstRow = rawRows.first().map { it.lowercase().trim() }
        val hasHeader = firstRow.any {
            it.contains("اسم") || it.contains("الراتب") || it.contains("مخصص") ||
                it.contains("استقطاع") || it.contains("login") || it.contains("user") ||
                it.contains("nominal") || it.contains("allowance") || it.contains("deduction") ||
                it.contains("شهر") || it.contains("month") || it.contains("رقم")
        }

        val userIdx: Int
        val codeIdx: Int
        val nameIdx: Int
        val monthIdx: Int
        val nominalIdx: Int
        val allowanceIdx: Int
        val deductionIdx: Int
        val allowanceDetailIdx: Int
        val deductionDetailIdx: Int
        val gradeIdx: Int
        val stepIdx: Int
        val dataRows: List<List<String>>

        if (hasHeader) {
            userIdx = findColumn(firstRow, listOf("اسم المستخدم", "login", "username", "user")) ?: -1
            codeIdx = findColumn(firstRow, listOf("الرقم الوظيفي", "الرقم الجامعي", "الرقم", "code", "id")) ?: -1
            nameIdx = findColumn(firstRow, listOf("الاسم الكامل", "الاسم", "name", "fullname")) ?: -1
            monthIdx = findColumn(firstRow, listOf("الشهر", "month", "period")) ?: -1
            nominalIdx = findColumn(firstRow, listOf("الراتب الاسمي", "الاسمي", "nominal", "basic")) ?: 3
            allowanceDetailIdx = findColumn(firstRow, listOf("تفاصيل المخصصات", "allowance_details")) ?: -1
            allowanceIdx = findColumn(firstRow, listOf("مجموع المخصصات", "المخصصات", "allowances", "allowance")) ?: 4
            deductionDetailIdx = findColumn(firstRow, listOf("تفاصيل الاستقطاعات", "deduction_details")) ?: -1
            deductionIdx = findColumn(firstRow, listOf("مجموع الاستقطاعات", "الاستقطاعات", "deductions", "deduction")) ?: 5
            gradeIdx = findColumn(firstRow, listOf("الدرجة", "grade")) ?: -1
            stepIdx = findColumn(firstRow, listOf("المرحلة", "step")) ?: -1
            dataRows = rawRows.drop(1)
        } else {
            // Default order: Login | Code | Name | Nominal | Allowances | Deductions | Month
            userIdx = 0
            codeIdx = 1
            nameIdx = 2
            nominalIdx = 3
            allowanceIdx = 4
            deductionIdx = 5
            monthIdx = 6
            allowanceDetailIdx = 7
            deductionDetailIdx = 8
            gradeIdx = -1
            stepIdx = -1
            dataRows = rawRows
        }

        val results = mutableListOf<ParsedSalaryRow>()
        dataRows.take(MAX_ROWS).forEachIndexed { idx, cols ->
            val uName = if (userIdx >= 0) cols.getOrNull(userIdx)?.trim().orEmpty() else ""
            val code = if (codeIdx >= 0) cols.getOrNull(codeIdx)?.trim().orEmpty() else ""
            val fName = if (nameIdx >= 0) cols.getOrNull(nameIdx)?.trim().orEmpty() else ""
            if (uName.isBlank() && code.isBlank() && fName.isBlank()) return@forEachIndexed

            val nominal = parseMoneyCell(cols.getOrNull(nominalIdx))
            val allowanceDetailStr = if (allowanceDetailIdx >= 0) cols.getOrNull(allowanceDetailIdx).orEmpty() else ""
            val deductionDetailStr = if (deductionDetailIdx >= 0) cols.getOrNull(deductionDetailIdx).orEmpty() else ""
            val parsedAllowItems = parseBreakdownText(allowanceDetailStr)
            val parsedDeductItems = parseBreakdownText(deductionDetailStr)

            val rawAllowances = parseMoneyCell(cols.getOrNull(allowanceIdx))
            val rawDeductions = parseMoneyCell(cols.getOrNull(deductionIdx))
            val totalAllowances = if (rawAllowances > 0L) rawAllowances else parsedAllowItems.sumOf { it.amount }
            val totalDeductions = if (rawDeductions > 0L) rawDeductions else parsedDeductItems.sumOf { it.amount }

            val month = if (monthIdx >= 0) cols.getOrNull(monthIdx)?.trim().orEmpty() else ""
            val grade = if (gradeIdx >= 0) cols.getOrNull(gradeIdx)?.trim().orEmpty() else ""
            val step = if (stepIdx >= 0) cols.getOrNull(stepIdx)?.trim().orEmpty() else ""

            results.add(
                ParsedSalaryRow(
                    rowNumber = idx + if (hasHeader) 2 else 1,
                    lookupUsername = uName,
                    lookupMemberCode = code,
                    lookupFullName = fName,
                    monthLabel = month,
                    nominalSalary = nominal,
                    totalAllowances = totalAllowances,
                    totalDeductions = totalDeductions,
                    allowanceItems = parsedAllowItems,
                    deductionItems = parsedDeductItems,
                    salaryGrade = grade,
                    salaryStep = step
                )
            )
        }
        return results
    }

    private fun parseMoneyCell(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val western = raw.trim()
            .replace("٠", "0").replace("١", "1").replace("٢", "2").replace("٣", "3").replace("٤", "4")
            .replace("٥", "5").replace("٦", "6").replace("٧", "7").replace("٨", "8").replace("٩", "9")
            .replace(",", "").replace(" ", "").replace("د.ع.", "").replace("د.ع", "")
        return western.toDoubleOrNull()?.toLong()?.coerceAtLeast(0L) ?: 0L
    }

    /**
     * Parses semicolon/pipe-separated breakdown items like: "حماية اجتماعية:1312 | ض_ص 1%:13650 | تقاعد:52500"
     */
    fun parseBreakdownText(raw: String): List<SalaryBreakdownInput> {
        if (raw.isBlank()) return emptyList()
        return raw.split(Regex("[|؛;\n]+"))
            .mapNotNull { entry ->
                val idx = entry.lastIndexOf(':')
                if (idx <= 0) return@mapNotNull null
                val title = entry.substring(0, idx).trim()
                val amount = parseMoneyCell(entry.substring(idx + 1))
                if (title.isBlank() || amount <= 0L) null else SalaryBreakdownInput(title, amount)
            }
    }

    fun buildSalaryTemplateCsv(): String {
        val sb = StringBuilder()
        sb.append("\uFEFF")
        sb.append("اسم المستخدم,الرقم الوظيفي,الاسم الكامل,الراتب الاسمي,المخصصات,الاستقطاعات,الشهر,تفاصيل المخصصات,تفاصيل الاستقطاعات\n")
        sb.append("admin,ADM-0001,وسام عبد الستار,525000,840000,100420,كانون الأول - 2026,\"مخصصات شهادة:236250|مخصصات جامعية:525000|موقع وخطورة:78750\",\"حماية اجتماعية:1312|ض_ص 1%:13650|تقاعد 10%:52500|ضريبة أخرى:32958\"\n")
        return sb.toString()
    }
}
