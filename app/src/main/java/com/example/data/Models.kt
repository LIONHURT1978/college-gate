package com.example.data

enum class UserRole(val arabicLabel: String) {
    ADMIN("مدير النظام"),
    EMPLOYEE("موظف"),
    STUDENT("طالب")
}

enum class SalaryItemType {
    ALLOWANCE,
    DEDUCTION
}

enum class BottomTab(val route: String, val label: String) {
    HOME("home", "الرئيسية"),
    GALLERY("gallery", "صور"),
    SERVICES("services", "الخدمات"),
    COLLEGES("colleges", "الكليات"),
    CONTACT("contact", "تواصل")
}

sealed interface AppScreen {
    data object MainTabs : AppScreen
    data object Profile : AppScreen
    data object Salaries : AppScreen
    data object Documents : AppScreen
    data object Family : AppScreen
    data object Admin : AppScreen
    data object AllNews : AppScreen
    data class NewsDetail(val newsId: Long) : AppScreen
    data object AboutApp : AppScreen
}

data class GeneratedCredential(
    val fullName: String,
    val memberCode: String,
    val department: String,
    val role: UserRole,
    val username: String,
    val tempPassword: String,
    val status: String = "تم الإنشاء"
)

data class ParsedAccountRow(
    val rowNumber: Int,
    val fullName: String,
    val memberCode: String,
    val department: String,
    val role: UserRole,
    val requestedUsername: String,
    val requestedPassword: String,
    val jobTitle: String = "",
    val warning: String? = null
)

data class BulkImportProgress(
    val isRunning: Boolean = false,
    val current: Int = 0,
    val total: Int = 0,
    val phase: String = ""
)

data class BulkImportResult(
    val createdCredentials: List<GeneratedCredential> = emptyList(),
    val skippedDuplicates: Int = 0,
    val invalidRows: Int = 0,
    val sourceFileName: String = ""
)
