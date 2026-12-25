package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repository = PortalRepository(db)

    private val _needsAdminSetup = MutableStateFlow<Boolean?>(null)
    val needsAdminSetup: StateFlow<Boolean?> = _needsAdminSetup.asStateFlow()

    private val _currentUserId = MutableStateFlow<Long?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUserId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.observeUserById(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.MainTabs)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _selectedTab = MutableStateFlow(BottomTab.HOME)
    val selectedTab: StateFlow<BottomTab> = _selectedTab.asStateFlow()

    private val _darkTheme = MutableStateFlow(false)
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Catalog Flows
    val newsList: StateFlow<List<NewsEntity>> = repository.observeAllNews()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val videosList: StateFlow<List<VideoEntity>> = repository.observeVideos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val galleryPhotos: StateFlow<List<GalleryPhotoEntity>> = repository.observeGalleryPhotos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val colleges: StateFlow<List<CollegeEntity>> = repository.observeColleges()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val services: StateFlow<List<ServiceEntity>> = repository.observeServices()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val developerProfile: StateFlow<DeveloperProfileEntity> = repository.observeDeveloperProfile()
        .map { it ?: DeveloperProfileEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DeveloperProfileEntity())

    // User-Scoped Flows
    val userSalaries: StateFlow<List<SalaryRecordEntity>> = _currentUserId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeSalariesForUser(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedSalaryId = MutableStateFlow<Long?>(null)
    val activeSalaryRecord: StateFlow<SalaryRecordEntity?> = combine(userSalaries, _selectedSalaryId) { list, selId ->
        list.find { it.id == selId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeSalaryItems: StateFlow<List<SalaryLineItemEntity>> = activeSalaryRecord
        .flatMapLatest { rec -> if (rec == null) flowOf(emptyList()) else repository.observeLineItems(rec.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userDocuments: StateFlow<List<DocumentEntity>> = _currentUserId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeDocuments(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userFamily: StateFlow<List<FamilyMemberEntity>> = _currentUserId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeFamily(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userServiceRequests: StateFlow<List<ServiceRequestEntity>> = _currentUserId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeMyRequests(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Admin Flows (UI only renders when isAdmin)
    val allUsers: StateFlow<List<UserEntity>> = currentUser
        .flatMapLatest { user ->
            if (user?.role == UserRole.ADMIN.name) repository.observeAllUsers() else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalUserCount: StateFlow<Int> = repository.observeUserCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val inquiries: StateFlow<List<ContactInquiryEntity>> = currentUser
        .flatMapLatest { user ->
            if (user?.role == UserRole.ADMIN.name) repository.observeInquiries() else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Bulk Excel Import State
    private val _parsedImportRows = MutableStateFlow<List<ParsedAccountRow>>(emptyList())
    val parsedImportRows: StateFlow<List<ParsedAccountRow>> = _parsedImportRows.asStateFlow()

    private val _importSourceName = MutableStateFlow("")
    val importSourceName: StateFlow<String> = _importSourceName.asStateFlow()

    private val _importProgress = MutableStateFlow(BulkImportProgress())
    val importProgress: StateFlow<BulkImportProgress> = _importProgress.asStateFlow()

    private val _lastBulkResult = MutableStateFlow<BulkImportResult?>(null)
    val lastBulkResult: StateFlow<BulkImportResult?> = _lastBulkResult.asStateFlow()

    private val _lastGeneratedSingleCred = MutableStateFlow<GeneratedCredential?>(null)
    val lastGeneratedSingleCred: StateFlow<GeneratedCredential?> = _lastGeneratedSingleCred.asStateFlow()

    // Monthly Salary Excel Import State
    private val _parsedSalaryRows = MutableStateFlow<List<ParsedSalaryRow>>(emptyList())
    val parsedSalaryRows: StateFlow<List<ParsedSalaryRow>> = _parsedSalaryRows.asStateFlow()

    private val _salaryImportSourceName = MutableStateFlow("")
    val salaryImportSourceName: StateFlow<String> = _salaryImportSourceName.asStateFlow()

    private val _salaryImportRunning = MutableStateFlow(false)
    val salaryImportRunning: StateFlow<Boolean> = _salaryImportRunning.asStateFlow()

    private val _lastSalaryImportResult = MutableStateFlow<SalaryImportResult?>(null)
    val lastSalaryImportResult: StateFlow<SalaryImportResult?> = _lastSalaryImportResult.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureCatalogSeeded()
            _needsAdminSetup.value = !repository.hasAdminAccount()
        }
    }

    private fun isAdmin(): Boolean = currentUser.value?.role == UserRole.ADMIN.name

    private fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun toggleDarkTheme() {
        _darkTheme.value = !_darkTheme.value
    }

    fun navigateTo(screen: AppScreen) {
        if (screen is AppScreen.Admin && !isAdmin()) {
            showMessage("هذه الصفحة مخصصة لمدير النظام فقط")
            return
        }
        _currentScreen.value = screen
    }

    fun selectTab(tab: BottomTab) {
        _selectedTab.value = tab
        _currentScreen.value = AppScreen.MainTabs
    }

    fun goBackHome() {
        _currentScreen.value = AppScreen.MainTabs
    }

    fun observeNewsDetail(id: Long): Flow<NewsEntity?> = repository.observeNewsById(id)

    // AUTH
    fun setupInitialAdmin(username: String, password: String, fullName: String, jobTitle: String, email: String) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            repository.claimInitialAdmin(username, password, fullName, jobTitle, email)
                .onSuccess { user ->
                    _needsAdminSetup.value = false
                    _currentUserId.value = user.id
                    _selectedTab.value = BottomTab.HOME
                    _currentScreen.value = AppScreen.MainTabs
                    showMessage("تم إعداد حساب مدير النظام بنجاح")
                }
                .onFailure { err ->
                    _authError.value = err.message ?: "تعذر إنشاء حساب المدير"
                }
            _authLoading.value = false
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            repository.authenticate(username, password)
                .onSuccess { user ->
                    _currentUserId.value = user.id
                    _selectedSalaryId.value = null
                    _selectedTab.value = BottomTab.HOME
                    _currentScreen.value = AppScreen.MainTabs
                    showMessage("مرحباً بك، ${user.fullName}")
                }
                .onFailure { err ->
                    _authError.value = err.message ?: "فشل تسجيل الدخول"
                }
            _authLoading.value = false
        }
    }

    fun logout() {
        _currentUserId.value = null
        _selectedSalaryId.value = null
        _lastBulkResult.value = null
        _parsedImportRows.value = emptyList()
        _currentScreen.value = AppScreen.MainTabs
        _selectedTab.value = BottomTab.HOME
        _authError.value = null
    }

    // PROFILE / SALARY / DOCS / FAMILY
    fun updateProfile(
        fullName: String,
        email: String,
        phone: String,
        address: String,
        maritalStatus: String
    ) {
        val current = currentUser.value ?: return
        if (fullName.trim().length < 2) {
            showMessage("يرجى إدخال الاسم الكامل")
            return
        }
        viewModelScope.launch {
            repository.updateUserProfile(
                current.copy(
                    fullName = fullName.trim(),
                    email = email.trim(),
                    phone = phone.trim(),
                    address = address.trim(),
                    maritalStatus = maritalStatus.trim().ifBlank { current.maritalStatus }
                )
            )
            showMessage("تم حفظ التعديلات الشخصية بنجاح")
        }
    }

    fun changeOwnPassword(oldPass: String, newPass: String, onSuccess: () -> Unit) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            repository.changePassword(uid, oldPass, newPass)
                .onSuccess {
                    showMessage("تم تحديث كلمة المرور بنجاح")
                    onSuccess()
                }
                .onFailure { err ->
                    showMessage(err.message ?: "تعذر تغيير كلمة المرور")
                }
        }
    }

    fun selectSalaryRecord(recordId: Long) {
        _selectedSalaryId.value = recordId
    }

    fun refreshSalaries() {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            repository.refreshSalaryTimestamp(uid)
            showMessage("تم تحديث بيانات الراتب")
        }
    }

    fun saveDocument(doc: DocumentEntity) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            repository.saveDocument(doc.copy(userId = uid))
            showMessage("تم حفظ المستمسك الشخصي")
        }
    }

    fun deleteDocument(doc: DocumentEntity) {
        val uid = _currentUserId.value ?: return
        if (doc.userId != uid) return
        viewModelScope.launch {
            repository.deleteDocument(doc)
            showMessage("تم حذف المستمسك")
        }
    }

    fun saveFamilyMember(member: FamilyMemberEntity) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            repository.saveFamilyMember(member.copy(userId = uid))
            showMessage("تم حفظ بيانات فرد العائلة")
        }
    }

    fun deleteFamilyMember(member: FamilyMemberEntity) {
        val uid = _currentUserId.value ?: return
        if (member.userId != uid) return
        viewModelScope.launch {
            repository.deleteFamilyMember(member)
            showMessage("تم حذف السجل")
        }
    }

    fun submitServiceRequest(serviceTitle: String, notes: String) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            repository.submitServiceRequest(uid, serviceTitle, notes)
            showMessage("تم إرسال طلب: $serviceTitle")
        }
    }

    fun submitInquiry(name: String, email: String, subject: String, message: String, onSuccess: () -> Unit) {
        if (name.isBlank() || message.isBlank()) {
            showMessage("يرجى إدخال الاسم ونص الرسالة")
            return
        }
        viewModelScope.launch {
            repository.submitInquiry(name, email, subject.ifBlank { "استفسار عام" }, message)
            showMessage("تم استلام رسالتك بنجاح")
            onSuccess()
        }
    }

    // ADMIN ACTIONS (guarded by isAdmin())
    fun createSingleUser(
        fullName: String,
        username: String,
        password: String,
        role: UserRole,
        memberCode: String,
        department: String,
        jobTitle: String,
        salaryGrade: String,
        salaryStep: String
    ) {
        if (!isAdmin()) {
            showMessage("غير مصرح لك بإنشاء حسابات")
            return
        }
        viewModelScope.launch {
            repository.createSingleUserByAdmin(
                fullName, username, password, role, memberCode, department, jobTitle, salaryGrade, salaryStep
            ).onSuccess { cred ->
                _lastGeneratedSingleCred.value = cred
                showMessage("تم إنشاء حساب ${cred.fullName} بنجاح")
            }.onFailure { err ->
                showMessage(err.message ?: "تعذر إنشاء الحساب")
            }
        }
    }

    fun clearSingleCredDialog() {
        _lastGeneratedSingleCred.value = null
    }

    fun resetUserPassword(user: UserEntity, onResult: (String) -> Unit) {
        if (!isAdmin()) return
        viewModelScope.launch {
            repository.resetUserPasswordByAdmin(user.id)
                .onSuccess { newPass ->
                    onResult(newPass)
                    showMessage("تم إعادة تعيين كلمة مرور ${user.fullName}")
                }
                .onFailure { err ->
                    showMessage(err.message ?: "تعذر إعادة تعيين كلمة المرور")
                }
        }
    }

    fun toggleUserActive(user: UserEntity) {
        if (!isAdmin()) return
        if (user.id == _currentUserId.value) {
            showMessage("لا يمكنك تعطيل حساب المدير الحالي")
            return
        }
        viewModelScope.launch {
            repository.setUserActive(user.id, !user.isActive)
            showMessage(if (!user.isActive) "تم تفعيل الحساب" else "تم تعطيل الحساب")
        }
    }

    fun deleteUser(user: UserEntity) {
        if (!isAdmin()) return
        if (user.id == _currentUserId.value) {
            showMessage("لا يمكنك حذف حسابك الحالي")
            return
        }
        viewModelScope.launch {
            repository.deleteUserById(user.id)
            showMessage("تم حذف الحساب")
        }
    }

    // EXCEL / BULK 500 IMPORT
    fun parseSpreadsheetFile(uri: Uri, displayName: String) {
        if (!isAdmin()) return
        viewModelScope.launch {
            _importProgress.value = BulkImportProgress(isRunning = true, phase = "جاري قراءة ملف $displayName...")
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                ExcelImportUtil.parseSpreadsheetUri(getApplication(), uri, displayName)
            }
            _importProgress.value = BulkImportProgress(isRunning = false)
            result.onSuccess { rows ->
                if (rows.isEmpty()) {
                    showMessage("الملف لا يحتوي على صفوف صالحة")
                } else {
                    _parsedImportRows.value = rows
                    _importSourceName.value = displayName
                    _lastBulkResult.value = null
                    showMessage("تمت قراءة ${rows.size} اسم جاهز لإنشاء الحسابات")
                }
            }.onFailure { err ->
                showMessage("خطأ في قراءة الملف: ${err.message}")
            }
        }
    }

    fun loadSample500Students() {
        if (!isAdmin()) return
        viewModelScope.launch {
            val sample = ExcelImportUtil.generateSample500Students(500)
            _parsedImportRows.value = sample
            _importSourceName.value = "students_500_sample.xlsx"
            _lastBulkResult.value = null
            showMessage("تم تجهيز جدول تجريبي لـ 500 طالب للمعاينة والإنشاء")
        }
    }

    fun clearImportPreview() {
        _parsedImportRows.value = emptyList()
        _importSourceName.value = ""
    }

    fun commitBulkImport(usernamePrefix: String, passwordLength: Int) {
        if (!isAdmin()) {
            showMessage("هذه العملية مخصصة لمدير النظام فقط")
            return
        }
        val rows = _parsedImportRows.value
        if (rows.isEmpty()) {
            showMessage("يرجى رفع ملف Excel أو تحميل القائمة أولاً")
            return
        }
        viewModelScope.launch {
            _importProgress.value = BulkImportProgress(
                isRunning = true,
                current = 0,
                total = rows.size,
                phase = "جاري تجهيز الحسابات..."
            )
            repository.bulkCreateUsers(
                rows = rows,
                usernamePrefix = usernamePrefix,
                passwordLength = passwordLength,
                sourceFileName = _importSourceName.value,
                onProgress = { curr, tot, phase ->
                    _importProgress.value = BulkImportProgress(
                        isRunning = true,
                        current = curr,
                        total = tot,
                        phase = phase
                    )
                }
            ).onSuccess { result ->
                _lastBulkResult.value = result
                _parsedImportRows.value = emptyList()
                showMessage("تم إنشاء ${result.createdCredentials.size} حساب بنجاح!")
            }.onFailure { err ->
                showMessage(err.message ?: "فشل الاستيراد الجماعي")
            }
            _importProgress.value = BulkImportProgress(isRunning = false)
        }
    }

    fun clearLastBulkResult() {
        _lastBulkResult.value = null
    }

    // NEWS & MEDIA ADMIN CRUD
    fun saveNews(news: NewsEntity) {
        if (!isAdmin()) {
            showMessage("نشر وتعديل الأخبار متاح لمدير النظام فقط")
            return
        }
        viewModelScope.launch {
            repository.saveNews(news)
            showMessage(if (news.id == 0L) "تم نشر الخبر بنجاح" else "تم تحديث الخبر بنجاح")
        }
    }

    fun deleteNews(id: Long) {
        if (!isAdmin()) return
        viewModelScope.launch {
            repository.deleteNews(id)
            showMessage("تم حذف الخبر")
        }
    }

    fun saveVideo(video: VideoEntity) {
        if (!isAdmin()) return
        viewModelScope.launch {
            repository.saveVideo(video)
            showMessage(if (video.id == 0L) "تم إضافة الفيديو بنجاح" else "تم تحديث الفيديو بنجاح")
        }
    }

    fun deleteVideo(id: Long) {
        if (!isAdmin()) return
        viewModelScope.launch {
            repository.deleteVideo(id)
            showMessage("تم حذف الفيديو")
        }
    }

    fun updateInquiryStatus(id: Long, status: String) {
        if (!isAdmin()) return
        viewModelScope.launch {
            repository.updateInquiryStatus(id, status)
            showMessage("تم تحديث حالة الرسالة")
        }
    }

    // ADMIN MONTHLY SALARY MANAGEMENT & EXCEL IMPORT
    fun parseSalarySpreadsheetFile(uri: Uri, displayName: String) {
        if (!isAdmin()) return
        viewModelScope.launch {
            _salaryImportRunning.value = true
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                ExcelImportUtil.parseSalarySpreadsheetUri(getApplication(), uri, displayName)
            }
            _salaryImportRunning.value = false
            result.onSuccess { rows ->
                if (rows.isEmpty()) {
                    showMessage("كشف الرواتب لا يحتوي على صفوف صالحة")
                } else {
                    _parsedSalaryRows.value = rows
                    _salaryImportSourceName.value = displayName
                    _lastSalaryImportResult.value = null
                    showMessage("تمت قراءة ${rows.size} راتب جاهز للتحديث")
                }
            }.onFailure { err ->
                showMessage("خطأ في قراءة كشف الرواتب: ${err.message}")
            }
        }
    }

    fun loadSampleMonthlySalaries(monthLabel: String) {
        if (!isAdmin()) return
        val staff = allUsers.value.filter { it.role != UserRole.STUDENT.name }
        if (staff.isEmpty()) {
            showMessage("لا يوجد موظفون أو مدراء بعد")
            return
        }
        val cleanMonth = monthLabel.trim().ifBlank { "كانون الأول - 2026" }
        val sampleRows = staff.mapIndexed { idx, user ->
            val nominal = if (user.role == UserRole.ADMIN.name) 525_000L else 480_000L
            val allow = if (user.role == UserRole.ADMIN.name) 840_000L else 620_000L
            val deduct = if (user.role == UserRole.ADMIN.name) 100_420L else 84_500L
            ParsedSalaryRow(
                rowNumber = idx + 2,
                lookupUsername = user.username,
                lookupMemberCode = user.memberCode,
                lookupFullName = user.fullName,
                monthLabel = cleanMonth,
                nominalSalary = nominal,
                totalAllowances = allow,
                totalDeductions = deduct,
                allowanceItems = listOf(
                    SalaryBreakdownInput("مخصصات شهادة", (allow * 0.28).toLong()),
                    SalaryBreakdownInput("مخصصات جامعية", (allow * 0.62).toLong()),
                    SalaryBreakdownInput("مخصصات موقع وخطورة", allow - (allow * 0.28).toLong() - (allow * 0.62).toLong())
                ),
                deductionItems = listOf(
                    SalaryBreakdownInput("حماية اجتماعية", 1_312L),
                    SalaryBreakdownInput("ض_ص 1%", (deduct * 0.14).toLong()),
                    SalaryBreakdownInput("تقاعد 10%", (nominal * 0.10).toLong()),
                    SalaryBreakdownInput("استقطاعات أخرى", (deduct - 1_312L - (deduct * 0.14).toLong() - (nominal * 0.10).toLong()).coerceAtLeast(0L))
                )
            )
        }
        _parsedSalaryRows.value = sampleRows
        _salaryImportSourceName.value = "sample_salaries.xlsx"
        _lastSalaryImportResult.value = null
        showMessage("تم تجهيز كشف تجريبي لـ ${sampleRows.size} موظف")
    }

    fun commitSalaryImport(defaultMonthLabel: String, markAsLatest: Boolean = true) {
        if (!isAdmin()) {
            showMessage("تحديث الرواتب متاح لمدير النظام فقط")
            return
        }
        val rows = _parsedSalaryRows.value
        if (rows.isEmpty()) return
        viewModelScope.launch {
            _salaryImportRunning.value = true
            repository.bulkImportMonthlySalaries(
                rows = rows,
                defaultMonthLabel = defaultMonthLabel,
                sourceFileName = _salaryImportSourceName.value,
                markAsLatest = markAsLatest
            ).onSuccess { res ->
                _lastSalaryImportResult.value = res
                _parsedSalaryRows.value = emptyList()
                showMessage("تم إضافة ${res.createdCount} وتحديث ${res.updatedCount} راتب بنجاح")
            }.onFailure { err ->
                showMessage(err.message ?: "تعذر تحديث الرواتب")
            }
            _salaryImportRunning.value = false
        }
    }

    fun saveManualMonthlySalary(
        userId: Long,
        monthLabel: String,
        nominalSalary: Long,
        totalAllowances: Long,
        totalDeductions: Long,
        allowanceDetailsText: String,
        deductionDetailsText: String,
        markAsLatest: Boolean = true
    ) {
        if (!isAdmin()) {
            showMessage("تعديل الرواتب متاح لمدير النظام فقط")
            return
        }
        if (nominalSalary <= 0L) {
            showMessage("يرجى إدخال قيمة الراتب الاسمي بشكل صحيح")
            return
        }
        viewModelScope.launch {
            val allowItems = ExcelImportUtil.parseBreakdownText(allowanceDetailsText)
            val deductItems = ExcelImportUtil.parseBreakdownText(deductionDetailsText)
            val updated = repository.upsertMonthlySalaryForUser(
                userId = userId,
                monthLabel = monthLabel,
                nominalSalary = nominalSalary,
                totalAllowances = totalAllowances,
                totalDeductions = totalDeductions,
                allowanceItems = allowItems,
                deductionItems = deductItems,
                markAsLatest = markAsLatest
            )
            showMessage(if (updated) "تم تحديث راتب الشهر ($monthLabel)" else "تم إضافة راتب الشهر الجديد ($monthLabel)")
        }
    }

    fun clearSalaryImportPreview() {
        _parsedSalaryRows.value = emptyList()
        _salaryImportSourceName.value = ""
    }

    fun clearSalaryImportResult() {
        _lastSalaryImportResult.value = null
    }

    // Developer profile update (editable by Admin or directly on About page when admin)
    fun saveDeveloperProfile(profile: DeveloperProfileEntity) {
        if (!isAdmin()) {
            showMessage("تعديل بيانات صفحة عن التطبيق متاح لمدير النظام")
            return
        }
        viewModelScope.launch {
            repository.saveDeveloperProfile(profile)
            showMessage("تم حفظ بيانات المطور وصورته بنجاح")
        }
    }

    fun updateDeveloperPhoto(photoUri: String) {
        if (!isAdmin()) {
            showMessage("تحديث صورة المطور متاح لمدير النظام فقط")
            return
        }
        viewModelScope.launch {
            val current = developerProfile.value
            repository.saveDeveloperProfile(current.copy(photoUri = photoUri))
            showMessage("تم تحديث الصورة الشخصية بنجاح")
        }
    }
}
