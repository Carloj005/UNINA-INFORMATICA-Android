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
import it.unina.informatica.app.ui.AppStateViewModel
import it.unina.informatica.app.ui.MainAppHost
import it.unina.informatica.app.ui.SharedIncomingPayload
import it.unina.informatica.app.ui.theme.UninaTheme

class MainActivity : ComponentActivity() {
    private val vm: AppStateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { enableEdgeToEdge() }
        handleIntent(intent)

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
                vm.setIncomingShare(
                    SharedIncomingPayload(
                        title = subject,
                        text = text,
                        mimeType = intent.type.orEmpty(),
                        fileUri = streamUri,
                    )
                )
            }
        }
    }
}
