package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUserById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users WHERE role = 'ADMIN'")
    suspend fun countAdmins(): Int

    @Query("SELECT COUNT(*) FROM users")
    fun observeUserCount(): Flow<Int>

    @Query("SELECT username FROM users")
    suspend fun getAllUsernames(): List<String>

    @Query("SELECT * FROM users")
    suspend fun getAllUsersOnce(): List<UserEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUsersBulk(users: List<UserEntity>): List<Long>

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: Long)

    @Query("UPDATE users SET isActive = :isActive WHERE id = :userId")
    suspend fun setUserActive(userId: Long, isActive: Boolean)

    @Query("UPDATE users SET passwordHash = :passwordHash, mustChangePassword = :mustChange WHERE id = :userId")
    suspend fun updatePassword(userId: Long, passwordHash: String, mustChange: Boolean)
}

@Dao
interface SalaryDao {
    @Query("SELECT * FROM salary_records WHERE userId = :userId ORDER BY isLatest DESC, id DESC")
    fun observeSalariesForUser(userId: Long): Flow<List<SalaryRecordEntity>>

    @Query("SELECT * FROM salary_records WHERE userId = :userId")
    suspend fun getSalariesForUser(userId: Long): List<SalaryRecordEntity>

    @Query("SELECT * FROM salary_line_items WHERE salaryRecordId = :salaryId ORDER BY sortOrder ASC")
    fun observeLineItems(salaryId: Long): Flow<List<SalaryLineItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalaryRecord(record: SalaryRecordEntity): Long

    @Update
    suspend fun updateSalaryRecord(record: SalaryRecordEntity)

    @Query("SELECT * FROM salary_records WHERE userId = :userId AND monthLabel = :monthLabel LIMIT 1")
    suspend fun findByUserAndMonth(userId: Long, monthLabel: String): SalaryRecordEntity?

    @Query("UPDATE salary_records SET isLatest = 0 WHERE userId = :userId")
    suspend fun clearLatestFlag(userId: Long)

    @Query("DELETE FROM salary_line_items WHERE salaryRecordId = :salaryId")
    suspend fun deleteLineItemsForRecord(salaryId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLineItems(items: List<SalaryLineItemEntity>)

    @Query("UPDATE salary_records SET updatedAt = :timestamp WHERE userId = :userId")
    suspend fun touchUserSalaries(userId: Long, timestamp: Long)
}

@Dao
interface NewsDao {
    @Query("SELECT * FROM news ORDER BY isFeatured DESC, publishedAt DESC")
    fun observeAllNews(): Flow<List<NewsEntity>>

    @Query("SELECT * FROM news WHERE id = :id LIMIT 1")
    fun observeNewsById(id: Long): Flow<NewsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNews(news: NewsEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNewsList(news: List<NewsEntity>)

    @Update
    suspend fun updateNews(news: NewsEntity)

    @Query("DELETE FROM news WHERE id = :id")
    suspend fun deleteNewsById(id: Long)

    @Query("SELECT COUNT(*) FROM news")
    suspend fun countNews(): Int
}

@Dao
interface MediaDao {
    @Query("SELECT * FROM videos ORDER BY publishedAt DESC")
    fun observeVideos(): Flow<List<VideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideo(video: VideoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideos(videos: List<VideoEntity>)

    @Update
    suspend fun updateVideo(video: VideoEntity)

    @Query("DELETE FROM videos WHERE id = :id")
    suspend fun deleteVideoById(id: Long)

    @Query("SELECT * FROM gallery_photos ORDER BY id DESC")
    fun observeGalleryPhotos(): Flow<List<GalleryPhotoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGalleryPhotos(photos: List<GalleryPhotoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGalleryPhoto(photo: GalleryPhotoEntity)

    @Query("DELETE FROM gallery_photos WHERE id = :id")
    suspend fun deleteGalleryPhotoById(id: Long)
}

@Dao
interface PortalDao {
    @Query("SELECT * FROM colleges ORDER BY id ASC")
    fun observeColleges(): Flow<List<CollegeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertColleges(colleges: List<CollegeEntity>)

    @Query("SELECT * FROM services ORDER BY id ASC")
    fun observeServices(): Flow<List<ServiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServices(services: List<ServiceEntity>)

    @Query("SELECT * FROM documents WHERE userId = :userId ORDER BY id DESC")
    fun observeDocuments(userId: Long): Flow<List<DocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(doc: DocumentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocuments(docs: List<DocumentEntity>)

    @Update
    suspend fun updateDocument(doc: DocumentEntity)

    @Delete
    suspend fun deleteDocument(doc: DocumentEntity)

    @Query("SELECT * FROM family_members WHERE userId = :userId ORDER BY id ASC")
    fun observeFamily(userId: Long): Flow<List<FamilyMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFamilyMember(member: FamilyMemberEntity): Long

    @Update
    suspend fun updateFamilyMember(member: FamilyMemberEntity)

    @Delete
    suspend fun deleteFamilyMember(member: FamilyMemberEntity)

    @Query("SELECT * FROM service_requests WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeMyRequests(userId: Long): Flow<List<ServiceRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServiceRequest(req: ServiceRequestEntity): Long

    @Query("SELECT * FROM contact_inquiries ORDER BY createdAt DESC")
    fun observeInquiries(): Flow<List<ContactInquiryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInquiry(inquiry: ContactInquiryEntity): Long

    @Query("UPDATE contact_inquiries SET status = :status WHERE id = :id")
    suspend fun updateInquiryStatus(id: Long, status: String)

    @Query("SELECT * FROM developer_profile WHERE id = 1 LIMIT 1")
    fun observeDeveloperProfile(): Flow<DeveloperProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeveloperProfile(profile: DeveloperProfileEntity)
}
