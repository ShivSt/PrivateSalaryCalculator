package app.shiv.salarycalc

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Guards the hand-rendered README previews until real device captures replace them (#87). */
class ScreenshotDocsTest {

    private fun repoFile(path: String): File {
        val candidates = listOf(File("../$path"), File(path))
        return candidates.firstOrNull { it.exists() } ?: candidates.last()
    }

    @Test
    fun readmePreviews_existForEveryMainScreen() {
        val readme = repoFile("README.md").readText()
        for (screen in listOf("salary", "tax", "compare", "settings")) {
            val path = "docs/screenshot-$screen.svg"
            assertTrue("README should preview $path", readme.contains(path))
            val file = repoFile(path)
            assertTrue("missing $path", file.exists())
            val svg = file.readText()
            assertTrue("$path should be a self-contained SVG", svg.startsWith("<svg"))
            assertTrue("$path should close properly", svg.trimEnd().endsWith("</svg>"))
        }
        assertTrue(
            "previews should stay marked as mockups",
            readme.contains("tracked in")
        )
        assertTrue(
            "README should link the real-screenshot issue",
            readme.contains("issues/87")
        )
    }
}
