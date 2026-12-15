# 02 — Software Requirements Specification

Requirement IDs are stable and are referenced by the test plan (`06-test-plan.md`).
Priority uses MoSCoW: **M** = Must, **S** = Should, **C** = Could.

## 1. Actors

| Actor | Description |
|---|---|
| Guest | Unauthenticated app user; may register or sign in. |
| Registered User | Authenticated user; owns transactions, categories, budgets, repeating entries, and goals. |
| System | The app itself: validation, aggregation, persistence, and presentation. |

## 2. Functional Requirements

### 2.1 Module 1 — User Registration and Profile Management

| ID | Requirement | Priority |
|---|---|---|
| FR-1.1 | The system shall allow a guest to register with full name, email, and password. | M |
| FR-1.2 | The system shall reject registration when the email is already registered or any field is empty. | M |
| FR-1.3 | The system shall validate email format and require a password of at least 8 characters. | M |
| FR-1.4 | The system shall store passwords as PBKDF2WithHmacSHA256 hashes using a random per-user salt; plaintext passwords shall never be persisted. | M |
| FR-1.5 | The system shall authenticate a registered user by email and password. | M |
| FR-1.6 | The system shall reject sign-in when credentials do not match, without revealing which field was wrong. | M |
| FR-1.7 | The system shall persist the signed-in session so the user is not asked to log in on every launch. | S |
| FR-1.8 | The system shall let a user view and edit profile fields (full name, email). | M |
| FR-1.9 | The system shall let a user change their password after confirming the current password. | S |
| FR-1.10 | The system shall let a user sign out, returning to the login screen. | M |
| FR-1.11 | The system shall provide a demo/prefill helper that fills the sign-in form with a seeded test account in one tap. | S |
| FR-1.12 | The system shall offer a light and a dark theme, follow the phone's dark theme setting by default, and let the user choose light, dark, or automatic; the choice is kept on the device. | S |

### 2.2 Module 2 — Income Management

| ID | Requirement | Priority |
|---|---|---|
| FR-2.1 | The system shall allow a user to create an income entry with amount, category, date, and optional note. | M |
| FR-2.2 | The system shall allow a user to edit or delete an existing income entry. | M |
| FR-2.3 | The system shall reject an income amount that is empty, non-numeric, zero, or negative. | M |
| FR-2.4 | The system shall restrict income categories to income-typed categories. | M |
| FR-2.5 | The system shall list income entries in reverse-chronological order. | M |
| FR-2.6 | The system shall allow a user to filter income entries by month and category. | S |
| FR-2.7 | The system shall support income sources such as salary, allowance, gift, and freelance. | M |

### 2.3 Module 3 — Expense Management

| ID | Requirement | Priority |
|---|---|---|
| FR-3.1 | The system shall allow a user to create an expense with amount, category, date, and optional note. | M |
| FR-3.2 | The system shall allow a user to edit or delete an existing expense. | M |
| FR-3.3 | The system shall reject an expense amount that is empty, non-numeric, zero, or negative. | M |
| FR-3.4 | The system shall restrict expense categories to expense-typed categories. | M |
| FR-3.5 | The system shall list expense entries in reverse-chronological order. | M |
| FR-3.6 | The system shall allow a user to filter expenses by month and category. | S |
| FR-3.7 | The system shall ask for confirmation before deleting a transaction. | M |
| FR-3.8 | The system shall let a user search transactions by note, category name, or amount across every month. *(Income and expenses.)* | S |
| FR-3.9 | The system shall let a user undo a deletion made from the transaction list for a few seconds afterwards. *(Income and expenses.)* | S |
| FR-3.10 | The system shall let a user sort the transaction list by newest, oldest, highest, or lowest amount, and shall show the number of entries listed and their total. *(Income and expenses.)* | C |
| FR-3.11 | The system shall let a user start a new transaction as a copy of an existing one, dated today. *(Income and expenses.)* | C |

### 2.4 Module 4 — Budget and Category Management

| ID | Requirement | Priority |
|---|---|---|
| FR-4.1 | The system shall seed default categories (expense: Food, Transport, Rent, Utilities, Health, Education, Other; income: Salary, Allowance, Gift, Freelance, Other) on first run. | M |
| FR-4.2 | The system shall allow a user to create, rename, and delete custom categories. | S |
| FR-4.3 | The system shall reject deletion of a category that has transactions, or reassign those transactions to "Other". *(Chosen: reassign to the same type's "Other"; see `Repository.deleteCategory`.)* | M |
| FR-4.4 | The system shall allow a user to set a monthly limit for each expense category. | M |
| FR-4.5 | The system shall derive the overall monthly budget as the sum of category limits. | M |
| FR-4.6 | The system shall display budget usage per category (spent vs. limit) for the selected month. | M |
| FR-4.7 | The system shall flag a category as over budget when spending exceeds its limit. | M |
| FR-4.8 | The system shall alert the user when adding an expense would exceed the category limit for that month. | S |
| FR-4.9 | The system shall let a user choose an icon for a category from a fixed set. | S |
| FR-4.10 | The system shall show how many transactions each category has and their total, and open the list of them. | S |
| FR-4.11 | The system shall let a user move all transactions of one category to another category of the same type, after confirmation. | S |
| FR-4.12 | The system shall let a user copy the previous month's limits into the selected month without replacing limits that are already set. | C |

### 2.5 Module 5 — Reports and Financial Summary

| ID | Requirement | Priority |
|---|---|---|
| FR-5.1 | The system shall show total income, total expense, and net balance for a selected period. | M |
| FR-5.2 | The system shall let the user select the period (current month by default; month picker). | M |
| FR-5.3 | The system shall render a custom `Canvas` bar chart of spending per category. | M |
| FR-5.4 | The system shall render a custom `Canvas` line or bar chart of income vs. expense over time. | S |
| FR-5.5 | The system shall render `ProgressBar` indicators of budget usage per category. | M |
| FR-5.6 | The system shall show the highest-spending category for the period. | C |
| FR-5.7 | The system shall format and display every monetary value as ETB via one shared currency helper. | M |
| FR-5.8 | The system shall present an empty state when the selected period has no transactions. | M |
| FR-5.9 | The system shall compare the month's spending with the previous month; for the current month, only up to the same day. | C |
| FR-5.10 | The system shall export one month or all transactions to a CSV file in a location the user picks. | S |

### 2.6 Module 6 — Planning

| ID | Requirement | Priority |
|---|---|---|
| FR-6.1 | The system shall let a user repeat a new income or expense every day, week, month, or year. | S |
| FR-6.2 | The system shall add each repeating entry as an ordinary transaction once it falls due, including dates missed while the app was closed, and never twice. | S |
| FR-6.3 | The system shall let a user pause, resume, change the amount of, or stop a repeating entry without altering transactions already added. | S |
| FR-6.4 | The system shall let a user create, edit, and delete savings goals with a name and a target amount, and shall show progress towards each. | C |
| FR-6.5 | The system shall let a user add money to a goal or take it out; goals shall never change the balance or the reports. | C |

## 3. Non-Functional Requirements

| ID | Requirement | Priority |
|---|---|---|
| NFR-1 | **Offline:** All features shall work with no network connection; no network permission is requested. | M |
| NFR-2 | **Performance:** Screen data loads within 1 second for 1,000 stored transactions. | M |
| NFR-3 | **Privacy:** Data stays on-device; passwords are salted and hashed; no analytics or telemetry. | M |
| NFR-4 | **Reliability:** Data shall persist across app restarts and survive process death. | M |
| NFR-5 | **Usability:** Every screen shall be operable with one hand; primary actions reachable at the bottom. | S |
| NFR-6 | **Accessibility:** Tappable targets at least 48dp; content descriptions on icon-only controls; text contrast at least 4.5:1 in both themes. | S |
| NFR-7 | **Maintainability:** Java organized by feature package; no class exceeding ~400 lines. | S |
| NFR-8 | **Portability:** Shall run on `minSdk 24` (Android 7.0) through `targetSdk 34`. | M |
| NFR-9 | **Consistency:** All user-visible text in `strings.xml`; all colors and dimensions in resource files. | M |

## 4. Use Cases

### UC-1 Register Account
**Actor:** Guest · **Priority:** M · **Traces:** FR-1.1–FR-1.4
- **Precondition:** App is open on the login screen; the user is not signed in.
- **Main flow:** User taps Register → enters name, email, password → System validates → System
  creates the hashed credential record and the user profile → System signs the user in → Dashboard.
- **Alternate:** Email already exists → System shows "Email already registered" and stays on the form.
- **Alternate:** Password shorter than 8 characters → inline error, no account created.

### UC-2 Sign In
**Actor:** Guest · **Priority:** M · **Traces:** FR-1.5, FR-1.6, FR-1.7, FR-1.11
- **Precondition:** At least one account exists.
- **Main flow:** User enters email and password (or taps the demo prefill helper) → System verifies
  the salted hash → System persists the session → Dashboard.
- **Alternate:** Credentials do not match → System shows "Invalid email or password", stays on screen.

### UC-3 Record an Expense
**Actor:** Registered User · **Priority:** M · **Traces:** FR-3.1, FR-3.3, FR-3.4, FR-3.5
- **Precondition:** The user is signed in.
- **Main flow:** Tap Add → choose Expense → enter amount, category, date, note → Save → System
  validates and inserts → transaction list refreshes → dashboard totals update.
- **Alternate:** Invalid amount → inline error, nothing saved.
- **Alternate:** Expense would exceed the category limit → System warns; the user may confirm or cancel (FR-4.8).

### UC-4 Record Income
**Actor:** Registered User · **Priority:** M · **Traces:** FR-2.1–FR-2.4
- **Main flow:** Tap Add → choose Income → enter amount, category, date, note → Save → System
  validates and inserts → lists and totals refresh.

### UC-5 Set a Monthly Category Budget
**Actor:** Registered User · **Priority:** M · **Traces:** FR-4.4, FR-4.5
- **Main flow:** User opens Budget → selects a month and category → enters a limit in ETB → Save →
  System stores the limit → overall budget and usage indicators recalculate.

### UC-6 Review Monthly Summary and Reports
**Actor:** Registered User · **Priority:** M · **Traces:** FR-5.1–FR-5.5, FR-5.7, FR-5.8
- **Main flow:** Dashboard shows income, expense, and balance → user taps Reports → picks a month →
  System renders per-category bar chart, income-vs-expense chart, and budget progress indicators.
- **Alternate:** No transactions in the period → System shows an empty state instead of charts.

### UC-7 Manage Profile
**Actor:** Registered User · **Priority:** M/S · **Traces:** FR-1.8–FR-1.10, FR-1.12
- **Main flow:** Profile → edit name or email → Save → System updates the profile.
- **Alternate:** Password change → confirm current password → set a new hash (FR-1.9).
- **Alternate:** Sign out (FR-1.10) → session cleared → Login screen.
- **Alternate:** Appearance → Automatic, Light, or Dark (FR-1.12) → every screen is redrawn in that
  theme at once, and the choice still applies after signing out or restarting.

### UC-8 Manage Categories
**Actor:** Registered User · **Priority:** S · **Traces:** FR-4.2, FR-4.3, FR-4.9–FR-4.11
- **Main flow:** User opens Categories → taps **+** → enters a name and picks an icon → Save → the
  category is listed with its number of entries and total.
- **Alternate:** Tap a category → view its transactions, edit its name and icon, move its
  transactions to another category, or delete it.
- **Alternate:** Name already used for that type → inline error, nothing saved.
- **Alternate:** "Other" → its name and icon are fixed and it cannot be deleted, because it
  receives the transactions of deleted categories. The remaining default categories can be edited
  but not deleted.

### UC-9 Repeat a Regular Entry
**Actor:** Registered User, System · **Priority:** S · **Traces:** FR-6.1–FR-6.3
- **Main flow:** User fills in a new transaction → chooses how often it repeats → the form says how
  many entries are added now and when the next one follows → Save.
- **Later:** User opens the app on or after the due date → System adds every entry that has fallen
  due → lists and totals refresh.
- **Alternate:** Repeating → tap an entry → pause or resume it, change its amount, or stop it. Dates
  missed while paused are skipped.

### UC-10 Save Towards a Goal
**Actor:** Registered User · **Priority:** C · **Traces:** FR-6.4, FR-6.5
- **Main flow:** Goals → **+** → name and target → Save → tap the goal → Add money → progress updates.
- **Alternate:** Taking out more than is saved → inline error, nothing changes.

### UC-11 Find and Correct a Transaction
**Actor:** Registered User · **Priority:** S · **Traces:** FR-3.8–FR-3.11
- **Main flow:** Search → type part of a note, a category, or an amount → matches from every month
  are listed → tap one → edit, duplicate, or delete it.
- **Alternate:** Deleted from the list by mistake → tap Undo → the same transaction is back.

### UC-12 Export Transactions
**Actor:** Registered User · **Priority:** S · **Traces:** FR-5.10
- **Main flow:** Reports → Export to CSV → this month or all transactions → pick a place in the
  system file picker → System writes the file and says how many transactions it holds.
- **Alternate:** The file cannot be written → System says so; nothing in the app changes.

## 5. Requirement-to-Module Matrix

| Module | Functional Requirements | Use Cases |
|---|---|---|
| 1. Registration & Profile | FR-1.x | UC-1, UC-2, UC-7 |
| 2. Income | FR-2.x | UC-4 |
| 3. Expense | FR-3.x | UC-3, UC-11 |
| 4. Budget & Category | FR-4.x | UC-5, UC-8 |
| 5. Reports & Summary | FR-5.x | UC-6, UC-12 |
| 6. Planning | FR-6.x | UC-9, UC-10 |

## 6. Out of Scope

Bank/payment integration, cloud sync and backup, reminders and notifications, multi-currency,
biometric locking, PDF export, importing files, and multi-user accounts. See
`07-project-plan.md` § Future Enhancements.
