package com.expensetracker.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.ui.Navigator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Required gate when returning to ExTrack after it has been backgrounded. */
public class PinUnlockActivity extends AppCompatActivity {

    private final ActivityResultLauncher<Intent> pinRecovery = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    finish();
                }
            });

    private TextInputLayout pinLayout;
    private TextInputEditText pinInput;
    private ProgressBar progress;
    private long userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        if (!app.getSessionManager().isSignedIn()) {
            Navigator.openLogin(this);
            finish();
            return;
        }
        userId = app.getSessionManager().getUserId();
        setContentView(R.layout.activity_pin_unlock);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Keep the signed-in app behind the PIN gate until verified.
            }
        });
        pinLayout = findViewById(R.id.til_pin);
        pinInput = findViewById(R.id.et_pin);
        progress = findViewById(R.id.progress);
        findViewById(R.id.btn_unlock).setOnClickListener(v -> unlock());
        findViewById(R.id.btn_forgot_pin).setOnClickListener(v ->
                pinRecovery.launch(new Intent(this, PinRecoveryActivity.class)));
    }

    private void unlock() {
        pinLayout.setError(null);
        String pin = pinInput.getText() == null ? "" : pinInput.getText().toString();
        if (!pin.matches("\\d{4,6}")) {
            pinLayout.setError(getString(R.string.error_pin_length));
            return;
        }
        showBusy(true);
        ExpensetrackerApp.from(this).getIoExecutor().execute(() -> {
            boolean valid = AppPinCredentialStore.verify(this, userId, pin);
            runOnUiThread(() -> {
                showBusy(false);
                if (valid) {
                    AppPinLockState.unlock();
                    finish();
                } else {
                    pinInput.setText("");
                    pinLayout.setError(getString(R.string.error_pin_wrong));
                }
            });
        });
    }

    private void showBusy(boolean busy) {
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        findViewById(R.id.btn_unlock).setEnabled(!busy);
    }
}
