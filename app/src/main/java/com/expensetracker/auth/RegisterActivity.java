package com.expensetracker.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.ui.EdgeToEdgeHelper;
import com.expensetracker.ui.LoadingButton;
import com.expensetracker.ui.Motion;
import com.expensetracker.ui.HapticActivity;
import com.expensetracker.ui.Navigator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** S3: create an account, then sign in automatically. */
public class RegisterActivity extends HapticActivity {

    private AuthViewModel viewModel;
    private TextInputLayout tilName;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputLayout tilConfirm;
    private TextInputEditText etName;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextInputEditText etConfirm;
    private TextView tvError;
    private Button btnRegister;
    private View progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.enable(this);
        setContentView(R.layout.activity_register);
        com.expensetracker.ui.EdgeToEdgeHelper.paintedHeader(this,
                findViewById(R.id.auth_hero), 0.36f);

        tilName = findViewById(R.id.til_name);
        tilEmail = findViewById(R.id.til_email);
        tilPassword = findViewById(R.id.til_password);
        tilConfirm = findViewById(R.id.til_confirm_password);
        etName = findViewById(R.id.et_name);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        etConfirm = findViewById(R.id.et_confirm_password);
        tvError = findViewById(R.id.tv_error);
        btnRegister = findViewById(R.id.btn_register);
        progress = findViewById(R.id.progress);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getBusy().observe(this, this::showBusy);
        viewModel.getResult().observe(this, this::onResult);

        btnRegister.setOnClickListener(v -> {
            Motion.tapHaptic(v);
            attemptRegister();
        });
        Motion.attachTactilePress(btnRegister);
        findViewById(R.id.tv_login_link).setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        tilName.setError(null);
        tilEmail.setError(null);
        tilPassword.setError(null);
        tilConfirm.setError(null);
        tvError.setVisibility(View.GONE);

        String name = text(etName);
        String email = text(etEmail);
        String password = text(etPassword);
        String confirm = text(etConfirm);

        boolean valid = true;
        valid &= check(tilName, AuthValidator.validateName(name));
        valid &= check(tilEmail, AuthValidator.validateEmail(email));
        valid &= check(tilPassword, AuthValidator.validateNewPassword(password));
        valid &= check(tilConfirm, AuthValidator.validateConfirmation(password, confirm));
        if (valid) {
            viewModel.register(name, email, password);
        }
    }

    /** Shows the error under {@code field} and returns whether the field is valid. */
    private boolean check(TextInputLayout field, AuthValidator.Error error) {
        if (error == AuthValidator.Error.NONE) {
            return true;
        }
        field.setError(getString(AuthMessages.forValidation(error)));
        return false;
    }

    private void onResult(AuthResult result) {
        if (result == null) {
            return;
        }
        if (result.isOk()) {
            LoadingButton.finish(this, btnRegister, progress, () -> {
                com.expensetracker.sms.SmsSyncPrefs.setAskOnHome(this, true);
                Navigator.openSetup(this);
                overridePendingTransition(R.anim.auth_enter, R.anim.auth_exit);
            });
        } else if (result.getStatus() == AuthResult.Status.EMAIL_TAKEN) {
            tilEmail.setError(getString(R.string.error_email_taken));
        } else {
            tvError.setText(R.string.error_generic);
            tvError.setVisibility(View.VISIBLE);
        }
    }

    private void showBusy(boolean busy) {
        LoadingButton.show(btnRegister, progress, busy);
    }

    private static String text(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }
}
