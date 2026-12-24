#!/usr/bin/env python3
"""Repository conventions checked outside the Kotlin test suite (#134)."""

import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PKG = "app/shiv/salarycalc"


def read(path: str) -> str:
    return (ROOT / path).read_text(encoding="utf-8")


def exists(path: str) -> bool:
    return (ROOT / path).exists()


def app_read(path: str) -> str:
    return read(f"app/{path}")


def app_exists(path: str) -> bool:
    return exists(f"app/{path}")


def src(relative: str) -> str:
    return read(f"app/src/main/kotlin/{PKG}/{relative}")


def doc_corpus() -> str:
    """README plus every Markdown page in docs/."""
    parts = [read("README.md")]
    for page in sorted((ROOT / "docs").glob("*.md")):
        parts.append(page.read_text(encoding="utf-8"))
    return "\n".join(parts)


class ProjectConventionsTest(unittest.TestCase):
    def test_android_identifier_uses_app_shiv_namespace_and_kotlin_source_roots(self):
        gradle = read("app/build.gradle.kts")
        self.assertIn('namespace = "app.shiv.salarycalc"', gradle)
        self.assertIn('applicationId = "app.shiv.salarycalc"', gradle)
        main = f"app/src/main/kotlin/{PKG}/MainActivity.kt"
        self.assertTrue(exists(main), "main Kotlin sources should live under src/main/kotlin")
        packages = [line.strip() for line in read(main).splitlines()]
        self.assertIn("package app.shiv.salarycalc", packages)
        self.assertTrue(
            exists(f"app/src/test/kotlin/{PKG}/CalculatorStateTest.kt"),
            "unit tests should live under src/test/kotlin",
        )
        self.assertFalse(exists("app/src/main/java/com/privacy/salarycalc"))
        self.assertFalse(exists("app/src/main/java"))

    def test_editor_config_matches_kotlin_official_style(self):
        cfg = read(".editorconfig")
        for fragment in (
            "root = true",
            "indent_style = space",
            "indent_size = 4",
            "[*.{kt,kts}]",
            "ktlint_code_style = ktlint_official",
            "ktlint_function_naming_ignore_when_annotated_with = Composable",
        ):
            self.assertIn(fragment, cfg)
        workflow = read(".github/workflows/android.yml")
        self.assertIn("./gradlew ktlintCheck", workflow)

    def test_changelog_uses_keep_a_changelog_format_with_unreleased_section(self):
        changelog = read("CHANGELOG.md")
        for fragment in ("Keep a Changelog", "## [Unreleased]", "## [1.1.0]", "### Added"):
            self.assertIn(fragment, changelog)

    def test_releasing_docs_document_version_bump_and_tag_in_same_commit(self):
        docs = read("docs/RELEASING.md")
        for fragment in (
            "versionCode",
            "versionName",
            "app/build.gradle.kts",
            "git tag",
            "same commit",
            "Automatic release",
            "Manual release",
            "workflow_dispatch",
            "RELEASE_DEPLOY_KEY",
            "dry_run",
            "Release-As",
        ):
            self.assertIn(fragment, docs)

    def test_settings_navigation_keeps_three_tabs_and_uses_top_bar_settings_gear(self):
        main = read(f"app/src/main/kotlin/{PKG}/MainActivity.kt")
        self.assertEqual(3, len(re.findall(r"Tab\(R\.string\.", main)))
        for fragment in (
            "R.string.tab_salary",
            "R.string.tab_tax",
            "R.string.tab_compare",
            "Icons.Filled.Settings",
            "R.string.tooltip_settings",
            "TooltipIconButton(",
            "SettingsScreen(",
        ):
            self.assertIn(fragment, main)
        self.assertNotIn("R.string.tab_more", main)
        self.assertNotIn("ThemeMenu", main)
        self.assertNotIn("tooltip_change_theme", main)

        settings = src("ui/screens/SettingsScreen.kt")
        self.assertIsNone(
            re.search(r"(?m)^\s*SectionCard\(", settings),
            "every Settings section should use ExpandableSectionCard",
        )
        expandable = len(re.findall(r"ExpandableSectionCard\(", settings))
        collapsed = len(re.findall(r"initiallyExpanded\s*=\s*false", settings))
        self.assertGreaterEqual(expandable, 6)
        self.assertEqual(
            expandable, collapsed, "every Settings section should be collapsed by default"
        )
        self.assertNotIn("initiallyExpanded = true", settings)
        self.assertIn("https://github.com/ShivSt/PrivateSalaryCalculator", settings)
        self.assertIn("LocalUriHandler", settings)
        self.assertIn("R.string.about_github_repo", settings)

    def test_top_bar_uses_continuous_collapsing_banner_for_every_destination(self):
        main = read(f"app/src/main/kotlin/{PKG}/MainActivity.kt")
        self.assertNotIn("LargeTopAppBar(", main)
        self.assertNotIn("containerColor = MaterialTheme.colorScheme.primary", main)
        for fragment in (
            "CollapsingTitleTopBar(",
            "EXPANDED_TITLE_SCALE = 2f",
            "exitUntilCollapsedScrollBehavior",
            "rememberTopAppBarState",
            "nestedScroll(scrollBehavior.nestedScrollConnection)",
            "TopAppBarScrollBehavior",
        ):
            self.assertIn(fragment, main)
        self.assertEqual(4, len(re.findall(r"=\s*rememberCollapsingTopBarBehavior\(\)", main)))

    def test_settings_features_render_as_independent_bullet_rows(self):
        settings = src("ui/screens/SettingsScreen.kt")
        self.assertNotIn("about_features_body", settings)
        self.assertIn("BulletPoint(stringResource(R.string.feature_point_", settings)
        strings = read("app/src/main/res/values/strings.xml")
        self.assertEqual(9, len(re.findall(r'name="(feature_point_[a-z0-9_]+)"', strings)))
        self.assertNotIn("\u2022", strings)
        self.assertNotIn("\\n", strings)

    def test_settings_opens_and_closes_with_horizontal_slide_transition(self):
        main = read(f"app/src/main/kotlin/{PKG}/MainActivity.kt")
        for fragment in (
            "AnimatedVisibility(",
            "slideInHorizontally(",
            "slideOutHorizontally(",
            'SaveableStateProvider("settings")',
        ):
            self.assertIn(fragment, main)
        # The whole Settings page (top bar included) slides, and the tab bar is
        # underneath it rather than part of the Settings layout (#121).
        overlay = main[main.index("AnimatedVisibility(") :]
        for fragment in ("Scaffold(", "R.string.settings_title", "settingsTopBarBehavior"):
            self.assertIn(fragment, overlay)
        self.assertLess(main.index("NavigationBar"), main.index("AnimatedVisibility("))

    def test_settings_screen_reads_version_from_build_config(self):
        gradle = read("app/build.gradle.kts")
        self.assertRegex(gradle, r"buildConfig\s*=\s*true")
        settings = src("ui/screens/SettingsScreen.kt")
        self.assertIn("BuildConfig.VERSION_NAME", settings)
        self.assertIn("import app.shiv.salarycalc.BuildConfig", settings)
        strings = read("app/src/main/res/values/strings.xml")
        version_line = next(
            (line for line in strings.splitlines() if 'name="about_version"' in line), None
        )
        self.assertIsNotNone(version_line, "missing about_version string")
        self.assertIn("%1$s", version_line)
        self.assertNotIn("1.1.0", version_line)

    def test_android_ci_workflow_runs_on_main_and_beta_pushes_and_pull_requests(self):
        workflow = read(".github/workflows/android.yml")
        self.assertIn("push:", workflow)
        self.assertIn("pull_request:", workflow)
        branch_filters = len(re.findall(r'branches:\s*\[\s*"main",\s*"beta"\s*]', workflow))
        self.assertEqual(2, branch_filters)
        self.assertIn("schedule:", workflow)
        self.assertRegex(workflow, r'cron:\s*"\d+ \d+ \* \* \d"')
        self.assertRegex(workflow, r"(?m)^  test:\s*$")
        self.assertRegex(workflow, r"(?m)^  build:\s*$")
        self.assertIn("needs: test", workflow)
        self.assertIn("needs.test.result != 'success'", workflow)
        self.assertIn("./gradlew testDebugUnitTest", workflow)
        self.assertIn("./gradlew lintDebug assembleDebug assembleRelease", workflow)
        self.assertIn("app/build/outputs/apk/debug/PrivateSalaryCalc-debug.apk", workflow)
        self.assertIn("app/build/outputs/apk/release/PrivateSalaryCalc-unsigned.apk", workflow)

    def test_github_actions_are_pinned_to_full_commit_shas(self):
        workflows = sorted((ROOT / ".github" / "workflows").glob("*.yml"))
        self.assertTrue(workflows)
        for workflow in workflows:
            for line in workflow.read_text(encoding="utf-8").splitlines():
                if "uses:" not in line:
                    continue
                ref = re.search(r"uses:\s*([^\s#]+)", line).group(1)
                action, _, version = ref.partition("@")
                self.assertTrue(
                    re.fullmatch(r"[0-9a-f]{40}", version),
                    f"{workflow.name}: {action} must be pinned to a commit SHA, got {version!r}",
                )
                self.assertIn(
                    "# v",
                    line,
                    f"{workflow.name}: keep the version in a comment next to the SHA",
                )

    def test_release_bump_policy_is_documented_and_implemented(self):
        docs = read("docs/RELEASING.md")
        for fragment in (
            "## Version bump policy",
            "Release-As: X.Y.Z",
            "### Added",
            "### Fixed",
            "No GitHub labels",
            "never changes on ordinary",
            "scripts/release_version.py",
        ):
            self.assertIn(fragment, docs)
        script = read("scripts/release_version.py")
        for fragment in ("Release-As", "MINOR_HEADINGS", "PATCH_HEADINGS"):
            self.assertIn(fragment, script)
        workflow = read(".github/workflows/android.yml")
        self.assertIn("python3 -m unittest discover -s scripts", workflow)

    def test_release_workflow_automates_beta_to_main_and_manual_releases(self):
        workflow = read(".github/workflows/release.yml")
        self.assertIn("push:", workflow)
        self.assertIn('branches: [ "main" ]', workflow)
        self.assertNotIn("pull_request:", workflow)
        self.assertNotIn("github.event.pull_request", workflow)
        for fragment in (
            "startsWith(github.event.head_commit.message || '', 'chore(release): ')",
            "commits/${COMMIT_SHA}/pulls",
            "release-pr-body.txt",
            "needs.build.result == 'success'",
            "workflow_dispatch:",
            "bump:",
            "dry_run:",
            "scripts/prepare_release.py",
            "environment: release-android",
        ):
            self.assertIn(fragment, workflow)

        for fragment in (
            "./gradlew lintDebug testDebugUnitTest assembleRelease",
            "chore(release):",
            "git tag -a",
            "gh release create",
            "--notes-file",
            "Sync main back into beta",
            "RELEASE_DEPLOY_KEY",
            "group: release",
            "cancel-in-progress: false",
            "needs: build",
            "name: release-metadata",
            "actions/download-artifact@",
            "# v8",
            "attest-build-provenance",
            "attestations: write",
            "id-token: write",
            "sha256sum",
            "Signing certificate SHA-256",
        ):
            self.assertIn(fragment, workflow)
        self.assertRegex(workflow, r"(?m)^  build:\s*$")
        self.assertRegex(workflow, r"(?m)^  release:\s*$")

        docs = read("docs/RELEASING.md")
        for fragment in (
            "triggers **Android Release** on `refs/heads/main`",
            "refs/pull/N/merge",
            "chore(release): ",
            "starts one extra",
        ):
            self.assertIn(fragment, docs)

    def test_compose_ui_smoke_tests_use_robolectric_and_cover_issue_33_cases(self):
        gradle = read("app/build.gradle.kts")
        self.assertIn("isIncludeAndroidResources = true", gradle)
        for dependency in (
            "androidx.compose.ui:ui-test-junit4",
            "androidx.compose.ui:ui-test-manifest",
            "androidx.test:core:",
            "androidx.test.ext:junit:",
            "org.robolectric:robolectric:",
        ):
            self.assertIn(dependency, gradle)
        self.assertIn("testImplementation(composeBom)", gradle)

        smoke = read(f"app/src/test/kotlin/{PKG}/ComposeSmokeTest.kt")
        for fragment in (
            "RobolectricTestRunner",
            "createAndroidComposeRule<MainActivity>()",
            "Annual CTC (Cost to Company)",
            "Old Regime",
            "Open settings",
            "Appearance",
            "ThemeMode.DARK",
        ):
            self.assertIn(fragment, smoke)

        theme = read(f"app/src/test/kotlin/{PKG}/ThemeComposeTest.kt")
        for fragment in (
            "RobolectricTestRunner",
            "SalaryCalcTheme(",
            "MaterialTheme.colorScheme.background",
        ):
            self.assertIn(fragment, theme)

        workflow = read(".github/workflows/android.yml")
        self.assertIn("Run JVM unit tests (including Compose smoke tests)", workflow)
        self.assertIn("./gradlew testDebugUnitTest", workflow)
        self.assertIn("Upload unit test reports", workflow)

    def test_readme_documents_beta_integration_branch_model(self):
        corpus = doc_corpus()
        for fragment in (
            "## Branch model",
            "Feature and fix PRs target `beta`",
            "`main` is release-only",
            "`beta` → `main`",
        ):
            self.assertIn(fragment, corpus)

    def test_readme_and_release_docs_cover_ci_badges_apk_download_and_branch_protection(self):
        readme = doc_corpus()
        for fragment in (
            "actions/workflows/android.yml/badge.svg",
            "img.shields.io/github/v/release/ShivSt/PrivateSalaryCalculator",
            "apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/ShivSt/PrivateSalaryCalculator",
            "docs/images/get-it-on-github.png",
            "docs/images/get-it-on-obtainium.png",
            "## Continuous integration",
            "JDK 21",
            "Gradle wrapper",
            "./gradlew testDebugUnitTest",
        ):
            self.assertIn(fragment, readme)

        for fragment in (
            "./gradlew lintDebug assembleDebug assembleRelease",
            "Robolectric",
            "`test`",
            "### Branch protection",
            "Require status checks to pass",
            "`build`",
            "releases/latest",
            "PrivateSalaryCalc.apk",
            "release-android",
            "#release-signing",
        ):
            self.assertIn(fragment, readme)
        self.assertLess(
            readme.index("github/v/release"), readme.index("docs/images/get-it-on-github.png")
        )
        self.assertTrue(exists("docs/images/get-it-on-github.png"))
        self.assertTrue(exists("docs/images/get-it-on-obtainium.png"))
        self.assertNotIn("app-release.apk", readme)
        self.assertNotIn("app-debug.apk", readme)

        docs = read("docs/RELEASING.md")
        for fragment in (
            "## Continuous integration",
            "./gradlew testDebugUnitTest",
            "./gradlew lintDebug assembleDebug assembleRelease",
            "Robolectric",
            "`test`",
            "### Branch protection",
            "Require status checks to pass",
            "`build`",
            "## Downloading a release",
            "releases/latest",
            "PrivateSalaryCalc.apk",
            "workflow_dispatch",
            "### Release signing",
        ):
            self.assertIn(fragment, docs)
        self.assertNotIn("app-release.apk", docs)
        self.assertNotIn("app-debug.apk", docs)

    def test_release_signing_uses_environment_secrets_and_keeps_keystores_out_of_git(self):
        gitignore = read(".gitignore")
        for pattern in ("*.jks", "*.keystore", "*.p12", "*.pfx", "keystore.properties"):
            self.assertIn(pattern, gitignore)

        gradle = read("app/build.gradle.kts")
        for name in (
            "RELEASE_KEYSTORE_PATH",
            "RELEASE_STORE_PASSWORD",
            "RELEASE_KEY_ALIAS",
            "RELEASE_KEY_PASSWORD",
        ):
            self.assertIn(f'"{name}"', gradle)
        for fragment in (
            "Incomplete release signing configuration",
            "signingConfigs {",
            'create("release")',
            "storeFile = requireNotNull(releaseKeystoreFile)",
            'signingConfig = signingConfigs.getByName("release")',
            "isMinifyEnabled = true",
            "isShrinkResources = true",
        ):
            self.assertIn(fragment, gradle)
        self.assertNotIn('storePassword = "', gradle)
        self.assertNotIn('keyPassword = "', gradle)

        workflow = read(".github/workflows/release.yml")
        self.assertIn("environment: release-android", workflow)
        for secret in (
            "RELEASE_KEYSTORE_BASE64",
            "RELEASE_STORE_PASSWORD",
            "RELEASE_KEY_ALIAS",
            "RELEASE_KEY_PASSWORD",
        ):
            self.assertIn(f"secrets.{secret}", workflow)
        for fragment in (
            "RELEASE_KEYSTORE_PATH",
            "base64 --decode",
            "-name apksigner",
            "verify --verbose --print-certs",
            "app/build/outputs/apk/release/PrivateSalaryCalc.apk",
            "name: PrivateSalaryCalc",
            "Remove decoded keystore",
            "if: always()",
        ):
            self.assertIn(fragment, workflow)
        self.assertNotIn("app-release.apk", workflow)
        self.assertNotIn("assembleDebug", workflow)
        self.assertNotIn("app-debug", workflow)

        docs = read("docs/RELEASING.md")
        for fragment in (
            "### Release signing",
            "keytool -genkeypair",
            "release-android",
            "RELEASE_KEYSTORE_BASE64",
            "RELEASE_KEYSTORE_PATH",
            "RELEASE_STORE_PASSWORD",
            "RELEASE_KEY_ALIAS",
            "RELEASE_KEY_PASSWORD",
            "apksigner verify --verbose --print-certs",
            "Selected branches and tags",
            "Key rotation and loss",
        ):
            self.assertIn(fragment, docs)

    def test_apk_output_names_are_versionless_private_salary_calc_files(self):
        gradle = read("app/build.gradle.kts")
        for fragment in ("androidComponents {", "onVariants {", "outputFileName.set("):
            self.assertIn(fragment, gradle)

        name_lines = [l for l in gradle.splitlines() if '"PrivateSalaryCalc' in l and '.apk"' in l]
        for apk in (
            '"PrivateSalaryCalc.apk"',
            '"PrivateSalaryCalc-unsigned.apk"',
            '"PrivateSalaryCalc-debug.apk"',
        ):
            self.assertTrue(any(apk in line for line in name_lines), f"missing APK name {apk}")
        for line in name_lines:
            self.assertNotIn("versionName", line)
            self.assertNotIn("versionCode", line)
            self.assertNotIn("variant.version", line)

        workflow = read(".github/workflows/release.yml")
        release_apk = "app/build/outputs/apk/release/PrivateSalaryCalc.apk"
        self.assertIn(f'APK="{release_apk}"', workflow)
        self.assertIn(f"path: {release_apk}", workflow)
        self.assertGreaterEqual(workflow.count(release_apk), 3)
        self.assertIn("name: PrivateSalaryCalc", workflow)
        self.assertNotIn("app-release.apk", workflow)
        self.assertNotIn("app-release-unsigned.apk", workflow)

        docs = read("docs/RELEASING.md")
        for fragment in (
            "PrivateSalaryCalc-debug.apk",
            "PrivateSalaryCalc-unsigned.apk",
            "No filename includes the version or tag",
        ):
            self.assertIn(fragment, docs)

    def test_dependency_submission_workflow_runs_on_main_and_documents_fork_limitation(self):
        workflow = read(".github/workflows/dependency-submission.yml")
        for fragment in (
            "gradle/actions/dependency-submission@",
            "contents: write",
            "dependency-graph-continue-on-failure: true",
            "dependency-graph/sbom",
            "::warning::",
            "push:",
            "main",
        ):
            self.assertIn(fragment, workflow)
        self.assertIn("fork", workflow.lower())

    def test_financial_year_selector_lives_in_top_bar_and_each_tab_keeps_its_own_reset(self):
        main = read(f"app/src/main/kotlin/{PKG}/MainActivity.kt")
        self.assertIn("CompactDropdownSelector(", main)
        self.assertIn("calculatorState.fy", main)
        self.assertNotIn("RestartAlt", main)
        self.assertNotIn("calculatorState.reset()", main)

        salary = src("ui/screens/SalaryScreen.kt")
        tax = src("ui/screens/TaxScreen.kt")
        self.assertNotIn("FinancialYear.entries", salary)
        self.assertNotIn("FinancialYear.entries", tax)
        self.assertIn("state.resetSalaryInputs()", salary)
        self.assertIn("R.string.reset_salary_inputs", salary)
        self.assertIn("state.resetTaxInputs()", tax)
        self.assertIn("R.string.reset_tax_inputs", tax)

        settings = src("ui/screens/SettingsScreen.kt")
        self.assertIn("R.string.label_reference_financial_year", settings)

        summary = src("ui/components/SummaryActions.kt")
        for fragment in ("Row(", "OutlinedButton(", "Button("):
            self.assertIn(fragment, summary)

    def test_fastlane_metadata_is_ready_for_app_listing(self):
        meta = ROOT / "fastlane" / "metadata" / "android" / "en-US"
        for name in ("title.txt", "short_description.txt", "full_description.txt"):
            self.assertTrue((meta / name).is_file(), f"missing fastlane {name}")
        self.assertEqual(
            "Salary Calculator", (meta / "title.txt").read_text(encoding="utf-8").strip()
        )
        short = (meta / "short_description.txt").read_text(encoding="utf-8").strip()
        self.assertTrue(0 < len(short) <= 80, f"short description is {len(short)} chars")
        self.assertIn("internet", short.lower())
        full = (meta / "full_description.txt").read_text(encoding="utf-8")
        self.assertGreater(len(full), 200)
        self.assertIn("- ", full, "full description should use bullet points")

        version_code = re.search(r"versionCode\s*=\s*(\d+)", read("app/build.gradle.kts"))
        self.assertIsNotNone(version_code, "versionCode missing in app/build.gradle.kts")
        changelog = meta / "changelogs" / f"{version_code.group(1)}.txt"
        self.assertTrue(changelog.is_file(), f"missing Fastlane changelog {changelog.name}")
        notes = changelog.read_text(encoding="utf-8").strip()
        self.assertTrue(0 < len(notes) <= 500, f"changelog must be 1-500 chars, got {len(notes)}")

        png_magic = b"\x89PNG\r\n\x1a\n"
        icon = (meta / "images" / "icon.png").read_bytes()
        self.assertEqual(png_magic, icon[:8], "icon.png should be a PNG")
        size = (int.from_bytes(icon[16:20], "big"), int.from_bytes(icon[20:24], "big"))
        self.assertEqual((512, 512), size, "icon.png should be 512x512")

        readme = read("README.md")
        shots = sorted((meta / "images" / "phoneScreenshots").glob("*.png"))
        self.assertEqual(8, len(shots), "expected light and dark screenshots for every page")
        for shot in shots:
            self.assertEqual(png_magic, shot.read_bytes()[:8], f"{shot.name} should be a PNG")
            relative = shot.relative_to(ROOT).as_posix()
            self.assertIn(relative, readme, f"README should show {relative}")

    def test_release_apk_disables_dependency_metadata(self):
        gradle = read("app/build.gradle.kts")
        self.assertIn("dependenciesInfo {", gradle)
        block = gradle[gradle.index("dependenciesInfo {") :]
        block = block[: block.index("}")]
        self.assertIn("includeInApk = false", block)
        self.assertIn("includeInBundle = false", block)

    def test_release_workflow_scopes_permissions_per_job(self):
        workflow = read(".github/workflows/release.yml")
        self.assertIn("permissions:\n  contents: read", workflow)
        build_job = workflow[workflow.index("  build:"):workflow.index("  release:")]
        self.assertNotIn("contents: write", build_job)
        self.assertNotIn("pull-requests: write", build_job)
        release_job = workflow[workflow.index("  release:"):]
        self.assertIn("permissions:", release_job)
        self.assertIn("contents: write", release_job)
        self.assertIn("pull-requests: write", release_job)

    def test_dependency_review_and_runtime_report_are_wired(self):
        review = read(".github/workflows/dependency-review.yml")
        self.assertIn("pull_request:", review)
        self.assertIn("actions/dependency-review-action@", review)
        self.assertIn("contents: read", review)

        ci = read(".github/workflows/android.yml")
        self.assertIn("--configuration releaseRuntimeClasspath", ci)
        self.assertIn("name: runtime-dependencies", ci)

    def test_architecture_guide_documents_the_code_map_and_fy_workflow(self):
        self.assertIn("docs/ARCHITECTURE.md", read("README.md"))
        self.assertIn("docs/ARCHITECTURE.md", read("CONTRIBUTING.md"))

        architecture = read("docs/ARCHITECTURE.md")
        for heading in (
            "## Package map",
            "## State and data flow",
            "## TaxConfig",
            "## Adding a financial year",
        ):
            self.assertIn(heading, architecture)
        for path in (
            "app/src/main/kotlin/app/shiv/salarycalc/logic",
            "app/src/main/kotlin/app/shiv/salarycalc/model/TaxConfig.kt",
            "app/src/main/kotlin/app/shiv/salarycalc/model/TaxDataBlocks.kt",
            "app/src/main/kotlin/app/shiv/salarycalc/model/Fy2026_27.kt",
            "app/src/main/kotlin/app/shiv/salarycalc/ui/state/CalculatorProjections.kt",
            "app/src/main/kotlin/app/shiv/salarycalc/settings/SettingsStore.kt",
        ):
            self.assertTrue(exists(path), f"ARCHITECTURE.md references missing {path}")

    def test_license_is_gpl3_or_later_with_spdx_headers(self):
        license_text = read("LICENSE")
        self.assertIn("GNU GENERAL PUBLIC LICENSE", license_text)
        self.assertIn("Version 3, 29 June 2007", license_text)
        self.assertNotIn("MIT License", license_text)

        readme = read("README.md")
        self.assertIn("License-GPLv3", readme)
        self.assertIn("GPL-3.0-or-later", readme)
        self.assertNotIn("License-MIT", readme)
        self.assertIn("Releases up to v1.4.0 were published under the MIT License", readme)
        self.assertIn("GPL-3.0-or-later", read("CONTRIBUTING.md"))

        spdx = "// SPDX-License-Identifier: GPL-3.0-or-later"
        sources = sorted((ROOT / "app" / "src").rglob("*.kt"))
        sources += [
            ROOT / "build.gradle.kts",
            ROOT / "settings.gradle.kts",
            ROOT / "app" / "build.gradle.kts",
        ]
        for path in sources:
            first_line = path.read_text(encoding="utf-8").splitlines()[0]
            self.assertEqual(spdx, first_line, f"{path} is missing the SPDX header")


class UiPolishTest(unittest.TestCase):
    def test_haptics_use_compose_feedback_without_adding_permissions(self):
        haptics = src("ui/components/Haptics.kt")
        for fragment in (
            "LocalHapticFeedback",
            "performHapticFeedback",
            "HapticFeedbackType.Confirm",
            "LocalHapticsEnabled",
        ):
            self.assertIn(fragment, haptics)
        self.assertIn("LocalHapticsEnabled provides", src("MainActivity.kt"))
        for path in (
            "MainActivity.kt",
            "ui/components/Choosers.kt",
            "ui/components/Common.kt",
            "ui/components/SummaryActions.kt",
            "ui/screens/CompareScreen.kt",
            "ui/screens/TaxScreen.kt",
        ):
            self.assertIn("rememberHaptic", src(path), path)
        manifest = re.sub(r"<!--.*?-->", "", app_read("src/main/AndroidManifest.xml"), flags=re.S)
        self.assertNotIn("VIBRATE", manifest)
        self.assertNotIn("<uses-permission", manifest)

    def test_tooltips_cover_icon_buttons_and_preserve_content_descriptions(self):
        tooltips = src("ui/components/Tooltips.kt")
        for fragment in ("TooltipBox", "PlainTooltip", "contentDescription = contentDescription"):
            self.assertIn(fragment, tooltips)

        main = src("MainActivity.kt")
        for fragment in ("TooltipIconButton(", "R.string.tooltip_settings", "R.string.tooltip_back"):
            self.assertIn(fragment, main)
        self.assertNotIn("tooltip_change_theme", main)
        self.assertNotIn('contentDescription = "', main)

        self.assertIn("R.string.tooltip_reset_salary_inputs", src("ui/screens/SalaryScreen.kt"))
        self.assertIn("R.string.tooltip_reset_tax_inputs", src("ui/screens/TaxScreen.kt"))
        compare = src("ui/screens/CompareScreen.kt")
        self.assertIn("WithTooltip(", compare)
        self.assertIn("R.string.tooltip_reset_offers", compare)

        strings = read("app/src/main/res/values/strings.xml")
        for key in (
            "tooltip_reset_salary_inputs",
            "tooltip_reset_tax_inputs",
            "tooltip_settings",
            "tooltip_back",
            "tooltip_reset_offers",
            "tooltip_copy_summary",
            "tooltip_share_summary",
        ):
            self.assertIn(f'name="{key}"', strings)
        self.assertNotIn('name="tooltip_change_theme"', strings)

    def test_user_facing_strings_are_centralised_in_strings_xml(self):
        strings = read("app/src/main/res/values/strings.xml")
        for key in (
            "tab_salary", "tab_tax", "tab_compare", "settings_title",
            "your_ctc_title", "deductions_title", "tax_income_details_title",
            "compare_offer_a", "compare_offer_b", "about_appearance_title",
            "about_github_repo", "tooltip_settings", "tooltip_back",
            "summary_salary_title", "summary_tax_title", "summary_disclaimer",
        ):
            self.assertIn(f'name="{key}"', strings)
        self.assertNotIn('name="tab_more"', strings)

        ui_files = (
            "MainActivity.kt",
            "ui/components/Common.kt",
            "ui/components/Choosers.kt",
            "ui/components/SummaryActions.kt",
            "ui/components/fields/AgeBandChooser.kt",
            "ui/components/fields/BasicPercentSlider.kt",
            "ui/components/fields/DeductionsSection.kt",
            "ui/components/fields/MetroCitySwitch.kt",
            "ui/components/fields/RegimeSelector.kt",
            "ui/screens/SettingsScreen.kt",
            "ui/screens/CompareScreen.kt",
            "ui/screens/SalaryScreen.kt",
            "ui/screens/TaxScreen.kt",
            "ui/sections/compare/CompareAssumptionsSection.kt",
            "ui/sections/compare/CompareResultsSection.kt",
            "ui/sections/compare/OfferEditorSection.kt",
            "ui/sections/salary/SalaryInputSections.kt",
            "ui/sections/salary/SalaryRegimeCheckSection.kt",
            "ui/sections/salary/SalaryResultsSection.kt",
            "ui/sections/tax/HraSection.kt",
            "ui/sections/tax/Section80cTrackerSection.kt",
            "ui/sections/tax/TaxInputsSection.kt",
            "ui/sections/tax/TaxResultsSection.kt",
        )

        literal_text = re.compile(r'\bText\(\s*"[^"]+')
        literal_content_description = re.compile(r'contentDescription\s*=\s*"[^"]+')
        for path in ui_files:
            source = src(path)
            self.assertIsNone(literal_text.search(source), f"{path} hardcodes a Text literal")
            self.assertIsNone(
                literal_content_description.search(source),
                f"{path} hardcodes a contentDescription literal",
            )

    def test_employer_nps_rate_comes_from_tax_data_instead_of_ui_literals(self):
        for path in (
            "ui/sections/salary/SalaryInputSections.kt",
            "ui/sections/tax/TaxInputsSection.kt",
            "ui/sections/compare/OfferEditorSection.kt",
        ):
            source = src(path)
            self.assertNotIn("14 else 10", source)
            self.assertIn("CalculatorProjections.employerNpsRatePercent", source)

    def test_screenshot_flag_is_written_synchronously(self):
        store = src("settings/SettingsStore.kt")
        # Security flag: commit = true so a crash right after the toggle cannot lose it.
        self.assertIn("prefs.edit(commit = true) { putBoolean(KEY_BLOCK_SCREENSHOTS, value) }", store)
        self.assertNotIn("putBoolean(KEY_BLOCK_SCREENSHOTS, value).apply()", store)


class ContributorDocsTest(unittest.TestCase):
    def test_contributing_documents_branch_model_privacy_guardrails_and_changelog_rule(self):
        contributing = read("CONTRIBUTING.md")
        for fragment in (
            "PRs target `beta`",
            "`main` is release-only",
            "No new permissions",
            "`INTERNET`",
            "Never persist salary, tax or offer figures",
            "## Changelog",
            "[CHANGELOG.md](CHANGELOG.md)",
            "docs/BUILDING.md",
            "docs/RELEASING.md#version-bump-policy",
            "good first issue",
            "testDebugUnitTest",
        ):
            self.assertIn(fragment, contributing)

    def test_code_of_conduct_is_contributor_covenant_21_with_a_discussions_contact(self):
        coc = read("CODE_OF_CONDUCT.md")
        self.assertTrue(coc.startswith("# Contributor Covenant Code of Conduct"))
        for fragment in (
            "version 2.1",
            "## Enforcement Guidelines",
            "https://github.com/ShivSt/PrivateSalaryCalculator/discussions",
        ):
            self.assertIn(fragment, coc)
        self.assertNotIn("[INSERT CONTACT METHOD]", coc)

    def test_pull_request_template_mirrors_the_contributing_checklist(self):
        template = read(".github/PULL_REQUEST_TEMPLATE.md")
        for fragment in (
            "This PR targets `beta`",
            "testDebugUnitTest",
            "No new permissions",
            "No salary, tax or offer figures persisted",
            "CHANGELOG.md",
            "Docs updated",
        ):
            self.assertIn(fragment, template)

    def test_issue_forms_offer_feature_and_bug_with_prefixes_and_keep_blank_issues(self):
        feature = read(".github/ISSUE_TEMPLATE/1-feature_request.yml")
        bug = read(".github/ISSUE_TEMPLATE/2-bug_report.yml")
        config = read(".github/ISSUE_TEMPLATE/config.yml")

        self.assertIn("name: Request a feature", feature)
        self.assertIn('title: "feat: "', feature)
        self.assertIn('labels: ["enhancement"]', feature)
        self.assertIn("name: Report a bug", bug)
        self.assertIn('title: "bug: "', bug)
        self.assertIn('labels: ["bug"]', bug)

        for kind, text in (("feature", feature), ("bug", bug)):
            self.assertIn("description:", text, f"{kind} form needs a description")
            self.assertIn("body:", text, f"{kind} form needs a body")
            self.assertIn("required: true", text, f"{kind} form needs a required field")
            self.assertTrue(
                text.startswith("name:"), f"{kind} form should start with YAML front matter"
            )

        self.assertIn("tax", bug)
        self.assertIn("privacy", bug)
        self.assertIn("blank_issues_enabled: true", config)
        self.assertIn("https://github.com/ShivSt/PrivateSalaryCalculator/discussions", config)


class DependabotConfigTest(unittest.TestCase):
    @staticmethod
    def section(config: str, ecosystem: str) -> str:
        marker = f'- package-ecosystem: "{ecosystem}"'
        start = config.index(marker)
        next_start = config.find("- package-ecosystem:", start + len(marker))
        return config[start:] if next_start < 0 else config[start:next_start]

    def test_config_enables_weekly_gradle_and_github_actions_updates(self):
        config = read(".github/dependabot.yml")
        self.assertIn("version: 2", config)
        for ecosystem in ("gradle", "github-actions"):
            block = self.section(config, ecosystem)
            self.assertIn('interval: "weekly"', block, ecosystem)
            self.assertIn("open-pull-requests-limit: 5", block, ecosystem)
            self.assertIn("groups:", block, ecosystem)
            self.assertIn("target-branch: beta", block, ecosystem)

    def test_gradle_groups_split_routine_updates_from_major_bumps(self):
        config = read(".github/dependabot.yml")
        block = self.section(config, "gradle")
        group_names = re.findall(r"^ {6}([a-z][a-z0-9-]*):$", block, flags=re.M)
        self.assertIn("androidx", group_names)
        self.assertIn("android-toolchain", group_names)
        self.assertIn("update-types:", block)
        self.assertNotIn('"major"', block)
        actions = self.section(config, "github-actions")
        self.assertIn("patterns:", actions)
        self.assertIn('"*"', actions)


class LauncherShortcutsTest(unittest.TestCase):
    @staticmethod
    def shortcuts_xml() -> str:
        return app_read("src/main/res/xml/shortcuts.xml")

    def test_manifest_registers_static_shortcuts_for_main_activity(self):
        raw = app_read("src/main/AndroidManifest.xml")
        self.assertIn('android:name="android.app.shortcuts"', raw)
        self.assertIn('android:resource="@xml/shortcuts"', raw)
        self.assertIn('android:launchMode="singleTop"', raw)
        manifest = re.sub(r"<!--.*?-->", "", raw, flags=re.S)
        self.assertNotIn("<uses-permission", manifest)
        self.assertNotIn("android.permission.", manifest)

    def test_shortcuts_xml_defines_one_shortcut_per_tab(self):
        xml = self.shortcuts_xml()
        ids = re.findall(r'android:shortcutId="([^"]+)"', xml)
        self.assertEqual(["salary", "tax", "compare"], ids)
        self.assertEqual(3, len(re.findall(r"<intent", xml)))
        self.assertEqual(
            3, len(re.findall(r'android:targetClass="app\.shiv\.salarycalc\.MainActivity"', xml))
        )
        self.assertEqual(3, len(re.findall(r'android:targetPackage="app\.shiv\.salarycalc"', xml)))
        self.assertEqual(
            3, len(re.findall(r'android:action="app\.shiv\.salarycalc\.action\.OPEN_TAB"', xml))
        )
        indices = re.findall(
            r'android:name="app\.shiv\.salarycalc\.extra\.TAB_INDEX"\s+android:value="(\d)"',
            xml,
        )
        self.assertEqual(["0", "1", "2"], indices)

    def test_shortcut_labels_and_icons_resolve_to_existing_resources(self):
        xml = self.shortcuts_xml()
        strings = app_read("src/main/res/values/strings.xml")
        string_refs = re.findall(r"@string/([a-z0-9_]+)", xml)
        self.assertEqual(6, len(string_refs))
        for name in string_refs:
            self.assertIn(f'name="{name}"', strings)
        for tab in ("salary", "tax", "compare"):
            self.assertIn(f'android:shortcutShortLabel="@string/tab_{tab}"', xml)
        icons = re.findall(r"@drawable/([a-z0-9_]+)", xml)
        self.assertEqual(3, len(icons))
        for name in icons:
            self.assertTrue(app_exists(f"src/main/res/drawable/{name}.xml"), name)

    def test_main_activity_opens_requested_tab_on_cold_and_warm_start(self):
        main = app_read("src/main/kotlin/app/shiv/salarycalc/MainActivity.kt")
        for fragment in (
            "app.shiv.salarycalc.action.OPEN_TAB",
            "app.shiv.salarycalc.extra.TAB_INDEX",
            "intent.requestedTabIndex()",
            "override fun onNewIntent(intent: Intent)",
            "setIntent(intent)",
            "savedInstanceState == null",
            "rememberSaveable { mutableIntStateOf(requestedTab ?: 0) }",
            "LaunchedEffect(requestedTab)",
            "onRequestedTabHandled",
        ):
            self.assertIn(fragment, main)

    def test_readme_features_and_changelog_mention_launcher_shortcuts(self):
        self.assertIn("Launcher shortcuts", read("README.md"))
        self.assertIn("Launcher shortcuts", read("docs/FEATURES.md"))
        self.assertIn("#107", read("CHANGELOG.md"))


class BackupConfigTest(unittest.TestCase):
    def test_manifest_disables_backup_and_drops_legacy_backup_rules(self):
        manifest = app_read("src/main/AndroidManifest.xml")
        self.assertIn('android:allowBackup="false"', manifest)
        self.assertNotIn("android:fullBackupContent", manifest)
        self.assertIn('android:dataExtractionRules="@xml/data_extraction_rules"', manifest)
        self.assertFalse(app_exists("src/main/res/xml/backup_rules.xml"))

    def test_data_extraction_rules_exclude_every_domain_from_cloud_backup_and_device_transfer(self):
        rules = app_read("src/main/res/xml/data_extraction_rules.xml")
        domains = (
            "root", "file", "database", "sharedpref", "external",
            "device_root", "device_file", "device_database", "device_sharedpref",
        )
        for section in ("cloud-backup", "device-transfer"):
            start = rules.find(f"<{section}>")
            end = rules.find(f"</{section}>")
            self.assertGreater(start, -1, f"missing <{section}> section")
            self.assertGreater(end, start, f"missing <{section}> section")
            block = rules[start:end]
            for domain in domains:
                self.assertIn(
                    f'<exclude domain="{domain}" path="." />',
                    block,
                    f"{section} must exclude {domain}",
                )


class CompareScreenConventionsTest(unittest.TestCase):
    def test_deductions_section_hides_old_only_fields_on_new_regime(self):
        offer = src("ui/sections/compare/OfferEditorSection.kt")
        for fragment in (
            "DeductionsSection(",
            "R.string.deductions_title",
            "R.string.compare_new_regime_note",
            "R.string.compare_deductions_subtitle_old",
        ):
            self.assertIn(fragment, offer)
        section = src("ui/components/fields/DeductionsSection.kt")
        self.assertIn("AnimatedVisibility(visible = regime == Regime.OLD)", section)
        self.assertIn("AnimatedVisibility(visible = regime == Regime.NEW)", section)

    def test_summary_actions_only_when_both_offers_have_ctc(self):
        compare = src("ui/screens/CompareScreen.kt")
        match = re.search(r"if \(hasBothOffers\) \{(.*?)\} else \{", compare, re.S)
        self.assertIsNotNone(match, "hasBothOffers block not found")
        gated = match.group(1)
        for fragment in (
            "CompareResultsSection(comparison)",
            "SummaryActions(summary = summary)",
            "R.string.compare_share_summary_title",
        ):
            self.assertIn(fragment, gated)
        self.assertIn("buildCompareSummary(context, comparison)", compare)
        self.assertNotIn("ClipboardManager", compare)
        self.assertNotIn("ACTION_SEND", compare)

    def test_compare_inherits_salary_tab_assumptions(self):
        compare = src("ui/screens/CompareScreen.kt")
        self.assertIn("CalculatorProjections.salaryAssumptions(calculatorState)", compare)
        self.assertIn("CompareAssumptionsSection(assumptions)", compare)
        self.assertIn("remember(profileA, profileB, assumptions)", compare)
        self.assertNotIn("FinancialYear.latest", compare)
        self.assertNotIn("AgeBand.BELOW_60", compare)
        self.assertNotIn("includeEmployeePf = true", compare)

        offer = src("ui/sections/compare/OfferEditorSection.kt")
        self.assertIn("pfCappedAt15k = assumptions.pfCappedAt15k", offer)
        self.assertIn("includeEmployeePf = assumptions.includeEmployeePfIn80C", offer)
        self.assertIn("InputLimits.section80DCap(assumptions.ageBand, fy)", offer)
        self.assertNotIn("FinancialYear.latest", offer)
        self.assertNotIn("AgeBand.BELOW_60", offer)
        self.assertNotIn("includeEmployeePf = true", offer)


if __name__ == "__main__":
    unittest.main()
