package com.expensetracker.auth;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.onboarding.SetupPrefs;
import com.expensetracker.sms.SmsImporter;
import com.expensetracker.sms.SmsSyncPrefs;
import com.expensetracker.ui.EdgeToEdgeHelper;
import com.expensetracker.ui.HapticActivity;
import com.expensetracker.ui.Motion;
import com.expensetracker.ui.Navigator;
import com.expensetracker.ui.Notice;

import java.util.ArrayList;
import java.util.List;

/** Explains optional access before Android presents its permission dialogs. */
public class PermissionsActivity extends HapticActivity {

    private final ActivityResultLauncher<String[]> permissions = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (granted(Manifest.permission.READ_SMS)
                        && granted(Manifest.permission.RECEIVE_SMS)) {
                    startSync();
                }
                continueToPlan();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.enable(this);
        setContentView(R.layout.activity_permissions);
        EdgeToEdgeHelper.paintedHeader(this,
                findViewById(R.id.permissions_header), 0.1f);

        findViewById(R.id.btn_allow_permissions).setOnClickListener(v -> {
            Motion.tapHaptic(v);
            requestPermissions();
        });
        findViewById(R.id.btn_skip_permissions).setOnClickListener(v -> {
            Motion.tapHaptic(v);
            continueToPlan();
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                continueToPlan();
            }
        });
    }

    private void requestPermissions() {
        List<String> wanted = new ArrayList<>();
        wanted.add(Manifest.permission.RECEIVE_SMS);
        wanted.add(Manifest.permission.READ_SMS);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            wanted.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        permissions.launch(wanted.toArray(new String[0]));
    }

    private boolean granted(String permission) {
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    private void startSync() {
        SmsSyncPrefs.setEnabled(this, true);
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        long userId = app.getSessionManager().getUserId();
        app.getIoExecutor().execute(() -> {
            SmsImporter.Report report =
                    SmsImporter.importPast(app, app.getRepository(), userId);
            Notice.post(app, SmsImporter.summary(app, report));
        });
    }

    private void continueToPlan() {
        continueToPlan(this);
    }

    static void continueToPlan(Activity from) {
        SetupPrefs prefs = new SetupPrefs(from);
        prefs.markPermissionsAsked();
        SmsSyncPrefs.setAskOnHome(from, false);
        Intent plan = prefs.takePending(from);
        if (plan != null) {
            from.startActivity(plan.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            from.finish();
        } else {
            Navigator.openDashboard(from);
        }
    }
}
