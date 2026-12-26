package com.expensetracker.backup;

import android.net.Uri;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.data.AppDatabase;
import com.expensetracker.ui.BaseActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Save the records to a file the person chooses, or bring them back from one. */
public final class BackupActivity extends BaseActivity {

    private static final String EXTRA_LIST = "list";

    private Runnable afterPermission;

    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted && afterPermission != null) {
                    afterPermission.run();
                } else if (!granted) {
                    Toast.makeText(this, R.string.backup_no_permission, Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<String[]> open = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    confirm(uri);
                }
            });

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!requireSession()) {
            return;
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        MaterialToolbar toolbar = new MaterialToolbar(this);
        toolbar.setId(R.id.toolbar);
        root.addView(toolbar);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        int pad = getResources().getDimensionPixelSize(R.dimen.screen_padding);
        body.setPadding(pad, pad, pad, pad);
        boolean listing = getIntent().getBooleanExtra(EXTRA_LIST, false);
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(body);
        root.addView(scroll);
        setContentView(root);
        setUpToolbar(listing ? R.string.backup_restore : R.string.backup_title, true);
        TextView about = new TextView(this);
        about.setText(listing ? R.string.backup_list_about : R.string.backup_about);
        body.addView(about);
        if (listing) {
            withStorage(() -> showBackups(body));
        } else {
            addButton(body, getString(R.string.backup_save),
                    () -> withStorage(() -> run(null, true)));
            addButton(body, getString(R.string.backup_restore), () -> startActivity(
                    new android.content.Intent(this, BackupActivity.class)
                            .putExtra(EXTRA_LIST, true)));
        }
    }

    private MaterialButton addButton(LinearLayout body, String label, Runnable action) {
        MaterialButton button = new MaterialButton(this);
        button.setText(label);
        button.setOnClickListener(v -> action.run());
        body.addView(button, spaced());
        return button;
    }

    private LinearLayout.LayoutParams spaced() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = getResources().getDimensionPixelSize(R.dimen.space_lg);
        return params;
    }

    /** Android 9 and older need permission to use the Download folder. */
    private void withStorage(Runnable action) {
        String write = android.Manifest.permission.WRITE_EXTERNAL_STORAGE;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q
                || checkSelfPermission(write) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            action.run();
        } else {
            afterPermission = action;
            permission.launch(write);
        }
    }

    /** A drop-down of earlier backups, with one Restore button under it. */
    private void showBackups(LinearLayout body) {
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        app.getIoExecutor().execute(() -> {
            java.util.List<BackupFiles.Entry> entries = BackupFiles.list(app);
            runOnUiThread(() -> {
                java.util.List<String> labels = new java.util.ArrayList<>();
                labels.add(getString(R.string.backup_choose));
                for (BackupFiles.Entry entry : entries) {
                    labels.add(entry.name.replace("extrack-", "").replace(".json", ""));
                }
                // Backups made before a reinstall can only be reached through the file picker.
                labels.add(getString(R.string.backup_other_file));
                android.widget.Spinner choices = new android.widget.Spinner(this);
                android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(
                        this, R.layout.item_spinner, labels);
                adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
                choices.setAdapter(adapter);
                body.addView(choices, spaced());
                addButton(body, getString(R.string.backup_restore), () -> {
                    int position = choices.getSelectedItemPosition();
                    if (position == 0) {
                        Toast.makeText(this, R.string.backup_choose, Toast.LENGTH_SHORT).show();
                    } else if (position > entries.size()) {
                        open.launch(new String[]{"*/*"});
                    } else {
                        confirm(entries.get(position - 1).uri);
                    }
                });
            });
        });
    }

    private void confirm(Uri uri) {
        new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.backup_replace)
                .setPositiveButton(R.string.backup_restore, (d, w) -> run(uri, false))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void run(Uri uri, boolean saving) {
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        long userId = app.getSessionManager().getUserId();
        app.getIoExecutor().execute(() -> {
            int message;
            try {
                AppDatabase db = AppDatabase.getInstance(app);
                if (saving) {
                    byte[] bytes = BackupStore.export(db, userId).getBytes(StandardCharsets.UTF_8);
                    BackupFiles.save(app, bytes);
                    message = R.string.backup_saved;
                } else {
                    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                    try (InputStream in = app.getContentResolver().openInputStream(uri)) {
                        byte[] chunk = new byte[8192];
                        for (int n; (n = in.read(chunk)) != -1; ) {
                            buffer.write(chunk, 0, n);
                        }
                    }
                    BackupStore.restore(db, userId,
                            new String(buffer.toByteArray(), StandardCharsets.UTF_8));
                    message = R.string.backup_restored;
                }
            } catch (Exception e) {
                message = saving ? R.string.backup_save_failed : R.string.backup_restore_failed;
            }
            int shown = message;
            runOnUiThread(() -> Toast.makeText(app, shown, Toast.LENGTH_LONG).show());
        });
    }
}
