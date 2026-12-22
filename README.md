# ExTrack — Android Personal Expense Tracking Application

An offline Android app for recording income and expenses, organising transactions by category
and date, setting per-category monthly budgets, repeating regular entries, saving towards goals,
and reviewing spending through custom charts. Built with **Java and XML only** for a Mobile Application Development course.

| | |
|---|---|
| **Platform** | Android 7.0+ (`minSdk 24`, `targetSdk 34`, `compileSdk 34`) |
| **Language / UI** | Java + XML layouts (no Kotlin, no Jetpack Compose) |
| **Storage** | Room over SQLite, on-device only |
| **Currency** | ETB (Birr), English-only UI |
| **Build** | Gradle via Android Studio (JDK 17 or 21) |
| **Delivery** | Solo developer · 2 weeks · 4 milestones |

> **Project status: M1–M3 complete; M4 (Build, QA & Submission) nearly done.**
> All six modules work: accounts, income and expenses with search and sorting, category
> management, budgets with warnings, reports with CSV export, and planning (repeating entries and
> savings goals), plus demo sample data, in a light or dark theme. On 2026-12-15 every automated
> check passed: `./gradlew test` 73/73, the device suite 72/72 on an emulator, and
> `./gradlew lint` with 0 errors. Still open: the manual walkthrough on a real phone. See
> [`docs/07-project-plan.md`](docs/07-project-plan.md) and
> [`docs/08-release-checklist.md`](docs/08-release-checklist.md).

## Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Documentation](#documentation)
- [Getting Started](#getting-started)
- [Data Model](#data-model)
- [Testing](#testing)
- [Security & Privacy](#security--privacy)
- [Scope](#scope)
- [Roadmap](#roadmap)
- [Contributing](#contributing)

## Overview

Many people track spending from memory or paper notes, which makes it hard to see where money
goes or whether a budget is holding. This app keeps those records in one place on the device:
enter a transaction, pick a category, and the dashboard, budget bars, and reports update
immediately.

### Problem Statement

Informal record-keeping makes it difficult to understand spending patterns, identify unnecessary
expenses, or track an available balance — and without organised records, planning is guesswork.

### Objective

Design and build an Android application that lets a user record income and expenses, organise
transactions, monitor budgets, and review their financial activity over a selected period.

### Target Users

Individuals managing personal finances — primarily students and others who need a simple,
low-friction way to monitor daily spending. The app does **not** connect to banks or process
payments; users are responsible for entering accurate data.

## Features

Every feature traces to a numbered requirement in
[`docs/02-requirements.md`](docs/02-requirements.md). **M** = Must, **S** = Should, **C** = Could.

| # | Module | Capabilities | Reqs | Priority |
|---|---|---|---|---|
| 1 | **Registration & Profile** | Register, sign in, session persistence, edit profile, change password, sign out, one-tap demo prefill, light/dark/automatic theme | FR-1.1–1.12 | M, S |
| 2 | **Income Management** | Create, edit, delete income; income-typed categories; monthly/category filters | FR-2.1–2.7 | M, S |
| 3 | **Expense Management** | Create, edit, delete expenses; filters; delete confirmation with undo; for both types: one combined list, search across every month, sorting, duplicate | FR-3.1–3.11 | M, S, C |
| 4 | **Budget & Categories** | Seeded defaults; custom categories with a name and icon; entries and total per category; view or move a category's entries; monthly limits, copied from last month if wanted; derived overall budget; over-budget flags and warnings | FR-4.1–4.12 | M, S, C |
| 5 | **Reports & Summary** | Period totals and balance, comparison with last month, custom `Canvas` bar and trend charts, budget progress bars, top-spending category, CSV export, empty states | FR-5.1–5.10 | M, S, C |
| 6 | **Planning** | Entries that repeat daily, weekly, monthly or yearly (pause, change amount, stop); savings goals with progress | FR-6.1–6.5 | S, C |

**Highlights**

- **Offline-first.** No `INTERNET` permission is declared; the app is fully functional in airplane mode.
- **Local accounts.** Passwords are hashed with PBKDF2WithHmacSHA256 and a random per-user salt — no plaintext is ever stored.
- **One budget source of truth.** The overall monthly budget is always computed as the sum of category limits, so it cannot drift.
- **Custom-drawn charts.** `CategoryBarChartView` and `TrendChartView` draw in `onDraw(Canvas)` with no third-party chart library.
- **Regular entries add themselves.** A salary or rent is entered once. Opening the app adds
  whatever has fallen due since last time, with no background service and no notification permission.
- **Your data is yours.** Export one month or everything to a CSV file that opens in any
  spreadsheet, saved wherever you choose.
- **Calm colors, light or dark.** Dark ink on near-white, or light ink on near-black, with one
  warm accent. Green means income; amber and red appear only when something needs attention, such
  as a budget running out. The app follows the phone's dark theme setting unless you pick one in
  Profile.
- **Consistent money formatting.** Every amount renders through `MoneyFormatter` → `ETB 1,250.50`.

## Tech Stack

| Layer | Choice | Notes |
|---|---|---|
| Language | Java 8+ | No Kotlin anywhere in the project |
| UI | XML layouts + Material Components | `MaterialButton`, `TextInputLayout`, `MaterialCardView`, `Chip`, `BottomNavigationView` |
| Theme | `Theme.MaterialComponents.DayNight.NoActionBar` | Light and dark; dark colors in `values-night/`, subclassed in `themes.xml` |
| Persistence | Room (`annotationProcessor`, SQLite) | `exportSchema = true`, explicit migrations only |
| Async / state | `LiveData` + `ViewModel` | Screens refresh automatically after writes |
| Auth | PBKDF2WithHmacSHA256, per-user salt | 210,000 iterations, 256-bit, `SecureRandom` salt |
| Charts | Custom `View` / `Canvas` | No chart dependency |
| Testing | JUnit 4, Espresso, Android Lint | Room in-memory for DAO tests; `room-testing` for the schema upgrade |

**Deliberately excluded dependencies:** any chart library, Firebase, Retrofit/OkHttp, analytics,
and Kotlin/Compose. Offline Gradle resolution is a stated constraint (risk R3).

## Architecture

Three layers, one device, no backend. The Room database is the single source of truth.

```mermaid
flowchart TB
    subgraph P["Presentation"]
        A1[Activities & XML layouts]
        A2[RecyclerView Adapters]
        A3[Custom Canvas Views]
    end
    subgraph D["Domain"]
        B1[ViewModels]
        B2[Validators]
        B3[MoneyFormatter]
    end
    subgraph R["Data"]
        C1[Repositories]
        C2[DAOs]
        C3[Room Entities]
    end
    A1 -->|observes LiveData| B1
    A1 --> A2
    A1 --> A3
    B1 --> B2
    B1 --> C1
    C1 --> C2
    C2 --> C3
```

**Layer rules** — the UI never touches a DAO; the domain layer holds no Android UI types and is
unit-testable on the JVM; only the data layer knows about SQL. Full rationale, sequence diagrams,
and decision records are in [`docs/03-system-design.md`](docs/03-system-design.md).

## Project Structure

Target layout once M1 scaffolds the project:

```
ExpenseTrackerApp/
├── README.md                      Project entry point (this file)
├── AGENTS.md                      Contributor and agent conventions
├── docs/                          SDLC documentation set (01–08)
├── app/
│   ├── build.gradle               Module dependencies and SDK levels
│   ├── schemas/                   Exported Room schemas
│   └── src/
│       ├── main/
│       │   ├── java/com/expensetracker/
│       │   │   ├── ExpensetrackerApp.java
│       │   │   ├── auth/          Login, register, profile, session, hashing
│       │   │   ├── transaction/   Income and expense list + form (one set, switched by type)
│       │   │   ├── budget/        Category manager, limits, budget overview
│       │   │   ├── reports/       Dashboard, reports, Canvas charts, CSV export
│       │   │   ├── planning/      Repeating entries and savings goals
│       │   │   ├── data/          entity/ · dao/ · model/ · AppDatabase, Migrations, repositories
│       │   │   └── ui/            BaseActivity, MoneyFormatter, MonthPeriod, custom views
│       │   └── res/
│       │       ├── layout/        activity_login.xml, item_transaction.xml, ...
│       │       ├── values/        strings.xml, colors.xml, themes.xml, dimens.xml
│       │       ├── drawable/      Icons and shape assets
│       │       └── menu/          Option and navigation menus
│       ├── test/java/             JUnit 4 unit tests (JVM, no device)
│       └── androidTest/java/      Espresso and Room DAO tests
└── gradle/                        Wrapper and version catalog
```

Naming rules: `PascalCase` classes, `camelCase` methods and variables, `UPPER_SNAKE_CASE`
constants, `snake_case` layouts with a type prefix (`activity_login.xml`, `item_transaction.xml`),
and IDs like `btn_save` / `tv_balance`. Details in [`AGENTS.md`](AGENTS.md).

## Documentation

The `docs/` directory is the source of truth for requirements and design. Read in order, or jump
straight to what you need:

| Document | What it answers | Read it when |
|---|---|---|
| [`01-project-charter.md`](docs/01-project-charter.md) | What are we building, for whom, and what is excluded? | You need scope, stakeholders, or constraints |
| [`02-requirements.md`](docs/02-requirements.md) | What exactly must the system do? | You are implementing or grading a requirement |
| [`03-system-design.md`](docs/03-system-design.md) | How is the app structured and why? | You are adding a layer, module, or flow |
| [`04-data-model.md`](docs/04-data-model.md) | What tables, columns, and DAO methods exist? | You are writing or changing a query |
| [`database/README.md`](docs/database/README.md) | Public DB source of truth: ER, relationship & use-case diagrams | You are scaling the schema or onboarding |
| [`database/schema.sql`](docs/database/schema.sql) | Canonical SQLite DDL (`expense_tracker.db`, v2) | You need the exact SQL tables, FKs & indexes |
| [`05-ui-design.md`](docs/05-ui-design.md) | Which screens exist and how do they look? | You are building or restyling a screen |
| [`06-test-plan.md`](docs/06-test-plan.md) | How is each requirement verified? | You are writing tests or triaging a failure |
| [`07-project-plan.md`](docs/07-project-plan.md) | What is the schedule, risk, and change process? | You are planning work or slipping a date |
| [`09-stitch-redesign.md`](docs/09-stitch-redesign.md) | How does the Stitch design map onto the screens? | You are restyling or adding a screen |
| [`08-release-checklist.md`](docs/08-release-checklist.md) | What must I run and check before submitting? | You are preparing a build for hand-in or a demo |
| [`11-sms-sync.md`](docs/11-sms-sync.md) | How do bank texts become entries, and what is supported? | You work on SMS sync or add a bank |
| [`12-product-ux-redesign.md`](docs/12-product-ux-redesign.md) | What should each signed-in screen help a person do? | You redesign a core screen or money-entry flow |

**Traceability chain:** charter scope → `FR-*` / `NFR-*` requirements → use cases `UC-1`–`UC-12`
→ design decisions `AD-1`–`AD-13` → screens `S1`–`S13` → 67 test cases numbered `T-01`–`T-86`
(numbering is grouped by module, so gaps are intentional). Every Must-have `FR` is referenced by
at least one test case.

### SDLC Timeline

| Milestone | Days | Scope | Exit criterion |
|---|---|---|---|
| **M1** Docs & Setup | 1–3 | Docs, Gradle project, package skeleton | Empty Dashboard launches |
| **M2** DB & Auth | 4–7 | Room entities/DAOs, hashing, session, registration | Register → sign in → relaunch → still signed in |
| **M3** CRUD, Budgets, Charts | 8–11 | Transaction and category CRUD, limits, chart views | Full feature walkthrough works |
| **M4** Build, QA, Submit | 12–14 | Test suites, Lint, APK, doc review | All Must-have tests pass |

## Getting Started

### Prerequisites

- **Android Studio** (latest stable) with Android SDK Platform **34** and build tools installed.
- **JDK 17 or 21.** The Android Gradle Plugin does not support JDK 25 — builds will fail on it.
- An **emulator** (API 24+ recommended for testing the minimum) or a physical Android device.

### Build & Run

```bash
# Clone, then open the project in Android Studio
git clone <repository-url>
cd ExpenseTrackerApp

# Build the debug APK
./gradlew assembleDebug

# Install on a running emulator/device
./gradlew installDebug
```

Then open the app and either register a new account or tap the demo prefill button on the Login
screen to load the seeded test account (`demo@expensetracker.et` / `demo12345`). The demo account
starts with a realistic month of sample data: an over-budget category, one exactly at its limit,
an untouched category, last month's history, two repeating entries and two savings goals. Delete
every transaction and the sample data is restored next launch.

**Updating from an earlier build** keeps all accounts and records: the database is upgraded in
place from version 1 to 2 (see [`docs/04-data-model.md`](docs/04-data-model.md) §6).

### Finding your way around

| To do this | Go to |
|---|---|
| Find an entry from any month | Dashboard → **Search**, or the magnifier on Transactions |
| Copy an entry | Open it → **Duplicate** |
| Bring back an entry swiped away by mistake | **Undo** on the message that follows |
| Add a category, or change its name and icon | Dashboard → **Categories** → **+**, or tap a category |
| Tidy up a category | Dashboard → **Categories** → tap it → **Move transactions to…** |
| Repeat a salary or bill | Add transaction → **Repeat**, or Dashboard → **Repeating** |
| Save towards something | Dashboard → **Goals** |
| Reuse last month's budget | Budget → **Copy last month's limits** |
| Get your data out | Reports → **Export to CSV** |
| Switch between light and dark | Profile → **Appearance** |

### Commands

| Command | Purpose |
|---|---|
| `./gradlew assembleDebug` | Compile and package the debug APK into `app/build/outputs/apk/debug/` |
| `./gradlew installDebug` | Build and install onto the connected emulator/device |
| `./gradlew test` | Run JUnit 4 unit tests in `app/src/test` (no device needed) |
| `./gradlew connectedAndroidTest` | Run Espresso and Room DAO tests on a device/emulator (needs one connected; first run is slow because of password hashing) |
| `./gradlew lint` | Static analysis; must report no errors before submitting |
| `./gradlew clean` | Delete build outputs |

> The Gradle wrapper (Gradle 8.7, AGP 8.5.2) is in the repository. Run with JDK 17 or 21.

## Data Model

Six tables in `expense_tracker.db` (schema version 2). Money is `DOUBLE` in ETB; dates are
epoch millis (no type converters needed). The public, single-source-of-truth SQL DDL and full
ER / schema relationship / use-case diagrams live in
[`docs/database/README.md`](docs/database/README.md) and
[`docs/database/schema.sql`](docs/database/schema.sql).

| Table | Purpose | Key constraints |
|---|---|---|
| `users` | Accounts and hashed credentials | `email` unique; `passwordSalt` + `passwordHash`, never plaintext |
| `categories` | User-owned income/expense categories, each with an icon | `type` ∈ (`INCOME`, `EXPENSE`); unique (`userId`, `name`, `type`) |
| `transactions` | Income and expense entries | `amount > 0`; FK to category, `ON DELETE RESTRICT` |
| `budgets` | Per-category monthly limits | Unique (`userId`, `categoryId`, `yearMonth`), `yearMonth` as `YYYY-MM` |
| `recurring_rules` | Entries that repeat, with their next due date | `frequency` ∈ (`DAILY`, `WEEKLY`, `MONTHLY`, `YEARLY`) |
| `goals` | Savings goals: target and amount saved | Never part of the balance |

```mermaid
erDiagram
    USER ||--o{ CATEGORY : owns
    USER ||--o{ TRANSACTION : records
    USER ||--o{ BUDGET : sets
    USER ||--o{ RECURRING_RULE : repeats
    USER ||--o{ GOAL : "saves for"
    CATEGORY ||--o{ TRANSACTION : classifies
    CATEGORY ||--o{ BUDGET : limits
    CATEGORY ||--o{ RECURRING_RULE : classifies
```

Balance and totals are **derived, never stored**: period income − period expense, and the overall
monthly budget is `SUM(limitAmount)` for that month. Default categories seeded per new user:

| Type | Categories |
|---|---|
| Expense | Food, Transport, Rent, Utilities, Health, Education, Other |
| Income | Salary, Allowance, Gift, Freelance, Other |

Full DDL, indexes, and DAO contracts are in [`docs/04-data-model.md`](docs/04-data-model.md).

## Testing

| Level | Tool | Covers |
|---|---|---|
| Unit | JUnit 4 (JVM) | Validators, `MoneyFormatter`, `PasswordHasher`, period math, summary arithmetic, due dates, sorting, CSV output, theme choice, contrast of both palettes |
| Instrumented DAO | JUnit + Room in-memory | CRUD, aggregations, constraints, cascades, search, repeating entries, schema upgrade |
| UI | Espresso | Sign-in, registration, category creation, search, duplicate, repeat, goals, theme switching |
| Static | Android Lint | Style, accessibility, unused resources |

Test cases are traced to requirements in [`docs/06-test-plan.md`](docs/06-test-plan.md)
(67 cases numbered `T-01`–`T-86`). Naming mirrors the class under test — `ExpenseValidatorTest` tests
`ExpenseValidator`. Charts are verified via state assertions after `setData(...)`, plus one
no-crash smoke test, rather than pixel diffing.

**Release gate:** every Must-have test passes, Lint reports no errors, and a 15-minute manual
session (sign in → add transactions → set budgets → view reports → sign out) completes without a
crash.

## Security & Privacy

- **No network.** No `INTERNET` permission, no analytics, no telemetry, no cloud backup.
- **Hashed passwords.** PBKDF2WithHmacSHA256, 210,000 iterations, 256-bit derived key,
  `SecureRandom` 16-byte salt per user, hex-encoded. Hashing runs off the main thread. PBKDF2 is
  built on `HmacSHA256` (not `SecretKeyFactory`, which needs API 26) so it works on `minSdk 24`.
- **On-device only.** The database lives in the app sandbox. The only way data leaves it is a CSV
  file you export yourself, saved where you choose through the system file picker. That file is
  plain text, so treat it like any private document.
- **No financial connectivity.** The app never contacts banks and never processes payments.
- **Secrets stay out of Git.** No keystores, signing passwords, or API keys in the repository.

## Scope

**In scope:** local accounts and profile management · income and expense CRUD with search, sorting
and undo · categories and per-category monthly budgets · period summaries, balance, reports, and
custom charts · CSV export · repeating entries · savings goals.

**Out of scope for this delivery:** bank/payment integration · cloud sync or backup · reminders
and notifications · multi-currency · biometric locking · PDF export and importing files ·
multi-user accounts.

## Roadmap

Deferred by design, tracked in [`docs/07-project-plan.md`](docs/07-project-plan.md) §8. New ideas
go here rather than into an active milestone:

1. Cloud backup and synchronisation
2. Reminders before a repeating entry falls due
3. PDF reports and CSV import
4. Multiple-currency support
5. Optional biometric app lock
6. More detailed budget insights

## Contributing

1. Read [`AGENTS.md`](AGENTS.md) for structure, style, testing, and commit conventions.
2. Check the requirement you are implementing in [`docs/02-requirements.md`](docs/02-requirements.md).
3. Keep changes within the charter's scope; log anything new against the roadmap.
4. Before opening a change: `./gradlew assembleDebug`, `./gradlew test`, `./gradlew lint`.
5. Use short imperative commit subjects (`Add expense entry screen`), one logical change each,
   and state the affected module and how it was tested in the pull request.

**Resolved decision (FR-4.3):** a category that has transactions can be deleted; its
transactions are reassigned to that type's seeded **"Other"** category first
(`Repository.deleteCategory`). `CategoryRulesTest` and `TransactionRepositoryTest` cover the
rule, and `02-requirements.md` records the chosen behaviour.

## Notes

- No license file is present. Add one before distributing the project publicly.
- The package ID `com.expensetracker` is provisional; update it if the instructor specifies one.
- The `data` package is fully populated (`entity/`, `dao/`, `model/`); only the thin
  `package-info.java` markers remain, one per module.
