# Haft Khabis

## Mode/defaults

- Pass-and-Play, 2–5 players (default 4: Guild Player human + three `MEDIUM` bots).
- Defaults: Single Round match mode (alternatives: Points 100 or Points 200), `MEDIUM` bot difficulty, 7-card starting hands with a shared draw stock.

## Entry screen/handoff point

- Home card is offscreen on the default home layout, so the route scrolls to `game_card_haft_khabis` first → launcher `game_launcher_haft_khabis` → `mode_pass_and_play_card` → lobby `haft_khabis_pass_lobby_screen` → CTA `haft_khabis_pass_start_btn`.
- Match entry handoff screen `match_entry_haft_khabis` is the match workspace opening at Round 1 Playing.

## Key testTags

- Lobby root: `haft_khabis_pass_lobby_screen`
- Lobby CTA: `haft_khabis_pass_start_btn`
- Match screen: `haft_khabis_match_workspace`, `haft_khabis_royal_carpet_backdrop` (also `haft_khabis_round_table_stage`, `haft_khabis_draw_stock_pile`, `haft_khabis_discard_pile`)

## Game phases/mechanics summary

- Phases: `PLAYING` → optional `CHOOSE_SUIT` / `CHOOSE_TARGET` (from Jack suit change or Two targeting) → `ROUND_SUMMARY` → `MATCH_OVER`.
- Players discard matching suit/rank, draw from the stock when needed, and trigger special card effects: 7 stacks (+2 penalty draws), 2 targets a player, 8 gives a bonus play, 10 reverses direction, Ace skips, Jack changes the active suit; the active suit and direction evolve during the round.
- The Tak Kart rule rewards declaring on one card and can penalize or catch a vulnerable player. Lowest cumulative penalty points wins (ties broken by rounds won); Single Round ends after one round, points modes play to 100 or 200.

## Handoff reason

`match_entry` — router reports `handoff:match_entry_haft_khabis` once the match workspace snapshot is identified.
