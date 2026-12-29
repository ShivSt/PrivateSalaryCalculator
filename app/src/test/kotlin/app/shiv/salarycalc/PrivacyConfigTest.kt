// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the privacy-related configuration for issues #25, #26, #45 and #46:
 * no permissions are added, Recents/screenshot protection is wired in, and the settings
 * store only persists appearance/privacy preferences.
 */
class PrivacyConfigTest {
    private fun appFile(path: String): File {
        val fromModule = File(path)
        return if (fromModule.exists()) fromModule else File("app/$path")
    }

    @Test
    fun manifest_hasNoPermissions_andPredictiveBackEnabled() {
        val raw = appFile("src/main/AndroidManifest.xml").readText()
        // Ignore comments: the manifest header explains that INTERNET is deliberately absent.
        val manifest = raw.replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")
        assertFalse(manifest.contains("<uses-permission"))
        assertFalse(manifest.contains("android.permission."))
        assertTrue(raw.contains("android:enableOnBackInvokedCallback=\"true\""))
    }

    @Test
    fun recentsAndScreenshotProtection_areWiredInMainActivity() {
        val src = appFile("src/main/kotlin/app/shiv/salarycalc/MainActivity.kt").readText()
        assertTrue(src.contains("setRecentsScreenshotEnabled(false)"))
        assertTrue(src.contains("FLAG_SECURE"))
        assertTrue(src.contains("window.addFlags"))
        assertTrue(src.contains("window.clearFlags"))
        assertTrue(src.contains("onResume"))
        assertTrue(src.contains("onPause"))
    }

    @Test
    fun settingsStore_persistsOnlyAppearanceAndPrivacyPreferences() {
        val src = appFile("src/main/kotlin/app/shiv/salarycalc/settings/SettingsStore.kt").readText()
        val keys =
            Regex("const val KEY_[A-Z_]+ = \"([^\"]+)\"")
                .findAll(src)
                .map { it.groupValues[1] }
                .toSet()
        assertEquals(
            setOf("theme_mode", "dynamic_color", "haptic_feedback", "block_screenshots", "nav_bar_style", "more_layout"),
            keys,
        )
    }
}
