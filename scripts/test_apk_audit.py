#!/usr/bin/env python3
"""Unit tests for the built-APK permission/metadata audit (#234)."""

import unittest
import zipfile
from pathlib import Path
from tempfile import TemporaryDirectory

import audit_apk

# Abbreviated real `aapt2 dump xmltree --file AndroidManifest.xml` output.
CLEAN_MANIFEST = """\
N: android=http://schemas.android.com/apk/res/android (line=2)
  E: manifest (line=2)
    A: package="app.shiv.salarycalc" (Raw: "app.shiv.salarycalc")
      E: permission (line=11)
        A: http://schemas.android.com/apk/res/android:name(0x01010003)="app.shiv.salarycalc.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION" (Raw: "app.shiv.salarycalc.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        A: http://schemas.android.com/apk/res/android:protectionLevel(0x01010009)=0x00000002
      E: uses-permission (line=15)
        A: http://schemas.android.com/apk/res/android:name(0x01010003)="app.shiv.salarycalc.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION" (Raw: "app.shiv.salarycalc.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
      E: application (line=28)
        A: http://schemas.android.com/apk/res/android:allowBackup(0x01010280)=false
        A: http://schemas.android.com/apk/res/android:dataExtractionRules(0x0101063e)=@0x7f0c0000
"""


class ApkAuditTest(unittest.TestCase):
    def test_clean_manifest_passes(self):
        self.assertEqual([], audit_apk.audit_manifest(CLEAN_MANIFEST))

    def test_injected_permission_fails(self):
        tree = CLEAN_MANIFEST.replace(
            "      E: application (line=28)",
            """      E: uses-permission (line=16)
        A: http://schemas.android.com/apk/res/android:name(0x01010003)="android.permission.INTERNET"
      E: application (line=28)""",
        )
        errors = audit_apk.audit_manifest(tree)
        self.assertEqual(1, len(errors))
        self.assertIn("android.permission.INTERNET", errors[0])

    def test_extra_declared_permission_fails(self):
        tree = CLEAN_MANIFEST.replace(
            "      E: application (line=28)",
            """      E: permission (line=16)
        A: http://schemas.android.com/apk/res/android:name(0x01010003)="app.shiv.salarycalc.CUSTOM"
      E: application (line=28)""",
        )
        errors = audit_apk.audit_manifest(tree)
        self.assertEqual(1, len(errors))
        self.assertIn("CUSTOM", errors[0])

    def test_backup_enabled_and_missing_extraction_rules_fail(self):
        tree = CLEAN_MANIFEST.replace("allowBackup(0x01010280)=false", "allowBackup(0x01010280)=true").replace(
            "        A: http://schemas.android.com/apk/res/android:dataExtractionRules(0x0101063e)=@0x7f0c0000\n",
            "",
        )
        errors = audit_apk.audit_manifest(tree)
        self.assertEqual(2, len(errors))
        self.assertTrue(any("allowBackup must be false" in e for e in errors))
        self.assertTrue(any("dataExtractionRules is missing" in e for e in errors))

    def test_dependency_metadata_detection(self):
        with TemporaryDirectory() as tmp:
            clean = Path(tmp) / "clean.apk"
            dirty = Path(tmp) / "dirty.apk"
            with zipfile.ZipFile(clean, "w"):
                pass
            with zipfile.ZipFile(dirty, "w") as archive:
                archive.writestr(audit_apk.DEPENDENCY_GRAPH_ENTRY, "{}")
            self.assertEqual([], audit_apk.audit_zip(clean))
            errors = audit_apk.audit_zip(dirty)
            self.assertEqual(1, len(errors))
            self.assertIn("dependency_graph.json", errors[0])


if __name__ == "__main__":
    unittest.main()
