package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.DocumentEntity
import com.example.data.FamilyMemberEntity
import com.example.data.UserEntity
import com.example.data.UserRole
import com.example.ui.components.*

@Composable
fun ProfileScreen(
    user: UserEntity,
    onUpdateProfile: (fullName: String, email: String, phone: String, address: String, maritalStatus: String) -> Unit,
    onChangePassword: (oldPass: String, newPass: String, onSuccess: () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    var fullName by remember(user.id) { mutableStateOf(user.fullName) }
    var email by remember(user.id) { mutableStateOf(user.email) }
    var phone by remember(user.id) { mutableStateOf(user.phone) }
    var address by remember(user.id) { mutableStateOf(user.address) }
    var maritalStatus by remember(user.id) { mutableStateOf(user.maritalStatus) }
    var showPasswordDialog by remember { mutableStateOf(false) }

    val roleLabel = runCatching { UserRole.valueOf(user.role).arabicLabel }.getOrDefault("مستخدم")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "الملف الشخصي",
            subtitle = "تعديل البيانات الشخصية",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Identity summary card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    UserInitialsAvatar(
                        fullName = user.fullName,
                        modifier = Modifier.size(62.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(user.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(user.department.ifBlank { user.jobTitle }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(roleLabel, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                            StatusPill("@${user.username}", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("البيانات الأساسية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("الاسم الكامل") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("البريد الإلكتروني") },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رقم الهاتف") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("العنوان") },
                        leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = maritalStatus,
                        onValueChange = { maritalStatus = it },
                        label = { Text("الحالة الاجتماعية") },
                        leadingIcon = { Icon(Icons.Rounded.FavoriteBorder, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { onUpdateProfile(fullName, email, phone, address, maritalStatus) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("profile_save_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("حفظ التعديلات")
                    }
                }
            }

            OutlinedButton(
                onClick = { showPasswordDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_change_password_button")
            ) {
                Icon(Icons.Rounded.LockReset, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("تغيير كلمة المرور")
            }
        }
    }

    if (showPasswordDialog) {
        var oldPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }
        var localError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("تغيير كلمة المرور") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (localError != null) {
                        Text(localError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = oldPass,
                        onValueChange = { oldPass = it; localError = null },
                        label = { Text("كلمة المرور الحالية") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it; localError = null },
                        label = { Text("كلمة المرور الجديدة") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = { confirmPass = it; localError = null },
                        label = { Text("تأكيد كلمة المرور الجديدة") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPass != confirmPass) {
                            localError = "كلمة المرور الجديدة غير متطابقة"
                        } else {
                            onChangePassword(oldPass, newPass) { showPasswordDialog = false }
                        }
                    }
                ) { Text("تحديث") }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun DocumentsScreen(
    documents: List<DocumentEntity>,
    onSaveDocument: (DocumentEntity) -> Unit,
    onDeleteDocument: (DocumentEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var docType by remember { mutableStateOf("البطاقة الوطنية الموحدة") }
    var docTitle by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf("") }
    var pickedFileName by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            pickedUri = uri.toString()
            pickedFileName = uri.lastPathSegment?.substringAfterLast('/') ?: "مستند_مرفق"
            showAddDialog = true
        }
    }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "المستمسكات الشخصية",
                subtitle = "رفع وتحديث الوثائق الرسمية",
                onBack = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    pickedUri = ""
                    pickedFileName = ""
                    docTitle = ""
                    showAddDialog = true
                },
                icon = { Icon(Icons.Rounded.UploadFile, contentDescription = null) },
                text = { Text("إضافة مستمسك") },
                modifier = Modifier.testTag("documents_add_fab")
            )
        }
    ) { padding ->
        if (documents.isEmpty()) {
            EmptyStateBox(
                icon = Icons.Rounded.FolderShared,
                title = "لا توجد مستمسكات مرفوعة",
                subtitle = "اضغط على زر إضافة مستمسك لرفع البطاقة الوطنية أو بطاقة السكن أو الشهادات.",
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(documents, key = { it.id }) { doc ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(doc.docType, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(doc.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatusPill(
                                        text = doc.status,
                                        containerColor = if (doc.status == "معتمد") MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = if (doc.status == "معتمد") MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(doc.uploadedAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { onDeleteDocument(doc) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف المستمسك", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("رفع مستمسك رسمي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = docType,
                        onValueChange = { docType = it },
                        label = { Text("نوع المستمسك") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = docTitle,
                        onValueChange = { docTitle = it },
                        label = { Text("الوصف / الملاحظات") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { filePicker.launch(arrayOf("image/*", "application/pdf")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(pickedFileName.ifBlank { "اختيار صورة أو ملف PDF" })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (docType.isNotBlank()) {
                            onSaveDocument(
                                DocumentEntity(
                                    userId = 0,
                                    docType = docType.trim(),
                                    title = docTitle.ifBlank { pickedFileName.ifBlank { "نسخة إلكترونية" } },
                                    fileUri = pickedUri,
                                    fileName = pickedFileName,
                                    status = "قيد المراجعة",
                                    uploadedAt = "2026-12-25"
                                )
                            )
                            showAddDialog = false
                        }
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun FamilyScreen(
    members: List<FamilyMemberEntity>,
    onSaveMember: (FamilyMemberEntity) -> Unit,
    onDeleteMember: (FamilyMemberEntity) -> Unit,
    onBack: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<FamilyMemberEntity?>(null) }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "إدارة العائلة",
                subtitle = "معلومات الزوج/الزوجة والأطفال",
                onBack = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editing = null
                    showAddDialog = true
                },
                icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                text = { Text("إضافة فرد") },
                modifier = Modifier.testTag("family_add_fab")
            )
        }
    ) { padding ->
        if (members.isEmpty()) {
            EmptyStateBox(
                icon = Icons.Rounded.FamilyRestroom,
                title = "لم يتم إضافة أفراد العائلة بعد",
                subtitle = "أضف بيانات الزوج/الزوجة والأطفال لاحتساب مخصصات الإعالة والوثائق الرسمية.",
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(members, key = { it.id }) { m ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            UserInitialsAvatar(
                                fullName = m.fullName,
                                modifier = Modifier.size(46.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(m.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${m.relationship} • ${m.birthDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (m.occupationOrSchool.isNotBlank()) {
                                    Text(m.occupationOrSchool, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                            IconButton(onClick = { editing = m; showAddDialog = true }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "تعديل", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onDeleteMember(m) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember(editing) { mutableStateOf(editing?.fullName ?: "") }
        var relationship by remember(editing) { mutableStateOf(editing?.relationship ?: "ابن") }
        var birthDate by remember(editing) { mutableStateOf(editing?.birthDate ?: "2018-01-01") }
        var occupation by remember(editing) { mutableStateOf(editing?.occupationOrSchool ?: "") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (editing == null) "إضافة فرد عائلة" else "تعديل بيانات فرد العائلة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم الكامل") }, singleLine = true)
                    OutlinedTextField(value = relationship, onValueChange = { relationship = it }, label = { Text("صلة القرابة (زوج/زوجة/ابن/ابنة)") }, singleLine = true)
                    OutlinedTextField(value = birthDate, onValueChange = { birthDate = it }, label = { Text("تاريخ التولد (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = occupation, onValueChange = { occupation = it }, label = { Text("العمل أو المرحلة الدراسية") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveMember(
                                FamilyMemberEntity(
                                    id = editing?.id ?: 0,
                                    userId = editing?.userId ?: 0,
                                    fullName = name.trim(),
                                    relationship = relationship.trim().ifBlank { "ابن" },
                                    birthDate = birthDate.trim(),
                                    occupationOrSchool = occupation.trim()
                                )
                            )
                            showAddDialog = false
                        }
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
