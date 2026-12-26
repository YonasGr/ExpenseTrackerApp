package com.expensetracker.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.data.entity.User;
import com.expensetracker.ui.EdgeToEdgeHelper;
import com.expensetracker.ui.Navigator;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Allows account-password recovery without clearing the user's local records. */
public class PinRecoveryActivity extends AppCompatActivity {

    private TextInputLayout passwordLayout;
    private TextInputEditText passwordInput;
    private View progress;
    private long userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.enable(this);
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        if (!app.getSessionManager().isSignedIn()) {
            Navigator.openLogin(this);
            finish();
            return;
        }
        userId = app.getSessionManager().getUserId();
        SessionManager session = com.expensetracker.ExpensetrackerApp.from(this).getSessionManager();
        if (SupabaseAuth.configured()) {
            // Signing in with the same Google account proves who is asking.
            session.requestPinReset();
            session.signOut();
            com.expensetracker.ui.Navigator.openLogin(this);
            return;
        }
        setContentView(R.layout.activity_pin_recovery);
        EdgeToEdgeHelper.applyRootInsets(findViewById(android.R.id.content));
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        setTitle(R.string.pin_recovery_title);

        passwordLayout = findViewById(R.id.til_password);
        passwordInput = findViewById(R.id.et_password);
        progress = findViewById(R.id.progress);
        findViewById(R.id.btn_reset_pin).setOnClickListener(v -> resetPin());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void resetPin() {
        passwordLayout.setError(null);
        String password = passwordInput.getText() == null
                ? "" : passwordInput.getText().toString();
        if (password.isEmpty()) {
            passwordLayout.setError(getString(R.string.error_required));
            return;
        }
        showBusy(true);
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        app.getIoExecutor().execute(() -> {
            User user = app.getRepository().findUser(userId);
            AuthResult result = user == null
                    ? AuthResult.failure(AuthResult.Status.USER_NOT_FOUND)
                    : app.getRepository().signIn(user.email, password);
            runOnUiThread(() -> {
                showBusy(false);
                if (result.isOk()) {
                    AppPinCredentialStore.clear(this, userId);
                    AppPinLockState.unlock();
                    com.expensetracker.ui.Notice.post(this, R.string.pin_recovery_done);
                    setResult(RESULT_OK);
                    finish();
                } else {
                    passwordInput.setText("");
                    passwordLayout.setError(getString(R.string.error_invalid_credentials));
                }
            });
        });
    }

    private void showBusy(boolean busy) {
        com.expensetracker.ui.LoadingButton.show(findViewById(R.id.btn_reset_pin), progress, busy);
    }
}
