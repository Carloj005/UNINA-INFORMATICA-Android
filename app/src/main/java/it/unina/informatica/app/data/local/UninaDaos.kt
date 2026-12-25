package it.unina.informatica.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {
    @Query("SELECT * FROM catalog_files ORDER BY course, cat, name")
    fun observeAllFiles(): Flow<List<CatalogFileEntity>>

    @Query("SELECT * FROM catalog_files WHERE course = :course ORDER BY cat, subpath, name")
    fun observeCourseFiles(course: String): Flow<List<CatalogFileEntity>>

    @Query("SELECT * FROM catalog_files WHERE urlPath = :urlPath LIMIT 1")
    suspend fun getFile(urlPath: String): CatalogFileEntity?

    @Query("SELECT * FROM catalog_files WHERE course = :course")
    suspend fun getCourseFilesSync(course: String): List<CatalogFileEntity>

    @Query("SELECT urlPath FROM catalog_files")
    suspend fun getAllFilePathsSync(): List<String>

    @Query(
        """
        SELECT catalog_files.* FROM catalog_files
        JOIN catalog_files_fts ON catalog_files.rowid = catalog_files_fts.rowid
        WHERE catalog_files_fts MATCH :ftsQuery
        ORDER BY catalog_files.course, catalog_files.name
        LIMIT 250
        """
    )
    suspend fun searchFilesFts(ftsQuery: String): List<CatalogFileEntity>

    @Query("DELETE FROM catalog_files")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(files: List<CatalogFileEntity>)

    @Transaction
    suspend fun replaceAll(files: List<CatalogFileEntity>) {
        clearAll()
        insertAll(files)
    }
}

@Dao
interface OfflineDao {
    @Query("SELECT * FROM offline_files ORDER BY downloadedAt DESC")
    fun observeOfflineFiles(): Flow<List<OfflineFileEntity>>

    @Query("SELECT * FROM offline_files WHERE urlPath = :urlPath LIMIT 1")
    suspend fun getOfflineFile(urlPath: String): OfflineFileEntity?

    @Query("SELECT * FROM offline_files")
    suspend fun getAllOfflineFilesSync(): List<OfflineFileEntity>

    @Query("SELECT * FROM offline_files WHERE course = :course")
    suspend fun getOfflineFilesForCourseSync(course: String): List<OfflineFileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOfflineFile(file: OfflineFileEntity)

    @Query("DELETE FROM offline_files WHERE urlPath = :urlPath")
    suspend fun deleteOfflineFile(urlPath: String)

    @Query("DELETE FROM offline_files")
    suspend fun clearAllOfflineFiles()

    @Query("DELETE FROM offline_doc_pages WHERE urlPath = :urlPath")
    suspend fun deletePagesForFile(urlPath: String)

    @Query("DELETE FROM offline_doc_pages")
    suspend fun clearAllDocPages()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPages(pages: List<OfflineDocPageEntity>)

    @Transaction
    suspend fun replaceDocPages(urlPath: String, pages: List<OfflineDocPageEntity>) {
        deletePagesForFile(urlPath)
        if (pages.isNotEmpty()) insertPages(pages)
    }

    @Query(
        """
        SELECT offline_doc_pages.* FROM offline_doc_pages
        JOIN offline_doc_pages_fts ON offline_doc_pages.rowId = offline_doc_pages_fts.rowid
        WHERE offline_doc_pages_fts MATCH :ftsQuery
        LIMIT 80
        """
    )
    suspend fun searchFullText(ftsQuery: String): List<OfflineDocPageEntity>

    @Query("SELECT * FROM favorite_files ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteFileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(item: FavoriteFileEntity)

    @Query("DELETE FROM favorite_files WHERE urlPath = :urlPath")
    suspend fun removeFavorite(urlPath: String)

    @Query("DELETE FROM favorite_files")
    suspend fun clearFavorites()
}

@Dao
interface StudyDao {
    @Query("SELECT * FROM reading_progress ORDER BY updatedAt DESC")
    fun observeReadingProgress(): Flow<List<ReadingProgressEntity>>

    @Query("SELECT * FROM reading_progress WHERE urlPath = :urlPath LIMIT 1")
    suspend fun getReadingProgress(urlPath: String): ReadingProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadingProgress(progress: ReadingProgressEntity)

    @Query("DELETE FROM reading_progress WHERE urlPath = :urlPath")
    suspend fun deleteReadingProgress(urlPath: String)

    @Query("DELETE FROM reading_progress")
    suspend fun clearReadingProgress()

    @Query("SELECT * FROM course_checklist WHERE completed = 1")
    fun observeCompletedChecklist(): Flow<List<CourseChecklistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChecklist(item: CourseChecklistEntity)

    @Query("DELETE FROM course_checklist")
    suspend fun clearChecklist()

    @Query("SELECT * FROM study_sessions ORDER BY completedAt DESC")
    fun observeStudySessions(): Flow<List<StudySessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySession(session: StudySessionEntity)

    @Query("DELETE FROM study_sessions")
    suspend fun clearStudySessions()

    @Query("SELECT * FROM flashcard_progress")
    fun observeFlashcardProgress(): Flow<List<FlashcardProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcardProgress(progress: FlashcardProgressEntity)

    @Query("DELETE FROM flashcard_progress WHERE courseName = :courseName")
    suspend fun clearFlashcardProgressForCourse(courseName: String)

    @Query("DELETE FROM flashcard_progress")
    suspend fun clearFlashcardProgress()
}

@Dao
interface CareerDao {
    @Query("SELECT * FROM exam_records ORDER BY courseName")
    fun observeExamRecords(): Flow<List<ExamRecordEntity>>

    @Query("SELECT * FROM exam_records")
    suspend fun getExamRecordsSync(): List<ExamRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExamRecord(record: ExamRecordEntity)

    @Query("DELETE FROM exam_records WHERE courseName = :courseName")
    suspend fun deleteExamRecord(courseName: String)

    @Query("DELETE FROM exam_records")
    suspend fun clearExamRecords()
}

@Dao
interface BlobDao {
    @Query("SELECT * FROM cached_json_blobs WHERE `key` = :key LIMIT 1")
    suspend fun getBlob(key: String): CachedJsonBlobEntity?

    @Query("SELECT * FROM cached_json_blobs WHERE `key` = :key LIMIT 1")
    fun observeBlob(key: String): Flow<CachedJsonBlobEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putBlob(blob: CachedJsonBlobEntity)
}
