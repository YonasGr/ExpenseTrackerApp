package com.expensetracker.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.View;
import android.widget.ProgressBar;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.ui.EdgeToEdgeHelper;
import com.expensetracker.ui.Motion;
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
    private View biometricButton;
    private long userId;
    private boolean biometricAutoPrompted;
    @Nullable
    private CancellationSignal biometricSignal;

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
        setContentView(R.layout.activity_pin_unlock);
        EdgeToEdgeHelper.applyRootInsets(findViewById(android.R.id.content));
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Keep the signed-in app behind the PIN gate until verified.
            }
        });
        pinLayout = findViewById(R.id.til_pin);
        pinInput = findViewById(R.id.et_pin);
        progress = findViewById(R.id.progress);
        biometricButton = findViewById(R.id.btn_biometric_unlock);
        findViewById(R.id.btn_unlock).setOnClickListener(v -> unlock());
        biometricButton.setOnClickListener(v -> {
            Motion.tapHaptic(v);
            promptBiometrics();
        });
        findViewById(R.id.btn_forgot_pin).setOnClickListener(v ->
                pinRecovery.launch(new Intent(this, PinRecoveryActivity.class)));
        updateBiometricAvailability();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateBiometricAvailability();
        if (!biometricAutoPrompted && shouldOfferBiometrics()) {
            biometricAutoPrompted = true;
            promptBiometrics();
        }
    }

    @Override
    protected void onPause() {
        if (biometricSignal != null) {
            biometricSignal.cancel();
            biometricSignal = null;
        }
        super.onPause();
    }

    private boolean shouldOfferBiometrics() {
        return BiometricLockPrefs.isEnabled(this, userId)
                && BiometricAuthHelper.canAuthenticate(this);
    }

    private void updateBiometricAvailability() {
        if (biometricButton != null) {
            biometricButton.setVisibility(shouldOfferBiometrics() ? View.VISIBLE : View.GONE);
        }
    }

    private void promptBiometrics() {
        if (!shouldOfferBiometrics() || biometricSignal != null) {
            return;
        }
        biometricSignal = BiometricAuthHelper.authenticate(
                this,
                getString(R.string.biometric_prompt_title),
                getString(R.string.biometric_prompt_subtitle),
                getString(R.string.biometric_use_pin),
                new BiometricAuthHelper.Callback() {
                    @Override
                    public void onSuccess() {
                        biometricSignal = null;
                        AppPinLockState.unlock();
                        Motion.confirmHaptic(biometricButton);
                        finish();
                    }

                    @Override
                    public void onError(@Nullable CharSequence message) {
                        biometricSignal = null;
                        pinInput.requestFocus();
                    }

                    @Override
                    public void onCancelled() {
                        biometricSignal = null;
                        pinInput.requestFocus();
                    }
                });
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
