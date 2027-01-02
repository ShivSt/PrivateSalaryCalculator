# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.7.5] - 2027-01-02

### Added
- Split 80D tracker on the More tab (Tools): independent self/family and parents caps, parents-senior flag and a ₹5,000 preventive check-up sub-limit within those caps, with one-tap apply feeding `TaxCalculator.computeOld`; both FYs and all age/senior combinations are covered (#228).
- Collapsible "New vs Old regime" decision card on the Salary tab showing both regimes' annual/monthly in-hand, income tax and differences for the same CTC and shared assumptions, with a caveat that actual figures depend on deductions entered (#214).
- "Swap Offer A and Offer B" action on Compare (including saved-instance state), with tooltip, content description and haptic click (#230).
- Annual/Monthly breakdown switch shared by Salary, Tax and Compare tabs, with monthly values equal to annual / 12 (#229).

### Changed
- Default bottom navigation style is now Classic; the floating glass capsule remains opt-in in Settings.
- Floating glass capsule opacity raised to 90% so it reads more solid while content stays visible around its margins (#274).
- Single source of truth for padding, spacing and recurring UI measurements in `ui/theme/` (`Spacing`, `UiDimensions`, `NavigationDimensions`), unifying section/category heading gaps across More List and Appearance/Settings and guarding against raw `.dp` literals elsewhere (#290).
- `MainActivity` now owns one screenshot-blocking state shared by Compose and `FLAG_SECURE`, removing the duplicate Activity field and callback (#210).

## [1.7.4] - 2026-12-31

### Fixed
- Floating navigation bar is now a real inset glass capsule with a translucent native-blurred tint (Android 12+), subtle border/shadow, circular-only touch ripple and a 48dp gray circle gliding across tabs; content stays visible around its margins and as a hue through the glass, with Oinkoin-style compact folding (#274).
- Added a reusable Robolectric capture helper (`RobolectricCapture` / `ComposeUiTestBase.captureScreen` / `captureTag`) writing PNGs to `app/build/captures/`, with `FloatingNavBarCaptureTest` verifying circle geometry, glide, compact fold and visual comparison against oinkoin (#274).

## [1.7.3] - 2026-12-30

### Changed
- CI now generates a JaCoCo coverage report for the JVM unit/Compose test suite and uploads it with the test reports artifact (#237).
- CI now audits the merged manifests of both built APKs with `aapt2` (plus a stdlib ZIP check) for unexpected permissions, backup/data-extraction settings and embedded dependency metadata, in addition to the source-manifest guardrails (#234).

### Added
- Tax reference now shows a generic "Changed from previous FY" diff of slabs, rebates, standard deduction, surcharge/cess and caps derived from `TaxData.configs`, plus a collapsed-by-default "Assumptions & limitations" card whose figures come from `TaxData` (#241, #215).
- Grouped Lumen-style Settings cards (Display, Navigation, Interaction & privacy, Reset) with semantic headings, colored icon badges and dividers; the More tab's list view uses the same grouped card structure. "Reset all settings to default" restores all six preferences at once with a timed Undo snackbar (#269).

### Changed
- Categorized Glossary on the More tab (Income & salary components, Regime & tax, Deductions & caps, Calculators & assumptions, Display & preferences) with short plain-language definitions and semantic category headings (#267).

- Removed redundant inline supporting notes from the CTC/income fields and the stale HRA helper note, moving explanations into the opt-in Glossary; cap hints and accessibility content descriptions are unchanged (#267).
- Review cleanups for #266/#274: removed a leftover debug log and redundant lazy-grid scrolling in More tests, and dead code in `FloatingNavBar`.

## [1.7.2] - 2026-12-29

## [1.7.1] - 2026-12-29

### Added
- More tab card layout: two larger square cards per row alongside the existing list layout, switchable in Settings → Appearance and persisted across restarts; both layouts render from the same categorized `MoreEntry` list (#266).
- Opt-in bottom navigation styles: a floating rounded bar with a gliding pill is now the default, with the classic Material 3 bar still available in Settings; both react smoothly to scrolling (floating folds to compact, classic hides and returns), and the floating bar stays clear of the keyboard (#265).
- Fourth "More" tab with a categorized list (Tools, Reference, App info, Preferences): the HRA exemption calculator and 80C tracker moved out of the Income Tax screen, while Tax rates & deductions, Privacy first, About and a Glossary shell moved out of Settings; Settings remains a single flat destination with Appearance expanded inline and the top-bar gear removed (#264).
- Income Tax tab now has an employer type (Private / Government) and, for Government employees, a DA field after basic salary: employer NPS 80CCD(2) is capped at 14% of basic + DA in both regimes (s.124 / s.80CCD(2)), while Salary and Compare keep the private-sector CTC model (#206).
- `ConventionsUiTest` verifies key UI conventions behaviorally on Robolectric (Settings overlay hides the bottom bar, tab/state/FY retention, New Regime hides Old-only fields, hidden deductions never reaching calculations), replacing most of the old source-wording assertions (#208).
- `AccessibilityConventionsTest` walks the rendered Compose semantics tree on every destination to ensure clickable icon-only controls expose a content description (#208).

### Changed
- Simplified the automatic version bump: every auto release now increments only the patch digit (`X.Y.Z` → `X.Y.Z+1`), with minor/major versions set explicitly via `Release-As: X.Y.Z` or manual dispatch (#257).
- Release preparation now automatically generates the Fastlane `changelogs/<versionCode>.txt` (≤500 chars from the release notes) and updates `.fdroid.yml`'s `versionName`/`versionCode`/`CurrentVersion`/`CurrentVersionCode` alongside the version bump, so the `chore(release):` commit keeps CI green on `main` for both auto bumps and `Release-As:` overrides.
- Salary, Income Tax and Compare screens now live under `ui/feature/{salary,tax,compare}/` alongside `ui/feature/settings/`; `ui/screens/` retired, while shared `ui/sections/` and `ui/components/` stay in place (#247).
- Expandable section headers now show the standard Material ripple across the entire header strip (including its padding) instead of only around the title text (#247).
- Settings screens now live under `ui/feature/settings/` (route, home, Appearance, Tax reference, Privacy, Info/About), separating screen-owned files from shared `ui/sections/`, `ui/components/` and `ui/theme/` (#246).
- `MainActivity` now handles platform concerns only (lifecycle, screenshot flags, shortcut intents); the Compose root, navigation shell, collapsing title bar and shortcut intent parsing moved to `ui/navigation/` (#245).
- Settings is now a list of dedicated sub-pages with flat Back navigation (any sub-page returns to Settings home) and the same slide-in-from-right / slide-out-to-right animation as the Settings overlay; rows use a full-card Material ripple (#243).
- The tax engine now computes entirely in integer paise (`Long`) and basis points, converting inputs and config values once at the boundary and rounding half-up through a single `Paise` policy; slab rows sum exactly to `taxBeforeRebate` and all existing golden results are unchanged. The final total still rounds to the nearest rupee, leaving the statutory nearest-₹10 step to #205 (#209).
- Replace source-wording convention assertions with 15 focused structural guardrails (XML manifest and extraction rules, preference keys, dependencies, workflow SHA pinning, toolchain, Fastlane/F-Droid metadata, SPDX headers, shortcuts); UI and architecture conventions are now a review checklist in `CONTRIBUTING.md` (#208).

### Fixed
- Settings sub-page titles now slide together with their content as one cohesive unit, matching the Settings overlay animation (#258).
- Grouped amount fields stay editable on Android 17: commas are now inserted granularly in `OutputTransformation` instead of replacing the whole integer part, so Backspace removes one digit at a time and the caret can be placed between digits (#242).
- Non-salaried taxpayers no longer receive employee-only benefits (employer NPS 80CCD(2), HRA exemption and automatic employee PF in 80C); their inputs are hidden on the Income Tax tab while remaining in memory only (#207).
- Final tax payable now ignores paise and rounds half-up to the nearest ₹10 under s.288B (FY 2025-26) / s.516 (FY 2026-27 onwards), with boundary tests and updated golden totals (#205).
- Merge `LabeledSwitch` row semantics so TalkBack announces each switch together with its label instead of an unlabelled control (#208).
- Add the Fastlane changelog for `versionCode 8` so the convention check stays green after the v1.6.0 release (#196).

## [1.6.0] - 2026-12-24

### Added
- Fastlane changelog for `versionCode 7` (`fastlane/metadata/android/en-US/changelogs/7.txt`) and a convention check for it, preparing the store metadata for F-Droid listing (#195).

### Changed
- Build and CI settings now match the F-Droid buildserver for reproducible builds (#196): pinned build-tools 36.0.0, disabled VCS metadata in release APKs, preserved native debug symbols regardless of NDK availability, v2/v3-only release signing, and JDK 21 with explicit `platforms;android-37.2 build-tools;36.0.0 platform-tools` packages in CI.
- Android lint is clean: the shortcut XML is annotated for API 25, the redundant activity label is gone, strings use proper ellipses and en dashes (FY labels excluded), `SharedPreferences` uses the KTX `edit` extension, `Modifier` parameters come first, and float state uses `mutableFloatStateOf`. The `DataExtractionRules` warning is suppressed because `allowBackup="false"` already disables backups on every Android version.
- The remaining Kotlin compiler warnings are gone: AutoMirrored icons, the non-deprecated tooltip position provider, the `SliderState` API, a typed local for the shortcut extra, an explicit `try`/`catch` around opening the browser, and the always-true condition in the amount field (#187).
- Amount fields now use the `TextFieldState` API with an `OutputTransformation` instead of the deprecated `VisualTransformation`; grouping and caret behavior are unchanged (#186).
- Android CI also runs weekly on a schedule (Mondays 04:30 UTC on the default branch), so AGP/Compose/Robolectric drift is caught while the repository is quiet.

## [1.5.1] - 2026-12-22

### Added
- Fastlane metadata for app-store listings (`fastlane/metadata/android/en-US`): title, short and full descriptions, a 512px icon and light/dark screenshots for all four pages, which the README now also uses (#176).
- A security policy (`SECURITY.md`) with private vulnerability reporting, scope, supported versions and response expectations, linked from the README and CONTRIBUTING (#167).
- Release APKs now carry a build provenance attestation and the release notes end with the APK's SHA-256 and the signing certificate's SHA-256, so a download can be verified with `gh attestation verify`, a checksum or the certificate fingerprint (#168).
- An architecture guide (`docs/ARCHITECTURE.md`): package map, the `CalculatorState` to projections to sections data flow, the `TaxConfig` schema and a checklist for adding a financial year (#169).

### Changed
- The release APK no longer embeds dependency metadata, which only Google Play's SDK index consumes and the app is not distributed there (#177).
- Documentation images (icon, download badges and screenshots) moved to `docs/images/`, and the README now shows every page in light and dark theme side by side with freshly captured renders.
- Every GitHub Action used by the workflows is pinned to a full commit SHA (with the version in a comment) instead of a floating major tag, so a retagged or compromised action cannot change what CI runs; Dependabot keeps the pins updated (#136).
- The expanded title banner is shorter (104dp instead of 152dp), so page content starts closer under the title instead of after a large empty gap (#122).
- The documented scope now states explicitly what the tax engine covers and what it does not (capital gains, business income, non-resident/HUF status, further deductions and filing utilities), in `docs/FEATURES.md`, the README and a Settings bullet (#128).

## [1.5.0] - 2026-12-22

### Added
- A Dependency Review workflow for pull requests and a CI artifact with the resolved release runtime dependency graph, so Dependabot alerts can be triaged as runtime vs build-tooling.

### Changed
- The project is now licensed under GPL-3.0-or-later instead of MIT, with SPDX headers in every Kotlin source file; releases up to v1.4.0 remain MIT.
- Settings now opens as a full-page destination that slides in and out as one unit (header included) and hides the bottom navigation while open (#121).
- Dependency submission now emits a workflow warning instead of passing silently when the repository's Dependency graph is unavailable, so missing Dependabot alerts are visible (#140).
- ktlint now enforces the declared Kotlin style: the Gradle plugin and a CI `ktlintCheck` step were added, and the codebase was formatted once (Compose composables are exempt from the function-naming rule) (#138).
- The release workflow grants write permissions only to the publishing job; the build/sign job now runs read-only (#137).
- Summary text now has one implementation per summary, backed by `strings.xml`; the parallel hardcoded English builders used only by tests are gone, and `SummaryTest` runs against the real resources (#129).
- `targetSdk` raised from 35 to 37 (Android 17) to match the compile SDK; the Robolectric UI tests stay at API 35 until the Robolectric upgrade tracked in #154 (#142).
- Repository, documentation, CI and source-structure convention checks moved from JUnit into `scripts/test_project_conventions.py`; the Kotlin suite now covers behavior and privacy invariants (#134).
- Salary, Income Tax and Compare screens are split into section files under `ui/sections/<tab>/`, leaving each screen with only its layout and shared state (no behavior change) (#133).
- Calculator state now has one defaults source for the constructor and both per-tab resets, and a keyed saver (#131).
- Offer-profile state now has one defaults source (using `AppDefaults`) and a keyed saver (#130).
- Shared field groups (regime selector, basic slider, metro switch, age-band chooser) and one shared deductions card now back the Salary, Income Tax and Compare tabs; the HRA and 80C cards moved out of `TaxScreen` into their own section files (#132).
- Every statutory rate, cap and default now comes from the per-FY `TaxConfig` (including a new salary block for PF, gratuity, HRA and professional tax); screens read it through projections, and statutory amounts in UI strings are format parameters instead of literals (#124, #125, #126, #127).
- Per-FY tax data is split into one file per financial year with shared structural blocks, so a schema or rate change shows exactly which years it touches (#146).

### Fixed
- Opening the Income Tax tab with an empty CTC no longer crashes: the PF-in-80C supporting text referenced a second format argument that was never passed.
- The screenshot-blocking preference is written synchronously, so a crash right after toggling cannot leave the app unblocked on the next launch (#141).
- The employer NPS 80CCD(2) cap percentage shown on the Salary, Income Tax and Compare
  tabs now comes from the tax-year config instead of a hardcoded 14%/10%, so it cannot
  drift from the calculation (#123).

## [1.4.0] - 2026-12-20

### Added
- Employer NPS 80CCD(2) input for both offers on the Compare tab, deductible in both
  regimes (#96).
- Haptic feedback toggle in Settings (#99).
- Copy and Share summary actions on the Compare tab once both offers have a CTC (#106).
- Dedicated documentation pages: `docs/FEATURES.md` with the full tab/helper reference, `docs/PRIVACY.md`
  with the privacy evidence, stored preferences and clipboard/share behaviour, and
  `docs/BUILDING.md` with the toolchain, Android Studio / CLI steps and CI details.
- Launcher shortcuts for the Salary, Income Tax and Compare tabs (#107): long-pressing
  the app icon jumps straight to a tab on cold and warm starts. Static shortcuts only —
  no new permissions, no stored data and no background work.
- Contributor onboarding: `CONTRIBUTING.md` (branch model, privacy guardrails, changelog
  rule and good first issues), `CODE_OF_CONDUCT.md` (Contributor Covenant 2.1), a pull
  request template and issue forms for feature requests and bug reports.

### Changed
- README screenshots now use real Compose renders (Salary, Income Tax, Compare and
  Settings, plus dark-mode Compare and Settings) instead of hand-drawn SVG mockups
  (#87).
- The financial year is chosen once from a compact chip in the top bar and shared by
  the Salary, Income Tax and Compare tabs; the duplicate in-card pickers are gone and
  Settings keeps its independent reference year (#104).
- Reset moved from the top bar to the bottom of the Salary and Income Tax tabs and now
  clears only that tab's own inputs, keeping the selected financial year and shared
  settings (#104).
- Copy and Share now sit side by side in the summary actions (#104).
- Title banner collapses and expands by scaling the title smoothly on the normal screen
  background instead of swapping layouts (#95).
- Settings slides in from the right and out to the right, keeping its state underneath
  (#98).
- "What it does" in Settings renders as independent check-icon bullet rows (#101).
- README is now a short landing page with a documentation index; detailed content lives
  in `docs/`
- Documentation convention tests read the README plus every `docs/*.md` page, so a
  section can move between pages without breaking CI.

### Fixed
- Amount field caret stays stable while typing (#102).
- Compare now evaluates offers with the same financial year, PF cap, gratuity,
  professional-tax, PF-in-80C and age-band settings as the Salary tab instead of fixed
  defaults, so identical inputs give identical take-home and tax on every tab. A
  collapsible Assumptions card lists the inherited settings (#103, #105).

## [1.3.0] - 2026-12-19

### Added
- Compose UI smoke tests (#33) run on the JVM with Robolectric in the existing unit-test
  job: entering a CTC shows the take-home result, switching the tax regime updates the tax
  result, and changing the theme in Settings applies the preference. Uses test-only
  dependencies with no new app permissions and no emulator job.

### Changed
- Renamed the Android namespace and application ID from `com.privacy.salarycalc` to
  `app.shiv.salarycalc`, and moved sources to `src/main/kotlin` and `src/test/kotlin`
  (#81). Existing installs of v1.2.0 and earlier are not upgraded in place and saved
  appearance/privacy preferences reset; no salary, tax or offer data is persisted.
- Replaced the bottom-bar More tab with a top-right Settings gear button, keeping only
  the Salary, Income Tax and Compare tabs; removed the duplicate theme menu from the top
  bar. Every Settings section (Appearance, Tax rates, Privacy, What it does, Disclaimer
  and About) is now collapsible and collapsed by default, and About includes a "View
  source on GitHub" link that opens the repository in the browser without adding any
  app permission (#83).
- Every tab and Settings now opens with a large title banner that smoothly collapses
  into the compact top bar as you scroll down and expands again when you return to the
  top, with independent scroll state per destination (#84).
- README and release docs now include Android CI and Android Release badges, CI and
  manual-release workflow details (JDK 17 and the committed Gradle wrapper set up by CI
  with no separate Gradle install), instructions for downloading `PrivateSalaryCalc.apk`
  from GitHub Releases, and steps for enabling branch protection with the required `build`
  status check (#41). Replacing the SVG preview mockups with real device screenshots is
  tracked separately (#87).
- Release builds now ship a signed, minified `PrivateSalaryCalc.apk` built with
  `assembleRelease` instead of the debug APK. Signing is configured conditionally from
  `RELEASE_*` environment variables, the Android Release workflow runs in the
  `release-android` environment with a preflight secret check, temporary keystore decode
  and cleanup, and `apksigner verify --verbose --print-certs` before publishing; Android
  CI also builds an unsigned release APK to exercise R8 on every PR. `.gitignore` blocks
  keystores and docs cover keystore generation, the four environment secrets, local
  signed builds and key loss/rotation (#38).
- APK outputs are now named `PrivateSalaryCalc.apk` (signed release),
  `PrivateSalaryCalc-unsigned.apk` (release without signing secrets) and
  `PrivateSalaryCalc-debug.apk` (debug), with no version suffix in the published asset;
  each GitHub Release scopes its assets under its own tag. Android CI checks the debug and
  unsigned release filenames on every run (#40).
- Android CI now runs separate visible `test` and `build` stages, with `build` gated on
  `test`, and Android Release runs separate `build` and `release` stages so the current
  pipeline activity is clear on every run (#33).

### Fixed
- Android Release now triggers on pushes to `main` (normally the merge of a `beta` →
  `main` PR) instead of the closed `pull_request` event, whose PR merge ref was rejected
  by the `main`-only `release-android` environment. The release commit push is skipped by
  a guard so no duplicate tag or release is created.

## [1.2.0] - 2026-12-18

### Added
- HRA exemption calculator on the Income Tax tab (Old regime): rent paid, basic salary,
  HRA received and metro/non-metro with the min-of-three formula, a fill-from-Salary-tab
  shortcut and one-tap "use as HRA exemption" (#21).
- Itemised 80C tracker on the Income Tax tab (Old regime): employee PF from the Salary
  tab plus PPF, ELSS, life insurance, tuition fees, home-loan principal and other
  investments, with a total-vs-₹1.5L cap indicator and one-tap "use total as 80C" (#22).
- Compare tab with two in-memory job-offer profiles (CTC, basic %, regime, metro,
  deductions) comparing monthly/annual in-hand and income tax side by side; profiles
  are never persisted to disk (#23).
- Annual / Monthly breakdown toggle on the Salary tab for the salary structure, PF,
  professional tax and TDS rows (#24).
- Two-pane tablet/landscape layout for the Salary and Income Tax tabs: inputs on one side
  and results on the other at wide widths, while the phone layout is unchanged (#28).
- "Copy summary" and "Share summary" actions for Salary and Income Tax estimates. Figures
  leave the app only when the user taps one of these buttons; no network permission is
  added (#25).
- "Material You dynamic color" toggle on Android 12+, off by default (#26).
- Opt-in "Block screenshots" switch that applies or removes `FLAG_SECURE` immediately and
  persists only that preference (#45).
- App-switcher previews hide salary and tax figures on Android 13+ via
  `setRecentsScreenshotEnabled(false)`, with a background-only `FLAG_SECURE` fallback on
  Android 12 and below (#46).
- Predictive back support (`android:enableOnBackInvokedCallback="true"`) (#26).
- Quick CTC preset chips (₹12L, ₹20L, ₹30L, ₹50L) and Indian-grouped amount fields (#19).
- `.editorconfig` matching the existing Kotlin official style (#43).
- Release process and changelog conventions in [`docs/RELEASING.md`](docs/RELEASING.md)
  (#42).
- Unit tests for calculator edge cases, surcharge marginal-relief boundaries, old-regime
  deductions, tax-config invariants and formatting (#29, #30, #31, #32).
- Haptic feedback on buttons, tabs, switches, expandable cards and option choosers via
  Compose's `LocalHapticFeedback`, with no new permissions (#63).
- Material 3 tooltips on icon-only and summary action buttons, including the theme menu
  and reset controls, while preserving accessibility content descriptions (#64).
- Committed the Gradle 9.9.4 wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`) and
  switched the CI, release workflow and docs to `./gradlew`, so local and CI builds use
  the same Gradle version without a separate Gradle install (#39).
- GitHub dependency submission workflow on pushes to `main` using
  `gradle/actions/dependency-submission@v6`, keeping the dependency graph and Dependabot
  vulnerability alerts up to date once the repository's Dependency graph setting is
  enabled; the workflow stays green with a warning until then (#36).

### Changed
- Automated releases (#70): merging a `beta` → `main` pull request now computes the next
  version from the release policy, increments `versionCode`, moves the `[Unreleased]`
  changelog entries to a dated section, builds and tests the result, commits
  `chore(release): vX.Y.Z`, tags that same commit, publishes the GitHub Release with the
  debug APK and changelog notes, and syncs `main` back into `beta`.
- Added the manual **Android Release** dispatch from `main` (#71) with
  `patch`/`minor`/`major`/explicit-version input and an optional dry run that prepares,
  builds and uploads the APK without tagging or publishing. Both release paths share the
  version and changelog scripts, and `docs/RELEASING.md` documents the workflows and
  deploy-key setup.
- Defined the release version bump policy (#69): automatic `beta` → `main` releases bump
  minor for `Added`/`Changed`/`Deprecated`/`Removed`, patch for only `Fixed`/`Security`,
  and never major unless the release PR contains `Release-As: X.Y.Z`; no labels are used
  and `versionCode` increments by exactly 1 per release. The policy is documented in
  `docs/RELEASING.md` and implemented in `scripts/release_version.py` with unit tests run
  by Android CI.
- Added a long-lived `beta` integration branch: feature/fix PRs and Dependabot updates
  target `beta`, `main` is release-only, and Android CI runs on pushes and pull requests
  for both `beta` and `main` (#68).
- Rate percentages use explicit `en-IN` locale formatting instead of the device locale
  (#17).
- All amount fields now enforce their acceptable maximum: statutory caps (80C, 80D,
  80CCD(1B), home-loan interest, professional tax, HRA exemption, employer NPS) and a
  practical ceiling for uncapped amounts. Over-max input is clamped immediately with an
  inline warning; lowering a cap elsewhere clamps the stored value and shows the warning.
- Employer NPS 80CCD(2) is capped at 14% of basic (New) / 10% of basic (Old) in both
  Salary and Income Tax calculations, using the Tax tab's optional basic-salary field
  (or the Salary tab basic) as the base.
- Employee PF is always deducted in full from take-home even above ₹1.5L; only the
  combined 80C eligibility (employee PF + manual 80C) is capped at ₹1.5L, and the UI
  reports the applied/capped 80C clearly.
- Compare tab deductions are regime-aware: the deductions card stays visible for both
  regimes, Old-only fields are hidden on New Regime behind an explanatory note, hidden
  entries stay in memory only, and stale Old-regime values are never passed to
  New-regime calculations.
- Added unit tests for caps, employer-NPS/80C/PF limits, robust salary/tax cross-tab
  parity across the full income matrix (both regimes, Tax tab with and without salaried
  deductions) and Compare-vs-Salary parity.
- Moved user-facing UI, chooser, tooltip and summary strings into
  `app/src/main/res/values/strings.xml` via `stringResource` and `context.getString`, ready
  for future translations (#65).
- The About screen now reads the app version from `BuildConfig.VERSION_NAME` (formatted
  into the `about_version` string resource) instead of a hardcoded version string, so it
  always matches `versionName` (#10).

### Removed
- Unused formatting helpers `formatPlain` and `formatInrShort` (#17).

### Fixed
- Zero CTC now yields zero PF and no negative take-home instead of applying capped PF or
  professional tax (#29).
- Tax tab now caps employer NPS using basic salary (with an optional override field) and
  matches the Salary tab tax for equivalent gross income in both regimes.
- Professional tax entries above ₹2,500 and other over-cap deductions no longer inflate
  deductions.

## [1.1.0] - 2026-12-17

### Added
- Initial public release: private, ad-free salary and income-tax calculator for India.
- Salary breakup from CTC (Basic, HRA, special allowance, employer PF, gratuity, employer
  NPS 80CCD(2)), monthly and annual take-home, PF cap, metro/non-metro HRA and
  professional tax.
- Income Tax tab with FY 2025-26 and FY 2026-27 configs, New vs Old regime comparison,
  80C/80D/80CCD(1B)/80CCD(2)/home-loan/HRA deductions, 87A rebate and surcharge marginal
  relief.
- Shared inputs across tabs, Light/Dark/System theme, adaptive single-column layout, and
  no permissions or backups.
