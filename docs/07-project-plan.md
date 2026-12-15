# 07 — Project Plan

## 1. SDLC Model

**Incremental with 4 milestones** over 2 weeks (solo developer). Each milestone ends with a
working, buildable increment rather than a big-bang delivery, which suits a 2-week course
timeline and keeps the app demonstrable at every checkpoint.

## 2. Milestones

### M1 — Documentation & Project Setup (Days 1–3)
- Write `docs/01`–`07`, `AGENTS.md`.
- Create the Android project in Android Studio: `minSdk 24`, `targetSdk 34`, `compileSdk 34`.
- Add dependencies: AndroidX AppCompat, Material Components, Room (runtime + compiler).
- Set up the package skeleton (`auth`, `income`, `expense`, `budget`, `reports`, `data`, `ui`).
- **Exit:** project builds and launches an empty Dashboard on an emulator.

### M2 — Room Database & Local Authentication (Days 4–7)
- Entities, DAOs, `AppDatabase`, schema export (dates are plain `Long`, so no converters).
- `PasswordHasher` (PBKDF2WithHmacSHA256, per-user salt), `SessionManager`.
- Registration, sign-in, profile edit, change password, sign-out.
- Default category seeding on first run.
- **Exit:** a user can register, sign in, relaunch without re-login, edit profile, and sign out.

### M3 — CRUD, Budgets & Custom Charts (Days 8–11)
- Income and expense CRUD with validation, filtering, and delete confirmation.
- Category manager and per-category monthly limits; derived overall budget.
- Dashboard totals, budget progress bars, empty states.
- `CategoryBarChartView` and `TrendChartView` on `Canvas`.
- **Exit:** full feature walkthrough works end to end.

### M4 — Build, QA & Final Submission (Days 12–14)
- Run unit, DAO, and Espresso suites; fix failures.
- Run `./gradlew lint` and resolve errors.
- Airplane-mode test, 1,000-transaction performance check, restart persistence check.
- Produce the debug APK; final read-through of `docs/` for consistency.
- **Exit:** all Must-have tests pass; APK ready; documents aligned with the shipped app.
- **Status:** every automated check passed on 2026-12-15: `test` 73/73, the device suite 72/72 on
  an emulator, `lint` 0 errors, and `assembleDebug` builds. Results per test case are in
  `docs/06-test-plan.md` §7. **Remaining:** the walkthrough on a physical phone
  (`docs/08-release-checklist.md` §2), including TalkBack.

### Added after M4 — Planning, Category Management & Visual Refresh
- Category manager: icons, usage per category, viewing and moving a category's entries.
- Search across months, sorting, duplicate, undo.
- Repeating entries and savings goals (new `planning` package, database version 2).
- CSV export, comparison with last month, copying last month's limits.
- Calmer palette: neutral by default, color only where it carries meaning.
- **Exit:** met. New behaviour is covered by tests T-31 to T-35, T-49, T-58, T-59, T-66, and
  T-80 to T-86, and `docs/01`–`08` describe it.

### Added after M4 — Dark Theme
- A dark palette under the same color names, a DayNight theme, and system bars that follow it.
- Profile → Appearance: Automatic (follows the phone), Light, or Dark.
- **Exit:** met. Covered by T-16 and T-17; `docs/02`, `03`, `05`, `06`, and `08` describe it.

## 3. Schedule Summary

| Milestone | Days | Key Deliverable |
|---|---|---|
| M1 Docs & Setup | 1–3 | Buildable skeleton |
| M2 DB & Auth | 4–7 | Working accounts |
| M3 CRUD, Budgets, Charts | 8–11 | Complete feature set |
| M4 Build, QA, Submission | 12–14 | Debug APK + verified docs |

## 4. Work Breakdown

| Phase | Activities | Primary Artifact |
|---|---|---|
| Requirements | Scope, FR/NFR, use cases | `02-requirements.md` |
| Design | Architecture, data model, screens | `03`–`05` |
| Implementation | M2 and M3 code | `app/src/` |
| Verification | Unit, DAO, UI, Lint | `06-test-plan.md` |
| Release | APK build, documentation review | APK + `docs/` |

## 5. Roles

Solo developer: requirements analyst, architect, implementer, tester, and release owner.
The instructor acts as reviewer and accepts the final submission.

## 6. Risk Register

| # | Risk | Impact | Likelihood | Mitigation |
|---|---|---|---|---|
| R1 | Room compiler/KSP setup issues in a Java-only project | High | Medium | Use `annotationProcessor` (not KSP); verify a minimal build in M2 before adding screens. |
| R2 | Android Gradle Plugin incompatible with local JDK | High | High | Build with JDK 17 or 21 in Android Studio; this environment's JDK 25 cannot build. |
| R3 | Offline Gradle dependency fetch fails | Medium | Medium | Resolve and cache dependencies in M1 while network is available; avoid adding libraries later. |
| R4 | Scope creep from "future enhancements" | Medium | High | Out-of-scope list in `01-project-charter.md`; defer every new idea to §8, and log accepted ones in §9. |
| R5 | Custom chart views look wrong across screen sizes | Low | Medium | Recompute geometry in `onSizeChanged`; test on one small and one large emulator. |
| R6 | Password hashing too slow on low-end devices | Medium | Low | 210,000 PBKDF2 iterations on a background thread; show progress on sign-in. |
| R7 | Schema migration errors lose data | High | Low | Ship explicit migrations, never use destructive fallback; `MigrationTest` upgrades a version 1 database (now at version 2). |
| R8 | Two-week schedule overrun | High | Medium | Milestone exit criteria; cut Could-haves (FR-5.6) first. |

## 7. Quality Gates

Each milestone must pass: (1) `./gradlew assembleDebug` succeeds; (2) relevant tests pass;
(3) new code follows the conventions in `AGENTS.md`; (4) affected documents in `docs/` are updated.

## 8. Future Enhancements (Post-Submission)

Cloud backup and sync · reminders before a repeating entry falls due · PDF reports and CSV
import · multi-currency support · optional biometric app lock · richer budget insights.
None are in scope for this delivery.

## 9. Change Control

Any new requirement is logged against the charter's scope table. If it is not part of an
existing FR, it is deferred to §8 rather than implemented mid-milestone.

| Date | Change | Why | Effect on the documents |
|---|---|---|---|
| 2026-12-14 | Recurring transactions moved from out of scope to FR-6.1–FR-6.3 | Typing the same salary or rent every month is the app's most repeated chore | `01` §3, `02` §2.6, `03` AD-8 and AD-9, `04` `recurring_rules` |
| 2026-12-14 | CSV export moved from out of scope to FR-5.10 | Users should be able to take their records with them | `01` §3, `02` §2.5, `03` AD-11 |
| 2026-12-14 | Savings goals added as FR-6.4 and FR-6.5 | Common in expense trackers, and independent of the existing totals | `02` §2.6, `03` AD-10, `04` `goals` |
| 2026-12-14 | Search, sort, duplicate, undo, and category tools added as FR-3.8–FR-3.11 and FR-4.9–FR-4.12 | Finding and correcting entries was slow | `02` §2.3–2.4, `05` §4 |
| 2026-12-14 | Palette reduced to neutrals, one accent, and three meanings | The earlier colors competed with the warnings | `05` §6 |
| 2026-12-15 | Dark theme added as FR-1.12; NFR-6 now requires 4.5:1 contrast in both themes | Most phones offer a dark theme, and the light-only app was glaring at night | `02` §2.1 and §3, `03` AD-13, `05` §6 |
