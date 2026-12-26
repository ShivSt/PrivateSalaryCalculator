<div align="center">

<img src="docs/images/icon.svg" width="120" alt="App icon" />

# Salary Calculator

**Private, ad-free salary & income-tax calculator for India**

All core functionality for an "Indian Salary Calculator" app — with
**zero ads, zero trackers, and no Internet access whatsoever.**

[![CI - main](https://github.com/ShivSt/PrivateSalaryCalculator/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/ShivSt/PrivateSalaryCalculator/actions/workflows/android.yml)
[![CI - beta](https://github.com/ShivSt/PrivateSalaryCalculator/actions/workflows/android.yml/badge.svg?branch=beta)](https://github.com/ShivSt/PrivateSalaryCalculator/actions/workflows/android.yml)
[![Release](https://img.shields.io/github/v/release/ShivSt/PrivateSalaryCalculator?label=Release)](https://github.com/ShivSt/PrivateSalaryCalculator/releases/latest)
[![License](https://img.shields.io/badge/License-GPLv3-blue)](LICENSE)

<a href="https://github.com/ShivSt/PrivateSalaryCalculator/releases/latest"><img src="docs/images/get-it-on-github.png" height="64" alt="Get it on GitHub" /></a>
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/ShivSt/PrivateSalaryCalculator"><img src="docs/images/get-it-on-obtainium.png" height="64" alt="Get it on Obtainium" /></a>

</div>

---

## Screenshots

> These are real Compose renders captured from the app on the JVM (Robolectric,
> phone; light and dark themes), not hand-drawn mockups. Physical-device captures are
> tracked in
> [issue #87](https://github.com/ShivSt/PrivateSalaryCalculator/issues/87).

<div align="center">

<b>Salary</b><br />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1-salary.png" width="45%" alt="Salary tab (light)" />
&nbsp;
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5-salary-dark.png" width="45%" alt="Salary tab (dark)" />

<br /><br />

<b>Income Tax</b><br />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2-tax.png" width="45%" alt="Income Tax tab (light)" />
&nbsp;
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6-tax-dark.png" width="45%" alt="Income Tax tab (dark)" />

<br /><br />

<b>Compare</b><br />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3-compare.png" width="45%" alt="Compare tab (light)" />
&nbsp;
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7-compare-dark.png" width="45%" alt="Compare tab (dark)" />

<br /><br />

<b>Settings</b><br />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4-settings.png" width="45%" alt="Settings screen (light)" />
&nbsp;
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8-settings-dark.png" width="45%" alt="Settings screen (dark)" />

</div>

---

## Why it's private by design

- **No `INTERNET` permission** — the app is physically incapable of sending data off
  the device.
- **No ad SDKs, analytics, crash reporting or telemetry.**
- **No accounts, no sign-in.** Salary/income figures, HRA/80C entries and offer profiles
  are never persisted; only theme, dynamic color, haptic feedback and screenshot
  blocking are saved on-device.
- **Backups and device-to-device transfer disabled.**

Full detail, including how to verify it: [Privacy by design](docs/PRIVACY.md).

---

## Features

- **Salary tab:** CTC → Basic, HRA, special allowance, employer PF, gratuity, employer
  NPS 80CCD(2), gross and take-home, with adjustable assumptions and enforced caps.
- **Income Tax tab:** regime selection (the financial year is shared from the top
  bar), detailed breakup, 87A rebate and surcharge relief, plus HRA and 80C helper
  calculators.
- **Compare tab:** two in-memory offers side by side with in-hand and tax differences,
  using the top-bar financial year and the Salary tab's PF, gratuity, professional tax,
  80C and age-band assumptions, plus a Copy/Share summary once both offers have a CTC.
- **Across tabs:** one financial year chosen in the top bar, plus shared regime, age
  band, professional tax and deductions; Copy/Share summary on Salary, Tax and Compare
  only when you tap it.
- **Launcher shortcuts:** long-press the app icon to jump straight to Salary, Income Tax
  or Compare.
- **Settings:** theme, Material You, haptic feedback, screenshot blocking, privacy notes
  and About.

Scope: an individual resident with salaried, normal-rate income - capital gains,
business income and other special provisions are not modelled. See
[Features › Scope](docs/FEATURES.md#scope-what-is-covered-and-what-is-not).

Full reference: [Features](docs/FEATURES.md).

---

## Documentation

| Page | What it covers |
|---|---|
| [Features](docs/FEATURES.md) | Every tab, helper, shared input and known gaps |
| [Architecture](docs/ARCHITECTURE.md) | Package map, state flow, TaxConfig and adding a financial year |
| [Privacy by design](docs/PRIVACY.md) | Permissions, storage, backups, clipboard and share |
| [Building the app](docs/BUILDING.md) | Toolchain, Android Studio / CLI steps, CI |
| [Releasing](docs/RELEASING.md) | Version bump policy, workflows, signing, download |
| [Security policy](SECURITY.md) | Private vulnerability reporting, scope and supported versions |

---

## Build & test

There is **no compiler bundled in this repo** — you build it with the standard Android
toolchain. Requires **JDK 21** and the committed Gradle wrapper (9.9.4):

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew testDebugUnitTest
./gradlew ktlintCheck
```

On Windows use `gradlew.bat`. Full steps, output paths and requirements:
[Building the app](docs/BUILDING.md).

---

## Branch model

- **Feature and fix PRs target `beta`** — the long-lived integration branch.
- **`main` is release-only** — it only receives release PRs from `beta` (`beta` → `main`).
- After a release, merge `main` back into `beta` to keep them in sync.

---

## Downloading the latest APK

Every release publishes a single asset,
- **[PrivateSalaryCalc.apk](https://github.com/ShivSt/PrivateSalaryCalculator/releases/latest)**

To install and auto-update straight from these releases, add
`https://github.com/ShivSt/PrivateSalaryCalculator` in
[Obtainium](https://github.com/ImranR98/Obtainium) (or tap the Obtainium badge above).

Every APK is attested by the release workflow and its SHA-256 is listed in the release
notes. To verify a download, see
[Privacy by design › Verify the binary](docs/PRIVACY.md#verify-the-binary).


---

## Disclaimer

This app is an estimator to help you understand your salary and taxes. Actual
figures depend on your employer's exact structure and your complete tax situation.
It is **not** financial or tax advice. For filing, use the Income Tax Department's
official utility or consult a qualified professional.

---

## License

Released under the [GNU General Public License v3.0 or later](LICENSE)
(GPL-3.0-or-later). Copyright (C) 2026 Shiv Thakur.

Releases up to v1.4.0 were published under the MIT License.
