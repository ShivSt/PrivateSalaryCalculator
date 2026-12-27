# Features

Detailed feature reference. For a short overview see the [README](../README.md); for the
privacy model see [Privacy by design](PRIVACY.md); for build instructions see
[Building the app](BUILDING.md).

## Salary tab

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
- **New/Old regime** segmented selector; the **financial year** is chosen once in the top bar and shared by every tab.
- Adaptive stat tiles for live monthly & annual in-hand figures, plus an
  **Annual / Monthly** breakdown toggle for the salary structure, PF, professional tax
  and TDS rows.

## Income Tax tab

- Pick the **regime** via a radio-style segmented selector; the **financial year**
  comes from the top bar.
- **Detailed** breakup for the *selected* regime; a **one-line** comparison for the
  other regime (with the difference) so you can decide at a glance.
- Deductions are **regime-aware**: the New regime exposes only employer NPS
  80CCD(2); the Old regime adds 80C, 80D (₹25k, or ₹50k at 60+), NPS 80CCD(1B),
  home-loan interest, HRA exemption and others — all with statutory caps.
- **Basic salary (for the 80CCD(2) cap)**: optionally supply basic salary on this tab
  (with a one-tap fill from the Salary tab) to cap employer NPS at 14% (New) or 10%
  (Old, private employer) even without entering a CTC. Select **Government** as the
  employer type to use the statutory 14% cap in both regimes (s.124 / s.80CCD(2)); a
  **Dearness allowance (DA)** field then appears immediately after basic, because for
  government employees the cap is 14% of *basic + DA*. Employer type and DA apply to
  the Income Tax tab only — Salary and Compare keep the private-sector CTC model.
- **HRA exemption calculator** (Old regime): enter rent paid, basic salary, HRA received
  and metro/non-metro (or fill basic & HRA from the Salary tab split) to see
  `min(HRA received, 50%/40% of basic, rent − 10% of basic)` and apply it as the HRA
  exemption with one tap.
- **80C tracker** (Old regime): itemise PPF, ELSS, life insurance, tuition fees,
  home-loan principal and other 80C investments alongside employee PF from the Salary
  tab, see the total against the ₹1.5L cap, and copy it into the 80C field with one tap.
- Standard deduction, **87A rebate + marginal relief**, surcharge with **marginal
  relief at each threshold** (new regime capped at 25%), 4% cess.

## Compare tab

- Two in-memory offer profiles (**Offer A** / **Offer B**) with CTC, basic % of CTC,
  regime, metro/non-metro and employer NPS 80CCD(2). Employer NPS works on both regimes
  and is capped at 14% (New) or 10% (Old) of basic, matching the Salary tab. The
  deductions card stays visible for both regimes like the Salary tab: on New Regime the
  Old-regime fields are hidden behind an explanatory note, and any hidden entries are
  preserved in memory but never passed to the calculation.
- Side-by-side **monthly and annual in-hand** and **income tax**, with the yearly/monthly
  take-home difference and tax difference (B − A).
- Evaluated with the **top-bar financial year** and the same **PF cap, gratuity,
  professional tax, PF-in-80C and age band** as the Salary tab, listed in a collapsible
  **Assumptions** card. Only CTC, basic %, metro city, tax regime and regime-specific
  deductions are entered per offer.
- **Copy summary** / **Share summary** appear once both offers have a CTC. The shared
  plain text includes the financial year, both offers' key inputs (CTC, basic %, regime,
  metro, employer NPS and any deductions entered), their monthly/annual in-hand and
  income tax, the verdict, B − A differences and the estimate disclaimer. On Android 13+
  copied text is marked sensitive so it stays out of clipboard previews.
- Profiles live only in memory and the saved-instance-state bundle — never written to
  disk, preferences or backups.

## Across tabs

- Financial year (from the top bar), regime, age group, professional tax and the
  Old-regime deductions
  (80C + employee-PF toggle, 80D, 80CCD(1B), home-loan interest, HRA, other) are shared
  between the Salary and Income Tax tabs, so the same inputs give the same tax.
- Each tab keeps its own inputs, scroll position and expanded cards when you switch
  back and forth. This lives in memory and the system's saved-instance state only —
  nothing is written to disk or backups.
- **Copy summary** / **Share summary** buttons on the Salary, Income Tax and Compare tabs
  open the system clipboard or share sheet only when tapped — nothing is shared
  automatically and no network permission is added.

## Settings

The top-right gear button opens Settings; the bottom bar keeps only Salary, Income Tax
and Compare.

- Every section is collapsible and collapsed by default: Appearance, Tax rates &
  deductions, Privacy first, What it does, Disclaimer and About.
- **Tax rates & deductions** keeps its own **reference financial year**; changing it
  only updates the reference card, never the calculator.
- **Appearance**: Light / Dark / System theme.
- **Material You dynamic color** toggle on Android 12+ (off by default).
- **Haptic feedback** switch (on by default): subtle ticks on button, tab, switch and
  option taps; turn it off to disable them immediately. No vibration permission is used.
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

## Launcher shortcuts

Long-pressing the app icon shows static shortcuts for **Salary**, **Income Tax** and
**Compare**. Each one opens the app directly on that tab, both on a cold start and when
the app is already running. Shortcuts need no permission, store nothing and do no
background work.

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

## Scope: what is covered and what is not

The estimator models one taxpayer profile: an **individual resident** with
**salaried income** (entered as gross salary), under the New or Old regime for the
selected financial year.

Covered:

- Salary structure from CTC (basic, HRA, special allowance, employer PF, gratuity,
  employer NPS), professional tax and the standard deduction.
- Old-regime deductions: 80C (including employee PF), 80D (by age band), 80CCD(1B),
  80CCD(2) in both regimes, home-loan interest, HRA exemption and other deductions.
- 87A rebate, surcharge (both with marginal relief) and cess.

Not covered, so the figure can differ from a real return:

- Special-rate income such as long-/short-term capital gains (s. 111A/112A), crypto
  (s. 115BBH), lottery or other winnings.
- Non-resident status, HUF or other taxpayer types, and clubbing of income.
- House-property income or loss, capital losses, set-off and carry-forward.
- Business, professional or presumptive income.
- Deductions beyond the ones listed above, e.g. 80TTA/80TTB, 80E, 80EE/80EEA/80EEB,
  80G, 80GG, 80U, 80DD/80DDB.
- Multiple employers or Form 16 reconciliation, TDS, advance tax and interest under
  s. 234A/234B/234C, AMT, arrears relief (s. 89), foreign income or DTAA relief.
- State-specific professional-tax slabs (one annual amount is used).
- Filing utilities (ITR JSON, challans).

## Known gaps and planned work

Real device screenshots are tracked in [issue #87](https://github.com/ShivSt/PrivateSalaryCalculator/issues/87);
the previews linked from the [README](../README.md#screenshots) are layout renders.

This app is an estimator, not tax advice — see the [disclaimer](../README.md#disclaimer).
