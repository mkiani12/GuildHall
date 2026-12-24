# Dead of Winter — Master Improvement Checklist

> Persistent working checklist. Tick items as they are implemented and verified.

## Debug mode, logging & simulation (in progress)
- [x] Debug mode available in dev builds with in-app panel (Logs / State / Scenarios / Systems tabs)
- [x] Per-subsystem logging toggles (engine, actions, abilities, items, crisis, crossroads, bot, dice, UI, story, exposure, scenario, nav, perf)
- [x] State visualizer covering every part of the system
- [x] Scenario fixtures for win/loss, main objective success/fail, secret success/fail/missing, betrayer win, collapse, starvation
- [x] Scenario fixtures and exhaustive tests for every survivor ability (including edge cases)
- [x] Scenario fixtures and exhaustive tests for every item/equipment
- [x] Scenario fixtures and exhaustive tests for every crisis (prevent + fail)
- [x] Scenario fixtures/tests for every crossroads option
- [x] Scenario fixtures/tests for every secret objective (success + fail)
- [x] Zombie attack success/failure and all exposure outcomes (blank/wound/frostbite/bitten)
- [x] Bite spread choice paths (KILL and ROLL)
- [x] Multiple full bot-driven games from start to finish, iterate on bugs found
- [x] Run scenarios on emulator, capture logs/screenshots, iterate on UI/UX glitches
- [x] Final full test suite green (2026-12-17 DoW sweep snapshot; see `docs/DEEPSEEK_REVIEW_RESPONSE.md` for ongoing cross-game verification)

## User-reported issues (batch 2)
- [x] Search-extra ability (e.g. look at one extra card at Grocery Store and keep an extra card) must clearly show what happened when triggered/used; no confusing silent "ability happened" action
- [x] Story mode must not open as a whole new page/dialog; show it overlaid on the map at the top-left
- [x] Circular survivor/zombie avatars must never leak out of the circular location border when there are too many cards/survivors
- [x] Colony: put all 6 doors on one side and all survivors on another side; make Colony larger
- [x] Map layout/space problems: improve placement/order; current zoom level is fine/satisfying
- [x] Location search-deck/card stack positions must be fixed (currently some right, some top center) and never extend outside the node border
- [x] Remove "Possible Betrayer" variant (duplicate of guaranteed-betrayer table rule)
- [x] Starting a game: active Crisis shown text is truncated ("begin round 1" end cut off) — fix truncation
- [x] Item card art: AI-generate distinct images for medicine and weapon card types (Sniper, Medicine, Adrenaline, Kolt/etc.); find every type and batch-generate

## User-reported issues (batch 3)
- [x] Rename "View Ability" button to "Info" (it shows the whole character, not only ability); remove redundancy with Use Ability
- [ ] Audit every single survivor ability against the Dead of Winter rulebook, verify/fix logic and edge cases, and cover with tests
- [ ] Audit every item/equipment card and attached effect against the Dead of Winter rulebook, verify/fix logic and edge cases, and cover with tests

## User-reported issues (batch 4)
- [x] Hand section: clicking every item card opens its AI-generated card photo/info
- [x] AI-generate distinct card artwork for every weapon and medicine card type (e.g. Sniper, Medicine, Adrenaline, Kolt); find every type and batch-generate images
- [x] Attack flow: attack popup first, then (if not using items) a 1-second d12 roll animation showing faces with frost/bleed/bite probabilities (standard d12: 6 blank, 3 bleed, 2 frost, 1 bite), then the flow/outcome resolves; must be visible for player and bot actions
- [ ] Use rulebook PDF https://media.plaidhatgames.com/old_images/games/dead-of-winter/rules.pdf to audit all weapons/items/cards (e.g. Baseball Bat should skip attack die roll, not +1) and abilities; fix implementations and tests
- [x] Make Panic (and Rest if applicable) an optional variant — original game did not have the panic module

## User-reported issues (batch 5)
- [x] Ability/item resource selection: when an ability needs an item (e.g. Chemist/Edward White needs a Medicine card, and hand may contain Adrenaline + Medicine), never auto-pick; prompt the player to choose which card from hand to use
- [x] Card request flow: make it clear what happened and whether a card was received; per rulebook the given card must be revealed and played immediately, and cannot be added to crisis; verify bot/human responses and UI feedback
- [x] Character Info sheet: make the survivor avatar much bigger
- [x] Show the main story as an icon/chip in the top HUD bar alongside Crisis/Food/Waste (opens the story overlay)
- [x] Bots must not initiate/hold an exile vote against the player at the beginning of a fresh game; audit bot suspicion/exile reasoning
- [x] Show the local player's secret mission in the top HUD bar alongside the public main objective (with a readable overlay)
- [x] Outer locations: show circular survivor capacity slots like zombie sockets (occupied survivor tokens + empty placeholders) and show hazard placeholder icons in empty zombie slots
- [x] Story popup box: clearly show which player is playing, not just the survivor name
- [x] Fix scrolling systematically across Colony and all DOW scrollable popups (must reach the end, never truncated)
- [x] Improve loyal bot coordination/priorities so morale does not collapse rapidly (food, waste, crisis, defense coordination allowed)
- [x] Improve betrayer bot: stay hidden and help early, avoid exile, sabotage near end / dire situations
- [x] Improve exiled bot strategy: maximize its exile reward based on remaining time

## Notes from verification pass
- Emulator (`emulator-5554`, 800x480 landscape): debug panel STATE/LOGS/SCENARIOS tabs, dense map board, attack-exposure BITE flow, colony win/collapse endings, and bot autoplay flow were launched and inspected.
- Ability audit fixes verified by tests: search-extra once-per-round + visible callout/story, HEAL_WOUND cross-player targeting, special KILL_ZOMBIES rules (Bev/Maria/Rosa/Enforcer/Lily/Rich/Kevin/Anita/Daniel), Scott Wheeler exchange, Loretta Clay 4+ cost, Bernadette/Brian die increase, Edward/Cole/Ruckus card abilities, Atticus bullets, Eric Parker safe moves. Remaining narrative `FLAVOR` expansion abilities are still simplified/descriptive.
- Request cards resolve immediately per rulebook (equip attaches / playable resolves + waste), with explicit dialog notice and action story.
- Panic and Rest are opt-in variants and their UI is hidden/disabled when not enabled; defaults are off.
- Full DOW unit suite green after the final rulebook/UI/debug changes. Added deterministic regression coverage for exact map hit-testing, sequential search/noise flow, Talia crisis peek and search attribution, and the zero-height overlay collapse bug.

## Emulator stability
- Stable AVD launch on this host: `env -u DISPLAY -u WAYLAND_DISPLAY /data/android-sdk/sdk/emulator/emulator -avd dow480 -no-window -no-audio -no-boot-anim -gpu swangle -accel on -no-snapshot -memory 2048` (run as a persistent background task). The previous swiftshader_indirect run segfaulted after startup/rotation; swangle + unset display stays alive across tool calls.
- Verified on this emulator with the latest APK: dense map with zombie at Police Station focuses medallion on center tap, compact full-width victory overlay with scrollable player cards, and full bot autoplay ending flow.

## Latest phone-log bug sweep (2026-12-17)
- Captured phone logcat to `/tmp/phone_logs/logcat_all.txt`; confirmed old APK re-ran searches repeatedly with the same survivor/die and attributed resolve-search story to Thomas Heart instead of Talia Jones.
- Search flow corrected: one die per search reveals 1 card (plus any pre-selected extra noise tokens from `DowBoardFloatingControls` capped by location noise slots and deck size); during the pending reveal the player may Keep or Make Noise (1 noise token = 1 extra card, max 3 noise at the location); second search requires another die. Removed old free-repeat UI. Covered by rewritten `DowRepeatedSearchTest` plus `ReviewAuditRegressionTest`.
- Talia Jones ability now displays a private "Crisis Deck Peek" popup with the actual top crisis cards (plus engine log); search-resolve story uses the pending-search survivor (Talia, not Thomas).
- Thomas Heart corrected from duplicated Talia crisis-peek text to his colony defense ability: "(5+) Once per round you may kill 2 zombies at the colony. Do not roll for exposure."
- Story and Secret HUD popups are centered floating cards with no background/dim; overlays moved out of main Column so the map never collapses behind them.
- Action story popup is compact top-left floating card with no full-screen backdrop and no longer pauses presentation/bot flow.
- Colony node uses a rotated vertical Colony title, freeing the header so the blue In-Care box and Food/Waste counters fit without truncation.
- Zombie and survivor rows shifted upward inside outer location circles to prevent clipping at the bottom arc.
- Hand card sheet artwork now shows the full 4:3 generated image (300x225dp, ContentScale.Fit) with no crop/stretch, and the action details scroll below.
- Noise Die rolls no longer trigger the exposure d12 overlay or exposure story summary.
- Emulator final sweep recorded at `/tmp/dow_sweep_final.mp4` (screenshots `/tmp/final_*.png`) covering Talia ability, search keep/make-noise, dense board/Colony, centered Story/Secret, hand card art/actions, and full bot autoplay ending.
