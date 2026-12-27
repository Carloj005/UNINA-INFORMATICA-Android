package it.unina.informatica.app

import androidx.datastore.preferences.core.mutablePreferencesOf
import it.unina.informatica.app.data.local.PreferencesStore
import it.unina.informatica.app.data.model.ThemeMode
import it.unina.informatica.app.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Test

class PreferencesStoreTest {

    @Test
    fun mapsAndWritesCompleteUserProfileRoundTrip() {
        val prefs = mutablePreferencesOf()
        // Default values on empty preferences
        assertEquals(UserProfile(), PreferencesStore.mapToProfile(prefs))

        val original = UserProfile(
            onboardingDone = true,
            year = 2,
            channel = "FG2",
            pinnedCourses = setOf("Algebra", "Sistemi Operativi"),
            savedExamIds = setOf("cal-1", "cal-9"),
            themeMode = ThemeMode.DARK,
            useDynamicColor = true,
            amoledDark = true,
            notificationsEnabled = false,
            notifyNewFiles = false,
            notifyExamReminders = true,
            notifyDietiRecovery = true,
            pdfDarkMode = true,
            githubUsername = "student_unina",
            backupGistId = "gist-abc123",
            googleEmail = "studente@studenti.unina.it",
            googleDisplayName = "Mario Rossi",
            lastCloudSyncAtMs = 1_798_370_000_000L,
            introSeen = true,
            betaBannerDismissed = true,
            lastSeenVersionCode = 10209,
        )

        PreferencesStore.writeProfile(prefs, original)
        assertEquals(original, PreferencesStore.mapToProfile(prefs))

        // Sequential atomic transforms on the same MutablePreferences preserve both mutations
        val afterPin = PreferencesStore.mapToProfile(prefs).let { p ->
            p.copy(pinnedCourses = p.pinnedCourses + "Reti")
        }
        PreferencesStore.writeProfile(prefs, afterPin)

        val afterChangelog = PreferencesStore.mapToProfile(prefs).let { p ->
            p.copy(lastSeenVersionCode = 10210)
        }
        PreferencesStore.writeProfile(prefs, afterChangelog)

        val finalProfile = PreferencesStore.mapToProfile(prefs)
        assertEquals(setOf("Algebra", "Sistemi Operativi", "Reti"), finalProfile.pinnedCourses)
        assertEquals(10210, finalProfile.lastSeenVersionCode)
    }
}
