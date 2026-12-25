package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val passwordHash: String,
    val fullName: String,
    val role: String, // ADMIN, EMPLOYEE, STUDENT
    val memberCode: String = "",
    val jobTitle: String = "",
    val department: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "بغداد - العراق",
    val salaryGrade: String = "الرابعة",
    val salaryStep: String = "الثالثة",
    val maritalStatus: String = "اعزب/عزباء",
    val isActive: Boolean = true,
    val mustChangePassword: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "salary_records")
data class SalaryRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val monthLabel: String, // e.g., "تشرين الثاني - 2026"
    val nominalSalary: Long,
    val totalAllowances: Long,
    val totalSalary: Long,
    val totalDeductions: Long,
    val netSalary: Long,
    val isLatest: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "salary_line_items")
data class SalaryLineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val salaryRecordId: Long,
    val itemType: String, // ALLOWANCE or DEDUCTION
    val title: String,
    val amount: Long,
    val sortOrder: Int = 0
)

@Entity(tableName = "news")
data class NewsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val summary: String,
    val content: String,
    val source: String,
    val category: String,
    val dateLabel: String,
    val imageKey: String, // drawable key or content:// URI
    val isFeatured: Boolean = false,
    val publishedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val duration: String,
    val dateLabel: String,
    val thumbnailKey: String,
    val videoUrl: String = "",
    val publishedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "gallery_photos")
data class GalleryPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val dateLabel: String,
    val imageKey: String
)

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val docType: String,
    val title: String,
    val fileUri: String = "",
    val fileName: String = "",
    val status: String = "معتمد", // معتمد، قيد المراجعة، مطلوب تحديث
    val uploadedAt: String = "2026-12-25"
)

@Entity(tableName = "family_members")
data class FamilyMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val fullName: String,
    val relationship: String, // زوج / زوجة / ابن / ابنة
    val birthDate: String,
    val occupationOrSchool: String = "",
    val isDependent: Boolean = true
)

@Entity(tableName = "colleges")
data class CollegeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val shortCode: String,
    val deanName: String,
    val departmentsCsv: String,
    val studentCount: Int,
    val description: String,
    val imageKey: String
)

@Entity(tableName = "services")
data class ServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val category: String,
    val iconKey: String,
    val processingTime: String
)

@Entity(tableName = "service_requests")
data class ServiceRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val serviceTitle: String,
    val notes: String,
    val status: String = "قيد المراجعة",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "contact_inquiries")
data class ContactInquiryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderName: String,
    val senderEmail: String,
    val subject: String,
    val message: String,
    val status: String = "جديد",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "developer_profile")
data class DeveloperProfileEntity(
    @PrimaryKey val id: Int = 1,
    val fullName: String = "وسام عبد الستار",
    val title: String = "معاون رئيس اختصاصي نظم معلومات • مطور التطبيق",
    val bio: String = "مهندس ومطور أنظمة وتطبيقات جامعية رقمية. يسعدني تواصلكم لأي استفسارات أو طلبات تعديل وتطوير إضافية أو ربط الأنظمة مع قواعد البيانات السحابية.",
    val email: String = "hwisam333@gmail.com",
    val phone: String = "",
    val whatsapp: String = "",
    val telegram: String = "",
    val website: String = "",
    val photoUri: String = "",
    val appVersion: String = "1.0.0"
)
