# Dead of Winter — Survivor Ability Audit Report

Date: 2026-12-21
Audit test suite: `app/src/test/java/com/example/games/deadofwinter/DowSurvivorAbilityAuditTest.kt`
Engine / UI touched: `DowEngine.kt`, `DowSurvivors.kt`, `DowModels.kt`, `DowSessionViewModel.kt`, `DowActionFeedback.kt`, `DowCrossroadsEngine.kt`, `DowBotAi.kt`, `DowMatchWorkspaceScreen.kt`, ability dialogs, debug scenarios and tests.

## Verification

- `./gradlew :app:testDebugUnitTest --tests "com.example.ContributingGuideComplianceTest"` — PASS (historical 2026-12-21 snapshot)
- `./gradlew :app:testDebugUnitTest` — PASS (historical 2026-12-21 snapshot; `DowSurvivorAbilityAuditTest.kt` has since grown to 68 `@Test` cases alongside `ReviewAuditRegressionTest.kt`)
- `./gradlew :app:assembleDebug` — PASS (historical 2026-12-21 snapshot)
- Phone deploy script — no device attached (`EXIT:2`), so the dev APK was not installed on a phone.

## Key fixes & current scope note

> **Scope clarification (reconciled in 2026-12-24 audit):** All 74 survivors are wired with unit tests in `DowSurvivorAbilityAuditTest.kt` and `ReviewAuditRegressionTest.kt` (including Ruckus Burley's active Junk-discard attack, Atticus's entry hook on setup/recruit/replacement, Sparky-before-KD-James bite precedence, and Forest Plum's last-survivor gear/replacement cleanup). Several interactive choice abilities (e.g., extra-card keep selection on search specialists, explicit opponent-card/survivor pickers for some Long Night abilities, and narrative `FLAVOR` hooks) use streamlined automatic/fallback resolution in the current mobile UI and remain tracked as incremental follow-ups rather than full tabletop modal parity.

- Optional search specialists (Alexis, Andrew, Arthur, Blue, Carla, Janet, Jenny, David) no longer trigger automatically on the first search. A confirmation dialog lets the player use the bonus now or save it for a later search in the same round. David's non-once-per-round passive remains available on every search.
- Sophie Robinson now peeks at the top card of a chosen location deck, leaves the card on top, adds a private log, and the result is displayed in the action story popup.
- Rich Sommer now applies the failed-roll self-wound.
- Rosa Rodriguez can kill a bandit when no zombie is present; Kevin Jackson can target any location; Lily Mae's explosive traps now consume an entering zombie; Gia/Olivia/Cole/Derek/Father heal targeting and token types were corrected.
- Fernanda Suarez spends exactly 2 action dice once per game and survives round resets.
- Fatima banish-to-move, Rodney extra move/food upkeep/apprehend, Huang Fen fuel-only move and search aura, Honiahaka double vote, Kodiak/Rocco colony modifiers, Rohan reroll/despair immunity, Kumar morale prevention, Nadia die upgrade, KD James bite reroll, Giggles noise, John Price passive copying, Felicia Crossroads identity, Oscar/George card returns, and Meryl/Talia crisis abilities were implemented and tested.
- The ability action story popup now shows the specific ability result (including Sophie's seen card, Rich's roll, Meryl/Talia intel and other ability logs).

## Per-survivor baseline coverage (74 survivors — see scope clarification above)

| # | Survivor | Ability verified | Scenarios and edge cases tested |
|---|---|---|---|
| 1 | Alexis Grey | Library search +1 optional, once/round | Decline first search → 1 card, no consumption; use second search → 2 cards; third use → 1 card; wrong location no offer |
| 2 | Alfonso Ortega | Spend 2 food, search deck for weapon, equip at colony | Weapon found from chosen deck and equipped; food deducted; weapon removed from deck; 1 food rejected; no weapon found spends food and logs |
| 3 | Andrew Evans | Grocery search +1 optional, once/round | Same no-bonus/use-later/once-per-round matrix; wrong location no bonus |
| 4 | Anita Wallace | Kill 1 zombie without exposure OR wound a shared survivor | Zombie kill no exposure; targeted survivor takes 1 wound; once/round |
| 5 | Annaleigh Chan | Randomly inspect 1 card from each other hand | Private log with one card per other hand; hands unchanged; repeat rejected |
| 6 | Arthur Thurston | School search +1 optional, once/round | Same optional search matrix; wrong location |
| 7 | Ashley Ross | Free barricade once/round | Colony barricade added; no die spent; second use rejected |
| 8 | Atticus Sanders | On entering play add 3 bullets | Recruited via Refugee card; Atticus enters play; bullet supply +3 |
| 9 | Bernadette Wilson | Leader: +1 to up to 2 unused dice | Two dice increased, no die spent; non-leader rejected; all-max dice rejected |
| 10 | Bev Russell | (1+) Kill 2 colony zombies if helpless at colony | Kills 2 with helpless, no exposure; no helpless rejected; die cost spent |
| 11 | Blue | Raxxon search +1 optional, once/round | Optional search matrix at Raxxon; Raxxon exposure resolution |
| 12 | Brandon Kane | Clean Waste removes 5 instead of 3 | Passive (not a manual button); 6 waste → 1 waste; die spent |
| 13 | Brian Lee | +1 to one unused action die | Chosen die rises 2→3; max die rejected |
| 14 | Buddy Davis | Wound limit 4 | Alive at 3 wounds; dies on 4th wound |
| 15 | Carla Thompson | Police search +1 optional, once/round | Optional search matrix; wrong location |
| 16 | Charlotte Ross | Look at enemy hand, take 1 card | Private hand log; chosen card moves to controller hand; once/round; no other hand rejected |
| 17 | Chloe Larousse | Remove up to 2 noise at her non-colony location | 3 noise → 1; repeat rejected; colony noise rejected |
| 18 | Cole Winters | Discard card to clear all wounds/despair at location | Other survivor wound+frostbite+despair cleared; card discarded; once/round; missing card rejected |
| 19 | Danica Walker | No search with zombies; no exposure attack | Blocked by regular and special zombies; clean search allowed; attack rolls no exposure |
| 20 | Daniel Smith | (4+) Kill 2, only one exposure | Kills 2, one exposure roll; rank 3 rejected |
| 21 | David Garcia | Search +1 optional on every search | Decline → 1 card; use → 2; not consumed; next search still +1 |
| 22 | Derek Yoshida | Spend 1 food to heal any wound type repeatedly | Frostbite, despair, wound each healed for 1 food on separate uses; no die spent; 0 food rejected |
| 23 | Edward White | (1+) Discard Medicine, kill 3, no exposure | 3 zombies killed; medicine removed; junk rejected; missing card rejected |
| 24 | Elijah Jordan | Move all noise to another location with space | 3 noise moved; source emptied; repeat rejected; no destination room rejected |
| 25 | Emma Han | Reveal top 4, take book, shuffle rest | Book taken and deck shrinks by 1; no-book case keeps hand and deck size |
| 26 | Enforcer (The) | (4+) Kill 3, no exposure, +2 noise | 3 kills; noise 1→3 (cap respected); no exposure |
| 27 | Eric Parker | All survivors may move from Eric's location safely | Move from shared Eric location rolls no exposure; alone rolls exposure |
| 28 | Father Fitzpatrick | (4+) Remove despair from shared survivor; prayer skips combat | Despair removed; rank 3 rejected; prayer 4+ skips combat and refunds die; prayer <4 fights normally |
| 29 | Fatima Maktabi Rhodes | Extra move; banish hand card to avoid exposure | Move reset; banish card avoids exposure and is removed from game; normal move rolls exposure; bogus card rejected |
| 30 | Felicia Day | Counts as absent survivor names for Crossroads | Airplane/pilot check met with Felicia, unmet with Mike Cho; live watch checklist met |
| 31 | Fernanda Suarez | Once per game spend 2 action dice, +1 morale | Exactly 2 dice spent (rank 1 allowed); morale 5→6; round reset does not restore; wrong count/reuse rejected |
| 32 | Forest Plum | Remove self for +1 morale | Forest dead, morale 5→6, no death penalty; repeat rejected; max morale no-op rejected |
| 33 | Gabriel Diaz | Reveal top 4, take outsider, shuffle rest | Outsider taken, deck shrinks; no outsider case keeps hand |
| 34 | George Coleman | Leader: d6=6 returns played card after effect | Food effect still applied; card returns to hand; d6=5 stays in waste; non-leader no return |
| 35 | Gia Najjar | End-turn heal any wound type at Colony | Other player's frostbite at colony healed; once/round; non-colony target rejected |
| 36 | Giggles | Noise on attack and search | Attack adds 1 noise; search adds 1 noise |
| 37 | Gray Beard | Take random card from another player's hand | One card transferred, source hand shrinks by 1; repeat rejected |
| 38 | Harman Brooks | Frostbite becomes a normal wound | Frostbite exposure adds wound, not frostbite |
| 39 | Hawk Wheeler | Move 1–2 zombies to another location, then move Hawk with exposure | 2 zombies moved POLICE→HOSPITAL; Hawk moves and takes exposure; no destination room rejected |
| 40 | Honiahaka | Vote counts as 2 with 2+ helpless (except exile) | 3-player vote: weighted tie goes to first player's option; without helpless majority option wins |
| 41 | Huang Fen | Needs fuel to move; friendly shared-location search +1 | Move rejected without fuel; fuel move safe and consumes card; ally search gets +1 without spending ally ability |
| 42 | Hugo Valentine | Move wounds/frostbite count as blank, not bites | Move wound/frostbite add nothing; move bite kills; attack wound still wounds |
| 43 | James Meyers | Reroll 1+ unused dice, keep second result | Selected dice change, unselected unchanged; once/round; spent dice/reuse rejected |
| 44 | Jamie Gilmour | Look at hand of a player sharing his location | Shared-location player's hand shown privately; non-sharing player excluded; nobody sharing rejected |
| 45 | Janet Taylor | Hospital search +1 optional, once/round | Optional search matrix; wrong location |
| 46 | Jenny Clark | +3 optional once/round | Decline first search → 1 card and save bonus; second search → 4 cards; third search → 1 card; UI prompt dialog wired |
| 47 | John Price | Copies neighbor abilities when not at Colony | Copies Alexis search +1 (consumes Alexis), Mike Cho safe attack, Rod Miller safe move |
| 48 | KD James | Medicine rerolls a Bite after attack/move into KD's location | Medicine consumed, reroll blank saves, two rolls logged; no medicine dies; Raxxon cause does not trigger |
| 49 | Kevin Jackson | Kill 1 zombie/bandit at any location, no exposure | Bandit removed at Hospital while at Colony; colony zombie removed; no exposure |
| 50 | Kodiak Colby | Excluded from food and zombie counts; cannot make search noise | 3 survivors incl. Kodiak need 1 food vs 2; colony adds 0 vs 1 zombies; noise action rejected |
| 51 | Kumar Sen | Once/round d6 4+ prevents morale loss | Seeded 4+ prevents starvation loss; seeded <4 drops morale; already-used round drops morale |
| 52 | Lily Mae | (6+) Place explosive trap | Trap placed; colony-phase zombie entry consumed trap and did not add zombie; 3-trap cap rejected |
| 53 | Loretta Clay | (4+) Add 2 food | Food +2, die spent; rank 3 rejected |
| 54 | Marcus Johnson | +2 combat strength and weapon clause | `combatStrength` = 2 vs 1; combat logs +2 bonus; passive manual-use rejected |
| 55 | Maria Lopez | (1+) Kill 1 zombie at School, no exposure | School kill succeeds; non-School location rejected |
| 56 | Melissa Gupta | Place 1 improvement advancement | Advancement 0→1; repeat rejected; completed-only rejected |
| 57 | Meryl Wolfe | Shuffle/read crisis contributions, take 1 to hand | Private list log; chosen card moved to hand and removed from contribution; empty contributions rejected |
| 58 | Mike Cho | Attacks without exposure | Zombie killed, no exposure rolls; passive not manual |
| 59 | Nadia Rivers | After dice roll, d6 sets one unused die | Seed 4 upgrades each player's lowest die to 4; log; exiled Nadia only upgrades controller's die |
| 60 | Olivia Brown | Heal any wound type on shared survivor or self | Other player's frostbite healed; self wound healed |
| 61 | Oscar Rios | Leader: fuel card returns on d6 3+ after effect | Move resolves, card returns on 3; non-leader card stays in waste |
| 62 | Rich Sommer | d6 4+ kills 3; 3 or less self-wound | Roll 3 wounds Rich and kills none; roll 4 kills 3 with no wound |
| 63 | Roberta Plum | Junk gift exchange for equipped item | Junk transferred to other player; item unequipped and equipped to Roberta; repeat/no junk rejected |
| 64 | Rocco Bellini | -2 colony zombies during Add Zombies with helpless present | With helpless + Rocco colony zombies 1 vs 3 without Rocco |
| 65 | Rod Miller | Moves without exposure | Move rolls no exposure |
| 66 | Rodney Smith | Extra move; no move exposure; +1 food upkeep; apprehend (1+) with two exposure rolls | Extra move reset and safe move; requiredFood +1; apprehend removes zombie, spends die, rolls exposure twice |
| 67 | Rohan Patil | Wound rerolls lowest unused die; ignores despair | Wound rerolls die 2→6 and logs; sabotage crisis adds no despair and logs ignore |
| 68 | Rosa Rodriguez | Kill zombie or bandit at her location without exposure | Bandit-only and zombie-only cases both succeed, no exposure; once/round |
| 69 | Ruckus Burley | (4+) Discard Junk to attack without exposure | Zombie killed, Junk discarded; no Junk rejected |
| 70 | Scott Wheeler | Bullet→food OR food→bullet | Both directions verified; empty resources rejected |
| 71 | Sophie Robinson | Peek top card of a location deck and put it back | From Colony, chose Police deck; deck order and hand unchanged; private card log + story popup shows card name; once/round; empty decks rejected |
| 72 | Sparky | Bite counts as wound; ignored by spread | Bite exposure gives 1 wound, no pending bite; `canReceiveSpreadBite` false |
| 73 | Talia Jones | Look at top 2 crisis cards, reorder | Option swap reverses top two and records private intel/log; keep-order option leaves deck; repeat/empty rejected |
| 74 | Thomas Heart | (5+) Kill 2 colony zombies, no exposure | Kills 2, die spent, no exposure; rank 4 rejected |

## Modeling notes

- Optional “may” passive triggers (Rohan’s wound reroll, Kumar’s morale roll, Nadia’s die upgrade, KD James medicine reroll) resolve automatically in the engine with deterministic logs when their benefit applies; the engine action fields also expose option indices/targets for abilities with explicit choices.
- Marcus Johnson’s Warring Colonies “+2 combat strength” is exposed through `DowEngine.combatStrength` and logged in combat; the app has no separate multi-colony battle subsystem, so there is no further battle resolver to modify.
- Where the UI has no dedicated picker, ability activation uses deterministic sensible defaults (e.g. Sophie falls back to the first non-empty location deck, Hawk picks the first legal source/destination pair, Scott auto-exchanges based on available resources). Engine action fields (`locationId`, `destinationId`, `targetSurvivorId`, `optionIndex`, `dieIndices`, `itemId`) support explicit choices and are covered by tests.
