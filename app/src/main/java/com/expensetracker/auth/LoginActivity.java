package com.expensetracker.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.ui.EdgeToEdgeHelper;
import com.expensetracker.ui.LoadingButton;
import com.expensetracker.ui.Motion;
import com.expensetracker.ui.Navigator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** S2: email and password sign-in, with a one-tap demo prefill. */
public class LoginActivity extends AppCompatActivity {

    private AuthViewModel viewModel;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextView tvError;
    private Button btnSignIn;
    private Button btnDemoFill;
    private View progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.enable(this);
        setContentView(R.layout.activity_login);
        EdgeToEdgeHelper.applyRootInsets(findViewById(android.R.id.content));

        tilEmail = findViewById(R.id.til_email);
        tilPassword = findViewById(R.id.til_password);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        tvError = findViewById(R.id.tv_error);
        btnSignIn = findViewById(R.id.btn_sign_in);
        btnDemoFill = findViewById(R.id.btn_demo_fill);
        progress = findViewById(R.id.progress);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getBusy().observe(this, this::showBusy);
        viewModel.getResult().observe(this, this::onResult);

        btnSignIn.setOnClickListener(v -> {
            Motion.tapHaptic(v);
            attemptSignIn();
        });
        btnDemoFill.setOnClickListener(v -> {
            Motion.tapHaptic(v);
            fillDemoAccount();
        });
        Motion.attachTactilePress(btnSignIn);
        findViewById(R.id.tv_register_link).setOnClickListener(
                v -> startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void attemptSignIn() {
        clearErrors();
        String email = text(etEmail);
        String password = text(etPassword);

        boolean valid = true;
        AuthValidator.Error emailError = AuthValidator.validateEmail(email);
        if (emailError != AuthValidator.Error.NONE) {
            tilEmail.setError(getString(AuthMessages.forValidation(emailError)));
            valid = false;
        }
        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.error_required));
            valid = false;
        }
        if (valid) {
            viewModel.signIn(email, password);
        }
    }

    private void fillDemoAccount() {
        clearErrors();
        etEmail.setText(DemoAccount.EMAIL);
        etPassword.setText(DemoAccount.PASSWORD);
    }

    private void onResult(AuthResult result) {
        if (result == null) {
            return;
        }
        if (result.isOk()) {
            LoadingButton.finish(this, btnSignIn, progress, () -> {
                Navigator.openDashboard(this);
                overridePendingTransition(R.anim.auth_enter, R.anim.auth_exit);
            });
            return;
        }
        tvError.setText(result.getStatus() == AuthResult.Status.INVALID_CREDENTIALS
                ? R.string.error_invalid_credentials
                : R.string.error_generic);
        tvError.setVisibility(View.VISIBLE);
    }

    private void showBusy(boolean busy) {
        LoadingButton.show(btnSignIn, progress, busy);
        btnDemoFill.setEnabled(!busy);
    }

    private void clearErrors() {
        tilEmail.setError(null);
        tilPassword.setError(null);
        tvError.setVisibility(View.GONE);
    }

    private static String text(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }
}
