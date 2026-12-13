# DEVINE FON ROULETTE PRO — Source v7

Android-only European single-zero (0–36) roulette history and analysis app.

## Implemented in this source
- Premium dark dashboard with supplied gold D logo and centered app title.
- Always-visible on-screen digit keypad (0–9, backspace, clear input, ADD) with 0–36 validation; physical keyboard may also be used.
- European 0–36 pocket grid; tap a pocket to add immediately.
- Add, undo, clear input, and clear-history confirmation controls.
- Locally persisted spin history.
- Working bottom navigation: Dashboard, Analysis, Backtest, Data.
- Historical outcome analysis: top 3/5/10 numbers; red/black, odd/even, low/high, dozens, columns, zero; straight, split, street, corner, six-line; European wheel neighbours.
- CSV import through Android document picker. Accepts comma, semicolon, tab, or line-separated integer values 0–36. Shows a confirmation before replacing history; invalid tokens are ignored.
- CSV export through Android document picker, with spin index, number, and color columns.
- Chronological walk-forward top-five frequency baseline backtest: each test outcome is evaluated using only the preceding 20 spins.

## Explicit limitations
- Backtest is a simple descriptive baseline, not a validated betting edge or FON implementation. It reports hit rate, not guaranteed profit.
- Exact FON strategy rules have not been supplied in a formal specification, so FON signals are not fabricated.
- Live provider APIs and simulator feeds are not connected. Provider choices are labelled as not connected.
- Roulette spins are independent; historical frequency does not establish the next result.

## Build
Extract this project and run `gradle assembleDebug` from the project root using Java 17 and Android SDK platform/build tools 35. GitHub Actions build is still required to verify compilation and device behavior.


## v11 dashboard update
- Main dashboard now displays Top 5 straight-number candidates, all even-money outside categories, dozens, columns, zero, top inside split/street/corner/six-line combinations, and wheel neighbours.
- Candidate board refreshes whenever a new result is added.
- Keypad now has a user-controlled SHOW/HIDE toggle and starts collapsed to leave more room for the dashboard.
- Historical rankings are descriptive only; no guaranteed or validated next-spin edge is claimed.
- FON-specific signals remain inactive until exact FON rules are provided and tested.


## v12 build dependency repository fallback
Added repo1.maven.org as a Maven Central mirror fallback in pluginManagement and dependencyResolutionManagement. No app Kotlin/UI logic was changed.


## v13 compact dashboard update
- Dashboard signal command is prominent and bold: WAIT in red when fewer than 20 results are recorded; WEAK SIGNAL in orange once the descriptive history threshold is reached. These labels do not imply a predictive edge.
- STRONG SIGNAL — BET NOW is deliberately not emitted without a verified FON rule trigger.
- Compact single-dashboard sections show all standard outside categories, dozens, columns, top straight-number candidates, inside split/street/corner/six-line candidates, wheel neighbours and recent results.
- Number keypad is expanded by default and its digit buttons are 44dp high for easier touch entry.
- FON special-number rules remain pending verification from the original lesson videos. The available materialized MP4 copies currently fail media parsing (`moov atom not found` / invalid data), so no FON rule has been guessed or activated.
- Bankroll and settled multi-bet P&L are not represented as implemented in this v13 update; they require a separate verified ticket/settlement workflow before being presented as live totals.


## v15 FON working implementation notes

- Adds provisional runtime detection for all seven named FON pattern categories.
- Adds recent-history ranking for all standard outside bets (red/black, odd/even, low/high, dozens, columns).
- Dashboard inside bets are now straight-up number candidates only; split/street/corner/six-line suggestions are removed from the dashboard.
- The pattern rules are model-defined working interpretations because the original FON lesson rules were not available for verification. They are clearly labelled provisional in the app.
- Historical frequency and pattern detection are descriptive only and do not imply an edge on independent roulette spins.


## v16 implementation update
- FON group display preserves the number lists shown in the user's screenshot: Base 1 (1, 6, 10, 15, 29, 33); Base 2 (2, 7, 11, 16, 20, 25, 24, 29, 34); Base 3 (3, 8, 12, 18, 21, 26, 30, 35); Real Face 11 (11, 16, 24, 29); Base 12 (12, 21, 26, 17); Number 5 / Zero (5, 0, 10, 14); Bracket Example (5, 12, 22, 10).
- Dashboard now always lists all seven named pattern checks and marks each DETECTED or NOT DETECTED, with matching group names when applicable.
- Dashboard shows straight-up number candidate sets of 1, 3, 4, 5, and 6 individual numbers. No split, street, corner, or six-line bet shapes are recommended.
- Standard outside-bet categories remain available: red/black, odd/even, low/high, dozens, and columns.
- Pattern triggers remain provisional interpretations because the lesson videos' exact rules have not been independently extracted. Rankings and hit counts are descriptive, not predictive guarantees.
- No claim of successful Android compilation is made; run the repository's Android build workflow to verify.
\n\n## v17 update\n- Added a standard European roulette pocket-entry board (0–36) with green zero, correct red pockets, and black pockets.\n- Board is collapsible using the existing SHOW/HIDE control.\n- Tapping a pocket records the spin immediately; Undo remains available.\n\n\n## v18 large touch keypad\n- Reworked the number board to six columns with 54dp-high touch targets and larger number labels.\n- Zero remains a full-width green button; red and black pocket colours are retained.\n- Existing SHOW/HIDE collapse control is retained.\n\n\n## v19 recent input display\n- Added a LAST 10 INPUT NUMBERS strip above the roulette keypad.\n- Displays most recent spin first, using correct green/red/black pocket colours.\n- Updates automatically when a number is entered, and responds to Undo, clear-history and imported history.\n