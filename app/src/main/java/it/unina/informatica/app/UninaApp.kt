package it.unina.informatica.app

import android.app.Application
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import it.unina.informatica.app.data.local.PreferencesStore
import it.unina.informatica.app.data.local.SecureTokenStore
import it.unina.informatica.app.data.local.UninaDatabase
import it.unina.informatica.app.data.remote.FirebaseCloudService
import it.unina.informatica.app.data.remote.GitHubOAuthClient
import it.unina.informatica.app.data.remote.IssueGatewayClient
import it.unina.informatica.app.data.remote.UninaApiClient
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.data.repository.UninaRepository
import it.unina.informatica.app.work.NotificationHelper
import it.unina.informatica.app.work.SyncAndNotifyWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.TimeUnit

class AppContainer(app: Application) {
    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        coerceInputValues = true
    }
    val database: UninaDatabase = UninaDatabase.getInstance(app)
    val prefs: PreferencesStore = PreferencesStore(app)
    val tokenStore: SecureTokenStore = SecureTokenStore(app)
    val apiClient: UninaApiClient = UninaApiClient()
    val githubOAuth: GitHubOAuthClient = GitHubOAuthClient(json)
    val issueGateway: IssueGatewayClient = IssueGatewayClient(json)
    val firebaseCloud: FirebaseCloudService = FirebaseCloudService()
    val repository: UninaRepository = UninaRepository(
        context = app,
        db = database,
        prefs = prefs,
        tokenStore = tokenStore,
        api = apiClient,
        githubOAuth = githubOAuth,
        json = json,
    )
}

class UninaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        runCatching { NotificationHelper.ensureChannels(this) }
        runCatching { registerDynamicShortcuts() }
        runCatching { scheduleBackgroundSync() }
        cleanupTemporaryCachesAsync()
    }

    private fun cleanupTemporaryCachesAsync() {
        val maxAgeMs = TimeUnit.HOURS.toMillis(24)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { ContentHelpers.cleanupStaleFiles(File(cacheDir, "exports"), maxAgeMs) }
            runCatching { ContentHelpers.cleanupStaleFiles(File(cacheDir, "updates"), maxAgeMs) }
            runCatching { ContentHelpers.cleanupStaleFiles(File(cacheDir, "uploads"), maxAgeMs) }
            runCatching {
                ContentHelpers.cleanupStaleFilesMatching(
                    dir = File(filesDir, "offline_docs"),
                    maxAgeMs = maxAgeMs,
                    suffix = ".part",
                )
            }
        }
    }

    private fun registerDynamicShortcuts() {
        val shortcuts = listOf(
            buildShortcut("dyn_search", getString(R.string.shortcut_search_short), getString(R.string.shortcut_search_long), R.drawable.ic_shortcut_search, "archive"),
            buildShortcut("dyn_agenda", getString(R.string.shortcut_agenda_short), getString(R.string.shortcut_agenda_long), R.drawable.ic_shortcut_agenda, "agenda"),
            buildShortcut("dyn_maps", getString(R.string.shortcut_maps_short), getString(R.string.shortcut_maps_long), R.drawable.ic_shortcut_maps, "maps"),
            buildShortcut("dyn_career", getString(R.string.shortcut_career_short), getString(R.string.shortcut_career_long), R.drawable.ic_shortcut_career, "career"),
        )
        ShortcutManagerCompat.setDynamicShortcuts(this, shortcuts)
    }

    private fun buildShortcut(id: String, shortLabel: String, longLabel: String, iconRes: Int, destination: String): ShortcutInfoCompat {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_SHORTCUT
            putExtra(EXTRA_DESTINATION, destination)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return ShortcutInfoCompat.Builder(this, id)
            .setShortLabel(shortLabel)
            .setLongLabel(longLabel)
            .setIcon(IconCompat.createWithResource(this, iconRes))
            .setIntent(intent)
            .build()
    }

    private fun scheduleBackgroundSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<SyncAndNotifyWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            SyncAndNotifyWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    companion object {
        const val ACTION_SHORTCUT = "io.github.carloj005.neacode.ACTION_SHORTCUT"
        const val EXTRA_DESTINATION = "destination"
    }
}
