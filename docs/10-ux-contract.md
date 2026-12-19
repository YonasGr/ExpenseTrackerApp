# 10 — UX Contract and Audit

Audit of every screen against the emotional-design, behavioral and financial-ethics rules the
product follows. Precedence when rules conflict: **1** safety, honesty, autonomy and accessibility;
**2** behavioral and cognitive viability; **3** contextual emotional fit; **4** visual craft.

Assumptions: Android phone, one hand, often offline, ETB, English, students with a tight month.

## Rules that already hold (keep them)

- No gamification: no confetti, XP, badges, streaks or variable rewards. Progress bars appear only
  on real mechanics: budgets and savings goals.
- Color carries meaning only (income green; amber/red for budgets and a negative balance), and the
  budget text always repeats what the bar color says.
- Amounts use tabular numerals and go through `MoneyFormatter`.
- Delete from the list is reversible: confirm, then Undo for seven seconds.
- Offline, no permissions, local data (see `ManifestTest`).

## Principles selected per screen

| Screen | Principles (task trigger → UI consequence) |
|---|---|
| Splash, Login, Register | Processing fluency (first impression → one mark, one action); Recognition over recall (demo fill, visible password toggle) |
| Onboarding, Setup, Building plan | Endowed progress only on real setup steps (areas are pre-chosen from the person's pick); skip/defer-friendly; value shown before any ask |
| Dashboard | Cognitive load (anxious glance → balance largest, one comparison line); Gestalt common region (one totals card); Hick (one primary action, tools behind a menu) |
| Activity (list) | Fitts (thumb-reach add button, 48dp rows); Recognition over recall (visible search, searchable category picker); Reversibility (Undo) |
| Add / edit transaction | Hick (type, amount, category, date first; the rest under *Optional details*); Prospect theory handled neutrally (limit hint states the amount above the limit, no alarm) |
| Budgets, Categories | Autonomy (every limit is editable, 0 removes it); non-punitive variance ("N% used", amounts, no verdicts) |
| Reports | Sensemaking (month-over-month with percent and "so far" wording); text summary beside every chart (`cd_*_summary`) |
| Repeating, Goals | Epistemic labeling (scheduled entries are labeled as scheduled); Self-determination (pause, change, stop; goals never touch the balance, and the empty state says so) |
| Profile, Security, Appearance | Radical transparency (data stays on device); least privilege (PIN optional); reversible choices |

## Changes made in this pass

| Finding | Rule | Change |
|---|---|---|
| Failures used a `Toast` that vanishes with no next step | Recovery path; honest errors | New `Feedback.error(...)` Snackbar with **Try again** for transaction save and CSV export; plain Snackbar for profile, email and password save errors |
| Over-limit dialog was titled "Over budget" and never said by how much | Shame-free, factual variance; consequence preview | Title "Above the monthly limit"; message names the entry total, the limit and the **amount above**, and says it can still be saved |
| "Next due 12 Jan" on projected rows | Epistemic labeling | "Scheduled for 12 Jan" so a planned entry is never read as a settled one |
| Export failure text implied a data problem | Honesty | "Couldn’t write the file. Your records in ExTrack are not affected."; a missing file app now has its own message instead of "Something went wrong" |
| Appearance and Profile spun and overshot icons; only Onboarding honored reduced motion | Reduced-motion fallback; no bouncy physics | New `Motion.enabled()` (system *Remove animations*) used by all three; theme change applies instantly when motion is off; spin and 1.18× overshoot replaced by a 120 ms 1.06× press and a 90 ms fade |
| Nothing prevented tone regressions | Anti-slop quality bar | `CopyToneTest` fails on shaming/urgency words, exclamation marks, or an over-limit message without the amount |

## Copy deck (changed strings)

| Key | Text |
|---|---|
| `budget_warning_title` | Above the monthly limit |
| `budget_warning_message` | %1$s would reach %2$s, which is %4$s above its %3$s monthly limit. You can still save it. |
| `error_save_failed` | Couldn’t save your changes. Try again. |
| `error_no_file_picker` | No app on this device can save files, so the export was not created. |
| `export_failed` | Couldn’t write the file. Your records in ExTrack are not affected. |
| `action_retry` | Try again |
| `dashboard_next_due` | Scheduled for %1$s |

## Microinteraction spec

| State | Trigger | Feedback | Timing | Reduced motion | Recovery |
|---|---|---|---|---|---|
| Entry saved | Save | Screen closes; list shows the row | Window transition 180 ms decelerate | System scale applies | Edit or delete from the row |
| Save or export failed | Operation error | Snackbar, no sound or haptic | Shown 8 s with Try again | Same | **Try again**, or edit and retry |
| Over the category limit | Save an expense above the limit | Dialog with amount above; **Save anyway** / **Cancel** | None | Same | Cancel returns to the form unchanged |
| Delete from list | Confirm | Row removed; Undo Snackbar | 7 s | Same | **Undo** |
| Theme change | Pick a theme | 120 ms press, then theme applies | decelerate | Applies immediately | Pick another |
| Empty / loading | No data / first query | Designed empty state with one action | — | Static | Add the first entry |

## Not done, and why (next steps)

- **Delete from the edit form has no Undo.** The dialog says so honestly, but the list flow is
  better. It needs a pending-delete hand-off back to the list (or a soft-delete column and
  migration); it should not be done without a build and `MigrationTest`.
- **Month comparison states percent only.** Adding the amount ("ETB 140 above last month") needs
  `SpendingComparison` to expose the difference.
- **No stale/pending model.** All data is local and confirmed, so there is nothing to label beyond
  scheduled entries. Revisit if sync is ever added.
- Tap-target and TalkBack sweeps need a device; they are not part of this pass.
