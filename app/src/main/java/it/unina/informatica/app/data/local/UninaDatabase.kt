package it.unina.informatica.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(
    tableName = "catalog_files",
    indices = [
        Index(value = ["course"]),
        Index(value = ["yearGroup"]),
        Index(value = ["cat"]),
    ]
)
data class CatalogFileEntity(
    @PrimaryKey val urlPath: String,
    val name: String,
    val ext: String,
    val size: Long,
    val yearGroup: String,
    val course: String,
    val prof: String,
    val cat: String,
    val subpath: String,
    val dateIso: String,
    val dateDisplay: String,
    val searchText: String,
)

@Fts4(contentEntity = CatalogFileEntity::class)
@Entity(tableName = "catalog_files_fts")
data class CatalogFileFtsEntity(
    val name: String,
    val course: String,
    val prof: String,
    val cat: String,
    val subpath: String,
    val searchText: String,
)

@Entity(tableName = "offline_files")
data class OfflineFileEntity(
    @PrimaryKey val urlPath: String,
    val fileName: String,
    val course: String,
    val localPath: String,
    val sizeBytes: Long,
    val downloadedAt: Long,
    val fullTextIndexed: Boolean = false,
)

@Entity(
    tableName = "offline_doc_pages",
    indices = [Index(value = ["urlPath"])]
)
data class OfflineDocPageEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val urlPath: String,
    val fileName: String,
    val course: String,
    val pageNumber: Int,
    val bodyText: String,
)

@Fts4(contentEntity = OfflineDocPageEntity::class)
@Entity(tableName = "offline_doc_pages_fts")
data class OfflineDocPageFtsEntity(
    val fileName: String,
    val course: String,
    val bodyText: String,
)

@Entity(tableName = "favorite_files")
data class FavoriteFileEntity(
    @PrimaryKey val urlPath: String,
    val addedAt: Long,
)

@Entity(tableName = "reading_progress")
data class ReadingProgressEntity(
    @PrimaryKey val urlPath: String,
    val fileName: String,
    val course: String,
    val lastPage: Int,
    val totalPages: Int,
    val updatedAt: Long,
)

@Entity(tableName = "course_checklist")
data class CourseChecklistEntity(
    @PrimaryKey val urlPath: String,
    val course: String,
    val completed: Boolean,
    val updatedAt: Long,
)

@Entity(tableName = "exam_records")
data class ExamRecordEntity(
    @PrimaryKey val courseName: String,
    val cfu: Int,
    val grade: Int, // 18..30, 31 = 30L
    val dateIso: String,
    val isElective: Boolean,
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseName: String,
    val durationMinutes: Int,
    val completedAt: Long,
)

@Entity(tableName = "flashcard_progress")
data class FlashcardProgressEntity(
    @PrimaryKey val cardId: String,
    val courseName: String,
    val mastered: Boolean,
    val updatedAt: Long,
)

@Entity(tableName = "cached_json_blobs")
data class CachedJsonBlobEntity(
    @PrimaryKey val key: String,
    val json: String,
    val hash: String,
    val updatedAt: Long,
)

@Database(
    entities = [
        CatalogFileEntity::class,
        CatalogFileFtsEntity::class,
        OfflineFileEntity::class,
        OfflineDocPageEntity::class,
        OfflineDocPageFtsEntity::class,
        FavoriteFileEntity::class,
        ReadingProgressEntity::class,
        CourseChecklistEntity::class,
        ExamRecordEntity::class,
        StudySessionEntity::class,
        FlashcardProgressEntity::class,
        CachedJsonBlobEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class UninaDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun offlineDao(): OfflineDao
    abstract fun studyDao(): StudyDao
    abstract fun careerDao(): CareerDao
    abstract fun blobDao(): BlobDao

    companion object {
        @Volatile
        private var instance: UninaDatabase? = null

        fun getInstance(context: Context): UninaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    UninaDatabase::class.java,
                    "unina_informatica.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
