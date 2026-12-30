# Privacy by design

Privacy here isn't a promise — it's enforced by the build. This page collects the
evidence; the [README](../README.md) has a short summary.

- **No `INTERNET` permission** in the merged APK manifest. CI audits both the debug and
  release APKs with `aapt2` (`scripts/audit_apk.py`) to assert that only AndroidX core's
  signature-level `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` is present, that backups stay
  disabled, that data-extraction rules are present, and that no dependency graph is embedded.
  The app is *physically incapable* of sending data off the device.
- **No ad SDKs** (no AdMob, no Facebook Audience Network, etc.).
- **No analytics / crash / telemetry** libraries.
- **No accounts, no sign-in.** Your salary/income figures, HRA/80C helper entries and
  offer-comparison profiles are **never** persisted — the only values saved on-device
  are your appearance, haptic and privacy preferences (theme, dynamic color, haptic
  feedback, block screenshots). No salary or tax figures are saved.
- **Backups disabled.** `android:allowBackup="false"` turns off Auto Backup, and
  [`data_extraction_rules.xml`](../app/src/main/res/xml/data_extraction_rules.xml)
  excludes every data domain — including the `sharedpref` file that holds those
  preferences — from both cloud backup and device-to-device transfer on Android 12+.
- Dependencies are limited to **AndroidX + Jetpack Compose** only.

## What is stored on the device

[`SettingsStore`](../app/src/main/kotlin/app/shiv/salarycalc/settings/SettingsStore.kt)
uses a private `SharedPreferences` file (`app_settings`) for exactly six non-sensitive
keys: `theme_mode`, `dynamic_color`, `haptic_feedback`, `block_screenshots`,
`nav_bar_style` and `more_layout`. Nothing else is written to app storage. Everything you type into a calculator stays in memory and,
at most, in the system's saved-instance-state bundle — clearing the app from Recents or
a cold start resets it.

## What is never stored

- CTC, gross income, take-home, tax and deduction amounts.
- HRA calculator and itemised 80C tracker entries.
- Offer A / Offer B comparison profiles.
- Any identifier, account or device information.

## Haptic feedback

**Haptic feedback** (on by default) adds subtle ticks on button, tab, switch and option
taps through Compose's `LocalHapticFeedback`. Turning it off stops them immediately; no
`VIBRATE` permission is declared or needed.

## Screenshots and app-switcher previews

- **Block screenshots** (off by default) applies or removes `FLAG_SECURE` immediately,
  blocking screenshots and screen recording and blanking the app-switcher preview.
- On Android 13+ the Recents preview shows the app icon instead of your figures via
  `setRecentsScreenshotEnabled(false)`, while deliberate in-app screenshots stay allowed.
  On Android 12 and below `FLAG_SECURE` is applied only while the app is in the background.

## Clipboard and sharing

**Copy summary** and **Share summary** on the Salary, Income Tax and Compare tabs run
only when you tap them. Copy uses the system clipboard and marks the entry sensitive on
Android 13+ so the figures are hidden from the clipboard preview; Share opens the system
chooser via `ACTION_SEND`. Nothing is shared automatically, and no network permission is
added. The About screen's **View source on
GitHub** link opens your browser when tapped; the app itself still has no `INTERNET`
permission.

## Verify it yourself

Check [`app/src/main/AndroidManifest.xml`](../app/src/main/AndroidManifest.xml) (no
permissions, backups off),
[`data_extraction_rules.xml`](../app/src/main/res/xml/data_extraction_rules.xml), and
[`app/build.gradle.kts`](../app/build.gradle.kts) (no ad or analytics dependencies).
Automated checks live in `PrivacyConfigTest`, and
`SettingsStore`-related unit tests and run on every pull request.

## Verify the binary

The release APK is signed and attested, so you can check that the binary was built from
this repository by the release workflow instead of trusting the download:

- **Build provenance** (GitHub CLI):
  `gh attestation verify PrivateSalaryCalc.apk -R ShivSt/PrivateSalaryCalculator`
- **Checksum**: `sha256sum PrivateSalaryCalc.apk` (or
  `certutil -hashfile PrivateSalaryCalc.apk SHA256` on Windows) and compare with the
  `APK SHA-256` line in the release notes.
- **Signing certificate**: `apksigner verify --print-certs PrivateSalaryCalc.apk` - the
  certificate SHA-256 digest should match the **Signing certificate SHA-256** line in
  the release notes.

Verifying the binary proves it matches the published source; the source checks above
still prove what the app does.
