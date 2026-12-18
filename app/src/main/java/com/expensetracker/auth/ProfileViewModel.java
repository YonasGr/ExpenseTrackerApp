package com.expensetracker.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.data.entity.User;
import com.expensetracker.ui.Event;

import java.util.concurrent.Callable;

/** The signed-in user: observe them, edit the profile, change the password, sign out. */
public class ProfileViewModel extends AndroidViewModel {

    private final ExpensetrackerApp app;
    private final LiveData<User> user;
    // Events, so a screen redrawn after rotation or a theme change does not repeat the message.
    private final MutableLiveData<Event<AuthResult>> profileResult = new MutableLiveData<>();
    private final MutableLiveData<Event<AuthResult>> passwordResult = new MutableLiveData<>();
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);

    public ProfileViewModel(@NonNull Application application) {
        super(application);
        app = ExpensetrackerApp.from(application);
        user = app.getRepository().observeUser(app.getSessionManager().getUserId());
    }

    public LiveData<User> getUser() {
        return user;
    }

    public LiveData<Event<AuthResult>> getProfileResult() {
        return profileResult;
    }

    public LiveData<Event<AuthResult>> getPasswordResult() {
        return passwordResult;
    }

    public LiveData<Boolean> getBusy() {
        return busy;
    }

    public void saveProfile(String fullName, String email) {
        long userId = app.getSessionManager().getUserId();
        run(profileResult, () -> app.getRepository().updateProfile(userId, fullName, email));
    }

    public void changePassword(String currentPassword, String newPassword) {
        long userId = app.getSessionManager().getUserId();
        run(passwordResult,
                () -> app.getRepository().changePassword(userId, currentPassword, newPassword));
    }

    public void changeEmail(String email, String currentPassword) {
        long userId = app.getSessionManager().getUserId();
        run(profileResult, () ->
                app.getRepository().changeEmail(userId, email, currentPassword));
    }

    public void signOut() {
        app.getSessionManager().signOut();
        AppPinLockState.lock();
    }

    private void run(MutableLiveData<Event<AuthResult>> target, Callable<AuthResult> work) {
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
            busy.postValue(false);
            target.postValue(new Event<>(outcome));
        });
    }
}
