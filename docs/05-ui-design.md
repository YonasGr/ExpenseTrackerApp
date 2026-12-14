# 05 — UI Design

## 1. Design Principles

- **One primary action per screen**, placed in the bottom-right reach zone.
- **Scan first:** totals and balance are the largest type on the dashboard.
- **Consistent rhythm:** 16dp screen padding, 8dp item spacing, 12dp card radius.
- **ETB everywhere:** every amount renders through `MoneyFormatter` (FR-5.7), never ad hoc.
- **Empty states are designed states**, not blank screens (FR-5.8).

## 2. Screen Inventory

| # | Screen | Activity | Purpose | Traces |
|---|---|---|---|---|
| S1 | Splash / Session check | `SplashActivity` | Restore session, route to Login or Dashboard | FR-1.7 |
| S2 | Login | `LoginActivity` | Email/password sign-in, demo prefill | FR-1.5, FR-1.6, FR-1.11 |
| S3 | Register | `RegisterActivity` | Create an account | FR-1.1–FR-1.4 |
| S4 | Dashboard | `DashboardActivity` | Month totals, balance, recent transactions | FR-5.1, FR-5.2 |
| S5 | Transaction list | `TransactionListActivity` | Income/expense tabs, filters | FR-2.5, FR-2.6, FR-3.5, FR-3.6 |
| S6 | Add/Edit transaction | `TransactionFormActivity` | Create or update a transaction | FR-2.1, FR-2.2, FR-3.1, FR-3.2 |
| S7 | Budget overview | `BudgetActivity` | Per-category limits and usage | FR-4.5–FR-4.8 |
| S8 | Budget editor | dialog in `BudgetActivity` | Set or clear a monthly limit for one category | FR-4.4 |
| S9 | Category manager | `CategoryActivity` | Create, rename, delete categories | FR-4.1–FR-4.3 |
| S10 | Reports | `ReportsActivity` | Charts and period summary | FR-5.3–FR-5.6 |
| S11 | Profile | `ProfileActivity` | Edit name/email, change password, sign out | FR-1.8–FR-1.10 |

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
    E --> F[S6 Add/Edit Transaction]
    G --> H[S8 Budget Editor]
    G --> I[S9 Category Manager]
    F -->|save| E
    H --> G
    I --> G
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
- Month selector chip row at the top (FR-5.2).
- Three summary cards: **Income**, **Expense**, **Balance** — balance is colour-coded
  (green ≥ 0, red < 0).
- Overall monthly budget progress bar.
- Recent transactions preview (last 5) with "See all".
- `FloatingActionButton fab_add` anchored bottom-end.
- Bottom navigation: Dashboard · Transactions · Budget · Reports.

### S5 Transaction List
- Tabs: Income / Expense.
- Filter row: month picker + category dropdown.
- `RecyclerView` rows: category colour dot, category name, note, date, signed amount in ETB.
- Swipe-to-delete with confirmation; tap to edit.

### S6 Add/Edit Transaction
- Segmented type toggle (Income / Expense) — categories reload to match the type (FR-2.4, FR-3.4).
- Amount field with ETB suffix, numeric keyboard, decimal support.
- Category spinner (type-filtered), date picker defaulting to today, optional note.
- Live budget hint when an expense would exceed its category limit (FR-4.8).
- Save disabled until the form is valid.

### S7 Budget Overview
- Month selector; overall budget as the sum of category limits (FR-4.5).
- One card per expense category: name, `spent / limit`, `ProgressBar`.
- Progress colour: green < 75%, amber 75–100%, red > 100% (FR-4.7).

### S10 Reports
- Month selector and three totals.
- `CategoryBarChartView`: custom `Canvas` view, one bar per expense category (FR-5.3).
- `TrendChartView`: income vs. expense across days of the month (FR-5.4).
- Highest-spending category callout (FR-5.6).
- Empty state illustration and copy when the month has no data (FR-5.8).

## 5. Custom Chart Views

Both views extend `View`, override `onDraw(Canvas)`, and are purely custom-drawn — no chart
library (AD-3).

| View | API surface | Drawing notes |
|---|---|---|
| `CategoryBarChartView` | `setData(List<CategoryTotal>)` | Computes max value, scales bar heights, draws value labels, truncates long category names |
| `TrendChartView` | `setData(List<DayTotal>)` | Two series (income/expense), Y-axis gridlines, legend |

Rules: recalculate geometry in `onSizeChanged`, respect padding, use theme colours and
`sp,dp` text sizes, and redraw only inside `onDraw` without allocating objects per frame.

## 6. Style Guide

| Token | Value |
|---|---|
| Primary colour | `#1B5E20` (deep green) |
| Secondary/accent | `#FF8F00` (amber) |
| Income indicator | `#2E7D32` |
| Expense / over-budget | `#C62828` |
| Surface | `#FFFFFF` (light theme only) |
| Corner radius | 12dp (cards), 8dp (buttons) |
| Screen padding | 16dp |
| Body text | 14sp · Heading 20sp · Total 28sp |

- Theme: `Theme.MaterialComponents.Light.NoActionBar` subclassed in `themes.xml` (light-only by
  design; dark mode leaves the app readable rather than restyled).
- Components: `MaterialButton`, `TextInputLayout`, `MaterialCardView`, `Chip`, and
  `BottomNavigationView` throughout.
- All strings in `strings.xml`; all colours and dimensions in `colors.xml` / `dimens.xml` (NFR-9).
- Accessibility: 48dp minimum touch targets and `contentDescription` on every icon-only control (NFR-6).

## 7. Localization and Formatting

English-only UI. Currency formatting is centralised in `MoneyFormatter`:

```java
MoneyFormatter.format(1250.5);   // "ETB 1,250.50"
```

One helper, one pattern, no inline `String.format` of money anywhere in the UI layer.
