# Dead of Winter

## Mode/defaults

- Pass-and-Play, 2–5 players (default 3: one human Survivor plus two `MEDIUM` bots, Winter Bot and Quiet Bot).
- Defaults: Betrayal variant (possible betrayer, betrayal guaranteed), base + Long Night + Warring Colonies content enabled, all modules listed (Raxxon, Improvements, Bandits, Random Items), Crossroads on, mature content off, action focus on. Scenario is chosen by default/random if unset.

## Entry screen/handoff point

- Home card: `game_card_dead_of_winter` → launcher `game_launcher_dead_of_winter` → `mode_pass_and_play_card` → lobby `dow_pnp_lobby` → CTA `dow_pnp_start_btn`.
- Match entry handoff screen `match_entry_dead_of_winter` is the landscape match workspace with the colony map and round HUD.

## Key testTags

- Lobby root: `dow_pnp_lobby`
- Lobby CTA: `dow_pnp_start_btn`
- Match screen: `dow_match_workspace`, `dow_landscape_top_hud` (also `dow_snowbound_town_map`, `dow_hud_morale_meter`, `dow_hud_crisis_chip`)

## Game phases/mechanics summary

- Phases: `PLAYER_TURNS` (each survivor uses action dice to move, attack zombies, search locations, build barricades, or clean waste; exposure may wound/bite) → `COLONY_PHASE` (crisis resolution, food upkeep, morale changes, zombie spawning) → `GAME_OVER`.
- Players share a colony with morale, food, waste, and an active crisis; each has survivors, items, and a secret objective, and one player may be a betrayer.
- Morale collapse, colony objective completion/failure, or exhausting the scenario's round limit ends the match.

## Handoff reason

`match_entry` — router reports `handoff:match_entry_dead_of_winter` once the match workspace snapshot is identified.
