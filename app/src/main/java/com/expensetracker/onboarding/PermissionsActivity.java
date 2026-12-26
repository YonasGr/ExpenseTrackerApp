package com.expensetracker.onboarding;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.sms.SmsImporter;
import com.expensetracker.sms.SmsSyncPrefs;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.LoadingButton;
import com.expensetracker.ui.Navigator;
import com.expensetracker.ui.Notice;

import java.util.ArrayList;
import java.util.List;

/** Right after sign-in: says why each permission helps, then asks for them together. */
public final class PermissionsActivity extends BaseActivity {

    private final ActivityResultLauncher<String[]> request = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (granted(Manifest.permission.READ_SMS)
                        && granted(Manifest.permission.RECEIVE_SMS)) {
                    startSync();
                }
                next();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        if (new SetupPrefs(this).werePermissionsAsked()) {
            next();
            return;
        }
        setContentView(R.layout.activity_permissions);
        // Android 10 and newer save backups without any file permission.
        boolean needsStorage = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q;
        findViewById(R.id.tv_perm_storage).setVisibility(needsStorage ? View.VISIBLE : View.GONE);
        findViewById(R.id.btn_allow).setOnClickListener(v -> {
            LoadingButton.show(v, findViewById(R.id.progress), true);
            List<String> wanted = new ArrayList<>();
            wanted.add(Manifest.permission.RECEIVE_SMS);
            wanted.add(Manifest.permission.READ_SMS);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                wanted.add(Manifest.permission.POST_NOTIFICATIONS);
            }
            if (needsStorage) {
                wanted.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
            request.launch(wanted.toArray(new String[0]));
        });
        findViewById(R.id.btn_later).setOnClickListener(v -> next());
    }

    private boolean granted(String permission) {
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    private void startSync() {
        SmsSyncPrefs.setEnabled(this, true);
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        long userId = app.getSessionManager().getUserId();
        app.getIoExecutor().execute(() -> {
            SmsImporter.Report report = SmsImporter.importPast(app, app.getRepository(), userId);
            Notice.post(app, SmsImporter.summary(app, report));
        });
    }

    private void next() {
        SetupPrefs prefs = new SetupPrefs(this);
        prefs.markPermissionsAsked();
        SmsSyncPrefs.setAskOnHome(this, false); // the home screen must not ask a second time
        Intent plan = prefs.takePending(this);
        if (plan != null) {
            startActivity(plan);
            finish();
        } else {
            Navigator.openDashboard(this);
        }
    }
}
