package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*

@Composable
fun AdminScreen(
    currentAdminId: Long,
    users: List<UserEntity>,
    newsList: List<NewsEntity>,
    videosList: List<VideoEntity>,
    inquiries: List<ContactInquiryEntity>,
    parsedImportRows: List<ParsedAccountRow>,
    importSourceName: String,
    importProgress: BulkImportProgress,
    lastBulkResult: BulkImportResult?,
    lastSingleCred: GeneratedCredential?,
    parsedSalaryRows: List<ParsedSalaryRow>,
    salaryImportSourceName: String,
    salaryImportRunning: Boolean,
    lastSalaryImportResult: SalaryImportResult?,
    onClearSingleCred: () -> Unit,
    onCreateSingleUser: (
        fullName: String,
        username: String,
        password: String,
        role: UserRole,
        memberCode: String,
        department: String,
        jobTitle: String,
        grade: String,
        step: String
    ) -> Unit,
    onToggleUserActive: (UserEntity) -> Unit,
    onResetUserPassword: (UserEntity, (String) -> Unit) -> Unit,
    onDeleteUser: (UserEntity) -> Unit,
    onPickSpreadsheet: (android.net.Uri, String) -> Unit,
    onLoadSample500: () -> Unit,
    onCommitBulkImport: (String, Int) -> Unit,
    onClearImportPreview: () -> Unit,
    onClearLastBulkResult: () -> Unit,
    onPickSalaryFile: (android.net.Uri, String) -> Unit,
    onLoadSampleSalaries: (String) -> Unit,
    onCommitSalaryImport: (String, Boolean) -> Unit,
    onClearSalaryPreview: () -> Unit,
    onClearSalaryResult: () -> Unit,
    onSaveManualSalary: (
        userId: Long,
        monthLabel: String,
        nominal: Long,
        allowances: Long,
        deductions: Long,
        allowanceDetailsText: String,
        deductionDetailsText: String,
        markAsLatest: Boolean
    ) -> Unit,
    onSaveNews: (NewsEntity) -> Unit,
    onDeleteNews: (Long) -> Unit,
    onSaveVideo: (VideoEntity) -> Unit,
    onDeleteVideo: (Long) -> Unit,
    onUpdateInquiryStatus: (Long, String) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("المستخدمون", "استيراد Excel", "الرواتب", "الأخبار والوسائط", "الرسائل")

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var resetPasswordShown by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "لوحة مدير النظام",
            subtitle = "إدارة حصرية للحسابات والأخبار واستيراد ٥٠٠ مستخدم",
            onBack = onBack
        )

        SecondaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            text = label,
                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier.testTag("admin_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> AdminUsersTab(
                currentAdminId = currentAdminId,
                users = users,
                onCreateSingleUser = onCreateSingleUser,
                onToggleUserActive = onToggleUserActive,
                onResetPassword = { u ->
                    onResetUserPassword(u) { newPass ->
                        resetPasswordShown = u.username to newPass
                    }
                },
                onDeleteUser = onDeleteUser
            )

            1 -> AdminImportTab(
                parsedRows = parsedImportRows,
                sourceFileName = importSourceName,
                progress = importProgress,
                lastResult = lastBulkResult,
                onPickSpreadsheet = onPickSpreadsheet,
                onLoadSample500 = onLoadSample500,
                onCommitImport = onCommitBulkImport,
                onClearPreview = onClearImportPreview,
                onClearResult = onClearLastBulkResult
            )

            2 -> AdminSalariesTab(
                users = users,
                parsedRows = parsedSalaryRows,
                sourceFileName = salaryImportSourceName,
                isRunning = salaryImportRunning,
                lastResult = lastSalaryImportResult,
                onPickSalaryFile = onPickSalaryFile,
                onLoadSampleSalaries = onLoadSampleSalaries,
                onCommitImport = onCommitSalaryImport,
                onClearPreview = onClearSalaryPreview,
                onClearResult = onClearSalaryResult,
                onSaveManualSalary = onSaveManualSalary
            )

            3 -> AdminNewsTab(
                newsList = newsList,
                videosList = videosList,
                onSaveNews = onSaveNews,
                onDeleteNews = onDeleteNews,
                onSaveVideo = onSaveVideo,
                onDeleteVideo = onDeleteVideo
            )

            4 -> AdminInquiriesTab(
                inquiries = inquiries,
                onUpdateStatus = onUpdateInquiryStatus
            )
        }
    }

    lastSingleCred?.let { cred ->
        AlertDialog(
            onDismissRequest = onClearSingleCred,
            title = { Text("تم إنشاء الحساب بنجاح") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الاسم: ${cred.fullName}", fontWeight = FontWeight.Bold)
                    Text("الصفة: ${cred.role.arabicLabel}")
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("اسم المستخدم (Login): ${cred.username}", fontWeight = FontWeight.Bold)
                            Text("كلمة المرور (Password): ${cred.tempPassword}", fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        "احفظ البيانات الآن؛ كلمة المرور تُخزّن مشفّرة داخل قاعدة البيانات.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val txt = "الاسم: ${cred.fullName}\nLogin: ${cred.username}\nPassword: ${cred.tempPassword}"
                        clipboard.setText(AnnotatedString(txt))
                        Toast.makeText(context, "تم نسخ بيانات الدخول", Toast.LENGTH_SHORT).show()
                        onClearSingleCred()
                    }
                ) { Text("نسخ وإغلاق") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        sharePlainText(
                            context,
                            "بيانات الدخول - ${cred.fullName}",
                            "الاسم: ${cred.fullName}\nLogin: ${cred.username}\nPassword: ${cred.tempPassword}"
                        )
                    }
                ) { Text("مشاركة") }
            }
        )
    }

    resetPasswordShown?.let { (username, newPass) ->
        AlertDialog(
            onDismissRequest = { resetPasswordShown = null },
            title = { Text("كلمة المرور الجديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("المستخدم: @$username", fontWeight = FontWeight.Bold)
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = newPass,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString("Login: $username\nPassword: $newPass"))
                        Toast.makeText(context, "تم النسخ", Toast.LENGTH_SHORT).show()
                        resetPasswordShown = null
                    }
                ) { Text("نسخ وإغلاق") }
            }
        )
    }
}

@Composable
private fun AdminUsersTab(
    currentAdminId: Long,
    users: List<UserEntity>,
    onCreateSingleUser: (String, String, String, UserRole, String, String, String, String, String) -> Unit,
    onToggleUserActive: (UserEntity) -> Unit,
    onResetPassword: (UserEntity) -> Unit,
    onDeleteUser: (UserEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterRole by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val studentsCount = remember(users) { users.count { it.role == UserRole.STUDENT.name } }
    val employeesCount = remember(users) { users.count { it.role == UserRole.EMPLOYEE.name } }
    val activeCount = remember(users) { users.count { it.isActive } }

    val filtered = remember(users, query, filterRole) {
        users.filter { u ->
            val matchRole = filterRole == "ALL" || u.role == filterRole
            val matchQ = query.isBlank() ||
                u.fullName.contains(query, ignoreCase = true) ||
                u.username.contains(query, ignoreCase = true) ||
                u.memberCode.contains(query, ignoreCase = true) ||
                u.department.contains(query, ignoreCase = true)
            matchRole && matchQ
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminMiniStat("الإجمالي", "${users.size}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    AdminMiniStat("طلبة", "$studentsCount", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                    AdminMiniStat("موظفون", "$employeesCount", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                    AdminMiniStat("نشط", "$activeCount", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث بالاسم، Login، أو الرقم...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_users_search")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chips = listOf(
                        "ALL" to "الكل",
                        UserRole.STUDENT.name to "الطلبة",
                        UserRole.EMPLOYEE.name to "الموظفون",
                        UserRole.ADMIN.name to "المدراء"
                    )
                    items(chips) { (key, label) ->
                        FilterChip(
                            selected = filterRole == key,
                            onClick = { filterRole = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            items(filtered.take(150), key = { it.id }) { u ->
                val isSelf = u.id == currentAdminId
                val roleEnum = runCatching { UserRole.valueOf(u.role) }.getOrDefault(UserRole.STUDENT)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UserInitialsAvatar(fullName = u.fullName, modifier = Modifier.size(42.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = u.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${u.username} • ${u.memberCode.ifBlank { u.department }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                text = roleEnum.arabicLabel,
                                containerColor = when (roleEnum) {
                                    UserRole.ADMIN -> MaterialTheme.colorScheme.tertiaryContainer
                                    UserRole.EMPLOYEE -> MaterialTheme.colorScheme.secondaryContainer
                                    UserRole.STUDENT -> MaterialTheme.colorScheme.primaryContainer
                                },
                                contentColor = when (roleEnum) {
                                    UserRole.ADMIN -> MaterialTheme.colorScheme.onTertiaryContainer
                                    UserRole.EMPLOYEE -> MaterialTheme.colorScheme.onSecondaryContainer
                                    UserRole.STUDENT -> MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                        if (!isSelf) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { onToggleUserActive(u) }) {
                                    Icon(
                                        if (u.isActive) Icons.Rounded.Block else Icons.Rounded.CheckCircleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (u.isActive) "تعطيل" else "تفعيل", style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = { onResetPassword(u) }) {
                                    Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تغيير كلمة السر", style = MaterialTheme.typography.labelSmall)
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteUser(u) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الحساب", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            if (filtered.size > 150) {
                item {
                    Text(
                        text = "يتم عرض أول 150 حساباً — استخدم شريط البحث للوصول الفوري لأي حساب من بين ${filtered.size}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showCreateDialog = true },
            icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
            text = { Text("إنشاء حساب") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp)
                .testTag("admin_add_user_fab")
        )
    }

    if (showCreateDialog) {
        var fullName by remember { mutableStateOf("") }
        var username by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var memberCode by remember { mutableStateOf("") }
        var department by remember { mutableStateOf("كلية هندسة تكنولوجيا المعلومات") }
        var jobTitle by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(UserRole.STUDENT) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("إنشاء حساب مستخدم جديد") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("الاسم الكامل") }, singleLine = true)
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("اسم المستخدم (Login)") }, singleLine = true)
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("كلمة المرور (فارغ = توليد تلقائي)") }, singleLine = true)
                    OutlinedTextField(value = memberCode, onValueChange = { memberCode = it }, label = { Text("الرقم الجامعي / الوظيفي") }, singleLine = true)
                    OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("القسم / الكلية") }, singleLine = true)
                    OutlinedTextField(value = jobTitle, onValueChange = { jobTitle = it }, label = { Text("العنوان الوظيفي (اختياري)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = role == UserRole.STUDENT, onClick = { role = UserRole.STUDENT }, label = { Text("طالب") })
                        FilterChip(selected = role == UserRole.EMPLOYEE, onClick = { role = UserRole.EMPLOYEE }, label = { Text("موظف") })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateSingleUser(fullName, username, password, role, memberCode, department, jobTitle, "الرابعة", "الثالثة")
                        showCreateDialog = false
                    }
                ) { Text("إنشاء") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun AdminMiniStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminNewsTab(
    newsList: List<NewsEntity>,
    videosList: List<VideoEntity>,
    onSaveNews: (NewsEntity) -> Unit,
    onDeleteNews: (Long) -> Unit,
    onSaveVideo: (VideoEntity) -> Unit,
    onDeleteVideo: (Long) -> Unit
) {
    var editingNews by remember { mutableStateOf<NewsEntity?>(null) }
    var showNewsDialog by remember { mutableStateOf(false) }
    var showVideoDialog by remember { mutableStateOf(false) }
    var editingVideo by remember { mutableStateOf<VideoEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "إدارة الأخبار (${newsList.size})",
                    actionLabel = "+ خبر جديد",
                    onActionClick = {
                        editingNews = null
                        showNewsDialog = true
                    },
                    actionTag = "admin_add_news_button"
                )
            }
            items(newsList, key = { "n_${it.id}" }) { article ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PortalImage(
                            imageKey = article.imageKey,
                            contentDescription = article.title,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(article.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${article.source} • ${article.dateLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { editingNews = article; showNewsDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل الخبر", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDeleteNews(article.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الخبر", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader(
                    title = "إدارة الفيديوهات (${videosList.size})",
                    actionLabel = "+ فيديو جديد",
                    onActionClick = {
                        editingVideo = null
                        showVideoDialog = true
                    }
                )
            }
            items(videosList, key = { "v_${it.id}" }) { video ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PortalImage(
                            imageKey = video.thumbnailKey,
                            contentDescription = video.title,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(video.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${video.duration} • ${video.dateLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { editingVideo = video; showVideoDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل الفيديو", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDeleteVideo(video.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الفيديو", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showNewsDialog) {
        val context = LocalContext.current
        var title by remember(editingNews) { mutableStateOf(editingNews?.title ?: "") }
        var summary by remember(editingNews) { mutableStateOf(editingNews?.summary ?: "") }
        var content by remember(editingNews) { mutableStateOf(editingNews?.content ?: "") }
        var source by remember(editingNews) { mutableStateOf(editingNews?.source ?: "رئاسة الجامعة") }
        var category by remember(editingNews) { mutableStateOf(editingNews?.category ?: "أخبار الجامعة") }
        var dateLabel by remember(editingNews) { mutableStateOf(editingNews?.dateLabel ?: "2026-12-25") }
        var imageKey by remember(editingNews) { mutableStateOf(editingNews?.imageKey ?: "news_conference") }
        var isFeatured by remember(editingNews) { mutableStateOf(editingNews?.isFeatured ?: false) }

        val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                imageKey = uri.toString()
            }
        }

        AlertDialog(
            onDismissRequest = { showNewsDialog = false },
            title = { Text(if (editingNews == null) "نشر خبر جديد" else "تحديث الخبر") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الخبر") })
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("ملخص الخبر") }, minLines = 2)
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("نص الخبر الكامل") }, minLines = 3)
                    OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text("المصدر / القسم") }, singleLine = true)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("التصنيف") }, singleLine = true)
                    OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it }, label = { Text("التاريخ (YYYY-MM-DD)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Checkbox(checked = isFeatured, onCheckedChange = { isFeatured = it })
                        Text("تثبيت كخبر مميز أعلى الرئيسية")
                    }
                    OutlinedButton(
                        onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("اختيار صورة من الجهاز")
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val presets = listOf(
                            "news_conference" to "مؤتمر",
                            "news_campus" to "حرم",
                            "news_lab" to "مختبر",
                            "video_graduation" to "تخرج"
                        )
                        items(presets) { (k, label) ->
                            FilterChip(selected = imageKey == k, onClick = { imageKey = k }, label = { Text(label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSaveNews(
                                NewsEntity(
                                    id = editingNews?.id ?: 0,
                                    title = title.trim(),
                                    summary = summary.trim().ifBlank { content.take(110) },
                                    content = content.trim().ifBlank { summary.trim() },
                                    source = source.trim().ifBlank { "رئاسة الجامعة" },
                                    category = category.trim().ifBlank { "أخبار الجامعة" },
                                    dateLabel = dateLabel.trim().ifBlank { "2026-12-25" },
                                    imageKey = imageKey,
                                    isFeatured = isFeatured,
                                    publishedAt = System.currentTimeMillis()
                                )
                            )
                            showNewsDialog = false
                        }
                    }
                ) { Text(if (editingNews == null) "نشر" else "تحديث") }
            },
            dismissButton = {
                TextButton(onClick = { showNewsDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showVideoDialog) {
        var title by remember(editingVideo) { mutableStateOf(editingVideo?.title ?: "") }
        var desc by remember(editingVideo) { mutableStateOf(editingVideo?.description ?: "") }
        var duration by remember(editingVideo) { mutableStateOf(editingVideo?.duration ?: "03:00") }
        var url by remember(editingVideo) { mutableStateOf(editingVideo?.videoUrl ?: "") }
        var thumb by remember(editingVideo) { mutableStateOf(editingVideo?.thumbnailKey ?: "video_graduation") }

        AlertDialog(
            onDismissRequest = { showVideoDialog = false },
            title = { Text(if (editingVideo == null) "إضافة فيديو" else "تحديث الفيديو") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الفيديو") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("الوصف") }, minLines = 2)
                    OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("المدة (مثال 04:20)") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("رابط الفيديو (https://...)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSaveVideo(
                                VideoEntity(
                                    id = editingVideo?.id ?: 0,
                                    title = title.trim(),
                                    description = desc.trim(),
                                    duration = duration.trim().ifBlank { "02:30" },
                                    dateLabel = "2026-12-25",
                                    thumbnailKey = thumb,
                                    videoUrl = url.trim(),
                                    publishedAt = System.currentTimeMillis()
                                )
                            )
                            showVideoDialog = false
                        }
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showVideoDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun AdminInquiriesTab(
    inquiries: List<ContactInquiryEntity>,
    onUpdateStatus: (Long, String) -> Unit
) {
    if (inquiries.isEmpty()) {
        EmptyStateBox(
            icon = Icons.Rounded.MarkEmailRead,
            title = "لا توجد رسائل واردة حالياً",
            subtitle = "ستظهر هنا رسائل واستفسارات الطلبة والموظفين من تبويب تواصل."
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(inquiries, key = { it.id }) { inq ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(inq.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StatusPill(
                            text = inq.status,
                            containerColor = if (inq.status == "تم الرد") MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = if (inq.status == "تم الرد") MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Text("${inq.senderName} • ${inq.senderEmail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(inq.message, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onUpdateStatus(inq.id, "قيد المتابعة") }) { Text("قيد المتابعة") }
                        TextButton(onClick = { onUpdateStatus(inq.id, "تم الرد") }) { Text("تم الرد") }
                    }
                }
            }
        }
    }
}
