# 13 — Ledger: the signed-in screen design

Implements and supersedes the proposal in `12-product-ux-redesign.md`. Login, onboarding, budget
setup, splash and the bottom navigation keep their earlier design.

## Rules

1. Each screen answers one question, and the answer is the largest thing on it.
2. One row pattern everywhere (`item_line`): name and note left, figure right, optional bar.
3. Length and position carry quantity. The pace bar's tick marks today.
4. Teal fills the headline card and actions, red only above a limit, green only for money received.
5. Material 3 Expressive surfaces: one asymmetric hero card per screen, budget tiles with ring
   gauges, rounded segmented lists. Squircle icons are money out, circles money in, a dashed tile
   has no limit. Status comes from headings and words, never colour alone.

| Screen | Question | Leads with |
|---|---|---|
| Home | What can I still spend? | Left in limits and per day, then exceptions, coming, latest |
| Activity | What happened? | Entries grouped by day with each day's net |
| Budget | Which limit needs me? | Groups: over, ahead of pace, fully used, within, no limit |
| Reports | What changed? | A sentence, then cumulative spending against last month |
| Add entry | What did I spend? | Amount on its own keypad, most used categories first |

## Definitions

- **Left in your limits**: sum of category limits minus spending in those categories. It is not
  a bank balance.
- **Per day**: (left minus repeating expenses still due this month in limited categories) divided
  by the days remaining, today included (`Pace.perDay`).
- **Ahead of pace**: spending above limit x day / days, plus 5% of the limit (`Pace.status`).
  A large early bill can trigger it; a limit spent exactly shows as fully used instead.

Theme: `Theme.ExpenseTracker.Ledger`, applied per activity in the manifest.

## Research

- NN/g, preattentive processing on dashboards: https://www.nngroup.com/articles/dashboards-preattentive/
- UXDA, "safe to spend" on the home screen: https://theuxda.com/blog/top-20-financial-ux-dos-and-donts-to-boost-customer-experience
- Monzo, left to spend after upcoming payments: https://monzo.com/blog/2018/08/21/budget-with-monzo

None of this has been tested with users of this app.

## Still to do

Profile and settings screens only lost their card styling; their structure is unchanged, as is the
transaction action sheet. Goals and repeating entries are still two screens.

## Rules for every new screen

- Build the layout in XML, with the shared toolbar, text styles and spacing dimensions.
- Any button that starts background work uses `LoadingButton` with a contained `LoadingIndicator`.
- Put all visible text in `strings.xml`, then add it to `values-am` and `values-om`.
