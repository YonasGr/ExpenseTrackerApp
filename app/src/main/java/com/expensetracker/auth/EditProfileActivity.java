package com.expensetracker.auth;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.data.entity.User;
import com.expensetracker.ui.Initials;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.Feedback;
import com.expensetracker.ui.BaseActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Edit the display name and profile photo without mixing in account security settings. */
public class EditProfileActivity extends BaseActivity {

    private ProfileViewModel viewModel;
    private TextInputLayout nameLayout;
    private TextInputEditText nameInput;
    private String currentEmail = "";
    private ImageView photo;
    private TextView initials;
    private MaterialButton removePhoto;
    private ProgressBar progress;
    private boolean profileLoaded;

    private final ActivityResultLauncher<String[]> photoPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), this::onPhotoPicked);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_edit_profile);
        setUpToolbar(R.string.profile_edit_title, true);

        nameLayout = findViewById(R.id.til_name);
        nameInput = findViewById(R.id.et_name);
        photo = findViewById(R.id.iv_edit_photo);
        initials = findViewById(R.id.tv_edit_initials);
        removePhoto = findViewById(R.id.btn_remove_photo);
        progress = findViewById(R.id.progress);

        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        viewModel.getUser().observe(this, this::showProfile);
        viewModel.getBusy().observe(this, this::showBusy);
        viewModel.getProfileResult().observe(this, this::onProfileResult);

        findViewById(R.id.btn_change_photo).setOnClickListener(v ->
                photoPicker.launch(new String[]{"image/*"}));
        removePhoto.setOnClickListener(v -> {
            ProfilePhotoStore.clear(this);
            showPhoto();
        });
        findViewById(R.id.btn_save_profile).setOnClickListener(v -> saveProfile());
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
        currentEmail = user.email;
        initials.setText(Initials.of(user.fullName));
        if (!profileLoaded) {
            nameInput.setText(user.fullName);
            profileLoaded = true;
        }
    }

    private void onPhotoPicked(Uri uri) {
        if (uri == null) {
            return;
        }
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) {
            // Some document providers offer a temporary URI only; it can still be used now.
        }
        ProfilePhotoStore.save(this, uri.toString());
        showPhoto();
    }

    private void showPhoto() {
        String saved = ProfilePhotoStore.load(this);
        if (saved == null) {
            photo.setVisibility(View.GONE);
            initials.setVisibility(View.VISIBLE);
            removePhoto.setVisibility(View.GONE);
            return;
        }
        try {
            photo.setImageURI(Uri.parse(saved));
            photo.setVisibility(View.VISIBLE);
            initials.setVisibility(View.GONE);
            removePhoto.setVisibility(View.VISIBLE);
        } catch (RuntimeException unreadable) {
            ProfilePhotoStore.clear(this);
            showPhoto();
        }
    }

    private void saveProfile() {
        nameLayout.setError(null);
        String name = nameInput.getText() == null ? "" : nameInput.getText().toString().trim();
        AuthValidator.Error error = AuthValidator.validateName(name);
        if (error != AuthValidator.Error.NONE) {
            nameLayout.setError(getString(AuthMessages.forValidation(error)));
            return;
        }
        viewModel.saveProfile(name, currentEmail);
    }

    private void showBusy(Boolean busy) {
        boolean isBusy = Boolean.TRUE.equals(busy);
        progress.setVisibility(isBusy ? View.VISIBLE : View.GONE);
        findViewById(R.id.btn_save_profile).setEnabled(!isBusy);
    }

    private void onProfileResult(Event<AuthResult> event) {
        AuthResult result = event == null ? null : event.getContentIfNotHandled();
        if (result == null) {
            return;
        }
        if (result.isOk()) {
            Toast.makeText(this, R.string.profile_saved, Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Feedback.error(this, R.string.error_save_failed, null);
        }
    }
}
