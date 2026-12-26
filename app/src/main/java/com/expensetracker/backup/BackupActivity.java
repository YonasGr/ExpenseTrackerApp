package com.expensetracker.backup;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.data.AppDatabase;
import com.expensetracker.ui.BaseActivity;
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
        setContentView(R.layout.activity_backup);
        boolean listing = getIntent().getBooleanExtra(EXTRA_LIST, false);
        setUpToolbar(listing ? R.string.backup_restore : R.string.backup_title, true);
        ((TextView) findViewById(R.id.tv_about)).setText(
                listing ? R.string.backup_list_about : R.string.backup_about);
        View restore = findViewById(R.id.btn_restore);
        if (listing) {
            ((View) findViewById(R.id.btn_save).getParent()).setVisibility(View.GONE);
            withStorage(this::showBackups);
        } else {
            findViewById(R.id.btn_save).setOnClickListener(
                    v -> withStorage(() -> run(null, true)));
            restore.setOnClickListener(v -> startActivity(
                    new android.content.Intent(this, BackupActivity.class)
                            .putExtra(EXTRA_LIST, true)));
        }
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
    private void showBackups() {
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
                android.widget.Spinner choices = findViewById(R.id.spinner_backups);
                android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(
                        this, R.layout.item_spinner, labels);
                adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
                choices.setAdapter(adapter);
                choices.setVisibility(View.VISIBLE);
                findViewById(R.id.btn_restore).setOnClickListener(v -> {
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
        View button = findViewById(saving ? R.id.btn_save : R.id.btn_restore);
        View progress = findViewById(saving ? R.id.progress_save : R.id.progress_restore);
        com.expensetracker.ui.LoadingButton.show(button, progress, true);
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
            runOnUiThread(() -> {
                com.expensetracker.ui.LoadingButton.show(button, progress, false);
                Toast.makeText(this, shown, Toast.LENGTH_LONG).show();
            });
        });
    }
}
