package com.expensetracker.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.ui.BaseActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Create or change a local app PIN; the salted PIN hash never leaves app storage. */
public class PinSetupActivity extends BaseActivity {

    private TextInputLayout currentLayout;
    private TextInputLayout newLayout;
    private TextInputLayout confirmLayout;
    private TextInputEditText currentInput;
    private TextInputEditText newInput;
    private TextInputEditText confirmInput;
    private View progress;
    private boolean changingPin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_pin_setup);
        setUpToolbar(R.string.pin_setup_title, true);

        currentLayout = findViewById(R.id.til_current_pin);
        newLayout = findViewById(R.id.til_new_pin);
        confirmLayout = findViewById(R.id.til_confirm_pin);
        currentInput = findViewById(R.id.et_current_pin);
        newInput = findViewById(R.id.et_new_pin);
        confirmInput = findViewById(R.id.et_confirm_pin);
        progress = findViewById(R.id.progress);

        long userId = ExpensetrackerApp.from(this).getSessionManager().getUserId();
        changingPin = AppPinCredentialStore.hasPin(this, userId);
        if (changingPin) {
            currentLayout.setVisibility(View.VISIBLE);
            ((com.google.android.material.button.MaterialButton) findViewById(R.id.btn_save_pin))
                    .setText(R.string.action_update_pin);
            findViewById(R.id.btn_remove_pin).setVisibility(View.VISIBLE);
        }
        findViewById(R.id.btn_save_pin).setOnClickListener(v -> savePin(userId));
        findViewById(R.id.btn_remove_pin).setOnClickListener(v -> removePin(userId));
    }

    private void savePin(long userId) {
        currentLayout.setError(null);
        newLayout.setError(null);
        confirmLayout.setError(null);
        String currentPin = value(currentInput);
        String newPin = value(newInput);
        String confirmation = value(confirmInput);
        boolean valid = true;
        if (changingPin && !currentPin.matches("\\d{4,6}")) {
            currentLayout.setError(getString(R.string.error_pin_length));
            valid = false;
        }
        if (!newPin.matches("\\d{4,6}")) {
            newLayout.setError(getString(R.string.error_pin_length));
            valid = false;
        }
        if (!newPin.equals(confirmation)) {
            confirmLayout.setError(getString(R.string.error_pin_mismatch));
            valid = false;
        }
        if (!valid) {
            return;
        }

        showBusy(true);
        ExpensetrackerApp.from(this).getIoExecutor().execute(() -> {
            if (changingPin && !AppPinCredentialStore.verify(this, userId, currentPin)) {
                runOnUiThread(() -> {
                    showBusy(false);
                    currentLayout.setError(getString(R.string.error_pin_wrong));
                });
                return;
            }
            String salt = PasswordHasher.generateSalt();
            String hash = PasswordHasher.hash(newPin, salt);
            AppPinCredentialStore.save(this, userId, salt, hash);
            runOnUiThread(() -> {
                AppPinLockState.unlock();
                com.expensetracker.ui.LoadingButton.finish(this, findViewById(R.id.btn_save_pin), progress, () -> {
                com.expensetracker.ui.Notice.post(this, changingPin ? R.string.pin_updated : R.string.pin_saved);
                    finish();
                });
            });
        });
    }

    private void showBusy(boolean busy) {
        com.expensetracker.ui.LoadingButton.show(findViewById(R.id.btn_save_pin), progress, busy);
    }

    private void removePin(long userId) {
        currentLayout.setError(null);
        String currentPin = value(currentInput);
        if (!currentPin.matches("\\d{4,6}")) {
            currentLayout.setError(getString(R.string.error_pin_length));
            return;
        }
        com.expensetracker.ui.LoadingButton.show(findViewById(R.id.btn_remove_pin),
                findViewById(R.id.progress_remove), true);
        ExpensetrackerApp.from(this).getIoExecutor().execute(() -> {
            boolean validPin = AppPinCredentialStore.verify(this, userId, currentPin);
            runOnUiThread(() -> {
                com.expensetracker.ui.LoadingButton.show(findViewById(R.id.btn_remove_pin),
                findViewById(R.id.progress_remove), false);
                if (!validPin) {
                    currentLayout.setError(getString(R.string.error_pin_wrong));
                    return;
                }
                AppPinCredentialStore.clear(this, userId);
                AppPinLockState.unlock();
                com.expensetracker.ui.Notice.post(this, R.string.pin_removed);
                finish();
            });
        });
    }

    private static String value(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }
}
