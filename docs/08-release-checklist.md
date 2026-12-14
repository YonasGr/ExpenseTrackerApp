# 08 - Release Checklist

Run this before submitting. Automated suites come first; the manual steps cover what they cannot
(real devices, accessibility, connectivity). Record outcomes in `06-test-plan.md` section 7.

## 1. Automated

Last run: **2026-12-14** (JDK 21).

| Step | Command | Pass when | Result |
|---|---|---|---|
| Build | `./gradlew assembleDebug` | `BUILD SUCCESSFUL` | ✅ pass — APK at `app/build/outputs/apk/debug/app-debug.apk` |
| Unit tests | `./gradlew test` | All tests green (includes the manifest guard) | ✅ 51 tests, 0 failures |
| Device tests | `./gradlew connectedAndroidTest` | All tests green on an emulator or phone | ⏳ not run — no emulator/AVD and no `/dev/kvm` in this environment; sources compile (`assembleDebugAndroidTest` ✅) |
| Lint | `./gradlew lint` | No errors (open `app/build/reports/lint-results-debug.html`) | ✅ 0 errors, 19 warnings |

> **Device-dependent steps are blocked here.** This machine has no emulator package, no AVD, and
> no `/dev/kvm`, so `connectedAndroidTest` and every step in §2 must be run from Android Studio
> or on a physical phone. Run them and fill the corresponding **Result** cells in
> `06-test-plan.md` §7 before submitting.

## 2. Manual, on a real phone (about 15 minutes)

1. **Fresh install.** Uninstall the app, install `app-debug.apk`, open it. Login appears.
2. **Demo account.** Tap the demo button, sign in. Dashboard shows a populated month: balance,
   an over-budget bar (Food, red), Rent at its limit (amber), and recent transactions.
3. **Register.** Sign out, register a new account. Dashboard shows the empty state; categories
   exist (7 expense, 5 income).
4. **Transactions.** Add an expense and an income. Edit one. Swipe one to delete and press Cancel
   (row stays), then delete it (row goes). Try amounts `0`, `-5`, `abc`, `1.005`: each is rejected.
5. **Filters.** Switch tabs, change month, pick a category. Add one dated the 1st and one on the
   last day of a month; both appear in that month only.
6. **Budgets.** Set a limit, add an expense that crosses it: warning appears, "Save anyway" saves.
   Bar color moves green, amber (75%+), red (over).
7. **Categories.** Add, rename, delete one that has transactions: they move to "Other".
8. **Reports.** Both charts draw, labels are not clipped, the highest-spending line is right.
   Go to an empty month: empty state, no crash.
9. **Rotation.** Rotate on the Dashboard, a list, and the transaction form with half-typed data;
   nothing is lost or crashes.
10. **Persistence (T-62).** Force-stop the app from Settings, relaunch: still signed in, data intact.
11. **Airplane mode (T-60).** Turn on airplane mode and repeat steps 2 to 8; everything works.
12. **Sign out (T-15).** Sign out, press Back: Login stays, the Dashboard is unreachable.
13. **TalkBack (T-64).** With TalkBack on, move over the month arrows, the add button, the bottom
    tabs and both charts; each announces a meaningful description.
14. **Dark mode.** Switch the phone to dark mode: the app stays readable (it is light-only).

## 3. Submission

- `git status` is clean and `git push` succeeded; the schema file `app/schemas/.../1.json` is
  committed.
- `gradle.properties` contains no machine-specific paths (such as `org.gradle.java.home`).
- Docs match the app: README status, `03` package layout, `04` data model, `06` results filled.
- The APK is at `app/build/outputs/apk/debug/app-debug.apk`.
