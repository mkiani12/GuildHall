# Hearts

## Mode/defaults

- Pass-and-Play, Classic Hearts default with 2–5 players (default 4: Guild Player human + Soraya, Cyrus, Leila `MEDIUM` bots).
- Defaults: Classic variant, target score 100 (choices 50/75/100), Jack of Diamonds bonus off, Queen breaks Hearts off, `MEDIUM` bot difficulty.
- Cancelling Hearts variant is available in the lobby (4–10 players, default target 150, 26 hearts and two queens).

## Entry screen/handoff point

- Home card is offscreen on the default home layout, so the route scrolls to `game_card_hearts_classic` first → launcher `game_launcher_hearts_classic` → `mode_pass_and_play_card` → lobby `hearts_pass_lobby_screen` → CTA `hearts_pass_start_btn`.
- Match entry handoff screen `match_entry_hearts_classic` is the match workspace opening at Hand 1 Passing.

## Key testTags

- Lobby root: `hearts_pass_lobby_screen`
- Lobby CTA: `hearts_pass_start_btn`
- Match screen: `hearts_match_workspace`, `hearts_royal_carpet_backdrop` (also `hearts_round_table_stage`, `hearts_pass_dock`, `hearts_score_ribbon`)

## Game phases/mechanics summary

- Phases: `PASSING` (select and pass cards by the hand's rotation: Right, Left, Across, Hold; 3 cards in 4-player Classic) → `PLAYING` (13 tricks per hand) → `MOON_DECISION` (when one player takes all penalty points) → `HAND_SUMMARY` → `MATCH_OVER`.
- Follow suit when possible; the first trick cannot contain hearts or the Queen of Spades unless forced. Hearts break after the first heart is discarded, and the Queen of Spades is 13 penalty points (hearts 1 each).
- Lowest cumulative score wins at the target; shooting the moon lets the shooter add 26 to rivals or subtract 26 from themselves.
- Cancelling Hearts changes the deck/scoring (two queens, more hearts) and cancels penalty tricks where applicable.

## Handoff reason

`match_entry` — router reports `handoff:match_entry_hearts_classic` once the match workspace snapshot is identified.
