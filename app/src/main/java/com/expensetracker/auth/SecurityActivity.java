package com.expensetracker.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Motion;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;

/** Entry point for the focused security forms, including App PIN and Biometric unlock. */
public class SecurityActivity extends BaseActivity {

    private long userId;
    private MaterialSwitch biometricSwitch;
    private TextView biometricSubtitle;
    private boolean updatingSwitch;
    @Nullable
    private CancellationSignal biometricSignal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_security);
        setUpToolbar(R.string.security_title, true);

        userId = ExpensetrackerApp.from(this).getSessionManager().getUserId();
        configureRow(R.id.row_email, R.drawable.ic_profile, R.string.security_change_email);
        configureRow(R.id.row_password, R.drawable.ic_lock, R.string.security_change_password);
        findViewById(R.id.row_email).setOnClickListener(v ->
                startActivity(new Intent(this, ChangeEmailActivity.class)));
        findViewById(R.id.row_password).setOnClickListener(v ->
                startActivity(new Intent(this, ChangePasswordActivity.class)));
        findViewById(R.id.row_pin).setOnClickListener(v ->
                startActivity(new Intent(this, PinSetupActivity.class)));

        biometricSwitch = findViewById(R.id.switch_biometric);
        biometricSubtitle = findViewById(R.id.tv_biometric_subtitle);
        findViewById(R.id.row_biometric).setOnClickListener(v -> {
            BiometricAuthHelper.Status status = BiometricAuthHelper.status(this);
            if (status == BiometricAuthHelper.Status.NOT_ENROLLED) {
                startActivity(BiometricAuthHelper.enrollIntent());
            } else if (biometricSwitch.isEnabled()) {
                biometricSwitch.toggle();
            }
        });
        biometricSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!updatingSwitch) {
                onBiometricToggled(isChecked);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshSecurityState();
    }

    @Override
    protected void onStop() {
        if (biometricSignal != null) {
            biometricSignal.cancel();
            biometricSignal = null;
        }
        super.onStop();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void refreshSecurityState() {
        int pinTitle = AppPinCredentialStore.hasPin(this, userId)
                ? R.string.security_change_pin : R.string.security_app_pin;
        configureRow(R.id.row_pin, R.drawable.ic_lock, pinTitle);

        BiometricAuthHelper.Status status = BiometricAuthHelper.status(this);
        updatingSwitch = true;
        if (status == BiometricAuthHelper.Status.READY) {
            biometricSubtitle.setText(R.string.security_biometric_subtitle_ready);
            biometricSwitch.setEnabled(true);
            boolean enabled = BiometricLockPrefs.isEnabled(this, userId)
                    && AppPinCredentialStore.hasPin(this, userId);
            biometricSwitch.setChecked(enabled);
        } else if (status == BiometricAuthHelper.Status.NOT_ENROLLED) {
            biometricSubtitle.setText(R.string.security_biometric_subtitle_not_enrolled);
            biometricSwitch.setEnabled(false);
            biometricSwitch.setChecked(false);
        } else {
            biometricSubtitle.setText(R.string.security_biometric_subtitle_unavailable);
            biometricSwitch.setEnabled(false);
            biometricSwitch.setChecked(false);
        }
        updatingSwitch = false;
    }

    private void onBiometricToggled(boolean wantEnabled) {
        if (!wantEnabled) {
            BiometricLockPrefs.setEnabled(this, userId, false);
            Motion.tapHaptic(biometricSwitch);
            Toast.makeText(this, R.string.biometric_disabled_message, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!AppPinCredentialStore.hasPin(this, userId)) {
            setSwitchCheckedSilently(false);
            Snackbar.make(findViewById(android.R.id.content),
                            R.string.security_biometric_needs_pin, Snackbar.LENGTH_LONG)
                    .setAction(R.string.security_app_pin,
                            v -> startActivity(new Intent(this, PinSetupActivity.class)))
                    .show();
            return;
        }
        biometricSignal = BiometricAuthHelper.authenticate(
                this,
                getString(R.string.biometric_prompt_title),
                getString(R.string.biometric_prompt_enable_subtitle),
                getString(R.string.action_cancel),
                new BiometricAuthHelper.Callback() {
                    @Override
                    public void onSuccess() {
                        biometricSignal = null;
                        BiometricLockPrefs.setEnabled(SecurityActivity.this, userId, true);
                        Motion.confirmHaptic(biometricSwitch);
                        Toast.makeText(SecurityActivity.this,
                                R.string.biometric_enabled_message, Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(@Nullable CharSequence message) {
                        biometricSignal = null;
                        setSwitchCheckedSilently(false);
                        if (message != null && message.length() > 0) {
                            Toast.makeText(SecurityActivity.this, message, Toast.LENGTH_SHORT)
                                    .show();
                        }
                    }

                    @Override
                    public void onCancelled() {
                        biometricSignal = null;
                        setSwitchCheckedSilently(false);
                    }
                });
    }

    private void setSwitchCheckedSilently(boolean checked) {
        updatingSwitch = true;
        biometricSwitch.setChecked(checked);
        updatingSwitch = false;
    }

    private void configureRow(int rowId, int iconId, int titleId) {
        View row = findViewById(rowId);
        ((ImageView) row.findViewById(R.id.iv_row_icon)).setImageResource(iconId);
        ((TextView) row.findViewById(R.id.tv_row_title)).setText(titleId);
    }
}
