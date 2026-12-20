package app.shiv.salarycalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Guards repository conventions and workflow/version wiring (#10, #33, #36, #38, #40, #41, #42, #43, #68, #69, #81, #83, #84). */
class ProjectConventionsTest {

    private fun repoFile(path: String): File {
        val candidates = listOf(File("../$path"), File(path))
        return candidates.firstOrNull { it.exists() } ?: candidates.last()
    }

    /**
     * README plus every Markdown page in docs/. Documentation checks read the whole set
     * so a section can move between pages without breaking a convention test.
     */
    private fun docCorpus(): String {
        val docsDir = listOf(File("../docs"), File("docs")).first { it.isDirectory }
        return buildString {
            append(repoFile("README.md").readText()).append('\n')
            docsDir.listFiles { f -> f.isFile && f.extension == "md" }
                ?.sortedBy { it.name }
                ?.forEach { append(it.readText()).append('\n') }
        }
    }

    @Test
    fun androidIdentifier_usesAppShivNamespaceAndKotlinSourceRoots() {
        val gradle = repoFile("app/build.gradle.kts").readText()
        assertTrue(
            "namespace should be app.shiv.salarycalc",
            gradle.contains("namespace = \"app.shiv.salarycalc\"")
        )
        assertTrue(
            "applicationId should be app.shiv.salarycalc",
            gradle.contains("applicationId = \"app.shiv.salarycalc\"")
        )

        val mainActivity = repoFile(
            "app/src/main/kotlin/app/shiv/salarycalc/MainActivity.kt"
        )
        assertTrue("main Kotlin sources should live under src/main/kotlin", mainActivity.exists())
        assertTrue(
            "MainActivity should use the app.shiv.salarycalc package",
            mainActivity.readText().lineSequence()
                .any { it.trim() == "package app.shiv.salarycalc" }
        )
        assertTrue(
            "unit tests should live under src/test/kotlin",
            repoFile("app/src/test/kotlin/app/shiv/salarycalc/ProjectConventionsTest.kt").exists()
        )
        assertFalse(
            "legacy com.privacy.salarycalc sources should be gone",
            repoFile("app/src/main/java/com/privacy/salarycalc").exists()
        )
        assertFalse(
            "legacy java source root should be gone",
            repoFile("app/src/main/java").exists()
        )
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
        assertTrue(changelog.contains("### Added"))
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
        assertTrue(docs.contains("Automatic release"))
        assertTrue(docs.contains("Manual release"))
        assertTrue(docs.contains("workflow_dispatch"))
        assertTrue(docs.contains("RELEASE_DEPLOY_KEY"))
        assertTrue(docs.contains("dry_run"))
        assertTrue(docs.contains("Release-As"))
    }

    @Test
    fun settingsNavigation_keepsThreeTabsAndUsesTopBarSettingsGear() {
        val main = repoFile(
            "app/src/main/kotlin/app/shiv/salarycalc/MainActivity.kt"
        ).readText()
        val tabCalls = Regex("""Tab\(R\.string\.""").findAll(main).count()
        assertEquals("bottom navigation should keep only 3 tabs", 3, tabCalls)
        assertTrue(main.contains("R.string.tab_salary"))
        assertTrue(main.contains("R.string.tab_tax"))
        assertTrue(main.contains("R.string.tab_compare"))
        assertFalse(main.contains("R.string.tab_more"))
        assertTrue(main.contains("Icons.Filled.Settings"))
        assertTrue(main.contains("R.string.tooltip_settings"))
        assertTrue(main.contains("TooltipIconButton("))
        assertFalse("theme button should be removed from the top bar", main.contains("ThemeMenu"))
        assertFalse(main.contains("tooltip_change_theme"))
        assertTrue(main.contains("SettingsScreen("))

        val settings = repoFile(
            "app/src/main/kotlin/app/shiv/salarycalc/ui/screens/SettingsScreen.kt"
        ).readText()
        assertFalse(
            "every Settings section should use ExpandableSectionCard",
            Regex("""(?m)^\s*SectionCard\(""").containsMatchIn(settings)
        )
        val expandableSections = Regex("""ExpandableSectionCard\(""").findAll(settings).count()
        val collapsedDefaults = Regex("""initiallyExpanded\s*=\s*false""").findAll(settings).count()
        assertTrue("expected all Settings sections to be collapsible", expandableSections >= 6)
        assertEquals(
            "every Settings section should be collapsed by default",
            expandableSections,
            collapsedDefaults
        )
        assertFalse(settings.contains("initiallyExpanded = true"))

        assertTrue(
            "About section should link to the GitHub repository",
            settings.contains("https://github.com/ShivSt/PrivateSalaryCalculator")
        )
        assertTrue(settings.contains("LocalUriHandler"))
        assertTrue(settings.contains("R.string.about_github_repo"))
    }

    @Test
    fun topBar_usesContinuousCollapsingBannerForEveryDestination() {
        val main = repoFile(
            "app/src/main/kotlin/app/shiv/salarycalc/MainActivity.kt"
        ).readText()
        assertFalse(
            "the Material large app bar swaps layouts instead of scaling continuously",
            main.contains("LargeTopAppBar(")
        )
        assertFalse(
            "the top bar must sit on the normal background, not a primary-colored frame",
            main.contains("containerColor = MaterialTheme.colorScheme.primary")
        )
        assertTrue("top bar should use the custom collapsing header", main.contains("CollapsingTitleTopBar("))
        assertTrue(
            "expanded title should start at 2x the compact title size",
            main.contains("EXPANDED_TITLE_SCALE = 2f")
        )
        assertTrue(
            "banner should collapse smoothly and re-expand at the top",
            main.contains("exitUntilCollapsedScrollBehavior")
        )
        assertTrue("banner state should be remembered", main.contains("rememberTopAppBarState"))
        assertTrue(
            "screen scrolling should drive the banner",
            main.contains("nestedScroll(scrollBehavior.nestedScrollConnection)")
        )
        assertTrue(main.contains("TopAppBarScrollBehavior"))
        val behaviorCalls = Regex("""=\s*rememberCollapsingTopBarBehavior\(\)""").findAll(main).count()
        assertEquals(
            "each tab and Settings should keep its own banner scroll state",
            4,
            behaviorCalls
        )
    }

    @Test
    fun settings_featuresRenderAsIndependentBulletRows() {
        val settings = repoFile(
            "app/src/main/kotlin/app/shiv/salarycalc/ui/screens/SettingsScreen.kt"
        ).readText()
        assertFalse(
            "What it does should not use the old single text blob",
            settings.contains("about_features_body")
        )
        assertTrue(settings.contains("BulletPoint(stringResource(R.string.feature_point_"))

        val strings = repoFile("app/src/main/res/values/strings.xml").readText()
        val featureKeys = Regex("""name="(feature_point_[a-z0-9_]+)"""").findAll(strings)
            .map { it.groupValues[1] }
            .toList()
        assertEquals(
            "every feature should have its own string resource",
            8,
            featureKeys.size
        )
        assertFalse("feature strings should not contain literal bullet characters", strings.contains("•"))
        assertFalse("feature strings should not rely on embedded newlines", strings.contains("\\n"))
    }

    @Test
    fun settings_opensAndClosesWithHorizontalSlideTransition() {
        val main = repoFile(
            "app/src/main/kotlin/app/shiv/salarycalc/MainActivity.kt"
        ).readText()
        assertTrue("Settings should be animated", main.contains("AnimatedVisibility("))
        assertTrue(
            "Settings should slide in from the right",
            main.contains("slideInHorizontally(")
        )
        assertTrue(
            "Settings should slide out to the right",
            main.contains("slideOutHorizontally(")
        )
        assertTrue(
            "Settings content should be keyed separately so state survives the transition",
            main.contains("SaveableStateProvider(\"settings\")")
        )
    }

    @Test
    fun settingsScreen_readsVersionFromBuildConfig() {
        val gradle = repoFile("app/build.gradle.kts").readText()
        assertTrue(
            "app/build.gradle.kts should enable buildConfig",
            Regex("""buildConfig\s*=\s*true""").containsMatchIn(gradle)
        )

        val settingsScreen = repoFile(
            "app/src/main/kotlin/app/shiv/salarycalc/ui/screens/SettingsScreen.kt"
        ).readText()
        assertTrue(
            "SettingsScreen should display BuildConfig.VERSION_NAME",
            settingsScreen.contains("BuildConfig.VERSION_NAME")
        )
        assertTrue(
            "SettingsScreen should import BuildConfig",
            settingsScreen.contains("import app.shiv.salarycalc.BuildConfig")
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
            "workflow should split tests and builds into separate visible jobs",
            Regex("""(?m)^  test:\s*$""").containsMatchIn(workflow) &&
                Regex("""(?m)^  build:\s*$""").containsMatchIn(workflow)
        )
        assertTrue(
            "build stage should run after the test stage",
            workflow.contains("needs: test")
        )
        assertTrue(
            "build stage should fail when the test stage did not succeed",
            workflow.contains("needs.test.result != 'success'")
        )
        assertTrue(
            "test job should run the JVM unit tests including Compose smoke tests",
            workflow.contains("./gradlew testDebugUnitTest")
        )
        assertTrue(
            "build job should run lint and assemble debug and unsigned release APKs",
            workflow.contains("./gradlew lintDebug assembleDebug assembleRelease")
        )
        assertTrue(
            "CI should verify the debug APK output filename",
            workflow.contains("app/build/outputs/apk/debug/PrivateSalaryCalc-debug.apk")
        )
        assertTrue(
            "CI should verify the unsigned release APK output filename",
            workflow.contains("app/build/outputs/apk/release/PrivateSalaryCalc-unsigned.apk")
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
    fun releaseWorkflow_automatesBetaToMainAndManualReleases() {
        val file = repoFile(".github/workflows/release.yml")
        assertTrue("missing Android Release workflow", file.exists())
        val workflow = file.readText()
        assertTrue(workflow.contains("push:"))
        assertTrue(workflow.contains("branches: [ \"main\" ]"))
        assertFalse(
            "release workflow must not be triggered by pull_request events",
            workflow.contains("pull_request:")
        )
        assertFalse(workflow.contains("github.event.pull_request"))
        assertTrue(
            "release commit pushes should be skipped without building or publishing",
            workflow.contains("startsWith(github.event.head_commit.message || '', 'chore(release): ')")
        )
        assertTrue(
            "push-triggered releases should load the merged PR body for Release-As",
            workflow.contains("commits/\${COMMIT_SHA}/pulls") &&
                workflow.contains("release-pr-body.txt")
        )
        assertTrue(workflow.contains("needs.build.result == 'success'"))
        assertTrue(workflow.contains("workflow_dispatch:"))
        assertTrue(workflow.contains("bump:"))
        assertTrue(workflow.contains("dry_run:"))
        assertTrue(workflow.contains("scripts/prepare_release.py"))
        assertTrue(
            "release workflow should run in the protected signing environment",
            workflow.contains("environment: release-android")
        )
        assertTrue(
            "release workflow should build, test and sign before tagging",
            workflow.contains("./gradlew lintDebug testDebugUnitTest assembleRelease")
        )
        assertTrue(workflow.contains("chore(release):"))
        assertTrue(workflow.contains("git tag -a"))
        assertTrue(workflow.contains("gh release create"))
        assertTrue(workflow.contains("--notes-file"))
        assertTrue(workflow.contains("Sync main back into beta"))
        assertTrue(workflow.contains("RELEASE_DEPLOY_KEY"))
        assertTrue(workflow.contains("group: release"))
        assertTrue(workflow.contains("cancel-in-progress: false"))
        assertTrue(
            "release workflow should split build/sign and publishing into visible stages",
            Regex("""(?m)^  build:\s*$""").containsMatchIn(workflow) &&
                Regex("""(?m)^  release:\s*$""").containsMatchIn(workflow) &&
                workflow.contains("needs: build")
        )
        assertTrue(workflow.contains("name: release-metadata"))
        assertTrue(workflow.contains("actions/download-artifact@v8"))

        val docs = repoFile("docs/RELEASING.md").readText()
        assertTrue(docs.contains("triggers **Android Release** on `refs/heads/main`"))
        assertTrue(docs.contains("refs/pull/N/merge"))
        assertTrue(docs.contains("chore(release): "))
        assertTrue(docs.contains("starts one extra"))
    }

    @Test
    fun composeUiSmokeTests_useRobolectricAndCoverIssue33Cases() {
        val gradle = repoFile("app/build.gradle.kts").readText()
        assertTrue(
            "Robolectric unit tests need merged Android resources",
            gradle.contains("isIncludeAndroidResources = true")
        )
        for (dependency in listOf(
            "androidx.compose.ui:ui-test-junit4",
            "androidx.compose.ui:ui-test-manifest",
            "androidx.test:core:",
            "androidx.test.ext:junit:",
            "org.robolectric:robolectric:"
        )) {
            assertTrue(
                "app/build.gradle.kts should include test dependency $dependency",
                gradle.contains(dependency)
            )
        }
        assertTrue(gradle.contains("testImplementation(composeBom)"))

        val smoke = repoFile(
            "app/src/test/kotlin/app/shiv/salarycalc/ComposeSmokeTest.kt"
        )
        assertTrue("missing ComposeSmokeTest.kt", smoke.exists())
        val smokeText = smoke.readText()
        assertTrue(smokeText.contains("RobolectricTestRunner"))
        assertTrue(smokeText.contains("createAndroidComposeRule<MainActivity>()"))
        assertTrue(smokeText.contains("Annual CTC (Cost to Company)"))
        assertTrue(smokeText.contains("Old Regime"))
        assertTrue(smokeText.contains("Open settings"))
        assertTrue(smokeText.contains("Appearance"))
        assertTrue(smokeText.contains("ThemeMode.DARK"))

        val theme = repoFile(
            "app/src/test/kotlin/app/shiv/salarycalc/ThemeComposeTest.kt"
        )
        assertTrue("missing ThemeComposeTest.kt", theme.exists())
        val themeText = theme.readText()
        assertTrue(themeText.contains("RobolectricTestRunner"))
        assertTrue(themeText.contains("SalaryCalcTheme("))
        assertTrue(themeText.contains("MaterialTheme.colorScheme.background"))

        val workflow = repoFile(".github/workflows/android.yml").readText()
        assertTrue(workflow.contains("Run JVM unit tests (including Compose smoke tests)"))
        assertTrue(workflow.contains("./gradlew testDebugUnitTest"))
        assertTrue(workflow.contains("Upload unit test reports"))
    }

    @Test
    fun readme_documentsBetaIntegrationBranchModel() {
        val readme = docCorpus()
        assertTrue(readme.contains("## Branch model"))
        assertTrue(readme.contains("Feature and fix PRs target `beta`"))
        assertTrue(readme.contains("`main` is release-only"))
        assertTrue(readme.contains("`beta` → `main`"))
    }

    @Test
    fun readmeAndReleaseDocs_coverCiBadgesApkDownloadAndBranchProtection() {
        val readme = docCorpus()
        assertTrue(
            "README should show the Android CI workflow badge",
            readme.contains("actions/workflows/android.yml/badge.svg")
        )
        assertTrue(
            "README should show the release version badge",
            readme.contains("img.shields.io/github/v/release/ShivSt/PrivateSalaryCalculator")
        )
        assertTrue(
            "README should offer Obtainium for one-tap installs and updates",
            readme.contains(
                "apps.obtainium.imranr.dev/redirect?r=obtainium://add/" +
                    "https://github.com/ShivSt/PrivateSalaryCalculator"
            )
        )
        assertTrue(
            "README download badges should be the hosted PNG button images",
            readme.contains("docs/get-it-on-github.png") &&
                readme.contains("docs/get-it-on-obtainium.png")
        )
        assertTrue(
            "download badges should sit below the status chips",
            readme.indexOf("github/v/release") < readme.indexOf("docs/get-it-on-github.png")
        )
        assertTrue(
            "download badge assets should exist",
            repoFile("docs/get-it-on-github.png").exists() &&
                repoFile("docs/get-it-on-obtainium.png").exists()
        )
        assertTrue(readme.contains("## Continuous integration"))
        assertTrue(readme.contains("JDK 17"))
        assertTrue(readme.contains("Gradle wrapper"))
        assertTrue(readme.contains("./gradlew testDebugUnitTest"))
        assertTrue(readme.contains("./gradlew lintDebug assembleDebug assembleRelease"))
        assertTrue(readme.contains("Robolectric"))
        assertTrue(readme.contains("`test`"))
        assertTrue(readme.contains("### Branch protection"))
        assertTrue(readme.contains("Require status checks to pass"))
        assertTrue(readme.contains("`build`"))
        assertTrue(readme.contains("releases/latest"))
        assertTrue(readme.contains("PrivateSalaryCalc.apk"))
        assertTrue(readme.contains("release-android"))
        assertTrue(readme.contains("#release-signing"))
        assertFalse(readme.contains("app-release.apk"))
        assertFalse(readme.contains("app-debug.apk"))

        val docs = repoFile("docs/RELEASING.md").readText()
        assertTrue(docs.contains("## Continuous integration"))
        assertTrue(docs.contains("./gradlew testDebugUnitTest"))
        assertTrue(docs.contains("./gradlew lintDebug assembleDebug assembleRelease"))
        assertTrue(docs.contains("Robolectric"))
        assertTrue(docs.contains("`test`"))
        assertTrue(docs.contains("### Branch protection"))
        assertTrue(docs.contains("Require status checks to pass"))
        assertTrue(docs.contains("`build`"))
        assertTrue(docs.contains("## Downloading a release"))
        assertTrue(docs.contains("releases/latest"))
        assertTrue(docs.contains("PrivateSalaryCalc.apk"))
        assertTrue(docs.contains("workflow_dispatch"))
        assertTrue(docs.contains("### Release signing"))
        assertFalse(docs.contains("app-release.apk"))
        assertFalse(docs.contains("app-debug.apk"))
    }

    @Test
    fun releaseSigning_usesEnvironmentSecretsAndKeepsKeystoresOutOfGit() {
        val gitignore = repoFile(".gitignore").readText()
        for (pattern in listOf("*.jks", "*.keystore", "*.p12", "*.pfx", "keystore.properties")) {
            assertTrue(".gitignore should exclude $pattern", gitignore.contains(pattern))
        }

        val gradle = repoFile("app/build.gradle.kts").readText()
        for (name in listOf(
            "RELEASE_KEYSTORE_PATH",
            "RELEASE_STORE_PASSWORD",
            "RELEASE_KEY_ALIAS",
            "RELEASE_KEY_PASSWORD"
        )) {
            assertTrue("app/build.gradle.kts should read $name", gradle.contains("\"$name\""))
        }
        assertTrue(gradle.contains("Incomplete release signing configuration"))
        assertTrue(gradle.contains("signingConfigs {"))
        assertTrue(gradle.contains("create(\"release\")"))
        assertTrue(gradle.contains("storeFile = requireNotNull(releaseKeystoreFile)"))
        assertTrue(gradle.contains("signingConfig = signingConfigs.getByName(\"release\")"))
        assertFalse(
            "signing passwords must never be hardcoded",
            gradle.contains("storePassword = \"") || gradle.contains("keyPassword = \"")
        )
        assertTrue(
            "release builds should keep R8 and resource shrinking enabled",
            gradle.contains("isMinifyEnabled = true") && gradle.contains("isShrinkResources = true")
        )

        val workflow = repoFile(".github/workflows/release.yml").readText()
        assertTrue(workflow.contains("environment: release-android"))
        for (secret in listOf(
            "RELEASE_KEYSTORE_BASE64",
            "RELEASE_STORE_PASSWORD",
            "RELEASE_KEY_ALIAS",
            "RELEASE_KEY_PASSWORD"
        )) {
            assertTrue("release workflow should read $secret", workflow.contains("secrets.$secret"))
        }
        assertTrue(workflow.contains("RELEASE_KEYSTORE_PATH"))
        assertTrue(workflow.contains("base64 --decode"))
        assertTrue(workflow.contains("-name apksigner"))
        assertTrue(workflow.contains("verify --verbose --print-certs"))
        assertTrue(workflow.contains("app/build/outputs/apk/release/PrivateSalaryCalc.apk"))
        assertTrue(workflow.contains("name: PrivateSalaryCalc"))
        assertFalse(workflow.contains("app-release.apk"))
        assertTrue(workflow.contains("Remove decoded keystore"))
        assertTrue(workflow.contains("if: always()"))
        assertTrue(workflow.contains("rm -f \"\${RUNNER_TEMP}/release.keystore\""))
        assertFalse(
            "release workflow should no longer build the debug APK",
            workflow.contains("assembleDebug")
        )
        assertFalse(workflow.contains("app-debug"))

        val docs = repoFile("docs/RELEASING.md").readText()
        assertTrue(docs.contains("### Release signing"))
        assertTrue(docs.contains("keytool -genkeypair"))
        assertTrue(docs.contains("release-android"))
        assertTrue(docs.contains("RELEASE_KEYSTORE_BASE64"))
        assertTrue(docs.contains("RELEASE_KEYSTORE_PATH"))
        assertTrue(docs.contains("RELEASE_STORE_PASSWORD"))
        assertTrue(docs.contains("RELEASE_KEY_ALIAS"))
        assertTrue(docs.contains("RELEASE_KEY_PASSWORD"))
        assertTrue(docs.contains("apksigner verify --verbose --print-certs"))
        assertTrue(docs.contains("Selected branches and tags"))
        assertTrue(docs.contains("Key rotation and loss"))
    }

    @Test
    fun apkOutputNames_areVersionlessPrivateSalaryCalcFiles() {
        val gradle = repoFile("app/build.gradle.kts").readText()
        assertTrue(
            "build script should set output names with the AGP variant API",
            gradle.contains("androidComponents {") &&
                gradle.contains("onVariants {") &&
                gradle.contains("outputFileName.set(")
        )
        val apkNameLines = gradle.lines().filter {
            it.contains("\"PrivateSalaryCalc") && it.contains(".apk\"")
        }
        assertTrue(
            "signed release APK should be PrivateSalaryCalc.apk",
            apkNameLines.any { it.contains("\"PrivateSalaryCalc.apk\"") }
        )
        assertTrue(
            "unsigned release APK should be PrivateSalaryCalc-unsigned.apk",
            apkNameLines.any { it.contains("\"PrivateSalaryCalc-unsigned.apk\"") }
        )
        assertTrue(
            "debug APK should be PrivateSalaryCalc-debug.apk",
            apkNameLines.any { it.contains("\"PrivateSalaryCalc-debug.apk\"") }
        )
        assertTrue(
            "APK output filenames must not include the version or tag",
            apkNameLines.none {
                it.contains("versionName") ||
                    it.contains("versionCode") ||
                    it.contains("variant.version")
            }
        )

        val releaseWorkflow = repoFile(".github/workflows/release.yml").readText()
        val releaseApk = "app/build/outputs/apk/release/PrivateSalaryCalc.apk"
        assertTrue(releaseWorkflow.contains("APK=\"$releaseApk\""))
        assertTrue(releaseWorkflow.contains("path: $releaseApk"))
        assertTrue(
            "release workflow should verify, upload and publish $releaseApk",
            Regex(Regex.escape(releaseApk)).findAll(releaseWorkflow).count() >= 3
        )
        assertTrue(releaseWorkflow.contains("name: PrivateSalaryCalc"))
        assertFalse(releaseWorkflow.contains("app-release.apk"))
        assertFalse(releaseWorkflow.contains("app-release-unsigned.apk"))

        val docs = repoFile("docs/RELEASING.md").readText()
        assertTrue(docs.contains("PrivateSalaryCalc-debug.apk"))
        assertTrue(docs.contains("PrivateSalaryCalc-unsigned.apk"))
        assertTrue(docs.contains("No filename includes the version or tag"))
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

    @Test
    fun financialYearSelector_livesInTopBar_andEachTabKeepsItsOwnReset() {
        val main = repoFile("app/src/main/kotlin/app/shiv/salarycalc/MainActivity.kt").readText()
        assertTrue(main.contains("CompactDropdownSelector("))
        assertTrue(main.contains("calculatorState.fy"))
        assertFalse("Reset should no longer sit in the top bar", main.contains("RestartAlt"))
        assertFalse(main.contains("calculatorState.reset()"))

        val salary = repoFile(
            "app/src/main/kotlin/app/shiv/salarycalc/ui/screens/SalaryScreen.kt"
        ).readText()
        val tax = repoFile(
            "app/src/main/kotlin/app/shiv/salarycalc/ui/screens/TaxScreen.kt"
        ).readText()
        assertFalse(
            "Salary tab should not duplicate the top-bar FY picker",
            salary.contains("FinancialYear.entries")
        )
        assertFalse(
            "Income Tax tab should not duplicate the top-bar FY picker",
            tax.contains("FinancialYear.entries")
        )
        assertTrue(salary.contains("state.resetSalaryInputs()"))
        assertTrue(salary.contains("R.string.reset_salary_inputs"))
        assertTrue(tax.contains("state.resetTaxInputs()"))
        assertTrue(tax.contains("R.string.reset_tax_inputs"))

        val settings = repoFile(
            "app/src/main/kotlin/app/shiv/salarycalc/ui/screens/SettingsScreen.kt"
        ).readText()
        assertTrue(
            "Settings should keep its independent reference year",
            settings.contains("R.string.label_reference_financial_year")
        )

        val summaryActions = repoFile(
            "app/src/main/kotlin/app/shiv/salarycalc/ui/components/SummaryActions.kt"
        ).readText()
        assertTrue(
            "Copy and Share should share one row",
            summaryActions.contains("Row(") &&
                summaryActions.contains("OutlinedButton(") &&
                summaryActions.contains("Button(")
        )
    }

    @Test
    fun readmeScreenshots_areCapturedPngsFromTheScreenshotTest() {
        val readme = repoFile("README.md").readText()
        val pngMagic = listOf(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        for (screen in listOf("salary", "tax", "compare", "settings")) {
            val path = "docs/screenshot-$screen.png"
            assertTrue("README should show $path", readme.contains(path))
            val file = repoFile(path)
            assertTrue("missing $path", file.exists())
            assertEquals(
                "$path should be a PNG",
                pngMagic,
                file.readBytes().take(8).map { it.toInt() and 0xFF }
            )
        }
        assertTrue(
            "screenshots come from the Robolectric capture test",
            repoFile(
                "app/src/test/kotlin/app/shiv/salarycalc/ScreenshotCaptureTest.kt"
            ).exists()
        )
    }
}
