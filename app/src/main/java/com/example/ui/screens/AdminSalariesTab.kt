package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.UserInitialsAvatar
import com.example.ui.components.formatIqd

@Composable
fun AdminSalariesTab(
    users: List<UserEntity>,
    parsedRows: List<ParsedSalaryRow>,
    sourceFileName: String,
    isRunning: Boolean,
    lastResult: SalaryImportResult?,
    onPickSalaryFile: (Uri, String) -> Unit,
    onLoadSampleSalaries: (String) -> Unit,
    onCommitImport: (defaultMonth: String, markAsLatest: Boolean) -> Unit,
    onClearPreview: () -> Unit,
    onClearResult: () -> Unit,
    onSaveManualSalary: (
        userId: Long,
        monthLabel: String,
        nominal: Long,
        allowances: Long,
        deductions: Long,
        allowanceDetailsText: String,
        deductionDetailsText: String,
        markAsLatest: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var defaultMonth by remember { mutableStateOf("كانون الأول - 2026") }
    var markAsLatest by remember { mutableStateOf(true) }
    var staffSearch by remember { mutableStateOf("") }
    var selectedUserForManual by remember { mutableStateOf<UserEntity?>(null) }

    val openSalaryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var fileName = "monthly_salaries.xlsx"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) fileName = cursor.getString(idx) ?: fileName
                }
            }
            onPickSalaryFile(uri, fileName)
        }
    }

    var pendingTemplateCsv by remember { mutableStateOf<String?>(null) }
    val saveTemplateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val data = pendingTemplateCsv
        if (uri != null && data != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(data.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "تم حفظ قالب الرواتب (متوافق مع Excel)", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, "تعذر حفظ الملف", Toast.LENGTH_SHORT).show()
            }
        }
        pendingTemplateCsv = null
    }

    val eligibleStaff = remember(users, staffSearch) {
        users.filter { u ->
            u.role != UserRole.STUDENT.name && (
                staffSearch.isBlank() ||
                    u.fullName.contains(staffSearch, ignoreCase = true) ||
                    u.username.contains(staffSearch, ignoreCase = true) ||
                    u.memberCode.contains(staffSearch, ignoreCase = true)
                )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Bulk Excel Salary Upload Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تحديث الرواتب الشهرية (Excel / CSV)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ارفع كشف رواتب الشهر الجديد لتحديث جميع الموظفين ونقل الأشهر السابقة للأرشيف تلقائياً",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = defaultMonth,
                        onValueChange = { defaultMonth = it },
                        label = { Text("اسم الشهر الافتراضي (مثال: كانون الأول - 2026)") },
                        leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_salary_month_input")
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "الأعمدة المدعومة في جدول الرواتب:\n• اسم المستخدم أو الرقم الوظيفي أو الاسم الكامل\n• الراتب الاسمي • المخصصات • الاستقطاعات\n• الشهر (اختياري) • تفاصيل المخصصات/الاستقطاعات بصيغة (اسم:مبلغ|اسم:مبلغ)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(checked = markAsLatest, onCheckedChange = { markAsLatest = it })
                        Text(
                            text = "اعتماد هذا الكشف كآخر راتب (ينقل السابق للأرشيف)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Button(
                        onClick = {
                            openSalaryLauncher.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "application/csv",
                                    "text/plain",
                                    "*/*"
                                )
                            )
                        },
                        enabled = !isRunning,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_upload_salary_excel_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("رفع كشف الرواتب (.xlsx / .csv)")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onLoadSampleSalaries(defaultMonth) },
                            enabled = !isRunning,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("admin_sample_salaries_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تجهيز كشف تجريبي")
                        }
                        OutlinedButton(
                            onClick = {
                                pendingTemplateCsv = ExcelImportUtil.buildSalaryTemplateCsv()
                                saveTemplateLauncher.launch("monthly_salaries_template.csv")
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تحميل قالب")
                        }
                    }
                }
            }
        }

        if (isRunning) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Text("جاري قراءة وتحديث كشوفات الرواتب...", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }

        // Preview parsed salary rows
        if (parsedRows.isNotEmpty() && !isRunning) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "معاينة كشف الرواتب (${parsedRows.size} صف)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "المصدر: $sourceFileName",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onClearPreview) {
                                Icon(Icons.Rounded.Close, contentDescription = "إلغاء المعاينة")
                            }
                        }

                        parsedRows.take(5).forEach { row ->
                            Surface(
                                color = MaterialTheme.colorScheme.background,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.lookupFullName.ifBlank { row.lookupUsername.ifBlank { row.lookupMemberCode } },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "اسمي: ${formatIqd(row.nominalSalary)} • مخصصات: ${formatIqd(row.totalAllowances)} • استقطاعات: ${formatIqd(row.totalDeductions)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${formatIqd(row.netSalary)} د.ع.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { onCommitImport(defaultMonth, markAsLatest) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("admin_commit_salaries_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("اعتماد وتحديث رواتب الشهر (${parsedRows.size})")
                        }
                    }
                }
            }
        }

        // Import result summary
        if (lastResult != null && !isRunning) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "نتيجة تحديث رواتب: ${lastResult.monthLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = onClearResult) {
                                Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                            }
                        }
                        Text(
                            text = "تمت إضافة: ${lastResult.createdCount} شهر جديد • تم تحديث: ${lastResult.updatedCount} سجل",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (lastResult.unmatchedNames.isNotEmpty()) {
                            Text(
                                text = "أسماء لم تطابق أي حساب (${lastResult.unmatchedNames.size}): ${lastResult.unmatchedNames.take(5).joinToString("، ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Manual Per-Employee Salary Update Section
        item {
            SectionHeader(
                title = "تعديل / إضافة راتب موظف يدوياً (${eligibleStaff.size})"
            )
        }

        item {
            OutlinedTextField(
                value = staffSearch,
                onValueChange = { staffSearch = it },
                placeholder = { Text("ابحث عن موظف بالاسم أو اسم المستخدم...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(eligibleStaff, key = { "sal_${it.id}" }) { staff ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { selectedUserForManual = staff }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UserInitialsAvatar(fullName = staff.fullName, modifier = Modifier.size(42.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = staff.fullName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "@${staff.username} • ${staff.salaryGrade} / ${staff.salaryStep}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = "تحديث الراتب",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }

    selectedUserForManual?.let { targetUser ->
        ManualSalaryDialog(
            user = targetUser,
            defaultMonth = defaultMonth,
            onDismiss = { selectedUserForManual = null },
            onSave = { month, nominal, allow, deduct, allowDetails, deductDetails, latest ->
                onSaveManualSalary(
                    targetUser.id,
                    month,
                    nominal,
                    allow,
                    deduct,
                    allowDetails,
                    deductDetails,
                    latest
                )
                selectedUserForManual = null
            }
        )
    }
}

@Composable
private fun ManualSalaryDialog(
    user: UserEntity,
    defaultMonth: String,
    onDismiss: () -> Unit,
    onSave: (
        month: String,
        nominal: Long,
        allow: Long,
        deduct: Long,
        allowDetails: String,
        deductDetails: String,
        latest: Boolean
    ) -> Unit
) {
    var monthLabel by remember { mutableStateOf(defaultMonth) }
    var nominalText by remember { mutableStateOf("525000") }
    var allowancesText by remember { mutableStateOf("840000") }
    var deductionsText by remember { mutableStateOf("100420") }
    var allowanceDetails by remember { mutableStateOf("مخصصات شهادة:236250\nمخصصات جامعية:525000\nموقع وخطورة:78750") }
    var deductionDetails by remember { mutableStateOf("حماية اجتماعية:1312\nض_ص 1%:13650\nتقاعد 10%:52500\nضريبة أخرى:32958") }
    var isLatest by remember { mutableStateOf(true) }

    val nominalVal = nominalText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val allowVal = allowancesText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val deductVal = deductionsText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val totalVal = nominalVal + allowVal
    val netVal = (totalVal - deductVal).coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("تحديث راتب موظف", fontWeight = FontWeight.Bold)
                Text(user.fullName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = monthLabel,
                    onValueChange = { monthLabel = it },
                    label = { Text("الشهر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nominalText,
                    onValueChange = { nominalText = it },
                    label = { Text("الراتب الاسمي (د.ع.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = allowancesText,
                    onValueChange = { allowancesText = it },
                    label = { Text("إجمالي المخصصات (د.ع.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deductionsText,
                    onValueChange = { deductionsText = it },
                    label = { Text("إجمالي الاستقطاعات (د.ع.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("الراتب الكلي: ${formatIqd(totalVal)} د.ع.", style = MaterialTheme.typography.labelMedium)
                        Text(
                            "الراتب النهائي (الصافي): ${formatIqd(netVal)} د.ع.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                OutlinedTextField(
                    value = allowanceDetails,
                    onValueChange = { allowanceDetails = it },
                    label = { Text("تفاصيل المخصصات (اسم:مبلغ بكل سطر)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deductionDetails,
                    onValueChange = { deductionDetails = it },
                    label = { Text("تفاصيل الاستقطاعات (اسم:مبلغ بكل سطر)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isLatest, onCheckedChange = { isLatest = it })
                    Text("اعتماد كآخر راتب", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(monthLabel, nominalVal, allowVal, deductVal, allowanceDetails, deductionDetails, isLatest)
                }
            ) { Text("حفظ الراتب") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
