package com.privacy.salarycalc

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Guards repository conventions and workflow/version wiring (#10, #36, #42, #43, #68, #69). */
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

    @Test
    fun aboutScreen_readsVersionFromBuildConfig() {
        val gradle = repoFile("app/build.gradle.kts").readText()
        assertTrue(
            "app/build.gradle.kts should enable buildConfig",
            Regex("""buildConfig\s*=\s*true""").containsMatchIn(gradle)
        )

        val aboutScreen = repoFile(
            "app/src/main/java/com/privacy/salarycalc/ui/screens/AboutScreen.kt"
        ).readText()
        assertTrue(
            "AboutScreen should display BuildConfig.VERSION_NAME",
            aboutScreen.contains("BuildConfig.VERSION_NAME")
        )
        assertTrue(
            "AboutScreen should import BuildConfig",
            aboutScreen.contains("import com.privacy.salarycalc.BuildConfig")
        )

        val strings = repoFile("app/src/main/res/values/strings.xml").readText()
        val versionLine = strings.lines().firstOrNull { it.contains("name=\"about_version\"") }
        assertTrue("missing about_version string", versionLine != null)
        assertTrue(
            "about_version should format the version name instead of hardcoding it",
            versionLine?.contains("%1\$s") == true
        )
        assertTrue(
            "about_version should not hardcode a version number",
            versionLine?.contains("1.1.0") != true
        )
    }

    @Test
    fun androidCiWorkflow_runsOnMainAndBetaPushesAndPullRequests() {
        val file = repoFile(".github/workflows/android.yml")
        assertTrue("missing Android CI workflow", file.exists())
        val workflow = file.readText()
        assertTrue("workflow should run on push", workflow.contains("push:"))
        assertTrue("workflow should run on pull_request", workflow.contains("pull_request:"))
        val branchFilters = Regex("""branches:\s*\[\s*"main",\s*"beta"\s*]""")
            .findAll(workflow)
            .count()
        assertTrue(
            "push and pull_request should target main and beta, found $branchFilters filters",
            branchFilters == 2
        )
        assertTrue(
            "workflow should keep the Gradle wrapper lint/build/test job",
            workflow.contains("./gradlew lintDebug assembleDebug testDebugUnitTest")
        )
    }

    @Test
    fun releaseBumpPolicy_isDocumentedAndImplemented() {
        val docs = repoFile("docs/RELEASING.md").readText()
        assertTrue(docs.contains("## Version bump policy"))
        assertTrue(docs.contains("Release-As: X.Y.Z"))
        assertTrue(docs.contains("### Added"))
        assertTrue(docs.contains("### Fixed"))
        assertTrue(docs.contains("No GitHub labels"))
        assertTrue(docs.contains("never changes on ordinary"))
        assertTrue(docs.contains("scripts/release_version.py"))

        val script = repoFile("scripts/release_version.py")
        assertTrue("missing scripts/release_version.py", script.exists())
        val scriptText = script.readText()
        assertTrue(scriptText.contains("Release-As"))
        assertTrue(scriptText.contains("MINOR_HEADINGS"))
        assertTrue(scriptText.contains("PATCH_HEADINGS"))

        val workflow = repoFile(".github/workflows/android.yml").readText()
        assertTrue(
            "Android CI should run the release version bump tests",
            workflow.contains("python3 -m unittest discover -s scripts")
        )
    }

    @Test
    fun readme_documentsBetaIntegrationBranchModel() {
        val readme = repoFile("README.md").readText()
        assertTrue(readme.contains("## Branch model"))
        assertTrue(readme.contains("Feature and fix PRs target `beta`"))
        assertTrue(readme.contains("`main` is release-only"))
        assertTrue(readme.contains("`beta` → `main`"))
    }

    @Test
    fun dependencySubmissionWorkflow_runsOnMainAndDocumentsForkLimitation() {
        val file = repoFile(".github/workflows/dependency-submission.yml")
        assertTrue("missing dependency submission workflow", file.exists())
        val workflow = file.readText()
        assertTrue(
            "workflow should use the Gradle dependency submission action",
            workflow.contains("gradle/actions/dependency-submission@v6")
        )
        assertTrue(
            "workflow should request contents: write",
            workflow.contains("contents: write")
        )
        assertTrue(
            "workflow should stay green while Dependency graph is disabled",
            workflow.contains("dependency-graph-continue-on-failure: true")
        )
        assertTrue("workflow should run on push", workflow.contains("push:"))
        assertTrue("workflow should target main", workflow.contains("main"))
        assertTrue(
            "workflow should document the fork-PR limitation",
            workflow.contains("fork", ignoreCase = true)
        )
    }
}
