package com.expensetracker.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.ui.BaseActivity;

/** Entry point for the focused security forms. */
public class SecurityActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_security);
        setUpToolbar(R.string.security_title, true);

        configureRow(R.id.row_email, R.drawable.ic_profile, R.string.security_change_email);
        configureRow(R.id.row_password, R.drawable.ic_lock, R.string.security_change_password);
        long userId = ExpensetrackerApp.from(this).getSessionManager().getUserId();
        int pinTitle = AppPinCredentialStore.hasPin(this, userId)
                ? R.string.security_change_pin : R.string.security_app_pin;
        configureRow(R.id.row_pin, R.drawable.ic_lock, pinTitle);
        findViewById(R.id.row_email).setOnClickListener(v ->
                startActivity(new Intent(this, ChangeEmailActivity.class)));
        findViewById(R.id.row_password).setOnClickListener(v ->
                startActivity(new Intent(this, ChangePasswordActivity.class)));
        findViewById(R.id.row_pin).setOnClickListener(v ->
                startActivity(new Intent(this, PinSetupActivity.class)));
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void configureRow(int rowId, int iconId, int titleId) {
        View row = findViewById(rowId);
        ((ImageView) row.findViewById(R.id.iv_row_icon)).setImageResource(iconId);
        ((TextView) row.findViewById(R.id.tv_row_title)).setText(titleId);
    }
}
