package com.expensetracker;

import android.app.Application;
import android.content.Context;
import android.util.Log;

import com.expensetracker.auth.SessionManager;
import com.expensetracker.auth.AppPinLockState;
import com.expensetracker.data.AppDatabase;
import com.expensetracker.data.PlanningRepository;
import com.expensetracker.data.Repository;
import com.expensetracker.notifications.AppNotifier;
import com.expensetracker.notifications.NotificationChannels;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.ThemeSetting;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Application entry point; owns the objects every screen shares. */
public class ExpensetrackerApp extends Application {

    private static final String TAG = "ExpensetrackerApp";

    private ExecutorService ioExecutor;
    private Repository repository;
    private PlanningRepository planningRepository;
    private SessionManager sessionManager;

    @Override
    public void onCreate() {
        super.onCreate();
        ThemeSetting.apply(this);
        NotificationChannels.register(this);
        ioExecutor = Executors.newFixedThreadPool(2);
        repository = new Repository(AppDatabase.getInstance(this));
        planningRepository = new PlanningRepository(AppDatabase.getInstance(this));
        sessionManager = new SessionManager(this);

        ioExecutor.execute(() -> {
            try {
                repository.ensureDemoAccount();
                repository.seedDemoDataIfEmpty();
            } catch (RuntimeException e) {
                Log.w(TAG, "Could not prepare the demo account", e);
            }
        });
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            AppPinLockState.lock();
        }
    }

    public static ExpensetrackerApp from(Context context) {
        return (ExpensetrackerApp) context.getApplicationContext();
    }

    /** Background threads for database and hashing work; never block the main thread. */
    public ExecutorService getIoExecutor() {
        return ioExecutor;
    }

    public Repository getRepository() {
        return repository;
    }

    public PlanningRepository getPlanningRepository() {
        return planningRepository;
    }

    /** Adds the signed-in user's recurring entries that have fallen due (FR-6.2). */
    public void postDueEntries() {
        long userId = sessionManager.getUserId();
        ioExecutor.execute(() -> {
            try {
                int posted = planningRepository.postDue(userId, Dates.today());
                if (posted > 0) {
                    AppNotifier.notifyRecurringPosted(this, userId, posted);
                }
            } catch (RuntimeException e) {
                Log.w(TAG, "Could not add recurring entries", e);
            }
        });
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }
}
