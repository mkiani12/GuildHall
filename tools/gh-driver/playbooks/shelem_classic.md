# Shelem

## Mode/defaults

- Pass-and-Play, 3–5 seats (default 4 players in two partnerships).
- Defaults: Jokers deck variant, target score 1200, bid step 5, minimum opening bid 100 (4-player joker minimum 120), Double Negative on, Freeze off, score-spread win off, 5-player partner rule on. Bot difficulty `MEDIUM`.

## Entry screen/handoff point

- Home card is offscreen on the default home layout, so the route scrolls to `game_card_shelem_classic` first → launcher `game_launcher_shelem_classic` → `mode_pass_and_play_card` → lobby `shelem_pass_lobby_screen` → CTA `shelem_pass_start_btn`.
- Match entry handoff screen `match_entry_shelem_classic` is the match workspace opening at Hand 1 Bidding.

## Key testTags

- Lobby root: `shelem_pass_lobby_screen`
- Lobby CTA: `shelem_pass_start_btn`
- Match screen: `shelem_match_workspace`, `shelem_royal_carpet_backdrop` (also `shelem_round_table_stage`, `shelem_floating_action_dock`, `shelem_contract_risk_ribbon`)

## Game phases/mechanics summary

- Phases: `BIDDING` → `PARTNER_SELECTION` / `PARTNER_RESPONSE` (3P/5P partner rules) → `WIDOW_DISCARD` → `SOLO_TRUMP` (when applicable) → `PLAYING` → `HAND_SCORING` → `MATCH_OVER`.
- Players auction a contract worth points; the declarer takes the widow, buries cards (the buried widow counts as a phantom trick), declares trump/solo, and plays trick-taking hands with jokers (and the Barcode in the 55-card 5-player deck).
- The declaring side must reach the contract; failure and Double Negative penalties score for defenders. First side to the target score wins.

## Handoff reason

`match_entry` — router reports `handoff:match_entry_shelem_classic` once the match workspace snapshot is identified.
