package com.expensetracker.ui;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.data.Repository;

/** Common plumbing for feature ViewModels: the repository, the signed-in user, background work. */
public abstract class BaseViewModel extends AndroidViewModel {

    private static final String TAG = "BaseViewModel";

    protected final ExpensetrackerApp app;
    protected final Repository repository;

    protected BaseViewModel(@NonNull Application application) {
        super(application);
        app = ExpensetrackerApp.from(application);
        repository = app.getRepository();
    }

    protected long userId() {
        return app.getSessionManager().getUserId();
    }

    /** Runs {@code task} off the main thread; an unexpected failure is logged, not fatal. */
    protected void background(Runnable task) {
        app.getIoExecutor().execute(() -> {
            try {
                task.run();
            } catch (RuntimeException e) {
                Log.e(TAG, "Background task failed", e);
            }
        });
    }
}
