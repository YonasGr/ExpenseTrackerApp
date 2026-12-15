# 03 — System Design

## 1. Architecture Overview

The app uses a three-layer, offline-only architecture on a single device. There is no backend
and no network dependency; the Room database is the single source of truth.

```
        ┌─────────────────────────────────────────────┐
        │  Presentation (Activities, XML)      │
        │  RecyclerView adapters · Custom Canvas Views │
        └───────────────────────┬─────────────────────┘
                                │ observes LiveData
        ┌───────────────────────▼─────────────────────┐
        │  Domain / ViewModel (Java classes)          │
        │  validation · aggregation · currency format │
        └───────────────────────┬─────────────────────┘
                                │ calls DAO methods
        ┌───────────────────────▼─────────────────────┐
        │  Data (Room: Entities, DAOs, Database)      │
        │  SQLite on-device · hashing utility         │
        └─────────────────────────────────────────────┘
```

**Layer rules**
- The Presentation layer never touches a DAO directly; it goes through a ViewModel.
- The Domain layer holds no Android UI types and is unit-testable without a device.
- The Data layer is the only layer aware of SQL, Room annotations, and `SQLiteOpenHelper`-style
  migration concerns.
- No layer performs network I/O; `INTERNET` permission is not declared.

## 2. Module Breakdown

| Module | Java Package | Responsibility |
|---|---|---|
| Authentication & Profile | `auth` | Registration, sign-in, profile edit, session, password hashing |
| Income | `income` | Income CRUD, income list, income filters |
| Expense | `expense` | Expense CRUD, expense list, expense filters |
| Budget & Category | `budget` | Category CRUD, seeded defaults, per-category monthly limits |
| Reports & Summary | `reports` | Period selection, totals, month comparison, Canvas charts, budget progress, CSV export |
| Planning | `planning` | Repeating entries, their due dates, savings goals |
| Data | `data` | Room entities, DAOs, projections, database, repository |
| Shared UI | `ui` | Base activity, custom views, adapters, currency helper |

## 3. Package Layout

```
com.expensetracker/
├── ExpensetrackerApp.java        Application subclass; builds the Room database
├── auth/       LoginActivity, RegisterActivity, ProfileActivity, SessionManager, PasswordHasher
├── transaction/ TransactionListActivity, TransactionFormActivity, TransactionAdapter, view models,
│                TransactionSort, ListTotals
│                (one list and one form serve both income and expense, switched by type)
├── budget/     BudgetActivity, CategoryActivity, CategoryEditor, IconChoiceAdapter, adapters,
│               CategoryViewModel, BudgetMath, CategoryRules
├── reports/    DashboardActivity, ReportsActivity, SummaryViewModel, CategoryBarChartView,
│               TrendChartView, PeriodTotals, TrendBuilder, SpendingComparison, ComparisonText,
│               CsvWriter
├── planning/   RecurringActivity, GoalsActivity, adapters, PlanningViewModel, Recurrence, GoalMath
├── data/
│   ├── entity/      User, Category, Transaction, Budget, RecurringRule, Goal
│   ├── dao/         UserDao, CategoryDao, TransactionDao, BudgetDao, RecurringDao, GoalDao
│   ├── model/       EntryType, Frequency and query projections (TypeTotal, CategoryTotal,
│   │                CategoryUsage, BudgetWithSpent, TransactionExport, ...)
│   ├── AppDatabase.java, Migrations.java
│   ├── Repository.java           Accounts, categories, transactions, budgets, export
│   └── PlanningRepository.java   Repeating entries and goals
└── ui/         BaseActivity, BaseViewModel, MoneyFormatter, AmountParser, MonthPeriod,
                MonthSelectorView, InputDialog, CategoryIcons, LiveDataUtil, Navigator, ThemeSetting
```

> Dates are stored as plain `Long` epoch millis, so no `Room` type converters are needed. A
> single transaction list/form replaced the separate income and expense packages because the two
> differ only by type (see `docs/05-ui-design.md`).

## 4. Key Design Decisions

| # | Decision | Rationale |
|---|---|---|
| AD-1 | Room over raw `SQLiteOpenHelper` | Compile-time query verification and less boilerplate, while remaining fully offline. |
| AD-2 | Local accounts with PBKDF2WithHmacSHA256 + per-user salt | Satisfies registration/profile requirements with no network and no plaintext secrets. PBKDF2 is implemented over `HmacSHA256` because `SecretKeyFactory` PBKDF2WithHmacSHA256 requires API 26 (`minSdk` is 24); output is verified equal to the JCA implementation. |
| AD-3 | Custom `Canvas` views instead of a chart library | Avoids third-party dependencies and offline Gradle fetch problems. |
| AD-4 | LiveData-driven UI | Screens refresh automatically after inserts, edits, and deletes. |
| AD-5 | Overall budget derived by summing category limits | Keeps one source of truth and prevents divergent totals. |
| AD-6 | Single `MoneyFormatter` for ETB | Guarantees consistent formatting and centralises locale formatting rules. |
| AD-7 | Soft-delete via category reassignment | Prevents orphaned transactions when a category is removed. |
| AD-8 | Due repeating entries are added when a screen opens, not by a background job | Needs no permission, service, or extra library, and catches up on every missed date. The cost is that an entry appears when the app is next opened, not at midnight. |
| AD-9 | A repeating rule produces ordinary transactions | Lists, totals, budgets, search, and export need no special case, and each entry can be edited or deleted on its own. |
| AD-10 | Goals are kept apart from transactions | Saved money is a note to self. Counting it as spending would make the balance and the budgets wrong. |
| AD-11 | CSV export through the system file picker | The user chooses the place and the app needs no storage permission, so the manifest still requests none. |
| AD-12 | Categories store an icon name, not a drawable ID | Resource IDs change between builds; names stay valid in the database. An unknown name falls back to the plain label icon. |
| AD-13 | Dark theme through resource qualifiers (`values-night/`) on a DayNight theme | Every screen already takes its colors from `colors.xml`, so a second file with the same names restyles the whole app without touching layouts or code. The choice is applied with `AppCompatDelegate`, which redraws open screens at once. |

## 5. Runtime Flows

### 5.1 Sign-In (UC-2)

```mermaid
sequenceDiagram
    participant U as User
    participant L as LoginActivity
    participant VM as AuthViewModel
    participant R as Repository
    participant DB as Room (UserDao)
    U->>L: enter email + password
    L->>VM: signIn(email, password)
    VM->>R: findUserByEmail(email)
    R->>DB: SELECT * FROM users WHERE email = ?
    DB-->>R: User (salt, hash) or null
    R-->>VM: user
    VM->>VM: hash(password, salt) and compare
    VM-->>L: success / error
    L->>L: persist session, open Dashboard
```

### 5.2 Record an Expense (UC-3)

```mermaid
sequenceDiagram
    participant U as User
    participant F as TransactionFormActivity
    participant VM as ExpenseViewModel
    participant R as Repository
    participant DB as Room
    U->>F: enter amount, category, date
    F->>VM: saveExpense(input)
    VM->>VM: validate (non-empty, positive, category type)
    VM->>R: insertTransaction(tx)
    R->>DB: INSERT INTO transactions
    DB-->>R: newRowId
    R-->>VM: success
    VM->>R: budgetUsage(categoryId, month)
    R-->>VM: spent, limit
    VM-->>F: warn if spent > limit
    F->>U: finish and refresh list
```

### 5.3 Compute Monthly Summary (UC-6)

```mermaid
sequenceDiagram
    participant U as User
    participant RP as ReportsActivity
    participant VM as ReportsViewModel
    participant R as Repository
    participant DB as Room
    U->>RP: select month
    RP->>VM: loadSummary(yearMonth)
    VM->>R: totals(yearMonth)
    R->>DB: SELECT type, SUM(amount) ... GROUP BY type
    DB-->>R: income total, expense total
    R-->>VM: totals
    VM->>R: categoryTotals(yearMonth)
    R-->>VM: list of (category, sum)
    VM-->>RP: summary + chart data
    RP->>U: render totals, Canvas charts, progress bars
```

### 5.4 Add Due Repeating Entries (UC-9)

```mermaid
sequenceDiagram
    participant U as User
    participant A as BaseActivity
    participant P as PlanningRepository
    participant DB as Room
    U->>A: open any screen while signed in
    A->>P: postDue(userId, today) on a background thread
    P->>DB: begin transaction
    P->>DB: SELECT active rules WHERE nextDate <= today
    loop each rule, each date up to today
        P->>DB: INSERT INTO transactions
        P->>P: nextDate = Recurrence.next(...)
    end
    P->>DB: UPDATE nextDate, commit
    DB-->>A: LiveData refreshes lists and totals
```

Reading the rules and moving `nextDate` happen in one database transaction, so two screens opening
together cannot add the same entry twice. Months are counted from the start date: a rule that
begins on the 31st falls on the last day of shorter months and returns to the 31st afterwards.

### 5.5 Search and Sort the List (UC-11)

Search runs in SQL over notes, category names, and amounts, across all months; `%` and `_` typed by
the user are treated as ordinary characters. Sorting happens in memory on the rows already loaded
(`TransactionSort`), so changing the order needs no new query.

### 5.6 Export to CSV (UC-12)

`ReportsActivity` opens the system file picker, `SummaryViewModel` reads the rows on a background
thread, and `CsvWriter` turns them into text: UTF-8, ISO dates, amounts with two decimals and no
separator, oldest first. Notes that a spreadsheet would run as a formula (starting with `=`, `+`,
`-`, or `@`) get a leading apostrophe so they stay text.

## 6. Session Management

`SessionManager` wraps `SharedPreferences` and stores the signed-in user ID plus a lightweight
session flag. It deliberately stores **no** credential material. On sign-out, the stored user ID
is cleared and the back stack is emptied so Back cannot return to an authenticated screen.

The theme choice (`ThemeSetting`) lives in a separate preferences file, `settings`, because it
belongs to the device rather than to an account: it still applies on the sign-in screen and after
signing out. `ExpensetrackerApp.onCreate` applies it before any screen opens, so the app never
flashes the wrong theme on launch.

## 7. Error Handling Strategy

- Validation errors are shown inline against the offending field, never as a generic toast.
- Database writes return a result the ViewModel inspects; failures surface as a retryable message.
- Chart and report screens degrade to an empty state when a period has no data (FR-5.8).
- Destructive actions (delete transaction, category or goal, stop a repeating entry, move a
  category's transactions) require confirmation (FR-3.7). Deleting from the transaction list can
  also be undone for seven seconds (FR-3.9).
- A failed export reports that the file could not be written and leaves the app's data untouched.

## 8. Testing Hooks

- ViewModels are plain Java classes and are covered by local JUnit tests.
- The database supports an in-memory Room instance for fast DAO and aggregation tests.
- A demo/prefill helper (FR-1.11) seeds a known account so UI testing needs no manual setup.
