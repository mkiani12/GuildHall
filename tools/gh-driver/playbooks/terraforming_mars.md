# Terraforming Mars

## Mode/defaults

- Pass-and-Play (2–5 players, default 3: Mission Director human + two `MEDIUM` bots, Ares Dynamics and Helios Corp); a separate 14-generation Solo mode (12 generations with Prelude) exists in the same lobby.
- Defaults: Corporate Era on, Draft on, Prelude off, bonus expansions off, preparation stage off. 61-hex Tharsis map, 12 corporations, 208 cards with Corporate Era.

## Entry screen/handoff point

- Home card: `game_card_terraforming_mars` → launcher `game_launcher_terraforming_mars` → `mode_pass_and_play_card` → lobby `mars_pass_play_setup` → CTA `mars_launch_mission_btn`.
- Match entry handoff screen `match_entry_terraforming_mars` is the match workspace with the corporation-selection overlay open.

## Key testTags

- Lobby root: `mars_pass_play_setup`
- Lobby CTA: `mars_launch_mission_btn`
- Match screen: `mars_match_workspace`, `mars_telemetry_hud` (also `mars_corp_select_overlay`, `mars_confirm_corp_btn`, `mars_turn_phase_tracker`)

## Game phases/mechanics summary

- Phases: `MARS_CORP_SELECT` (choose corporation and starting projects) → optional `MARS_PRELUDE` → `MARS_RESEARCH_DRAFT` → `MARS_RESEARCH_BUY` → `MARS_ACTION` → `MARS_PRODUCTION` → `MARS_FINAL_GREENERY` → `MARS_GAME_OVER`.
- Players run corporations on Mars, spending M€ to play project cards, place ocean/greenery/city tiles, raise temperature (−30°C to +8°C), oxygen (0–14%), and oceans (0–9), and advance production tracks.
- Terraforming triggers generation end; milestones and funded awards add victory points. Game ends when temperature, oxygen, and oceans are complete (or solo target/generation limit is reached).

## Handoff reason

`match_entry` — router reports `handoff:match_entry_terraforming_mars` once the match workspace snapshot is identified.
