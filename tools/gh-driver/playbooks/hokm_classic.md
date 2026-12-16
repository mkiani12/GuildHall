# Hokm

## Mode/defaults

- Pass-and-Play, fixed 4 players in two partnerships (default seats: Guild Player human + Darius, Parisa, Kaveh `MEDIUM` bots).
- Defaults: target score 7 (choices 3/5/7), classic four trump suits only (Saras/Naras no-trump modes off), Baam push allowed, `MEDIUM` bot difficulty.

## Entry screen/handoff point

- Home card is offscreen on the default home layout, so the route scrolls to `game_card_hokm_classic` first → launcher `game_launcher_hokm_classic` → `mode_pass_and_play_card` → lobby `hokm_pass_lobby_screen` → CTA `hokm_pass_start_btn`.
- Match entry handoff screen `match_entry_hokm_classic` is the match workspace opening at Hand 1 Hakem selection/ace draw.

## Key testTags

- Lobby root: `hokm_pass_lobby_screen`
- Lobby CTA: `hokm_pass_start_btn`
- Match screen: `hokm_match_workspace`, `hokm_royal_carpet_backdrop` (also `hokm_round_table_stage`, `hokm_center_trick_arena`, `hokm_score_ribbon`)

## Game phases/mechanics summary

- Phases: `HAKEM_SELECTION` → `TRUMP_SELECTION` (Hakem views 5 cards and calls the trump suit, or no-trump variants when enabled) → `PLAYING` (13 tricks) → `BAAM_DECISION` → `HAND_SUMMARY` → `MATCH_OVER`.
- Players must follow the led suit when able; trumps beat non-trumps, with the highest card taking the trick. The Hakem's team tries to win 7 of 13 tricks.
- Hand outcomes include Kot (7–0), Hakem Koti, and Baam / Par Baam; winners score toward the target and the next Hakem is selected for the following hand.

## Handoff reason

`match_entry` — router reports `handoff:match_entry_hokm_classic` once the match workspace snapshot is identified.
