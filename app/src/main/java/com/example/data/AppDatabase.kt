package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        SalaryRecordEntity::class,
        SalaryLineItemEntity::class,
        NewsEntity::class,
        VideoEntity::class,
        GalleryPhotoEntity::class,
        DocumentEntity::class,
        FamilyMemberEntity::class,
        CollegeEntity::class,
        ServiceEntity::class,
        ServiceRequestEntity::class,
        ContactInquiryEntity::class,
        DeveloperProfileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun salaryDao(): SalaryDao
    abstract fun newsDao(): NewsDao
    abstract fun mediaDao(): MediaDao
    abstract fun portalDao(): PortalDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "university_portal.db"
                )
                    .addCallback(SeedCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class SeedCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateCatalog(database)
                    }
                }
            }
        }

        suspend fun populateCatalog(db: AppDatabase) {
            if (db.newsDao().countNews() == 0) {
                db.newsDao().insertNewsList(SeedData.news)
                db.mediaDao().insertVideos(SeedData.videos)
                db.mediaDao().insertGalleryPhotos(SeedData.galleryPhotos)
                db.portalDao().insertColleges(SeedData.colleges)
                db.portalDao().insertServices(SeedData.services)
                db.portalDao().upsertDeveloperProfile(DeveloperProfileEntity())
            }
        }
    }
}
