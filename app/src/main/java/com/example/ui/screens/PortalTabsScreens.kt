package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.components.*

@Composable
fun GalleryScreen(
    photos: List<GalleryPhotoEntity>,
    onOpenDrawer: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("الكل") }
    var activePhoto by remember { mutableStateOf<GalleryPhotoEntity?>(null) }

    val categories = remember(photos) {
        listOf("الكل") + photos.map { it.category }.distinct()
    }
    val filtered = remember(photos, selectedCategory) {
        if (selectedCategory == "الكل") photos else photos.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PortalTabHeader(
            title = "معرض الصور",
            subtitle = "أبرز الفعاليات والأنشطة الجامعية",
            onOpenDrawer = onOpenDrawer
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) }
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.id }) { photo ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { activePhoto = photo }
                ) {
                    PortalImage(
                        imageKey = photo.imageKey,
                        contentDescription = photo.title,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                                    startY = 90f
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = photo.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = photo.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }

    activePhoto?.let { photo ->
        Dialog(onDismissRequest = { activePhoto = null }) {
            Card(shape = RoundedCornerShape(22.dp)) {
                Column {
                    PortalImage(
                        imageKey = photo.imageKey,
                        contentDescription = photo.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                    )
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = photo.category,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(photo.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("التاريخ: ${photo.dateLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { activePhoto = null }, modifier = Modifier.align(Alignment.End)) {
                            Text("إغلاق")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ServicesScreen(
    services: List<ServiceEntity>,
    myRequests: List<ServiceRequestEntity>,
    onSubmitRequest: (serviceTitle: String, notes: String) -> Unit,
    onOpenDrawer: () -> Unit
) {
    var selectedService by remember { mutableStateOf<ServiceEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PortalTabHeader(
            title = "الخدمات الإلكترونية",
            subtitle = "تقديم الطلبات ومتابعتها رقمياً",
            onOpenDrawer = onOpenDrawer
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (myRequests.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "طلباتي الأخيرة (${myRequests.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            myRequests.take(2).forEach { req ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(req.serviceTitle, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    StatusPill(
                                        text = req.status,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(services, key = { it.id }) { service ->
                ClickableSurfaceCard(onClick = { selectedService = service }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = serviceIconFor(service.iconKey),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(service.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                service.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(
                                    text = service.category,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "مدة الإنجاز: ${service.processingTime}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    selectedService?.let { svc ->
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { selectedService = null },
            title = { Text(svc.title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(svc.description, style = MaterialTheme.typography.bodyMedium)
                    Text("مدة الإنجاز المتوقعة: ${svc.processingTime}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("ملاحظات الطلب (اختياري)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitRequest(svc.title, notes)
                        selectedService = null
                    }
                ) { Text("تقديم الطلب") }
            },
            dismissButton = {
                TextButton(onClick = { selectedService = null }) { Text("إلغاء") }
            }
        )
    }
}

private fun serviceIconFor(key: String): ImageVector = when (key) {
    "badge" -> Icons.Rounded.Badge
    "description" -> Icons.Rounded.Description
    "verified" -> Icons.Rounded.Verified
    "event" -> Icons.Rounded.EventAvailable
    "email" -> Icons.Rounded.AlternateEmail
    "menu_book" -> Icons.Rounded.MenuBook
    "support" -> Icons.Rounded.SupportAgent
    else -> Icons.Rounded.Feedback
}

@Composable
fun CollegesScreen(
    colleges: List<CollegeEntity>,
    onOpenDrawer: () -> Unit
) {
    var selectedCollege by remember { mutableStateOf<CollegeEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PortalTabHeader(
            title = "الكليات والمراكز",
            subtitle = "التشكيلات الأكاديمية والأقسام العلمية",
            onOpenDrawer = onOpenDrawer
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(colleges, key = { it.id }) { college ->
                ClickableSurfaceCard(onClick = { selectedCollege = college }) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        ) {
                            PortalImage(
                                imageKey = college.imageKey,
                                contentDescription = college.name,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = college.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = "${college.studentCount} طالب",
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = Color.White
                                )
                            }
                        }
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "العميد: ${college.deanName}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = college.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    selectedCollege?.let { col ->
        val depts = remember(col) { col.departmentsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() } }
        AlertDialog(
            onDismissRequest = { selectedCollege = null },
            title = { Text(col.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(col.description, style = MaterialTheme.typography.bodyMedium)
                    Text("العميد: ${col.deanName}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text("الأقسام العلمية:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    depts.forEach { d ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                            Text(d, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedCollege = null }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
fun ContactScreen(
    user: UserEntity,
    onSubmitInquiry: (name: String, email: String, subject: String, message: String, onSuccess: () -> Unit) -> Unit,
    onOpenAboutApp: () -> Unit,
    onOpenDrawer: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var name by remember(user.id) { mutableStateOf(user.fullName) }
    var email by remember(user.id) { mutableStateOf(user.email) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PortalTabHeader(
            title = "تواصل معنا",
            subtitle = "الدعم الفني ومعلومات الاتصال الرسمية",
            onOpenDrawer = onOpenDrawer
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Quick contact cards
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ContactInfoRow(
                        icon = Icons.Rounded.LocationOn,
                        title = "العنوان",
                        value = "بغداد - شارع النضال - مجمع الجامعة",
                        onClick = { clipboard.setText(AnnotatedString("بغداد - شارع النضال - مجمع الجامعة")) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ContactInfoRow(
                        icon = Icons.Rounded.Email,
                        title = "البريد الرسمي",
                        value = "hwisam333@gmail.com",
                        onClick = { openSafeExternalLink(context, "mailto:hwisam333@gmail.com") }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ContactInfoRow(
                        icon = Icons.Rounded.Schedule,
                        title = "أوقات الدوام الرسمي",
                        value = "الأحد - الخميس | 8:30 ص - 2:30 م",
                        onClick = {}
                    )
                }
            }

            // About developer banner shortcut
            ClickableSurfaceCard(onClick = onOpenAboutApp) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("عن التطبيق ومطور النظام", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("التواصل المباشر مع المطور للتعديل والتطوير", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
                }
            }

            // Send Inquiry Form
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("إرسال رسالة أو استفسار", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("الاسم الكامل") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("البريد الإلكتروني") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("الموضوع") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("نص الرسالة") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("contact_message_input")
                    )
                    Button(
                        onClick = {
                            onSubmitInquiry(name, email, subject, message) {
                                subject = ""
                                message = ""
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("contact_send_button")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إرسال الرسالة")
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactInfoRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun PortalTabHeader(
    title: String,
    subtitle: String,
    onOpenDrawer: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                NavyHeroGradientBrush(),
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            ) {
                Icon(Icons.Rounded.GridView, contentDescription = "فتح القائمة الجانبية", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f)
                )
            }
            UniversityEmblem(modifier = Modifier.size(40.dp))
        }
    }
}
