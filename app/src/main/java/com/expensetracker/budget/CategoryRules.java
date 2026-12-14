package com.expensetracker.budget;

/** Rules for custom categories: name validation and the colors new ones are given. */
public final class CategoryRules {

    public enum NameError { NONE, EMPTY, TOO_LONG }

    public static final int MAX_NAME_LENGTH = 30;

    /** The built-in fallback category; it cannot be renamed or deleted (AD-7). */
    public static final String OTHER = "Other";

    private static final String[] PALETTE = {
            "#00897B", "#F4511E", "#5E35B1", "#7CB342",
            "#3949AB", "#D81B60", "#FDD835", "#6D4C41"};

    private CategoryRules() {
    }

    public static NameError validateName(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            return NameError.EMPTY;
        }
        return trimmed.length() > MAX_NAME_LENGTH ? NameError.TOO_LONG : NameError.NONE;
    }

    /** Cycles through a fixed palette so neighbouring custom categories look different. */
    public static String colorFor(int existingCustomCount) {
        return PALETTE[Math.floorMod(existingCustomCount, PALETTE.length)];
    }
}
