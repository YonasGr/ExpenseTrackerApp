# 08 - Release Checklist

Run this before submitting. Automated suites come first; the manual steps cover what they cannot
(real devices, accessibility, connectivity). Record outcomes in `06-test-plan.md` section 7.

## 1. Automated

Last run: **2026-12-15** (JDK 21).

| Step | Command | Pass when | Result |
|---|---|---|---|
| Build | `./gradlew assembleDebug` | `BUILD SUCCESSFUL` | ✅ pass — APK at `app/build/outputs/apk/debug/app-debug.apk` |
| Unit tests | `./gradlew test` | All tests green (includes the manifest guard) | ✅ 73 tests, 0 failures |
| Device tests | `./gradlew connectedAndroidTest` | All tests green on an emulator or phone | ✅ 72 tests, 0 failures on an emulator (API 37) |
| Lint | `./gradlew lint` | No errors (open `app/build/reports/lint-results-debug.html`) | ✅ 0 errors, 35 warnings |

> **Device tests need an idle screen.** Keep the emulator unlocked with no system dialog open
> ("System UI isn't responding" on a freshly started one is enough to fail every screen test), and
> turn animations off in Developer options. The suite was started directly with
> `adb shell am instrument`; `./gradlew connectedAndroidTest` runs the same tests on every
> connected device.
>
> Many of the steps in §2 were tried on an emulator, as recorded in `06-test-plan.md` §7. They
> still need one pass on a physical phone.

## 2. Manual, on a real phone (about 15 minutes)

1. **Fresh install.** Uninstall the app, install `app-debug.apk`, open it. Login appears.
2. **Demo account.** Tap the demo button, sign in. Dashboard shows a populated month: balance,
   the comparison with last month, overall budget, and recent transactions. The Budget tab shows Food
   over budget (red) and Rent at its limit (amber).
3. **Register.** Sign out, register a new account. Dashboard shows the empty state; categories
   exist (7 expense, 5 income).
4. **Transactions.** Add an expense and an income. Edit one. Swipe one to delete and press Cancel
   (row stays), then delete it (row goes) and tap Undo (row is back). Open one and tap Duplicate:
   a new form opens with the same values and today's date. Try amounts `0`, `-5`, `abc`, `1.005`: each is rejected.
5. **Filters.** Switch tabs, change month, pick a category. Add one dated the 1st and one on the
   last day of a month; both appear in that month only. Search for part of a note from last month:
   it is found. Sort by highest amount: the order changes.
6. **Budgets.** Set a limit, add an expense that crosses it: warning appears, "Save anyway" saves.
   Bar color moves blue-gray, amber (75%+), red (over). Go to next month and copy last month's
   limits: the same limits appear.
7. **Categories.** Add one with an icon, edit it, and move another category's transactions into it:
   both counts change. Delete it: its transactions move to "Other".
8. **Reports.** Both charts draw, labels are not clipped, the highest-spending line is right.
   Go to an empty month: empty state, no crash. Export to CSV, save the file, and open it in a
   spreadsheet: the rows match the app.
9. **Rotation.** Rotate on the Dashboard, a list, and the transaction form with half-typed data;
   nothing is lost or crashes.
10. **Persistence (T-62).** Force-stop the app from Settings, relaunch: still signed in, data intact.
11. **Airplane mode (T-60).** Turn on airplane mode and repeat steps 2 to 8; everything works.
12. **Sign out (T-15).** Sign out, press Back: Login stays, the Dashboard is unreachable.
13. **TalkBack (T-64).** With TalkBack on, move over the month arrows, the add button, the bottom
    tabs and both charts; each announces a meaningful description.
14. **Dark theme (T-16).** Switch the phone to dark mode: the whole app turns dark, including the
    status bar icons, dialogs, the date picker, and both charts. In Profile → Appearance pick
    Light: the app turns light while the phone stays dark. Pick Automatic again, and restart the
    app: the choice is kept.
15. **Repeating entries.** Add an expense that repeats every month, dated two months ago: the form
    announces 3 entries, and all 3 are listed after saving. Pause it, change its amount, stop it:
    the 3 entries stay as they were.
16. **Goals.** Create a goal, add money, try to take out more than is saved (rejected), and reach
    the target: "Goal reached" appears and the balance on the Dashboard has not changed.
17. **Update in place (T-66).** Install the new APK over an older build that has data: the account
    and every transaction are still there.

## 3. Submission

- `git status` is clean and `git push` succeeded; the schema files `app/schemas/.../1.json`
  and `2.json` are committed.
- `gradle.properties` contains no machine-specific paths (such as `org.gradle.java.home`).
- Docs match the app: README status, `03` package layout, `04` data model, `06` results filled.
- The APK is at `app/build/outputs/apk/debug/app-debug.apk`.
