package com.expensetracker.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.Feedback;
import com.expensetracker.ui.BaseActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Change the password in a dedicated, uncluttered form. */
public class ChangePasswordActivity extends BaseActivity {

    private ProfileViewModel viewModel;
    private TextInputLayout currentLayout;
    private TextInputLayout newLayout;
    private TextInputLayout confirmLayout;
    private TextInputEditText currentInput;
    private TextInputEditText newInput;
    private TextInputEditText confirmInput;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_change_password);
        setUpToolbar(R.string.password_change_title, true);

        currentLayout = findViewById(R.id.til_current);
        newLayout = findViewById(R.id.til_new);
        confirmLayout = findViewById(R.id.til_confirm);
        currentInput = findViewById(R.id.et_current);
        newInput = findViewById(R.id.et_new);
        confirmInput = findViewById(R.id.et_confirm);
        progress = findViewById(R.id.progress);
        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        viewModel.getBusy().observe(this, this::showBusy);
        viewModel.getPasswordResult().observe(this, this::onResult);
        findViewById(R.id.btn_change_password).setOnClickListener(v -> changePassword());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void changePassword() {
        currentLayout.setError(null);
        newLayout.setError(null);
        confirmLayout.setError(null);
        String current = value(currentInput);
        String newPassword = value(newInput);
        String confirmation = value(confirmInput);
        boolean valid = true;
        if (current.isEmpty()) {
            currentLayout.setError(getString(R.string.error_required));
            valid = false;
        }
        valid &= check(newLayout, AuthValidator.validateNewPassword(newPassword));
        valid &= check(confirmLayout,
                AuthValidator.validateConfirmation(newPassword, confirmation));
        if (valid) {
            viewModel.changePassword(current, newPassword);
        }
    }

    private void showBusy(Boolean busy) {
        boolean isBusy = Boolean.TRUE.equals(busy);
        progress.setVisibility(isBusy ? View.VISIBLE : View.GONE);
        findViewById(R.id.btn_change_password).setEnabled(!isBusy);
    }

    private void onResult(Event<AuthResult> event) {
        AuthResult result = event == null ? null : event.getContentIfNotHandled();
        if (result == null) {
            return;
        }
        if (result.isOk()) {
            currentInput.setText("");
            newInput.setText("");
            confirmInput.setText("");
            Toast.makeText(this, R.string.password_changed, Toast.LENGTH_SHORT).show();
            finish();
        } else if (result.getStatus() == AuthResult.Status.WRONG_PASSWORD) {
            currentLayout.setError(getString(R.string.error_wrong_current_password));
        } else {
            Feedback.error(this, R.string.error_save_failed, null);
        }
    }

    private boolean check(TextInputLayout field, AuthValidator.Error error) {
        if (error == AuthValidator.Error.NONE) {
            return true;
        }
        field.setError(getString(AuthMessages.forValidation(error)));
        return false;
    }

    private static String value(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }
}
