package com.expensetracker;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.CoreMatchers.allOf;
import static org.hamcrest.CoreMatchers.containsString;

import android.content.Context;
import android.os.SystemClock;
import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.NoMatchingViewException;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.expensetracker.auth.DemoAccount;
import com.expensetracker.auth.LoginActivity;
import com.expensetracker.auth.RegisterActivity;
import com.google.android.material.textfield.TextInputLayout;

import org.hamcrest.Description;
import org.hamcrest.Matcher;
import org.hamcrest.TypeSafeMatcher;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

/** UI checks for sign-in and registration: T-03, T-04, T-05, T-08, T-10, T-12. */
@RunWith(AndroidJUnit4.class)
public class AuthScreensTest {

    private static final long WAIT_MILLIS = 15_000; // hashing and the first-run demo seeding are slow

    @After
    public void signOut() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        ExpensetrackerApp.from(context).getSessionManager().signOut();
    }

    private static Matcher<View> hasError(int messageRes) {
        return new TypeSafeMatcher<View>() {
            @Override
            protected boolean matchesSafely(View view) {
                if (!(view instanceof TextInputLayout)) {
                    return false;
                }
                CharSequence error = ((TextInputLayout) view).getError();
                Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
                return error != null && error.toString().equals(context.getString(messageRes));
            }

            @Override
            public void describeTo(Description description) {
                description.appendText("a TextInputLayout showing string resource " + messageRes);
            }
        };
    }

    /** Polls until the matcher is displayed; work on the sign-in thread is invisible to Espresso. */
    private static void waitUntilDisplayed(Matcher<View> matcher) throws InterruptedException {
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

    private static void type(int viewId, String text) {
        onView(withId(viewId)).perform(scrollTo(), typeText(text), closeSoftKeyboard());
    }

    // ---- Registration ----

    @Test
    public void registerWithEmptyFieldsShowsRequiredErrors() {
        try (ActivityScenario<RegisterActivity> ignored = ActivityScenario.launch(RegisterActivity.class)) {
            onView(withId(R.id.btn_register)).perform(scrollTo(), click());

            onView(withId(R.id.til_name)).check(matches(hasError(R.string.error_required)));
            onView(withId(R.id.til_email)).check(matches(hasError(R.string.error_required)));
            onView(withId(R.id.til_password)).check(matches(hasError(R.string.error_required)));
        }
    }

    @Test
    public void registerWithMalformedEmailShowsFormatError() {
        try (ActivityScenario<RegisterActivity> ignored = ActivityScenario.launch(RegisterActivity.class)) {
            type(R.id.et_name, "Test User");
            type(R.id.et_email, "abc");
            type(R.id.et_password, "secret123");
            type(R.id.et_confirm_password, "secret123");
            onView(withId(R.id.btn_register)).perform(scrollTo(), click());

            onView(withId(R.id.til_email)).check(matches(hasError(R.string.error_invalid_email)));
        }
    }

    @Test
    public void registerWithSevenCharacterPasswordShowsLengthError() {
        try (ActivityScenario<RegisterActivity> ignored = ActivityScenario.launch(RegisterActivity.class)) {
            type(R.id.et_name, "Test User");
            type(R.id.et_email, "someone@example.com");
            type(R.id.et_password, "1234567");
            type(R.id.et_confirm_password, "1234567");
            onView(withId(R.id.btn_register)).perform(scrollTo(), click());

            onView(withId(R.id.til_password)).check(matches(hasError(R.string.error_password_short)));
        }
    }

    @Test
    public void registerWithDifferentConfirmationShowsMismatchError() {
        try (ActivityScenario<RegisterActivity> ignored = ActivityScenario.launch(RegisterActivity.class)) {
            type(R.id.et_name, "Test User");
            type(R.id.et_email, "someone@example.com");
            type(R.id.et_password, "secret123");
            type(R.id.et_confirm_password, "secret124");
            onView(withId(R.id.btn_register)).perform(scrollTo(), click());

            onView(withId(R.id.til_confirm_password))
                    .check(matches(hasError(R.string.error_password_mismatch)));
        }
    }

    // ---- Sign-in ----

    @Test
    public void demoPrefillFillsTheCredentials() {
        try (ActivityScenario<LoginActivity> ignored = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.btn_demo_fill)).perform(scrollTo(), click());

            onView(withId(R.id.et_email)).check(matches(withText(DemoAccount.EMAIL)));
            onView(withId(R.id.et_password)).check(matches(withText(DemoAccount.PASSWORD)));
        }
    }

    @Test
    public void unknownEmailShowsTheGenericCredentialsError() throws Exception {
        try (ActivityScenario<LoginActivity> ignored = ActivityScenario.launch(LoginActivity.class)) {
            type(R.id.et_email, "nobody@example.com");
            type(R.id.et_password, "whatever123");
            onView(withId(R.id.btn_sign_in)).perform(scrollTo(), click());

            waitUntilDisplayed(allOf(withId(R.id.tv_error), withText(R.string.error_invalid_credentials)));
        }
    }

    @Test
    public void demoAccountSignsInAndOpensTheDashboard() throws Exception {
        try (ActivityScenario<LoginActivity> ignored = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.btn_demo_fill)).perform(scrollTo(), click());
            onView(withId(R.id.btn_sign_in)).perform(scrollTo(), click());

            waitUntilDisplayed(allOf(withId(R.id.tv_greeting), withText(containsString(DemoAccount.NAME))));
        }
    }
}
