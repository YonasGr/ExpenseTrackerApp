# 04 — Data Model

All data lives in a single on-device Room database (`expense_tracker.db`, version 2). Money is
stored as `DOUBLE` in ETB; dates are stored as epoch milliseconds (`Long`), the instant of local
midnight for a transaction date, and are formatted only at the UI boundary.

> **Public Single Source of Truth:** See [`docs/database/schema.sql`](./database/schema.sql) for the
> canonical SQLite DDL and [`docs/database/README.md`](./database/README.md) for the ER, schema
> relationship, and use-case diagrams.

## 1. Entity–Relationship Diagram

```mermaid
erDiagram
    USER ||--o{ CATEGORY : owns
    USER ||--o{ TRANSACTION : records
    USER ||--o{ BUDGET : sets
    CATEGORY ||--o{ TRANSACTION : classifies
    CATEGORY ||--o{ BUDGET : limits
    USER ||--o{ RECURRING_RULE : repeats
    CATEGORY ||--o{ RECURRING_RULE : classifies
    USER ||--o{ GOAL : "saves for"

    USER {
        long id PK
        string fullName
        string email UK
        string passwordSalt
        string passwordHash
        long createdAt
    }
    CATEGORY {
        long id PK
        long userId FK
        string name
        string type
        string colorHex
        string iconKey
        boolean isDefault
    }
    TRANSACTION {
        long id PK
        long userId FK
        long categoryId FK
        string type
        double amount
        long date
        string note
        long createdAt
    }
    BUDGET {
        long id PK
        long userId FK
        long categoryId FK
        string yearMonth
        double limitAmount
    }
    RECURRING_RULE {
        long id PK
        long userId FK
        long categoryId FK
        string type
        double amount
        string note
        string frequency
        long startDate
        long nextDate
        boolean active
    }
    GOAL {
        long id PK
        long userId FK
        string name
        double targetAmount
        double savedAmount
        long createdAt
    }
```

## 2. Table Definitions

> **Implementation notes.** Salt and hash are hex rather than Base64 because `java.util.Base64`
> needs API 26 and the app supports API 24. Room cannot declare SQL `CHECK` constraints, so the
> `type` / `frequency` / amount rules marked CHECK below are enforced by validators in the
> app layer instead.

### `users`
| Column | Type | Constraints |
|---|---|---|
| `id` | INTEGER | PRIMARY KEY AUTOINCREMENT |
| `fullName` | TEXT | NOT NULL |
| `email` | TEXT | NOT NULL, UNIQUE, indexed |
| `passwordSalt` | TEXT | NOT NULL (hex, 16 random bytes) |
| `passwordHash` | TEXT | NOT NULL (hex PBKDF2WithHmacSHA256, 210,000 iterations, 256-bit) |
| `createdAt` | INTEGER | NOT NULL (epoch millis) |

### `categories`
| Column | Type | Constraints |
|---|---|---|
| `id` | INTEGER | PRIMARY KEY AUTOINCREMENT |
| `userId` | INTEGER | NOT NULL, FK → `users.id`, ON DELETE CASCADE |
| `name` | TEXT | NOT NULL |
| `type` | TEXT | NOT NULL, CHECK in (`INCOME`, `EXPENSE`) |
| `colorHex` | TEXT | NOT NULL (e.g. `#4CAF50`); kept with the data, no longer shown in the design |
| `iconKey` | TEXT | NOT NULL, DEFAULT `''`; name of the chosen icon (e.g. `food`), empty for the plain label icon. Added in version 2 |
| `isDefault` | INTEGER | NOT NULL (0/1) |

Unique index on (`userId`, `name`, `type`).

### `transactions`
| Column | Type | Constraints |
|---|---|---|
| `id` | INTEGER | PRIMARY KEY AUTOINCREMENT |
| `userId` | INTEGER | NOT NULL, FK → `users.id`, ON DELETE CASCADE |
| `categoryId` | INTEGER | NOT NULL, FK → `categories.id`, ON DELETE RESTRICT |
| `type` | TEXT | NOT NULL, CHECK in (`INCOME`, `EXPENSE`) |
| `amount` | REAL | NOT NULL, CHECK > 0 |
| `date` | INTEGER | NOT NULL (epoch millis), indexed |
| `note` | TEXT | NULL |
| `createdAt` | INTEGER | NOT NULL |

Composite index on (`userId`, `date`) for list and summary queries.

### `budgets`
| Column | Type | Constraints |
|---|---|---|
| `id` | INTEGER | PRIMARY KEY AUTOINCREMENT |
| `userId` | INTEGER | NOT NULL, FK → `users.id`, ON DELETE CASCADE |
| `categoryId` | INTEGER | NOT NULL, FK → `categories.id`, ON DELETE CASCADE |
| `yearMonth` | TEXT | NOT NULL, format `YYYY-MM` |
| `limitAmount` | REAL | NOT NULL, CHECK > 0 |

Unique index on (`userId`, `categoryId`, `yearMonth`) — one limit per category per month.

### `recurring_rules` (added in version 2)
| Column | Type | Constraints |
|---|---|---|
| `id` | INTEGER | PRIMARY KEY AUTOINCREMENT |
| `userId` | INTEGER | NOT NULL, FK → `users.id`, ON DELETE CASCADE |
| `categoryId` | INTEGER | NOT NULL, FK → `categories.id`, ON DELETE CASCADE, indexed |
| `type` | TEXT | NOT NULL, CHECK in (`INCOME`, `EXPENSE`) |
| `amount` | REAL | NOT NULL, CHECK > 0 |
| `note` | TEXT | NULL |
| `frequency` | TEXT | NOT NULL, CHECK in (`DAILY`, `WEEKLY`, `MONTHLY`, `YEARLY`) |
| `startDate` | INTEGER | NOT NULL (epoch millis); the first occurrence, which also fixes the day of the month |
| `nextDate` | INTEGER | NOT NULL (epoch millis); the next occurrence not added yet |
| `active` | INTEGER | NOT NULL (0/1); 0 while paused |

Composite index on (`userId`, `nextDate`) for finding due rules. A rule is not linked to the
transactions it produced, so stopping it leaves them untouched.

### `goals` (added in version 2)
| Column | Type | Constraints |
|---|---|---|
| `id` | INTEGER | PRIMARY KEY AUTOINCREMENT |
| `userId` | INTEGER | NOT NULL, FK → `users.id`, ON DELETE CASCADE, indexed |
| `name` | TEXT | NOT NULL |
| `targetAmount` | REAL | NOT NULL, CHECK > 0 |
| `savedAmount` | REAL | NOT NULL, CHECK ≥ 0; may pass the target |
| `createdAt` | INTEGER | NOT NULL |

**Cascade note:** deleting a user removes everything they own. Deleting a category is blocked while
transactions reference it (FR-4.3), so the app first moves those transactions, and any repeating
entries, to the default "Other" category of the same type. Moving a category's entries without
deleting it (FR-4.11) does the same towards a category the user picks; both categories and their
budgets stay.

## 3. Derived Values (not stored)

| Value | Formula |
|---|---|
| Period income | `SUM(amount) WHERE type = 'INCOME' AND date BETWEEN start AND end` |
| Period expense | `SUM(amount) WHERE type = 'EXPENSE' AND date BETWEEN start AND end` |
| Net balance | `periodIncome − periodExpense` |
| Category spent | `SUM(amount) WHERE categoryId = ? AND type = 'EXPENSE' AND month = ?` |
| Budget usage % | `categorySpent ÷ limitAmount × 100`, capped at 100 for display |
| Overall monthly budget | `SUM(limitAmount) WHERE yearMonth = ?` (FR-4.5) |
| Category usage | `COUNT(*)` and `SUM(amount)` of its transactions over all months (FR-4.10) |
| Change against last month | `(spent − spentBefore) ÷ spentBefore × 100`; for the current month `spentBefore` stops at the same day (FR-5.9) |
| Goal progress % | `savedAmount ÷ targetAmount × 100`, rounded down and capped at 100 (FR-6.4) |

Overall budget is always computed, never stored, so it cannot drift from the per-category limits.

## 4. DAO Contracts

| DAO | Method | Returns |
|---|---|---|
| `UserDao` | `insertUser(User)` | `long` new id |
| | `findByEmail(String)` | `User?` |
| | `findById(long)` | `User?` |
| | `updateProfile(id, name, email)` | `int` rows |
| | `updatePassword(id, salt, hash)` | `int` rows |
| `CategoryDao` | `insertCategory(Category)` | `long` |
| | `categoriesByType(long userId, String type)` | `LiveData<List<Category>>` |
| | `edit(id, name, iconKey)` | `int` |
| | `observeUsage(userId, type)` | `LiveData<List<CategoryUsage>>` (entry count and total, unused categories included) |
| | `countTransactionsForCategory(long categoryId)` | `int` |
| | `deleteCategory(Category)` | `void` |
| `TransactionDao` | `insertTransaction(Transaction)` | `long` |
| | `updateTransaction(Transaction)` | `int` |
| | `deleteTransaction(Transaction)` | `void` |
| | `transactionsByPeriod(userId, start, end)` | `LiveData<List<TransactionWithCategory>>` |
| | `observeTotals(userId, start, end)` | `LiveData<List<TypeTotal>>` |
| | `observeExpenseByCategory(userId, start, end)` | `LiveData<List<CategoryTotal>>` (every expense category, zeros included) |
| | `observeDaily(userId, start, end)` | `LiveData<List<DayTypeTotal>>` |
| | `observeRecent(userId, start, end, limit)` | `LiveData<List<TransactionWithCategory>>` |
| | `expenseSum(userId, categoryId, start, end)` | `double` (budget warning check) |
| | `reassignCategory(fromId, toId)` | `int` rows |
| | `observeMatching(userId, pattern, amountPattern, type, categoryId)` | `LiveData<List<TransactionWithCategory>>` (search in every month) |
| | `observeExpenseTotal(userId, start, end)` | `LiveData<Double>` (month comparison) |
| | `exportRows(userId, start, end)` | `List<TransactionExport>`, oldest first |
| `BudgetDao` | `upsertBudget(Budget)` | `long` |
| | `copyLimits(userId, fromMonth, toMonth)` | `void`; skips categories that already have a limit |
| | `budgetsForMonth(userId, yearMonth)` | `LiveData<List<BudgetWithSpent>>` |
| | `budgetFor(userId, categoryId, yearMonth)` | `Budget?` |
| | `deleteBudget(Budget)` | `void` |
| `RecurringDao` | `insert(RecurringRule)`, `update(RecurringRule)` | `long` / `int` |
| | `observeAll(userId)` | `LiveData<List<RecurringWithCategory>>` |
| | `due(userId, today)` | `List<RecurringRule>` (active, `nextDate` up to today) |
| | `reassignCategory(fromId, toId)` | `int` rows |
| | `delete(userId, id)` | `int` |
| `GoalDao` | `insert(Goal)`, `edit(userId, id, name, target)` | `long` / `int` |
| | `observeAll(userId)` | `LiveData<List<Goal>>` |
| | `changeSaved(userId, id, change)` | `int`; rounds to cents, never below zero |
| | `delete(userId, id)` | `int` |

Aggregation queries return projection POJOs (`TypeTotal`, `CategoryTotal`, `DayTypeTotal`,
`BudgetWithSpent`) in `data/model`, rather than entities, so the UI never sums rows in a loop.
Summary queries return `LiveData` so every screen refreshes when data changes (AD-4). Method
names in the implementation differ slightly from the sketch above (`observe*` for LiveData).

> **Category rules as implemented.** `Other` (the default fallback) can be neither edited nor
> deleted, so the reassignment target is always unambiguous. Names are unique per type ignoring
> case. Overall budget = the sum of the month's category limits; its "spent" counts only
> categories that have a limit.

## 5. Seeded Default Data

On first launch (FR-4.1), the app inserts categories for the new user:

| Type | Categories | Icon |
|---|---|---|
| EXPENSE | Food, Transport, Rent, Utilities, Health, Education, Other | the name in lower case, e.g. `food` |
| INCOME | Salary, Allowance, Gift, Freelance, Other | the name in lower case, e.g. `salary` |

Each row is `isDefault = 1`. Default categories may be renamed or given another icon, but not
deleted; the `Other`
category in each type cannot be deleted because it is the reassignment target.

## 6. Migrations and Versioning

- The current schema version is `2`. Every schema change increments the version and ships an explicit
  `Migration` — destructive fallback (`fallbackToDestructiveMigration`) is not used, since losing
  user financial records is unacceptable.
- **Version 1 → 2** (`Migrations.FROM_1_TO_2`): adds `categories.iconKey` and fills it in for the
  built-in categories that still have their original name, then creates `recurring_rules` and
  `goals`. No existing row is removed or rewritten. `MigrationTest` upgrades a version 1 database
  and checks both the rows and the resulting schema.
- `exportSchema = true` keeps generated schemas under `app/schemas/` for review in pull requests.

## 7. Data Privacy

The database is private to the app sandbox on the device. No table is exported, no backup rule
uploads it, and no network permission is declared (NFR-1, NFR-3).


## Update: bank message sync (schema version 3)

`transactions` gains a nullable `smsRef TEXT` (the key of the bank text an entry came from) and an index on `(userId, smsRef)`. Migration `FROM_2_TO_3` adds both without touching existing rows. See `11-sms-sync.md`.
