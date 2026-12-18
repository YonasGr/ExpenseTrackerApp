package com.expensetracker.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.budget.CategoryActivity;
import com.expensetracker.data.entity.User;
import com.expensetracker.onboarding.SetupActivity;
import com.expensetracker.planning.GoalsActivity;
import com.expensetracker.planning.RecurringActivity;
import com.expensetracker.ui.Initials;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.Navigator;
import com.expensetracker.ui.ThemeSetting;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** S11: edit name and email, change the password, pick the theme, sign out (FR-1.8 to FR-1.12). */
public class ProfileActivity extends AppCompatActivity {

    private ProfileViewModel viewModel;
    private TextInputLayout tilName;
    private TextInputLayout tilEmail;
    private TextInputLayout tilCurrent;
    private TextInputLayout tilNew;
    private TextInputLayout tilConfirm;
    private TextInputEditText etName;
    private TextInputEditText etEmail;
    private TextInputEditText etCurrent;
    private TextInputEditText etNew;
    private TextInputEditText etConfirm;
    private Button btnSaveProfile;
    private Button btnChangePassword;
    private ProgressBar progress;

    /** False until the form shows the stored profile, and again after a save to pick up changes. */
    private boolean profileShown;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        setTitle(R.string.profile_title);

        tilName = findViewById(R.id.til_name);
        tilEmail = findViewById(R.id.til_email);
        tilCurrent = findViewById(R.id.til_current_password);
        tilNew = findViewById(R.id.til_new_password);
        tilConfirm = findViewById(R.id.til_confirm_new_password);
        etName = findViewById(R.id.et_name);
        etEmail = findViewById(R.id.et_email);
        etCurrent = findViewById(R.id.et_current_password);
        etNew = findViewById(R.id.et_new_password);
        etConfirm = findViewById(R.id.et_confirm_new_password);
        btnSaveProfile = findViewById(R.id.btn_save_profile);
        btnChangePassword = findViewById(R.id.btn_change_password);
        progress = findViewById(R.id.progress);

        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        viewModel.getUser().observe(this, this::showProfile);
        viewModel.getBusy().observe(this, this::showBusy);
        viewModel.getProfileResult().observe(this, this::onProfileResult);
        viewModel.getPasswordResult().observe(this, this::onPasswordResult);

        setUpThemeChoice();
        btnSaveProfile.setOnClickListener(v -> saveProfile());
        btnChangePassword.setOnClickListener(v -> changePassword());
        findViewById(R.id.btn_sign_out).setOnClickListener(v -> confirmSignOut());
        findViewById(R.id.row_categories).setOnClickListener(
                v -> startActivity(new Intent(this, CategoryActivity.class)));
        findViewById(R.id.row_goals).setOnClickListener(
                v -> startActivity(new Intent(this, GoalsActivity.class)));
        findViewById(R.id.row_recurring).setOnClickListener(
                v -> startActivity(new Intent(this, RecurringActivity.class)));
        findViewById(R.id.row_setup).setOnClickListener(
                v -> startActivity(new Intent(this, SetupActivity.class)
                        .putExtra(SetupActivity.EXTRA_FROM_PROFILE, true)));
    }

    private void confirmSignOut() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.sign_out_title)
                .setMessage(R.string.sign_out_message)
                .setPositiveButton(R.string.action_sign_out, (dialog, which) -> {
                    viewModel.signOut();
                    Navigator.openLogin(this);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    /** Light, dark or automatic; the screen is redrawn at once in the chosen theme (FR-1.12). */
    private void setUpThemeChoice() {
        MaterialButtonToggleGroup group = findViewById(R.id.toggle_theme);
        String current = ThemeSetting.load(this);
        group.check(ThemeSetting.DARK.equals(current) ? R.id.btn_theme_dark
                : ThemeSetting.LIGHT.equals(current) ? R.id.btn_theme_light
                : R.id.btn_theme_auto);
        group.addOnButtonCheckedListener((toggle, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            String choice = checkedId == R.id.btn_theme_dark ? ThemeSetting.DARK
                    : checkedId == R.id.btn_theme_light ? ThemeSetting.LIGHT
                    : ThemeSetting.AUTO;
            if (!choice.equals(ThemeSetting.load(this))) {
                ThemeSetting.save(this, choice);
            }
        });
    }

    private void showProfile(User user) {
        if (user != null) {
            ((TextView) findViewById(R.id.tv_profile_avatar)).setText(Initials.of(user.fullName));
            ((TextView) findViewById(R.id.tv_profile_name)).setText(user.fullName);
            ((TextView) findViewById(R.id.tv_profile_email)).setText(user.email);
        }
        if (user == null || profileShown) {
            return;
        }
        etName.setText(user.fullName);
        etEmail.setText(user.email);
        profileShown = true;
    }

    private void saveProfile() {
        tilName.setError(null);
        tilEmail.setError(null);
        String name = text(etName);
        String email = text(etEmail);

        boolean valid = check(tilName, AuthValidator.validateName(name));
        valid &= check(tilEmail, AuthValidator.validateEmail(email));
        if (valid) {
            viewModel.saveProfile(name, email);
        }
    }

    private void changePassword() {
        tilCurrent.setError(null);
        tilNew.setError(null);
        tilConfirm.setError(null);
        String current = text(etCurrent);
        String newPassword = text(etNew);
        String confirm = text(etConfirm);

        boolean valid = true;
        if (current.isEmpty()) {
            tilCurrent.setError(getString(R.string.error_required));
            valid = false;
        }
        valid &= check(tilNew, AuthValidator.validateNewPassword(newPassword));
        valid &= check(tilConfirm, AuthValidator.validateConfirmation(newPassword, confirm));
        if (valid) {
            viewModel.changePassword(current, newPassword);
        }
    }

    private void onProfileResult(Event<AuthResult> event) {
        AuthResult result = event == null ? null : event.getContentIfNotHandled();
        if (result == null) {
            return;
        }
        if (result.isOk()) {
            profileShown = false;
            toast(R.string.profile_saved);
        } else if (result.getStatus() == AuthResult.Status.EMAIL_TAKEN) {
            tilEmail.setError(getString(R.string.error_email_taken));
        } else {
            toast(R.string.error_generic);
        }
    }

    private void onPasswordResult(Event<AuthResult> event) {
        AuthResult result = event == null ? null : event.getContentIfNotHandled();
        if (result == null) {
            return;
        }
        if (result.isOk()) {
            etCurrent.setText("");
            etNew.setText("");
            etConfirm.setText("");
            toast(R.string.password_changed);
        } else if (result.getStatus() == AuthResult.Status.WRONG_PASSWORD) {
            tilCurrent.setError(getString(R.string.error_wrong_current_password));
        } else {
            toast(R.string.error_generic);
        }
    }

    private void showBusy(boolean busy) {
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        btnSaveProfile.setEnabled(!busy);
        btnChangePassword.setEnabled(!busy);
    }

    private boolean check(TextInputLayout field, AuthValidator.Error error) {
        if (error == AuthValidator.Error.NONE) {
            return true;
        }
        field.setError(getString(AuthMessages.forValidation(error)));
        return false;
    }

    private void toast(int messageRes) {
        Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show();
    }

    private static String text(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }
}
