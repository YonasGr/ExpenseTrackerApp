package com.expensetracker.sms;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.ui.BaseActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;

/** Turns bank-message sync on or off and imports past messages. */
public class SmsSyncActivity extends BaseActivity {

    private MaterialSwitch toggle;
    private MaterialButton importButton;
    private TextView status;
    private TextView report;
    private boolean updating;
    private final ActivityResultLauncher<String[]> permission = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (hasPermission()) {
                    SmsSyncPrefs.setEnabled(this, true);
                    importPast();
                } else {
                    Snackbar.make(toggle, R.string.sms_sync_denied, Snackbar.LENGTH_LONG).show();
                }
                refresh();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_sms_sync);
        setUpToolbar(R.string.sms_sync_title, true);
        toggle = findViewById(R.id.switch_sms_sync);
        importButton = findViewById(R.id.btn_sms_import);
        status = findViewById(R.id.tv_sms_status);
        report = findViewById(R.id.tv_sms_report);
        toggle.setOnCheckedChangeListener((v, on) -> {
            if (updating) {
                return;
            }
            if (!on) {
                SmsSyncPrefs.setEnabled(this, false);
            } else if (hasPermission()) {
                SmsSyncPrefs.setEnabled(this, true);
            } else {
                permission.launch(new String[] {Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS});
            }
            refresh();
        });
        importButton.setOnClickListener(v -> importPast());
        refresh();
    }

    private boolean hasPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    private void refresh() {
        updating = true;
        boolean on = SmsSyncPrefs.isEnabled(this) && hasPermission();
        toggle.setChecked(on);
        importButton.setEnabled(on);
        status.setText(on ? R.string.sms_sync_on : R.string.sms_sync_off);
        String last = SmsSyncPrefs.getReport(this);
        report.setText(last.isEmpty() ? getString(R.string.sms_sync_no_report) : last);
        updating = false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (toggle != null) {
            refresh();
        }
    }

    private void importPast() {
        ExpensetrackerApp app = (ExpensetrackerApp) getApplication();
        long userId = app.getSessionManager().getUserId();
        importButton.setEnabled(false);
        app.getIoExecutor().execute(() -> {
            SmsImporter.Report counts = SmsImporter.importPast(getApplicationContext(), app.getRepository(), userId);
            runOnUiThread(() -> {
                if (isDestroyed()) {
                    return;
                }
                importButton.setEnabled(true);
                refresh();
                Snackbar.make(toggle, getString(R.string.sms_sync_done, counts.added, counts.duplicates),
                        Snackbar.LENGTH_LONG).show();
            });
        });
    }
}
