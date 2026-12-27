package it.unina.informatica.app.data.local

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import it.unina.informatica.app.data.model.ThemeMode
import it.unina.informatica.app.data.model.UserProfile
import it.unina.informatica.app.data.repository.ContentHelpers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.dataStore by preferencesDataStore(
    name = "unina_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val YEAR = intPreferencesKey("year")
        val CHANNEL = stringPreferencesKey("channel")
        val PINNED_COURSES = stringSetPreferencesKey("pinned_courses")
        val SAVED_EXAM_IDS = stringSetPreferencesKey("saved_exam_ids")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val AMOLED_DARK = booleanPreferencesKey("amoled_dark")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFY_NEW_FILES = booleanPreferencesKey("notify_new_files")
        val NOTIFY_EXAM_REMINDERS = booleanPreferencesKey("notify_exam_reminders")
        val NOTIFY_DIETI_RECOVERY = booleanPreferencesKey("notify_dieti_recovery")
        val PDF_DARK_MODE = booleanPreferencesKey("pdf_dark_mode")
        val GITHUB_USERNAME = stringPreferencesKey("github_username")
        val BACKUP_GIST_ID = stringPreferencesKey("backup_gist_id")
        val GOOGLE_EMAIL = stringPreferencesKey("google_email")
        val GOOGLE_DISPLAY_NAME = stringPreferencesKey("google_display_name")
        val LAST_CLOUD_SYNC_AT_MS = longPreferencesKey("last_cloud_sync_at_ms")
        val INTRO_SEEN = booleanPreferencesKey("intro_seen")
        val BETA_BANNER_DISMISSED = booleanPreferencesKey("beta_banner_dismissed")
        val LAST_SEEN_VERSION_CODE = intPreferencesKey("last_seen_version_code")
        val LAST_NOTIFIED_RELEASE_CODE = intPreferencesKey("last_notified_release_code")
        val LAST_DIETI_STATUS = stringPreferencesKey("last_dieti_status")
        val NOTIFIED_EXAM_KEYS = stringSetPreferencesKey("notified_exam_keys")
    }

    private val safeDataFlow = context.dataStore.data.catch { err ->
        if (err is IOException) emit(emptyPreferences()) else throw err
    }

    val profileFlow: Flow<UserProfile> = safeDataFlow.map(::mapToProfile)

    suspend fun getProfile(): UserProfile = profileFlow.first()

    suspend fun updateProfile(transform: (UserProfile) -> UserProfile) {
        context.dataStore.edit { prefs ->
            val updated = transform(mapToProfile(prefs))
            writeProfile(prefs, updated)
        }
    }

    suspend fun saveProfile(profile: UserProfile) {
        context.dataStore.edit { prefs ->
            writeProfile(prefs, profile)
        }
    }

    companion object {
        internal fun mapToProfile(prefs: Preferences): UserProfile = UserProfile(
            onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
            year = prefs[Keys.YEAR] ?: 1,
            channel = prefs[Keys.CHANNEL] ?: "FG1",
            pinnedCourses = prefs[Keys.PINNED_COURSES] ?: emptySet(),
            savedExamIds = prefs[Keys.SAVED_EXAM_IDS] ?: emptySet(),
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
            amoledDark = prefs[Keys.AMOLED_DARK] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            notifyNewFiles = prefs[Keys.NOTIFY_NEW_FILES] ?: true,
            notifyExamReminders = prefs[Keys.NOTIFY_EXAM_REMINDERS] ?: true,
            notifyDietiRecovery = prefs[Keys.NOTIFY_DIETI_RECOVERY] ?: false,
            pdfDarkMode = prefs[Keys.PDF_DARK_MODE] ?: false,
            githubUsername = prefs[Keys.GITHUB_USERNAME] ?: "",
            backupGistId = prefs[Keys.BACKUP_GIST_ID] ?: "",
            googleEmail = prefs[Keys.GOOGLE_EMAIL] ?: "",
            googleDisplayName = prefs[Keys.GOOGLE_DISPLAY_NAME] ?: "",
            lastCloudSyncAtMs = prefs[Keys.LAST_CLOUD_SYNC_AT_MS] ?: 0L,
            introSeen = prefs[Keys.INTRO_SEEN] ?: false,
            betaBannerDismissed = prefs[Keys.BETA_BANNER_DISMISSED] ?: false,
            lastSeenVersionCode = prefs[Keys.LAST_SEEN_VERSION_CODE] ?: 0,
        )

        internal fun writeProfile(prefs: MutablePreferences, profile: UserProfile) {
            prefs[Keys.ONBOARDING_DONE] = profile.onboardingDone
            prefs[Keys.YEAR] = profile.year
            prefs[Keys.CHANNEL] = profile.channel
            prefs[Keys.PINNED_COURSES] = profile.pinnedCourses
            prefs[Keys.SAVED_EXAM_IDS] = profile.savedExamIds
            prefs[Keys.THEME_MODE] = profile.themeMode.name
            prefs[Keys.USE_DYNAMIC_COLOR] = profile.useDynamicColor
            prefs[Keys.AMOLED_DARK] = profile.amoledDark
            prefs[Keys.NOTIFICATIONS_ENABLED] = profile.notificationsEnabled
            prefs[Keys.NOTIFY_NEW_FILES] = profile.notifyNewFiles
            prefs[Keys.NOTIFY_EXAM_REMINDERS] = profile.notifyExamReminders
            prefs[Keys.NOTIFY_DIETI_RECOVERY] = profile.notifyDietiRecovery
            prefs[Keys.PDF_DARK_MODE] = profile.pdfDarkMode
            prefs[Keys.GITHUB_USERNAME] = profile.githubUsername
            prefs[Keys.BACKUP_GIST_ID] = profile.backupGistId
            prefs[Keys.GOOGLE_EMAIL] = profile.googleEmail
            prefs[Keys.GOOGLE_DISPLAY_NAME] = profile.googleDisplayName
            prefs[Keys.LAST_CLOUD_SYNC_AT_MS] = profile.lastCloudSyncAtMs
            prefs[Keys.INTRO_SEEN] = profile.introSeen
            prefs[Keys.BETA_BANNER_DISMISSED] = profile.betaBannerDismissed
            prefs[Keys.LAST_SEEN_VERSION_CODE] = profile.lastSeenVersionCode
        }
    }

    suspend fun getLastDietiStatus(): String =
        safeDataFlow.first()[Keys.LAST_DIETI_STATUS] ?: ""

    suspend fun setLastDietiStatus(status: String) {
        context.dataStore.edit { it[Keys.LAST_DIETI_STATUS] = status }
    }

    suspend fun getLastNotifiedReleaseCode(): Int =
        safeDataFlow.first()[Keys.LAST_NOTIFIED_RELEASE_CODE] ?: 0

    suspend fun setLastNotifiedReleaseCode(code: Int) {
        context.dataStore.edit { it[Keys.LAST_NOTIFIED_RELEASE_CODE] = code }
    }

    suspend fun getNotifiedExamKeys(): Set<String> =
        safeDataFlow.first()[Keys.NOTIFIED_EXAM_KEYS] ?: emptySet()

    suspend fun markExamNotified(key: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.NOTIFIED_EXAM_KEYS] ?: emptySet()
            prefs[Keys.NOTIFIED_EXAM_KEYS] = (current + key).toList().takeLast(120).toSet()
        }
    }

    suspend fun pruneNotifiedExamKeys(
        today: LocalDate = LocalDate.now(),
        retentionDays: Long = 30L,
    ) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.NOTIFIED_EXAM_KEYS] ?: return@edit
            val pruned = ContentHelpers.pruneExpiredNotifiedExamKeys(current, today, retentionDays)
            if (pruned.size != current.size) {
                prefs[Keys.NOTIFIED_EXAM_KEYS] = pruned
            }
        }
    }
}
