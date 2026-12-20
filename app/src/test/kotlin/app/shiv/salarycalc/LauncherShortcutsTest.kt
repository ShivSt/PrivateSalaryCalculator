package app.shiv.salarycalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the launcher shortcuts for issue #107: static shortcuts for the Salary,
 * Income Tax and Compare tabs, opened by MainActivity on cold and warm starts, with
 * no permissions and no stored data.
 */
class LauncherShortcutsTest {

    private fun appFile(path: String): File {
        val fromModule = File(path)
        return if (fromModule.exists()) fromModule else File("app/$path")
    }

    private fun repoFile(path: String): File {
        val candidates = listOf(File("../$path"), File(path))
        return candidates.firstOrNull { it.exists() } ?: candidates.last()
    }

    private fun shortcutsXml(): String = appFile("src/main/res/xml/shortcuts.xml").readText()

    @Test
    fun manifest_registersStaticShortcutsForMainActivity() {
        val raw = appFile("src/main/AndroidManifest.xml").readText()
        assertTrue(raw.contains("android:name=\"android.app.shortcuts\""))
        assertTrue(raw.contains("android:resource=\"@xml/shortcuts\""))
        assertTrue(
            "singleTop lets a running app receive shortcut intents in onNewIntent",
            raw.contains("android:launchMode=\"singleTop\"")
        )

        val manifest = raw.replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")
        assertFalse("shortcuts must not add permissions", manifest.contains("<uses-permission"))
        assertFalse("shortcuts must not add permissions", manifest.contains("android.permission."))
    }

    @Test
    fun shortcutsXml_definesOneShortcutPerTab() {
        val xml = shortcutsXml()
        val ids = Regex("android:shortcutId=\"([^\"]+)\"")
            .findAll(xml)
            .map { it.groupValues[1] }
            .toList()
        assertEquals(
            "one shortcut per bottom-bar tab, in tab order",
            listOf("salary", "tax", "compare"),
            ids
        )

        assertEquals("one intent per shortcut", 3, Regex("<intent").findAll(xml).count())
        assertEquals(
            3,
            Regex("android:targetClass=\"app\\.shiv\\.salarycalc\\.MainActivity\"")
                .findAll(xml).count()
        )
        assertEquals(
            3,
            Regex("android:targetPackage=\"app\\.shiv\\.salarycalc\"")
                .findAll(xml).count()
        )
        assertEquals(
            3,
            Regex("android:action=\"app\\.shiv\\.salarycalc\\.action\\.OPEN_TAB\"")
                .findAll(xml).count()
        )

        val indices = Regex(
            "android:name=\"app\\.shiv\\.salarycalc\\.extra\\.TAB_INDEX\"\\s+android:value=\"(\\d)\""
        ).findAll(xml).map { it.groupValues[1] }.toList()
        assertEquals("Salary=0, Income Tax=1, Compare=2", listOf("0", "1", "2"), indices)
    }

    @Test
    fun shortcutLabelsAndIcons_resolveToExistingResources() {
        val xml = shortcutsXml()
        val strings = appFile("src/main/res/values/strings.xml").readText()

        val stringRefs = Regex("@string/([a-z0-9_]+)")
            .findAll(xml)
            .map { it.groupValues[1] }
            .toList()
        assertEquals("short + long label per shortcut", 6, stringRefs.size)
        for (name in stringRefs) {
            assertTrue("missing @string/$name", strings.contains("name=\"$name\""))
        }
        assertTrue(xml.contains("android:shortcutShortLabel=\"@string/tab_salary\""))
        assertTrue(xml.contains("android:shortcutShortLabel=\"@string/tab_tax\""))
        assertTrue(xml.contains("android:shortcutShortLabel=\"@string/tab_compare\""))

        val icons = Regex("@drawable/([a-z0-9_]+)")
            .findAll(xml)
            .map { it.groupValues[1] }
            .toList()
        assertEquals("one icon per shortcut", 3, icons.size)
        for (name in icons) {
            assertTrue(
                "missing drawable/$name.xml",
                appFile("src/main/res/drawable/$name.xml").exists()
            )
        }
    }

    @Test
    fun mainActivity_opensRequestedTabOnColdAndWarmStart() {
        val main = appFile("src/main/kotlin/app/shiv/salarycalc/MainActivity.kt").readText()
        assertTrue(main.contains("app.shiv.salarycalc.action.OPEN_TAB"))
        assertTrue(main.contains("app.shiv.salarycalc.extra.TAB_INDEX"))
        assertTrue(
            "the launch intent should request a tab",
            main.contains("intent.requestedTabIndex()")
        )
        assertTrue(
            "a shortcut tapped while the app runs arrives in onNewIntent",
            main.contains("override fun onNewIntent(intent: Intent)")
        )
        assertTrue(main.contains("setIntent(intent)"))
        assertTrue(
            "a restored activity should keep its remembered tab instead of re-reading the intent",
            main.contains("savedInstanceState == null")
        )
        assertTrue(main.contains("rememberSaveable { mutableIntStateOf(requestedTab ?: 0) }"))
        assertTrue(main.contains("LaunchedEffect(requestedTab)"))
        assertTrue(main.contains("onRequestedTabHandled"))
    }

    @Test
    fun readmeFeaturesAndChangelog_mentionLauncherShortcuts() {
        assertTrue(repoFile("README.md").readText().contains("Launcher shortcuts"))
        assertTrue(repoFile("docs/FEATURES.md").readText().contains("Launcher shortcuts"))
        assertTrue(repoFile("CHANGELOG.md").readText().contains("#107"))
    }
}
