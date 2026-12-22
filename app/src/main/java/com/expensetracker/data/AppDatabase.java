package com.expensetracker.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.expensetracker.data.dao.BudgetDao;
import com.expensetracker.data.dao.CategoryDao;
import com.expensetracker.data.dao.GoalDao;
import com.expensetracker.data.dao.RecurringDao;
import com.expensetracker.data.dao.TransactionDao;
import com.expensetracker.data.dao.UserDao;
import com.expensetracker.data.entity.Budget;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Goal;
import com.expensetracker.data.entity.RecurringRule;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.entity.User;

/**
 * The single on-device database. Schema changes must bump {@code version} and ship an explicit
 * migration; destructive fallback is never used because it would erase financial records.
 */
@Database(
        entities = {User.class, Category.class, Transaction.class, Budget.class,
                RecurringRule.class, Goal.class},
        version = 3,
        exportSchema = true)
public abstract class AppDatabase extends RoomDatabase {

    public static final String NAME = "expense_tracker.db";

    private static volatile AppDatabase instance;

    public abstract UserDao userDao();

    public abstract CategoryDao categoryDao();

    public abstract TransactionDao transactionDao();

    public abstract BudgetDao budgetDao();

    public abstract RecurringDao recurringDao();

    public abstract GoalDao goalDao();

    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(), AppDatabase.class, NAME)
                            .addMigrations(Migrations.FROM_1_TO_2, Migrations.FROM_2_TO_3)
                            .build();
                }
            }
        }
        return instance;
    }
}
