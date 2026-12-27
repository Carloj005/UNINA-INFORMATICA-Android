package it.unina.informatica.app.data.model

import kotlinx.serialization.Serializable

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class GraduationTimeline {
    WITHIN_3_YEARS,
    WITHIN_4_YEARS,
    BEYOND_4_YEARS,
}

@Serializable
data class UserProfile(
    val onboardingDone: Boolean = false,
    val year: Int = 1, // 1, 2, 3
    val channel: String = "FG1", // FG1, FG2, FG3
    val pinnedCourses: Set<String> = emptySet(),
    val savedExamIds: Set<String> = emptySet(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val amoledDark: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val notifyNewFiles: Boolean = true,
    val notifyExamReminders: Boolean = true,
    val notifyDietiRecovery: Boolean = false,
    val pdfDarkMode: Boolean = false,
    val githubUsername: String = "",
    val backupGistId: String = "",
    val googleEmail: String = "",
    val googleDisplayName: String = "",
    val lastCloudSyncAtMs: Long = 0L,
    val introSeen: Boolean = false,
    val betaBannerDismissed: Boolean = false,
    val lastSeenVersionCode: Int = 0,
)

@Serializable
data class ExamRecordBackup(
    val courseName: String,
    val cfu: Int,
    val grade: Int, // 18..30 (31 = 30 e lode)
    val dateIso: String = "",
    val isElective: Boolean = false,
)

@Serializable
data class ReadingProgressBackup(
    val urlPath: String,
    val fileName: String,
    val course: String,
    val lastPage: Int,
    val totalPages: Int,
    val updatedAt: Long,
)

@Serializable
data class StudySessionBackup(
    val courseName: String,
    val durationMinutes: Int,
    val completedAt: Long,
)

@Serializable
data class FlashcardProgressBackup(
    val cardId: String,
    val courseName: String,
    val mastered: Boolean,
    val updatedAt: Long,
)

@Serializable
data class UserBackupSnapshot(
    val formatVersion: Int = 1,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val profile: UserProfile = UserProfile(),
    val exams: List<ExamRecordBackup> = emptyList(),
    val completedChecklistPaths: List<String> = emptyList(),
    val favoritePaths: List<String> = emptyList(),
    val readingProgress: List<ReadingProgressBackup> = emptyList(),
    val studySessions: List<StudySessionBackup> = emptyList(),
    val flashcardProgress: List<FlashcardProgressBackup> = emptyList(),
)

data class OralFlashcard(
    val id: String,
    val number: Int,
    val question: String,
    val answer: String,
    val sourceFile: String,
)

data class FullTextMatch(
    val urlPath: String,
    val fileName: String,
    val course: String,
    val pageNumber: Int,
    val snippet: String,
)

data class ZipEntryPreview(
    val path: String,
    val size: Long,
    val isDirectory: Boolean,
)

data class DeviceCodePrompt(
    val deviceCode: String,
    val userCode: String,
    val verificationUri: String,
    val expiresInSec: Int,
    val intervalSec: Int,
)
