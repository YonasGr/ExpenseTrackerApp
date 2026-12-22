# 06 — Test Plan

## 1. Objectives

Verify that every Must-have requirement in `02-requirements.md` behaves correctly, that data
survives app restarts, and that the app functions with no network connection.

## 2. Strategy

| Level | Tool | Runs on | Scope |
|---|---|---|---|
| Unit | JUnit 4 | JVM, no device | Validators, `MoneyFormatter`, `PasswordHasher`, date/period math, summary arithmetic, due dates, sorting, CSV output |
| Instrumented (DAO) | JUnit + Room in-memory | Emulator/device | Insert/update/delete, aggregations, constraints, cascades, search, repeating entries, schema upgrade |
| UI | Espresso | Emulator/device | Sign-in, registration, category creation, search, duplicate, repeat, goals |
| Static | Android Lint | Gradle | Style violations, missing content descriptions, unused resources |

Room DAO tests use an in-memory database to stay fast and avoid touching real user data.
Chart views are verified by asserting that `setData(...)` populates state (not by pixel diffing),
with one smoke test confirming the view draws without crashing.

**Coverage target:** all Must-have FRs covered by at least one automated test; Core (Should/Could)
covered where practical. NFRs verified manually where automation is impractical (offline, privacy).

## 3. Test Cases

### 3.1 Authentication (Module 1)

| ID | Case | Expected | Traces |
|---|---|---|---|
| T-01 | Register with valid data | Account created, user signed in | FR-1.1 |
| T-02 | Register with existing email | Error shown, no second account | FR-1.2 |
| T-03 | Register with empty field | Inline error, no save | FR-1.2 |
| T-04 | Register with email `abc` | Format error | FR-1.3 |
| T-05 | Register with 7-char password | Length error | FR-1.3 |
| T-06 | Inspect stored credential | Salt non-empty, hash ≠ password, no plaintext | FR-1.4 |
| T-07 | Same password, two users | Different hashes (distinct salts) | FR-1.4 |
| T-08 | Sign in with correct credentials | Opens Dashboard | FR-1.5 |
| T-09 | Sign in with wrong password | Generic error, stays on Login | FR-1.6 |
| T-10 | Sign in with unknown email | Same generic error as T-09 | FR-1.6 |
| T-11 | Relaunch while signed in | Dashboard opens without re-login | FR-1.7 |
| T-12 | Tap demo prefill | Fields populate with demo account | FR-1.11 |
| T-13 | Edit profile name | Dashboard/profile reflect new name | FR-1.8 |
| T-14 | Change password with wrong current password | Rejected | FR-1.9 |
| T-15 | Sign out, press Back | Login screen; cannot reach Dashboard | FR-1.10 |
| T-16 | Choose Dark, then Light, in Profile; restart the app | Screens redrawn at once; the choice is kept; Automatic follows the phone | FR-1.12 |
| T-17 | Compare the light and dark palettes | Same color names; all text at least 4.5:1 on every surface in both | FR-1.12, NFR-6 |

### 3.2 Income and Expense (Modules 2–3)

| ID | Case | Expected | Traces |
|---|---|---|---|
| T-20 | Add income | Row persisted, list refreshed | FR-2.1, FR-2.5, FR-2.7, FR-3.5 |
| T-21 | Edit income amount | Row updated | FR-2.2 |
| T-22 | Delete income (confirm) | Row removed | FR-2.2, FR-3.7 |
| T-23 | Income amount `0`, `-5`, `abc`, empty | Rejected with inline error | FR-2.3 |
| T-24 | Income form category list | Only income categories shown | FR-2.4 |
| T-25 | Add expense | Row persisted, totals update | FR-3.1, FR-3.5 |
| T-26 | Edit and delete expense | Updated / removed | FR-3.2 |
| T-27 | Expense amount invalid | Rejected | FR-3.3 |
| T-28 | Expense form category list | Only expense categories shown | FR-3.4 |
| T-29 | Filter by month and category | Only matching rows | FR-2.6, FR-3.6 |
| T-30 | Cancel delete confirmation | Row remains | FR-3.7 |
| T-31 | Search by note, category, and amount; search text containing `%` or `_` | Matches from every month; wildcards treated as plain text | FR-3.8 |
| T-32 | Undo a deletion | The same transaction is back, unchanged | FR-3.9 |
| T-33 | Sort by newest, oldest, highest, lowest | Order correct; equal entries stay newest first | FR-3.10 |
| T-34 | Line above the list | Number of entries and signed total match the rows shown | FR-3.10 |
| T-35 | "All" tab and Duplicate | Both types listed together; a copy is a second entry dated today | FR-2.5, FR-3.5, FR-3.11 |

### 3.3 Budget and Categories (Module 4)

| ID | Case | Expected | Traces |
|---|---|---|---|
| T-40 | First launch seeds categories | 7 expense + 5 income categories | FR-4.1 |
| T-41 | Create a custom category with an icon, then edit it | Visible with the new name and icon; duplicate names rejected | FR-4.2, FR-4.9 |
| T-42 | Delete, inspect, or move a category that has transactions | Delete reassigns to Other; usage counts every month; a move needs a category of the same type | FR-4.3, FR-4.10, FR-4.11 |
| T-43 | Set monthly limit for a category | Limit stored per `YYYY-MM` | FR-4.4 |
| T-44 | Overall budget | Equals sum of category limits | FR-4.5 |
| T-45 | Usage indicator | `spent / limit` matches transactions | FR-4.6 |
| T-46 | Spend above limit | Category flagged over budget | FR-4.7 |
| T-47 | Add expense crossing limit | Warning shown, save still possible | FR-4.8 |
| T-48 | Two limits for same category/month | Only one row (unique index) | FR-4.4 |
| T-49 | Copy last month's limits | Gaps filled, existing limits kept, number copied reported | FR-4.12 |

### 3.4 Reports (Module 5)

| ID | Case | Expected | Traces |
|---|---|---|---|
| T-50 | Monthly totals | Income, expense, balance correct | FR-5.1 |
| T-51 | Change period | Totals recompute for new month | FR-5.2 |
| T-52 | Bar chart data | One bar per category with correct values | FR-5.3 |
| T-53 | Trend chart data | Daily income/expense series correct | FR-5.4 |
| T-54 | Budget progress bars | Percentage matches T-45 | FR-5.5 |
| T-55 | Highest spending category | Correct category named | FR-5.6 |
| T-56 | ETB formatting | `1250.5` → `ETB 1,250.50` | FR-5.7 |
| T-57 | Empty month | Empty state, no crash | FR-5.8 |
| T-58 | Export to CSV | One month or everything, oldest first; commas, quotes, emoji, and formula-like notes survive | FR-5.10 |
| T-59 | Comparison with last month | Higher, lower, or about the same; hidden when last month had no spending | FR-5.9 |

### 3.5 Planning (Module 6)

| ID | Case | Expected | Traces |
|---|---|---|---|
| T-80 | Due dates for each frequency | Correct across month lengths, leap years, and the 31st | FR-6.1 |
| T-81 | Start a repeating entry in the past | Every date up to today is added once | FR-6.1, FR-6.2 |
| T-82 | Start one in the future, then open the app twice on the due date | Nothing before the date, exactly one entry after | FR-6.2 |
| T-83 | Pause, resume, change amount, stop | Missed dates skipped; earlier entries keep their amount and stay | FR-6.3 |
| T-84 | Goal progress | Percentage, remaining amount, and "reached" correct to the cent | FR-6.4 |
| T-85 | Create, edit, fund, and delete a goal | Saved amount adds up exactly and never goes below zero | FR-6.4, FR-6.5 |
| T-86 | Delete a category used by a repeating entry; rules of two users | Entry moves to Other; another user's rules are untouched | FR-4.3, FR-6.2 |

### 3.6 Non-Functional

| ID | Case | Expected | Traces |
|---|---|---|---|
| T-60 | Device in airplane mode | All features work | NFR-1 |
| T-61 | 1,000 transactions | Screens load under 1s | NFR-2 |
| T-62 | Kill and relaunch app | Data intact | NFR-4 |
| T-63 | Lint scan | No errors | NFR-7, NFR-9 |
| T-64 | TalkBack on icon buttons | Descriptions announced | NFR-6 |
| T-65 | Manifest check | No `INTERNET` permission | NFR-1, NFR-3 |
| T-66 | Update from database version 1 | Every row kept, built-in categories get their icon | NFR-4 |

## 4. Traceability Matrix

| Requirement | Test cases |
|---|---|
| FR-1.1–FR-1.4 | T-01, T-02, T-03, T-04, T-05, T-06, T-07 |
| FR-1.5–FR-1.7, FR-1.11 | T-08, T-09, T-10, T-11, T-12 |
| FR-1.8–FR-1.10 | T-13, T-14, T-15 |
| FR-1.12 | T-16, T-17 |
| FR-2.1–FR-2.7 | T-20, T-21, T-22, T-23, T-24, T-29 |
| FR-3.1–FR-3.7 | T-25, T-26, T-27, T-28, T-29, T-30 |
| FR-3.8–FR-3.11 | T-31, T-32, T-33, T-34, T-35 |
| FR-4.1–FR-4.12 | T-40 … T-49 |
| FR-5.1–FR-5.10 | T-50 … T-59 |
| FR-6.1–FR-6.5 | T-80 … T-86 |
| NFR-1, NFR-3 | T-60, T-65 |
| NFR-2 | T-61 |
| NFR-4 | T-62, T-66 |
| NFR-6, NFR-7, NFR-9 | T-17, T-63, T-64 |

## 5. Test Data

- **Demo account:** `demo@expensetracker.et` with a known seeded password, used by T-12.
- **Seed set:** one month of transactions spanning all expense categories, including one category
  deliberately over budget and one untouched category to exercise the empty-bar case, plus two
  repeating entries that start next month and two goals, one of them reached.
- **Edge values:** `0.01`, `999999.99`, a note with emoji, a transaction dated the last day of
  the month, and a transaction dated the first day of the month (boundary inclusion).

## 6. Entry and Exit Criteria

**Entry:** the app builds via `./gradlew assembleDebug`; the database schema is migrated to the
current version; test data is seeded.

**Exit:** all Must-have test cases pass; no Lint errors; no crash in a 15-minute manual session
covering sign-in → add transactions → set budgets → view reports → sign out.

## 7. Automation Map and Results

Every test case is covered by an automated test, a manual step, or both. A case counts as passed
only when its **Result** is recorded. Commands: `./gradlew test` (JVM),
`./gradlew connectedAndroidTest` (device/emulator), `./gradlew lint`.

**Legend:** ✅ pass · 🟡 partly verified (the rest is named in the row) · ⏳ pending.

**Run of 2026-12-15:** `./gradlew test` → **73 tests, 0 failures**; device suite on an Android
emulator (API 37, 1080 × 2400) → **72 tests, 0 failures**; `./gradlew lint` → **0 errors, 35
warnings**; `./gradlew assembleDebug` → **BUILD SUCCESSFUL**. "Emulator" below means the step was
also carried out on screen on that emulator. Nothing has been run on a physical phone or on the
oldest supported version (API 24) yet.

| Cases | Automated by | On screen | Result |
|---|---|---|---|
| T-01, T-02, T-06, T-07 | `AuthRepositoryTest`, `PasswordHasherTest` | registering, emulator | ✅ |
| T-03, T-04, T-05 | `AuthValidatorTest`, `AuthScreensTest` | - | ✅ |
| T-08, T-12 | `AuthScreensTest`, `AuthRepositoryTest` | emulator | ✅ |
| T-09, T-10 | `AuthRepositoryTest`, `AuthScreensTest` (unknown email) | - | ✅ |
| T-11, T-15 | - | emulator | ✅ |
| T-13, T-14 | `AuthRepositoryTest` | name shown on Dashboard after an edit | 🟡 on-screen step ⏳ |
| T-16 | `ThemeSettingTest`, `FeatureScreensTest` (switch to Dark and back) | every screen in both themes; Light overriding a dark phone, emulator | ✅ |
| T-17 | `ThemeColorsTest` | - | ✅ |
| T-20 to T-22, T-25, T-26, T-30 | `TransactionRepositoryTest`, `FeatureScreensTest` | swipe, cancel, delete, emulator | ✅ |
| T-23, T-27 | `AmountParserTest` | `0` and `1.005` rejected on the form, emulator | ✅ |
| T-24, T-28 | `TransactionRepositoryTest` | - | ✅ |
| T-29 | `TransactionRepositoryTest` (month, category, boundary days) | - | ✅ |
| T-31, T-32, T-35 | `TransactionRepositoryTest`, `FeatureScreensTest` | search, undo, duplicate, emulator | ✅ |
| T-33, T-34 | `TransactionSortTest` | emulator | ✅ |
| T-40 to T-42 | `TransactionRepositoryTest`, `CategoryRulesTest`, `FeatureScreensTest` | category screen, emulator | ✅ |
| T-43 to T-48 | `TransactionRepositoryTest`, `BudgetMathTest`, `DemoDataTest` | warning dialog, emulator | ✅ |
| T-49 | `TransactionRepositoryTest` | 5 limits copied into an empty month, emulator | ✅ |
| T-50 to T-55 | `TransactionRepositoryTest`, `ReportsMathTest`, `ChartScaleTest`, `DemoDataTest` | charts, emulator | ✅ |
| T-56 | `MoneyFormatterTest` | - | ✅ |
| T-57 | `ReportsMathTest`, `TransactionRepositoryTest` | empty states of a new account, emulator | ✅ |
| T-58 | `CsvWriterTest`, `TransactionRepositoryTest` | file saved through the picker and read back, emulator | ✅ |
| T-59 | `SpendingComparisonTest`, `MonthPeriodTest` | emulator | ✅ |
| T-60 | `ManifestTest` (no network permission) | signing in, the list, the form, the budget warning and signing out in airplane mode, emulator | ✅ |
| T-61 | `PerformanceTest` (1,000 rows, each query under 1 s) | scrolling on a phone | 🟡 scrolling ⏳ |
| T-62 | - | force-stop and relaunch, emulator | ✅ |
| T-63 | `./gradlew lint` | - | ✅ 0 errors, 35 warnings |
| T-64 | chart `contentDescription` summaries | TalkBack pass on a phone | ⏳ |
| T-65 | `ManifestTest` (no permissions, no backup, one exported activity) | - | ✅ |
| T-66 | `MigrationTest` | older build updated in place with its data, emulator | ✅ |
| T-80 | `RecurrenceTest` | - | ✅ |
| T-81 to T-83, T-86 | `PlanningRepositoryTest`, `FeatureScreensTest` (repeat from the form) | - | ✅ |
| T-84, T-85 | `GoalMathTest`, `PlanningRepositoryTest`, `FeatureScreensTest` | goal screen, emulator | ✅ |

Chart rendering is checked by the spoken summary and by eye, not by pixel comparison, as the
strategy above states.


## Bank message sync

Unit: `SmsParserTest`. Manual: see section "Tests" in `11-sms-sync.md`.
