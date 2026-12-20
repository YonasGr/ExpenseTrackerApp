package com.expensetracker.onboarding;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.data.AppDatabase;
import com.expensetracker.ui.EdgeToEdgeHelper;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.MonthPeriod;
import com.expensetracker.ui.Motion;
import com.expensetracker.ui.Navigator;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;

/**
 * Applies the setup answers on a background thread, then reveals what was created one line at a
 * time. Nothing leaves the device. Back is ignored while the plan is being written.
 */
public class BuildingPlanActivity extends AppCompatActivity {

    public static final String EXTRA_GOAL = "goal";
    public static final String EXTRA_PAY = "pay";
    public static final String EXTRA_INCOME = "income";
    public static final String EXTRA_SAVINGS = "savings";
    public static final String EXTRA_SAVINGS_NAME = "savings_name";
    public static final String EXTRA_AREAS = "areas";

    private static final long REVEAL_MILLIS = 450;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean done;
    private boolean fromProfile;
    private MaterialButton openPlan;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdgeHelper.enable(this);
        super.onCreate(savedInstanceState);
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        if (!app.getSessionManager().isSignedIn()) {
            Navigator.openLogin(this);
            return;
        }
        setContentView(R.layout.activity_building_plan);
        EdgeToEdgeHelper.applyRootInsets(findViewById(android.R.id.content));
        fromProfile = getIntent().getBooleanExtra(SetupActivity.EXTRA_FROM_PROFILE, false);
        openPlan = findViewById(R.id.btn_open_plan);
        openPlan.setOnClickListener(v -> Navigator.openDashboard(this));
        for (int id : new int[] {R.id.row_budget, R.id.row_categories, R.id.row_savings}) {
            findViewById(id).setVisibility(View.INVISIBLE);
        }
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (done) {
                    Navigator.openDashboard(BuildingPlanActivity.this);
                }
            }
        });
        if (savedInstanceState == null) {
            start(app);
        } else {
            // Recreated (for example by rotating): the plan was already written, so carry on.
            Navigator.openDashboard(this);
        }
    }

    private void start(ExpensetrackerApp app) {
        SetupPlan plan = new SetupPlan();
        plan.setMainGoal(getIntent().getStringExtra(EXTRA_GOAL));
        plan.setPaySchedule(getIntent().getStringExtra(EXTRA_PAY));
        plan.setMonthlyIncome(getIntent().getDoubleExtra(EXTRA_INCOME, 0));
        plan.setMonthlySavings(getIntent().getDoubleExtra(EXTRA_SAVINGS, 0));
        plan.setSavingsName(getIntent().getStringExtra(EXTRA_SAVINGS_NAME));
        ArrayList<String> areas = getIntent().getStringArrayListExtra(EXTRA_AREAS);
        if (areas != null) {
            plan.getAreas().addAll(areas);
        }
        long userId = app.getSessionManager().getUserId();
        SetupPrefs prefs = new SetupPrefs(this);
        app.getIoExecutor().execute(() -> {
            PlanApplier.Result result = PlanApplier.apply(AppDatabase.getInstance(this),
                    app.getRepository(), app.getPlanningRepository(), userId, plan,
                    MonthPeriod.current());
            prefs.saveAnswers(userId, plan);
            prefs.markSetupDone(userId);
            runOnUiThread(() -> reveal(result));
        });
    }

    private void reveal(PlanApplier.Result result) {
        ((TextView) findViewById(R.id.tv_budget)).setText(result.totalBudget > 0
                ? getString(R.string.building_budget, MoneyFormatter.format(result.totalBudget))
                : getString(R.string.building_budget_none));
        ((TextView) findViewById(R.id.tv_categories)).setText(getResources().getQuantityString(
                R.plurals.building_categories, result.categories, result.categories));
        ((TextView) findViewById(R.id.tv_savings)).setText(result.monthlySavings > 0
                ? getString(R.string.building_savings, MoneyFormatter.format(result.monthlySavings))
                : getString(R.string.building_savings_none));
        int[] rows = {R.id.row_budget, R.id.row_categories, R.id.row_savings};
        for (int i = 0; i < rows.length; i++) {
            View row = findViewById(rows[i]);
            handler.postDelayed(() -> {
                if (Motion.enabled()) {
                    row.setAlpha(0f);
                    row.setTranslationY(12f * getResources().getDisplayMetrics().density);
                    row.setVisibility(View.VISIBLE);
                    row.animate().alpha(1f).translationY(0f).setDuration(240).start();
                } else {
                    row.setAlpha(1f);
                    row.setTranslationY(0f);
                    row.setVisibility(View.VISIBLE);
                }
            }, Motion.enabled() ? REVEAL_MILLIS * (i + 1) : 0L);
        }
        handler.postDelayed(this::finishNow,
                Motion.enabled() ? REVEAL_MILLIS * (rows.length + 1) : 0L);
    }

    private void finishNow() {
        done = true;
        for (int id : new int[] {R.id.row_budget, R.id.row_categories, R.id.row_savings}) {
            View row = findViewById(id);
            row.setAlpha(1f);
            row.setTranslationY(0f);
            row.setVisibility(View.VISIBLE);
        }
        findViewById(R.id.progress).setVisibility(View.GONE);
        ((TextView) findViewById(R.id.tv_plan_title)).setText(R.string.building_done_title);
        ((TextView) findViewById(R.id.tv_plan_subtitle)).setText(R.string.building_done_subtitle);
        openPlan.setEnabled(true);
        Motion.confirmHaptic(openPlan);
        Motion.attachTactilePress(openPlan);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
