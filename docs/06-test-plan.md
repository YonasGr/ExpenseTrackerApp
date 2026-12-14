# 06 — Test Plan

## 1. Objectives

Verify that every Must-have requirement in `02-requirements.md` behaves correctly, that data
survives app restarts, and that the app functions with no network connection.

## 2. Strategy

| Level | Tool | Runs on | Scope |
|---|---|---|---|
| Unit | JUnit 4 | JVM, no device | Validators, `MoneyFormatter`, `PasswordHasher`, date/period math, summary arithmetic |
| Instrumented (DAO) | JUnit + Room in-memory | Emulator/device | Insert/update/delete, aggregations, constraints, cascades |
| UI | Espresso | Emulator/device | Sign-in, registration, transaction CRUD, budget flow, report rendering |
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

### 3.3 Budget and Categories (Module 4)

| ID | Case | Expected | Traces |
|---|---|---|---|
| T-40 | First launch seeds categories | 7 expense + 5 income categories | FR-4.1 |
| T-41 | Create and rename custom category | Visible with new name | FR-4.2 |
| T-42 | Delete category that has transactions | Blocked or reassigned to Other | FR-4.3 |
| T-43 | Set monthly limit for a category | Limit stored per `YYYY-MM` | FR-4.4 |
| T-44 | Overall budget | Equals sum of category limits | FR-4.5 |
| T-45 | Usage indicator | `spent / limit` matches transactions | FR-4.6 |
| T-46 | Spend above limit | Category flagged over budget | FR-4.7 |
| T-47 | Add expense crossing limit | Warning shown, save still possible | FR-4.8 |
| T-48 | Two limits for same category/month | Only one row (unique index) | FR-4.4 |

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

### 3.5 Non-Functional

| ID | Case | Expected | Traces |
|---|---|---|---|
| T-60 | Device in airplane mode | All features work | NFR-1 |
| T-61 | 1,000 transactions | Screens load under 1s | NFR-2 |
| T-62 | Kill and relaunch app | Data intact | NFR-4 |
| T-63 | Lint scan | No errors | NFR-7, NFR-9 |
| T-64 | TalkBack on icon buttons | Descriptions announced | NFR-6 |
| T-65 | Manifest check | No `INTERNET` permission | NFR-1, NFR-3 |

## 4. Traceability Matrix

| Requirement | Test cases |
|---|---|
| FR-1.1–FR-1.4 | T-01, T-02, T-03, T-04, T-05, T-06, T-07 |
| FR-1.5–FR-1.7, FR-1.11 | T-08, T-09, T-10, T-11, T-12 |
| FR-1.8–FR-1.10 | T-13, T-14, T-15 |
| FR-2.1–FR-2.7 | T-20, T-21, T-22, T-23, T-24, T-29 |
| FR-3.1–FR-3.7 | T-25, T-26, T-27, T-28, T-29, T-30 |
| FR-4.1–FR-4.8 | T-40 … T-48 |
| FR-5.1–FR-5.8 | T-50 … T-57 |
| NFR-1, NFR-3 | T-60, T-65 |
| NFR-2 | T-61 |
| NFR-4 | T-62 |
| NFR-6, NFR-7, NFR-9 | T-63, T-64 |

## 5. Test Data

- **Demo account:** `demo@expensetracker.et` with a known seeded password, used by T-12.
- **Seed set:** one month of transactions spanning all expense categories, including one category
  deliberately over budget and one untouched category to exercise the empty-bar case.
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

**Legend:** ✅ pass · 🟡 partly verified (JVM logic green; the device/manual half is still open) ·
⏳ pending (needs a device or a manual pass). Device rows are blocked in the current environment:
no emulator/AVD is installed and `/dev/kvm` is absent, so `connectedAndroidTest` and the manual
checklist (`08-release-checklist.md` §2) must be run from Android Studio or a physical phone.

**Run of 2026-12-14 (JVM + static only):** `./gradlew test` → **51 tests, 0 failures**;
`./gradlew lint` → **0 errors, 19 warnings**; `./gradlew assembleDebug` and
`./gradlew assembleDebugAndroidTest` → **BUILD SUCCESSFUL** (instrumented sources compile).

| Cases | Automated by | Manual (see `08-release-checklist.md`) | Result |
|---|---|---|---|
| T-01, T-02, T-06, T-07 | `AuthRepositoryTest` (device); `PasswordHasherTest` (JVM) | - | 🟡 JVM hashing green; repository rows ⏳ device |
| T-03, T-04, T-05 | `AuthValidatorTest` (rules), `AuthScreensTest` (inline errors on screen) | - | 🟡 rules ✅ JVM; inline errors ⏳ device |
| T-08, T-12 | `AuthScreensTest`, `AuthRepositoryTest` | - | ⏳ device |
| T-09, T-10 | `AuthRepositoryTest`, `AuthScreensTest` (unknown email) | wrong password on screen | ⏳ device + manual |
| T-11, T-15 | - | relaunch signed in; Back after sign-out | ⏳ manual |
| T-13, T-14 | `AuthRepositoryTest` | name shown on Dashboard | ⏳ device + manual |
| T-20 to T-22, T-25, T-26, T-30 | `TransactionRepositoryTest` (save, edit, delete, order) | confirm dialogs, swipe | ⏳ device + manual |
| T-23, T-27 | `AmountParserTest` | inline error on the form | 🟡 rules ✅ JVM; inline errors ⏳ device |
| T-24, T-28 | `TransactionRepositoryTest` (type/category mismatch rejected) | form lists only matching categories | ⏳ device + manual |
| T-29 | `TransactionRepositoryTest` (month, category, boundary days) | filter UI | ⏳ device + manual |
| T-40 to T-42 | `TransactionRepositoryTest`, `CategoryRulesTest` | category screen | 🟡 rules ✅ JVM; delete/reassign ⏳ device |
| T-43 to T-48 | `TransactionRepositoryTest`, `BudgetMathTest`, `DemoDataTest` | warning dialog | 🟡 budget math ✅ JVM; storage + warning ⏳ device |
| T-50 to T-55 | `TransactionRepositoryTest`, `ReportsMathTest`, `ChartScaleTest`, `DemoDataTest` | charts look right | 🟡 math + scale ✅ JVM; charts seen by eye ⏳ manual |
| T-56 | `MoneyFormatterTest` | - | ✅ JVM |
| T-57 | `ReportsMathTest`, `TransactionRepositoryTest` | empty state on screen | 🟡 empty-month math ✅ JVM; empty state on screen ⏳ device |
| T-60 | - | airplane mode walkthrough | ⏳ manual |
| T-61 | `PerformanceTest` (1,000 rows, each query under 1 s) | scrolling feels smooth | ⏳ device + manual |
| T-62 | - | kill and relaunch | ⏳ manual |
| T-63 | `./gradlew lint` | - | ✅ 0 errors, 19 warnings |
| T-64 | chart `contentDescription` summaries | TalkBack pass | ⏳ manual |
| T-65 | `ManifestTest` (no permissions, no backup, one exported activity) | - | ✅ JVM |

Chart rendering is checked by the spoken summary and by eye, not by pixel comparison, as the
strategy above states.
