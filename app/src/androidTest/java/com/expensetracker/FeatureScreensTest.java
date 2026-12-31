package com.expensetracker;

import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.hasChildCount;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.Matchers.hasToString;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.SystemClock;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.NoMatchingViewException;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;

import com.expensetracker.auth.AppearanceActivity;
import com.expensetracker.auth.ProfileActivity;
import com.expensetracker.budget.BudgetActivity;
import com.expensetracker.budget.CategoryActivity;
import com.expensetracker.data.AppDatabase;
import com.expensetracker.data.Repository;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.onboarding.OnboardingActivity;
import com.expensetracker.planning.GoalsActivity;
import com.expensetracker.planning.PlansActivity;
import com.expensetracker.planning.RecurringActivity;
import com.expensetracker.reports.ReportsActivity;
import com.expensetracker.transaction.TransactionFormActivity;
import com.expensetracker.transaction.TransactionListActivity;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.MonthPeriod;
import com.expensetracker.ui.ThemeSetting;

import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import org.hamcrest.Matcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Walks through the budget, category, search, repeating and goal screens as a new user. */
@RunWith(AndroidJUnit4.class)
public class FeatureScreensTest {

    private static final long WAIT_MILLIS = 10_000; // database work is invisible to Espresso

    private Context context;
    private AppDatabase db;
    private Repository repository;
    private long userId;

    @Before
    public void signInAsNewUser() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        ExpensetrackerApp app = ExpensetrackerApp.from(context);
        db = AppDatabase.getInstance(context);
        repository = app.getRepository();
        userId = repository.register("Screen Test",
                "screen" + System.nanoTime() + "@example.com", "secret123").getUserId();
        app.getSessionManager().signIn(userId);
    }

    @After
    public void signOut() {
        ExpensetrackerApp.from(context).getSessionManager().signOut();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(
                () -> ThemeSetting.save(context, ThemeSetting.AUTO));
    }

    private static void waitFor(Matcher<View> matcher) throws InterruptedException {
        long deadline = SystemClock.uptimeMillis() + WAIT_MILLIS;
        while (true) {
            try {
                onView(matcher).check(matches(isDisplayed()));
                return;
            } catch (NoMatchingViewException | AssertionError e) {
                if (SystemClock.uptimeMillis() > deadline) {
                    throw e;
                }
                Thread.sleep(100);
            }
        }
    }

    private static void fill(int viewId, String text) {
        onView(withId(viewId)).perform(replaceText(text), closeSoftKeyboard());
    }

    private long saveExpense(String category, double amount, String note) {
        Category found = db.categoryDao().findByName(userId, EntryType.EXPENSE, category);
        Transaction t = new Transaction();
        t.userId = userId;
        t.type = EntryType.EXPENSE;
        t.categoryId = found.id;
        t.amount = amount;
        t.note = note;
        t.date = Dates.today();
        repository.saveTransaction(t);
        long id = 1;
        while (repository.findTransaction(userId, id) == null) {
            id++; // a fresh user's first entry; ids are not returned by the save
        }
        return id;
    }

    private void saveExpenseOnDate(String category, double amount, String note, long date) {
        Category found = db.categoryDao().findByName(userId, EntryType.EXPENSE, category);
        Transaction t = new Transaction();
        t.userId = userId;
        t.type = EntryType.EXPENSE;
        t.categoryId = found.id;
        t.amount = amount;
        t.note = note;
        t.date = date;
        repository.saveTransaction(t);
    }

    @Test
    public void createACategoryWithAnIcon() throws Exception {
        try (ActivityScenario<CategoryActivity> ignored =
                     ActivityScenario.launch(CategoryActivity.class)) {
            onView(withId(R.id.fab_add)).perform(click());
            fill(R.id.et_name, "food");
            onView(withText(R.string.action_save)).perform(click());
            waitFor(withText(R.string.error_category_name_taken));

            fill(R.id.et_name, "Gym");
            onView(withContentDescription("fitness icon")).perform(scrollTo(), click());
            onView(withText(R.string.action_save)).perform(click());
            fill(R.id.et_category_search, "Gym");
            waitFor(withId(R.id.tv_name));
            onView(withId(R.id.tv_name)).check(matches(withText("Gym")));
        }
        assertEquals("fitness",
                db.categoryDao().findByName(userId, EntryType.EXPENSE, "Gym").iconKey);
    }

    @Test
    public void categorySearchExpandsMatchesAndShowsNoResultState() throws Exception {
        try (ActivityScenario<CategoryActivity> ignored =
                     ActivityScenario.launch(CategoryActivity.class)) {
            waitFor(withText("Food"));
            fill(R.id.et_category_search, "food");
            waitFor(withText("Groceries"));
            fill(R.id.et_category_search, "no-category-matches-this");
            waitFor(withText(R.string.category_search_empty));
        }
    }

    @Test
    public void profileShowsAllSettingsInScannableGroups() {
        try (ActivityScenario<ProfileActivity> scenario =
                     ActivityScenario.launch(ProfileActivity.class)) {
            scenario.onActivity(activity -> {
                assertTrue(activity.findViewById(R.id.row_sms_sync) != null);
                assertTrue(activity.findViewById(R.id.row_categories) != null);
                assertTrue(activity.findViewById(R.id.row_goals) != null);
                assertTrue(activity.findViewById(R.id.row_recurring) != null);
                assertTrue(activity.findViewById(R.id.row_payees) != null);
                assertTrue(activity.findViewById(R.id.row_appearance) != null);
                assertTrue(activity.findViewById(R.id.row_notifications) != null);
                assertTrue(activity.findViewById(R.id.row_security) != null);
                assertTrue(activity.findViewById(R.id.row_language) != null);
                assertTrue(activity.findViewById(R.id.row_backup) != null);
                assertTrue(activity.findViewById(R.id.row_setup) != null);
                assertTrue(activity.findViewById(R.id.row_about) != null);
                assertTrue(activity.findViewById(R.id.row_terms) != null);
                assertTrue(activity.findViewById(R.id.btn_sign_out) != null);
            });
            onView(withId(R.id.tv_profile_heading))
                    .check(matches(withText(R.string.profile_title)));
            onView(withText(R.string.profile_quiet_history)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void onboardingMovesThroughAllThreePages() throws Exception {
        try (ActivityScenario<OnboardingActivity> scenario =
                     ActivityScenario.launch(OnboardingActivity.class)) {
            waitFor(withText(R.string.welcome_1_title));
            assertOnboardingPage(scenario, 0);
            assertOnboardingHeaderVisible();
            onView(withId(R.id.btn_back)).check(matches(not(isDisplayed())));
            onView(withId(R.id.btn_next)).perform(click());
            waitFor(withText(R.string.welcome_2_title));
            assertOnboardingPage(scenario, 1);
            assertOnboardingHeaderVisible();
            onView(withId(R.id.btn_back)).check(matches(isDisplayed()));
            onView(withId(R.id.btn_next)).perform(click());
            waitFor(withText(R.string.welcome_3_title));
            assertOnboardingPage(scenario, 2);
            assertOnboardingHeaderVisible();
            onView(withId(R.id.btn_back)).check(matches(isDisplayed()));
            onView(withId(R.id.btn_next))
                    .check(matches(withText(R.string.welcome_cta_setup)));
        }
    }

    @Test
    public void setupMovesThroughAllFiveSteps() throws Exception {
        SharedPreferences about = context.getSharedPreferences("about_me", Context.MODE_PRIVATE);
        boolean hadTypical = about.contains("typical");
        Set<String> originalTypical = new HashSet<>(
                about.getStringSet("typical", Collections.emptySet()));
        about.edit().putStringSet("typical", Collections.emptySet()).commit();
        try {
            try (ActivityScenario<com.expensetracker.onboarding.SetupActivity> scenario =
                         ActivityScenario.launch(
                                 com.expensetracker.onboarding.SetupActivity.class)) {
                int[] stepIds = {
                        R.id.step_1, R.id.step_2, R.id.step_3, R.id.step_4, R.id.step_5
                };
                int[] titles = {
                        R.string.setup_1_title, R.string.setup_2_title, R.string.setup_3_title,
                        R.string.setup_4_title, R.string.setup_5_title
                };
                for (int step = 0; step < stepIds.length; step++) {
                    if (step > 0) {
                        onView(withId(R.id.btn_next)).perform(click());
                    }
                    waitFor(withText(context.getString(R.string.setup_step_of, step + 1, 5)));
                    waitFor(withId(stepIds[step]));
                    onView(withText(titles[step])).check(matches(isDisplayed()));
                    int expectedProgress = step + 1;
                    scenario.onActivity(activity ->
                            assertEquals(expectedProgress, ((ProgressBar)
                                    activity.findViewById(R.id.pb_setup)).getProgress()));
                }
                onView(withId(R.id.btn_next))
                        .check(matches(withText(R.string.setup_build)));
            }
        } finally {
            SharedPreferences.Editor editor = about.edit();
            if (hadTypical) {
                editor.putStringSet("typical", originalTypical);
            } else {
                editor.remove("typical");
            }
            editor.commit();
        }
    }

    private void assertOnboardingPage(ActivityScenario<OnboardingActivity> scenario, int page) {
        scenario.onActivity(activity -> assertEquals(page,
                ((ViewPager2) activity.findViewById(R.id.pager_onboarding)).getCurrentItem()));
    }

    private void assertOnboardingHeaderVisible() {
        onView(withId(R.id.iv_brand_mark)).check(matches(isDisplayed()));
        onView(withText(R.string.app_name)).check(matches(isDisplayed()));
        onView(withId(R.id.btn_skip)).check(matches(isDisplayed()));
    }

    @Test
    public void searchFindsANoteAndSaysWhenNothingMatches() throws Exception {
        saveExpense("Food", 75, "Pizza night");
        try (ActivityScenario<TransactionListActivity> ignored =
                     ActivityScenario.launch(TransactionListActivity.class)) {
            onView(withId(R.id.btn_search)).perform(click());
            fill(R.id.et_search, "pizza");
            waitFor(withText(containsString("Pizza night")));
            onView(withId(R.id.chart_dots)).check(matches(not(isDisplayed())));
            onView(withId(R.id.month_selector)).check(matches(not(isDisplayed())));
            waitFor(withText(R.string.transactions_search_scope));
            fill(R.id.et_search, "taxi");
            waitFor(withText(R.string.transactions_search_empty));
        }
    }

    @Test
    public void emptyMonthAndFilteredResultsHaveDistinctMessages() throws Exception {
        try (ActivityScenario<TransactionListActivity> ignored =
                     ActivityScenario.launch(TransactionListActivity.class)) {
            waitFor(withText(R.string.transactions_empty));
        }

        saveExpense("Food", 75, "Pizza night");
        try (ActivityScenario<TransactionListActivity> ignored =
                     ActivityScenario.launch(TransactionListActivity.class)) {
            onView(withId(R.id.chip_income)).perform(click());
            waitFor(withText(R.string.transactions_filter_empty));
            onView(withId(R.id.btn_clear_search)).perform(click());
            waitFor(withText(containsString("Pizza night")));
        }
    }

    @Test
    public void budgetSeparatesLimitedAndActiveUnbudgetedCategories() throws Exception {
        Category food = db.categoryDao().findByName(userId, EntryType.EXPENSE, "Food");
        Category rent = db.categoryDao().findByName(userId, EntryType.EXPENSE, "Rent");
        repository.setBudgetLimit(userId, food.id, MonthPeriod.current(), 500);
        repository.setBudgetLimit(userId, rent.id, MonthPeriod.current(), 100);
        saveExpense("Food", 200, "Groceries");
        saveExpense("Rent", 150, "Rent");
        saveExpense("Other", 50, "Cash purchase");

        try (ActivityScenario<BudgetActivity> ignored =
                     ActivityScenario.launch(BudgetActivity.class)) {
            waitFor(withText(containsString("200 spent · 300 left of 500")));
            waitFor(withText("50 spent · set limit"));
            onView(withText("Utilities")).check(doesNotExist());
            onView(withId(R.id.btn_set_limit)).check(matches(not(isDisplayed())));
            ignored.onActivity(activity -> {
                LinearLayout list = activity.findViewById(R.id.list_budget);
                View firstRow = list.getChildAt(0);
                TextView title = firstRow.findViewById(R.id.tv_title);
                assertEquals("Rent", title.getText().toString());
            });
        }
    }

    @Test
    public void budgetOffersAFirstLimitActionWhenNoLimitsExist() throws Exception {
        try (ActivityScenario<BudgetActivity> ignored =
                     ActivityScenario.launch(BudgetActivity.class)) {
            waitFor(withId(R.id.btn_set_limit));
            waitFor(withId(R.id.tv_unlimited_empty));
            onView(withId(R.id.btn_set_limit)).perform(click());
            waitFor(withText(R.string.budget_choose_category));
            onData(hasToString("Food")).perform(click());
            onView(withText(R.string.budget_set_limit_title))
                    .inRoot(isDialog()).check(matches(isDisplayed()));
        }
    }

    @Test
    public void budgetSectionsShowMoreRowsOnDemand() throws Exception {
        String[] limited = {"Food", "Transport", "Rent", "Utilities", "Health", "Education"};
        String[] unbudgeted = {"Groceries", "Coffee and tea", "Shopping", "Mobile and data",
                "Internet"};
        for (String name : limited) {
            Category category = db.categoryDao().findByName(userId, EntryType.EXPENSE, name);
            repository.setBudgetLimit(userId, category.id, MonthPeriod.current(), 1000);
        }
        for (String name : unbudgeted) {
            saveExpense(name, 100, name);
        }

        try (ActivityScenario<BudgetActivity> ignored =
                     ActivityScenario.launch(BudgetActivity.class)) {
            onView(withId(R.id.btn_show_more_limited)).perform(scrollTo());
            onView(withId(R.id.list_budget)).check(matches(hasChildCount(5)));
            onView(withId(R.id.btn_show_more_limited)).perform(scrollTo(), click());
            onView(withId(R.id.list_budget)).check(matches(hasChildCount(6)));

            onView(withId(R.id.btn_show_more_unlimited)).perform(scrollTo());
            onView(withId(R.id.list_unlimited)).check(matches(hasChildCount(4)));
            onView(withId(R.id.btn_show_more_unlimited)).perform(scrollTo(), click());
            onView(withId(R.id.list_unlimited)).check(matches(hasChildCount(5)));
        }
    }

    @Test
    public void clearingSearchInCategoryKeepsItsCategoryScope() throws Exception {
        Category food = db.categoryDao().findByName(userId, EntryType.EXPENSE, "Food");
        Category utilities = db.categoryDao().findByName(userId, EntryType.EXPENSE, "Utilities");
        saveExpense("Food", 75, "Pizza night");
        saveExpense("Groceries", 50, "Market");
        Intent emptyCategory = new Intent(context, TransactionListActivity.class)
                .putExtra("category_id", utilities.id)
                .putExtra("category_name", utilities.name)
                .putExtra("category_type", utilities.type);
        try (ActivityScenario<TransactionListActivity> ignored =
                     ActivityScenario.launch(emptyCategory)) {
            waitFor(withText(R.string.transactions_category_empty));
        }

        Intent category = new Intent(context, TransactionListActivity.class)
                .putExtra("category_id", food.id)
                .putExtra("category_name", food.name)
                .putExtra("category_type", food.type);

        try (ActivityScenario<TransactionListActivity> ignored =
                     ActivityScenario.launch(category)) {
            onView(withId(R.id.btn_search)).perform(click());
            fill(R.id.et_search, "taxi");
            waitFor(withText(R.string.transactions_search_empty));
            onView(withId(R.id.btn_clear_search)).perform(click());
            waitFor(withText(containsString("Pizza night")));
            onView(withText("Market")).check(doesNotExist());
        }
    }

    @Test
    public void reportsLeadWithVisualComparisonAndCategoryMix() throws Exception {
        MonthPeriod month = MonthPeriod.current();
        int today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
        Calendar earlierDate = Calendar.getInstance();
        earlierDate.setTimeInMillis(month.previous().startMillis());
        earlierDate.set(Calendar.DAY_OF_MONTH, Math.min(today,
                earlierDate.getActualMaximum(Calendar.DAY_OF_MONTH)));
        if (today < month.daysInMonth()) {
            saveExpenseOnDate("Rent", 900, "Future rent", month.endOfDay(today + 1));
        }
        saveExpenseOnDate("Food", 300, "Current lunch", Dates.today());
        saveExpenseOnDate("Groceries", 120, "Current market", Dates.today());
        saveExpenseOnDate("Transport", 80, "Current taxi", Dates.today());
        saveExpenseOnDate("Food", 200, "Earlier lunch", earlierDate.getTimeInMillis());
        saveExpenseOnDate("Groceries", 50, "Earlier market", earlierDate.getTimeInMillis());
        saveExpenseOnDate("Transport", 50, "Earlier taxi", earlierDate.getTimeInMillis());

        try (ActivityScenario<ReportsActivity> scenario =
                     ActivityScenario.launch(ReportsActivity.class)) {
            waitFor(withId(R.id.chart_waffle));
            waitFor(withText("Food"));
            scenario.onActivity(activity -> {
                TextView finding = activity.findViewById(R.id.tv_headline);
                assertEquals("↑ ETB 200", finding.getText().toString());
                assertTrue(finding.getContentDescription().toString()
                        .contains("Recorded expenses"));
                assertTrue(finding.getContentDescription().toString().contains(month.label()));
                assertTrue(finding.getContentDescription().toString()
                        .contains(month.previous().label()));
                assertEquals("500", ((TextView) activity.findViewById(R.id.tv_expense))
                        .getText().toString());

                String chartDescription = activity.findViewById(R.id.chart_average)
                        .getContentDescription().toString();
                assertTrue(chartDescription.contains("Daily recorded expenses"));
                assertTrue(chartDescription.contains("ETB"));
                assertTrue(chartDescription.contains(month.label()));
                assertTrue(((TextView) activity.findViewById(R.id.tv_trend_values))
                        .getText().toString().contains("Day 1:"));
                String waffleDescription = activity.findViewById(R.id.chart_waffle)
                        .getContentDescription().toString();
                assertTrue(waffleDescription.contains("100 squares"));
                assertTrue(waffleDescription.contains("Food"));
                String shiftDescription = activity.findViewById(R.id.chart_shift)
                        .getContentDescription().toString();
                assertTrue(shiftDescription.contains("Food"));
                assertTrue(shiftDescription.contains("Food: 67 percent"));
                assertTrue(shiftDescription.contains("Groceries: 17 percent"));
                assertTrue(shiftDescription.contains("Transport: 16 percent"));
                assertTrue(shiftDescription.contains(month.previous().label()));
                assertTrue(shiftDescription.contains(month.label()));

                LinearLayout categories = activity.findViewById(R.id.list_categories);
                assertEquals(3, categories.getChildCount());
                assertEquals("Food", ((TextView) categories.getChildAt(0)
                        .findViewById(R.id.tv_legend_name)).getText().toString());
                assertEquals("Groceries", ((TextView) categories.getChildAt(1)
                        .findViewById(R.id.tv_legend_name)).getText().toString());
            });
            onView(withText("Food")).perform(scrollTo(), click());
            waitFor(withText("Current lunch"));
        }
    }

    @Test
    public void editingShowsTheStoredCategoryAndDuplicateMakesASecondEntry() throws Exception {
        long id = saveExpense("Utilities", 320, "Power");
        Transaction stored = repository.findTransaction(userId, id);
        stored.smsRef = "telebirr:message-ref";
        repository.saveTransaction(stored);
        Intent edit = new Intent(context, TransactionFormActivity.class)
                .putExtra(TransactionFormActivity.EXTRA_ID, id);
        try (ActivityScenario<TransactionFormActivity> ignored = ActivityScenario.launch(edit)) {
            waitFor(withText("Utilities"));
            waitFor(withText("Imported from Telebirr"));
            onView(withId(R.id.btn_duplicate)).perform(click());
            waitFor(withId(R.id.btn_category));
            waitFor(withText("Utilities"));
            onView(withId(R.id.tv_source)).check(matches(not(isDisplayed())));
            onView(withId(R.id.btn_save)).perform(click());
            waitForCount(2);
        }
    }

    @Test
    public void categoryCanBeSearchedAndDetailsExpandedBeforeSaving() throws Exception {
        try (ActivityScenario<TransactionFormActivity> ignored =
                     ActivityScenario.launch(TransactionFormActivity.class)) {
            waitFor(withId(R.id.btn_category));
            onView(withId(R.id.et_amount)).perform(closeSoftKeyboard());
            onView(withId(R.id.btn_category)).perform(click());
            waitFor(withId(R.id.et_category_search));
            onView(withId(R.id.et_category_search)).inRoot(isDialog())
                    .perform(replaceText("Util"));
            onView(withText("Utilities")).inRoot(isDialog()).perform(click());
            onView(withId(R.id.tv_category)).check(matches(withText("Utilities")));
            onView(withId(R.id.et_note)).check(matches(not(isDisplayed())));

            onView(withId(R.id.btn_more_details)).perform(click());
            onView(withId(R.id.et_note)).check(matches(isDisplayed()));
            fill(R.id.et_amount, "75");
            fill(R.id.et_note, "Power bill");
            onView(withId(R.id.btn_save)).perform(click());
            waitForCount(1);
        }
    }

    @Test
    public void repeatLaunchExpandsDetailsAndShowsItsFrequency() {
        Intent repeat = new Intent(context, TransactionFormActivity.class)
                .putExtra(TransactionFormActivity.EXTRA_REPEAT, true);
        try (ActivityScenario<TransactionFormActivity> ignored =
                     ActivityScenario.launch(repeat)) {
            onView(withId(R.id.et_note)).check(matches(isDisplayed()));
            onView(withId(R.id.cb_repeat)).check(matches(isChecked()));
            onView(withId(R.id.group_repeat)).check(matches(isDisplayed()));
        }
    }

    private void waitForCount(int expected) throws InterruptedException {
        long deadline = SystemClock.uptimeMillis() + WAIT_MILLIS;
        while (db.transactionDao().countForUser(userId) != expected
                && SystemClock.uptimeMillis() < deadline) {
            Thread.sleep(100);
        }
        assertEquals(expected, db.transactionDao().countForUser(userId));
    }

    @Test
    public void repeatingEntryIsAddedNowAndListed() throws Exception {
        try (ActivityScenario<RecurringActivity> ignored =
                     ActivityScenario.launch(RecurringActivity.class)) {
            waitFor(withId(R.id.tv_empty));
            onView(withId(R.id.btn_add_recurring)).perform(click());
            fill(R.id.et_amount, "150");
            fill(R.id.et_note, "Streaming");
            onView(withId(R.id.btn_save)).perform(click());
            waitFor(withText("Streaming"));
            waitForCount(1);
        }
    }

    @Test
    public void goalCanBeCreatedAndFunded() throws Exception {
        try (ActivityScenario<GoalsActivity> ignored =
                     ActivityScenario.launch(GoalsActivity.class)) {
            onView(withId(R.id.btn_add_goal)).perform(click());
            fill(R.id.et_name, "Camera");
            fill(R.id.et_target, "1000");
            onView(withText(R.string.action_save)).perform(click());
            waitFor(withText("Camera"));

            onView(withText("Camera")).perform(click());
            onView(withText(R.string.goal_add_money)).perform(click());
            fill(R.id.et_input, "250");
            onView(withText(R.string.action_save)).perform(click());
            waitFor(withText("25%"));
        }
    }

    @Test
    public void plansKeepsScheduledEntriesAndGoalsSeparate() {
        try (ActivityScenario<PlansActivity> scenario =
                     ActivityScenario.launch(PlansActivity.class)) {
            scenario.onActivity(activity -> {
                assertEquals(View.VISIBLE,
                        activity.findViewById(R.id.section_recurring).getVisibility());
                assertEquals(View.VISIBLE,
                        activity.findViewById(R.id.section_goals).getVisibility());
                assertEquals(View.VISIBLE,
                        activity.findViewById(R.id.btn_add_recurring).getVisibility());
                assertEquals(View.VISIBLE,
                        activity.findViewById(R.id.btn_add_goal).getVisibility());
            });
            onView(withId(R.id.tv_plans_scope)).check(matches(withText(R.string.plans_scope)));
        }
    }

    /** T-16: the choice is stored and the screen is redrawn dark, then light again. */
    @Test
    public void themeChoiceIsSavedAndApplied() throws Exception {
        try (ActivityScenario<AppearanceActivity> scenario =
                     ActivityScenario.launch(AppearanceActivity.class)) {
            onView(withId(R.id.card_moonlight)).perform(click());
            waitFor(withId(R.id.card_moonlight));
            assertEquals(ThemeSetting.DARK, ThemeSetting.load(context));
            assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode());
            scenario.onActivity(activity -> assertEquals(Configuration.UI_MODE_NIGHT_YES,
                    activity.getResources().getConfiguration().uiMode
                            & Configuration.UI_MODE_NIGHT_MASK));

            onView(withId(R.id.card_daylight)).perform(click());
            waitFor(withId(R.id.card_daylight));
            assertEquals(ThemeSetting.LIGHT, ThemeSetting.load(context));
            scenario.onActivity(activity -> assertEquals(Configuration.UI_MODE_NIGHT_NO,
                    activity.getResources().getConfiguration().uiMode
                            & Configuration.UI_MODE_NIGHT_MASK));
        }
    }
}
