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
> files in [`docs/`](docs/) with real device captures anytime. Real device captures are
> tracked in [issue #87](https://github.com/ShivSt/PrivateSalaryCalculator/issues/87).

<div align="center">

<img src="docs/screenshot-salary.svg" width="30%" alt="Salary tab" />
&nbsp;&nbsp;
<img src="docs/screenshot-tax.svg" width="30%" alt="Income Tax tab" />
&nbsp;&nbsp;
<img src="docs/screenshot-settings.svg" width="30%" alt="Settings screen" />

</div>

---

## Why it's private by design

- **No `INTERNET` permission** — the app is physically incapable of sending data off
  the device.
- **No ad SDKs, analytics, crash reporting or telemetry.**
- **No accounts, no sign-in.** Salary/income figures, HRA/80C entries and offer profiles
  are never persisted; only theme, dynamic color and screenshot blocking are saved
  on-device.
- **Backups and device-to-device transfer disabled.**

Full detail, including how to verify it: [Privacy by design](docs/PRIVACY.md).

---

## Features

- **Salary tab:** CTC → Basic, HRA, special allowance, employer PF, gratuity, employer
  NPS 80CCD(2), gross and take-home, with adjustable assumptions and enforced caps.
- **Income Tax tab:** FY and regime selection, detailed breakup, 87A rebate and
  surcharge relief, plus HRA and 80C helper calculators.
- **Compare tab:** two in-memory offers side by side with in-hand and tax differences.
- **Across tabs:** shared FY, regime, age band, professional tax and deductions;
  Copy/Share summary only when you tap it.
- **Settings:** theme, Material You, screenshot blocking, privacy notes and About.

Full reference: [Features](docs/FEATURES.md).

---

## Documentation

| Page | What it covers |
|---|---|
| [Features](docs/FEATURES.md) | Every tab, helper, shared input and known gaps |
| [Privacy by design](docs/PRIVACY.md) | Permissions, storage, backups, clipboard and share |
| [Building the app](docs/BUILDING.md) | Toolchain, Android Studio / CLI steps, CI |
| [Releasing](docs/RELEASING.md) | Version bump policy, workflows, signing, download |

---

## Build & test

There is **no compiler bundled in this repo** — you build it with the standard Android
toolchain. Requires **JDK 17** and the committed Gradle wrapper (9.9.4):

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew testDebugUnitTest
```

On Windows use `gradlew.bat`. Full steps, output paths and requirements:
[Building the app](docs/BUILDING.md).

### Continuous integration

[`.github/workflows/android.yml`](.github/workflows/android.yml) (**Android CI**) runs on
pushes to `main` and `beta` and on pull requests targeting either branch. The **`test`**
stage runs the Python release-policy tests and `./gradlew testDebugUnitTest` (pure JVM
logic tests plus Robolectric Compose smoke tests). The **`build`** stage runs
`./gradlew lintDebug assembleDebug assembleRelease` and verifies the APK filenames.
Branch protection requires the `build` check; because `build` fails when `test` fails,
both stages gate merging.

---

## Branch model

- **Feature and fix PRs target `beta`** — the long-lived integration branch.
- **`main` is release-only** — it only receives release PRs from `beta` (`beta` → `main`).
- After a release, merge `main` back into `beta` to keep them in sync.

### Branch protection

Both `main` and `beta` are protected by GitHub rulesets that require a pull request and
the **`build`** status check from **Android CI** to pass before merging. To recreate:

1. Open **Settings → Rules → Rulesets** (or **Branches**) for `main`, then `beta`.
2. Enable **Require a pull request before merging**.
3. Under **Require status checks to pass**, add the **`build`** job from **Android CI**.
4. Add `RELEASE_DEPLOY_KEY` as a bypass actor so the release workflow can push its
   commit/tag and post-release sync (see
   [`docs/RELEASING.md`](docs/RELEASING.md#repository-setup-for-releases)).

The deploy-key bypass is only for the release workflow; ordinary changes still go through
a pull request with a green `build` check.

---

## Downloading the latest APK

Every release publishes a single asset,
[`PrivateSalaryCalc.apk`](https://github.com/ShivSt/PrivateSalaryCalculator/releases/latest)
(the filename intentionally omits the version; each release scopes assets under its tag).
Allow installation from your browser or file manager when prompted, or use
`adb install -r PrivateSalaryCalc.apk`. Release builds are signed with the project
keystore in the protected `release-android` GitHub Environment; see
[release signing](docs/RELEASING.md#release-signing).

---

## Disclaimer

This app is an estimator to help you understand your salary and taxes. Actual
figures depend on your employer's exact structure and your complete tax situation.
It is **not** financial or tax advice. For filing, use the Income Tax Department's
official utility or consult a qualified professional.

---

## License

Released under the [MIT License](LICENSE).
