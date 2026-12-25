package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppScreen
import com.example.data.UserEntity
import com.example.data.UserRole

@Composable
fun PortalDrawerContent(
    user: UserEntity,
    darkTheme: Boolean,
    onToggleDarkTheme: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAdmin = user.role == UserRole.ADMIN.name
    val roleLabel = runCatching { UserRole.valueOf(user.role).arabicLabel }.getOrDefault("مستخدم")

    ModalDrawerSheet(
        modifier = modifier.widthIn(max = 320.dp),
        drawerContainerColor = MaterialTheme.colorScheme.background,
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
    ) {
        // Gradient Header matching Screenshot 1 structure with redesigned navy/gold identity
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavyHeroGradientBrush())
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    UniversityEmblem(modifier = Modifier.size(64.dp))
                    IconButton(
                        onClick = onToggleDarkTheme,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                            .testTag("drawer_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "تبديل المظهر",
                            tint = Color.White
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = user.jobTitle.ifBlank { roleLabel },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = roleLabel,
                            containerColor = if (isAdmin) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                            contentColor = Color.White
                        )
                        StatusPill(
                            text = "@${user.username}",
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White
                        )
                    }
                }
            }
        }

        // Scrollable Menu Cards (matching Screenshot 1 items + Admin Panel + About App)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DrawerActionCard(
                icon = Icons.Rounded.ManageAccounts,
                title = "الملف الشخصي",
                subtitle = "تعديل البيانات الشخصية وكلمة المرور",
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = { onNavigate(AppScreen.Profile) },
                testTag = "drawer_profile"
            )
            DrawerActionCard(
                icon = Icons.Rounded.AccountBalanceWallet,
                title = "الرواتب",
                subtitle = "عرض آخر راتب وتفاصيل الاستقطاعات",
                accentColor = MaterialTheme.colorScheme.secondary,
                onClick = { onNavigate(AppScreen.Salaries) },
                testTag = "drawer_salaries"
            )
            DrawerActionCard(
                icon = Icons.Rounded.UploadFile,
                title = "المستمسكات الشخصية",
                subtitle = "رفع وتحديث الوثائق الرسمية",
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = { onNavigate(AppScreen.Documents) },
                testTag = "drawer_documents"
            )
            DrawerActionCard(
                icon = Icons.Rounded.FamilyRestroom,
                title = "إدارة العائلة",
                subtitle = "معلومات الزوج/الزوجة والأطفال",
                accentColor = MaterialTheme.colorScheme.secondary,
                onClick = { onNavigate(AppScreen.Family) },
                testTag = "drawer_family"
            )

            if (isAdmin) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                DrawerActionCard(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "لوحة مدير النظام",
                    subtitle = "إنشاء حسابات، استيراد 500 من Excel، الأخبار",
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    highlighted = true,
                    onClick = { onNavigate(AppScreen.Admin) },
                    testTag = "drawer_admin"
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            DrawerActionCard(
                icon = Icons.Rounded.Info,
                title = "عن التطبيق والمطور",
                subtitle = "معلومات التواصل والتعديل والتطوير",
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = { onNavigate(AppScreen.AboutApp) },
                testTag = "drawer_about_app"
            )
        }

        // Logout button at bottom
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                .clickable(onClick = onLogout)
                .testTag("drawer_logout"),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = "تسجيل الخروج",
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = "تسجيل الخروج",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DrawerActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = 1.dp,
                color = if (highlighted) accentColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = if (highlighted) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
