# 09 · Stitch redesign

Every screen was rebuilt from the Google Stitch export (`stitch_expensetracker_android_app`). Behaviour,
data and view IDs are unchanged unless a row below says otherwise, so the existing ViewModels,
repositories and tests keep working.

## Design system

| Token | Implementation |
| --- | --- |
| Palette (ink primary, cool off-white canvas, apricot and periwinkle tints, green/amber/red only for money and budget health) | `values/colors.xml` and `values-night/colors.xml`, same names in both; `ThemeColorsTest` checks they match and stay readable |
| Type: Mulish headlines, Lato body, tabular figures for amounts | bundled in `res/font` (works offline); `Widget.ExpenseTracker.*` text styles |
| Shape: 24 / 20 / 12 dp corners, pill buttons and chips, 48 dp touch targets | `values/dimens.xml`, `drawable/bg_*` |
| Navigation: four-item labelled bar, extended "Add transaction" action above it, ink snackbar with apricot action | `BaseActivity.setUpBottomNav`, `Widget.ExpenseTracker.ExtendedFab`, `Widget.ExpenseTracker.Snackbar` |
| Icons: Material outlined set | `drawable/ic_*` (regenerated, including every category icon) |

## Screen map

| Stitch screen | App screen | What changed |
| --- | --- | --- |
| welcome 1–3 | `OnboardingActivity` (new) | Shown once before the first sign-in; Skip goes to Login |
| login | `LoginActivity` | Brand tile, inline error banner with icon |
| (derived from login) | `RegisterActivity` | Same pattern; success now continues into setup |
| setup 1–5 | `SetupActivity` (new) | Goal, pay schedule, income, spending areas, savings target; every step skippable |
| building your plan | `BuildingPlanActivity` (new) | Creates categories, this month's limits and a savings goal, then opens Home |
| dashboard | `DashboardActivity` | Balance headline, budget alert banner, recent activity, goals and upcoming repeats, shortcuts to Goals / Repeating / Categories |
| transactions + add entry | `TransactionListActivity` | Search pill, All / Expense / Income chips, month and category filters, tap an entry for Edit / Duplicate / Delete (with Undo) |
| add transaction | `TransactionFormActivity` | Large amount field, category chip grid, repeat switch |
| budgets + categories | `BudgetActivity`, `CategoryActivity` | Warm summary card, copy last month's limits, Manage categories, Add category |
| reports | `ReportsActivity` | Featured balance card, income and expense tiles, Export CSV button |
| profile + settings | `ProfileActivity` | Identity header, appearance, plan shortcuts (including "Redo budget setup"), details, password, confirmed sign-out |
| (not in Stitch) | Goals, Repeating, Category editor, dialogs | Restyled to the same system |

## Flow

`Splash → Welcome (first launch only) → Login → Home`, and for new accounts
`Register → Setup → Building plan → Home`. Setup completion is remembered per account in
`SetupPrefs`; "Redo budget setup" in Profile reopens it at any time.

## Notes

* The numbers on the welcome pages are an illustrative preview, not user data.
* Suggested limits (`SetupPlan.limits()`) split income minus the savings target across the chosen areas by
  typical weight and round down to the nearest ETB 10, so they never exceed the money available.
* New unit tests: `SetupPlanTest`, `InitialsTest`; `ThemeColorsTest` now also covers the tinted containers.
