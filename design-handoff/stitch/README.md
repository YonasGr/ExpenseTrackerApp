# Stitch brand kit (ExTrack)

The Google Stitch export, kept as the source for the logo, icons and illustrations.
Each folder has the rendered `screen.png` and, where exported, the `code.html` with the SVGs.
It is a brand kit: it contains no app screen layouts.

## Folders

| Folder | Contents |
|---|---|
| extrack_phase_1_emblem_concepts | Early emblem concepts |
| extrack_phase_2_3_logo_family_brand_system | Structural E, lockups, brand colours, type |
| extrack_phase_4_android_icons_splash_screens | Launcher layers, mask tests, splash |
| extrack_phase_5_illustrations_iconography | 10 illustrations, 16 icons |

## Where each asset lives (`app/src/main/res/drawable`)

| Stitch asset | File | Used for |
|---|---|---|
| Structural E | ic_extrack_mark, ic_extrack_mark_adaptive, ic_extrack_monochrome | Launcher, onboarding, auth |
| Dashboard, Transactions, Budgets, Analytics | ic_extrack_nav_* | Bottom bar |
| Search, Calendar, Filters, Categories, Accounts, Settings, Notifications, Savings, Recurring, Reports | ic_extrack_* | Headers, setup choices, profile rows |
| No transactions, No search results, No reports, No recurring | il_extrack_no_* | Empty states |
| Empty budget, Budget complete | il_extrack_empty_budget, il_extrack_budget_complete | Onboarding, setup |
| Savings milestone, Financial progress | il_extrack_savings_milestone, il_extrack_financial_progress | Goals, onboarding, setup |
| Success, Offline | il_extrack_success, il_extrack_offline | Review queue, onboarding |

## Colours

Brand: ink `#0B1220`, teal `#00796B`, mint `#00C896` (`brand_*` in `values/colors.xml`).
The launcher icon and splash use the ink background, so the teal E stays visible.
The app screens keep the green and lime palette and Manrope from `../DESIGN.md`.
The spending category icons are not part of this kit.

The painted sign-in header (`bg_auth_paint.xml`) is original artwork, not part of the kit.
