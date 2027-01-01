// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.shiv.salarycalc.settings.SettingsStore
import app.shiv.salarycalc.ui.navigation.AppRoot
import app.shiv.salarycalc.ui.navigation.requestedTabIndex

/** Single-activity, edge-to-edge entry point: platform concerns only; Compose UI lives in ui/. */
class MainActivity : ComponentActivity() {
    private lateinit var store: SettingsStore

    /** Single source of truth for screenshot blocking, shared by the window flags and Compose. */
    private var blockScreenshots by mutableStateOf(false)
    private var inBackground = false

    // Tab requested by a launcher shortcut; the UI opens it and clears it again.
    private var requestedTab by mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        store = SettingsStore(this)
        blockScreenshots = store.blockScreenshots

        // Only a fresh launch should jump to a shortcut tab. After a configuration
        // change or process restore, rememberSaveable keeps the tab the user was on.
        if (savedInstanceState == null) {
            requestedTab = intent.requestedTabIndex()
        }

        // Android 13+: keep salary/tax figures out of the app-switcher preview without
        // blocking deliberate in-app screenshots (issue #46).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(false)
        }
        applyScreenshotFlags()

        setContent {
            AppRoot(
                store = store,
                requestedTab = requestedTab,
                onRequestedTabHandled = { requestedTab = null },
                blockScreenshots = blockScreenshots,
                onBlockScreenshotsChange = { enabled ->
                    blockScreenshots = enabled
                    store.blockScreenshots = enabled
                    applyScreenshotFlags()
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        inBackground = false
        applyScreenshotFlags()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // The activity is reused (singleTop), so a shortcut tapped while the app is
        // already running arrives here instead of in onCreate.
        setIntent(intent)
        requestedTab = intent.requestedTabIndex()
    }

    override fun onPause() {
        // Android 12 and below have no "hide in Recents only" API, so fall back to
        // FLAG_SECURE while the app is in the background. It is cleared in onResume
        // unless the user opted into Block screenshots.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            inBackground = true
            applyScreenshotFlags()
        }
        super.onPause()
    }

    private fun applyScreenshotFlags() {
        val secure =
            blockScreenshots ||
                (inBackground && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)
        if (secure) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}
