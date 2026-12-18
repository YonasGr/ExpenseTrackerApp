package com.expensetracker.auth;

/** Process-only unlock state. The app locks again when Android hides the app. */
public final class AppPinLockState {

    private static volatile boolean unlocked;

    private AppPinLockState() {
    }

    public static boolean isUnlocked() {
        return unlocked;
    }

    public static void unlock() {
        unlocked = true;
    }

    public static void lock() {
        unlocked = false;
    }
}
