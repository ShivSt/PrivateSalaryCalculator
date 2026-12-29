#!/usr/bin/env python3
"""Structural guardrails checked outside the Kotlin test suite (#134, #208).

Only privacy, licensing, release-tooling and store-metadata invariants live here.
UI and architecture conventions are reviewed by hand using the checklist in
CONTRIBUTING.md instead of being asserted against source wording.
"""

import re
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ANDROID = "{http://schemas.android.com/apk/res/android}"
SHA = re.compile(r"^[0-9a-f]{40}$")
SPDX = "// SPDX-License-Identifier: GPL-3.0-or-later"


def read(path: str) -> str:
    return (ROOT / path).read_text(encoding="utf-8")


def parse_xml(path: str) -> ET.Element:
    return ET.fromstring(read(path))


class ProjectConventionsTest(unittest.TestCase):
    def test_manifest_declares_no_permissions_and_disables_backups(self):
        manifest = parse_xml("app/src/main/AndroidManifest.xml")
        self.assertEqual(0, len(manifest.findall(".//uses-permission")))
        app = manifest.find("application")
        self.assertIsNotNone(app)
        self.assertEqual("false", app.get(ANDROID + "allowBackup"))
        self.assertEqual("@xml/data_extraction_rules", app.get(ANDROID + "dataExtractionRules"))
        self.assertEqual("true", app.get(ANDROID + "enableOnBackInvokedCallback"))
        shortcuts_meta = [
            m.get(ANDROID + "resource")
            for m in manifest.findall(".//meta-data")
            if m.get(ANDROID + "name") == "android.app.shortcuts"
        ]
        self.assertEqual(["@xml/shortcuts"], shortcuts_meta)

    def test_data_extraction_rules_exclude_every_domain(self):
        rules = parse_xml("app/src/main/res/xml/data_extraction_rules.xml")
        expected = {
            "root", "file", "database", "sharedpref", "external",
            "device_root", "device_file", "device_database", "device_sharedpref",
        }
        for section in ("cloud-backup", "device-transfer"):
            node = rules.find(section)
            self.assertIsNotNone(node, f"missing {section}")
            self.assertEqual(0, len(node.findall("include")))
            excluded = {e.get("domain") for e in node.findall("exclude") if e.get("path") == "."}
            self.assertTrue(expected.issubset(excluded), f"{section} misses {expected - excluded}")

    def test_settings_store_persists_only_four_keys_and_commits_security_flag(self):
        src = read("app/src/main/kotlin/app/shiv/salarycalc/settings/SettingsStore.kt")
        keys = set(re.findall(r'const val KEY_[A-Z_]+ = "([^"]+)"', src))
        self.assertEqual(
            {"theme_mode", "dynamic_color", "haptic_feedback", "block_screenshots", "nav_bar_style", "more_layout"},
            keys,
        )
        block = src[src.index("var blockScreenshots") : src.index("private companion object")]
        self.assertTrue(
            "commit()" in block or "commit = true" in block,
            "screenshot blocking must be written synchronously",
        )
        self.assertNotIn("apply()", block)
        self.assertNotIn("commit = false", block)

    def test_no_tracking_dependencies_and_dependency_metadata_disabled(self):
        gradle = read("app/build.gradle.kts")
        deps = gradle[gradle.index("dependencies {") :].lower()
        for banned in (
            "firebase", "admob", "crashlytics", "play-services", "facebook",
            "analytics", "sentry", "appsflyer", "adjust",
        ):
            self.assertNotIn(banned, deps, f"unexpected dependency matching {banned}")
        info = gradle[gradle.index("dependenciesInfo {") :]
        info = info[: info.index("}")]
        self.assertIn("includeInApk = false", info)
        self.assertIn("includeInBundle = false", info)

    def test_github_actions_are_pinned_to_commit_shas(self):
        workflows = sorted((ROOT / ".github" / "workflows").glob("*.yml"))
        self.assertGreater(len(workflows), 0)
        for wf in workflows:
            for match in re.finditer(r"(?m)^\s*-?\s*uses:\s*(\S+)", wf.read_text(encoding="utf-8")):
                ref = match.group(1)
                if ref.startswith("./"):
                    continue
                self.assertRegex(ref.split("@")[-1], SHA, f"{wf.name} uses unpinned action {ref}")

    def test_ci_runs_tests_lint_and_build(self):
        ci = read(".github/workflows/android.yml")
        for fragment in (
            "ktlintCheck", "testDebugUnitTest", "lintDebug", "assembleDebug",
            "assembleRelease", 'branches: [ "main", "beta" ]', "contents: read",
            "JDK 21", "platforms;android-37.2 build-tools;36.0.0",
        ):
            self.assertIn(fragment, ci)

    def test_release_workflow_signs_from_secrets_and_scopes_permissions(self):
        release = read(".github/workflows/release.yml")
        for secret in (
            "RELEASE_KEYSTORE_BASE64", "RELEASE_STORE_PASSWORD",
            "RELEASE_KEY_ALIAS", "RELEASE_KEY_PASSWORD",
        ):
            self.assertIn(secret, release)
        self.assertIn("permissions:\n  contents: read", release)
        self.assertIn("attestations: write", release)
        self.assertEqual(2, release.count("environment: release-android"))
        gitignore = read(".gitignore")
        for pattern in ("*.jks", "*.keystore", "keystore.properties"):
            self.assertIn(pattern, gitignore)

    def test_release_metadata_upload_includes_hidden_fdroid_file(self):
        release = read(".github/workflows/release.yml")
        self.assertIn(".fdroid.yml", release)
        self.assertIn("include-hidden-files: true", release)

    def test_apk_output_names_are_versionless(self):
        gradle = read("app/build.gradle.kts")
        for name in (
            "PrivateSalaryCalc.apk",
            "PrivateSalaryCalc-unsigned.apk",
            "PrivateSalaryCalc-debug.apk",
        ):
            self.assertIn(name, gradle)

    def test_fastlane_and_fdroid_metadata_are_ready_for_listing(self):
        meta = ROOT / "fastlane" / "metadata" / "android" / "en-US"
        self.assertEqual("Salary Calculator", (meta / "title.txt").read_text(encoding="utf-8").strip())
        short = (meta / "short_description.txt").read_text(encoding="utf-8").strip()
        self.assertTrue(0 < len(short) <= 80, f"short description is {len(short)} chars")
        full = (meta / "full_description.txt").read_text(encoding="utf-8")
        self.assertGreater(len(full), 200)
        self.assertIn("- ", full)

        png = b"\x89PNG\r\n\x1a\n"
        icon = (meta / "images" / "icon.png").read_bytes()
        self.assertEqual(png, icon[:8])
        self.assertEqual(
            (512, 512),
            (int.from_bytes(icon[16:20], "big"), int.from_bytes(icon[20:24], "big")),
        )
        shots = sorted((meta / "images" / "phoneScreenshots").glob("*.png"))
        self.assertEqual(8, len(shots))
        for shot in shots:
            self.assertEqual(png, shot.read_bytes()[:8], f"{shot.name} should be a PNG")

        version_code = re.search(r"versionCode\s*=\s*(\d+)", read("app/build.gradle.kts"))
        self.assertIsNotNone(version_code, "versionCode missing in app/build.gradle.kts")
        notes = (meta / "changelogs" / f"{version_code.group(1)}.txt").read_text(
            encoding="utf-8"
        ).strip()
        self.assertTrue(0 < len(notes) <= 500, f"changelog must be 1-500 chars, got {len(notes)}")

        fdroid = read(".fdroid.yml")
        for fragment in (
            "AllowedAPKSigningKeys:",
            "commit:",
            "versionCode: " + version_code.group(1),
            "output: app/build/outputs/apk/release/PrivateSalaryCalc-unsigned.apk",
        ):
            self.assertIn(fragment, fdroid)

    def test_changelog_uses_keep_a_changelog_format(self):
        changelog = read("CHANGELOG.md")
        self.assertIn("Keep a Changelog", changelog)
        self.assertIn("## [Unreleased]", changelog)
        self.assertIn("## [1.6.0] - 2026-12-24", changelog)

    def test_license_and_spdx_headers_on_all_kotlin_sources(self):
        license_text = read("LICENSE")
        self.assertIn("GNU GENERAL PUBLIC LICENSE", license_text)
        self.assertIn("Version 3", license_text)
        sources = list((ROOT / "app" / "src").rglob("*.kt"))
        self.assertGreater(len(sources), 50)
        for src in sources:
            self.assertTrue(
                src.read_text(encoding="utf-8").startswith(SPDX),
                f"{src} is missing the SPDX header",
            )

    def test_build_toolchain_and_docs_agree_on_jdk_and_sdk(self):
        self.assertIn("gradle-9.9.4-bin.zip", read("gradle/wrapper/gradle-wrapper.properties"))
        gradle = read("app/build.gradle.kts")
        for fragment in (
            "compileSdk = 37", "compileSdkMinor = 2", 'buildToolsVersion = "36.0.0"',
            "targetSdk = 37", "minSdk = 24", "vcsInfo.include = false",
        ):
            self.assertIn(fragment, gradle)
        for path in (
            "README.md", "CONTRIBUTING.md", "docs/BUILDING.md", "docs/RELEASING.md",
            ".github/workflows/dependency-submission.yml",
        ):
            self.assertIn("JDK 21", read(path), f"{path} should match the CI JDK")

    def test_dependabot_and_dependency_review_are_configured(self):
        dependabot = read(".github/dependabot.yml")
        for fragment in (
            'package-ecosystem: "gradle"',
            'package-ecosystem: "github-actions"',
            'interval: "weekly"',
            "target-branch: beta",
        ):
            self.assertIn(fragment, dependabot)
        self.assertTrue((ROOT / ".github" / "workflows" / "dependency-review.yml").is_file())

    def test_static_launcher_shortcuts_resolve_to_resources(self):
        shortcuts = parse_xml("app/src/main/res/xml/shortcuts.xml")
        entries = shortcuts.findall("shortcut")
        self.assertEqual(3, len(entries))
        strings = read("app/src/main/res/values/strings.xml")
        drawables = ROOT / "app" / "src" / "main" / "res" / "drawable"
        for entry in entries:
            for key in ("icon", "shortcutLongLabel", "shortcutShortLabel"):
                ref = entry.get(ANDROID + key)
                self.assertIsNotNone(ref)
                prefix, name = ref.split("/", 1)
                if prefix == "@string":
                    self.assertIn(f'name="{name}"', strings)
                elif prefix == "@drawable":
                    self.assertTrue((drawables / f"{name}.xml").is_file(), f"missing {ref}")

    def test_documentation_and_community_files_exist(self):
        for path in (
            "README.md", "CONTRIBUTING.md", "CODE_OF_CONDUCT.md", "SECURITY.md",
            "docs/ARCHITECTURE.md", "docs/FEATURES.md", "docs/PRIVACY.md",
            "docs/BUILDING.md", "docs/RELEASING.md",
            ".github/PULL_REQUEST_TEMPLATE.md",
            ".github/ISSUE_TEMPLATE/1-feature_request.yml",
            ".github/ISSUE_TEMPLATE/2-bug_report.yml",
        ):
            self.assertGreater((ROOT / path).stat().st_size, 100, f"{path} looks empty")
        self.assertIn("Contributor Covenant", read("CODE_OF_CONDUCT.md"))
        self.assertIn('title: "feat: "', read(".github/ISSUE_TEMPLATE/1-feature_request.yml"))
        self.assertIn('title: "bug: "', read(".github/ISSUE_TEMPLATE/2-bug_report.yml"))
