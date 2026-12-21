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

    private static final long REVEAL_MILLIS = 1100;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean done;
    private boolean fromProfile;
    private MaterialButton openPlan;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.enable(this);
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
        showAnswers(plan);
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

    private static int artFor(String area) {
        String a = area.toLowerCase(java.util.Locale.ROOT);
        if (a.contains("food")) return R.drawable.art_hamburger;
        if (a.contains("transport")) return R.drawable.art_bus;
        if (a.contains("util")) return R.drawable.art_light_bulb;
        if (a.contains("rent") || a.contains("hous")) return R.drawable.art_house;
        if (a.contains("travel")) return R.drawable.art_airplane;
        return R.drawable.art_coin;
    }

    /** Puts the person's own answers on screen: orbiting areas, income and each limit. */
    private void showAnswers(SetupPlan plan) {
        int[] orbit = new int[Math.min(5, plan.getAreas().size())];
        for (int i = 0; i < orbit.length; i++) {
            orbit[i] = artFor(plan.getAreas().get(i));
        }
        ((OnboardingSceneView) findViewById(R.id.plan_scene)).setPlan(
                SetupPlan.GOAL_SAVE.equals(plan.getMainGoal())
                        ? R.drawable.art_money_bag : R.drawable.art_coin, orbit);
        TextView income = findViewById(R.id.tv_income);
        if (plan.getMonthlyIncome() > 0) {
            income.setText(getString(R.string.building_income,
                    MoneyFormatter.format(plan.getMonthlyIncome())));
        } else {
            income.setVisibility(View.GONE);
        }
        android.widget.LinearLayout list = findViewById(R.id.area_list);
        java.util.Map<String, Double> limits = plan.limits();
        double max = 1;
        for (double value : limits.values()) {
            max = Math.max(max, value);
        }
        int delay = 600;
        for (java.util.Map.Entry<String, Double> entry : limits.entrySet()) {
            TextView label = new TextView(this);
            label.setTextAppearance(R.style.TextAppearance_ExpenseTracker_Button);
            label.setText(getString(R.string.building_limit, entry.getKey(),
                    MoneyFormatter.format(entry.getValue())));
            android.widget.ProgressBar bar = new android.widget.ProgressBar(
                    this, null, android.R.attr.progressBarStyleHorizontal);
            bar.setProgressDrawable(androidx.appcompat.content.res.AppCompatResources
                    .getDrawable(this, R.drawable.progress_rounded));
            bar.setMax(1000);
            int target = (int) (1000 * entry.getValue() / max);
            bar.setProgress(Motion.enabled() ? 0 : target);
            list.addView(label);
            list.addView(bar, new android.widget.LinearLayout.LayoutParams(-1,
                    Math.round(10 * getResources().getDisplayMetrics().density)));
            if (Motion.enabled()) {
                android.animation.ObjectAnimator fill =
                        android.animation.ObjectAnimator.ofInt(bar, "progress", target);
                fill.setStartDelay(delay);
                fill.setDuration(1200);
                fill.start();
                delay += 350;
            }
        }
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
                    row.animate().alpha(1f).translationY(0f).setDuration(420)
                            .setInterpolator(new android.view.animation.OvershootInterpolator(1.8f))
                            .start();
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
        ((OnboardingSceneView) findViewById(R.id.plan_scene)).ready();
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
