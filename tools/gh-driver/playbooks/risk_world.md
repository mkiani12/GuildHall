# Risk: Global Conquest

## Mode/defaults

- Pass-and-Play, 2–6 players (default 3: one human Commander plus two `MEDIUM` bots, General Vance and Marshal Aria).
- Defaults: World Domination victory (Classic), `AUTO_DEAL` setup, unlimited troop supply, preparation stage off.
- Setup styles: Classic `AUTO_DEAL` (default), Classic `MANUAL_DRAFT` (players claim territories manually), and Revised Edition (2008) `REVISED_COMMAND_ROOM` automatic deal with capitals and objectives (also supports official 3–5 player static setup).
- Victory modes: Classic World Domination, Classic Secret Missions, and Revised Command Room (2008).

## Entry screen/handoff point

- Home card: `game_card_risk_world` → launcher `game_launcher_risk_world` → `mode_pass_and_play_card` → lobby `risk_pnp_lobby` → CTA `risk_start_pnp_match_btn`.
- Match entry handoff screen `match_entry_risk_world` is the landscape match workspace opening in Turn 1 Reinforce.

## Key testTags

- Lobby root: `risk_pnp_lobby`
- Lobby CTA: `risk_start_pnp_match_btn`
- Match screen: `risk_match_workspace`, `risk_top_war_hud` (also `risk_world_map_canvas`, `risk_phase_stepper`, `risk_bottom_command_dock`)

## Game phases/mechanics summary

- Setup phases: `SETUP_CLAIM` / `SETUP_REINFORCE` (Classic draft or auto-deal), and `SETUP_CAPITALS` (Revised). Main phases: `REINFORCE` → `ATTACK` → `OCCUPY` → `FORTIFY`, with Revised-only `STARTING_MANEUVER` and `PLACE_AIRFIELD`, then `GAME_OVER`.
- Classic uses 42 territories across 6 continents, escalating war-card set bonuses, and either world domination or secret mission objectives.
- Revised Edition (2008) uses star cards, cities/capitals, hidden objectives/rewards, and the Command Room victory condition.
- Turn flow is: reinforce armies (territory count + continent bonuses), resolve attacks/occupation, then fortify one move.

## Handoff reason

`match_entry` — router reports `handoff:match_entry_risk_world` once the match workspace snapshot is identified.
