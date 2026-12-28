# ExTrack design spec

## Principles
1. Each main screen has ONE picture of the money, unique to that screen.
2. No stacks of bordered cards. Use space, type and thin rules.
3. Color means something: green = app, lime = good/now/quiet, amber = attention, income green = money in.
4. Big numbers, tabular digits (`tnum`). Important controls are large.
5. Real data only; design empty, first-week, over-budget and long-number states.

## Tokens
| token | value | use |
|---|---|---|
| green | #0F3D2E | headers, primary buttons, add button |
| green_chip | #1F5240 | pills and round buttons on green |
| green_bar | #4E7A66 | inactive bars on green |
| lime | #C8F169 | today, highlights, quiet days |
| on_green_muted | #B8CCC2 | secondary text on green |
| ink / muted | #14201B / #5C6862 | text |
| line / soft | #E7EBE8 / #F0F3F1 | rules, fields |
| income | #0B6E41 | money in |
| amber | #F2A93B | attention |

Categories: Food #0F3D2E, Groceries #3F8567, Transport #F2A93B, Utilities #86AE2E, Phone #7D8F86, Other #6FA98C. User-made categories need a stable palette rule.
Dark mode was never mocked: propose it (near-black green surfaces, same lime) and get approval.

Type: Manrope 500–800 (bundle the font files; OFL). Screen title 30, hero 48–64, section 17, body 15, caption 12 sp. Spacing: 24 side padding. Radius: 12–16 controls, pill 22. Touch targets 48dp. Money in ETB.

## Shared
- Header on green: month pill "December ▾" (opens month list) left, round lime profile button right.
- Bottom bar, flat, 72dp: Home, Activity, [56dp green rounded-square + with lime icon], Budget, Reports.

## Screens (see screens/*.png and mockups/*.html)
- **Home**: green header, 56sp spent, "X left of Y", 28–31 daily bars (today lime). Below: amber "N messages need a category" strip, flat recent list.
- **Activity**: header with title, search and month round buttons; 14-day dot chart (one dot per payment, area ~ amount, colored by category, hollow ring = no spend; tap jumps to day). Filter chips (All, telebirr, CBE, Cash). Timeline list, marker size follows amount.
- **Budget**: header with amount left, forecast, cumulative-spend line vs dashed even pace. Category rows with 30-segment bar and a tall tick at today's pace. Forecast must treat rent/one-off bills separately. Handle over budget and no budget.
- **Reports**: three unboxed KPIs with micro-visuals (daily average + sparkline, quiet days + dots, vs same days last month); waffle of 100 squares = budget (empty = unspent); last month vs this month 100% stacked bars joined by ribbons.
- **Add entry**: expense/income switch, huge amount, category grid, live "after this" budget bar, source/date/note chips, own keypad.
- **Profile**: green header with avatar, name, 12-week quiet-day grid and three stats; flat settings rows. Keep every existing row (sync switch, categories, goals, scheduled, payees, appearance, notifications, security, language, backup, redo setup, about, terms, sign out).
- **Share card**: "N days I spent nothing", calendar without day numbers, % of budget, categories on pace. NEVER show amounts. New feature: render to image and use the share sheet.

## Quiet (lime) days
A day with no expense may only be a day not logged. Count it only after the user confirms (new stored field). Never guilt the user.

## Not mocked (design in the same language, show the owner first)
Splash, onboarding (3 pages), permissions, login, register, PIN setup/unlock/recovery, setup flow, building plan: full green or green top half, one large data-like illustration each (bars, waffle, dots) instead of emoji art, one primary button.
Transaction edit, categories, goals, recurring, payees, SMS sync, backup, security, notifications, appearance, edit profile, change email/password, dialogs, snackbars, empty states: flat rows, green header, same controls.

## Done means
Every `activity_*` layout restyled, no old art or curved nav left, light and dark checked, large font scale checked, TalkBack labels on charts, tests pass.

Mockup figures are invented and not fully consistent; the mockups were never compared on a device.

## Known mockup flaws (fix, do not copy)
- Reports: the quiet-day dots wrap unevenly; give them a tidy 7-column grid.
- Activity dots and sample rows do not all reconcile.
