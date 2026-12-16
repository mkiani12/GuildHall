# Chinatown 1965

## Mode/defaults

- Pass-and-Play local table, 3–5 seats (default 3: Mei Lin, Raymond, David).
- Bot seats can be toggled per seat (seats 2+), default bot difficulty `MEDIUM`.
- Preparation stage is off by default ("Instant Year 1"). Starting cash is $50k; a match lasts 6 years.

## Entry screen/handoff point

- Home card: `game_card_chinatown_1965` → launcher `game_launcher_chinatown_1965` → `mode_pass_and_play_card` → lobby `chinatown_pnp_lobby` → CTA `start_pass_and_play_button`.
- Match entry handoff screen `match_entry_chinatown_1965` is the landscape match workspace (opens on Year 1 Lot Selection with a privacy curtain).

## Key testTags

- Lobby root: `chinatown_pnp_lobby`
- Lobby CTA: `start_pass_and_play_button`
- Match screen: `chinatown_landscape_top_hud`, `chinatown_board_canvas` (also `chinatown_landscape_command_dock`, `reveal_privacy_curtain_button`, `confirm_keep_lots_button`)

## Game phases/mechanics summary

- Each year runs `DEAL_LOTS` (keep dealt plots), `DRAW_SHOPS` (draw business tiles), `TRADE` (negotiate cash, lots, and shop tiles), `BUILD` (place shops on vacant plots), then `INCOME` (year-end payouts for completed business chains); `GAME_OVER` after year 6.
- Players own building plots on the 1965 Chinatown map, collect/shop business tiles of four size classes, trade with rivals, and build chains of matching businesses for income.
- Round quotas shrink with player count and later years; the player with the greatest fortune after year 6 wins.

## Handoff reason

`match_entry` — router reports `handoff:match_entry_chinatown_1965` once the match workspace snapshot is identified.
