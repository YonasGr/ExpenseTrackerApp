package com.expensetracker.data;

import androidx.annotation.NonNull;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

/** Schema upgrades. Each one keeps every existing row (data model, section 6). */
public final class Migrations {

    /** Adds the key that links an entry to the bank text it came from. */
    public static final Migration FROM_2_TO_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `smsRef` TEXT");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_userId_smsRef` "
                    + "ON `transactions` (`userId`, `smsRef`)");
        }
    };

    /** Adds category icons, recurring rules and savings goals. */
    public static final Migration FROM_1_TO_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `categories` ADD COLUMN `iconKey` TEXT NOT NULL DEFAULT ''");
            // Built-in categories get their icon; a renamed or custom one can be given one later.
            db.execSQL("UPDATE `categories` SET `iconKey` = LOWER(`name`) WHERE `isDefault` = 1 "
                    + "AND `name` IN ('Food', 'Transport', 'Rent', 'Utilities', 'Health', "
                    + "'Education', 'Salary', 'Allowance', 'Gift', 'Freelance', 'Other')");

            db.execSQL("CREATE TABLE IF NOT EXISTS `recurring_rules` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`userId` INTEGER NOT NULL, `categoryId` INTEGER NOT NULL, "
                    + "`type` TEXT NOT NULL, `amount` REAL NOT NULL, `note` TEXT, "
                    + "`frequency` TEXT NOT NULL, `startDate` INTEGER NOT NULL, "
                    + "`nextDate` INTEGER NOT NULL, `active` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`userId`) REFERENCES `users`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE , "
                    + "FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE )");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_rules_userId_nextDate` "
                    + "ON `recurring_rules` (`userId`, `nextDate`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_rules_categoryId` "
                    + "ON `recurring_rules` (`categoryId`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `goals` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`userId` INTEGER NOT NULL, `name` TEXT NOT NULL, "
                    + "`targetAmount` REAL NOT NULL, `savedAmount` REAL NOT NULL, "
                    + "`createdAt` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`userId`) REFERENCES `users`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE )");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_userId` ON `goals` (`userId`)");
        }
    };

    private Migrations() {
    }
}
