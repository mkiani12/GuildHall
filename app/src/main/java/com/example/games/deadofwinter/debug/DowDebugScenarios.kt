package com.example.games.deadofwinter.debug

import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.data.DowItems
import com.example.games.deadofwinter.engine.DowBiteChoice
import com.example.games.deadofwinter.engine.DowDiceSystem
import com.example.games.deadofwinter.engine.DowDieSymbol
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowRng
import com.example.games.deadofwinter.model.DowAbilityKind
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowActiveCrossroads
import com.example.games.deadofwinter.model.DowActivePanic
import com.example.games.deadofwinter.model.DowColonyState
import com.example.games.deadofwinter.model.DowCrisisContribution
import com.example.games.deadofwinter.model.DowDieInstance
import com.example.games.deadofwinter.model.DowExposureFace
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowGoalDef
import com.example.games.deadofwinter.model.DowGoalType
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPendingBite
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowRngState
import com.example.games.deadofwinter.model.DowSecretObjectiveDef
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowSurvivorDef
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.model.DowVictoryType
import kotlin.math.max
import kotlin.random.Random

data class DowDebugScenarioInfo(
    val id: String,
    val titleEn: String,
    val titleFa: String,
    val summaryEn: String,
    val summaryFa: String,
    val group: String,
)

data class DowDebugScenario(
    val info: DowDebugScenarioInfo,
    val state: DowGameState,
    val scriptedAction: DowAction? = null,
    val scriptedLabelEn: String = "",
    val scriptedLabelFa: String = "",
)

/**
 * Scenario fixture factory for Dead of Winter's debug mode and automated tests.
 *
 * Every scenario builds a deterministic board state directly — no luck or waiting needed — and
 * can carry one scripted action for the debug panel's "Run Scripted Action" button.
 */
object DowDebugScenarios {
    const val P1 = "debug_p1"
    const val BOT1 = "debug_bot1"
    const val BOT2 = "debug_bot2"
    const val ACTOR = "debug_actor"
    const val ALLY = "debug_ally"

    const val GROUP_OVERVIEW = "OVERVIEW"
    const val GROUP_ENDINGS = "ENDINGS"
    const val GROUP_COMBAT = "COMBAT"
    const val GROUP_ABILITIES = "ABILITIES"
    const val GROUP_ITEMS = "ITEMS"
    const val GROUP_CRISES = "CRISES"
    const val GROUP_CROSSROADS = "CROSSROADS"
    const val GROUP_SECRETS = "SECRETS"
    const val GROUP_EDGES = "EDGES"

    val groups: List<String> = listOf(
        GROUP_OVERVIEW, GROUP_ENDINGS, GROUP_COMBAT, GROUP_ABILITIES, GROUP_ITEMS,
        GROUP_CRISES, GROUP_CROSSROADS, GROUP_SECRETS, GROUP_EDGES,
    )

    /** Canonical item templates (one per printed card type, not per physical copy). */
    val uniqueItems: List<DowItemDef> by lazy {
        DowItems.catalog.distinctBy { "${it.name}|${it.kind}|${it.playEffect}|${it.symbols}" }
    }

    val uniqueSecretObjectives: List<DowSecretObjectiveDef> by lazy {
        DowContent.secretObjectives.distinctBy { it.id }
    }

    private val staticInfo: List<DowDebugScenarioInfo> = listOf(
        DowDebugScenarioInfo(
            "overview_full_game_base", "Full Game — Base Table", "بازی کامل — میز پایه",
            "A fresh 3-player table with every base-game action ready for manual play.",
            "یک میز تازه سه‌نفره با تمام اقدامات پایه برای بازی دستی.", GROUP_OVERVIEW,
        ),
        DowDebugScenarioInfo(
            "overview_full_game_long_night", "Full Game — Long Night + Modules", "بازی کامل — شب طولانی و ماژول‌ها",
            "Raxxon, bandits, improvements, despair and all Long Night content enabled.",
            "راکسون، راهزنان، بهسازی‌ها، ناامیدی و تمام محتوای شب طولانی فعال است.", GROUP_OVERVIEW,
        ),
        DowDebugScenarioInfo(
            "overview_full_game_warring_colonies", "Full Game — Warring Colonies", "بازی کامل — مستعمره‌های متخاصم",
            "Warring Colonies sets and modules with a human seat and two bots.",
            "مجموعه‌ها و ماژول‌های مستعمره‌های متخاصم با یک بازیکن انسانی و دو بات.", GROUP_OVERVIEW,
        ),
        DowDebugScenarioInfo(
            "overview_full_coop", "Full Game — Full Co-op", "بازی کامل — همکاری کامل",
            "Three-player cooperative scenario with no betrayer.",
            "سناریوی همکاری سه‌نفره بدون خیانتکار.", GROUP_OVERVIEW,
        ),
        DowDebugScenarioInfo(
            "overview_dense_board", "Dense Board Visualizer", "تخته شلوغ برای مشاهده سیستم",
            "Every location populated with zombies, barricades, noise and survivors; crisis active.",
            "همه مکان‌ها با زامبی، سنگر، سر و صدا و بازمانده پر شده‌اند؛ بحران فعال است.", GROUP_OVERVIEW,
        ),
        DowDebugScenarioInfo(
            "ending_colony_win", "Ending — Main Objective Won", "پایان — برد هدف اصلی",
            "Finished table where the colony completes its main objective; loyal winners shown.",
            "میز پایان‌یافته که کلنی هدف اصلی را کامل کرده؛ برندگان وفادار نمایش داده می‌شوند.", GROUP_ENDINGS,
        ),
        DowDebugScenarioInfo(
            "ending_colony_collapsed", "Ending — Colony Collapsed (Betrayer Wins)", "پایان — فروپاشی کلنی (برد خیانتکار)",
            "Morale at zero; a betrayer completes their secret objective and wins alone.",
            "روحیه صفر؛ خیانتکار هدف پنهان خود را کامل می‌کند و تنها برنده می‌شود.", GROUP_ENDINGS,
        ),
        DowDebugScenarioInfo(
            "ending_rounds_exhausted", "Ending — Rounds Exhausted, No Secret Winner", "پایان — اتمام دورها، بدون برنده پنهان",
            "The clock runs out with the colony intact but every secret objective failed.",
            "زمان تمام می‌شود، کلنی سالم است اما همه اهداف پنهان شکست خورده‌اند.", GROUP_ENDINGS,
        ),
        DowDebugScenarioInfo(
            "ending_secret_success_fail_missing", "Ending — Secret Success / Fail / Missing", "پایان — موفق، ناموفق و بدون هدف پنهان",
            "Ends the game with one successful secret, one failed secret, and one player with no secret.",
            "بازی با یک هدف پنهان موفق، یک ناموفق و یک بازیکن بدون هدف پنهان پایان می‌یابد.", GROUP_ENDINGS,
        ),
        DowDebugScenarioInfo(
            "ending_secret_missing_all", "Ending — All Secrets Missing", "پایان — همه بدون هدف پنهان",
            "Game over with no secretObjectiveId on any player; exercises null-secret rendering.",
            "پایان بازی بدون هدف پنهان برای هیچ بازیکنی؛ تست نمایش هدف خالی.", GROUP_ENDINGS,
        ),
        DowDebugScenarioInfo(
            "ending_betrayer_win", "Ending — Betrayer Victory", "پایان — پیروزی خیانتکار",
            "Colony collapse where the betrayer's objective is complete and loyalists lose.",
            "فروپاشی کلنی که هدف خیانتکار کامل شده و وفاداران می‌بازند.", GROUP_ENDINGS,
        ),
        DowDebugScenarioInfo(
            "ending_colony_win_secret_failed", "Ending — Main Won, Secret Failed", "پایان — برد اصلی، شکست پنهان",
            "The colony wins the main objective, but the player's secret objective fails.",
            "کلنی هدف اصلی را می‌برد اما هدف پنهان بازیکن شکست می‌خورد.", GROUP_ENDINGS,
        ),
        DowDebugScenarioInfo(
            "ending_all_survivors_dead", "Ending — Everyone Dead", "پایان — مرگ همه",
            "All survivors dead at colony collapse; victory overlay with no living winners.",
            "همه بازمانده‌ها در فروپاشی کلنی مرده‌اند؛ پرده پایان بدون برنده زنده.", GROUP_ENDINGS,
        ),
        DowDebugScenarioInfo(
            "ending_starvation_pending", "Pending — Starvation & Waste Collapse", "در انتظار — قحطی و فروپاشی زباله",
            "Colony Phase ready to resolve with zero food, nine waste and critical morale.",
            "مرحله کلنی آماده حل با غذای صفر، نه زباله و روحیه بحرانی.", GROUP_ENDINGS,
        ),
        DowDebugScenarioInfo(
            "combat_attack_zombie_kill", "Combat — Clean Zombie Kill", "نبرد — کشتن تمیز زامبی",
            "Mike Cho (no exposure) attacks with a 6 at the Police Station and kills a zombie.",
            "مایک چو (بدون تاس خطر) با ۶ در ایستگاه پلیس حمله و زامبی را می‌کشد.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "combat_attack_zombie_exposure_bite", "Combat — Attack, Exposure BITE", "نبرد — حمله، گازگرفتگی",
            "Attack succeeds but the seeded exposure roll is BITTEN.",
            "حمله موفق است اما تاس خطر از پیش تعیین‌شده گازگرفتگی است.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "combat_attack_zombie_exposure_frostbite", "Combat — Attack, Exposure FROSTBITE", "نبرد — حمله، سرمازدگی",
            "Attack succeeds and the seeded exposure roll is Frostbite.",
            "حمله موفق است و تاس خطر از پیش تعیین‌شده سرمازدگی است.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "combat_attack_zombie_exposure_wound", "Combat — Attack, Exposure WOUND", "نبرد — حمله، زخم",
            "Attack succeeds and the seeded exposure roll is Wound.",
            "حمله موفق است و تاس خطر از پیش تعیین‌شده زخم است.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "combat_attack_zombie_exposure_blank", "Combat — Attack, Exposure SAFE", "نبرد — حمله، تاس خطر امن",
            "Attack succeeds and the seeded exposure roll is Blank/Safe.",
            "حمله موفق است و تاس خطر از پیش تعیین‌شده امن است.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "combat_attack_survivor", "Combat — Attack Survivor", "نبرد — حمله به بازمانده",
            "Betrayal attack on a rival survivor sharing the Colony.",
            "حمله خیانت به بازمانده رقیب در کلنی.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "combat_attack_bandit", "Combat — Attack Bandit", "نبرد — حمله به راهزن",
            "Attack a bandit occupying the Bandits' Hideout.",
            "حمله به راهزن مستقر در مخفیگاه راهزنان.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "combat_bite_spread_kill", "Bite — Choose Sacrifice (Kill)", "گاز — انتخاب فداکاری (کشتن)",
            "Pending bite chain resolved by choosing KILL.",
            "زنجیره گاز در انتظار با انتخاب کشتن حل می‌شود.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "combat_bite_spread_roll", "Bite — Choose Roll Spread", "گاز — انتخاب پرتاب گسترش",
            "Pending bite chain resolved by rolling the bite-spread die.",
            "زنجیره گاز در انتظار با پرتاب تاس گسترش حل می‌شود.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "move_exposure_frostbite", "Move — Exposure Frostbite", "حرکت — سرمازدگی",
            "Move with a seeded Frostbite exposure result.",
            "حرکت با نتیجه از پیش تعیین‌شده سرمازدگی.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "search_noise_pending", "Search — Noise 2 Pending Choice", "جست‌وجو — سر و صدای ۲ و انتخاب",
            "High-die search at the Grocery Store with noise boosted, leaving a keep choice pending.",
            "جست‌وجوی تاس بالا در فروشگاه با سر و صدا، با انتخاب کارت در انتظار.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "barricade_colony_gate", "Action — Barricade Colony Gate", "اقدام — سنگر در دروازه کلنی",
            "Spend a die to barricade Colony entrance 1.",
            "خرج کردن تاس برای سنگرسازی ورودی ۱ کلنی.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "clean_waste_colony", "Action — Clean Waste", "اقدام — پاک‌سازی زباله",
            "Spend a die to clean up to three waste cards.",
            "خرج کردن تاس برای پاک‌سازی تا سه کارت زباله.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "spend_food_boost_die", "Action — Spend Food to Raise Die", "اقدام — خرج غذا برای افزایش تاس",
            "Spend one food to raise a 1-rank action die.",
            "خرج یک غذا برای افزایش تاس اقدام ۱.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "add_to_crisis", "Action — Add Cards to Crisis", "اقدام — افزودن کارت به بحران",
            "Contribute one matching and one non-matching card to the active crisis.",
            "افزودن یک کارت هماهنگ و یک کارت ناهماهنگ به بحران فعال.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "move_fuel_safe", "Action — Burn Fuel, Safe Move", "اقدام — مصرف سوخت، حرکت امن",
            "Fuel card move from Colony to Hospital without an exposure roll.",
            "حرکت با کارت سوخت از کلنی به بیمارستان بدون تاس خطر.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "scavenger_gear_draw", "Action — Draw Scavenger Gear", "اقدام — کشیدن تجهیزات ویژه",
            "Spend a 6 to draw two specialized Scavenger cards and choose one.",
            "خرج ۶ برای کشیدن دو کارت ویژه و انتخاب یکی.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "contain_raxxon", "Module — Contain Raxxon Experiment", "ماژول — مهار آزمایش راکسون",
            "Survivor at Raxxon spends a die to contain the current experiment.",
            "بازمانده در راکسون تاس خرج می‌کند تا آزمایش فعلی را مهار کند.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "build_improvement", "Action — Build Colony Improvement", "اقدام — ساخت بهسازی کلنی",
            "Spend a die at the Colony to build an available improvement.",
            "خرج تاس در کلنی برای ساخت یک بهسازی موجود.", GROUP_COMBAT,
        ),
        DowDebugScenarioInfo(
            "edge_pending_exile_vote", "Edge — Pending Exile Vote", "لبه — رأی تبعید در انتظار",
            "An exile vote waits for the human's ballot; run the scripted yes-vote.",
            "رأی تبعید در انتظار رأی انسان است؛ رأی بله اجرا می‌شود.", GROUP_EDGES,
        ),
        DowDebugScenarioInfo(
            "edge_pending_panic_draw", "Edge — Panic Awaiting Draw", "لبه — وحشت در انتظار کشیدن",
            "Colony noise triggered panic; the Panic card has not been drawn yet.",
            "سر و صدای کلنی وحشت ایجاد کرده؛ کارت وحشت هنوز کشیده نشده.", GROUP_EDGES,
        ),
        DowDebugScenarioInfo(
            "edge_wrong_turn_rejected", "Edge — Wrong Turn Rejection", "لبه — رد نوبت اشتباه",
            "Human tries to act during the bot's turn; verifies a clean rejection.",
            "بازیکن انسانی در نوبت بات اقدام می‌کند؛ بررسی رد تمیز.", GROUP_EDGES,
        ),
        DowDebugScenarioInfo(
            "edge_ability_already_used", "Edge — Ability Already Used", "لبه — توانایی استفاده‌شده",
            "Active ability was already used this round; verifies rejection and no double spend.",
            "توانایی فعال این دور استفاده شده؛ بررسی رد و عدم خرج دوباره.", GROUP_EDGES,
        ),
        DowDebugScenarioInfo(
            "edge_attack_no_zombie", "Edge — Attack Empty Location", "لبه — حمله به مکان خالی",
            "Attack action with zero zombies; verifies rejection.",
            "اقدام حمله با صفر زامبی؛ بررسی رد شدن.", GROUP_EDGES,
        ),
        DowDebugScenarioInfo(
            "edge_move_already_moved", "Edge — Survivor Already Moved", "لبه — بازمانده قبلاً حرکت کرده",
            "Move action after movedThisTurn is set; verifies rejection.",
            "اقدام حرکت پس از ثبت movedThisTurn؛ بررسی رد شدن.", GROUP_EDGES,
        ),
        DowDebugScenarioInfo(
            "edge_both_bite_choices", "Edge — Bite Choice Scenario Ready", "لبه — آماده انتخاب گاز",
            "Pending bite state where either sacrifice or roll can be tested.",
            "وضعیت گاز در انتظار که فداکاری یا پرتاب تاس قابل تست است.", GROUP_EDGES,
        ),
    )

    private val staticIds: Set<String> = staticInfo.map { it.id }.toSet()

    val catalog: List<DowDebugScenarioInfo> by lazy {
        buildList {
            addAll(staticInfo)
            DowContent.survivors.forEach { def ->
                add(
                    DowDebugScenarioInfo(
                        id = "ability:${def.id}",
                        titleEn = "Ability — ${def.name} (${def.role})",
                        titleFa = "توانایی — ${def.nameFa}",
                        summaryEn = def.abilityText,
                        summaryFa = def.abilityTextFa,
                        group = GROUP_ABILITIES,
                    ),
                )
            }
            uniqueItems.forEach { item ->
                add(
                    DowDebugScenarioInfo(
                        id = "item:${item.id}",
                        titleEn = "Item — ${item.name}",
                        titleFa = "کالا — ${item.nameFa}",
                        summaryEn = item.text.ifBlank { if (item.equippable) item.equipText else item.symbols.joinToString("/") { it.name } },
                        summaryFa = item.textFa.ifBlank { item.text },
                        group = GROUP_ITEMS,
                    ),
                )
            }
            DowContent.crises.forEach { crisis ->
                listOf("fail" to "Fail", "prevent" to "Prevent").forEach { (mode, label) ->
                    add(
                        DowDebugScenarioInfo(
                            id = "crisis_${mode}:${crisis.id}",
                            titleEn = "Crisis $label — ${crisis.titleEn}",
                            titleFa = "بحران ${if (mode == "fail") "شکست" else "جلوگیری"} — ${crisis.titleFa}",
                            summaryEn = "Prevent: ${crisis.preventSymbols.joinToString("/") { it.name }} · Failure morale -${crisis.failureMorale}",
                            summaryFa = crisis.narrativeFa.take(140),
                            group = GROUP_CRISES,
                        ),
                    )
                }
            }
            DowContent.crossroads.forEach { card ->
                (0 until card.options.size).forEach { optionIndex ->
                    val option = card.options[optionIndex]
                    add(
                        DowDebugScenarioInfo(
                            id = "crossroads:${card.id}:$optionIndex",
                            titleEn = "Crossroads — ${card.titleEn} · Option ${optionIndex + 1}",
                            titleFa = "چهارراه — ${card.titleFa} · گزینه ${optionIndex + 1}",
                            summaryEn = option.labelEn + " — " + option.resultEn,
                            summaryFa = option.labelFa + " — " + option.resultFa,
                            group = GROUP_CROSSROADS,
                        ),
                    )
                }
            }
            uniqueSecretObjectives.forEach { objective ->
                listOf("ok" to "Success", "fail" to "Fail").forEach { (mode, label) ->
                    add(
                        DowDebugScenarioInfo(
                            id = "secret_${mode}:${objective.id}",
                            titleEn = "Secret $label — ${objective.titleEn}",
                            titleFa = "هدف پنهان ${if (mode == "ok") "موفق" else "ناموفق"} — ${objective.titleFa}",
                            summaryEn = objective.goal.descriptionEn,
                            summaryFa = objective.goal.descriptionFa,
                            group = GROUP_SECRETS,
                        ),
                    )
                }
            }
        }
    }

    fun infosForGroup(group: String?): List<DowDebugScenarioInfo> =
        if (group.isNullOrBlank() || group == "ALL") catalog else catalog.filter { it.group == group }

    fun build(id: String): DowDebugScenario? {
        if (id in staticIds) return buildStatic(id)
        return when {
            id.startsWith("ability:") -> buildAbility(id.removePrefix("ability:"))
            id.startsWith("item:") -> buildItem(id.removePrefix("item:"))
            id.startsWith("crisis_fail:") -> buildCrisis(id.removePrefix("crisis_fail:"), prevent = false)
            id.startsWith("crisis_prevent:") -> buildCrisis(id.removePrefix("crisis_prevent:"), prevent = true)
            id.startsWith("crossroads:") -> {
                val rest = id.removePrefix("crossroads:")
                val split = rest.split(":")
                if (split.size < 2) null else buildCrossroads(split[0], split[1].toIntOrNull() ?: 0)
            }
            id.startsWith("secret_ok:") -> buildSecret(id.removePrefix("secret_ok:"), success = true)
            id.startsWith("secret_fail:") -> buildSecret(id.removePrefix("secret_fail:"), success = false)
            else -> null
        }
    }

    fun baseState(
        seed: Long = 4242L,
        crossroads: Boolean = false,
        variants: List<DowVariant> = listOf(DowVariant.BETRAYAL, DowVariant.DESPAIR),
        modules: List<DowModule> = listOf(DowModule.RAXXON, DowModule.IMPROVEMENTS, DowModule.BANDITS, DowModule.RANDOM_ITEMS),
        includedSets: List<DowSet> = listOf(DowSet.BASE, DowSet.LONG_NIGHT, DowSet.WARRING_COLONIES),
        scenarioId: String = "home_sweet_home",
    ): DowGameState {
        val seats = listOf(
            LobbySeat(P1, "Debug Human", 0, host = true),
            LobbySeat(BOT1, "Winter Bot", 1, isBot = true, botDifficulty = "HARD"),
            LobbySeat(BOT2, "Quiet Bot", 2, isBot = true, botDifficulty = "MEDIUM"),
        )
        val settings = DowGameSettings(
            includedSets = includedSets.map { it.name },
            modules = modules.map { it.name },
            variants = variants.map { it.name },
            scenarioId = scenarioId,
            crossroadsEnabled = crossroads,
            betrayalGuaranteed = true,
            actionFocusEnabled = true,
            defaultBotDifficulty = "HARD",
            randomSeed = seed,
        )
        val created = DowEngine.createNewMatch(
            seats = seats,
            mode = GameMode.PASS_AND_PLAY,
            settings = settings,
            defaultBotDifficulty = com.example.games.deadofwinter.model.DowBotDifficulty.HARD,
            sessionId = "debug_$seed",
            random = Random(seed),
        )
        val normalizedPlayers = created.players.mapIndexed { idx, p ->
            if (idx == 0) p.copy(isBot = false, isEliminated = false, isExiled = false) else p
        }
        return created.copy(
            revision = 0,
            phase = DowPhase.PLAYER_TURNS.name,
            activePlayerIndex = 0,
            firstPlayerIndex = 0,
            players = normalizedPlayers,
            pendingSearch = null,
            pendingExile = null,
            pendingCardRequest = null,
            activeCrossroads = null,
            pendingBite = null,
            activePanic = null,
            pendingScavenge = null,
            currentCrisisId = null,
            crisisContributions = emptyList(),
            winnerIds = emptyList(),
            victoryType = null,
            victoryTitleEn = null,
            victoryTitleFa = null,
            victorySummaryEn = null,
            victorySummaryFa = null,
        )
    }

    fun debugSurvivor(
        cardId: String,
        instanceId: String,
        locationId: String = DowBoard.COLONY_ID,
        isLeader: Boolean = false,
        wounds: Int = 0,
        frostbite: Int = 0,
        despair: Int = 0,
        movedThisTurn: Boolean = false,
        abilityUsedThisRound: Boolean = false,
        equipped: List<String> = emptyList(),
    ): DowSurvivorState {
        val def = DowContent.survivorById(cardId)
            ?: error("Unknown survivor card $cardId")
        return DowSurvivorState(
            instanceId = instanceId,
            cardId = cardId,
            locationId = locationId,
            wounds = wounds,
            frostbite = frostbite,
            despair = despair,
            equippedItemIds = equipped,
            isLeader = isLeader,
            movedThisTurn = movedThisTurn,
            abilityUsedThisRound = abilityUsedThisRound,
            influence = def.influence,
            woundLimit = def.woundLimit,
        )
    }

    fun withPlayer(
        state: DowGameState,
        playerId: String,
        transform: (com.example.games.deadofwinter.model.DowPlayerState) -> com.example.games.deadofwinter.model.DowPlayerState,
    ): DowGameState = state.copy(
        players = state.players.map { if (it.id == playerId) transform(it) else it },
    )

    fun withDice(state: DowGameState, playerId: String, values: List<Int>): DowGameState {
        val kind = DowDiceSystem.kind("ACTION_STANDARD")
        val dice = values.mapIndexed { idx, value ->
            val face = kind.faces.firstOrNull { it.rank == value } ?: kind.faces.first()
            DowDieInstance(
                id = "debug_die_$idx",
                kindId = kind.id,
                faceId = face.id,
                rank = face.rank,
                spent = false,
                origin = "DEBUG",
            )
        }
        return withPlayer(state, playerId) {
            it.copy(dice = dice, unusedDice = dice.map { d -> d.rank }, usedDice = emptyList())
        }
    }

    fun withLocation(
        state: DowGameState,
        locationId: String,
        transform: (com.example.games.deadofwinter.model.DowLocationState) -> com.example.games.deadofwinter.model.DowLocationState,
    ): DowGameState {
        val loc = state.locations[locationId] ?: return state
        return state.copy(locations = state.locations + (locationId to transform(loc)))
    }

    /** First RNG seed whose next exposure draw lands on [face]. */
    fun seedForExposureFace(face: DowExposureFace): Long {
        val kind = DowDiceSystem.kind(DowDiceSystem.EXPOSURE_STANDARD)
        val targetSymbol = when (face) {
            DowExposureFace.BLANK -> DowDieSymbol.BLANK
            DowExposureFace.WOUND -> DowDieSymbol.WOUND
            DowExposureFace.FROSTBITE -> DowDieSymbol.FROSTBITE
            DowExposureFace.BITTEN -> DowDieSymbol.BITTEN
        }
        for (seed in 0L..50_000L) {
            val rng = DowRng(seed)
            val rolled = kind.faces[rng.nextInt(kind.faces.size)]
            if (rolled.symbol == targetSymbol) return seed
        }
        return 0L
    }

    private fun buildStatic(id: String): DowDebugScenario? {
        val info = staticInfo.firstOrNull { it.id == id } ?: return null
        val scenario = when (id) {
            "overview_full_game_base" -> {
                val s = baseState(
                    seed = 11L, crossroads = true,
                    variants = listOf(DowVariant.BETRAYAL),
                    modules = emptyList(),
                    includedSets = listOf(DowSet.BASE),
                ).let { it.copy(currentCrisisId = it.crisisDeck.firstOrNull() ?: DowContent.crises.first().id, crisisDeck = it.crisisDeck.drop(1)) }
                DowDebugScenario(info, withDice(s, P1, listOf(4, 5, 2)), null)
            }
            "overview_full_game_long_night" -> {
                val s = baseState(seed = 22L, crossroads = true)
                    .let { it.copy(currentCrisisId = it.crisisDeck.firstOrNull() ?: DowContent.crises.first().id, crisisDeck = it.crisisDeck.drop(1)) }
                DowDebugScenario(info, withDice(s, P1, listOf(6, 4, 3, 2)), null)
            }
            "overview_full_game_warring_colonies" -> {
                val s = baseState(
                    seed = 33L,
                    crossroads = true,
                    variants = listOf(DowVariant.BETRAYAL, DowVariant.LONE_WOLF),
                    modules = listOf(DowModule.RAXXON, DowModule.BANDITS, DowModule.IMPROVEMENTS, DowModule.RANDOM_ITEMS),
                ).let { it.copy(currentCrisisId = it.crisisDeck.firstOrNull() ?: DowContent.crises.first().id, crisisDeck = it.crisisDeck.drop(1)) }
                DowDebugScenario(info, withDice(s, P1, listOf(5, 3, 6, 1)), null)
            }
            "overview_full_coop" -> {
                val s = baseState(
                    seed = 44L,
                    crossroads = true,
                    variants = listOf(DowVariant.COOP),
                ).copy(mainObjectiveId = "we_need_more_samples")
                val seeded = s.copy(currentCrisisId = "zombie_surge")
                DowDebugScenario(info, withDice(seeded, P1, listOf(4, 4, 4)), null)
            }
            "overview_dense_board" -> {
                var s = baseState(seed = 55L, crossroads = true)
                    .copy(currentCrisisId = "zombie_surge")
                s = s.copy(
                    colony = s.colony.copy(
                        morale = 5,
                        food = 7,
                        waste = DowItems.catalog.filter { it.kind == DowItemKind.JUNK }.take(4).map { it.id },
                        entranceZombies = listOf(2, 3, 0, 1, 0, 2),
                        entranceBarricades = listOf(0, 0, 2, 0, 1, 0),
                        bullets = 4,
                    ),
                )
                val p1Survivors = listOf(
                    debugSurvivor("alexis_grey", "dense_s0", DowBoard.POLICE, true, wounds = 1),
                    debugSurvivor("mike_cho", "dense_s1", DowBoard.HOSPITAL),
                    debugSurvivor("olivia_brown", "dense_s2", DowBoard.GROCERY, frostbite = 1, equipped = listOf("medkit_grocery_1")),
                )
                val p2Survivors = listOf(
                    debugSurvivor("daniel_smith", "dense_p2_s0", DowBoard.POLICE, true, equipped = listOf("pistol_police_1")),
                    debugSurvivor("anita_wallace", "dense_p2_s1", DowBoard.LIBRARY),
                )
                val p3Survivors = listOf(
                    debugSurvivor("blue", "dense_p3_s0", DowBoard.RAXXON, true, despair = 1),
                    debugSurvivor("forest_plum", "dense_p3_s1", DowBoard.COLONY_ID),
                )
                s = s.copy(
                    players = s.players.mapIndexed { idx, p ->
                        when (idx) {
                            0 -> p.copy(survivors = p1Survivors)
                            1 -> p.copy(survivors = p2Survivors)
                            else -> p.copy(survivors = p3Survivors)
                        }
                    },
                )
                val locationData = mapOf(
                    DowBoard.POLICE to Triple(2, 0, 0),
                    DowBoard.HOSPITAL to Triple(1, 1, 1),
                    DowBoard.LIBRARY to Triple(0, 2, 2),
                    DowBoard.GROCERY to Triple(3, 0, 0),
                    DowBoard.GAS to Triple(1, 1, 0),
                    DowBoard.SCHOOL to Triple(0, 0, 0),
                    DowBoard.RAXXON to Triple(0, 0, 1),
                    DowBoard.GRAVEYARD to Triple(2, 1, 1),
                    DowBoard.BANDIT_HIDEOUT to Triple(0, 0, 0),
                    DowBoard.LONE_WOLF_DEN to Triple(0, 0, 0),
                )
                locationData.forEach { (locId, triple) ->
                    val (z, b, noise) = triple
                    s = withLocation(s, locId) { it.copy(zombies = z, barricades = b, noise = noise) }
                }
                s = withLocation(s, DowBoard.BANDIT_HIDEOUT) { it.copy(bandits = 2) }
                s = withLocation(s, DowBoard.RAXXON) { it.copy(specialZombies = 1) }
                s = s.copy(
                    crisisContributions = listOf(DowCrisisContribution(P1, listOf("medkit_hospital_1"))),
                )
                DowDebugScenario(info, withDice(s, P1, listOf(5, 6, 2, 1)), null)
            }
            "ending_colony_win" -> {
                val s = endingBase(seed = 101L)
                    .copy(
                        mainObjectiveId = "we_need_more_samples",
                        round = 5,
                        maxRounds = 6,
                    )
                val withStats = withPlayer(s, P1) {
                    it.copy(
                        stats = it.stats.copy(zombiesKilled = 12),
                        secretObjectiveId = "secret_kills_6",
                        isBetrayer = false,
                    )
                }
                val withStats2 = withPlayer(withStats, BOT1) {
                    it.copy(secretObjectiveId = "secret_food_4")
                }
                val withStats3 = withPlayer(withStats2, BOT2) {
                    it.copy(secretObjectiveId = null)
                }
                val finished = finishDebug(
                    withStats3.copy(colony = withStats3.colony.copy(food = 6, morale = 5)),
                    DowVictoryType.MAIN_OBJECTIVE,
                    winnerIds = listOf(P1, BOT1),
                )
                DowDebugScenario(info, finished, null)
            }
            "ending_colony_collapsed" -> {
                val betrayerObjective = DowContent.secretObjectives.firstOrNull { it.id == "betray_colony_fails" }
                    ?: DowContent.secretObjectives.firstOrNull { it.isBetrayal }
                var s = endingBase(seed = 102L).copy(mainObjectiveId = "we_need_more_samples", round = 4)
                val p1Survivors = listOf(
                    debugSurvivor("alexis_grey", "end_s0", DowBoard.COLONY_ID, true),
                    debugSurvivor("mike_cho", "end_s1", DowBoard.COLONY_ID),
                )
                s = withPlayer(s, P1) {
                    it.copy(
                        survivors = p1Survivors,
                        secretObjectiveId = betrayerObjective?.id,
                        isBetrayer = true,
                    )
                }
                s = withPlayer(s, BOT1) { it.copy(secretObjectiveId = "secret_food_4", isBetrayer = false) }
                s = withPlayer(s, BOT2) { it.copy(secretObjectiveId = "secret_kills_6", isBetrayer = false) }
                s = s.copy(colony = s.colony.copy(morale = 0, food = 1))
                val finished = finishDebug(s, DowVictoryType.COLONY_COLLAPSED, winnerIds = listOf(P1))
                DowDebugScenario(info, finished, null)
            }
            "ending_rounds_exhausted" -> {
                var s = endingBase(seed = 103L).copy(
                    mainObjectiveId = "we_need_more_samples",
                    round = 6,
                    maxRounds = 6,
                )
                s = withPlayer(s, P1) {
                    it.copy(stats = it.stats.copy(zombiesKilled = 12), secretObjectiveId = "secret_kills_6", isBetrayer = false)
                }
                s = withPlayer(s, BOT1) { it.copy(secretObjectiveId = "secret_food_4") }
                s = withPlayer(s, BOT2) { it.copy(secretObjectiveId = null) }
                s = s.copy(colony = s.colony.copy(food = 0, morale = 3))
                val finished = finishDebug(s, DowVictoryType.ROUNDS_EXHAUSTED, winnerIds = emptyList())
                DowDebugScenario(info, finished, null)
            }
            "ending_secret_success_fail_missing" -> {
                var s = endingBase(seed = 104L).copy(
                    mainObjectiveId = "we_need_more_samples",
                    round = 6,
                    maxRounds = 6,
                )
                s = withPlayer(s, P1) {
                    it.copy(stats = it.stats.copy(zombiesKilled = 12), secretObjectiveId = "secret_food_4", isBetrayer = false)
                }
                s = withPlayer(s, BOT1) {
                    it.copy(secretObjectiveId = "secret_kills_6", stats = it.stats.copy(zombiesKilled = 0))
                }
                s = withPlayer(s, BOT2) { it.copy(secretObjectiveId = null) }
                s = s.copy(colony = s.colony.copy(food = 6, morale = 4))
                val finished = finishDebug(s, DowVictoryType.MAIN_OBJECTIVE, winnerIds = listOf(P1))
                DowDebugScenario(info, finished, null)
            }
            "ending_secret_missing_all" -> {
                var s = endingBase(seed = 105L).copy(
                    mainObjectiveId = "we_need_more_samples",
                    round = 6,
                    maxRounds = 6,
                )
                s = s.copy(players = s.players.map { it.copy(secretObjectiveId = null, isBetrayer = false) })
                s = withPlayer(s, P1) { it.copy(stats = it.stats.copy(zombiesKilled = 12)) }
                s = s.copy(colony = s.colony.copy(food = 1, morale = 3))
                val finished = finishDebug(s, DowVictoryType.ROUNDS_EXHAUSTED, winnerIds = emptyList())
                DowDebugScenario(info, finished, null)
            }
            "ending_betrayer_win" -> {
                val betrayerObjective = DowContent.secretObjectives.firstOrNull { it.id == "betray_colony_fails" }
                    ?: DowContent.secretObjectives.firstOrNull { it.isBetrayal }
                var s = endingBase(seed = 106L).copy(round = 5)
                s = withPlayer(s, P1) {
                    it.copy(secretObjectiveId = betrayerObjective?.id, isBetrayer = true)
                }
                s = withPlayer(s, BOT1) { it.copy(secretObjectiveId = "secret_kills_6", isBetrayer = false) }
                s = s.copy(colony = s.colony.copy(morale = 0))
                val finished = finishDebug(s, DowVictoryType.COLONY_COLLAPSED, winnerIds = listOf(P1))
                DowDebugScenario(info, finished, null)
            }
            "ending_colony_win_secret_failed" -> {
                var s = endingBase(seed = 107L).copy(
                    mainObjectiveId = "we_need_more_samples",
                    round = 6,
                    maxRounds = 6,
                )
                s = withPlayer(s, P1) {
                    it.copy(stats = it.stats.copy(zombiesKilled = 12), secretObjectiveId = "secret_kills_6", isBetrayer = false)
                }
                s = withPlayer(s, BOT1) { it.copy(secretObjectiveId = "secret_food_4") }
                s = s.copy(colony = s.colony.copy(food = 0, morale = 5))
                val finished = finishDebug(s, DowVictoryType.MAIN_OBJECTIVE, winnerIds = emptyList())
                DowDebugScenario(info, finished, null)
            }
            "ending_all_survivors_dead" -> {
                var s = endingBase(seed = 108L).copy(
                    mainObjectiveId = "we_need_more_samples",
                    round = 6,
                    maxRounds = 6,
                )
                s = s.copy(
                    players = s.players.map { p ->
                        p.copy(
                            secretObjectiveId = null,
                            isBetrayer = false,
                            survivors = p.survivors.map { it.copy(isDead = true, wounds = it.woundLimit.coerceAtLeast(3)) },
                        )
                    },
                    colony = s.colony.copy(morale = 0, food = 0),
                )
                val finished = finishDebug(s, DowVictoryType.COLONY_COLLAPSED, winnerIds = emptyList())
                DowDebugScenario(info, finished, null)
            }
            "ending_starvation_pending" -> {
                var s = baseState(seed = 109L).copy(
                    phase = DowPhase.COLONY_PHASE.name,
                    currentCrisisId = "zombie_surge",
                    maxRounds = 6,
                    round = 3,
                )
                s = s.copy(
                    colony = s.colony.copy(
                        morale = 2,
                        food = 0,
                        waste = DowItems.catalog.filter { it.kind == DowItemKind.JUNK }.take(9).map { it.id },
                        entranceZombies = listOf(1, 1, 2, 0, 1, 0),
                    ),
                )
                DowDebugScenario(
                    info, s,
                    DowAction(senderId = P1, actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
                    "Resolve Colony Phase", "حل مرحله کلنی",
                )
            }
            "combat_attack_zombie_kill" -> {
                var s = combatBase(seed = 201L)
                s = withLocation(s, DowBoard.POLICE) { it.copy(zombies = 1) }
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.ATTACK_ZOMBIE,
                        survivorId = ACTOR,
                        dieIndex = 0,
                    ),
                    "Attack zombie", "حمله به زامبی",
                )
            }
            "combat_attack_zombie_exposure_bite" ->
                exposureAttackScenario(info, seed = 202L, face = DowExposureFace.BITTEN)
            "combat_attack_zombie_exposure_frostbite" ->
                exposureAttackScenario(info, seed = 203L, face = DowExposureFace.FROSTBITE)
            "combat_attack_zombie_exposure_wound" ->
                exposureAttackScenario(info, seed = 204L, face = DowExposureFace.WOUND)
            "combat_attack_zombie_exposure_blank" ->
                exposureAttackScenario(info, seed = 205L, face = DowExposureFace.BLANK)
            "combat_attack_survivor" -> {
                var s = baseState(seed = 206L)
                s = withPlayer(s, P1) {
                    it.copy(survivors = listOf(
                        debugSurvivor("anita_wallace", ACTOR, DowBoard.COLONY_ID, true),
                        debugSurvivor("mike_cho", ALLY, DowBoard.COLONY_ID),
                    ))
                }
                s = withPlayer(s, BOT1) {
                    it.copy(survivors = listOf(
                        debugSurvivor("alexis_grey", "debug_target", DowBoard.COLONY_ID, true),
                        debugSurvivor("blue", "debug_target2", DowBoard.COLONY_ID),
                    ))
                }
                s = withDice(s, P1, listOf(1))
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.ATTACK_SURVIVOR,
                        survivorId = ACTOR,
                        targetPlayerId = BOT1,
                        targetSurvivorId = "debug_target",
                        dieIndex = 0,
                    ),
                    "Attack survivor", "حمله به بازمانده",
                )
            }
            "combat_attack_bandit" -> {
                var s = baseState(seed = 207L)
                s = withLocation(s, DowBoard.BANDIT_HIDEOUT) { it.copy(bandits = 1, zombies = 0) }
                s = withPlayer(s, P1) {
                    it.copy(survivors = listOf(
                        debugSurvivor("anita_wallace", ACTOR, DowBoard.BANDIT_HIDEOUT, true),
                        debugSurvivor("mike_cho", ALLY, DowBoard.COLONY_ID),
                    ))
                }
                s = withDice(s, P1, listOf(6))
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.ATTACK_BANDIT,
                        survivorId = ACTOR,
                        dieIndex = 0,
                    ),
                    "Attack bandit", "حمله به راهزن",
                )
            }
            "combat_bite_spread_kill", "edge_both_bite_choices" -> {
                val s = pendingBiteState(seed = 208L)
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.CHOOSE_BITE_SPREAD,
                        biteChoice = DowBiteChoice.KILL.name,
                    ),
                    "Choose KILL sacrifice", "انتخاب کشتن",
                )
            }
            "combat_bite_spread_roll" -> {
                val s = pendingBiteState(seed = 209L)
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.CHOOSE_BITE_SPREAD,
                        biteChoice = DowBiteChoice.ROLL.name,
                    ),
                    "Choose ROLL bite spread", "انتخاب پرتاب گسترش",
                )
            }
            "move_exposure_frostbite" -> {
                var s = baseState(seed = 210L)
                s = s.copy(rng = DowRngState(seed = seedForExposureFace(DowExposureFace.FROSTBITE), draws = 0L))
                s = withPlayer(s, P1) {
                    it.copy(survivors = listOf(
                        debugSurvivor("alexis_grey", ACTOR, DowBoard.COLONY_ID, true),
                        debugSurvivor("mike_cho", ALLY, DowBoard.COLONY_ID),
                    ))
                }
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.MOVE,
                        survivorId = ACTOR,
                        destinationId = DowBoard.HOSPITAL,
                    ),
                    "Move to Hospital", "حرکت به بیمارستان",
                )
            }
            "search_noise_pending" -> {
                var s = baseState(seed = 211L)
                s = withPlayer(s, P1) {
                    it.copy(survivors = listOf(
                        debugSurvivor("alexis_grey", ACTOR, DowBoard.GROCERY, true),
                        debugSurvivor("mike_cho", ALLY, DowBoard.COLONY_ID),
                    ))
                }
                s = withDice(s, P1, listOf(6))
                s = withLocation(s, DowBoard.GROCERY) { loc ->
                    loc.copy(itemDeck = loc.itemDeck.ifEmpty { uniqueItems.take(8).map { it.id } })
                }
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.SEARCH,
                        survivorId = ACTOR,
                        dieIndex = 0,
                        noise = 0,
                    ),
                    "Search Grocery (reveal 1 card)", "جست‌وجوی فروشگاه (رو شدن ۱ کارت)",
                )
            }
            "barricade_colony_gate" -> {
                var s = baseState(seed = 212L)
                s = withDice(s, P1, listOf(4))
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.BARRICADE,
                        survivorId = s.players[0].livingSurvivors().firstOrNull()?.instanceId,
                        dieIndex = 0,
                        entranceIndex = 0,
                    ),
                    "Barricade entrance 1", "سنگر ورودی ۱",
                )
            }
            "clean_waste_colony" -> {
                var s = baseState(seed = 213L)
                s = s.copy(
                    colony = s.colony.copy(
                        waste = DowItems.catalog.filter { it.kind == DowItemKind.JUNK }.take(4).map { it.id },
                    ),
                )
                s = withDice(s, P1, listOf(4))
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.CLEAN_WASTE,
                        survivorId = s.players[0].livingSurvivors().firstOrNull()?.instanceId,
                        dieIndex = 0,
                    ),
                    "Clean waste", "پاک‌سازی زباله",
                )
            }
            "spend_food_boost_die" -> {
                var s = baseState(seed = 214L)
                s = s.copy(colony = s.colony.copy(food = 3))
                s = withDice(s, P1, listOf(1, 2))
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.SPEND_FOOD,
                        amount = 1,
                        dieIndex = 0,
                    ),
                    "Spend food to raise die", "خرج غذا برای افزایش تاس",
                )
            }
            "add_to_crisis" -> {
                var s = baseState(seed = 215L).copy(currentCrisisId = "zombie_surge")
                val match = DowContent.items.first { it.id.contains("knife") }.id
                val mismatch = DowContent.items.first { it.id.contains("canned_food") }.id
                s = withPlayer(s, P1) { it.copy(hand = listOf(match, mismatch)) }
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.ADD_TO_CRISIS,
                        cardIds = listOf(match, mismatch),
                    ),
                    "Add 2 cards to crisis", "افزودن ۲ کارت به بحران",
                )
            }
            "move_fuel_safe" -> {
                var s = baseState(seed = 216L)
                val fuel = DowContent.items.first { it.playEffect == DowPlayEffect.FUEL_MOVE }
                s = withPlayer(s, P1) {
                    it.copy(
                        hand = listOf(fuel.id),
                        survivors = listOf(
                            debugSurvivor("alexis_grey", ACTOR, DowBoard.COLONY_ID, true),
                            debugSurvivor("mike_cho", ALLY, DowBoard.COLONY_ID),
                        ),
                    )
                }
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.PLAY_ITEM,
                        survivorId = ACTOR,
                        itemId = fuel.id,
                        destinationId = DowBoard.HOSPITAL,
                    ),
                    "Burn fuel to Hospital", "مصرف سوخت به بیمارستان",
                )
            }
            "scavenger_gear_draw" -> {
                var s = baseState(seed = 217L)
                s = s.copy(
                    scavengerDeck = DowItems.catalog.filter { it.deck == "SCAVENGER" }.take(4).map { it.id }
                        .ifEmpty { uniqueItems.take(4).map { it.id } },
                )
                s = withDice(s, P1, listOf(6))
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.DRAW_SCAVENGER_GEAR,
                        survivorId = s.players[0].livingSurvivors().firstOrNull()?.instanceId,
                        dieIndex = 0,
                    ),
                    "Draw scavenger gear", "کشیدن تجهیزات ویژه",
                )
            }
            "contain_raxxon" -> {
                var s = baseState(seed = 218L)
                s = withPlayer(s, P1) {
                    it.copy(survivors = listOf(
                        debugSurvivor("alexis_grey", ACTOR, DowBoard.RAXXON, true),
                        debugSurvivor("mike_cho", ALLY, DowBoard.COLONY_ID),
                    ))
                }
                s = s.copy(
                    raxxon = s.raxxon?.copy(
                        currentExperimentId = DowContent.experiments.firstOrNull()?.id ?: "experiment",
                    ),
                )
                s = withDice(s, P1, listOf(6))
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.CONTAIN_RAXXON,
                        survivorId = ACTOR,
                        dieIndex = 0,
                    ),
                    "Contain experiment", "مهار آزمایش",
                )
            }
            "build_improvement" -> {
                var s = baseState(seed = 219L)
                val incomplete = s.colony.improvements.firstOrNull { !it.completed }
                if (incomplete == null) {
                    val def = DowContent.improvements.firstOrNull()
                    s = s.copy(colony = s.colony.copy(improvements = listOf(com.example.games.deadofwinter.model.DowImprovementState(def?.id ?: "improvement"))))
                }
                s = withPlayer(s, P1) {
                    it.copy(survivors = listOf(
                        debugSurvivor("alexis_grey", ACTOR, DowBoard.COLONY_ID, true),
                        debugSurvivor("mike_cho", ALLY, DowBoard.COLONY_ID),
                    ))
                }
                s = withDice(s, P1, listOf(6))
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.BUILD_IMPROVEMENT,
                        survivorId = ACTOR,
                        dieIndex = 0,
                    ),
                    "Build improvement", "ساخت بهسازی",
                )
            }
            "edge_pending_exile_vote" -> {
                var s = baseState(seed = 220L)
                s = s.copy(
                    pendingExile = com.example.games.deadofwinter.model.DowPendingExile(
                        targetPlayerId = BOT1,
                        initiatorId = P1,
                        waitingFor = listOf(P1, BOT1, BOT2),
                        votes = mapOf(BOT1 to false, BOT2 to true),
                    ),
                )
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.CAST_EXILE_VOTE,
                        voteYes = true,
                    ),
                    "Cast YES exile vote", "ثبت رأی بله تبعید",
                )
            }
            "edge_pending_panic_draw" -> {
                val s = baseState(seed = 221L, variants = listOf(DowVariant.PANIC)).copy(
                    activePanic = DowActivePanic(
                        cardId = null,
                        triggeredAtNoise = 4,
                        triggeredByPlayerId = P1,
                        drawn = false,
                    ),
                )
                DowDebugScenario(
                    info, s,
                    DowAction(senderId = P1, actionType = DowActionTypes.DRAW_PANIC_CARD),
                    "Draw Panic card", "کشیدن کارت وحشت",
                )
            }
            "edge_wrong_turn_rejected" -> {
                var s = baseState(seed = 222L)
                s = s.copy(activePlayerIndex = 1)
                DowDebugScenario(
                    info, s,
                    DowAction(senderId = P1, actionType = DowActionTypes.END_TURN),
                    "Try acting out of turn", "اقدام خارج از نوبت",
                )
            }
            "edge_ability_already_used" -> {
                var s = baseState(seed = 223L)
                s = withPlayer(s, P1) {
                    it.copy(survivors = listOf(
                        debugSurvivor("anita_wallace", ACTOR, DowBoard.POLICE, true, abilityUsedThisRound = true),
                        debugSurvivor("mike_cho", ALLY, DowBoard.COLONY_ID),
                    ))
                }
                s = withLocation(s, DowBoard.POLICE) { it.copy(zombies = 1) }
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.USE_ABILITY,
                        survivorId = ACTOR,
                    ),
                    "Reuse ability (should reject)", "استفاده دوباره (باید رد شود)",
                )
            }
            "edge_attack_no_zombie" -> {
                var s = baseState(seed = 224L)
                s = s.copy(
                    locations = s.locations.mapValues { (_, loc) -> loc.copy(zombies = 0, specialZombies = 0, bandits = 0) },
                    colony = s.colony.copy(entranceZombies = List(6) { 0 }),
                )
                s = withPlayer(s, P1) {
                    it.copy(survivors = listOf(
                        debugSurvivor("alexis_grey", ACTOR, DowBoard.POLICE, true),
                        debugSurvivor("mike_cho", ALLY, DowBoard.COLONY_ID),
                    ))
                }
                s = withDice(s, P1, listOf(6))
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.ATTACK_ZOMBIE,
                        survivorId = ACTOR,
                        dieIndex = 0,
                    ),
                    "Attack empty location", "حمله به مکان خالی",
                )
            }
            "edge_move_already_moved" -> {
                var s = baseState(seed = 225L)
                s = withPlayer(s, P1) {
                    it.copy(survivors = listOf(
                        debugSurvivor("alexis_grey", ACTOR, DowBoard.COLONY_ID, true, movedThisTurn = true),
                        debugSurvivor("mike_cho", ALLY, DowBoard.COLONY_ID),
                    ))
                }
                DowDebugScenario(
                    info, s,
                    DowAction(
                        senderId = P1,
                        actionType = DowActionTypes.MOVE,
                        survivorId = ACTOR,
                        destinationId = DowBoard.HOSPITAL,
                    ),
                    "Move again (should reject)", "حرکت دوباره (باید رد شود)",
                )
            }
            else -> null
        }
        return scenario
    }


    private fun endingBase(seed: Long): DowGameState {
        var s = baseState(
            seed = seed,
            crossroads = false,
            variants = listOf(DowVariant.BETRAYAL),
        ).copy(
            mainObjectiveId = "we_need_more_samples",
            round = 5,
            maxRounds = 6,
        )
        s = withPlayer(s, P1) {
            it.copy(survivors = listOf(
                debugSurvivor("alexis_grey", "end_s0", DowBoard.COLONY_ID, true),
                debugSurvivor("mike_cho", "end_s1", DowBoard.COLONY_ID),
            ))
        }
        s = withPlayer(s, BOT1) {
            it.copy(survivors = listOf(
                debugSurvivor("blue", "end_b1_s0", DowBoard.COLONY_ID, true),
                debugSurvivor("anita_wallace", "end_b1_s1", DowBoard.COLONY_ID),
            ))
        }
        s = withPlayer(s, BOT2) {
            it.copy(survivors = listOf(
                debugSurvivor("forest_plum", "end_b2_s0", DowBoard.COLONY_ID, true),
                debugSurvivor("olivia_brown", "end_b2_s1", DowBoard.COLONY_ID),
            ))
        }
        return s.copy(colony = s.colony.copy(morale = 5, food = 4, waste = emptyList()))
    }

    private fun combatBase(seed: Long): DowGameState {
        var s = baseState(seed = seed)
        s = withPlayer(s, P1) {
            it.copy(survivors = listOf(
                debugSurvivor("mike_cho", ACTOR, DowBoard.POLICE, true),
                debugSurvivor("alexis_grey", ALLY, DowBoard.COLONY_ID),
            ))
        }
        s = withDice(s, P1, listOf(6, 3, 1))
        return s
    }

    private fun exposureAttackScenario(
        info: DowDebugScenarioInfo,
        seed: Long,
        face: DowExposureFace,
    ): DowDebugScenario {
        var s = baseState(seed = seed)
        s = s.copy(rng = DowRngState(seed = seedForExposureFace(face), draws = 0L))
        s = withPlayer(s, P1) {
            it.copy(survivors = listOf(
                debugSurvivor("alexis_grey", ACTOR, DowBoard.POLICE, true),
                debugSurvivor("mike_cho", ALLY, DowBoard.COLONY_ID),
            ))
        }
        s = withDice(s, P1, listOf(6))
        s = withLocation(s, DowBoard.POLICE) { it.copy(zombies = 1, barricades = 0) }
        return DowDebugScenario(
            info, s,
            DowAction(
                senderId = P1,
                actionType = DowActionTypes.ATTACK_ZOMBIE,
                survivorId = ACTOR,
                dieIndex = 0,
            ),
            "Attack zombie (seeded ${face.name})", "حمله به زامبی (تاس خطر ${face.name})",
        )
    }

    private fun pendingBiteState(seed: Long): DowGameState {
        var s = baseState(seed = seed)
        s = withPlayer(s, P1) {
            it.copy(survivors = listOf(
                debugSurvivor("alexis_grey", ACTOR, DowBoard.COLONY_ID, true),
                debugSurvivor("mike_cho", ALLY, DowBoard.COLONY_ID),
            ))
        }
        return s.copy(
            pendingBite = DowPendingBite(
                locationId = DowBoard.COLONY_ID,
                sourceSurvivorId = "source_zombie",
                sourceKindId = DowDiceSystem.EXPOSURE_STANDARD,
                targetPlayerId = P1,
                targetSurvivorId = ALLY,
                depth = 1,
                waitingForPlayerId = P1,
            ),
        )
    }

    private fun finishDebug(
        state: DowGameState,
        type: DowVictoryType,
        winnerIds: List<String>,
    ): DowGameState {
        val winnerNames = winnerIds.mapNotNull { state.playerById(it)?.name }
        val titleEn = when (type) {
            DowVictoryType.MAIN_OBJECTIVE -> "The Colony Endures"
            DowVictoryType.COLONY_COLLAPSED -> "The Colony Falls"
            DowVictoryType.ROUNDS_EXHAUSTED -> "The Long Night Ends"
            DowVictoryType.RIVAL_COLONY -> "The Rival Colony Falls"
            DowVictoryType.ABANDONED -> "The Story Is Abandoned"
        }
        val titleFa = when (type) {
            DowVictoryType.MAIN_OBJECTIVE -> "کلنی دوام می‌آورد"
            DowVictoryType.COLONY_COLLAPSED -> "کلنی فرو می‌پاشد"
            DowVictoryType.ROUNDS_EXHAUSTED -> "شب طولانی پایان می‌یابد"
            DowVictoryType.RIVAL_COLONY -> "کلنی رقیب سقوط می‌کند"
            DowVictoryType.ABANDONED -> "داستان رها می‌شود"
        }
        val summaryEn = when {
            winnerIds.isEmpty() -> "The colony survived or fell, but no one completed their secret objective. Everyone loses."
            type == DowVictoryType.MAIN_OBJECTIVE ->
                "The main objective is complete. ${winnerNames.joinToString(", ")} also fulfilled their secret objectives and win."
            type == DowVictoryType.COLONY_COLLAPSED ->
                "The colony has fallen. ${winnerNames.joinToString(", ")} completed their secret objective."
            else -> "The game ends. ${winnerNames.joinToString(", ")} fulfilled their secret objectives and win."
        }
        val summaryFa = when {
            winnerIds.isEmpty() -> "کلنی زنده ماند یا فروپاشید، اما هیچ‌کس هدف پنهانش را کامل نکرد. همه بازنده‌اند."
            type == DowVictoryType.MAIN_OBJECTIVE ->
                "هدف اصلی کامل شد. ${winnerNames.joinToString("، ")} نیز اهداف پنهان خود را کامل کردند و برنده‌اند."
            type == DowVictoryType.COLONY_COLLAPSED ->
                "کلنی فروپاشید. ${winnerNames.joinToString("، ")} هدف پنهان خود را کامل کرد."
            else -> "بازی تمام شد. ${winnerNames.joinToString("، ")} اهداف پنهان خود را کامل کردند و برنده‌اند."
        }
        return state.copy(
            phase = DowPhase.GAME_OVER.name,
            victoryType = type.name,
            winnerIds = winnerIds.distinct(),
            victoryTitleEn = titleEn,
            victoryTitleFa = titleFa,
            victorySummaryEn = summaryEn,
            victorySummaryFa = summaryFa,
        )
    }

    private fun activeAbility(def: DowSurvivorDef): Boolean = def.isManualAbility

    private fun buildAbility(cardId: String): DowDebugScenario? {
        val def = DowContent.survivorById(cardId) ?: return null
        val info = DowDebugScenarioInfo(
            id = "ability:$cardId",
            titleEn = "Ability — ${def.name} (${def.role})",
            titleFa = "توانایی — ${def.nameFa}",
            summaryEn = def.abilityText,
            summaryFa = def.abilityTextFa,
            group = GROUP_ABILITIES,
        )
        val otherId = DowContent.survivors.firstOrNull { it.id != cardId }?.id ?: "alexis_grey"
        var s = baseState(seed = 500L + cardId.hashCode())
        var location = when {
            def.id == "bev_russell" -> DowBoard.COLONY_ID
            def.id == "maria_lopez" -> DowBoard.SCHOOL
            def.id == "hawk_wheeler" -> DowBoard.GAS
            else -> DowBoard.POLICE
        }
        val kind = def.abilityKind
        if (kind == DowAbilityKind.REMOVE_NOISE || kind == DowAbilityKind.DRAW_ITEM) location = DowBoard.POLICE
        if (kind == DowAbilityKind.CRISIS_STUDY) {
            s = s.copy(crisisDeck = s.crisisDeck.ifEmpty { DowContent.crises.take(3).map { it.id } })
            if (def.id == "meryl_wolfe") {
                val cards = uniqueItems.take(3).map { it.id }
                s = s.copy(crisisContributions = listOf(com.example.games.deadofwinter.model.DowCrisisContribution(P1, cards)))
            }
        }
        if (kind == DowAbilityKind.IMPROVEMENT) {
            val imp = s.colony.improvements.firstOrNull { !it.completed }
            if (imp == null) {
                val defImp = DowContent.improvements.firstOrNull()
                s = s.copy(
                    colony = s.colony.copy(
                        improvements = listOf(com.example.games.deadofwinter.model.DowImprovementState(defImp?.id ?: "improvement")),
                    ),
                )
            }
        }
        if (kind == DowAbilityKind.CLEAN_WASTE_BONUS) {
            s = s.copy(
                colony = s.colony.copy(
                    waste = DowItems.catalog.filter { it.kind == DowItemKind.JUNK }.take(6).map { it.id }
                        .ifEmpty { uniqueItems.take(6).map { it.id } },
                ),
            )
        }
        val actor = debugSurvivor(
            cardId = cardId,
            instanceId = ACTOR,
            locationId = location,
            isLeader = true,
            movedThisTurn = kind == DowAbilityKind.EXTRA_MOVE,
            wounds = 1,
            despair = 1,
        )
        val ally = debugSurvivor(
            cardId = otherId,
            instanceId = ALLY,
            locationId = if (kind == DowAbilityKind.FREE_BARRICADE) DowBoard.POLICE else DowBoard.COLONY_ID,
            wounds = 1,
            despair = 1,
        )
        val otherHand = uniqueItems.take(3).map { it.id }
        val equippedItem = uniqueItems.firstOrNull { it.equippable }?.id
        val needsSharedNeighbor = def.id == "jamie_gilmour"
        s = withPlayer(s, P1) { it.copy(survivors = listOf(actor, ally)) }
        s = withPlayer(s, BOT1) { bot ->
            bot.copy(
                hand = otherHand,
                survivors = bot.survivors.mapIndexed { idx, sv ->
                    when {
                        idx == 0 && needsSharedNeighbor -> sv.copy(locationId = location)
                        idx == 0 && def.id == "roberta_plum" && equippedItem != null ->
                            sv.copy(equippedItemIds = listOf(equippedItem))
                        else -> sv
                    }
                },
            )
        }
        s = withPlayer(s, BOT2) { it.copy(hand = otherHand.take(2)) }
        val abilityHandCards = buildList {
            if (def.abilityNeedsCard) {
                val eligible = DowContent.items.filter { item ->
                    item.kind != DowItemKind.EXPERIMENT &&
                        (def.abilityCardKind == null || item.kind == def.abilityCardKind)
                }.distinctBy { it.name }
                addAll(eligible.take(2).map { it.id })
            }
            uniqueItems.firstOrNull { it.kind == DowItemKind.JUNK }?.id?.let { junk ->
                if (junk !in this) add(junk)
            }
        }
        s = withPlayer(s, P1) {
            it.copy(hand = abilityHandCards)
        }
        if (def.id == "ruckus_burley") {
            s = withLocation(s, location) { loc -> loc.copy(zombies = 2, specialZombies = 0) }
        }
        if (def.id == "hawk_wheeler") {
            s = withLocation(s, DowBoard.GAS) { loc -> loc.copy(zombies = 2, specialZombies = 0, barricades = 0) }
            s = withLocation(s, DowBoard.HOSPITAL) { loc -> loc.copy(zombies = 0, specialZombies = 0, barricades = 0) }
        }
        if (def.id == "derek_yoshida" || def.id == "alfonso_ortega" || def.id == "ryu") {
            s = s.copy(colony = s.colony.copy(food = max(2, s.colony.food)))
        }
        if (def.id == "roberta_plum" && equippedItem != null) {
            // Ensure the target player has an item that can be transferred to Roberta.
            s = withPlayer(s, BOT1) { bot ->
                bot.copy(survivors = bot.survivors.mapIndexed { idx, sv ->
                    if (idx == 0) sv.copy(equippedItemIds = listOf(equippedItem)) else sv
                })
            }
        }
        if (def.id == "scott_wheeler") {
            s = s.copy(colony = s.colony.copy(bullets = max(1, s.colony.bullets), food = max(1, s.colony.food)))
        }
        if (def.id == "bev_russell" || def.id == "thomas_heart") {
            s = s.copy(
                colony = s.colony.copy(
                    entranceZombies = s.colony.entranceZombies.toMutableList().also { if (it.isNotEmpty()) it[0] = max(2, it[0]) },
                    helplessPeople = s.colony.helplessPeople.ifEmpty {
                        listOf(
                            com.example.games.deadofwinter.model.DowHelplessState(
                                instanceId = "debug_helpless_0",
                                nameEn = "Ada Whitfield",
                                nameFa = "آدا ویتفیلد",
                                portraitSeed = 1,
                                arrivedRound = 1,
                                status = "IN_CARE",
                            ),
                        )
                    },
                ),
            )
        }
        val setupDice = if (def.id == "bernadette_wilson" || def.id == "brian_lee") listOf(2, 6, 6) else listOf(6, 6, 6)
        s = withDice(s, P1, setupDice)
        s = when (kind) {
            DowAbilityKind.KILL_ZOMBIES -> withLocation(s, location) { loc ->
                loc.copy(zombies = max(2, def.abilityValue), specialZombies = 0)
            }
            DowAbilityKind.FREE_BARRICADE -> withLocation(s, location) { loc ->
                loc.copy(zombies = 0, specialZombies = 0, barricades = 0)
            }
            DowAbilityKind.REMOVE_NOISE -> withLocation(s, location) { loc -> loc.copy(noise = 3) }
            DowAbilityKind.DRAW_ITEM -> withLocation(s, location) { loc ->
                val deck = when (def.id) {
                    "emma_han" -> listOf(uniqueItems.firstOrNull { it.id.contains("library_book") || it.name.contains("Manual", true) }?.id
                        ?: loc.itemDeck.firstOrNull() ?: uniqueItems.first().id) + uniqueItems.take(5).map { it.id }
                    "gabriel_diaz" -> listOf(uniqueItems.firstOrNull { it.kind == DowItemKind.SURVIVOR }?.id
                        ?: loc.itemDeck.firstOrNull() ?: uniqueItems.first().id) + uniqueItems.take(5).map { it.id }
                    else -> loc.itemDeck.ifEmpty { uniqueItems.take(6).map { it.id } }
                }.distinct()
                loc.copy(itemDeck = deck)
            }
            else -> s
        }
        if (kind == DowAbilityKind.GAIN_MORALE) {
            s = s.copy(colony = s.colony.copy(morale = max(1, s.colony.morale - 1)))
        }
        if (kind == DowAbilityKind.SACRIFICE_MORALE) {
            s = s.copy(players = s.players.map { p -> p.copy(survivors = p.survivors.map { if (it.isDead) it.copy(isDead = false, wounds = 0) else it }) })
        }
        if (!activeAbility(def)) {
            return DowDebugScenario(
                info, s, null,
                "Passive / automatic ability (no manual action)", "توانایی غیرفعال / خودکار (بدون اقدام دستی)",
            )
        }
        val cost = def.abilityCost
        val action = when {
            def.id == "fernanda_suarez" -> DowAction(
                senderId = P1,
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = ACTOR,
                dieIndex = -1,
                dieIndices = listOf(0, 1),
                autoPick = false,
            )
            kind == DowAbilityKind.REROLL_DIE -> DowAction(
                senderId = P1,
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = ACTOR,
                dieIndex = if (cost > 0) 0 else -1,
                dieId = if (cost > 0) "debug_die_1" else "debug_die_0",
            )
            kind == DowAbilityKind.REROLL_DICE -> DowAction(
                senderId = P1,
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = ACTOR,
                dieIndex = if (cost > 0) 0 else -1,
                dieIndices = if (cost > 0) listOf(1) else listOf(0, 1),
            )
            kind == DowAbilityKind.HEAL_WOUND || kind == DowAbilityKind.REMOVE_DESPAIR || kind == DowAbilityKind.ATTACK_NO_EXPOSURE -> DowAction(
                senderId = P1,
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = ACTOR,
                dieIndex = if (cost > 0) 0 else -1,
                targetSurvivorId = if (def.id == "cole_winters") ACTOR else null,
                itemId = abilityHandCards.firstOrNull(),
                entranceIndex = 0,
            )
            else -> DowAction(
                senderId = P1,
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = ACTOR,
                dieIndex = if (cost > 0) 0 else -1,
                itemId = abilityHandCards.firstOrNull(),
                entranceIndex = 0,
            )
        }
        return DowDebugScenario(
            info, s, action,
            "Use ${def.name}'s ability", "استفاده از توانایی ${def.nameFa}",
        )
    }

    private fun buildItem(itemId: String): DowDebugScenario? {
        val item = DowContent.itemById(itemId) ?: return null
        val info = DowDebugScenarioInfo(
            id = "item:$itemId",
            titleEn = "Item — ${item.name}",
            titleFa = "کالا — ${item.nameFa}",
            summaryEn = item.text.ifBlank { if (item.equippable) item.equipText else item.symbols.joinToString("/") { it.name } },
            summaryFa = item.textFa.ifBlank { item.text },
            group = GROUP_ITEMS,
        )
        val otherId = "alexis_grey"
        val location = when {
            item.playEffect == DowPlayEffect.KILL_ZOMBIE -> DowBoard.POLICE
            item.playEffect == DowPlayEffect.DRAW_ITEM -> DowBoard.POLICE
            else -> DowBoard.COLONY_ID
        }
        var s = baseState(seed = 700L + itemId.hashCode())
        val actor = debugSurvivor(
            cardId = "alexis_grey",
            instanceId = ACTOR,
            locationId = location,
            isLeader = true,
            wounds = if (item.playEffect == DowPlayEffect.HEAL_WOUND) 2 else 0,
            despair = if (item.playEffect == DowPlayEffect.REMOVE_DESPAIR) 1 else 0,
        )
        val ally = debugSurvivor(
            cardId = otherId,
            instanceId = ALLY,
            locationId = DowBoard.COLONY_ID,
            wounds = if (item.playEffect == DowPlayEffect.HEAL_WOUND) 1 else 0,
            despair = if (item.playEffect == DowPlayEffect.REMOVE_DESPAIR) 1 else 0,
        )
        s = withPlayer(s, P1) {
            it.copy(
                survivors = listOf(actor, ally),
                hand = listOf(item.id) + uniqueItems.take(2).map { it.id }.filter { it != item.id },
            )
        }
        s = withLocation(s, DowBoard.POLICE) { loc ->
            loc.copy(
                zombies = if (item.playEffect == DowPlayEffect.KILL_ZOMBIE) 2 else loc.zombies,
                itemDeck = if (item.playEffect == DowPlayEffect.DRAW_ITEM) {
                    loc.itemDeck.ifEmpty { uniqueItems.take(6).map { it.id } }
                } else loc.itemDeck,
            )
        }
        s = s.copy(
            colony = s.colony.copy(
                morale = if (item.playEffect == DowPlayEffect.GAIN_MORALE) 4 else s.colony.morale,
                waste = if (item.playEffect == DowPlayEffect.REMOVE_WASTE) {
                    DowItems.catalog.filter { it.kind == DowItemKind.JUNK }.take(3).map { it.id }
                        .ifEmpty { uniqueItems.take(3).map { it.id } }
                } else s.colony.waste,
                entranceZombies = List(6) { 0 },
                entranceBarricades = List(6) { 0 },
            ),
        )
        if (item.playEffect == DowPlayEffect.ADD_BARRICADE) {
            s = withLocation(s, location) { it.copy(zombies = 0, barricades = 0) }
        }
        s = withDice(s, P1, listOf(6, 6))
        val action = when {
            item.playEffect == DowPlayEffect.FUEL_MOVE -> DowAction(
                senderId = P1,
                actionType = DowActionTypes.PLAY_ITEM,
                survivorId = ACTOR,
                itemId = item.id,
                destinationId = DowBoard.HOSPITAL,
                locationId = location,
            )
            item.equippable -> DowAction(
                senderId = P1,
                actionType = DowActionTypes.PLAY_ITEM,
                survivorId = ACTOR,
                targetSurvivorId = ACTOR,
                itemId = item.id,
                locationId = location,
                entranceIndex = 0,
            )
            else -> DowAction(
                senderId = P1,
                actionType = DowActionTypes.PLAY_ITEM,
                survivorId = ACTOR,
                targetSurvivorId = if (item.playEffect == DowPlayEffect.HEAL_WOUND || item.playEffect == DowPlayEffect.REMOVE_DESPAIR) ACTOR else null,
                itemId = item.id,
                locationId = location,
                entranceIndex = 0,
            )
        }
        return DowDebugScenario(
            info, s, action,
            "Play ${item.name}", "بازی ${item.nameFa}",
        )
    }

    private fun buildCrisis(crisisId: String, prevent: Boolean): DowDebugScenario? {
        val crisis = DowContent.crisisById(crisisId) ?: return null
        val info = DowDebugScenarioInfo(
            id = "crisis_${if (prevent) "prevent" else "fail"}:$crisisId",
            titleEn = "Crisis ${if (prevent) "Prevent" else "Fail"} — ${crisis.titleEn}",
            titleFa = "بحران ${if (prevent) "جلوگیری" else "شکست"} — ${crisis.titleFa}",
            summaryEn = "Prevent ${crisis.preventSymbols.joinToString("/") { it.name }} · failure morale -${crisis.failureMorale}",
            summaryFa = crisis.narrativeFa.take(140),
            group = GROUP_CRISES,
        )
        var s = baseState(seed = 900L + crisis.id.hashCode())
        s = withPlayer(s, P1) {
            it.copy(survivors = listOf(
                debugSurvivor("alexis_grey", "crisis_s0", DowBoard.COLONY_ID, true),
                debugSurvivor("mike_cho", "crisis_s1", DowBoard.COLONY_ID),
            ))
        }
        // Keep bot seats neutral so passive morale-prevention survivors cannot mask a fixture's penalty.
        s = withPlayer(s, BOT1) { bot ->
            bot.copy(survivors = listOf(debugSurvivor("mike_cho", "crisis_b1_0", DowBoard.COLONY_ID, true)))
        }
        s = withPlayer(s, BOT2) { bot ->
            bot.copy(survivors = listOf(debugSurvivor("mike_cho", "crisis_b2_0", DowBoard.COLONY_ID, true)))
        }
        s = s.copy(
            phase = DowPhase.COLONY_PHASE.name,
            currentCrisisId = crisis.id,
            round = 2,
            colony = s.colony.copy(
                morale = 10,
                food = 20,
                waste = emptyList(),
                entranceZombies = List(6) { 0 },
                entranceBarricades = List(6) { 0 },
            ),
            locations = s.locations.mapValues { (_, loc) -> loc.copy(zombies = 0, specialZombies = 0, noise = 0) },
            crisisContributions = if (prevent) {
                val matching = crisis.preventSymbols.mapNotNull { symbol ->
                    DowContent.items.firstOrNull { item -> symbol in item.symbols }?.id
                }
                val cards = buildList {
                    repeat(max(1, DowEngine.crisisNeeded(s) + 1)) { idx ->
                        add(matching[idx % matching.size])
                    }
                }
                listOf(DowCrisisContribution(P1, cards))
            } else {
                emptyList()
            },
        )
        return DowDebugScenario(
            info, s,
            DowAction(senderId = P1, actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
            "Resolve Colony Phase", "حل مرحله کلنی",
        )
    }

    private fun buildCrossroads(cardId: String, optionIndex: Int): DowDebugScenario? {
        val card = DowContent.crossroadsById(cardId) ?: return null
        val option = card.options.getOrNull(optionIndex) ?: return null
        val info = DowDebugScenarioInfo(
            id = "crossroads:$cardId:$optionIndex",
            titleEn = "Crossroads — ${card.titleEn} · Option ${optionIndex + 1}",
            titleFa = "چهارراه — ${card.titleFa} · گزینه ${optionIndex + 1}",
            summaryEn = option.labelEn + " — " + option.resultEn,
            summaryFa = option.labelFa + " — " + option.resultFa,
            group = GROUP_CROSSROADS,
        )
        var s = baseState(seed = 1000L + card.id.hashCode())
        s = withPlayer(s, P1) {
            it.copy(survivors = listOf(
                debugSurvivor("alexis_grey", ACTOR, DowBoard.GROCERY, true),
                debugSurvivor("mike_cho", ALLY, DowBoard.COLONY_ID),
            ))
        }
        s = s.copy(
            activeCrossroads = DowActiveCrossroads(
                cardId = card.id,
                playerId = P1,
                triggeredByAction = "DEBUG",
            ),
        )
        return DowDebugScenario(
            info, s,
            DowAction(
                senderId = P1,
                actionType = DowActionTypes.RESOLVE_CROSSROADS,
                optionIndex = optionIndex,
                survivorId = ACTOR,
            ),
            "Resolve option ${optionIndex + 1}", "حل گزینه ${optionIndex + 1}",
        )
    }

    private fun buildSecret(objectiveId: String, success: Boolean): DowDebugScenario? {
        val objective = DowContent.secretObjectiveById(objectiveId) ?: return null
        val info = DowDebugScenarioInfo(
            id = "secret_${if (success) "ok" else "fail"}:$objectiveId",
            titleEn = "Secret ${if (success) "Success" else "Fail"} — ${objective.titleEn}",
            titleFa = "هدف پنهان ${if (success) "موفق" else "ناموفق"} — ${objective.titleFa}",
            summaryEn = objective.goal.descriptionEn,
            summaryFa = objective.goal.descriptionFa,
            group = GROUP_SECRETS,
        )
        var s = endingBase(seed = 1200L + objective.id.hashCode()).copy(
            mainObjectiveId = "we_need_more_samples",
            round = 6,
            maxRounds = 6,
        )
        s = withPlayer(s, P1) {
            it.copy(
                secretObjectiveId = objective.id,
                isBetrayer = objective.isBetrayal,
                exileObjectiveId = if (objective.exiled) objective.id else null,
                isExiled = objective.exiled,
            )
        }
        s = setMainComplete(s, mainComplete = true)
        s = applySecretGoal(s, P1, objective, success)
        return DowDebugScenario(
            info, s, null,
            "Evaluation fixture — open State tab", "نمونه ارزیابی — تب وضعیت را باز کنید",
        )
    }

    private fun setMainComplete(state: DowGameState, mainComplete: Boolean): DowGameState {
        val target = 12
        val players = state.players.mapIndexed { idx, p ->
            if (idx == 0) p.copy(stats = p.stats.copy(zombiesKilled = if (mainComplete) target else 0))
            else p.copy(stats = p.stats.copy(zombiesKilled = 0))
        }
        return state.copy(
            mainObjectiveId = "we_need_more_samples",
            players = players,
            round = 6,
        )
    }

    private fun applySecretGoal(
        state: DowGameState,
        playerId: String,
        objective: DowSecretObjectiveDef,
        success: Boolean,
    ): DowGameState {
        val player = state.playerById(playerId) ?: return state
        val goal = objective.goal
        fun setGoalStat(transform: (com.example.games.deadofwinter.model.DowPlayerState) -> com.example.games.deadofwinter.model.DowPlayerState) =
            withPlayer(state, playerId, transform)
        var result: DowGameState = when {
            objective.id == "betray_colony_fails" -> {
                var s = state.copy(colony = state.colony.copy(morale = if (success) 0 else 4))
                s = withPlayer(s, playerId) { it.copy(isBetrayer = objective.isBetrayal) }
                s
            }
            objective.id == "secret_no_wounds" -> {
                setGoalStat { p ->
                    p.copy(survivors = p.survivors.map { it.copy(wounds = if (success) 0 else 1, frostbite = 0, despair = 0, isDead = false) })
                }
            }
            goal.type == DowGoalType.KILL_ZOMBIES -> setGoalStat { p ->
                p.copy(stats = p.stats.copy(zombiesKilled = if (success) goal.target else 0))
            }
            goal.type == DowGoalType.BUILD_BARRICADES -> setGoalStat { p ->
                p.copy(stats = p.stats.copy(barricadesBuilt = if (success) goal.target else 0))
            }
            goal.type == DowGoalType.BANK_FOOD -> state.copy(
                colony = state.colony.copy(food = if (success) goal.target else 0),
            )
            goal.type == DowGoalType.COLLECT_SYMBOLS -> {
                val matching = DowContent.items.filter { item -> item.symbols.any { it in goal.symbols } }
                val ids = if (success) {
                    buildList {
                        while (countSymbols(this, goal) < goal.target && matching.isNotEmpty()) {
                            add(matching[this.size % matching.size].id)
                        }
                    }
                } else {
                    emptyList()
                }
                setGoalStat { p -> p.copy(hand = ids, equipped = emptyList(), survivors = p.survivors.map { it.copy(equippedItemIds = emptyList()) }) }
            }
            goal.type == DowGoalType.SURVIVE_ROUNDS -> state.copy(round = if (success) goal.target else 1)
            goal.type == DowGoalType.POPULATION -> {
                val base = player.survivors.filter { !it.isDead }
                val survivors = if (success) {
                    val out = base.toMutableList()
                    while (out.size < goal.target) {
                        out += debugSurvivor("blue", "${playerId}_extra_${out.size}", DowBoard.COLONY_ID)
                    }
                    out
                } else {
                    base.take(1)
                }
                withPlayer(state, playerId) { it.copy(survivors = survivors) }
            }
            goal.type == DowGoalType.SEARCHES -> setGoalStat { p ->
                p.copy(stats = p.stats.copy(searches = if (success) goal.target else 0))
            }
            goal.type == DowGoalType.CLEAN_WASTE -> setGoalStat { p ->
                p.copy(stats = p.stats.copy(wasteCleaned = if (success) goal.target else 0))
            }
            goal.type == DowGoalType.MORALE_AT_LEAST -> state.copy(
                colony = state.colony.copy(morale = if (success) goal.target else 0),
            )
            goal.type == DowGoalType.EXILE_BETRAYER -> {
                val others = state.players.filter { it.id != playerId }
                var s = state.copy(
                    players = state.players.map { p ->
                        if (p.id != playerId) p.copy(isExiled = success && (p.id == others.firstOrNull()?.id || player.isBetrayer.not() && false)) else p
                    },
                )
                if (player.isBetrayer && success) {
                    // Betrayer counts exiled players other than self.
                    s = s.copy(players = s.players.map { p -> if (p.id == others.firstOrNull()?.id) p.copy(isExiled = true) else p })
                } else if (player.isBetrayer && !success) {
                    s = s.copy(players = s.players.map { p -> if (p.id != playerId) p.copy(isExiled = false) else p })
                }
                s
            }
            goal.type == DowGoalType.COLONY_FAILED -> state.copy(
                colony = state.colony.copy(morale = if (success) 0 else 4),
            )
            goal.type == DowGoalType.SURVIVOR_DEATHS -> state.copy(
                totalSurvivorsLost = if (success) goal.target else 0,
                totalHelplessLost = 0,
            )
            goal.type == DowGoalType.CRISIS_FAILURES -> state.copy(
                crisisFailures = if (success) goal.target else 0,
            )
            goal.type == DowGoalType.WASTE_CARDS -> {
                val atMost = objective.id == "secret_clean_waste_2"
                val count = if (success) {
                    if (atMost) max(0, goal.target - 1) else goal.target
                } else {
                    if (atMost) goal.target else 0
                }
                val junk = DowItems.catalog.filter { it.kind == DowItemKind.JUNK }.map { it.id }
                    .ifEmpty { uniqueItems.map { it.id } }
                state.copy(
                    colony = state.colony.copy(
                        waste = List(count) { idx -> junk[idx % junk.size] },
                    ),
                )
            }
            goal.type == DowGoalType.BETRAYAL_AND_SURVIVE -> {
                var s = state.copy(colony = state.colony.copy(morale = if (success) 0 else 4))
                s = withPlayer(s, playerId) {
                    it.copy(
                        isBetrayer = true,
                        survivors = it.survivors.map { it.copy(isDead = false) },
                    )
                }
                s
            }
            goal.type == DowGoalType.RIVAL_MORALE -> state
            goal.type == DowGoalType.MAIN_OBJECTIVE -> setMainComplete(state, success)
            goal.type == DowGoalType.FOOD_HELD -> {
                val foodItems = DowContent.items.filter { DowSymbol.FOOD in it.symbols || it.kind == DowItemKind.FOOD }
                val ids = if (success) List(goal.target) { idx -> foodItems[idx % foodItems.size].id } else emptyList()
                setGoalStat { p -> p.copy(hand = ids) }
            }
            goal.type == DowGoalType.ZOMBIES_LOCATION -> state.copy(
                colony = state.colony.copy(
                    entranceZombies = List(6) { idx -> if (success && idx == 0) goal.target else 0 },
                ),
            )
            else -> state
        }
        // Betrayal objectives only complete on colony collapse; ensure the fixture matches that gate.
        if (objective.isBetrayal) {
            var betrayState = result.copy(colony = result.colony.copy(morale = if (success) 0 else 4))
            if (success) {
                betrayState = withPlayer(betrayState, playerId) { p ->
                    val living = p.survivors.count { !it.isDead }
                    if (living >= 2) p else p.copy(
                        survivors = p.survivors + debugSurvivor("blue", "${playerId}_betray_extra", DowBoard.COLONY_ID),
                    )
                }
            }
            result = betrayState
        }
        // Keep the main objective complete when a secret goal touches the same stat (e.g. kill counts).
        if (objective.requiresMainObjective && success) {
            result = withPlayer(result, playerId) { p ->
                val totalKills = result.players.sumOf { it.stats.zombiesKilled }
                if (totalKills < 12 && goal.type == DowGoalType.KILL_ZOMBIES) p
                else p
            }
            if (goal.type == DowGoalType.KILL_ZOMBIES) {
                val p1Kills = result.playerById(playerId)?.stats?.zombiesKilled ?: 0
                val needed = max(0, 12 - p1Kills)
                result = result.copy(
                    players = result.players.mapIndexed { idx, p ->
                        if (idx == 1) p.copy(stats = p.stats.copy(zombiesKilled = needed)) else p
                    },
                )
            }
        }
        return result
    }

    private fun countSymbols(ids: List<String>, goal: DowGoalDef): Int =
        ids.sumOf { id ->
            val item = DowContent.itemById(id) ?: return@sumOf 0
            item.symbols.count { it in goal.symbols }
        }

}
