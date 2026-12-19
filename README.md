<div align="center">

<img src="docs/icon.svg" width="120" alt="App icon" />

# Salary Calculator

**Private, ad-free salary & income-tax calculator for India**

Same core functionality as popular "Indian Salary Calculator" apps — but with
**zero ads, zero trackers, and no network access whatsoever.**

[![Android CI](https://github.com/ShivSt/PrivateSalaryCalculator/actions/workflows/android.yml/badge.svg?branch=beta)](https://github.com/ShivSt/PrivateSalaryCalculator/actions/workflows/android.yml)
[![Android Release](https://github.com/ShivSt/PrivateSalaryCalculator/actions/workflows/release.yml/badge.svg)](https://github.com/ShivSt/PrivateSalaryCalculator/actions/workflows/release.yml)
![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Min SDK](https://img.shields.io/badge/minSdk-24-0E7C66)
![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4)
![No Trackers](https://img.shields.io/badge/Trackers-0-2E7D32)
![Ads](https://img.shields.io/badge/Ads-None-2E7D32)
![License](https://img.shields.io/badge/License-MIT-blue)

</div>

---

## Screenshots

> These are UI previews rendered from the app's actual layout and theme. Replace the
> files in [`docs/`](docs/) with real device captures anytime.

<div align="center">

<img src="docs/screenshot-salary.svg" width="30%" alt="Salary tab" />
&nbsp;&nbsp;
<img src="docs/screenshot-tax.svg" width="30%" alt="Income Tax tab" />
&nbsp;&nbsp;
<img src="docs/screenshot-settings.svg" width="30%" alt="Settings screen" />

</div>

---

## Why it's private by design

Privacy here isn't a promise — it's enforced by the build:

- **No `INTERNET` permission** in the manifest. The app is *physically incapable*
  of sending data off the device.
- **No ad SDKs** (no AdMob, no Facebook Audience Network, etc.).
- **No analytics / crash / telemetry** libraries.
- **No accounts, no sign-in.** Your salary/income figures, HRA/80C helper entries and
  offer-comparison profiles are **never** persisted — the only values saved on-device
  are your appearance and privacy preferences (theme, dynamic color, block screenshots).
- **Backups disabled.** `android:allowBackup="false"` turns off Auto Backup, and
  [`data_extraction_rules.xml`](app/src/main/res/xml/data_extraction_rules.xml)
  excludes every data domain — including the `sharedpref` file that holds those
  preferences — from both cloud backup and device-to-device transfer on Android 12+.
- Dependencies are limited to **AndroidX + Jetpack Compose** only.

You can verify this yourself: check
[`app/src/main/AndroidManifest.xml`](app/src/main/AndroidManifest.xml) (no permissions,
backups off), [`data_extraction_rules.xml`](app/src/main/res/xml/data_extraction_rules.xml)
and [`app/build.gradle.kts`](app/build.gradle.kts) (no ad/analytics dependencies).

---

## Features

**Salary tab**
- Enter your annual **CTC** and get the full structure:
  Basic, HRA, Special allowance, Employer PF, Gratuity, **Employer NPS 80CCD(2)** →
  Gross → **take-home**.
- Adjustable assumptions: Basic % of CTC, metro/non-metro HRA, PF capping at
  ₹15,000 basic, gratuity toggle, professional tax. If the chosen basic % leaves no
  room for a special allowance, the breakdown is blocked with a clear message instead
  of showing a negative component.
- **Employer NPS 80CCD(2)** (opt-in): carved from CTC and tax-deducted up to 14% (new)
  or 10% (old) of basic, so both tax and real in-hand update accordingly. The entry is
  capped at the eligible amount with a clear warning.
- **Employee PF counts toward 80C** under the Old regime on both tabs. Employee PF is
  always fully deducted from take-home even when it exceeds ₹1.5L; the **combined 80C
  deduction** (manual 80C + employee PF) is capped at ₹1.5L, and the manual 80C entry is
  limited to the remaining room. The Income Tax tab derives employee PF from your Salary
  tab CTC and basic % so both tabs agree.
- **Every amount field enforces its maximum**: statutory caps (80C, 80D, 80CCD(1B),
  home-loan interest, professional tax) and practical ceilings for uncapped amounts
  show a warning and clamp the value instead of accepting an impossible entry.

- **Professional tax** reduces both take-home pay and taxable salary (section 16(iii),
  both regimes) and is shared between the Salary and Income Tax tabs.
- **Financial year** selector and **New/Old regime** segmented selector.
- Adaptive stat tiles for live monthly & annual in-hand figures, plus an
  **Annual / Monthly** breakdown toggle for the salary structure, PF, professional tax
  and TDS rows.

**Income Tax tab**
- Pick the **financial year** (FY 2025-26 / 2026-27) and the **regime** via a
  radio-style segmented selector.
- **Detailed** breakup for the *selected* regime; a **one-line** comparison for the
  other regime (with the difference) so you can decide at a glance.
- Deductions are **regime-aware**: the New regime exposes only employer NPS
  80CCD(2); the Old regime adds 80C, 80D (₹25k, or ₹50k at 60+), NPS 80CCD(1B),
  home-loan interest, HRA exemption and others — all with statutory caps.
- **Basic salary (for the 80CCD(2) cap)**: optionally supply basic salary on this tab
  (with a one-tap fill from the Salary tab) to cap employer NPS at 14% (New) or 10%
  (Old) even without entering a CTC.
- **HRA exemption calculator** (Old regime): enter rent paid, basic salary, HRA received
  and metro/non-metro (or fill basic & HRA from the Salary tab split) to see
  `min(HRA received, 50%/40% of basic, rent − 10% of basic)` and apply it as the HRA
  exemption with one tap.
- **80C tracker** (Old regime): itemise PPF, ELSS, life insurance, tuition fees,
  home-loan principal and other 80C investments alongside employee PF from the Salary
  tab, see the total against the ₹1.5L cap, and copy it into the 80C field with one tap.
- Standard deduction, **87A rebate + marginal relief**, surcharge with **marginal
  relief at each threshold** (new regime capped at 25%), 4% cess.

**Compare tab**
- Two in-memory offer profiles (**Offer A** / **Offer B**) with CTC, basic % of CTC,
  regime and metro/non-metro. The deductions card stays visible for both regimes like
  the Salary tab: on New Regime the Old-regime fields are hidden behind an explanatory
  note, and any hidden entries are preserved in memory but never passed to the
  calculation.
- Side-by-side **monthly and annual in-hand** and **income tax**, with the yearly/monthly
  take-home difference and tax difference (B − A).
- Profiles live only in memory and the saved-instance-state bundle — never written to
  disk, preferences or backups.

**Across tabs**
- Financial year, regime, age group, professional tax and the Old-regime deductions
  (80C + employee-PF toggle, 80D, 80CCD(1B), home-loan interest, HRA, other) are shared
  between the Salary and Income Tax tabs, so the same inputs give the same tax.
- Each tab keeps its own inputs, scroll position and expanded cards when you switch
  back and forth. This lives in memory and the system's saved-instance state only —
  nothing is written to disk or backups.

- **Copy summary** / **Share summary** buttons on both calculator tabs open the system
  clipboard or share sheet only when tapped — nothing is shared automatically and no
  network permission is added.

**Settings** (top-right gear button; bottom bar keeps only Salary, Income Tax and Compare)
- Every section is collapsible and collapsed by default: Appearance, Tax rates &
  deductions, Privacy first, What it does, Disclaimer and About.
- **Appearance**: Light / Dark / System theme.
- **Material You dynamic color** toggle on Android 12+ (off by default).
- **Block screenshots** switch (off by default): applies/removes `FLAG_SECURE`
  immediately to block screenshots and screen recording, and also blanks the
  app-switcher preview.
- **Private app-switcher previews**: on Android 13+ the Recents preview shows the app
  icon instead of your salary/tax figures while in-app screenshots stay allowed; on
  Android 12 and below `FLAG_SECURE` is applied only while the app is in the background.
- Plain-language privacy statement and disclaimer.
- **About**: app version, tax-data coverage and a **View source on GitHub** link that
  opens the repository in your browser when tapped (the app itself still declares no
  `INTERNET` permission).

## Adaptive UI

Inspired by [Cashew](https://github.com/jameskokoska/Cashew): large rounded cards,
stat tiles, and a responsive layout that stays edge-to-edge on phones but caps and
centres its content on tablets / landscape. On wide screens (tablets and landscape,
≥ 840dp) the Salary, Income Tax and Compare tabs switch to a two-pane layout with inputs
on one side and results on the other. Full light & dark theming and optional Material You
dynamic color on Android 12+.

Every tab and the Settings screen opens with a large title banner that smoothly collapses
into the compact top bar while you scroll down and expands again when you scroll back to
the top. Each destination keeps its own banner and scroll state, so switching tabs keeps
the header in step with that tab's scroll position.

---

## Branch model

- **Feature and fix PRs target `beta`** — the long-lived integration branch.
- **`main` is release-only** — it only receives release PRs from `beta` (`beta` → `main`).
- **After a release**, merge `main` back into `beta` so the branches stay in sync.
- Android CI runs on pushes to `beta` and `main`, and on pull requests targeting either
  branch. Dependabot version updates also target `beta`.

### Branch protection

Both `main` and `beta` are protected by GitHub rulesets (`main branch push` and
`beta branch push`) that require a pull request and the **`build`** status check from
**Android CI** to pass before merging, so a failing lint, build or test run blocks the
merge. To recreate or update this protection:

1. Open **Settings → Rules → Rulesets** (or **Branches**) and edit the ruleset for
   `main`, then repeat for `beta` (or create one ruleset targeting each branch).
2. Enable **Require a pull request before merging**.
3. Under **Require status checks to pass**, add the **`build`** job from the
   **Android CI** workflow and mark it as required.
4. Add the `RELEASE_DEPLOY_KEY` deploy key as a bypass actor on both rulesets so the
   automated release workflow can push its release commit/tag and post-release sync
   (see [`docs/RELEASING.md`](docs/RELEASING.md#repository-setup-for-releases)).

The deploy-key bypass is only for the release workflow; ordinary feature and fix
changes still go through a pull request with a green `build` check.

---

## Building the app

There is **no compiler bundled in this repo** — you build it with the standard
Android toolchain.

### Option A — Android Studio (recommended, easiest)
1. Install [Android Studio](https://developer.android.com/studio) (Ladybug or newer).
2. **File → Open** → select this folder.
3. Let it sync — Android Studio uses the committed Gradle wrapper (9.9.4) and
   downloads the Android SDK components automatically.
4. Press **Run ▶** with an emulator or a connected device.

### Option B — Command line
Requires JDK 17 and the Android SDK (set `ANDROID_HOME`). The Gradle wrapper is committed,
so no separate Gradle installation is needed:

```bash
# build a debug APK
./gradlew assembleDebug

# build a release APK (signed when the RELEASE_* signing variables are set;
# see docs/RELEASING.md#release-signing)
./gradlew assembleRelease

# run the JVM unit tests (tax logic + Compose UI smoke tests)
./gradlew testDebugUnitTest
```

On Windows, use `gradlew.bat` instead of `./gradlew`. The APK outputs are
`app/build/outputs/apk/debug/PrivateSalaryCalc-debug.apk`,
`app/build/outputs/apk/release/PrivateSalaryCalc.apk` when signed, and
`app/build/outputs/apk/release/PrivateSalaryCalc-unsigned.apk` when no `RELEASE_*` signing
variables are set.

### Requirements
- **compileSdk:** 37.2 (minor API level 2), **targetSdk:** 35
- **minSdk:** 24 (Android 7.0) — runs on ~98% of active devices
- **JDK:** 17
- **Kotlin:** 2.5.0 (via AGP 9 built-in Kotlin), **AGP:** 9.5.3, **Gradle:** 9.9.4
- **Dependency updates:** Dependabot checks Gradle dependencies and GitHub Actions
  weekly (`.github/dependabot.yml`), groups routine AndroidX/Compose/toolchain and
  action bumps into single PRs, and targets the `beta` integration branch.
- **Dependency graph:** `.github/workflows/dependency-submission.yml` submits the Gradle
  dependency graph on pushes to `main` so Dependabot alerts include transitive
  dependencies. It requires **Dependency graph** to be enabled in the repository's
  Settings → Code security and analysis; until then the workflow warns and stays green.
  It does not run on pull requests: PRs from forks receive a read-only `GITHUB_TOKEN`, so
  the required `contents: write` permission is unavailable.
- **Formatting:** [`.editorconfig`](.editorconfig) captures the existing style
  (4 spaces, official Kotlin code style).

### Continuous integration

[`.github/workflows/android.yml`](.github/workflows/android.yml) (**Android CI**) runs on
pushes to `main` and `beta`, on pull requests targeting either branch, and on manual
`workflow_dispatch`. It is split into visible `test` and `build` stages on
`ubuntu-latest`, each with a 30-minute timeout:

1. **`test`** runs the release version-bump policy tests:
   `python3 -m unittest discover -s scripts -p "test_*.py"`, sets up JDK 17 (Temurin),
   Gradle via `gradle/actions/setup-gradle` and the Android SDK via
   `android-actions/setup-android`, then runs `./gradlew testDebugUnitTest` — the pure JVM
   logic tests plus Robolectric Compose UI smoke tests covering CTC → take-home, regime
   switch → updated tax, and theme changes. Test reports are uploaded even on failure.
2. **`build`** starts after `test` and fails immediately if `test` did not succeed. It runs
   `./gradlew lintDebug assembleDebug assembleRelease` — Android lint, the debug APK and an
   unsigned minified release APK (exercising R8 and resource shrinking without signing
   secrets) — then checks that the debug and unsigned release APKs have the expected
   output filenames.

CI invokes the committed Gradle wrapper (9.9.4) through `./gradlew`; it does not install
a separate Gradle version, so CI uses the same Gradle as a local build with no wrapper
setup required. Superseded runs for the same pull request are cancelled automatically.
The branch-protection rulesets require this `build` job to pass before a PR can merge;
because `build` fails whenever `test` fails, both stages gate merging.

### Downloading the latest APK

Every release publishes a GitHub Release with notes from the matching `CHANGELOG.md`
section and one asset, `PrivateSalaryCalc.apk` (the filename intentionally omits the
version; each release scopes its assets under its own tag):

- Open the [latest release](https://github.com/ShivSt/PrivateSalaryCalculator/releases/latest)
  (or the full [Releases](https://github.com/ShivSt/PrivateSalaryCalculator/releases) list),
  expand **Assets** and download **`PrivateSalaryCalc.apk`**.
- On an Android device, open the downloaded file and allow installation from your
  browser or file manager when prompted (Android 7.0 / API 24 or newer).
- With `adb` connected, install it from a computer with
  `adb install -r PrivateSalaryCalc.apk`.
- Optionally verify the signing certificate with
  `apksigner verify --verbose --print-certs PrivateSalaryCalc.apk` from Android SDK
  build-tools.

Release builds use `assembleRelease` with R8 minification and resource shrinking and are
signed with the project's release keystore; they are not debug-signed and are not
distributed through Google Play. Signing secrets live in the protected `release-android`
GitHub Environment; see
[`docs/RELEASING.md`](docs/RELEASING.md#release-signing) for keystore generation, the
four required environment secrets and local signed builds. Each release is tagged
`vX.Y.Z` on `main`, and you can confirm the installed version under **Settings → About**.

### Releasing

See [`docs/RELEASING.md`](docs/RELEASING.md) for the full release process and version
bump policy. Releases are automated: merging a `beta` → `main` pull request creates a
push to `main` that triggers **Android Release**; running **Android Release** manually
from `main` works the same way. The workflow reads the merged PR body
(`Release-As: X.Y.Z`), otherwise computes the next version from the `CHANGELOG.md`
headings (minor/patch only, unless a manual major is chosen), increments `versionCode`,
moves the changelog entries, builds and tests with `./gradlew lintDebug
testDebugUnitTest assembleRelease`, verifies the signed APK with `apksigner`, then
commits, tags and publishes `PrivateSalaryCalc.apk` and the GitHub Release. The workflow
shows two stages: **`build`** (prepare, build, test, sign, verify and upload artifacts)
and **`release`** (commit, tag, push, publish and sync `main` back into `beta`; skipped on
a dry run). Pushes to `beta` and pull request events never trigger the release workflow;
the release commit pushed back to `main` starts one extra run that is skipped by its
`chore(release):` guard.

---

## Disclaimer

This app is an estimator to help you understand your salary and taxes. Actual
figures depend on your employer's exact structure and your complete tax situation.
It is **not** financial or tax advice. For filing, use the Income Tax Department's
official utility or consult a qualified professional.

---

## License

Released under the [MIT License](LICENSE).
