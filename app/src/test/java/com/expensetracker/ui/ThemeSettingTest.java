package com.expensetracker.ui;

import static org.junit.Assert.assertEquals;

import androidx.appcompat.app.AppCompatDelegate;

import org.junit.Test;

/** The stored theme choice and the night mode it selects (T-16). */
public class ThemeSettingTest {

    @Test
    public void eachChoiceSelectsItsNightMode() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO,
                ThemeSetting.nightModeFor(ThemeSetting.LIGHT));
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES,
                ThemeSetting.nightModeFor(ThemeSetting.DARK));
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
                ThemeSetting.nightModeFor(ThemeSetting.AUTO));
    }

    @Test
    public void anythingUnknownFollowsThePhone() {
        assertEquals(ThemeSetting.AUTO, ThemeSetting.normalize(null));
        assertEquals(ThemeSetting.AUTO, ThemeSetting.normalize("Dark"));
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, ThemeSetting.nightModeFor(""));
    }
}
