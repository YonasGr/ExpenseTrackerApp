# 04 — Data Model

All data lives in a single on-device Room database (`expense_tracker.db`, version 1). Money is
stored as `DOUBLE` in ETB; dates are stored as epoch milliseconds (`Long`), the instant of local
midnight for a transaction date, and are formatted only at the UI boundary.

## 1. Entity–Relationship Diagram

```mermaid
erDiagram
    USER ||--o{ CATEGORY : owns
    USER ||--o{ TRANSACTION : records
    USER ||--o{ BUDGET : sets
    CATEGORY ||--o{ TRANSACTION : classifies
    CATEGORY ||--o{ BUDGET : limits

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
```

## 2. Table Definitions

> **Implementation notes.** Salt and hash are hex rather than Base64 because `java.util.Base64`
> needs API 26 and the app supports API 24. Room cannot declare SQL `CHECK` constraints, so the
> `type` / `amount` / `limitAmount` rules marked CHECK below are enforced by validators in the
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
| `colorHex` | TEXT | NOT NULL (e.g. `#4CAF50`) |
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

**Cascade note:** deleting a user removes their categories, transactions, and budgets. Deleting a
category is blocked while transactions reference it (FR-4.3): the app either refuses the delete or
reassigns those transactions to the default "Other" category of the same type.

## 3. Derived Values (not stored)

| Value | Formula |
|---|---|
| Period income | `SUM(amount) WHERE type = 'INCOME' AND date BETWEEN start AND end` |
| Period expense | `SUM(amount) WHERE type = 'EXPENSE' AND date BETWEEN start AND end` |
| Net balance | `periodIncome − periodExpense` |
| Category spent | `SUM(amount) WHERE categoryId = ? AND type = 'EXPENSE' AND month = ?` |
| Budget usage % | `categorySpent ÷ limitAmount × 100`, capped at 100 for display |
| Overall monthly budget | `SUM(limitAmount) WHERE yearMonth = ?` (FR-4.5) |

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
| | `renameCategory(id, name)` | `int` |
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
| `BudgetDao` | `upsertBudget(Budget)` | `long` |
| | `budgetsForMonth(userId, yearMonth)` | `LiveData<List<BudgetWithSpent>>` |
| | `budgetFor(userId, categoryId, yearMonth)` | `Budget?` |
| | `deleteBudget(Budget)` | `void` |

Aggregation queries return projection POJOs (`TypeTotal`, `CategoryTotal`, `DayTypeTotal`,
`BudgetWithSpent`) in `data/model`, rather than entities, so the UI never sums rows in a loop.
Summary queries return `LiveData` so every screen refreshes when data changes (AD-4). Method
names in the implementation differ slightly from the sketch above (`observe*` for LiveData).

> **Category rules as implemented.** `Other` (the default fallback) can be neither renamed nor
> deleted, so the reassignment target is always unambiguous. Names are unique per type ignoring
> case. Overall budget = the sum of the month's category limits; its "spent" counts only
> categories that have a limit.

## 5. Seeded Default Data

On first launch (FR-4.1), the app inserts categories for the new user:

| Type | Categories | Default color |
|---|---|---|
| EXPENSE | Food, Transport, Rent, Utilities, Health, Education, Other | distinct `#RRGGBB` per row |
| INCOME | Salary, Allowance, Gift, Freelance, Other | distinct `#RRGGBB` per row |

Each row is `isDefault = 1`. Default categories may be renamed but not deleted; the `Other`
category in each type cannot be deleted because it is the reassignment target.

## 6. Migrations and Versioning

- Schema version starts at `1`. Every schema change increments the version and ships an explicit
  `Migration` — destructive fallback (`fallbackToDestructiveMigration`) is not used, since losing
  user financial records is unacceptable.
- `exportSchema = true` keeps generated schemas under `app/schemas/` for review in pull requests.

## 7. Data Privacy

The database is private to the app sandbox on the device. No table is exported, no backup rule
uploads it, and no network permission is declared (NFR-1, NFR-3).
