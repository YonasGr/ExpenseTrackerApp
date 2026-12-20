-- ============================================================================
-- ExTrack (ExpenseTrackerApp) — Canonical SQLite Database Schema
-- Database Name : expense_tracker.db
-- Schema Version: 2 (Room exportSchema = true)
-- Source of Truth:
--   - Java Entities : app/src/main/java/com/expensetracker/data/entity/*.java
--   - Room Snapshot : app/schemas/com.expensetracker.data.AppDatabase/2.json
--   - Migrations    : app/src/main/java/com/expensetracker/data/Migrations.java
-- ============================================================================

PRAGMA foreign_keys = ON;

-- ----------------------------------------------------------------------------
-- 1. users
-- Local user accounts. Credentials use PBKDF2WithHmacSHA256 (210,000 iterations)
-- with a 16-byte random hex salt. Deleting a user cascades to all owned rows.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `users` (
    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    `fullName` TEXT NOT NULL,
    `email` TEXT NOT NULL,
    `passwordSalt` TEXT NOT NULL,
    `passwordHash` TEXT NOT NULL,
    `createdAt` INTEGER NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS `index_users_email`
    ON `users` (`email`);

-- ----------------------------------------------------------------------------
-- 2. categories
-- Per-user income and expense categories. Seeded defaults + custom categories.
-- App-layer invariants:
--   - type IN ('INCOME', 'EXPENSE')
--   - iconKey added in schema v2 (DEFAULT '')
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `categories` (
    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    `userId` INTEGER NOT NULL,
    `name` TEXT NOT NULL,
    `type` TEXT NOT NULL,
    `colorHex` TEXT NOT NULL,
    `iconKey` TEXT NOT NULL DEFAULT '',
    `isDefault` INTEGER NOT NULL,
    FOREIGN KEY(`userId`) REFERENCES `users`(`id`)
        ON UPDATE NO ACTION ON DELETE CASCADE
);

CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_userId_name_type`
    ON `categories` (`userId`, `name`, `type`);

-- ----------------------------------------------------------------------------
-- 3. transactions
-- Single unified ledger for both INCOME and EXPENSE entries.
-- Foreign-key delete policy:
--   - userId     -> ON DELETE CASCADE  (account deletion removes all records)
--   - categoryId -> ON DELETE RESTRICT (app moves entries to 'Other' before
--                                       deleting a category)
-- App-layer invariants:
--   - type IN ('INCOME', 'EXPENSE')
--   - amount > 0
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `transactions` (
    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    `userId` INTEGER NOT NULL,
    `categoryId` INTEGER NOT NULL,
    `type` TEXT NOT NULL,
    `amount` REAL NOT NULL,
    `date` INTEGER NOT NULL,
    `note` TEXT,
    `createdAt` INTEGER NOT NULL,
    FOREIGN KEY(`userId`) REFERENCES `users`(`id`)
        ON UPDATE NO ACTION ON DELETE CASCADE,
    FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`)
        ON UPDATE NO ACTION ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS `index_transactions_userId_date`
    ON `transactions` (`userId`, `date`);

CREATE INDEX IF NOT EXISTS `index_transactions_categoryId`
    ON `transactions` (`categoryId`);

-- ----------------------------------------------------------------------------
-- 4. budgets
-- Per-category monthly spending limits. Overall monthly budget is derived as
-- SUM(limitAmount) for (userId, yearMonth).
-- App-layer invariants:
--   - yearMonth matches 'YYYY-MM'
--   - limitAmount > 0
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `budgets` (
    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    `userId` INTEGER NOT NULL,
    `categoryId` INTEGER NOT NULL,
    `yearMonth` TEXT NOT NULL,
    `limitAmount` REAL NOT NULL,
    FOREIGN KEY(`userId`) REFERENCES `users`(`id`)
        ON UPDATE NO ACTION ON DELETE CASCADE,
    FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`)
        ON UPDATE NO ACTION ON DELETE CASCADE
);

CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_userId_categoryId_yearMonth`
    ON `budgets` (`userId`, `categoryId`, `yearMonth`);

CREATE INDEX IF NOT EXISTS `index_budgets_categoryId`
    ON `budgets` (`categoryId`);

-- ----------------------------------------------------------------------------
-- 5. recurring_rules (Added in schema v2)
-- Schedules for repeating income/expenses. When nextDate <= today, the app
-- materializes transactions and advances nextDate.
-- App-layer invariants:
--   - type IN ('INCOME', 'EXPENSE')
--   - frequency IN ('DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY')
--   - amount > 0
--   - active IN (0, 1)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `recurring_rules` (
    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    `userId` INTEGER NOT NULL,
    `categoryId` INTEGER NOT NULL,
    `type` TEXT NOT NULL,
    `amount` REAL NOT NULL,
    `note` TEXT,
    `frequency` TEXT NOT NULL,
    `startDate` INTEGER NOT NULL,
    `nextDate` INTEGER NOT NULL,
    `active` INTEGER NOT NULL,
    FOREIGN KEY(`userId`) REFERENCES `users`(`id`)
        ON UPDATE NO ACTION ON DELETE CASCADE,
    FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`)
        ON UPDATE NO ACTION ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS `index_recurring_rules_userId_nextDate`
    ON `recurring_rules` (`userId`, `nextDate`);

CREATE INDEX IF NOT EXISTS `index_recurring_rules_categoryId`
    ON `recurring_rules` (`categoryId`);

-- ----------------------------------------------------------------------------
-- 6. goals (Added in schema v2)
-- Savings targets tracked per user.
-- App-layer invariants:
--   - targetAmount > 0
--   - savedAmount >= 0
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `goals` (
    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    `userId` INTEGER NOT NULL,
    `name` TEXT NOT NULL,
    `targetAmount` REAL NOT NULL,
    `savedAmount` REAL NOT NULL,
    `createdAt` INTEGER NOT NULL,
    FOREIGN KEY(`userId`) REFERENCES `users`(`id`)
        ON UPDATE NO ACTION ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS `index_goals_userId`
    ON `goals` (`userId`);
