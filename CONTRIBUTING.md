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

## Review checklist

Behavioral invariants (navigation, shared inputs, regime gating, summary gating, shortcut
intents, config-sourced rates) are covered by `ConventionsUiTest`, `ComposeSmokeTest`,
`CrossTabParityTest` and `TaxConfigInvariantTest`; structural guardrails (permissions,
backups, preference keys, dependency metadata, action SHA pinning, toolchain, store
metadata and SPDX headers) by `PrivacyConfigTest` and `ProjectConventionsTest` (#208).

During review, check the things tests can't judge:

- New UI matches the existing card/tile style, collapses cleanly into the top bar and
  stays readable at large font scales and on wide screens (two-pane layout).
- New labels are clear and honest about estimator limitations. (`strings.xml` centralisation
  is checked by Android Lint, and content descriptions on icon-only controls by
  `AccessibilityConventionsTest`.)
- Nothing is persisted beyond the four allowed preferences, and no figures leave the app
  except through an explicit Copy/Share tap.
- Adding a financial year follows [Architecture › Adding a financial year](docs/ARCHITECTURE.md#adding-a-financial-year).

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
