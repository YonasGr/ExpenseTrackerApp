# 05 — UI Design

> **Design status:** this file records the earlier screen specification and parts of the current
> implementation. Its in-scope screen concepts and visual direction are superseded by
> [`12-product-ux-redesign.md`](12-product-ux-redesign.md). Use that document for future screen
> work. The redesign leaves login, onboarding, budget setup, splash, and the bottom-navigation
> tabs outside its scope.

## 1. Design Principles

- **One primary action per screen**, placed in the bottom-right reach zone.
- **Scan first:** totals and balance are the largest type on the dashboard.
- **Consistent rhythm:** 16dp screen padding, 8dp item spacing, 28dp card radius.
- **Color carries meaning.** The app is dark ink on near-white. Color appears only where it says
  something (see §6), so a warning stands out without competing with decoration.
- **ETB everywhere:** every amount renders through `MoneyFormatter` (FR-5.7), never ad hoc.
- **Empty states are designed states**, not blank screens (FR-5.8).

## 2. Screen Inventory

| # | Screen | Activity | Purpose | Traces |
|---|---|---|---|---|
| S1 | Splash / Session check | `SplashActivity` | Restore session, route to Login or Dashboard | FR-1.7 |
| S2 | Login | `LoginActivity` | Email/password sign-in, demo prefill | FR-1.5, FR-1.6, FR-1.11 |
| S3 | Register | `RegisterActivity` | Create an account | FR-1.1–FR-1.4 |
| S4 | Dashboard | `DashboardActivity` | Month totals, balance, budget status, recent transactions | FR-5.1, FR-5.2, FR-5.9 |
| S5 | Transaction list | `TransactionListActivity` | All/income/expense tabs, visible search, filters, sort, undo | FR-2.5, FR-2.6, FR-3.5–FR-3.10 |
| S6 | Add/Edit transaction | `TransactionFormActivity` | Create, update, duplicate or repeat a transaction | FR-2.1, FR-2.2, FR-3.1, FR-3.2, FR-3.11, FR-6.1 |
| S7 | Budget overview | `BudgetActivity` | Per-category limits and usage, copy last month's limits | FR-4.5–FR-4.8, FR-4.12 |
| S8 | Budget editor | dialog in `BudgetActivity` | Set or clear a monthly limit for one category | FR-4.4 |
| S9 | Category manager | `CategoryActivity` | Create, edit, delete categories; see usage, move entries | FR-4.1–FR-4.3, FR-4.9–FR-4.11 |
| S10 | Reports | `ReportsActivity` | Charts, period summary, CSV export | FR-5.3–FR-5.6, FR-5.9, FR-5.10 |
| S11 | Profile | `ProfileActivity` | Edit name/email, change password, theme, sign out | FR-1.8–FR-1.10, FR-1.12 |
| S12 | Repeating | `RecurringActivity` | Repeating entries: pause, change amount, stop | FR-6.1–FR-6.3 |
| S13 | Savings goals | `GoalsActivity` | Goals and progress, add or take out money | FR-6.4, FR-6.5 |

## 3. Navigation Map

```mermaid
flowchart TD
    A[S1 Splash] -->|no session| B[S2 Login]
    A -->|session| D[S4 Dashboard]
    B --> C[S3 Register]
    B -->|success| D
    C -->|success| D
    D --> D2[Month selector]
    D --> E[S5 Transaction List]
    D --> G[S7 Budget]
    D --> J[S10 Reports]
    D --> K[S11 Profile]
    D -->|Tools menu| I
    D -->|Tools menu| L[S12 Repeating]
    D -->|Tools menu| M[S13 Savings Goals]
    L --> F
    E --> F[S6 Add/Edit Transaction]
    G --> H[S8 Budget Editor]
    G --> I[S9 Category Manager]
    F -->|save| E
    H --> G
    I -->|view transactions| E
    K -->|sign out| B
```

**Back-stack rules:** after sign-in or sign-out the stack is cleared, so Back never returns to
an authenticated screen after signing out, or to Login after signing in.

## 4. Screen Specifications

### S2 Login
- Email field (`et_email`), password field (`et_password`) with a visibility toggle.
- Primary `btn_sign_in`; text link `tv_register_link`.
- Secondary `btn_demo_fill` pre-fills the seeded demo account (FR-1.11).
- Errors inline under the offending field; a failed match shows a single generic message (FR-1.6).

### S3 Register
- Name, email, password, confirm-password fields.
- Inline validation: empty field, invalid email, password < 8 chars, mismatch.
- On success, signs in automatically and opens the Dashboard.

### S4 Dashboard
- Month selector at the top (FR-5.2).
- One totals card leads with **Balance**, followed by income and expense together. The balance is
  ink and turns red only when it is negative.
- One line comparing spending with last month (FR-5.9), hidden when there is nothing to compare.
- Overall monthly budget progress and recent transactions (last 5) with "See all" follow the
  totals. The Tools menu provides secondary links to Categories, Repeating and Goals.
- `FloatingActionButton fab_add` anchored bottom-end.
- Compact screens use a full-width labeled bottom navigation bar. Expanded screens use a labeled
  navigation rail. Both expose Dashboard, Transactions, Budget and Reports.

### S5 Transaction List
- Tabs: All / Income / Expense; All is shown first.
- Search stays visible above the list and looks through every month (FR-3.8).
- Month and category filters share one compact row; category choices open in a searchable picker.
  Searching across all months hides the month filter until search is cleared.
- Sort (toolbar): newest, oldest, highest, or lowest amount (FR-3.10).
- A line above the list gives the number of entries shown and their total.
- `RecyclerView` rows: category icon, category name, note, date, signed amount in ETB. Income is
  green with `+`; expenses are ink with `-`.
- Swipe-to-delete with confirmation, then **Undo** for seven seconds (FR-3.9); tap to edit.
- Opened from a category, the screen shows only that category's entries from all months, without
  tabs and filters, and has a Back button.

### S6 Add/Edit Transaction
- Segmented type toggle (Income / Expense) — categories reload to match the type (FR-2.4, FR-3.4).
- Amount field with ETB suffix, numeric keyboard, decimal support.
- Category spinner (type-filtered) and date picker defaulting to today are the required details.
- Optional note and repeat controls are grouped separately; frequency appears only when Repeat is
  selected.
- Live budget hint when an expense would exceed its category limit (FR-4.8).
- Save checks the form and shows errors inline.
- New entries can opt into **Repeat** (FR-6.1). A hint under it says how many entries are added
  now and when the next one follows.
- Existing entries have **Duplicate** and Delete in the toolbar (FR-3.11).

### S7 Budget Overview
- Month selector; overall budget as the sum of category limits (FR-4.5).
- One card per expense category: name, `spent / limit`, `ProgressBar`.
- Progress colour: neutral blue-gray < 75%, amber 75–100%, red > 100% (FR-4.7). The text beside
  the bar says the same, so colour is never the only signal.
- Toolbar: copy last month's limits (FR-4.12) and open Categories.

### S9 Category Manager
- Tabs: Income / Expense. Rows show the icon, the name, and `N entries · total` over all months;
  built-in categories are marked Default.
- The add button opens a dialog with the name and a grid of icons.
- Rows expose a trailing actions button for View transactions, Edit name and icon, Move
  transactions to…, and Delete. The move picker supports category search.
  Choices that do not apply (such as deleting a default category) are left out.

### S10 Reports
- Month selector and three totals.
- `CategoryBarChartView`: custom `Canvas` view, one bar per expense category (FR-5.3).
- `TrendChartView`: income vs. expense across days of the month (FR-5.4).
- Highest-spending category callout (FR-5.6).
- Toolbar: Export to CSV, for the month on screen or all transactions (FR-5.10).
- Empty state illustration and copy when the month has no data (FR-5.8).

### S11 Profile
- Cards for your details, the password, and **Appearance**. Sign out is in the toolbar menu.
- Appearance is a three-way choice, Automatic · Light · Dark, with a line explaining that Automatic
  follows the phone. A choice redraws every open screen at once and keeps the scroll position.

### S12 Repeating
- One row per entry: icon, note or category, `Every month · next <date>`, signed amount. Paused
  entries say so.
- Rows expose a trailing actions button for Pause or Resume, Change amount, and Stop repeating.
- The add button opens the transaction form with "Every month" already chosen.

### S13 Savings Goals
- One card per goal: name, `saved / target`, percentage, progress bar, and "Goal reached" in green.
- Cards expose a trailing actions button for Add money, Take money out, Edit goal, and Delete; the title says how much
  is still missing.

## 5. Custom Chart Views

Both views extend `View`, override `onDraw(Canvas)`, and are purely custom-drawn — no chart
library (AD-3).

| View | API surface | Drawing notes |
|---|---|---|
| `CategoryBarChartView` | `setData(List<CategoryTotal>)` | Computes max value, scales bar heights, draws value labels, truncates long category names; the biggest bar is hatched in the warm accent, the rest share one neutral color |
| `TrendChartView` | `setData(List<DayTotal>)` | Two series (income/expense), Y-axis gridlines, legend |

Rules: recalculate geometry in `onSizeChanged`, respect padding, use theme colours and
`sp,dp` text sizes, and redraw only inside `onDraw` without allocating objects per frame.

## 6. Style Guide

Both themes use the same color names, so layouts and code never ask which theme is on. Light
values are in `values/colors.xml`, dark ones in `values-night/colors.xml`.

| Token | Light | Dark |
|---|---|---|
| Ink: text, icons, buttons, selected tab | `#1F2129` | `#E9EBF1` |
| Text on buttons and selected tabs | `#FFFFFF` | `#16171C` |
| Secondary text | `#5A5F6D` | `#A2A7B4` |
| Background | `#F6F7F9` → `#E9ECF2`, faint warm glow | `#15161B` → `#0E0F13`, faint warm glow |
| Cards | translucent white, brighter edge | a thin veil of white, faint edge |
| Dialogs, menus, navigation bar | `#FCFCFD` | `#1C1E24` |
| Warm accent: balance card, biggest chart bar | `#F3E0D5`, `#E3BFA9` | `#3B2F29`, `#A9826C` |
| Income, goal reached | `#2F6B50` | `#7CC7A1` |
| Negative balance, over budget | `#A4443B` text, `#CF8C82` bar | `#F0958A` text, `#C97A70` bar |
| Near the limit | `#7A5220` text, `#DDB67F` bar | `#E3B872` text, `#C9A066` bar |
| Normal progress bar | `#8F9AB5` | `#7D89A8` |
| Charts | `#C3CADA` bars; income `#6F7C9C`, expense `#D6A187` | `#454B5C` bars; income `#95A4C8`, expense `#D29F86` |
| Corner radius | 28dp (cards), 22dp (tiles), 18dp (fields); buttons fully rounded |
| Screen padding | 16dp |
| Text | Body 14sp · Title 16sp · Amount 20sp · Screen title 30sp |

**When to use color.** Ask what the color would tell the user. If the answer is "nothing", use ink
or gray.

- Expenses are normal, so their amounts are ink; only income is green.
- Category icons all look alike in color. The icon and the name tell them apart.
- Amber and red are reserved for budgets and a negative balance.
- Text colors keep at least 4.5:1 contrast on every card, field, and tile in both themes;
  `ThemeColorsTest` measures this, taking the see-through cards into account. The paler bar and
  chart fills are never used for text.
- The status and navigation bar icons switch between dark and light with the theme.
- The ExTrack mark is a native vector in `drawable/ic_extrack_mark.xml`, shown on sign-in, register,
  and welcome screens. The adaptive launcher uses the teal and mint mark on fixed brand ink
  (`#0B1220`), with a monochrome layer for themed icons. The system splash uses the same mark on
  the theme-aware `splash_background`; the app label is **ExTrack**.
- Product illustrations and navigation icons use the Stitch palette: brand ink `#0B1220`, teal
  `#00796B`, mint `#00C896`, and cool neutral surfaces. Theme-specific icon and illustration tokens
  live in `colors.xml` and `values-night/colors.xml`; finance semantics such as income and budget
  warnings keep their dedicated colors.

- Theme: `Theme.MaterialComponents.DayNight.NoActionBar` subclassed in `themes.xml`. It follows
  the phone's dark theme setting unless the user picks Light or Dark in Profile (FR-1.12).
- Components: `MaterialButton`, `TextInputLayout`, `MaterialCardView`, `Chip`, and adaptive
  Material navigation (bottom bar on compact screens, rail on expanded screens).
- All strings in `strings.xml`; all colours and dimensions in `colors.xml` / `dimens.xml` (NFR-9).
- Accessibility: 48dp minimum touch targets, `contentDescription` on every icon-only control, and
  4.5:1 text contrast in both themes (NFR-6).

### 6.x Material 3 Expressive update (supersedes earlier style rules where they differ)

- Theme: `Theme.Material3Expressive`, teal tonal palette in light and dark, borderless cards, asymmetric hero and icon shapes.
- Dashboard totals sit in a primary-container hero with an inner surface for income and expense.
- Phones use `CurvedNavView` (edge to edge, icons only, labelled for screen readers); wide screens keep the rail.
- Onboarding and plan setup use `OnboardingSceneView` with Fluent Emoji art (MIT, `docs/fluent-emoji-LICENSE.txt`). Sign-in and register art is still.
- Sign-in and register buttons become a loading indicator (`LoadingButton`), then the screen fades.
- Sign-in and register forms sit in a card with a primary-container header; the account link stays outside.
- Launch plays `SplashView`: the brand emblem lands as the "E", the name writes out, then the slogan (tap to skip).
- Profile, Bank message sync: opt-in. A receiver reads telebirr and CBE texts on the phone only, adds them under Other, and skips repeats using the message reference (`transactions.smsRef`, schema version 3). Unknown messages are ignored. Distribution is by APK, not Google Play, whose SMS policy would need a separate approval.
- Motion is skipped when system animations are off.

## 7. Localization and Formatting

English-only UI. Currency formatting is centralised in `MoneyFormatter`:

```java
MoneyFormatter.format(1250.5);   // "ETB 1,250.50"
```

One helper, one pattern, no inline `String.format` of money anywhere in the UI layer.
