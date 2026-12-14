package com.expensetracker;

import android.app.Application;
import android.content.Context;
import android.util.Log;

import com.expensetracker.auth.SessionManager;
import com.expensetracker.data.AppDatabase;
import com.expensetracker.data.Repository;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Application entry point; owns the objects every screen shares. */
public class ExpensetrackerApp extends Application {

    private static final String TAG = "ExpensetrackerApp";

    private ExecutorService ioExecutor;
    private Repository repository;
    private SessionManager sessionManager;

    @Override
    public void onCreate() {
        super.onCreate();
        ioExecutor = Executors.newFixedThreadPool(2);
        repository = new Repository(AppDatabase.getInstance(this));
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

    public SessionManager getSessionManager() {
        return sessionManager;
    }
}
