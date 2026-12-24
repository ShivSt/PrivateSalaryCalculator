# Contributing

Thanks for helping improve Salary Calculator. This is a small, privacy-first Android
app (Kotlin + Jetpack Compose), and every contribution is expected to keep it that way.

## Branch model

- **`beta` is the integration branch.** **PRs target `beta`** for features, fixes,
  docs and chores.
- **`main` is release-only.** It only receives release PRs from `beta`
  (`beta` → `main`), so a PR opened against `main` will be asked to retarget `beta`.
- After a release, `main` is merged back into `beta` to keep them in sync.

## Opening a pull request

1. Branch from `beta`, e.g. `feat/123-short-name`, `fix/123-short-name` or
   `docs/short-name`.
2. Keep the change focused on one issue and link it in the PR body (`Closes #123`).
3. Fill in the [PR template](.github/PULL_REQUEST_TEMPLATE.md) checklist.
4. Make sure the **`build`** check is green. Branch protection requires it, and it only
   runs after the **`test`** job passes, so both must succeed before merging.

## Building and testing

Requirements and full steps: [Building the app](docs/BUILDING.md). JDK 21 and the
committed Gradle wrapper are all you need (no separate Gradle install).

```bash
./gradlew testDebugUnitTest
./gradlew ktlintCheck
./gradlew lintDebug assembleDebug assembleRelease
```

On Windows use `gradlew.bat`. There is no emulator job: the Compose UI tests run on the
JVM with Robolectric as part of the unit-test task.

Code layout, the state flow and how to add a financial year:
[Architecture](docs/ARCHITECTURE.md).

## Privacy guardrails

These are non-negotiable and are enforced by tests (`PrivacyConfigTest`,
`ProjectConventionsTest`):

- **No new permissions**, and especially no `INTERNET` permission. The app must stay
  physically unable to send data off the device. No ads, analytics, crash reporting or
  trackers.
- **Never persist salary, tax or offer figures.** Only theme, dynamic color, haptic
  feedback and screenshot blocking may be stored; everything else stays in memory or in
  the saved-instance-state bundle.
- Keep backups and device-to-device transfer disabled.
- Clipboard and share only in response to an explicit user tap.

Read [Privacy by design](docs/PRIVACY.md) before touching storage, sharing or the
manifest.

## Review checklist for UI and architecture conventions

These are human-reviewed during PR review rather than asserted against source text by
`scripts/test_project_conventions.py` (#208). Check them when touching UI or state:

- **Navigation:** three bottom tabs (Salary, Income Tax, Compare) and a top-bar Settings
  gear that slides in a full-page destination hiding the bottom navigation.
- **Titles and state:** each destination has its own continuous collapsing title banner
  and keeps its own scroll position and expanded cards when switching tabs.
- **Shared inputs:** the financial year is selected once in the top bar; regime, age band,
  professional tax and Old-regime deductions are shared between Salary and Income Tax,
  while each tab has its own reset for its own inputs. Compare inherits the Salary tab's
  assumptions (PF cap, gratuity, professional tax, PF-in-80C, age band).
- **Statutory data:** every rate and cap comes from the per-FY `TaxConfig`; screens read
  values through `CalculatorProjections`, never hardcoded literals. Adding a financial
  year follows [Architecture › Adding a financial year](docs/ARCHITECTURE.md#adding-a-financial-year).
- **Regime gating:** New Regime hides Old-only deduction fields behind an explanatory note;
  hidden entries stay in memory but are never passed to the calculation.
- **Privacy and accessibility:** Copy/Share run only on an explicit tap (and only when
  Compare has both CTCs); icon-only buttons keep tooltips and content descriptions;
  user-facing strings live in `strings.xml`; layouts stay usable at large font scales.
- **Launcher shortcuts:** static shortcuts open Salary, Income Tax and Compare on both cold
  and warm starts without persisting anything or adding permissions.

Automated structural guardrails (permissions, backups, preference keys, dependency
metadata, action SHA pinning, build toolchain, Fastlane/F-Droid metadata and SPDX
headers) remain enforced by `PrivacyConfigTest` and `ProjectConventionsTest`.

## Changelog

Add an entry under `## [Unreleased]` in [CHANGELOG.md](CHANGELOG.md) using the
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) headings (`Added`, `Changed`,
`Fixed`, ...) and reference the issue number. Version bumps and tags are done by the
maintainer as part of a release
([Releasing › Version bump policy](docs/RELEASING.md#version-bump-policy)): never bump
`versionCode`/`versionName` in a feature PR.

## Licensing of contributions

By opening a pull request you agree that your contribution is licensed under
GPL-3.0-or-later, the same license as the project (inbound = outbound).

## Issues

New issues use the forms in `.github/ISSUE_TEMPLATE`: **Request a feature** starts the
title with `feat: ` and **Report a bug** with `bug: `. A blank issue is also available.
For questions or open-ended ideas, use
[Discussions](https://github.com/ShivSt/PrivateSalaryCalculator/discussions).

For a security or privacy vulnerability, do not open a public issue - follow the
[security policy](SECURITY.md) instead.

## Picking a good first issue

- Start with issues labeled
  [`good first issue`](https://github.com/ShivSt/PrivateSalaryCalculator/labels/good%20first%20issue).
- Read the whole issue, including its acceptance criteria, and leave a comment saying
  you'd like to take it.
- `P0` issues (wrong tax numbers or privacy claims) are usually handled by the
  maintainer first.

By taking part you agree to follow the [Code of Conduct](CODE_OF_CONDUCT.md).
