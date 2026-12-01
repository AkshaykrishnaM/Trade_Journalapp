package com.example

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SettingsEntity
import com.example.ui.BacktestJournalApp
import com.example.ui.BacktestViewModel
import com.example.ui.theme.EdgePrinterTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val viewModel: BacktestViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val darkTheme = settings.themeMode != SettingsEntity.THEME_LIGHT

            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            LaunchedEffect(settings.screenshotProtectionEnabled) {
                if (settings.screenshotProtectionEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            EdgePrinterTheme(
                darkTheme = darkTheme,
                compactDensity = settings.useCompactDensity,
                hapticsEnabled = settings.hapticsEnabled,
                reducedMotion = settings.reducedMotion
            ) {
                BacktestJournalApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshClock()
        viewModel.checkLockTimeoutOnResume()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                if (uri != null) {
                    viewModel.enqueueSharedImages(listOf(uri))
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                if (!uris.isNullOrEmpty()) {
                    viewModel.enqueueSharedImages(uris)
                }
            }
            ACTION_QUICK_TRADE -> viewModel.triggerShortcutAction(SHORTCUT_TRADE)
            ACTION_OPEN_TOOLS -> viewModel.triggerShortcutAction(SHORTCUT_TOOLS)
            ACTION_QUICK_JOURNAL -> viewModel.triggerShortcutAction(SHORTCUT_JOURNAL)
            ACTION_QUICK_VOICE -> viewModel.triggerShortcutAction(SHORTCUT_VOICE)
        }
    }

    companion object {
        const val ACTION_QUICK_TRADE = "com.example.action.QUICK_TRADE"
        const val ACTION_OPEN_TOOLS = "com.example.action.OPEN_TOOLS"
        const val ACTION_QUICK_JOURNAL = "com.example.action.QUICK_JOURNAL"
        const val ACTION_QUICK_VOICE = "com.example.action.QUICK_VOICE"

        const val SHORTCUT_TRADE = "QUICK_TRADE"
        const val SHORTCUT_TOOLS = "OPEN_TOOLS"
        const val SHORTCUT_JOURNAL = "QUICK_JOURNAL"
        const val SHORTCUT_VOICE = "QUICK_VOICE"
    }
}
