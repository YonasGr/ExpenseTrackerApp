# 13 — Signed-in product and screen structure

**Status:** Product direction for the signed-in experience
**Scope:** Dashboard, Transactions, Budget, Reports, transaction entry, Plans, and categories
**Replaces:** The earlier screen rules in `docs/05-ui-design.md` and the conflicting hero/pace rules in this file's previous version.

This document turns the product audit in `docs/12-product-ux-redesign.md` into the working
screen contract. The four existing bottom destinations stay in place. The redesign changes what
each destination is for, the order in which information appears, and how screens connect.

## Product model

ExTrack is a personal record of money a person entered and supported SMS messages the app
recognized. It is not connected to a complete set of bank or wallet accounts and cannot know all
cash activity. Use **recorded** for totals and comparisons. Do not label income minus expense as a
current balance, available money, or safe-to-spend amount.

Keep these concepts distinct throughout the app:

| Concept | Meaning | Where it belongs |
|---|---|---|
| Recorded activity | Dated income and expense entries in the selected period | Dashboard, Transactions, Reports |
| Category limit | A user's planned cap for one expense category and period | Budget |
| Scheduled entry | A recurring rule expected on a future date; not yet posted activity | Plans |
| Savings goal | Progress toward a target; not an expense or account balance | Plans |
| Net recorded | Recorded income minus recorded expenses for the selected period | Dashboard and Reports, secondary to expenses |

Do not combine these into one “financial health” score. Do not imply that category limits cover
all spending or that a planned item has already happened.

## Navigation and screen jobs

The existing tabs keep their destinations and ordering. Each screen answers one question:

| Destination | User question | Primary content |
|---|---|---|
| Home | How is this month going? | Recorded expenses, supporting totals, budget glance, latest activity |
| Activity | What happened? | Searchable chronological transaction ledger |
| Budget | How are my category limits doing? | Attention-ordered limited categories and visible uncapped spending |
| Reports | What changed, and where did spending go? | Plain-language comparison, category breakdown, one time trend |
| Plans (secondary) | What is scheduled, and what am I saving toward? | Separate recurring entries and goals |
| Categories (utility) | How are records organized? | Category list and management actions |

Home links to Activity, Budget, and Plans. Budget links to category management and the relevant
transactions. A report category opens its matching transaction list. Do not add a new tab to expose
secondary management.

## Screen contracts

### Home

Order content by the questions a person can answer quickly:

1. **Period:** compact month selector with a clear month and year.
2. **Headline:** “Expenses recorded” and the period total. For the current month, say “so far” in
   supporting copy where needed.
3. **Context:** income recorded and net recorded as smaller, explicitly labelled facts. A net
   value is not a cash balance.
4. **Comparison:** at most one short, like-for-like sentence against the same elapsed days in the
   prior month. Hide it when the data cannot support a useful comparison.
5. **Budget glance:** one concise aggregate for categories with limits, including its scope and a
   link to Budget. Do not present the limit sum as a general spending allowance.
6. **Latest activity:** up to three real entries from the selected period, then “All transactions.”
7. **Add entry:** one primary action. Goals and recurring items are a quiet Plans link, not a
   mixed dashboard feed.

When there are no entries, explain that the total reflects recorded activity and offer an add
action. An empty month does not mean the user has no money or no spending.

### Activity

The ledger is the main visual region. Keep the first view focused on period, a small All/Expense/
Income choice, and entries. Search is available from a visible action; category, source, and other
less-used filters can be grouped behind one filter action. Show active filters in plain language
with a clear reset. Rows put the payee or note first, category and date/source second, and signed
amount at the end. A row opens edit/detail. Keep source information separate from editable notes.

Use day grouping when it helps scan the selected period. Daily subtotals are secondary and should
not visually compete with entry amounts. Distinguish an empty period from filters that match no
entries. Preserve confirmation and undo safety for deletion.

### Budget

The headline is **spending in budgeted categories compared with the combined limits for those
categories**. The remaining/over figure uses the same scope. State that scope in visible text.

Order limited categories by attention: over limit, ahead of calendar pace, fully used, then within
limit. Keep tied rows in a stable order. Each row shows category, spent, limit, and remaining or
over amount. A thin bar is optional support; labels and values must communicate status without
color. Do not make every row a separate large card.

Show categories without limits in a separate “No limit set” section with their actual recorded
spending. If no limits exist, explain that the screen is showing tracked spending and offer one
clear “Set a limit” action. Keep category management and copying prior limits in secondary actions
near the end of the page. Initially show at most five limited categories and four categories with
no limit; give each section its own show-more control.

### Reports

Lead with one written finding that names the period, metric, and comparison basis. For example:
“Recorded expenses are ETB 420 higher than last month through the 22nd.” Hide or qualify the
finding when the comparison is not meaningful.

Show income, expenses, and net recorded as compact facts. Then show a ranked expense-category
breakdown with amount and share. A category row opens the matching entries. Use no more than one
secondary time trend in the initial report view. Each chart needs a title, units, period, readable
text equivalent, and values that can be understood without color or interaction. Keep CSV export
in a secondary action.

### Add or edit entry

The first view contains only direction, amount, category, date, and Save. Focus amount for quick
entry. Keep note and repeat controls under a clearly named “More details” section. Make category
selection a readable, searchable list with recent/frequent choices first; an icon grid is not the
default browsing surface. Editing an imported record preserves and displays its source while
allowing category and note corrections.

### Plans

Use two distinct sections: scheduled recurring entries and savings goals. Label recurring records
as scheduled until a transaction is posted. Explain that goal progress and scheduled amounts are
not included in recorded income/expense totals. Give each section its own action and empty state.

### Categories

Use a plain list with category name, type, and usage where available. Put rename, move, and delete
in a labelled row action. Category icons may be selected while editing, but visual variety is not
the primary way users identify or browse categories.

## Shared visual and interaction rules

- Use the neutral theme as the default surface. Teal identifies the primary action/current
  selection; green and red are reserved for income direction and an actual over-limit state.
- Use wording, signs, alignment, and typography as the primary information system. Color is
  supplementary.
- Create hierarchy with type, spacing, and alignment. Use a container only when it expresses a
  meaningful relationship or state; avoid wrapping each metric and row in a decorated card.
- Use tabular numerals for money and align amounts consistently.
- Keep labels short and specific. Say “spent,” “limit,” “remaining,” “scheduled,” and “recorded”
  where those words explain what a value means.
- Include loading, empty, error, and partial-data states in the screen design. Keep touch targets
  at least 48dp and provide accessible descriptions and text alternatives for charts.
- Motion may clarify a state change but should not delay reading or entry. Respect reduced-motion
  settings.
- Keep Java and XML. Put user-visible text in string resources and provide the supported
  translations.

## Data and copy constraints

The database does not model accounts or opening balances. SMS-derived `balanceAfter` is not stored
as an account balance. Transfers can currently appear as an expense and an income, and manual
entries can overlap imported activity. Therefore:

- Do not claim complete spending history or available account cash.
- Do not describe net recorded as a bank balance.
- Do not count goals or scheduled rules as completed activity.
- Keep transfer/source semantics explicit if they are shown.
- Any future data model correction must use a Room migration and migration coverage; never use a
  destructive fallback.

## Implementation sequence

1. Apply the terminology and screen hierarchy above to Home and Activity.
2. Align Budget and Reports so both explain their scope and link to underlying records.
3. Reduce entry-form choices to the common path and group optional details.
4. Make Plans and category management match the same vocabulary and row hierarchy.
5. Review light/dark themes, large text, TalkBack order, touch target size, and all screen states.

The research basis, product audit, and proposed user-validation tasks are in
`docs/12-product-ux-redesign.md`. That document correctly marks its research as a product lens and
its assumptions as unvalidated; this implementation contract does not turn those assumptions into
user-research findings.
