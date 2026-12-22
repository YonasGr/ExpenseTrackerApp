# Repository Guidelines

Android personal expense tracker (mobile application development coursework). Record income and
expenses, categorize transactions, set basic budgets, and view summaries. **Java + XML only** —
no Kotlin, Jetpack Compose, or third-party UI frameworks.

## Project Structure & Module Organization

```
app/src/main/java/com/expensetracker/   Java source (activities, fragments, models, db)
app/src/main/res/layout/                XML screen definitions
app/src/main/res/values/                strings.xml, colors.xml, themes.xml
app/src/main/res/drawable/              Icons and shape assets
app/src/main/res/menu/                  Option and navigation menus
app/src/test/java/                      Local JUnit tests (no device)
app/src/androidTest/java/               Instrumented tests (emulator/device)
app/build.gradle                        Module dependencies and SDK versions
```

Organize Java code by module matching the system modules: `auth`, `transaction` (income and
expense share one list and form), `budget` (limits and the category manager), `reports`, and
`planning` (repeating entries and savings goals), plus `data` (Room) and `ui`.

Changing a table means raising the version in `AppDatabase`, adding a `Migration` in
`Migrations.java`, committing the new file under `app/schemas/`, and covering it in
`MigrationTest`. Never use a destructive fallback: people's records must survive updates.

## Build, Test, and Development Commands

- `./gradlew assembleDebug` — build the debug APK.
- `./gradlew installDebug` — build and install on a running emulator/device.
- `./gradlew test` — run unit tests in `src/test`.
- `./gradlew connectedAndroidTest` — run instrumented tests on a device.
- `./gradlew lint` — run Android Lint and report style/correctness issues.

Open the project in Android Studio to run or debug interactively.

## Coding Style & Naming Conventions

Indent Java with 4 spaces, XML with 4 spaces; keep lines under 100 characters.
Class names `PascalCase`, methods and variables `camelCase`, constants `UPPER_SNAKE_CASE`.
Layout files `snake_case` with a type prefix (`activity_login.xml`, `item_transaction.xml`);
IDs likewise (`btn_save`, `tv_balance`). Put all user-visible text in `strings.xml`
(`@string/...`), never hardcoded in XML. Run `./gradlew lint` before pushing.

Use a tonal Material 3 Expressive palette: teal primary and containers for hierarchy, while green, amber and
red keep their meaning for income and budget health. Every color
comes from `colors.xml`. A new color needs a dark version under the same name in
`values-night/colors.xml`; `ThemeColorsTest` fails otherwise, and also when text drops below 4.5:1
contrast in either theme. See `docs/05-ui-design.md` §6.

Signed-in screens follow `docs/13-ledger-design.md`, which overrides the palette guidance above.

## Testing Guidelines

Use JUnit for unit tests (models, validation, total/balance calculations) and Espresso for UI
flows. Mirror the class under test: `AmountParserTest` tests `AmountParser`. Cover
CRUD for income/expense, category assignment, budget rules, and summary/balance math.

## Commit & Pull Request Guidelines

This repository has no commit history yet. Use short imperative subjects
(`Add expense entry screen`), one logical change per commit. Pull requests should describe the
change, list the module affected, note how it was tested, and link the related issue.

## Security & Configuration

Keep credentials and API keys out of source control. Store user data locally; no bank
connections or payment processing are in scope.
