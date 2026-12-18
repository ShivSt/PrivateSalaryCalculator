package com.privacy.salarycalc

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the Dependabot setup for the Gradle project and GitHub Actions workflows
 * (issues #35, #68). CI runs unit tests with the module directory (app/) as the
 * working directory, so the repository root is one level up.
 */
class DependabotConfigTest {

    private fun repoFile(path: String): File {
        val candidates = listOf(File("../$path"), File(path))
        return candidates.firstOrNull { it.exists() } ?: candidates.last()
    }

    private fun section(config: String, ecosystem: String): String {
        val marker = "- package-ecosystem: \"$ecosystem\""
        val start = config.indexOf(marker)
        assertTrue("missing $ecosystem entry in dependabot.yml", start >= 0)
        val next = config.indexOf("- package-ecosystem:", start + marker.length)
        return if (next < 0) config.substring(start) else config.substring(start, next)
    }

    @Test
    fun configEnablesWeeklyGradleAndGitHubActionsUpdates() {
        val file = repoFile(".github/dependabot.yml")
        assertTrue("missing .github/dependabot.yml", file.exists())
        val config = file.readText()

        assertTrue(config.contains("version: 2"))
        for (ecosystem in listOf("gradle", "github-actions")) {
            val block = section(config, ecosystem)
            assertTrue("$ecosystem should run weekly", block.contains("interval: \"weekly\""))
            assertTrue(
                "$ecosystem should cap open pull requests",
                block.contains("open-pull-requests-limit: 5")
            )
            assertTrue("$ecosystem should group updates", block.contains("groups:"))
            assertTrue(
                "$ecosystem should target the beta integration branch",
                block.contains("target-branch: beta")
            )
        }
    }

    @Test
    fun gradleGroupsSplitRoutineUpdatesFromMajorBumps() {
        val block = section(repoFile(".github/dependabot.yml").readText(), "gradle")

        // Routine AndroidX and toolchain bumps are batched; major updates are not,
        // so they remain individual PRs (e.g. the SDK/AGP upgrade tracked in #37).
        val groupNames = Regex("^ {6}([a-z][a-z0-9-]*):$", RegexOption.MULTILINE)
            .findAll(block)
            .map { it.groupValues[1] }
            .toList()
        assertTrue("expected androidX group: $groupNames", groupNames.contains("androidx"))
        assertTrue(
            "expected android-toolchain group: $groupNames",
            groupNames.contains("android-toolchain")
        )
        assertTrue(
            "gradle groups should limit batching to minor/patch updates",
            block.contains("update-types:") && !block.contains("\"major\"")
        )

        val actions = section(repoFile(".github/dependabot.yml").readText(), "github-actions")
        assertTrue(actions.contains("patterns:") && actions.contains("\"*\""))
    }
}
