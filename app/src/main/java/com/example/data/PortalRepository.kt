package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class PortalRepository(private val db: AppDatabase) {
    private val userDao = db.userDao()
    private val salaryDao = db.salaryDao()
    private val newsDao = db.newsDao()
    private val mediaDao = db.mediaDao()
    private val portalDao = db.portalDao()

    fun observeAllUsers(): Flow<List<UserEntity>> = userDao.observeAllUsers()
    fun observeUserById(id: Long): Flow<UserEntity?> = userDao.observeUserById(id)
    fun observeUserCount(): Flow<Int> = userDao.observeUserCount()
    fun observeAllNews(): Flow<List<NewsEntity>> = newsDao.observeAllNews()
    fun observeNewsById(id: Long): Flow<NewsEntity?> = newsDao.observeNewsById(id)
    fun observeVideos(): Flow<List<VideoEntity>> = mediaDao.observeVideos()
    fun observeGalleryPhotos(): Flow<List<GalleryPhotoEntity>> = mediaDao.observeGalleryPhotos()
    fun observeColleges(): Flow<List<CollegeEntity>> = portalDao.observeColleges()
    fun observeServices(): Flow<List<ServiceEntity>> = portalDao.observeServices()
    fun observeSalariesForUser(userId: Long): Flow<List<SalaryRecordEntity>> = salaryDao.observeSalariesForUser(userId)
    fun observeLineItems(salaryId: Long): Flow<List<SalaryLineItemEntity>> = salaryDao.observeLineItems(salaryId)
    fun observeDocuments(userId: Long): Flow<List<DocumentEntity>> = portalDao.observeDocuments(userId)
    fun observeFamily(userId: Long): Flow<List<FamilyMemberEntity>> = portalDao.observeFamily(userId)
    fun observeMyRequests(userId: Long): Flow<List<ServiceRequestEntity>> = portalDao.observeMyRequests(userId)
    fun observeInquiries(): Flow<List<ContactInquiryEntity>> = portalDao.observeInquiries()
    fun observeDeveloperProfile(): Flow<DeveloperProfileEntity?> = portalDao.observeDeveloperProfile()

    suspend fun ensureCatalogSeeded() = withContext(Dispatchers.IO) {
        AppDatabase.populateCatalog(db)
    }

    suspend fun hasAdminAccount(): Boolean = withContext(Dispatchers.IO) {
        userDao.countAdmins() > 0
    }

    /**
     * One-time initial setup: locks automatically once an ADMIN account exists.
     */
    suspend fun claimInitialAdmin(
        username: String,
        password: String,
        fullName: String,
        jobTitle: String,
        email: String
    ): Result<UserEntity> = withContext(Dispatchers.IO) {
        val cleanUser = SecurityUtil.sanitizeUsername(username)
        if (cleanUser.length < 3) {
            return@withContext Result.failure(IllegalArgumentException("يجب أن يتكون اسم المستخدم من ٣ أحرف أو أرقام إنجليزية على الأقل"))
        }
        if (password.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("يجب أن تتكون كلمة المرور من ٦ خانات على الأقل"))
        }
        if (fullName.trim().length < 2) {
            return@withContext Result.failure(IllegalArgumentException("يرجى إدخال الاسم الكامل"))
        }

        try {
            val created = db.withTransaction {
                if (userDao.countAdmins() > 0) {
                    throw IllegalStateException("تمت تهيئة حساب مدير النظام مسبقاً")
                }
                val hash = SecurityUtil.hashPassword(password)
                val user = UserEntity(
                    username = cleanUser,
                    passwordHash = hash,
                    fullName = fullName.trim(),
                    role = UserRole.ADMIN.name,
                    memberCode = "ADM-0001",
                    jobTitle = jobTitle.trim().ifBlank { "معاون رئيس اختصاصي نظم معلومات" },
                    department = "مركز الحاسبة الإلكترونية - رئاسة الجامعة",
                    email = email.trim(),
                    salaryGrade = "الرابعة",
                    salaryStep = "الثالثة",
                    maritalStatus = "اعزب/عزباء",
                    isActive = true
                )
                val newId = userDao.insertUser(user)
                seedInitialUserRecords(newId, isEmployeeOrAdmin = true)
                user.copy(id = newId)
            }
            Result.success(created)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun authenticate(username: String, password: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        val cleanUser = SecurityUtil.sanitizeUsername(username)
        if (cleanUser.isBlank() || password.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى إدخال اسم المستخدم وكلمة المرور"))
        }
        val user = userDao.getUserByUsername(cleanUser)
            ?: return@withContext Result.failure(IllegalArgumentException("اسم المستخدم أو كلمة المرور غير صحيحة"))

        if (!user.isActive) {
            return@withContext Result.failure(IllegalStateException("تم تعطيل هذا الحساب من قبل مدير النظام"))
        }

        if (!SecurityUtil.verifyPassword(password, user.passwordHash)) {
            return@withContext Result.failure(IllegalArgumentException("اسم المستخدم أو كلمة المرور غير صحيحة"))
        }
        Result.success(user)
    }

    suspend fun createSingleUserByAdmin(
        fullName: String,
        username: String,
        password: String,
        role: UserRole,
        memberCode: String,
        department: String,
        jobTitle: String,
        salaryGrade: String,
        salaryStep: String
    ): Result<GeneratedCredential> = withContext(Dispatchers.IO) {
        val cleanUser = SecurityUtil.sanitizeUsername(username)
        if (fullName.trim().isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى إدخال الاسم الكامل"))
        }
        if (cleanUser.length < 3) {
            return@withContext Result.failure(IllegalArgumentException("اسم المستخدم يجب أن يكون ٣ أحرف إنجليزية/أرقام على الأقل"))
        }
        val finalPass = password.ifBlank { SecurityUtil.generateSecurePassword(10) }
        if (finalPass.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("كلمة المرور يجب أن تكون ٦ خانات على الأقل"))
        }
        if (userDao.getUserByUsername(cleanUser) != null) {
            return@withContext Result.failure(IllegalArgumentException("اسم المستخدم مستخدم مسبقاً"))
        }

        try {
            val hash = SecurityUtil.hashPassword(finalPass)
            val entity = UserEntity(
                username = cleanUser,
                passwordHash = hash,
                fullName = fullName.trim(),
                role = role.name,
                memberCode = memberCode.trim().ifBlank { "USR-${System.currentTimeMillis() % 100000}" },
                department = department.trim().ifBlank { "كلية هندسة تكنولوجيا المعلومات" },
                jobTitle = jobTitle.trim().ifBlank {
                    when (role) {
                        UserRole.ADMIN -> "مدير النظام"
                        UserRole.EMPLOYEE -> "موظف جامعي"
                        UserRole.STUDENT -> "طالب جامعي"
                    }
                },
                salaryGrade = salaryGrade.ifBlank { "الرابعة" },
                salaryStep = salaryStep.ifBlank { "الثالثة" },
                isActive = true,
                mustChangePassword = true
            )
            db.withTransaction {
                val id = userDao.insertUser(entity)
                seedInitialUserRecords(id, isEmployeeOrAdmin = role != UserRole.STUDENT)
            }
            Result.success(
                GeneratedCredential(
                    fullName = entity.fullName,
                    memberCode = entity.memberCode,
                    department = entity.department,
                    role = role,
                    username = cleanUser,
                    tempPassword = finalPass
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * High-performance bulk provisioning for 500+ student/employee accounts.
     * Hashes passwords off the main thread with PBKDF2 and commits in one Room transaction.
     */
    suspend fun bulkCreateUsers(
        rows: List<ParsedAccountRow>,
        usernamePrefix: String,
        passwordLength: Int,
        sourceFileName: String,
        onProgress: (current: Int, total: Int, phase: String) -> Unit
    ): Result<BulkImportResult> = withContext(Dispatchers.Default) {
        if (rows.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("القائمة فارغة، لا توجد أسماء للاستيراد"))
        }
        try {
            val existingUsernames = withContext(Dispatchers.IO) {
                userDao.getAllUsernames().toMutableSet()
            }
            val cleanPrefix = SecurityUtil.sanitizeUsername(usernamePrefix).ifBlank { "u" }
            val usersToInsert = mutableListOf<UserEntity>()
            val credentials = mutableListOf<GeneratedCredential>()
            var skippedDuplicates = 0
            var invalidRows = 0
            val total = rows.size

            rows.forEachIndexed { idx, row ->
                val cleanName = row.fullName.trim()
                if (cleanName.isBlank()) {
                    invalidRows++
                    return@forEachIndexed
                }

                // Determine unique username
                var candidate = if (row.requestedUsername.isNotBlank()) {
                    SecurityUtil.sanitizeUsername(row.requestedUsername)
                } else {
                    val codeDigits = row.memberCode.filter { it.isLetterOrDigit() }.lowercase()
                    if (codeDigits.length >= 4) {
                        "${cleanPrefix}_$codeDigits"
                    } else {
                        String.format("%s_%04d", cleanPrefix, idx + 1)
                    }
                }

                if (candidate.length < 3) {
                    candidate = String.format("%s_%04d", cleanPrefix, idx + 1)
                }

                if (row.requestedUsername.isNotBlank() && existingUsernames.contains(candidate)) {
                    skippedDuplicates++
                    return@forEachIndexed
                }

                var suffix = 1
                val baseCandidate = candidate
                while (existingUsernames.contains(candidate)) {
                    suffix++
                    candidate = "${baseCandidate}_$suffix"
                }
                existingUsernames.add(candidate)

                val plainPass = row.requestedPassword.trim().takeIf { it.length >= 6 }
                    ?: SecurityUtil.generateSecurePassword(passwordLength)

                // Use 1200 PBKDF2 rounds for large batches so 500 accounts hash smoothly on mobile CPU
                val iterations = if (total >= 100) 1200 else 4096
                val hash = SecurityUtil.hashPassword(plainPass, iterations = iterations)

                usersToInsert.add(
                    UserEntity(
                        username = candidate,
                        passwordHash = hash,
                        fullName = cleanName,
                        role = row.role.name,
                        memberCode = row.memberCode.trim(),
                        department = row.department.trim(),
                        jobTitle = row.jobTitle.ifBlank { if (row.role == UserRole.EMPLOYEE) "موظف جامعي" else "طالب جامعي" },
                        salaryGrade = if (row.role == UserRole.STUDENT) "طالب" else "السابعة",
                        salaryStep = if (row.role == UserRole.STUDENT) "الأولى" else "الثانية",
                        maritalStatus = "اعزب/عزباء",
                        isActive = true,
                        mustChangePassword = true
                    )
                )
                credentials.add(
                    GeneratedCredential(
                        fullName = cleanName,
                        memberCode = row.memberCode.trim(),
                        department = row.department.trim(),
                        role = row.role,
                        username = candidate,
                        tempPassword = plainPass
                    )
                )

                if ((idx + 1) % 10 == 0 || idx + 1 == total) {
                    onProgress(idx + 1, total, "جاري إنشاء وتشفير الحسابات (${idx + 1} من $total)...")
                }
            }

            if (usersToInsert.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("لم يتم إنشاء أي حساب جديد (تحقق من عدم تكرار الأسماء)"))
            }

            onProgress(total, total, "جاري حفظ الحسابات في قاعدة البيانات...")
            withContext(Dispatchers.IO) {
                db.withTransaction {
                    val ids = userDao.insertUsersBulk(usersToInsert)
                    // Seed default salary record for employees inside batch
                    ids.forEachIndexed { idx, rowId ->
                        if (rowId > 0 && usersToInsert[idx].role == UserRole.EMPLOYEE.name) {
                            seedInitialUserRecords(rowId, isEmployeeOrAdmin = true)
                        }
                    }
                }
            }

            Result.success(
                BulkImportResult(
                    createdCredentials = credentials,
                    skippedDuplicates = skippedDuplicates,
                    invalidRows = invalidRows,
                    sourceFileName = sourceFileName
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun seedInitialUserRecords(userId: Long, isEmployeeOrAdmin: Boolean) {
        if (isEmployeeOrAdmin && salaryDao.getSalariesForUser(userId).isEmpty()) {
            // Latest month matching screenshots values
            val latestId = salaryDao.insertSalaryRecord(
                SalaryRecordEntity(
                    userId = userId,
                    monthLabel = "تشرين الثاني - 2026",
                    nominalSalary = 525_000,
                    totalAllowances = 840_000,
                    totalSalary = 1_365_000,
                    totalDeductions = 100_420,
                    netSalary = 1_264_580,
                    isLatest = true
                )
            )
            salaryDao.insertLineItems(
                listOf(
                    SalaryLineItemEntity(salaryRecordId = latestId, itemType = SalaryItemType.ALLOWANCE.name, title = "مخصصات شهادة (بكالوريوس 45%)", amount = 236_250, sortOrder = 1),
                    SalaryLineItemEntity(salaryRecordId = latestId, itemType = SalaryItemType.ALLOWANCE.name, title = "مخصصات هندسية / جامعية 100%", amount = 525_000, sortOrder = 2),
                    SalaryLineItemEntity(salaryRecordId = latestId, itemType = SalaryItemType.ALLOWANCE.name, title = "مخصصات موقع وخطورة", amount = 50_000, sortOrder = 3),
                    SalaryLineItemEntity(salaryRecordId = latestId, itemType = SalaryItemType.ALLOWANCE.name, title = "مخصصات إعالة ونقل", amount = 28_750, sortOrder = 4),

                    SalaryLineItemEntity(salaryRecordId = latestId, itemType = SalaryItemType.DEDUCTION.name, title = "حماية اجتماعية", amount = 1_312, sortOrder = 1),
                    SalaryLineItemEntity(salaryRecordId = latestId, itemType = SalaryItemType.DEDUCTION.name, title = "ض_ص 1%", amount = 13_650, sortOrder = 2),
                    SalaryLineItemEntity(salaryRecordId = latestId, itemType = SalaryItemType.DEDUCTION.name, title = "تقاعد 10%", amount = 52_500, sortOrder = 3),
                    SalaryLineItemEntity(salaryRecordId = latestId, itemType = SalaryItemType.DEDUCTION.name, title = "ضريبة دخل واستقطاعات أخرى", amount = 32_958, sortOrder = 4)
                )
            )

            // Previous archived months
            val octId = salaryDao.insertSalaryRecord(
                SalaryRecordEntity(
                    userId = userId,
                    monthLabel = "تشرين الأول - 2026",
                    nominalSalary = 525_000,
                    totalAllowances = 815_000,
                    totalSalary = 1_340_000,
                    totalDeductions = 98_200,
                    netSalary = 1_241_800,
                    isLatest = false
                )
            )
            salaryDao.insertLineItems(
                listOf(
                    SalaryLineItemEntity(salaryRecordId = octId, itemType = SalaryItemType.ALLOWANCE.name, title = "مخصصات شهادة", amount = 236_250, sortOrder = 1),
                    SalaryLineItemEntity(salaryRecordId = octId, itemType = SalaryItemType.ALLOWANCE.name, title = "مخصصات جامعية", amount = 525_000, sortOrder = 2),
                    SalaryLineItemEntity(salaryRecordId = octId, itemType = SalaryItemType.ALLOWANCE.name, title = "مخصصات نقل", amount = 53_750, sortOrder = 3),
                    SalaryLineItemEntity(salaryRecordId = octId, itemType = SalaryItemType.DEDUCTION.name, title = "حماية اجتماعية", amount = 1_312, sortOrder = 1),
                    SalaryLineItemEntity(salaryRecordId = octId, itemType = SalaryItemType.DEDUCTION.name, title = "ض_ص 1%", amount = 13_400, sortOrder = 2),
                    SalaryLineItemEntity(salaryRecordId = octId, itemType = SalaryItemType.DEDUCTION.name, title = "تقاعد 10%", amount = 52_500, sortOrder = 3),
                    SalaryLineItemEntity(salaryRecordId = octId, itemType = SalaryItemType.DEDUCTION.name, title = "استقطاعات أخرى", amount = 30_988, sortOrder = 4)
                )
            )

            val sepId = salaryDao.insertSalaryRecord(
                SalaryRecordEntity(
                    userId = userId,
                    monthLabel = "أيلول - 2026",
                    nominalSalary = 525_000,
                    totalAllowances = 840_000,
                    totalSalary = 1_365_000,
                    totalDeductions = 100_420,
                    netSalary = 1_264_580,
                    isLatest = false
                )
            )
            salaryDao.insertLineItems(
                listOf(
                    SalaryLineItemEntity(salaryRecordId = sepId, itemType = SalaryItemType.ALLOWANCE.name, title = "مخصصات شهادة", amount = 236_250, sortOrder = 1),
                    SalaryLineItemEntity(salaryRecordId = sepId, itemType = SalaryItemType.ALLOWANCE.name, title = "مخصصات جامعية", amount = 525_000, sortOrder = 2),
                    SalaryLineItemEntity(salaryRecordId = sepId, itemType = SalaryItemType.ALLOWANCE.name, title = "مخصصات موقع وخطورة", amount = 78_750, sortOrder = 3),
                    SalaryLineItemEntity(salaryRecordId = sepId, itemType = SalaryItemType.DEDUCTION.name, title = "حماية اجتماعية", amount = 1_312, sortOrder = 1),
                    SalaryLineItemEntity(salaryRecordId = sepId, itemType = SalaryItemType.DEDUCTION.name, title = "ض_ص 1%", amount = 13_650, sortOrder = 2),
                    SalaryLineItemEntity(salaryRecordId = sepId, itemType = SalaryItemType.DEDUCTION.name, title = "تقاعد 10%", amount = 52_500, sortOrder = 3),
                    SalaryLineItemEntity(salaryRecordId = sepId, itemType = SalaryItemType.DEDUCTION.name, title = "استقطاعات ضريبية", amount = 32_958, sortOrder = 4)
                )
            )

            // Sample document slots ready to upload/update
            portalDao.insertDocuments(
                listOf(
                    DocumentEntity(userId = userId, docType = "البطاقة الوطنية الموحدة", title = "الوجه الأمامي والخلفي", status = "معتمد", uploadedAt = "2026-10-12"),
                    DocumentEntity(userId = userId, docType = "بطاقة السكن", title = "نسخة حديثة من بطاقة السكن", status = "معتمد", uploadedAt = "2026-09-20"),
                    DocumentEntity(userId = userId, docType = "الشهادة الجامعية / الأمر الإداري", title = "أمر التعيين والتصديق", status = "قيد المراجعة", uploadedAt = "2026-11-05")
                )
            )
        }
    }

    suspend fun updateUserProfile(user: UserEntity) = withContext(Dispatchers.IO) {
        userDao.updateUser(user)
    }

    suspend fun changePassword(userId: Long, oldPassword: String, newPassword: String): Result<Unit> = withContext(Dispatchers.IO) {
        val user = userDao.getUserById(userId) ?: return@withContext Result.failure(IllegalArgumentException("الحساب غير موجود"))
        if (!SecurityUtil.verifyPassword(oldPassword, user.passwordHash)) {
            return@withContext Result.failure(IllegalArgumentException("كلمة المرور الحالية غير صحيحة"))
        }
        if (newPassword.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("كلمة المرور الجديدة يجب أن تكون ٦ خانات على الأقل"))
        }
        val hash = SecurityUtil.hashPassword(newPassword)
        userDao.updatePassword(userId, hash, mustChange = false)
        Result.success(Unit)
    }

    suspend fun resetUserPasswordByAdmin(userId: Long, customPassword: String = ""): Result<String> = withContext(Dispatchers.IO) {
        val user = userDao.getUserById(userId) ?: return@withContext Result.failure(IllegalArgumentException("الحساب غير موجود"))
        val newPass = customPassword.trim().ifBlank { SecurityUtil.generateSecurePassword(10) }
        if (newPass.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("كلمة المرور يجب أن تكون ٦ خانات على الأقل"))
        }
        userDao.updatePassword(user.id, SecurityUtil.hashPassword(newPass), mustChange = true)
        Result.success(newPass)
    }

    suspend fun setUserActive(userId: Long, isActive: Boolean) = withContext(Dispatchers.IO) {
        userDao.setUserActive(userId, isActive)
    }

    suspend fun deleteUserById(userId: Long) = withContext(Dispatchers.IO) {
        userDao.deleteUserById(userId)
    }

    suspend fun refreshSalaryTimestamp(userId: Long) = withContext(Dispatchers.IO) {
        salaryDao.touchUserSalaries(userId, System.currentTimeMillis())
    }

    suspend fun upsertMonthlySalaryForUser(
        userId: Long,
        monthLabel: String,
        nominalSalary: Long,
        totalAllowances: Long,
        totalDeductions: Long,
        allowanceItems: List<SalaryBreakdownInput>,
        deductionItems: List<SalaryBreakdownInput>,
        markAsLatest: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanMonth = monthLabel.trim().ifBlank { "كانون الأول - 2026" }
        val resolvedAllowances = if (totalAllowances > 0L) totalAllowances else allowanceItems.sumOf { it.amount }
        val resolvedDeductions = if (totalDeductions > 0L) totalDeductions else deductionItems.sumOf { it.amount }
        val totalSalary = nominalSalary + resolvedAllowances
        val netSalary = (totalSalary - resolvedDeductions).coerceAtLeast(0L)

        val finalAllowItems = if (allowanceItems.isNotEmpty()) allowanceItems else if (resolvedAllowances > 0L) {
            listOf(SalaryBreakdownInput("إجمالي المخصصات", resolvedAllowances))
        } else emptyList()

        val finalDeductItems = if (deductionItems.isNotEmpty()) deductionItems else if (resolvedDeductions > 0L) {
            listOf(SalaryBreakdownInput("إجمالي الاستقطاعات", resolvedDeductions))
        } else emptyList()

        var updated = false
        db.withTransaction {
            if (markAsLatest) {
                salaryDao.clearLatestFlag(userId)
            }
            val existing = salaryDao.findByUserAndMonth(userId, cleanMonth)
            val recordId = if (existing != null) {
                updated = true
                salaryDao.updateSalaryRecord(
                    existing.copy(
                        nominalSalary = nominalSalary,
                        totalAllowances = resolvedAllowances,
                        totalSalary = totalSalary,
                        totalDeductions = resolvedDeductions,
                        netSalary = netSalary,
                        isLatest = if (markAsLatest) true else existing.isLatest,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                salaryDao.deleteLineItemsForRecord(existing.id)
                existing.id
            } else {
                salaryDao.insertSalaryRecord(
                    SalaryRecordEntity(
                        userId = userId,
                        monthLabel = cleanMonth,
                        nominalSalary = nominalSalary,
                        totalAllowances = resolvedAllowances,
                        totalSalary = totalSalary,
                        totalDeductions = resolvedDeductions,
                        netSalary = netSalary,
                        isLatest = markAsLatest,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            val entities = mutableListOf<SalaryLineItemEntity>()
            finalAllowItems.forEachIndexed { idx, item ->
                entities.add(
                    SalaryLineItemEntity(
                        salaryRecordId = recordId,
                        itemType = SalaryItemType.ALLOWANCE.name,
                        title = item.title,
                        amount = item.amount,
                        sortOrder = idx + 1
                    )
                )
            }
            finalDeductItems.forEachIndexed { idx, item ->
                entities.add(
                    SalaryLineItemEntity(
                        salaryRecordId = recordId,
                        itemType = SalaryItemType.DEDUCTION.name,
                        title = item.title,
                        amount = item.amount,
                        sortOrder = idx + 1
                    )
                )
            }
            if (entities.isNotEmpty()) {
                salaryDao.insertLineItems(entities)
            }
        }
        updated
    }

    suspend fun bulkImportMonthlySalaries(
        rows: List<ParsedSalaryRow>,
        defaultMonthLabel: String,
        sourceFileName: String,
        markAsLatest: Boolean = true
    ): Result<SalaryImportResult> = withContext(Dispatchers.IO) {
        if (rows.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("كشف الرواتب فارغ"))
        }
        val cleanDefaultMonth = defaultMonthLabel.trim().ifBlank { "كانون الأول - 2026" }
        try {
            val allUsers = userDao.getAllUsersOnce()
            val byUsername = allUsers.associateBy { SecurityUtil.sanitizeUsername(it.username) }
            val byCode = allUsers.filter { it.memberCode.isNotBlank() }.associateBy { it.memberCode.trim().lowercase() }
            val byName = allUsers.associateBy { it.fullName.trim().replace(Regex("\\s+"), " ") }

            var created = 0
            var updated = 0
            val unmatched = mutableListOf<String>()

            db.withTransaction {
                rows.forEach { row ->
                    val uKey = SecurityUtil.sanitizeUsername(row.lookupUsername)
                    val cKey = row.lookupMemberCode.trim().lowercase()
                    val nKey = row.lookupFullName.trim().replace(Regex("\\s+"), " ")

                    val matchedUser = (if (uKey.isNotBlank()) byUsername[uKey] else null)
                        ?: (if (cKey.isNotBlank()) byCode[cKey] else null)
                        ?: (if (nKey.isNotBlank()) byName[nKey] else null)

                    if (matchedUser == null) {
                        unmatched.add(row.lookupFullName.ifBlank { row.lookupUsername.ifBlank { row.lookupMemberCode } })
                        return@forEach
                    }

                    // Update optional grade/step if provided in spreadsheet
                    if (row.salaryGrade.isNotBlank() || row.salaryStep.isNotBlank()) {
                        userDao.updateUser(
                            matchedUser.copy(
                                salaryGrade = row.salaryGrade.ifBlank { matchedUser.salaryGrade },
                                salaryStep = row.salaryStep.ifBlank { matchedUser.salaryStep }
                            )
                        )
                    }

                    val targetMonth = row.monthLabel.trim().ifBlank { cleanDefaultMonth }
                    val resolvedAllowances = if (row.totalAllowances > 0L) row.totalAllowances else row.allowanceItems.sumOf { it.amount }
                    val resolvedDeductions = if (row.totalDeductions > 0L) row.totalDeductions else row.deductionItems.sumOf { it.amount }
                    val totalSalary = row.nominalSalary + resolvedAllowances
                    val netSalary = (totalSalary - resolvedDeductions).coerceAtLeast(0L)

                    if (markAsLatest) {
                        salaryDao.clearLatestFlag(matchedUser.id)
                    }
                    val existing = salaryDao.findByUserAndMonth(matchedUser.id, targetMonth)
                    val recordId = if (existing != null) {
                        updated++
                        salaryDao.updateSalaryRecord(
                            existing.copy(
                                nominalSalary = row.nominalSalary,
                                totalAllowances = resolvedAllowances,
                                totalSalary = totalSalary,
                                totalDeductions = resolvedDeductions,
                                netSalary = netSalary,
                                isLatest = if (markAsLatest) true else existing.isLatest,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                        salaryDao.deleteLineItemsForRecord(existing.id)
                        existing.id
                    } else {
                        created++
                        salaryDao.insertSalaryRecord(
                            SalaryRecordEntity(
                                userId = matchedUser.id,
                                monthLabel = targetMonth,
                                nominalSalary = row.nominalSalary,
                                totalAllowances = resolvedAllowances,
                                totalSalary = totalSalary,
                                totalDeductions = resolvedDeductions,
                                netSalary = netSalary,
                                isLatest = markAsLatest,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }

                    val items = mutableListOf<SalaryLineItemEntity>()
                    val allowList = if (row.allowanceItems.isNotEmpty()) row.allowanceItems else if (resolvedAllowances > 0L) {
                        listOf(SalaryBreakdownInput("إجمالي المخصصات", resolvedAllowances))
                    } else emptyList()
                    val deductList = if (row.deductionItems.isNotEmpty()) row.deductionItems else if (resolvedDeductions > 0L) {
                        listOf(SalaryBreakdownInput("إجمالي الاستقطاعات", resolvedDeductions))
                    } else emptyList()

                    allowList.forEachIndexed { i, it ->
                        items.add(SalaryLineItemEntity(salaryRecordId = recordId, itemType = SalaryItemType.ALLOWANCE.name, title = it.title, amount = it.amount, sortOrder = i + 1))
                    }
                    deductList.forEachIndexed { i, it ->
                        items.add(SalaryLineItemEntity(salaryRecordId = recordId, itemType = SalaryItemType.DEDUCTION.name, title = it.title, amount = it.amount, sortOrder = i + 1))
                    }
                    if (items.isNotEmpty()) {
                        salaryDao.insertLineItems(items)
                    }
                }
            }

            Result.success(
                SalaryImportResult(
                    createdCount = created,
                    updatedCount = updated,
                    unmatchedNames = unmatched,
                    monthLabel = cleanDefaultMonth,
                    sourceFileName = sourceFileName
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // News CRUD
    suspend fun saveNews(news: NewsEntity) = withContext(Dispatchers.IO) {
        if (news.id == 0L) newsDao.insertNews(news) else newsDao.updateNews(news)
    }

    suspend fun deleteNews(id: Long) = withContext(Dispatchers.IO) {
        newsDao.deleteNewsById(id)
    }

    // Videos CRUD
    suspend fun saveVideo(video: VideoEntity) = withContext(Dispatchers.IO) {
        if (video.id == 0L) mediaDao.insertVideo(video) else mediaDao.updateVideo(video)
    }

    suspend fun deleteVideo(id: Long) = withContext(Dispatchers.IO) {
        mediaDao.deleteVideoById(id)
    }

    // Gallery CRUD
    suspend fun addGalleryPhoto(photo: GalleryPhotoEntity) = withContext(Dispatchers.IO) {
        mediaDao.insertGalleryPhoto(photo)
    }

    suspend fun deleteGalleryPhoto(id: Long) = withContext(Dispatchers.IO) {
        mediaDao.deleteGalleryPhotoById(id)
    }

    // Documents CRUD
    suspend fun saveDocument(doc: DocumentEntity) = withContext(Dispatchers.IO) {
        if (doc.id == 0L) portalDao.insertDocument(doc) else portalDao.updateDocument(doc)
    }

    suspend fun deleteDocument(doc: DocumentEntity) = withContext(Dispatchers.IO) {
        portalDao.deleteDocument(doc)
    }

    // Family CRUD
    suspend fun saveFamilyMember(member: FamilyMemberEntity) = withContext(Dispatchers.IO) {
        if (member.id == 0L) portalDao.insertFamilyMember(member) else portalDao.updateFamilyMember(member)
    }

    suspend fun deleteFamilyMember(member: FamilyMemberEntity) = withContext(Dispatchers.IO) {
        portalDao.deleteFamilyMember(member)
    }

    // Services & Contact
    suspend fun submitServiceRequest(userId: Long, serviceTitle: String, notes: String) = withContext(Dispatchers.IO) {
        portalDao.insertServiceRequest(
            ServiceRequestEntity(
                userId = userId,
                serviceTitle = serviceTitle,
                notes = notes.trim()
            )
        )
    }

    suspend fun submitInquiry(name: String, email: String, subject: String, message: String) = withContext(Dispatchers.IO) {
        portalDao.insertInquiry(
            ContactInquiryEntity(
                senderName = name.trim(),
                senderEmail = email.trim(),
                subject = subject.trim(),
                message = message.trim()
            )
        )
    }

    suspend fun updateInquiryStatus(id: Long, status: String) = withContext(Dispatchers.IO) {
        portalDao.updateInquiryStatus(id, status)
    }

    suspend fun saveDeveloperProfile(profile: DeveloperProfileEntity) = withContext(Dispatchers.IO) {
        portalDao.upsertDeveloperProfile(profile.copy(id = 1))
    }
}
