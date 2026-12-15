# 01 — Project Charter

## Document Control

| Field | Value |
|---|---|
| Project | Mobile-Based Personal Expense Tracking Application |
| Platform | Android (Java + XML only) |
| Course | Mobile Application Development |
| Team | Solo developer |
| Duration | 2 weeks, 4 milestones |
| Status | All modules implemented; final manual check on a phone remaining (see `07-project-plan.md`) |

## 1. Purpose

Deliver an offline Android application that lets a single user record income and expenses,
organize them by category and date, set per-category monthly budgets, and review spending
summaries and reports — replacing informal records such as memory or paper notes.

## 2. Objectives

### General Objective
Design and develop an Android-based personal expense tracking application that enables users to
record income and expenses, organize transactions, and monitor personal financial activity.

### Specific Objectives
1. Provide user registration and profile management.
2. Allow users to record, edit, and delete income and expense transactions.
3. Organize transactions using categories and dates.
4. Display summaries of income, expenses, and balance.
5. Provide reports and visual summaries to reveal spending patterns.
6. Cut repeated typing and support saving, through repeating entries and savings goals.

## 3. Scope

### In Scope
- Local account registration, sign-in, and profile editing.
- Income and expense CRUD with category and date assignment, search, sorting, duplicate and undo.
- Category management: custom names and icons, usage per category, moving entries between them.
- Per-category monthly budgets; overall monthly budget derived as the sum of category limits.
- Repeating entries, added when the app is opened on or after their due date.
- Savings goals that track progress without affecting the balance.
- Export of transactions to a CSV file the user saves themselves.
- Light and dark themes, following the phone's setting or the user's choice.
- Dashboard totals (income, expense, balance) for a selected period.
- Reports with custom `Canvas` charts and `ProgressBar` budget indicators.
- On-device storage only (Room over SQLite).

### Out of Scope (Explicitly Excluded)
- Bank or payment-provider integration; no payment processing.
- Cloud sync, backup, or multi-device support.
- Reminders and notifications.
- Multi-currency support and currency conversion.
- Biometric app locking.
- PDF reports and importing files.
- Multi-user or shared-account scenarios.

These items are documented as Future Enhancements in `07-project-plan.md`, not deliverables.
Recurring transactions and CSV export were on this list at first and were added later; the change
is recorded in `07-project-plan.md` §9.

## 4. Stakeholders

| Stakeholder | Interest |
|---|---|
| Student developer | Deliver a complete, gradeable Android project |
| Course instructor | Assess SDLC documentation, design quality, and a working app |
| End user (student/individual) | Track daily spending with minimal effort |
| Evaluator/peer reviewer | Verify requirements traceability and test evidence |

## 5. Constraints and Assumptions

### Constraints
- **Language/UI:** Java and XML only. No Kotlin, no Jetpack Compose.
- **Build tool:** Gradle via Android Studio; builds require JDK 17 or 21 (Android Gradle Plugin
  does not support JDK 25).
- **Dependencies:** AndroidX + `com.google.android.material` + Room only. No third-party chart or
  analytics libraries.
- **Environment:** Offline-first; the app must function with no network access.
- **SDK levels:** `minSdk 24`, `targetSdk 34`, `compileSdk 34`.
- **Currency/locale:** ETB (Birr), English-only UI, formatted through one shared currency helper.

### Assumptions
- The instructor does not mandate different SDK versions or a fixed package ID.
- Users enter transaction data accurately; the app does not validate against external sources.
- A single device is used by one account at a time.
- Two weeks of effort is sufficient for the in-scope feature set.

## 6. Deliverables

| ID | Deliverable | Location |
|---|---|---|
| D1 | SDLC document set | `docs/01-*.md` … `docs/08-*.md` |
| D2 | Android application source | `app/src/main/java/com/expensetracker/` |
| D3 | XML layouts, themes, strings | `app/src/main/res/` |
| D4 | Unit and instrumented tests | `app/src/test/`, `app/src/androidTest/` |
| D5 | Debug APK | `app/build/outputs/apk/debug/` |
| D6 | Contributor guide | `AGENTS.md` |

## 7. Success Criteria

The project is complete when: all six modules function on a device/emulator; every Must-have
requirement in `02-requirements.md` maps to a passing test in `06-test-plan.md`; data persists
across app restarts; and the documentation set is internally consistent.

## 8. Related Documents

- `02-requirements.md` — functional and non-functional requirements
- `03-system-design.md` — architecture and module design
- `04-data-model.md` — entities, DDL, DAO contracts
- `05-ui-design.md` — screens, navigation, style guide
- `06-test-plan.md` — test strategy and traceability
- `07-project-plan.md` — SDLC model, schedule, risks
