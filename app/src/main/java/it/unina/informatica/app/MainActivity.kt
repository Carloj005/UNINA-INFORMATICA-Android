package it.unina.informatica.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.ui.AppStateViewModel
import it.unina.informatica.app.ui.MainAppHost
import it.unina.informatica.app.ui.SharedIncomingPayload
import it.unina.informatica.app.ui.theme.UninaTheme

class MainActivity : ComponentActivity() {
    private val vm: AppStateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { enableEdgeToEdge() }
        if (savedInstanceState == null) {
            handleIntent(intent)
        }

        setContent {
            val profile by vm.profile.collectAsState()
            UninaTheme(
                themeMode = profile.themeMode,
                useDynamicColor = profile.useDynamicColor,
                amoledDark = profile.amoledDark,
            ) {
                MainAppHost(vm = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val url = intent.dataString
                if (!url.isNullOrBlank()) {
                    ContentHelpers.parsePortalDeepLink(url)?.let { vm.setIncomingDeepLink(it) }
                }
            }
            UninaApp.ACTION_SHORTCUT -> {
                intent.getStringExtra(UninaApp.EXTRA_DESTINATION)?.let { vm.setIncomingDestination(it) }
            }
            Intent.ACTION_SEND -> {
                val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
                val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                val uris = (listOfNotNull(streamUri) + extractClipUris(intent)).distinct()
                vm.setIncomingShare(
                    SharedIncomingPayload(
                        title = subject,
                        text = text,
                        mimeType = intent.type.orEmpty(),
                        fileUris = uris,
                    )
                )
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                    ?: intent.getCharSequenceArrayListExtra(Intent.EXTRA_TEXT)
                        ?.joinToString("\n")
                        .orEmpty()
                val streamUris: List<Uri> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                }?.filterNotNull().orEmpty()
                val uris = (streamUris + extractClipUris(intent)).distinct()
                vm.setIncomingShare(
                    SharedIncomingPayload(
                        title = subject,
                        text = text,
                        mimeType = intent.type.orEmpty(),
                        fileUris = uris,
                    )
                )
            }
        }
    }

    private fun extractClipUris(intent: Intent): List<Uri> {
        val clip = intent.clipData ?: return emptyList()
        return buildList {
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i)?.uri?.let { add(it) }
            }
        }
    }
}
