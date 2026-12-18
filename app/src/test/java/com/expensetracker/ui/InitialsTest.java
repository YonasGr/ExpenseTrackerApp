package com.expensetracker.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class InitialsTest {

    @Test
    public void usesFirstLettersOfFirstTwoWords() {
        assertEquals("AB", Initials.of("Abebe Bikila"));
        assertEquals("AB", Initials.of("abebe  bikila  kebede"));
    }

    @Test
    public void handlesSingleBlankAndNullNames() {
        assertEquals("Y", Initials.of("yonas"));
        assertEquals("", Initials.of("   "));
        assertEquals("", Initials.of(null));
    }
}
