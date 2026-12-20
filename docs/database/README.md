# ExTrack Database Architecture & Single Source of Truth

**Database:** `expense_tracker.db` (SQLite via AndroidX Room, **Schema Version 2**)  
**Canonical SQL DDL:** [`schema.sql`](./schema.sql)  
**Room Exported Snapshots:** [`1.json`](../../app/schemas/com.expensetracker.data.AppDatabase/1.json) · [`2.json`](../../app/schemas/com.expensetracker.data.AppDatabase/2.json)  
**Java Source of Truth:** [`AppDatabase.java`](../../app/src/main/java/com/expensetracker/data/AppDatabase.java) · [`Migrations.java`](../../app/src/main/java/com/expensetracker/data/Migrations.java)

---

## 1. Single Source of Truth & Governance

1. **Entities define the schema.** Every table and index originates in `com.expensetracker.data.entity.*` and is compiled into `AppDatabase` (`exportSchema = true`).
2. **Exported JSON + SQL stay in sync.** Room writes `app/schemas/com.expensetracker.data.AppDatabase/<version>.json`; [`docs/database/schema.sql`](./schema.sql) is the public, human-readable SQLite DDL mirror of the active version.
3. **Zero destructive fallbacks.** `AppDatabase` never calls `fallbackToDestructiveMigration()`. Every version bump requires an explicit `Migration` in `Migrations.java`, a committed `<version>.json`, an updated `schema.sql`, and a test in `MigrationTest`.
4. **Device-local state boundary.** Financial records live exclusively in `expense_tracker.db`. Device-local security and UI preferences (App PIN hash/salt, Biometric unlock toggle, Theme setting, and Notification preferences) live in scoped `SharedPreferences` keyed by `userId`.

---

## 2. Entity–Relationship (ER) Diagram

```mermaid
erDiagram
    USERS ||--o{ CATEGORIES : "owns (CASCADE)"
    USERS ||--o{ TRANSACTIONS : "records (CASCADE)"
    USERS ||--o{ BUDGETS : "sets (CASCADE)"
    USERS ||--o{ RECURRING_RULES : "schedules (CASCADE)"
    USERS ||--o{ GOALS : "tracks (CASCADE)"

    CATEGORIES ||--o{ TRANSACTIONS : "classifies (RESTRICT)"
    CATEGORIES ||--o{ BUDGETS : "caps (CASCADE)"
    CATEGORIES ||--o{ RECURRING_RULES : "templates (CASCADE)"

    USERS {
        INTEGER id PK
        TEXT fullName
        TEXT email UK
        TEXT passwordSalt
        TEXT passwordHash
        INTEGER createdAt
    }

    CATEGORIES {
        INTEGER id PK
        INTEGER userId FK
        TEXT name
        TEXT type
        TEXT colorHex
        TEXT iconKey
        INTEGER isDefault
    }

    TRANSACTIONS {
        INTEGER id PK
        INTEGER userId FK
        INTEGER categoryId FK
        TEXT type
        REAL amount
        INTEGER date
        TEXT note
        INTEGER createdAt
    }

    BUDGETS {
        INTEGER id PK
        INTEGER userId FK
        INTEGER categoryId FK
        TEXT yearMonth
        REAL limitAmount
    }

    RECURRING_RULES {
        INTEGER id PK
        INTEGER userId FK
        INTEGER categoryId FK
        TEXT type
        REAL amount
        TEXT note
        TEXT frequency
        INTEGER startDate
        INTEGER nextDate
        INTEGER active
    }

    GOALS {
        INTEGER id PK
        INTEGER userId FK
        TEXT name
        REAL targetAmount
        REAL savedAmount
        INTEGER createdAt
    }
```

---

## 3. Schema Relationship & Referential Integrity Diagram

This diagram shows the exact foreign-key columns, delete behaviors (`ON DELETE CASCADE` vs `ON DELETE RESTRICT`), unique constraints, and composite indexes used at query time.

```mermaid
flowchart LR
    U["users (PK: id, UK: email)"]
    C["categories (PK: id, UK: userId+name+type)"]
    T["transactions (PK: id, IDX: userId+date, IDX: categoryId)"]
    B["budgets (PK: id, UK: userId+categoryId+yearMonth)"]
    R["recurring_rules (PK: id, IDX: userId+nextDate, IDX: categoryId)"]
    G["goals (PK: id, IDX: userId)"]

    U -- "userId -> ON DELETE CASCADE" --> C
    U -- "userId -> ON DELETE CASCADE" --> T
    U -- "userId -> ON DELETE CASCADE" --> B
    U -- "userId -> ON DELETE CASCADE" --> R
    U -- "userId -> ON DELETE CASCADE" --> G

    C -- "categoryId -> ON DELETE RESTRICT" --> T
    C -- "categoryId -> ON DELETE CASCADE" --> B
    C -- "categoryId -> ON DELETE CASCADE" --> R
```

### Referential Integrity Rules
- **`users` → all child tables (`ON DELETE CASCADE`):** Deleting an account wipes all categories, transactions, budgets, recurring rules, and savings goals owned by that user.
- **`categories` → `transactions` (`ON DELETE RESTRICT`):** SQLite blocks deleting a category that still has transactions. Before deleting a category, `CategoryViewModel` / `Repository` reassigns its transactions to the user's default `"Other"` category of the same `EntryType`.
- **`recurring_rules` → `transactions` (decoupled by design):** When a rule is due, `PlanningRepository.postDue()` inserts a standard row into `transactions` and advances `nextDate`. Pausing or deleting a rule never deletes historical transactions.

---

## 4. Use Case Diagrams

### 4.1 Account, Security & Biometric Access

```mermaid
flowchart LR
    User(["Local User"])

    subgraph Auth["Account & Security Use Cases"]
        UC_Reg["Register Local Account (users)"]
        UC_Login["Sign In / Verify PBKDF2 Hash (users)"]
        UC_Demo["One-Tap Demo Seed (users + all tables)"]
        UC_Profile["Edit Profile / Email / Password (users)"]
        UC_Pin["Set / Verify App PIN (SharedPreferences)"]
        UC_Bio["Enable / Unlock with Biometrics (BiometricPrompt)"]
    end

    User --> UC_Reg
    User --> UC_Login
    User --> UC_Demo
    User --> UC_Profile
    User --> UC_Pin
    User --> UC_Bio
    UC_Bio -. "requires fallback" .-> UC_Pin
```

### 4.2 Ledger, Categories & Reporting

```mermaid
flowchart LR
    User(["Signed-In User"])

    subgraph Ledger["Ledger & Reporting Use Cases"]
        UC_AddTx["Record Income or Expense (transactions)"]
        UC_Filter["Search, Filter & Sort Ledger (transactions + categories)"]
        UC_Cat["Create / Rename / Reassign Category (categories)"]
        UC_Report["View Monthly Totals & Charts (transactions + budgets)"]
        UC_Export["Export Ledger to CSV (transactions + categories)"]
    end

    User --> UC_AddTx
    User --> UC_Filter
    User --> UC_Cat
    User --> UC_Report
    User --> UC_Export
    UC_AddTx -. "checks limit" .-> UC_Report
```

### 4.3 Budgets, Planning & Notifications

```mermaid
flowchart LR
    User(["Signed-In User"])
    App(["App Lifecycle / AlarmManager"])

    subgraph Planning["Budgeting, Planning & Notification Use Cases"]
        UC_Budget["Set Monthly Category Limit (budgets)"]
        UC_Warn["Dispatch Budget 80%/100% Alert (budgets + transactions)"]
        UC_Recur["Create / Pause / Stop Recurring Rule (recurring_rules)"]
        UC_Post["Auto-Post Due Recurring Entries (recurring_rules -> transactions)"]
        UC_Goal["Create & Fund Savings Goal (goals)"]
        UC_Daily["Daily Logging Reminder (NotificationPrefs)"]
    end

    User --> UC_Budget
    User --> UC_Recur
    User --> UC_Goal
    User --> UC_Daily
    App --> UC_Post
    UC_Post -. "notifies if posted > 0" .-> User
    UC_Budget -. "triggers on save" .-> UC_Warn
    UC_Warn --> User
```

---

## 5. Table & Index Reference

| Table | Primary Key | Foreign Keys | Indexes | App-Layer `CHECK` Invariants |
|---|---|---|---|---|
| `users` | `id` (auto) | — | `UNIQUE(email)` | Valid email format, non-empty name, PBKDF2 hex hash + 16B salt |
| `categories` | `id` (auto) | `userId → users.id` (`CASCADE`) | `UNIQUE(userId, name, type)` | `type IN ('INCOME', 'EXPENSE')` |
| `transactions` | `id` (auto) | `userId → users.id` (`CASCADE`), `categoryId → categories.id` (`RESTRICT`) | `INDEX(userId, date)`, `INDEX(categoryId)` | `type IN ('INCOME', 'EXPENSE')`, `amount > 0` |
| `budgets` | `id` (auto) | `userId → users.id` (`CASCADE`), `categoryId → categories.id` (`CASCADE`) | `UNIQUE(userId, categoryId, yearMonth)`, `INDEX(categoryId)` | `yearMonth` = `YYYY-MM`, `limitAmount > 0` |
| `recurring_rules` | `id` (auto) | `userId → users.id` (`CASCADE`), `categoryId → categories.id` (`CASCADE`) | `INDEX(userId, nextDate)`, `INDEX(categoryId)` | `type IN ('INCOME', 'EXPENSE')`, `frequency IN ('DAILY','WEEKLY','MONTHLY','YEARLY')`, `amount > 0`, `active IN (0,1)` |
| `goals` | `id` (auto) | `userId → users.id` (`CASCADE`) | `INDEX(userId)` | `targetAmount > 0`, `savedAmount >= 0` |

---

## 6. Migration & Scaling Playbook

- **Version 1 → Version 2 (`Migrations.FROM_1_TO_2`):**
  1. Added `categories.iconKey` (`TEXT NOT NULL DEFAULT ''`) and backfilled built-in category icon keys.
  2. Created `recurring_rules` with `(userId, nextDate)` and `(categoryId)` indexes.
  3. Created `goals` with `(userId)` index.
- **When scaling to Version 3+:**
  1. Update `@Database(version = N)` in `AppDatabase.java` and entity classes.
  2. Add `Migration FROM_(N-1)_TO_N` in `Migrations.java` and register it on `Room.databaseBuilder(...)`.
  3. Build once so Room exports `app/schemas/com.expensetracker.data.AppDatabase/N.json`.
  4. Update [`docs/database/schema.sql`](./schema.sql) and this document, and add a migration test in `MigrationTest`.
