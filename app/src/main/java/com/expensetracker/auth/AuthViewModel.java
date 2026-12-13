package com.expensetracker.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.expensetracker.ExpensetrackerApp;

import java.util.concurrent.Callable;

/** Sign-in and registration. A successful result has already started the session. */
public class AuthViewModel extends AndroidViewModel {

    private final ExpensetrackerApp app;
    private final MutableLiveData<AuthResult> result = new MutableLiveData<>();
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);

    public AuthViewModel(@NonNull Application application) {
        super(application);
        app = ExpensetrackerApp.from(application);
    }

    public LiveData<AuthResult> getResult() {
        return result;
    }

    public LiveData<Boolean> getBusy() {
        return busy;
    }

    public void signIn(String email, String password) {
        run(() -> app.getRepository().signIn(email, password));
    }

    public void register(String fullName, String email, String password) {
        run(() -> app.getRepository().register(fullName, email, password));
    }

    private void run(Callable<AuthResult> work) {
        if (Boolean.TRUE.equals(busy.getValue())) {
            return;
        }
        busy.setValue(true);
        app.getIoExecutor().execute(() -> {
            AuthResult outcome;
            try {
                outcome = work.call();
            } catch (Exception e) {
                outcome = AuthResult.failure(AuthResult.Status.ERROR);
            }
            if (outcome.isOk()) {
                app.getSessionManager().signIn(outcome.getUserId());
            }
            busy.postValue(false);
            result.postValue(outcome);
        });
    }
}
