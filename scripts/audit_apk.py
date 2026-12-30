#!/usr/bin/env python3
"""Audit built APKs for merged permissions and dependency metadata (#234).

Uses `aapt2 dump xmltree --file AndroidManifest.xml` from the pinned Android SDK
build-tools plus Python's stdlib zipfile. No external dependencies.

androidx.core automatically injects a signature-level
`<package>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` into every modern AndroidX
APK; that single permission is allowlisted, while any other `<uses-permission>`
or `<permission>` (especially `android.permission.*`) fails the audit.
"""

import os
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

ALLOWED_PERMISSIONS = frozenset({"DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"})
DEPENDENCY_GRAPH_ENTRY = "META-INF/dependency_graph.json"
ELEMENT = re.compile(r"^\s*E:\s*(\S+)")
ATTRIBUTE = re.compile(r"^\s*A:\s*(?:\S+:)?(\w+)\([^)]*\)=(.*)$")
ATTRIBUTE_NAME = re.compile(r'(?:android:)?name(?:\(0x[0-9a-fA-F]+\))?="([^"]+)"')


def find_aapt2():
    """Locate aapt2 from the Android SDK (preferring pinned build-tools 36.0.0)."""
    roots = []
    for env in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        if os.environ.get(env):
            roots.append(Path(os.environ[env]))
    roots.extend(
        [
            Path.home() / "AppData" / "Local" / "Android" / "Sdk",
            Path.home() / "Android" / "Sdk",
        ]
    )
    for root in roots:
        pinned = root / "build-tools" / "36.0.0" / ("aapt2.exe" if os.name == "nt" else "aapt2")
        if pinned.is_file():
            return pinned
        for tool in sorted((root / "build-tools").glob("*/aapt2*"), reverse=True):
            if tool.is_file():
                return tool
    on_path = shutil.which("aapt2")
    if on_path:
        return Path(on_path)
    raise RuntimeError("aapt2 not found: install Android SDK build-tools;36.0.0 and set ANDROID_HOME")


def manifest_tree(aapt2, apk):
    result = subprocess.run(
        [str(aapt2), "dump", "xmltree", "--file", "AndroidManifest.xml", str(apk)],
        capture_output=True,
        text=True,
        check=False,
    )
    if result.returncode != 0:
        raise RuntimeError(f"{apk}: aapt2 dump xmltree failed: {result.stderr.strip()}")
    return result.stdout


def short_name(value):
    return value.rsplit(".", 1)[-1]


def audit_manifest(tree):
    """Return errors found in an `aapt2 dump xmltree` manifest dump."""
    errors = []
    allow_backup = None
    extraction_rules = None
    lines = tree.splitlines()
    for index, line in enumerate(lines):
        element = ELEMENT.match(line)
        if element:
            tag = element.group(1)
            if tag in ("uses-permission", "permission"):
                indent = len(line) - len(line.lstrip())
                name = None
                for follow in lines[index + 1 :]:
                    if not follow.strip():
                        continue
                    if len(follow) - len(follow.lstrip()) <= indent:
                        break
                    match = ATTRIBUTE_NAME.search(follow)
                    if match:
                        name = match.group(1)
                        break
                if name is None or short_name(name) not in ALLOWED_PERMISSIONS:
                    errors.append(f"{tag} declares unexpected permission: {name!r}")
        attr = ATTRIBUTE.match(line)
        if attr:
            key, value = attr.group(1), attr.group(2).strip()
            if key == "allowBackup":
                allow_backup = value
            elif key == "dataExtractionRules":
                extraction_rules = value
    if allow_backup is None:
        errors.append("android:allowBackup is missing")
    elif allow_backup != "false":
        errors.append(f"android:allowBackup must be false, found {allow_backup!r}")
    if extraction_rules is None:
        errors.append("android:dataExtractionRules is missing")
    return errors


def audit_zip(apk):
    """Return errors for dependency metadata embedded in the APK archive."""
    with zipfile.ZipFile(apk) as archive:
        names = set(archive.namelist())
    if DEPENDENCY_GRAPH_ENTRY in names:
        return [f"dependency metadata embedded: {DEPENDENCY_GRAPH_ENTRY}"]
    return []


def audit_apk(aapt2, apk):
    path = Path(apk)
    if not path.is_file():
        return [f"APK not found: {path}"]
    try:
        return audit_manifest(manifest_tree(aapt2, path)) + audit_zip(path)
    except (RuntimeError, zipfile.BadZipFile) as exc:
        return [str(exc)]


def main(argv):
    if not argv:
        print("usage: audit_apk.py <apk> [apk ...]", file=sys.stderr)
        return 2
    try:
        aapt2 = find_aapt2()
    except RuntimeError as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 2
    failures = 0
    for apk in argv:
        errors = audit_apk(aapt2, apk)
        if errors:
            failures += 1
            print(f"FAIL {apk}")
            for error in errors:
                print(f"  - {error}")
        else:
            print(f"PASS {apk}")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
