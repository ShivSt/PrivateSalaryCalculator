<div align="center">

<img src="docs/icon.svg" width="120" alt="App icon" />

# Salary Calculator

**Private, ad-free salary & income-tax calculator for India**

Same core functionality as popular "Indian Salary Calculator" apps — but with
**zero ads, zero trackers, and no network access whatsoever.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Min SDK](https://img.shields.io/badge/minSdk-24-0E7C66)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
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
<img src="docs/screenshot-more.svg" width="30%" alt="More / Privacy tab" />

</div>

---

## Why it's private by design

Privacy here isn't a promise — it's enforced by the build:

- **No `INTERNET` permission** in the manifest. The app is *physically incapable*
  of sending data off the device.
- **No ad SDKs** (no AdMob, no Facebook Audience Network, etc.).
- **No analytics / crash / telemetry** libraries.
- **No accounts, no sign-in.** Your salary/income figures are **never** persisted —
  the *only* value saved on-device is your theme choice (light/dark/system).
- Dependencies are limited to **AndroidX + Jetpack Compose** only.

You can verify this yourself: check
[`app/src/main/AndroidManifest.xml`](app/src/main/AndroidManifest.xml) (no permissions)
and [`app/build.gradle.kts`](app/build.gradle.kts) (no ad/analytics dependencies).

---

## Features

**Salary tab**
- Enter your annual **CTC** and get the full structure:
  Basic, HRA, Special allowance, Employer PF, Gratuity, **Employer NPS 80CCD(2)** →
  Gross → **take-home**.
- Adjustable assumptions: Basic % of CTC, metro/non-metro HRA, PF capping at
  ₹15,000 basic, gratuity toggle, professional tax.
- **Employer NPS 80CCD(2)** (opt-in): carved from CTC and tax-deducted (14% new /
  10% old of basic), so both tax and real in-hand update accordingly.
- **Financial year** selector and **New/Old regime** segmented selector.
- Adaptive stat tiles for live monthly & annual in-hand figures.

**Income Tax tab**
- Pick the **financial year** (FY 2025-26 / 2026-27) and the **regime** via a
  radio-style segmented selector.
- **Detailed** breakup for the *selected* regime; a **one-line** comparison for the
  other regime (with the difference) so you can decide at a glance.
- Deductions are **regime-aware**: the New regime exposes only employer NPS
  80CCD(2); the Old regime adds 80C, 80D, NPS 80CCD(1B), home-loan interest, HRA
  exemption and others — all with statutory caps.
- Standard deduction, **87A rebate + marginal relief**, surcharge, 4% cess.

**More tab**
- **Appearance**: Light / Dark / System theme (also switchable from the top bar).
- Plain-language privacy statement and disclaimer.

## Adaptive UI

Inspired by [Cashew](https://github.com/jameskokoska/Cashew): large rounded cards,
stat tiles, and a responsive layout that stays edge-to-edge on phones but caps and
centres its content on tablets / landscape. Full light & dark theming.

## Financial-year data

Each year's slabs, limits and caps live in one place —
[`model/TaxConfig.kt`](app/src/main/java/com/privacy/salarycalc/model/TaxConfig.kt).
Adding a future FY is a single map entry; the calculation code never hard-codes a
rate. FY 2026-27 currently mirrors FY 2025-26 — update that one block when Budget
2026 changes are confirmed.

---

## Tax rules implemented (FY 2025-26)

**New regime** (on income after ₹75,000 standard deduction for salaried):

| Slab (₹)            | Rate |
|---------------------|------|
| 0 – 4,00,000        | 0%   |
| 4,00,001 – 8,00,000 | 5%   |
| 8,00,001 – 12,00,000| 10%  |
| 12,00,001 – 16,00,000| 15% |
| 16,00,001 – 20,00,000| 20% |
| 20,00,001 – 24,00,000| 25% |
| Above 24,00,000     | 30%  |

- Full **87A rebate** up to ₹12,00,000 taxable income (so ~₹12.75L gross salary
  pays no tax), with marginal relief just above the threshold.

**Old regime** (on income after ₹50,000 standard deduction):

| Slab (₹)             | Rate |
|----------------------|------|
| 0 – 2,50,000*        | 0%   |
| 2,50,001 – 5,00,000  | 5%   |
| 5,00,001 – 10,00,000 | 20%  |
| Above 10,00,000      | 30%  |

\* ₹3,00,000 for ages 60–80, ₹5,00,000 for 80+. 87A rebate up to ₹5,00,000.

Both regimes add **4% health & education cess** and surcharge for high incomes
(new regime surcharge capped at 25%).

> **Note / known simplification:** surcharge *marginal relief* near the
> ₹50L / ₹1Cr / ₹2Cr / ₹5Cr boundaries is not modelled. This is an **estimator,
> not tax advice.**

---

## Building the app

There is **no compiler bundled in this repo** — you build it with the standard
Android toolchain.

### Option A — Android Studio (recommended, easiest)
1. Install [Android Studio](https://developer.android.com/studio) (Ladybug or newer).
2. **File → Open** → select this folder.
3. Let it sync (it downloads Gradle 8.9 and the Android SDK components automatically —
   no Gradle wrapper JAR is required when building from Android Studio).
4. Press **Run ▶** with an emulator or a connected device.

### Option B — Command line
Requires a JDK 17 and the Android SDK (set `ANDROID_HOME`), plus Gradle installed once
to generate the wrapper:

```bash
# one-time: regenerate the Gradle wrapper (creates gradlew + wrapper JAR)
gradle wrapper --gradle-version 8.9

# build a debug APK
./gradlew assembleDebug

# run the unit tests for the tax logic
./gradlew test
```

The APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

### Requirements
- **compileSdk / targetSdk:** 35
- **minSdk:** 24 (Android 7.0) — runs on ~98% of active devices
- **JDK:** 17
- **Kotlin:** 2.0.21, **AGP:** 8.7.3, **Gradle:** 8.9

---

## Project layout

```
app/src/main/java/com/privacy/salarycalc/
├── MainActivity.kt              # bottom-nav shell + theme switcher (Salary / Tax / More)
├── model/
│   ├── Models.kt                # data classes + enums (inputs, results, deductions)
│   └── TaxConfig.kt             # per-financial-year tax data (single source of truth)
├── logic/
│   ├── TaxCalculator.kt         # config-driven income-tax engine
│   └── SalaryCalculator.kt      # CTC → take-home breakdown (+ employer NPS)
├── settings/SettingsStore.kt    # on-device theme preference (SharedPreferences)
└── ui/
    ├── Format.kt                # Indian ₹ (lakh/crore) formatting
    ├── theme/                   # Material 3 theme (light + dark) + ThemeMode
    ├── components/              # AdaptiveScreen, cards, stat tiles, selectors
    └── screens/                 # SalaryScreen, TaxScreen, AboutScreen
app/src/test/java/...            # JUnit tests for the tax logic
```

---

## Disclaimer

This app is an estimator to help you understand your salary and taxes. Actual
figures depend on your employer's exact structure and your complete tax situation.
It is **not** financial or tax advice. For filing, use the Income Tax Department's
official utility or consult a qualified professional.

---

## License

Released under the [MIT License](LICENSE).
