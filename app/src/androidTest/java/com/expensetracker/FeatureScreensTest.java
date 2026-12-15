package com.expensetracker;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.CoreMatchers.containsString;
import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.SystemClock;
import android.view.View;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.NoMatchingViewException;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.expensetracker.auth.ProfileActivity;
import com.expensetracker.budget.CategoryActivity;
import com.expensetracker.data.AppDatabase;
import com.expensetracker.data.Repository;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.planning.GoalsActivity;
import com.expensetracker.planning.RecurringActivity;
import com.expensetracker.transaction.TransactionFormActivity;
import com.expensetracker.transaction.TransactionListActivity;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.ThemeSetting;

import org.hamcrest.Matcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Walks through the category, search, duplicate, repeating and goal screens as a new user. */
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
            waitFor(withText("Gym"));
        }
        assertEquals("fitness",
                db.categoryDao().findByName(userId, EntryType.EXPENSE, "Gym").iconKey);
    }

    @Test
    public void searchFindsANoteAndSaysWhenNothingMatches() throws Exception {
        saveExpense("Food", 75, "Pizza night");
        try (ActivityScenario<TransactionListActivity> ignored =
                     ActivityScenario.launch(TransactionListActivity.class)) {
            onView(withId(R.id.action_search)).perform(click());
            fill(R.id.et_search, "pizza");
            waitFor(withText(containsString("Pizza night")));
            fill(R.id.et_search, "taxi");
            waitFor(withText(R.string.transactions_search_empty));
        }
    }

    @Test
    public void editingShowsTheStoredCategoryAndDuplicateMakesASecondEntry() throws Exception {
        long id = saveExpense("Utilities", 320, "Power");
        Intent edit = new Intent(context, TransactionFormActivity.class)
                .putExtra(TransactionFormActivity.EXTRA_ID, id);
        try (ActivityScenario<TransactionFormActivity> ignored = ActivityScenario.launch(edit)) {
            waitFor(withText("Utilities"));
            onView(withId(R.id.action_duplicate)).perform(click());
            waitFor(withText(R.string.transaction_title_add));
            waitFor(withText("Utilities"));
            onView(withId(R.id.btn_save)).perform(click());
            waitForCount(2);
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
            onView(withId(R.id.fab_add)).perform(click());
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
            onView(withId(R.id.fab_add)).perform(click());
            fill(R.id.et_name, "Camera");
            fill(R.id.et_target, "1000");
            onView(withText(R.string.action_save)).perform(click());
            waitFor(withText("Camera"));

            onView(withText("Camera")).perform(click());
            onView(withText(R.string.goal_add_money)).perform(click());
            fill(R.id.et_input, "250");
            onView(withText(R.string.action_save)).perform(click());
            waitFor(withText("25% saved"));
        }
    }

    /** T-16: the choice is stored and the screen is redrawn dark, then light again. */
    @Test
    public void themeChoiceIsSavedAndApplied() throws Exception {
        try (ActivityScenario<ProfileActivity> scenario =
                     ActivityScenario.launch(ProfileActivity.class)) {
            onView(withId(R.id.btn_theme_dark)).perform(scrollTo(), click());
            waitFor(withId(R.id.toggle_theme));
            assertEquals(ThemeSetting.DARK, ThemeSetting.load(context));
            assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode());
            scenario.onActivity(activity -> assertEquals(Configuration.UI_MODE_NIGHT_YES,
                    activity.getResources().getConfiguration().uiMode
                            & Configuration.UI_MODE_NIGHT_MASK));

            onView(withId(R.id.btn_theme_light)).perform(scrollTo(), click());
            waitFor(withId(R.id.toggle_theme));
            assertEquals(ThemeSetting.LIGHT, ThemeSetting.load(context));
            scenario.onActivity(activity -> assertEquals(Configuration.UI_MODE_NIGHT_NO,
                    activity.getResources().getConfiguration().uiMode
                            & Configuration.UI_MODE_NIGHT_MASK));
        }
    }
}
