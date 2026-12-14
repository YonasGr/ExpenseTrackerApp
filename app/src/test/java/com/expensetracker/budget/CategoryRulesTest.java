package com.expensetracker.budget;

import static com.expensetracker.budget.CategoryRules.NameError;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

public class CategoryRulesTest {

    @Test
    public void nameValidation() {
        assertEquals(NameError.EMPTY, CategoryRules.validateName("   "));
        assertEquals(NameError.EMPTY, CategoryRules.validateName(null));
        assertEquals(NameError.NONE, CategoryRules.validateName(" Coffee "));
        assertEquals(NameError.NONE, CategoryRules.validateName("x".repeat(30)));
        assertEquals(NameError.TOO_LONG, CategoryRules.validateName("x".repeat(31)));
    }

    @Test
    public void paletteCyclesAndNeighboursDiffer() {
        assertNotEquals(CategoryRules.colorFor(0), CategoryRules.colorFor(1));
        assertEquals(CategoryRules.colorFor(0), CategoryRules.colorFor(8));
        assertEquals(CategoryRules.colorFor(0), CategoryRules.colorFor(-8));
    }
}
