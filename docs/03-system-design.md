# 03 — System Design

## 1. Architecture Overview

The app uses a three-layer, offline-only architecture on a single device. There is no backend
and no network dependency; the Room database is the single source of truth.

```
        ┌─────────────────────────────────────────────┐
        │  Presentation (Activities, Fragments, XML)  │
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
| Reports & Summary | `reports` | Period selection, totals, Canvas charts, budget progress |
| Data | `data` | Room entities, DAOs, projections, database, repository |
| Shared UI | `ui` | Base activity, custom views, adapters, currency helper |

## 3. Package Layout

```
com.expensetracker/
├── ExpensetrackerApp.java        Application subclass; builds the Room database
├── auth/       LoginActivity, RegisterActivity, ProfileActivity, SessionManager, PasswordHasher
├── transaction/ TransactionListActivity, TransactionFormActivity, TransactionAdapter, view models
│                (one list and one form serve both income and expense, switched by type)
├── budget/     BudgetActivity, CategoryActivity, adapters, CategoryViewModel, BudgetMath, CategoryRules
├── reports/    DashboardActivity, ReportsActivity, SummaryViewModel, CategoryBarChartView,
│               TrendChartView, PeriodTotals, TrendBuilder
├── data/
│   ├── entity/      User, Category, Transaction, Budget
│   ├── dao/         UserDao, CategoryDao, TransactionDao, BudgetDao
│   ├── model/       EntryType and query projections (TypeTotal, CategoryTotal, BudgetWithSpent, ...)
│   ├── AppDatabase.java
│   └── Repository.java
└── ui/         BaseActivity, BaseViewModel, MoneyFormatter, AmountParser, MonthPeriod,
                MonthSelectorView, InputDialog, LiveDataUtil, Navigator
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

## 6. Session Management

`SessionManager` wraps `SharedPreferences` and stores the signed-in user ID plus a lightweight
session flag. It deliberately stores **no** credential material. On sign-out, the stored user ID
is cleared and the back stack is emptied so Back cannot return to an authenticated screen.

## 7. Error Handling Strategy

- Validation errors are shown inline against the offending field, never as a generic toast.
- Database writes return a result the ViewModel inspects; failures surface as a retryable message.
- Chart and report screens degrade to an empty state when a period has no data (FR-5.8).
- Destructive actions (delete transaction/category) require confirmation (FR-3.7).

## 8. Testing Hooks

- ViewModels are plain Java classes and are covered by local JUnit tests.
- The database supports an in-memory Room instance for fast DAO and aggregation tests.
- A demo/prefill helper (FR-1.11) seeds a known account so UI testing needs no manual setup.
