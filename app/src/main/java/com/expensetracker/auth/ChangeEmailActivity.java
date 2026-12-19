package com.expensetracker.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.data.entity.User;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.Feedback;
import com.expensetracker.ui.BaseActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Update the account email after confirming the local account password. */
public class ChangeEmailActivity extends BaseActivity {

    private ProfileViewModel viewModel;
    private TextInputLayout emailLayout;
    private TextInputLayout passwordLayout;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private ProgressBar progress;
    private boolean emailLoaded;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_change_email);
        setUpToolbar(R.string.email_change_title, true);

        emailLayout = findViewById(R.id.til_email);
        passwordLayout = findViewById(R.id.til_password);
        emailInput = findViewById(R.id.et_email);
        passwordInput = findViewById(R.id.et_password);
        progress = findViewById(R.id.progress);
        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        viewModel.getUser().observe(this, this::showUser);
        viewModel.getBusy().observe(this, this::showBusy);
        viewModel.getProfileResult().observe(this, this::onResult);
        findViewById(R.id.btn_update_email).setOnClickListener(v -> updateEmail());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void showUser(User user) {
        if (user != null && !emailLoaded) {
            emailInput.setText(user.email);
            emailLoaded = true;
        }
    }

    private void updateEmail() {
        emailLayout.setError(null);
        passwordLayout.setError(null);
        String email = value(emailInput);
        String password = value(passwordInput);
        boolean valid = true;
        AuthValidator.Error emailError = AuthValidator.validateEmail(email);
        if (emailError != AuthValidator.Error.NONE) {
            emailLayout.setError(getString(AuthMessages.forValidation(emailError)));
            valid = false;
        }
        if (password.isEmpty()) {
            passwordLayout.setError(getString(R.string.error_required));
            valid = false;
        }
        if (valid) {
            viewModel.changeEmail(email, password);
        }
    }

    private void showBusy(Boolean busy) {
        boolean isBusy = Boolean.TRUE.equals(busy);
        progress.setVisibility(isBusy ? View.VISIBLE : View.GONE);
        findViewById(R.id.btn_update_email).setEnabled(!isBusy);
    }

    private void onResult(Event<AuthResult> event) {
        AuthResult result = event == null ? null : event.getContentIfNotHandled();
        if (result == null) {
            return;
        }
        if (result.isOk()) {
            Toast.makeText(this, R.string.email_changed, Toast.LENGTH_SHORT).show();
            finish();
        } else if (result.getStatus() == AuthResult.Status.WRONG_PASSWORD) {
            passwordLayout.setError(getString(R.string.error_wrong_current_password));
        } else if (result.getStatus() == AuthResult.Status.EMAIL_TAKEN) {
            emailLayout.setError(getString(R.string.error_email_taken));
        } else {
            Feedback.error(this, R.string.error_save_failed, null);
        }
    }

    private static String value(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }
}
