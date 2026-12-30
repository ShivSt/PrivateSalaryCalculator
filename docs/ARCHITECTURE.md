# Architecture

How the code is organised and how data moves through it. For conventions and
contribution rules see [CONTRIBUTING](../CONTRIBUTING.md); for the tax reference see
[Features](FEATURES.md).

The app is a single-activity Jetpack Compose application with no network access, no
dependency injection framework and no navigation library. Everything is plain Kotlin
plus AndroidX/Compose.

## Package map

Everything lives under `app/src/main/kotlin/app/shiv/salarycalc/`:

| Package | Responsibility |
|---|---|
| `logic/` | Pure calculators, no Android imports: `TaxCalculator` with its integer-paise `Paise` helpers, `SalaryCalculator`, `HraCalculator`, `Section80CTracker`, `OfferComparer` and `InputLimits` (the single source of truth for field caps). |
| `model/` | Domain types (`Models.kt`: `Regime`, `AgeBand`, `TaxDeductions`, `TaxResult`, `SalaryResult`...), per-FY statutory data (`TaxConfig.kt`, `TaxDataBlocks.kt`, `Fy2025_26.kt`, `Fy2026_27.kt`), `OfferProfile.kt` and `AppDefaults.kt` (non-statutory product defaults). |
| `ui/state/` | `CalculatorState` (the one shared, saveable state for every tab), `CalculatorProjections` (pure mapping from state to calculator inputs) and `OfferProfileState` (Offer A/B on the Compare tab). |
| `ui/navigation/` | Compose shell extracted from `MainActivity`: `AppRoot` (preferences/theme), `AppScaffold` (four tabs, More sub-page overlay and slide transitions, back handling), `CollapsingTitleTopBar`, `ShortcutIntent`. `MainActivity` keeps platform concerns only. |
| `ui/feature/<name>/` | Screen-owned composables grouped by feature: `more/` (route, categorized home, helper calculators, Tax reference, Privacy, Info/About, Glossary), `settings/` (Appearance expanded inline), `salary/`, `tax/`, `compare/`. Shared resources stay in `ui/sections/`, `ui/components/`, `ui/state/` and `ui/`. |
| `ui/sections/<tab>/` | The composable sections each screen is assembled from (inputs, results, helpers). |
| `ui/components/` | Reusable widgets: cards and layout (`Common.kt`), width breakpoints (`Layout.kt`), choosers, tooltips, haptics, summary actions and `fields/` (shared field groups such as the deductions card). |
| `ui/` | Formatting (`Format.kt`), Indian digit grouping (`IndianAmountVisualTransformation.kt`), localized labels and the copy/share summaries (`Summary.kt`). |
| `ui/theme/` | Material 3 theme, colors, typography and `ThemeMode`. |
| `settings/` | `SettingsStore` + `SettingsSnapshot` - a `SharedPreferences` file for six non-sensitive preferences: theme, dynamic color, haptics, screenshot blocking, bottom navigation bar style and More layout, with one-step reset and timed Undo (#269). |

Tests live in `app/src/test/kotlin/` (JVM; Compose UI tests run on Robolectric, no
emulator) and in `scripts/` (Python: release/versioning and repository conventions).

## State and data flow

There is one `CalculatorState` for the whole app, created by
`rememberCalculatorState()` in `AppScaffold` (`ui/navigation/`):

```
MainActivity (platform only)
└─ AppRoot → AppScaffold
   ├─ rememberCalculatorState()          one CalculatorState (rememberSaveable + saver)
   ├─ top bar: FY chip ────────────────► state.fy
   ├─ tab content (Salary | Tax | Compare | More)
   │   ├─ screens read and write state fields (CTC, income, deductions, ...)
   │   ├─ CalculatorProjections.*        state ──► calculator inputs
   │   └─ logic/*                       pure calculation ──► results
   └─ More → Settings (inline Appearance) ──► SettingsStore (6 preferences only)
```

- Screens never compute tax themselves: they call `CalculatorProjections`
  (`salaryInputs`, `taxResult`, `taxDeductions`, `employeePf`, ...), which clamp the
  state values and hand them to the calculators in `logic/`. The same projections are
  used by the parity tests, so UI and tests cannot drift apart.
- `CalculatorState.saver()` persists the fields into the saved-instance-state bundle
  (keyed map), so rotation and process restore keep the inputs - but nothing is written
  to disk. Each tab additionally keeps its UI state (scroll, expanded cards) through the
  `rememberSaveableStateHolder` in `MainActivity`.
- The Compare tab keeps its two offers in separate `OfferProfileState` instances with
  their own saver, also in memory only.
- `SettingsStore` is the only persistence in the app, and it never sees salary, tax or
  offer figures.

## TaxConfig

All statutory values are data, never literals in UI or calculation code:

```
FinancialYear (enum in TaxConfig.kt: FY_2025_26, FY_2026_27; label, assessmentYear, latest)
└─ TaxData.config(year) ──► FyConfig
   ├─ NewRegimeConfig  standard deduction, 87A rebate limit/amount, slabs, NPS employer cap rate
   ├─ OldRegimeConfig  exemptions by age band, upper brackets, 80C/80D/80CCD(1B)/home-loan caps,
   │                   rebate, NPS employer cap rate
   ├─ SalaryConfig     PF rate and wage ceiling, gratuity rate, HRA percentages, professional tax
   ├─ cessRate, surchargeBands, newRegimeSurchargeCap
   └─ financeAct, taxDataUpdated  (shown in More → Tax rates & deductions)
```

`TaxData.config(year)` falls back to the latest year, and the top-bar selector drives
`state.fy` for every tab. Calculations read the config through `TaxData`; nothing else
hard-codes a rate or cap.

## Money and rounding

`TaxCalculator` works in whole paise (`Long`) and basis points. The `Double` rupee
inputs and the per-FY `TaxConfig` values are converted to paise once at the boundary,
and the `TaxResult` rupee fields are converted back once at the end. `Paise.kt` holds
the single half-up rounding policy: each slab row is rounded to the paise before being
summed, so `slabwise` reconciles with `taxBeforeRebate` exactly, and surcharge and cess
use the same policy. Taxable income ignores paise and rounds half-up to the nearest ₹10,
as required by s.288A of the Income-tax Act, 1961 (FY 2025-26) and s.516 of the
Income-tax Act, 2025 (FY 2026-27 onwards). The final tax payable ignores paise and
rounds half-up to the nearest ₹10 as well, per s.288B of the 1961 Act (FY 2025-26) and
s.516 of the 2025 Act (FY 2026-27 onwards); breakdown rows stay at paise precision.

## Adding a financial year

1. Add the entry to `FinancialYear` in
   [`TaxConfig.kt`](../app/src/main/kotlin/app/shiv/salarycalc/model/TaxConfig.kt) (in
   chronological order) and update `FinancialYear.latest`.
2. Create `model/FyYYYY_YY.kt` with a `FyConfig`. Start from the previous year's file and
   change only what the Finance Act changed; reuse the shared blocks in
   [`TaxDataBlocks.kt`](../app/src/main/kotlin/app/shiv/salarycalc/model/TaxDataBlocks.kt)
   where they are unchanged.
3. Register it in the `TaxData.configs` map (same file as the enum).
4. Run the tests and update them deliberately:
   - `TaxConfigInvariantTest` checks every configured year's structural invariants.
   - `TaxConfigGoldenTest` holds expected numbers per year - extend it for the new year.
5. Update the year references in user-facing text: `about_tax_data` in
   [`strings.xml`](../app/src/main/res/values/strings.xml), and the README/FEATURES pages
   if they list the supported years.

No UI or calculation code should need changes - if it does, a rate probably leaked out
of `TaxConfig`.

## Where to start

Read [CONTRIBUTING](../CONTRIBUTING.md) for the branch model and privacy guardrails.
Issues labelled `good first issue` are scoped for a first contribution, and the
conventions in `scripts/test_project_conventions.py` show how the repository structure
is enforced.
