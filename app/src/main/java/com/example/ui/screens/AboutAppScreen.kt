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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DeveloperProfileEntity
import com.example.ui.components.*

@Composable
fun AboutAppScreen(
    profile: DeveloperProfileEntity,
    isAdmin: Boolean,
    onUpdatePhoto: (String) -> Unit,
    onSaveProfile: (DeveloperProfileEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showEditDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onUpdatePhoto(uri.toString())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "عن التطبيق والمطور",
            subtitle = "التواصل للتعديل والتطوير المستمر",
            onBack = onBack,
            trailing = {
                if (isAdmin) {
                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                            .testTag("about_edit_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل بيانات المطور", tint = Color.White)
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Developer Hero Portrait Card
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(26.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .clip(CircleShape)
                                .border(3.dp, MaterialTheme.colorScheme.tertiary, CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .let {
                                    if (isAdmin) {
                                        it.clickable {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    } else it
                                }
                                .testTag("developer_photo_frame"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (profile.photoUri.isNotBlank()) {
                                AsyncImage(
                                    model = profile.photoUri,
                                    contentDescription = "صورة المطور ${profile.fullName}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Person,
                                        contentDescription = "صورة المطور",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(54.dp)
                                    )
                                    if (isAdmin) {
                                        Text(
                                            text = "اضغط لإضافة صورتك",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        if (isAdmin) {
                            IconButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .offset(x = 4.dp, y = 4.dp)
                                    .background(MaterialTheme.colorScheme.secondary, CircleShape)
                                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                    .testTag("developer_pick_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = "اختيار صورة المطور من الجهاز",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = profile.fullName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    StatusPill(
                        text = profile.title,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )

                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Contact for further modifications & development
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Handshake, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text(
                            text = "التواصل للتعديل والتطوير",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Email Action Row
                    DeveloperContactCard(
                        icon = Icons.Rounded.Email,
                        title = "البريد الإلكتروني المباشر",
                        value = profile.email.ifBlank { "hwisam333@gmail.com" },
                        accent = MaterialTheme.colorScheme.primary,
                        onPrimaryClick = {
                            val mail = profile.email.ifBlank { "hwisam333@gmail.com" }
                            openSafeExternalLink(context, "mailto:$mail?subject=طلب تطوير وتعديل تطبيق جامعة وسام")
                        },
                        onCopy = {
                            val mail = profile.email.ifBlank { "hwisam333@gmail.com" }
                            clipboard.setText(AnnotatedString(mail))
                            Toast.makeText(context, "تم نسخ البريد الإلكتروني", Toast.LENGTH_SHORT).show()
                        }
                    )

                    // Phone Action Row (if configured by developer/admin)
                    if (profile.phone.isNotBlank()) {
                        DeveloperContactCard(
                            icon = Icons.Rounded.Call,
                            title = "الاتصال الهاتفي",
                            value = profile.phone,
                            accent = MaterialTheme.colorScheme.secondary,
                            onPrimaryClick = {
                                val cleaned = profile.phone.filter { it.isDigit() || it == '+' }
                                openSafeExternalLink(context, "tel:$cleaned")
                            },
                            onCopy = {
                                clipboard.setText(AnnotatedString(profile.phone))
                                Toast.makeText(context, "تم نسخ رقم الهاتف", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    // WhatsApp Action Row
                    if (profile.whatsapp.isNotBlank()) {
                        DeveloperContactCard(
                            icon = Icons.Rounded.Chat,
                            title = "واتساب",
                            value = profile.whatsapp,
                            accent = MaterialTheme.colorScheme.tertiary,
                            onPrimaryClick = {
                                val digits = profile.whatsapp.filter { it.isDigit() }
                                openSafeExternalLink(context, "https://wa.me/$digits")
                            },
                            onCopy = {
                                clipboard.setText(AnnotatedString(profile.whatsapp))
                                Toast.makeText(context, "تم نسخ رقم الواتساب", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    if (isAdmin && profile.phone.isBlank() && profile.whatsapp.isBlank()) {
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("إضافة رقم الهاتف / واتساب للتواصل")
                        }
                    }

                    Button(
                        onClick = {
                            val mail = profile.email.ifBlank { "hwisam333@gmail.com" }
                            openSafeExternalLink(context, "mailto:$mail?subject=تطوير وتعديل تطبيق جامعة وسام")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("about_contact_email_button")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("راسلني لتطوير التطبيق الآن")
                    }
                }
            }

            // App Specifications Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "معلومات التطبيق",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    AppFeatureRow(icon = Icons.Rounded.Verified, text = "الإصدار: ${profile.appVersion} — تطبيق جامعة وسام الرقمي")
                    AppFeatureRow(icon = Icons.Rounded.Security, text = "تشفير كامل لكلمات المرور (PBKDF2) وحسابات حصرية عبر مدير النظام")
                    AppFeatureRow(icon = Icons.Rounded.TableView, text = "استيراد جماعي لـ 500+ حساب طالب/موظف عبر ملفات Excel (.xlsx / .csv)")
                    AppFeatureRow(icon = Icons.Rounded.Newspaper, text = "نشر وتحديث الأخبار والفيديوهات مباشرة من لوحة الإدارة")
                }
            }
        }
    }

    if (showEditDialog) {
        var name by remember(profile) { mutableStateOf(profile.fullName) }
        var title by remember(profile) { mutableStateOf(profile.title) }
        var bio by remember(profile) { mutableStateOf(profile.bio) }
        var email by remember(profile) { mutableStateOf(profile.email) }
        var phone by remember(profile) { mutableStateOf(profile.phone) }
        var whatsapp by remember(profile) { mutableStateOf(profile.whatsapp) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("تعديل بيانات صفحة عن التطبيق") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("الصفة / المسمى الوظيفي") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, singleLine = true)
                    OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("رقم الواتساب (مع رمز الدولة مثل 964...)") }, singleLine = true)
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("نبذة عن المطور") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProfile(
                            profile.copy(
                                fullName = name.trim().ifBlank { profile.fullName },
                                title = title.trim(),
                                email = email.trim(),
                                phone = phone.trim(),
                                whatsapp = whatsapp.trim(),
                                bio = bio.trim()
                            )
                        )
                        showEditDialog = false
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun DeveloperContactCard(
    icon: ImageVector,
    title: String,
    value: String,
    accent: Color,
    onPrimaryClick: () -> Unit,
    onCopy: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPrimaryClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AppFeatureRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}
