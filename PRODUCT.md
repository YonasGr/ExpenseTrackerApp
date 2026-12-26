# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

Individuals managing personal finances, primarily students and others who need a simple,
low-friction way to monitor daily spending. Users enter and maintain their own records.

## Product Purpose

ExTrack helps people record income and expenses, organize transactions, monitor budgets,
and review financial activity over a selected period. Success means users can understand where
their money goes, track available balance, and plan from organized records.

## Positioning

A personal finance tracker built around manual entry and offline, on-device records. It does not
connect to banks or process payments; users are responsible for entering accurate data.

## Operating Context

Users record transactions as they occur, assign categories and dates, set monthly category limits,
and review summaries and reports. They may set recurring entries and savings goals. Data is stored
on the device; users can export CSV files through the system file picker for use in a spreadsheet.

## Capabilities and Constraints

- Local accounts, profile management, and light, dark, or automatic theme selection.
- Income and expense entry, editing, deletion, search, sorting, and category assignment.
- Custom categories, monthly category budgets, budget warnings, period summaries, charts, and CSV
  export.
- Recurring entries (daily, weekly, monthly, or yearly) and savings goals.
- Fully offline; no bank connection, payment processing, cloud sync, or backup. Optional daily
  reminders, notifications, and import of bank and wallet SMS run on the device.
- Supports Android 7.0 and later. Built with Java and XML, using Room over SQLite for local
  storage. Existing project constraints prohibit Kotlin and Jetpack Compose.
- Currency is ETB (Birr); the interface is English-only.
- Passwords are stored as salted hashes. User data stays on-device unless the user exports it.

## Brand Commitments

- Product name: ExTrack.

## Evidence on Hand

- `README.md` documents product scope, feature modules, architecture, security, and release status.
- `docs/01-project-charter.md` through `docs/08-release-checklist.md` contain project requirements,
  design, data model, and QA records.
- The repository includes the Android application and demo sample data. No testimonials or external
  product claims are established.

## Product Principles

- Keep personal financial records available offline on the user's device.
- Make routine transaction entry and review straightforward.
- Derive balances and overall budget totals from recorded transactions and category limits.
- Give users control over exporting their records.
- Keep financial connectivity and payment processing outside the product's scope.


## Sign-in (current)

Google only, verified by Supabase. See `docs/14-google-auth.md`. Records stay on the device.
