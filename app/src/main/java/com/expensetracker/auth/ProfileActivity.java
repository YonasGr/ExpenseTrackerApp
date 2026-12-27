package com.expensetracker.auth;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.budget.CategoryActivity;
import com.expensetracker.data.entity.User;
import com.expensetracker.notifications.NotificationSettingsActivity;
import com.expensetracker.onboarding.SetupActivity;
import com.expensetracker.planning.GoalsActivity;
import com.expensetracker.planning.RecurringActivity;
import com.expensetracker.ui.Initials;
import com.expensetracker.ui.Motion;
import com.expensetracker.ui.Navigator;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.ThemeSetting;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** A compact account hub; each setting opens its own focused screen. */
public class ProfileActivity extends BaseActivity {

    private ProfileViewModel viewModel;
    private ImageView profilePhoto;
    private TextView profileInitials;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_profile);
        setUpToolbar(R.string.profile_title, true);

        profilePhoto = findViewById(R.id.iv_profile_photo);
        profileInitials = findViewById(R.id.tv_profile_avatar);
        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        viewModel.getUser().observe(this, this::showProfile);

        findViewById(R.id.row_edit_profile).setOnClickListener(v ->
                startActivity(new Intent(this, EditProfileActivity.class)));
        setRow(R.id.row_security, R.drawable.ic_lock, R.string.profile_security,
                () -> startActivity(new Intent(this, SecurityActivity.class)));
        setRow(R.id.row_notifications, R.drawable.ic_extrack_notifications,
                R.string.profile_notifications,
                () -> startActivity(new Intent(this, NotificationSettingsActivity.class)));
        setRow(R.id.row_appearance, R.drawable.ic_extrack_settings, R.string.profile_appearance,
                this::cycleTheme);
        refreshThemeIndicator();
        setRow(R.id.row_backup, R.drawable.ic_lock, R.string.backup_title,
                () -> startActivity(new Intent(this, com.expensetracker.backup.BackupActivity.class)));
        setRow(R.id.row_language, R.drawable.ic_categories, R.string.profile_language,
                () -> new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.profile_language)
                        .setItems(new String[]{"English", "አማርኛ", "Afaan Oromoo"}, (d, which) ->
                                androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                                        androidx.core.os.LocaleListCompat.forLanguageTags(
                                                new String[]{"en", "am", "om"}[which])))
                        .show());
        setRow(R.id.row_payees, R.drawable.ic_categories, R.string.payees_title,
                () -> startActivity(new Intent(this, com.expensetracker.payee.PayeesActivity.class)));
        setRow(R.id.row_categories, R.drawable.ic_categories, R.string.categories_title,
                () -> startActivity(new Intent(this, CategoryActivity.class)));
        setRow(R.id.row_goals, R.drawable.ic_goal, R.string.goals_title,
                () -> startActivity(new Intent(this, GoalsActivity.class)));
        setRow(R.id.row_recurring, R.drawable.ic_repeat, R.string.recurring_title,
                () -> startActivity(new Intent(this, RecurringActivity.class)));
        setRow(R.id.row_sms_sync, R.drawable.ic_repeat, R.string.profile_sms_sync,
                () -> startActivity(new Intent(this, com.expensetracker.sms.SmsSyncActivity.class)));
        setRow(R.id.row_setup, R.drawable.ic_extrack_settings, R.string.profile_redo_setup,
                () -> startActivity(new Intent(this, SetupActivity.class)
                        .putExtra(SetupActivity.EXTRA_FROM_PROFILE, true)));

        setRow(R.id.row_about, R.drawable.ic_info, R.string.profile_about,
                () -> showPlaceholder(R.string.profile_about));
        setRow(R.id.row_terms, R.drawable.ic_info, R.string.profile_terms,
                () -> showPlaceholder(R.string.profile_terms));
        ((TextView) findViewById(R.id.tv_app_version)).setText(getString(
                R.string.profile_version, getAppVersion()));
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_profile, menu);
        if (com.expensetracker.ExpensetrackerApp.from(this).getSessionManager().isLocal()) {
            menu.findItem(R.id.action_sign_out).setVisible(false);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_sign_out) {
            confirmSignOut();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        showPhoto();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void showProfile(User user) {
        if (user == null) {
            return;
        }
        ((TextView) findViewById(R.id.tv_profile_name)).setText(user.fullName);
        ((TextView) findViewById(R.id.tv_profile_email)).setText(user.email);
        profileInitials.setText(Initials.of(user.fullName));
        showPhoto();
    }

    private void showPhoto() {
        String stored = ProfilePhotoStore.load(this);
        if (stored == null) {
            profilePhoto.setVisibility(View.GONE);
            profileInitials.setVisibility(View.VISIBLE);
            return;
        }
        try {
            profilePhoto.setImageURI(Uri.parse(stored));
            profilePhoto.setVisibility(View.VISIBLE);
            profileInitials.setVisibility(View.GONE);
        } catch (RuntimeException unreadablePhoto) {
            ProfilePhotoStore.clear(this);
            profilePhoto.setVisibility(View.GONE);
            profileInitials.setVisibility(View.VISIBLE);
        }
    }

    private void setRow(int rowId, int iconId, int titleId, Runnable action) {
        View row = findViewById(rowId);
        ((ImageView) row.findViewById(R.id.iv_row_icon)).setImageResource(iconId);
        row.findViewById(R.id.iv_row_trailing).setVisibility(View.VISIBLE);
        ((TextView) row.findViewById(R.id.tv_row_title)).setText(titleId);
        row.setOnClickListener(v -> action.run());
    }

    private void cycleTheme() {
        String current = ThemeSetting.load(this);
        String next = ThemeSetting.DARK.equals(current) ? ThemeSetting.LIGHT
                : ThemeSetting.LIGHT.equals(current) ? ThemeSetting.AUTO : ThemeSetting.DARK;
        ImageView indicator = findViewById(R.id.row_appearance).findViewById(R.id.iv_row_trailing);
        if (!Motion.enabled()) {
            ThemeSetting.save(this, next);
            return;
        }
        indicator.animate().alpha(0f).setDuration(90L).withEndAction(() -> {
            updateThemeIndicator(indicator, next);
            indicator.animate().alpha(1f).setDuration(120L)
                    .withEndAction(() -> ThemeSetting.save(this, next)).start();
        }).start();
    }

    private void refreshThemeIndicator() {
        ImageView indicator = findViewById(R.id.row_appearance).findViewById(R.id.iv_row_trailing);
        updateThemeIndicator(indicator, ThemeSetting.load(this));
    }

    private void updateThemeIndicator(ImageView indicator, String theme) {
        int icon = ThemeSetting.LIGHT.equals(theme) ? R.drawable.ic_sun
                : ThemeSetting.DARK.equals(theme) ? R.drawable.ic_moon
                : R.drawable.ic_device_theme;
        int label = ThemeSetting.LIGHT.equals(theme) ? R.string.appearance_daylight
                : ThemeSetting.DARK.equals(theme) ? R.string.appearance_moonlight
                : R.string.appearance_device;
        indicator.setImageResource(icon);
        indicator.setContentDescription(getString(R.string.profile_theme_current,
                getString(label)));
        indicator.setColorFilter(androidx.core.content.ContextCompat.getColor(this,
                R.color.on_surface_variant));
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

    private void showPlaceholder(int title) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(R.string.profile_placeholder_message)
                .setPositiveButton(R.string.action_ok, null)
                .show();
    }

    private String getAppVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException missingPackage) {
            return "";
        }
    }
}
