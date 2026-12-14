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
- **Status:** QA suite written and mapped to every test case (`docs/06-test-plan.md` §7); the
  manual checklist is in `docs/08-release-checklist.md`. The JVM and static half of the gate
  passed on 2026-12-14 — `test` 51/51, `lint` 0 errors, `assembleDebug` and
  `assembleDebugAndroidTest` both build — and the machine-specific `org.gradle.java.home` pin was
  removed from `gradle.properties`. **Remaining:** run `connectedAndroidTest` and the §2 manual
  walkthrough on a device (blocked here: no emulator/AVD and no `/dev/kvm`) and fill the ⏳
  cells in `06-test-plan.md` §7.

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
| R4 | Scope creep from "future enhancements" | Medium | High | Out-of-scope list in `01-project-charter.md`; defer every new idea to §9. |
| R5 | Custom chart views look wrong across screen sizes | Low | Medium | Recompute geometry in `onSizeChanged`; test on one small and one large emulator. |
| R6 | Password hashing too slow on low-end devices | Medium | Low | 210,000 PBKDF2 iterations on a background thread; show progress on sign-in. |
| R7 | Schema migration errors lose data | High | Low | Start at version 1, ship explicit migrations, never use destructive fallback. |
| R8 | Two-week schedule overrun | High | Medium | Milestone exit criteria; cut Could-haves (FR-5.6) first. |

## 7. Quality Gates

Each milestone must pass: (1) `./gradlew assembleDebug` succeeds; (2) relevant tests pass;
(3) new code follows the conventions in `AGENTS.md`; (4) affected documents in `docs/` are updated.

## 8. Future Enhancements (Post-Submission)

Cloud backup and sync · recurring transaction reminders · exportable CSV/PDF reports ·
multi-currency support · optional biometric app lock · richer budget insights.
None are in scope for this delivery.

## 9. Change Control

Any new requirement is logged against the charter's scope table. If it is not part of an
existing FR, it is deferred to §8 rather than implemented mid-milestone.
