package com.expensetracker.onboarding;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.ui.AmountMessages;
import com.expensetracker.ui.AmountParser;
import com.expensetracker.ui.CategoryIcons;
import com.expensetracker.ui.EdgeToEdgeHelper;
import com.expensetracker.ui.InputDialog;
import com.expensetracker.ui.Motion;
import com.expensetracker.ui.HapticActivity;
import com.expensetracker.ui.Navigator;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Five optional questions that shape a starting plan: main goal, pay schedule, income, spending
 * areas and a savings target. Every step can be skipped; finishing hands the answers to
 * {@link BuildingPlanActivity}, which creates the categories, limits and goal.
 */
public class SetupActivity extends HapticActivity {

    /** Set when opened from Profile: Back and Skip return there instead of continuing into the app. */
    public static final String EXTRA_FROM_PROFILE = "from_profile";

    private static final int STEPS = 5;
    private static final String STATE_STEP = "step";
    private static final String STATE_GOAL = "goal";
    private static final String STATE_PAY = "pay";
    private static final String STATE_AREAS = "areas";
    private static final String STATE_CUSTOM = "custom";

    private static final String[] AREA_NAMES = {
            "Rent", "Food", "Transport", "Utilities", "Education", "Health", "Coffee & Fun"};
    private static final String[] AREA_ICONS = {
            "rent", "food", "transport", "utilities", "education", "health", "coffee"};
    private static final List<String> DEFAULT_AREAS =
            Arrays.asList("Rent", "Food", "Transport", "Utilities");

    private final View[] steps = new View[STEPS];
    private int step;
    private boolean fromProfile;
    private String goal = SetupPlan.GOAL_BUDGET;
    private String pay = SetupPlan.PAY_MONTHLY;
    private final Set<String> areas = new LinkedHashSet<>(DEFAULT_AREAS);
    private final List<String> customAreas = new ArrayList<>();

    private TextView stepLabel;
    private android.widget.ProgressBar progress;
    private MaterialButton next;
    private View back;
    private OnboardingIllustrationView illustration;
    private GridLayout grid;
    private TextInputLayout tilIncome;
    private TextInputLayout tilSavings;
    private TextInputEditText etIncome;
    private TextInputEditText etSavings;
    private TextInputEditText etSavingsName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.enable(this);
        // Before sign-in the answers are only held; from Profile an account is required.
        if (getIntent().getBooleanExtra(EXTRA_FROM_PROFILE, false)
                && !ExpensetrackerApp.from(this).getSessionManager().isSignedIn()) {
            Navigator.openLogin(this);
            return;
        }
        setContentView(R.layout.activity_setup);
        EdgeToEdgeHelper.paintedHeader(this, findViewById(R.id.setup_header), 0.10f);
        fromProfile = getIntent().getBooleanExtra(EXTRA_FROM_PROFILE, false);

        int[] ids = {R.id.step_1, R.id.step_2, R.id.step_3, R.id.step_4, R.id.step_5};
        for (int i = 0; i < STEPS; i++) {
            steps[i] = findViewById(ids[i]);
        }
        stepLabel = findViewById(R.id.tv_step);
        progress = findViewById(R.id.pb_setup);
        next = findViewById(R.id.btn_next);
        back = findViewById(R.id.btn_back);
        illustration = findViewById(R.id.setup_illustration);
        grid = findViewById(R.id.grid_areas);
        tilIncome = findViewById(R.id.til_income);
        tilSavings = findViewById(R.id.til_savings);
        etIncome = findViewById(R.id.et_income);
        etSavings = findViewById(R.id.et_savings);
        etSavingsName = findViewById(R.id.et_savings_name);

        if (savedInstanceState != null) {
            step = savedInstanceState.getInt(STATE_STEP);
            goal = savedInstanceState.getString(STATE_GOAL, goal);
            pay = savedInstanceState.getString(STATE_PAY, pay);
            ArrayList<String> savedAreas = savedInstanceState.getStringArrayList(STATE_AREAS);
            if (savedAreas != null) {
                areas.clear();
                areas.addAll(savedAreas);
            }
            ArrayList<String> savedCustom = savedInstanceState.getStringArrayList(STATE_CUSTOM);
            if (savedCustom != null) {
                customAreas.addAll(savedCustom);
            }
        }

        setUpChoices();
        buildAreaGrid();
        back.setOnClickListener(v -> goBack());
        next.setOnClickListener(v -> goNext());
        findViewById(R.id.btn_skip).setOnClickListener(v -> skip());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                goBack();
            }
        });
        showStep();
        askWhoYouAre();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_STEP, step);
        outState.putString(STATE_GOAL, goal);
        outState.putString(STATE_PAY, pay);
        outState.putStringArrayList(STATE_AREAS, new ArrayList<>(areas));
        outState.putStringArrayList(STATE_CUSTOM, new ArrayList<>(customAreas));
    }

    // ---- Steps 1 and 2: single choice ----

    private void setUpChoices() {
        bindChoice(R.id.goal_track, SetupPlan.GOAL_TRACK, true);
        bindChoice(R.id.goal_budget, SetupPlan.GOAL_BUDGET, true);
        bindChoice(R.id.goal_save, SetupPlan.GOAL_SAVE, true);
        bindChoice(R.id.goal_debt, SetupPlan.GOAL_DEBT, true);
        bindChoice(R.id.pay_monthly, SetupPlan.PAY_MONTHLY, false);
        bindChoice(R.id.pay_weekly, SetupPlan.PAY_WEEKLY, false);
        bindChoice(R.id.pay_irregular, SetupPlan.PAY_IRREGULAR, false);
        showChoices();
    }

    private void bindChoice(int viewId, String value, boolean isGoal) {
        findViewById(viewId).setOnClickListener(v -> {
            if (isGoal) {
                goal = value;
            } else {
                pay = value;
            }
            showChoices();
        });
    }

    private void showChoices() {
        mark(R.id.goal_track, R.id.goal_track_check, SetupPlan.GOAL_TRACK.equals(goal));
        mark(R.id.goal_budget, R.id.goal_budget_check, SetupPlan.GOAL_BUDGET.equals(goal));
        mark(R.id.goal_save, R.id.goal_save_check, SetupPlan.GOAL_SAVE.equals(goal));
        mark(R.id.goal_debt, R.id.goal_debt_check, SetupPlan.GOAL_DEBT.equals(goal));
        mark(R.id.pay_monthly, R.id.pay_monthly_check, SetupPlan.PAY_MONTHLY.equals(pay));
        mark(R.id.pay_weekly, R.id.pay_weekly_check, SetupPlan.PAY_WEEKLY.equals(pay));
        mark(R.id.pay_irregular, R.id.pay_irregular_check, SetupPlan.PAY_IRREGULAR.equals(pay));
    }

    private void mark(int tileId, int checkId, boolean selected) {
        findViewById(tileId).setSelected(selected);
        findViewById(checkId).setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
    }

    // ---- Step 4: spending areas ----

    private void buildAreaGrid() {
        grid.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < AREA_NAMES.length; i++) {
            addAreaTile(inflater, AREA_NAMES[i], AREA_ICONS[i]);
        }
        for (String custom : customAreas) {
            addAreaTile(inflater, custom, "custom");
        }
        View add = inflater.inflate(R.layout.item_area_tile, grid, false);
        ((ImageView) add.findViewById(R.id.iv_area_icon)).setImageResource(R.drawable.ic_add);
        ((TextView) add.findViewById(R.id.tv_area_name)).setText(R.string.setup_area_add);
        add.setOnClickListener(v -> askForArea());
        grid.addView(add);
    }

    private void addAreaTile(LayoutInflater inflater, String name, String iconKey) {
        View tile = inflater.inflate(R.layout.item_area_tile, grid, false);
        ((ImageView) tile.findViewById(R.id.iv_area_icon))
                .setImageResource(CategoryIcons.forKey(iconKey));
        ((TextView) tile.findViewById(R.id.tv_area_name)).setText(name);
        tile.setSelected(areas.contains(name));
        tile.setOnClickListener(v -> {
            if (areas.contains(name)) {
                areas.remove(name);
            } else {
                areas.add(name);
            }
            v.setSelected(areas.contains(name));
        });
        grid.addView(tile);
    }

    private void askForArea() {
        InputDialog.showText(this, R.string.setup_area_add_title, R.string.setup_area_add_hint, null,
                input -> validateArea(input.trim()), input -> {
                    String name = input.trim();
                    customAreas.add(name);
                    areas.add(name);
                    buildAreaGrid();
                });
    }

    @Nullable
    private String validateArea(String name) {
        if (name.isEmpty()) {
            return getString(R.string.error_required);
        }
        if (name.length() > 24) {
            return getString(R.string.setup_area_too_long);
        }
        for (String existing : AREA_NAMES) {
            if (existing.equalsIgnoreCase(name)) {
                return getString(R.string.setup_area_exists);
            }
        }
        for (String existing : customAreas) {
            if (existing.equalsIgnoreCase(name)) {
                return getString(R.string.setup_area_exists);
            }
        }
        if ("other".equals(name.toLowerCase(Locale.ROOT))) {
            return getString(R.string.setup_area_exists);
        }
        return null;
    }

    // ---- Navigation ----

    private void showStep() {
        for (int i = 0; i < STEPS; i++) {
            steps[i].setVisibility(i == step ? View.VISIBLE : View.GONE);
        }
        stepLabel.setText(getString(R.string.setup_step_of, step + 1, STEPS));
        progress.setProgress(step + 1);
        illustration.setIllustrationType(step == 3
                ? OnboardingIllustrationView.CATEGORIES
                : step == 1 || step == 4
                        ? OnboardingIllustrationView.BUDGETS
                        : OnboardingIllustrationView.DAILY_ACTIVITY);
        back.setVisibility(step == 0 && !fromProfile ? View.INVISIBLE : View.VISIBLE);
        next.setText(step == STEPS - 1 ? R.string.setup_build : R.string.action_continue);
        findViewById(R.id.scroll_setup).scrollTo(0, 0);
    }

    private void goBack() {
        if (step > 0) {
            step--;
            showStep();
        } else if (fromProfile) {
            finish();
        }
    }

    private void goNext() {
        if (!validateStep()) {
            return;
        }
        if (step < STEPS - 1) {
            step++;
            showStep();
        } else {
            build();
        }
    }

    private boolean validateStep() {
        tilIncome.setError(null);
        tilSavings.setError(null);
        if (step == 2) {
            return validateOptionalAmount(tilIncome, etIncome);
        }
        if (step == 3 && areas.isEmpty()) {
            com.expensetracker.ui.Notice.post(this, R.string.setup_pick_one_area);
            return false;
        }
        if (step == 4) {
            return validateOptionalAmount(tilSavings, etSavings);
        }
        return true;
    }

    /** Both amounts are optional; when something is typed it has to be a valid amount. */
    private boolean validateOptionalAmount(TextInputLayout layout, TextInputEditText field) {
        String text = text(field);
        if (text.isEmpty()) {
            return true;
        }
        String error = AmountMessages.validate(this, text);
        if (error != null) {
            layout.setError(error);
            return false;
        }
        return true;
    }

    private static String text(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private static double amount(String text) {
        if (text.isEmpty()) {
            return 0;
        }
        AmountParser.Result result = AmountParser.parse(text);
        return result.isValid() ? result.value : 0;
    }

    private void askWhoYouAre() {
        android.content.SharedPreferences about = getSharedPreferences("about_me", MODE_PRIVATE);
        if (about.contains("typical")) {
            return;
        }
        String[] typical = {
                "Family allowance,Cost-sharing cash,Scholarship,Tutoring,Dorm and printing,School supplies",
                "Salary,Overtime,Per diem,Bonus,Transport,Rent",
                "Sales,Service fees,Stock to resell,Delivery costs,Money held for others,Seller share",
                "Crop sales,Livestock sales,Dairy and eggs,Seed and fertiliser,Animal feed",
                "Side hustle,Resale commission,Freelance,Money held for others,Seller share",
                "Pension,Rental income,Household money,Medicine,Iddir"};
        boolean[] picked = new boolean[typical.length];
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.about_you_title)
                .setMultiChoiceItems(R.array.about_you, picked,
                        (dialog, which, checked) -> picked[which] = checked)
                .setPositiveButton(R.string.action_save, (dialog, which) -> {
                    java.util.Set<String> names = new java.util.HashSet<>();
                    for (int i = 0; i < picked.length; i++) {
                        if (picked[i]) {
                            java.util.Collections.addAll(names, typical[i].split(","));
                        }
                    }
                    about.edit().putStringSet("typical", names).apply();
                })
                .show();
    }

    private void skip() {
        if (!ExpensetrackerApp.from(this).getSessionManager().isSignedIn()) {
            new SetupPrefs(this).clearPending();
            Navigator.openLogin(this);
            return;
        }
        new SetupPrefs(this).markSetupDone(ExpensetrackerApp.from(this).getSessionManager().getUserId());
        if (fromProfile) {
            finish();
        } else {
            Navigator.openDashboard(this);
        }
    }

    private void build() {
        Intent intent = new Intent(this, BuildingPlanActivity.class)
                .putExtra(BuildingPlanActivity.EXTRA_GOAL, goal)
                .putExtra(BuildingPlanActivity.EXTRA_PAY, pay)
                .putExtra(BuildingPlanActivity.EXTRA_INCOME, amount(text(etIncome)))
                .putExtra(BuildingPlanActivity.EXTRA_SAVINGS, amount(text(etSavings)))
                .putExtra(BuildingPlanActivity.EXTRA_SAVINGS_NAME, text(etSavingsName))
                .putStringArrayListExtra(BuildingPlanActivity.EXTRA_AREAS, new ArrayList<>(areas))
                .putExtra(EXTRA_FROM_PROFILE, fromProfile);
        if (!ExpensetrackerApp.from(this).getSessionManager().isSignedIn()) {
            new SetupPrefs(this).savePending(intent);
            startActivity(new Intent(this, com.expensetracker.auth.LoginActivity.class));
            return;
        }
        startActivity(intent);
        if (fromProfile) {
            finish();
        }
    }
}
