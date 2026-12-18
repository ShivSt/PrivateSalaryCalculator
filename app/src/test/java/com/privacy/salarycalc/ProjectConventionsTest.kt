package com.privacy.salarycalc

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Guards the repository conventions added for issues #42 and #43. */
class ProjectConventionsTest {

    private fun repoFile(path: String): File {
        val candidates = listOf(File("../$path"), File(path))
        return candidates.firstOrNull { it.exists() } ?: candidates.last()
    }

    @Test
    fun editorConfig_matchesKotlinOfficialStyle() {
        val file = repoFile(".editorconfig")
        assertTrue("missing .editorconfig", file.exists())
        val cfg = file.readText()
        assertTrue(cfg.contains("root = true"))
        assertTrue(cfg.contains("indent_style = space"))
        assertTrue(cfg.contains("indent_size = 4"))
        assertTrue(cfg.contains("[*.{kt,kts}]"))
        assertTrue(cfg.contains("ktlint_code_style = ktlint_official"))
    }

    @Test
    fun changelog_usesKeepAChangelogFormatWithUnreleasedSection() {
        val file = repoFile("CHANGELOG.md")
        assertTrue("missing CHANGELOG.md", file.exists())
        val changelog = file.readText()
        assertTrue(changelog.contains("Keep a Changelog"))
        assertTrue(changelog.contains("## [Unreleased]"))
        assertTrue(changelog.contains("## [1.1.0]"))
        val unreleased = changelog
            .substringAfter("## [Unreleased]")
            .substringBefore("## [1.1.0]")
        assertTrue(unreleased.contains("### Added"))
    }

    @Test
    fun releasingDocs_documentVersionBumpAndTagInSameCommit() {
        val file = repoFile("docs/RELEASING.md")
        assertTrue("missing docs/RELEASING.md", file.exists())
        val docs = file.readText()
        assertTrue(docs.contains("versionCode"))
        assertTrue(docs.contains("versionName"))
        assertTrue(docs.contains("app/build.gradle.kts"))
        assertTrue(docs.contains("git tag"))
        assertTrue(docs.contains("same commit"))
    }
}
