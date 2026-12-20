package app.shiv.salarycalc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the contributor onboarding docs: CONTRIBUTING, the Code of Conduct, the PR
 * template and the issue forms stay wired to the project's branch, privacy and
 * changelog conventions.
 */
class ContributorDocsTest {

    private fun repoFile(path: String): File {
        val candidates = listOf(File("../$path"), File(path))
        return candidates.firstOrNull { it.exists() } ?: candidates.last()
    }

    @Test
    fun contributing_documentsBranchModelPrivacyGuardrailsAndChangelogRule() {
        val contributing = repoFile("CONTRIBUTING.md").readText()
        assertTrue(contributing.contains("PRs target `beta`"))
        assertTrue(contributing.contains("`main` is release-only"))
        assertTrue(contributing.contains("No new permissions"))
        assertTrue(contributing.contains("`INTERNET`"))
        assertTrue(contributing.contains("Never persist salary, tax or offer figures"))
        assertTrue(contributing.contains("## Changelog"))
        assertTrue(contributing.contains("[CHANGELOG.md](CHANGELOG.md)"))
        assertTrue(contributing.contains("docs/BUILDING.md"))
        assertTrue(contributing.contains("docs/RELEASING.md#version-bump-policy"))
        assertTrue(contributing.contains("good first issue"))
        assertTrue(contributing.contains("testDebugUnitTest"))
    }

    @Test
    fun codeOfConduct_isContributorCovenant21WithADiscussionsContact() {
        val coc = repoFile("CODE_OF_CONDUCT.md").readText()
        assertTrue(coc.startsWith("# Contributor Covenant Code of Conduct"))
        assertTrue(coc.contains("version 2.1"))
        assertTrue(coc.contains("## Enforcement Guidelines"))
        assertTrue(coc.contains("https://github.com/ShivSt/PrivateSalaryCalculator/discussions"))
        assertFalse("contact placeholder must be filled in", coc.contains("[INSERT CONTACT METHOD]"))
    }

    @Test
    fun pullRequestTemplate_mirrorsTheContributingChecklist() {
        val template = repoFile(".github/PULL_REQUEST_TEMPLATE.md").readText()
        assertTrue(template.contains("This PR targets `beta`"))
        assertTrue(template.contains("testDebugUnitTest"))
        assertTrue(template.contains("No new permissions"))
        assertTrue(template.contains("No salary, tax or offer figures persisted"))
        assertTrue(template.contains("CHANGELOG.md"))
        assertTrue(template.contains("Docs updated"))
    }

    @Test
    fun issueForms_offerFeatureAndBugWithPrefixesAndKeepBlankIssues() {
        val feature = repoFile(".github/ISSUE_TEMPLATE/1-feature_request.yml").readText()
        val bug = repoFile(".github/ISSUE_TEMPLATE/2-bug_report.yml").readText()
        val config = repoFile(".github/ISSUE_TEMPLATE/config.yml").readText()

        assertTrue(feature.contains("name: Request a feature"))
        assertTrue(feature.contains("title: \"feat: \""))
        assertTrue(feature.contains("labels: [\"enhancement\"]"))
        assertTrue(bug.contains("name: Report a bug"))
        assertTrue(bug.contains("title: \"bug: \""))
        assertTrue(bug.contains("labels: [\"bug\"]"))

        for ((kind, text) in listOf("feature" to feature, "bug" to bug)) {
            assertTrue("$kind form needs a description", text.contains("description:"))
            assertTrue("$kind form needs a body", text.contains("body:"))
            assertTrue("$kind form needs a required field", text.contains("required: true"))
            assertTrue("$kind form should start with YAML front matter", text.startsWith("name:"))
        }

        assertTrue("bug form should flag accuracy issues", bug.contains("tax"))
        assertTrue("bug form should flag privacy issues", bug.contains("privacy"))

        assertTrue("blank issues stay available", config.contains("blank_issues_enabled: true"))
        assertTrue(
            "the chooser should link Discussions",
            config.contains("https://github.com/ShivSt/PrivateSalaryCalculator/discussions")
        )
    }
}
