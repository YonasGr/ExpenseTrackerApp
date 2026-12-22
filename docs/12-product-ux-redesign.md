# 12 — Product UX Redesign

**Status:** Proposed product direction and implementation plan
**Prepared:** 22 December 2026
**Scope:** Signed-in screens and money-entry/review flows. Login, onboarding, budget setup,
splash, and the existing bottom-navigation tabs stay out of scope.

This document replaces the screen and interaction direction in `docs/05-ui-design.md` for the
screens in scope. `docs/05-ui-design.md` remains useful as an inventory of the current build; its
visual prescriptions are not the redesign target.

## Decision

Redesign the app around the questions people open a money tracker to answer:

1. What money did I record coming in and going out this month?
2. Where did the spending go?
3. How much of each limit has been used, and what remains?
4. What just happened, and can I correct it?
5. What commitments or goals should I keep in view?

Each screen gets one main job and one clear answer. Summaries lead to records that explain them.
The app must say **recorded** when it means recorded activity; it must not imply a bank balance or
complete spending history when it only has manual entries and recognized SMS alerts.

The visual direction is quiet and information-led: neutral surfaces, a strong type hierarchy,
short useful labels, fewer containers, and color reserved for a small number of semantic states.
Material components can remain implementation tools. They do not determine the screen structure.

## Research basis and limits

### Evidence used

- The CFPB's consumer-derived definition of financial well-being includes control over
  day-to-day finances, capacity for shocks, progress toward goals, and freedom of choice. It also
  cautions that a few financial numbers cannot represent everyone's well-being. This supports a
  tracker that explains a period and its records instead of presenting one unexplained “health”
  score. The source is US research, so the definition is used as a product lens, not as a claim
  about Ethiopian users: [CFPB financial well-being framework](https://www.consumerfinance.gov/consumer-tools/financial-well-being/about/).
- Odit is a relevant Ethiopian-market reference because it organizes SMS-derived records with
  provider, account, direction, fees, balance, counterparty, and internal-transfer concepts. Its
  public API makes those fields visible, and its parser write-up describes provider-specific
  patterns, explicit non-transaction exclusions, and corpus-wide checks for bad matches. These
  are useful product and reliability signals; they are not proof that copying Odit's UI would fit
  ExTrack: [Odit transaction model](https://odit.et/connect/api),
  [Odit parser engineering](https://odit.et/engineering/inside-the-yaml-pattern-engine),
  [Odit supported Ethiopian banks and wallets](https://odit.et/support).
- Monzo documents period spending/category breakdowns, running account balance, and category
  spending targets as different views. That distinction is useful because ExTrack currently has
  no account balance model. ExTrack can borrow the separation between these questions without
  borrowing a bank's claim to know a user's total available cash. Monzo is a UK bank product and
  its help page describes features, not independent usability evidence:
  [Monzo spending, balance, and targets](https://monzo.com/help/budgeting-overdrafts-savings/trends-spending-and-balance-web).
- Nielsen Norman Group's guidance for complex applications supports keeping frequently needed
  information recognizable, offering shortcuts after the basic path is clear, and deferring
  information that is irrelevant or rarely needed. Its IA guidance distinguishes the organization
  of features and content from the navigation component used to reach them. This reinforces the
  decision to improve screen jobs and content relationships while leaving the bottom tabs alone:
  [complex-application heuristics](https://www.nngroup.com/articles/usability-heuristics-complex-applications/),
  [information architecture and navigation](https://www.nngroup.com/articles/ia-vs-navigation/).
- UK government data guidance recommends using dashboards for high-level indicators, making the
  hierarchy clear, and not making interaction a prerequisite for understanding the headline.
  Department for Education chart guidance requires a text equivalent and says the chart should not
  rely on color alone. These are strong accessibility and clarity references, although they are
  not Android-specific standards: [dashboard and interactive-data guidance](https://brand.design-system.service.gov.uk/data/interactive-data/),
  [chart guidance](https://design.education.gov.uk/design-system/patterns/charts).
- Android's Views guidance recommends interactive targets of at least 48dp and meaningful
  descriptions for controls. The redesign keeps these requirements while simplifying visible
  controls: [Android Views accessibility guidance](https://developer.android.com/guide/topics/ui/accessibility/views/apps-views).
- A field study using budgeting-app data, a credit-union experiment, and a financial diary found
  budgets can influence spending even when people do not stay within them. The design implication
  is to present a budget as a person's editable plan and its factual variance, not as a moral
  verdict or proof of available money. This evidence comes from UK, Canadian, and US contexts:
  [Lukas and Howard, Journal of Consumer Research](https://doi.org/10.1093/jcr/ucac024).

### What is inferred, not yet user-validated

The codebase and product brief identify students and people managing everyday ETB income and
spending as the likely audience. The scenarios and task priorities below are product hypotheses
based on that scope and the current app. No interviews, usability sessions, or event data were
available for this plan. The final structure should be tested with people who actually manage
cash, bank accounts, and mobile-wallet activity in Ethiopia before treating it as validated.

## Current-product audit

The main weakness is the information structure, not the existence of Material UI components.

| Current area | Evidence in the build | UX problem to solve |
|---|---|---|
| Home / Dashboard | The layout stacks a month selector and a featured balance card, then an alert, an overall budget panel, and a mixed goals/upcoming-payments panel. The screen has no recent-transactions list, although the old screen spec promises one. | The dominant number is labelled “balance” even though it is a period calculation. The screen spends space on several separate concepts without helping the user move from the month summary into the records behind it. |
| Transactions | Search is permanently present; type chips, month control, category filter, and a total all compete before the list. | The record list is the main job, but its controls consume a large part of the first viewport. Search and less-used filters need staged disclosure. |
| Budget | Month control and add-category action share the top row. Summary totals and progress sit above a list of category cards, each with a bar. | Category setup, limit management, and month health are mixed together. Repeated bars and cards add visual weight without clarifying what “remaining” means. |
| Reports | A balance headline, two income/expense tiles, a category chart, and a day trend chart are all presented on one scroll. | The screen presents charts and totals but does not lead with a plain-language finding. “Balance” is still ambiguous, and two different chart questions compete. |
| Add/edit transaction | Type, amount, category chips, date, note, and a repeat card are visible in one form. | Fast entry and optional planning controls have the same visual presence. Common entry should be short; less frequent details should appear when asked for. |
| Goals and recurring entries | These are separate full-screen lists, reached through secondary routes; Dashboard mixes their rows together. | The product has no coherent “plans” concept, while the Dashboard partially duplicates it. |
| Style guidance | `docs/05-ui-design.md` prescribes an expressive hero, tinted containers, icon tiles, illustrations, and motion after earlier neutral rules. | The spec rewards component treatment before information priority, so each feature becomes another decorated card. |

The audit is based on `activity_dashboard.xml`, `activity_transactions.xml`, `activity_budget.xml`,
`activity_reports.xml`, `activity_transaction_form.xml`, the matching Activities/ViewModels, and
the current UI documents. The mismatch between the documented recent-activity section and the
actual Dashboard is a concrete example of the screen model drifting from the product model.

## Product and information architecture

Keep the existing four bottom destinations and their navigation behavior. Reframe their contents
around user questions:

```mermaid
flowchart TD
    H[Dashboard — How is this month going?]
    T[Transactions — What happened?]
    B[Budget — How are my limits doing?]
    R[Reports — What changed, and where?]
    P[Plans — What is coming up or what am I saving for?]
    C[Categories — How do I organize records?]
    X[Transaction detail / edit / review]

    H --> T
    H --> B
    H --> P
    B --> T
    B --> C
    T --> X
    T --> C
    R --> T
```

`Plans` is a secondary destination linked from Dashboard and profile/tools; it groups goals and
recurring items by purpose without adding a bottom tab. Categories stays available from Budget
and transaction filters. A record's detail/edit/review view is reached from its row. SMS sync stays
in its existing settings/profile location.

## Screen concepts

### Dashboard — answer “How is this month going?”

1. **Period context:** one compact month selector with the month and year visible.
2. **Primary fact:** “Expenses recorded this month” with one prominent ETB total. If a useful
   comparison exists, show one sentence against the same point in the previous month. Use
   “recorded” or “so far” when the period is incomplete.
3. **Secondary facts:** income recorded and net recorded appear as smaller, clearly labelled
   values. Do not call net recorded “your balance” unless the data model gains account/opening
   balances and the product computes a real available balance.
4. **Budget glance:** show one compact aggregate of actual spending against configured category
   limits. State that this only covers categories with limits. Link to Budget. Show a category
   warning only when it gives a useful next action; do not repeat the same warning in multiple
   cards.
5. **Recent activity:** show the latest three records with a direct “All transactions” route.
   This must be real activity from the same data source and period shown above.
6. **Primary action:** one clearly named add-transaction action. Goals and recurring details move
   to Plans; the Dashboard gets a quiet Plans link instead of several plan cards.

**Do not show:** a bank-like available-balance claim, a large decorative hero, separate cards for
every metric, an always-visible alert, or a collage of goals and upcoming items.

### Transactions — answer “What happened?”

1. Lead with the selected period and a compact count of records. A period change is obvious and
   does not require searching.
2. Give the type choice a small, predictable control: All, Expense, Income.
3. Make the chronological ledger the main visual region. Group by day only when that grouping
   helps scanning; show a small daily subtotal only when it does not compete with row amounts.
4. Each row puts the recognizable payee/note first, category and date/source second, and amount
   aligned at the end. Sign and a restrained semantic cue distinguish incoming from outgoing;
   icon color is not the only signal.
5. Search opens from a visible search action and searches all periods. Less-used period, category,
   source, and review filters live in one filter sheet with active filters summarized in plain
   language and one clear reset.
6. Tap opens a detail/edit view. Imported records show where they came from and make category
   correction easy. Destructive actions keep the current confirmation and undo safety.
7. Empty states identify whether the period is empty or filters hid results and provide the next
   useful action.

### Budget — answer “How are my limits doing?”

1. Show the month and a single sentence/value for **spending in budgeted categories versus their
   combined limits**. Show the remaining amount only with that same scope. Avoid presenting the
   sum of category limits as all the money the person can spend.
2. Order categories by attention: over limit first, then closest to limit, then the rest. Keep the
   default order stable when statuses tie.
3. Each category row shows category, spent, limit, remaining/over amount, and a thin usage bar.
   The numbers and short status text remain understandable without the bar or its color.
4. Separate “No limit set” categories from limited categories and show actual spend there, so
   uncapped categories do not disappear from the user's view.
5. Keep editing a category limit one tap away. Put category management and copying last month's
   limits in secondary actions with explicit labels.
6. Empty state: show tracked expenses and explain that no category limits are set; offer “Set a
   limit” and “Manage categories.” Do not manufacture a budget.

### Reports — answer “What changed, and where?”

1. Start with period context and a written headline: for example, “Recorded expenses are ETB 420
   higher than last month through the 22nd.” If there is too little data or the comparison is not
   like-for-like, say so rather than drawing a conclusion.
2. Show income, expenses, and net recorded as compact facts with definitions accessible in
   context. Do not repeat a second large balance hero.
3. Make expense categories the primary breakdown: ranked rows with amount and share, using simple
   horizontal bars only as a comparison aid. Allow a tap to open those transactions.
4. Use one secondary time trend, preferably weekly for a month-scale view. Keep the chart only if
   it answers a real comparison question; otherwise show a short text summary and the transaction
   list.
5. Every chart has an accessible text description and a readable data alternative. The period,
   units, included records, and comparison basis are explicit. Use an explicit export action in
   secondary controls.

### Add/edit transaction — answer “What do I need to record?”

1. First view contains only direction (expense/income), amount, category, date, and Save.
2. Amount is focused for quick entry; preserve ETB formatting and decimal validation.
3. Categories appear as a searchable list with a short “recent/frequent” group based on local
   usage, then the full list. Do not require a large icon-chip grid as the primary picker.
4. Note and repeat details are under a clearly named “More details” group. Repeat expands only
   after selection. Existing repeat rules remain editable from Plans.
5. Edit mode shows the current record and its source. Imported-message origin is visible but does
   not block a user from correcting category/note or deleting a mistaken import.
6. Saving confirms the action in the destination list and preserves the selected period.

### Plans — answer “What is coming up, and what am I saving for?”

Combine goals and repeating rules into one secondary hub with two labelled sections. A user can
scan upcoming obligations separately from progress toward a goal. Recurring entries must say
**scheduled** until posted; a goal contribution must not masquerade as an expense or change a
recorded cash-flow total. Empty states explain the distinction and provide one action per section.

### Categories and secondary management

Category management remains a utility reached from Budget and filters. Present categories as a
plain, well-spaced list with name, type, and usage. Put rename, move, and delete behind a labelled
row action. Avoid a colorful icon grid as the default browsing surface; icons may remain an
optional choice during edit.

## Data truth the UX depends on

The current `PeriodTotals.balance()` is income minus expense for a selected period, while the SMS
parser also reads a bank-stated `balanceAfter` that is not persisted in the transaction entity.
There is no account balance model. Cross-provider transfers can become one expense and one income,
and a manual entry can overlap an SMS-imported entry. Therefore the redesign must use “net
recorded” and “expenses recorded” until the product can prove a more complete meaning.

Before presenting aggregate figures as a trustworthy picture, the data/domain work should:

1. Add a transaction kind for **transfer** and an optional link between the two sides of a known
   internal transfer. Never silently auto-link low-confidence matches. Ask the user to confirm
   likely bank-to-wallet or wallet-to-bank pairs.
2. Retain provider/source as structured data, separately from the editable note. Preserve amount
   semantics: principal, fee where supported, and total outgoing amount. Do not add the same
   transfer's receiving side to income.
3. Make SMS identity insertion atomic and database-enforced. A lookup-then-insert alone can race;
   a non-unique index cannot prove one row per message. Keep a user-visible review path for imports
   and avoid silently matching a manual row solely because amount/date happen to match.
4. Make partial data visible in copy: the app knows only what the user records and what supported
   messages it recognizes. It does not know cash spending that was never entered or a provider
   alert that did not arrive.
5. Keep savings goals and scheduled recurring entries outside actual income/expense totals until
   a dated transaction is posted.

The model changes require Room migrations and tests under the repository's migration rules. They
are not cosmetic changes: they decide whether the figures on Home, Budget, and Reports can be
trusted.

## Visual and interaction rules

- Use the existing neutral foundation and teal brand accent sparingly. The accent marks the
  current selection and the primary action; it is not a background treatment for every important
  number.
- Use green/red only where direction or an exceptional state is genuinely clearer with color.
  Use words, signs, and amounts as primary meaning. Amber/red should not make ordinary spending
  feel like an error.
- Prefer page background plus section spacing and dividers over enclosing every group in a card.
  A surface/container is used when it communicates a real relationship or state.
- Use typography, alignment, and whitespace for hierarchy. Use tabular numerals for money.
- No decorative chart fills, gradients, glass effects, tinted icon badges for every row, or motion
  that merely calls attention to itself. Keep the current light/dark support, reduced-motion
  behavior, and minimum 48dp targets.
- Empty, loading, error, partial-data, and success states are part of each screen specification.
  Avoid illustrations when a short sentence and useful action are clearer.
- Every chart has a nonvisual equivalent. Do not make users open a tooltip to learn the amount or
  the point of a chart.

## Validation plan

These are proposed validation gates, not completed research results.

Recruit six people who use ETB day to day, including students and at least two people whose money
arrives through a mix of cash, bank, or mobile wallet. Do not assume all users have stable monthly
income or set category budgets. Test a clickable prototype on a phone before implementation.

Ask participants to complete these tasks without a walkthrough:

1. Tell us how much they recorded spending this month and what category is largest.
2. Find an older CBE/telebirr transaction and correct its category.
3. Add a cash expense and explain how to edit it.
4. Find how much remains in a specific category limit and what happens when it is exceeded.
5. Explain whether the Dashboard's net number is a bank balance or a summary of recorded entries.
6. Identify a possible transfer between two of their own payment sources and say whether the app
   should count it as income/expense.

Proposed pass criteria:

- At least 5 of 6 core tasks are completed by 5 of 6 participants without moderator help.
- Median time for a simple manual entry is under 30 seconds after one familiarization task.
- At least 5 of 6 participants correctly explain what the Dashboard's primary number includes
  and does not include.
- At least 5 of 6 participants can read the largest expense categories without relying on color.
- No participant mistakes a scheduled entry or goal contribution for a completed transaction.
- Accessibility review confirms 48dp touch targets, scalable text, logical TalkBack order, chart
  alternatives, and understandable light/dark contrast.

If participants misread “net recorded” as current bank cash, remove it from the home summary or
rename it again. If they go to Reports to find a recent transaction, fix the Activity route before
adding a new navigation concept.

## Delivery sequence

1. **Truth and terminology:** audit current totals and imported rows; decide transfer and source
   semantics; replace misleading “balance” copy with period-scoped recorded terms.
2. **IA and prototypes:** map the four existing destinations; create low-fidelity phone layouts
   for Dashboard, Transactions, Budget, Reports, entry, and Plans; test the tasks above.
3. **Shared patterns:** settle type scale, list rows, period controls, filter sheet, summary
   treatment, states, spacing, and restrained semantic color.
4. **Core screen rebuild:** implement Dashboard and Transactions first, then Budget and Reports.
   Keep working flows reachable during migration; use database migrations for any model change.
5. **Secondary screens:** reshape add/edit, Plans, and category management to match the tested
   concepts.
6. **Quality pass:** run task-based usability checks, accessibility checks, dark/light and large
   text review, and the full migration/build/test/lint gates before release.

## Source inventory

Primary external sources consulted:

1. [CFPB — Why financial well-being?](https://www.consumerfinance.gov/consumer-tools/financial-well-being/about/) — consumer-derived definition and limits of reducing well-being to a few financial numbers.
2. [Odit — API reference](https://odit.et/connect/api) — public transaction fields, per-provider/account context, and internal-transfer representation.
3. [Odit — Inside the YAML pattern engine](https://odit.et/engineering/inside-the-yaml-pattern-engine) — Ethiopian bank/wallet SMS variants, explicit exclusions, pattern review, and corpus health checks.
4. [Odit — Support](https://odit.et/support) — publicly listed supported banks and wallets in Ethiopia.
5. [Monzo — Spending, balance, and targets](https://monzo.com/help/budgeting-overdrafts-savings/trends-spending-and-balance-web) — an adjacent product's explicit separation of these financial questions.
6. [Nielsen Norman Group — 10 usability heuristics applied to complex applications](https://www.nngroup.com/articles/usability-heuristics-complex-applications/) — recognition, expert accelerators, and staged disclosure.
7. [Nielsen Norman Group — IA and navigation](https://www.nngroup.com/articles/ia-vs-navigation/) — content structure as distinct from navigation components.
8. [GOV.UK Brand Guidelines — Interactive data](https://brand.design-system.service.gov.uk/data/interactive-data/) — dashboard role, hierarchy, and risks of interactive visualizations.
9. [Department for Education — Charts](https://design.education.gov.uk/design-system/patterns/charts) — chart color, text alternatives, titles, and context.
10. [Android Developers — Make apps more accessible (Views)](https://developer.android.com/guide/topics/ui/accessibility/views/apps-views) — Android touch target and control-description guidance.
11. [Lukas & Howard — The Influence of Budgets on Consumer Spending](https://doi.org/10.1093/jcr/ucac024) — real-world and experimental evidence on budgets influencing spending, with explicit cross-market limits.

Research method: reviewed the current source layouts, Activities/ViewModels, requirements, product
brief, data model, UI design, and UX contract; searched official financial-well-being, Android,
data-visualization, and local fintech sources; read the cited primary pages. No user interviews or
prototype tests were conducted in this phase.
