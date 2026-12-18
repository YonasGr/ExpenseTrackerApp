package com.expensetracker.ui;

/** Up to two capital letters taken from a person's name, for the avatar in the app bar. */
public final class Initials {

    private Initials() {
    }

    public static String of(String fullName) {
        if (fullName == null) {
            return "";
        }
        String[] words = fullName.trim().split("\\s+");
        StringBuilder out = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty() && out.length() < 2) {
                out.append(Character.toUpperCase(word.charAt(0)));
            }
        }
        return out.toString();
    }
}
