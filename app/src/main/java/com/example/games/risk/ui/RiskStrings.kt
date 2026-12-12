package com.example.games.risk.ui

import com.example.core.theme.RiskPalette
import androidx.compose.ui.graphics.Color
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskMatchOptions
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTroopLimitMode
import com.example.games.risk.model.RiskVictoryMode

/**
 * 6 high-contrast vintage brass-and-enamel faction colors tailored for Risk: Global Conquest.
 */
val RiskFactionColors = listOf(
    RiskPalette.Crimson_FFB71C1C, // 0: Lacquer Crimson
    RiskPalette.Teal_FF1B6B52, // 1: Imperial Jade
    RiskPalette.Cobalt_FF1D5293, // 2: Admiral Cobalt
    RiskPalette.Amber_FFC98A12, // 3: Burnished Amber
    RiskPalette.Plum_FF743282, // 4: Royal Plum
    RiskPalette.Amber_FF9E5128, // 5: Copper Bronze
)

val RiskFactionNamesEn = listOf(
    "Crimson",
    "Jade",
    "Cobalt",
    "Amber",
    "Plum",
    "Copper",
)

val RiskFactionNamesFa = listOf(
    "سرخ لاکی",
    "یشمی",
    "کبالت",
    "کهربایی",
    "ارغوانی",
    "مسی",
)

fun riskFactionColor(colorIndex: Int): Color =
    RiskFactionColors[colorIndex.coerceIn(0, RiskFactionColors.lastIndex)]

fun riskFactionName(colorIndex: Int, isPersian: Boolean): String {
    val idx = colorIndex.coerceIn(0, RiskFactionNamesEn.lastIndex)
    return if (isPersian) RiskFactionNamesFa[idx] else RiskFactionNamesEn[idx]
}

/**
 * Bilingual English & Persian (RTL) copy for Risk: Global Conquest.
 */
data class RiskStringBundle(
    val isPersian: Boolean,
) {
    fun digits(value: Int): String {
        val raw = value.toString()
        if (!isPersian) return raw
        val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        return buildString(raw.length) {
            raw.forEach { ch ->
                if (ch in '0'..'9') append(persianDigits[ch - '0']) else append(ch)
            }
        }
    }

    val gameTitle: String get() = if (isPersian) "ریسک: فتح جهان" else "Risk: Global Conquest"
    val gameSubtitle: String get() = if (isPersian) "نقشه کلاسیک ۴۲ سرزمین، کارت‌های جنگی و نبردهای تاکتیکی" else "Classic 42-Territory World Map · War Cards · Tactical Dice"

    // Lobbies
    val passAndPlayTitle: String get() = if (isPersian) "اتاق نبرد (روی یک دستگاه)" else "War Room Setup (Pass & Play)"
    val nearbyLobbyTitle: String get() = if (isPersian) "اتاق نبرد نزدیک (بلوتوث / وای‌فای)" else "Nearby War Table (Local)"
    val victoryModeHeader: String get() = if (isPersian) "حالت پیروزی" else "VICTORY MODE"
    val setupStyleHeader: String get() = if (isPersian) "چیدمان آغازین نقشه" else "MAP SETUP STYLE"
    val commandersHeader: String get() = if (isPersian) "فرماندهان (۲ تا ۶ نفر)" else "COMMANDERS (2–6 PLAYERS)"
    val addCommander: String get() = if (isPersian) "افزودن فرمانده" else "Add Commander"
    val startConquest: String get() = if (isPersian) "آغاز نبرد جهانی" else "Launch Global Conquest"
    val botLabel: String get() = if (isPersian) "ربات هوشمند" else "Tactical Bot"
    val humanLabel: String get() = if (isPersian) "بازیکن" else "Human"
    val fillWithBotsHint: String get() = if (isPersian) "برای بازی تک‌نفره یا چندنفره می‌توانید ربات اضافه کنید." else "Mix human commanders and Tactical AI bots (2–6 seats)."

    fun victoryModeTitle(mode: RiskVictoryMode): String = when (mode) {
        RiskVictoryMode.WORLD_DOMINATION -> if (isPersian) "سلطه جهانی" else "World Domination"
        RiskVictoryMode.SECRET_MISSIONS -> if (isPersian) "مأموریت‌های مخفی" else "Secret Missions"
        RiskVictoryMode.REVISED_COMMAND_ROOM -> if (isPersian) "نسخه بازنگری‌شده (۲۰۰۸)" else "Revised Edition (2008)"
    }

    fun victoryModeDesc(mode: RiskVictoryMode): String = when (mode) {
        RiskVictoryMode.WORLD_DOMINATION -> if (isPersian) "همه ۴۲ سرزمین را فتح کنید یا آخرین فرمانده باشید." else "Conquer all 42 territories or be the last commander standing."
        RiskVictoryMode.SECRET_MISSIONS -> if (isPersian) "مأموریت محرمانه خود را پیش از رقیبان کامل کنید." else "Complete your private Secret Mission dossier first to win."
        RiskVictoryMode.REVISED_COMMAND_ROOM -> if (isPersian) "کارت‌های ستاره‌دار (۲★ تا ۱۰★)، شهرها، پایتخت‌ها و ۳ هدف با پاداش مخفی." else "Star cards (2★–10★), Cities, Capitals & 3 Objectives with hidden rewards."
    }

    fun setupStyleTitle(style: RiskSetupStyle): String = when (style) {
        RiskSetupStyle.AUTO_DEAL -> if (isPersian) "توزیع سریع" else "Quick Auto-Deal"
        RiskSetupStyle.MANUAL_DRAFT -> if (isPersian) "انتخاب کلاسیک" else "Classic Draft"
    }

    fun setupStyleDesc(style: RiskSetupStyle): String = when (style) {
        RiskSetupStyle.AUTO_DEAL -> if (isPersian) "سرزمین‌ها و نیروها به‌طور عادلانه تقسیم می‌شوند و نوبت ۱ فوراً آغاز می‌شود." else "Territories & starting armies are dealt evenly — jump right into Turn 1."
        RiskSetupStyle.MANUAL_DRAFT -> if (isPersian) "فرماندهان به‌نوبت سرزمین‌های خالی را انتخاب و تقویت می‌کنند." else "Take turns claiming unclaimed territories and placing starting armies."
    }

    // Phases
    fun phaseLabel(phase: RiskPhase): String = when (phase) {
        RiskPhase.SETUP_CLAIM -> if (isPersian) "انتخاب سرزمین" else "Claim Map"
        RiskPhase.SETUP_REINFORCE -> if (isPersian) "استقرار اولیه" else "Setup Troops"
        RiskPhase.SETUP_CAPITALS -> if (isPersian) "انتخاب پایتخت" else "Place Capital"
        RiskPhase.REINFORCE -> if (isPersian) "تقویت" else "Reinforce"
        RiskPhase.STARTING_MANEUVER -> if (isPersian) "مانور آغازین" else "Starting Maneuver"
        RiskPhase.ATTACK -> if (isPersian) "حمله" else "Attack"
        RiskPhase.OCCUPY -> if (isPersian) "اشغال" else "Occupy"
        RiskPhase.FORTIFY -> if (isPersian) "تجدید آرایش" else "Fortify"
        RiskPhase.PLACE_AIRFIELD -> if (isPersian) "استقرار پایگاه هوایی" else "Place Airfield"
        RiskPhase.GAME_OVER -> if (isPersian) "پایان نبرد" else "Victory"
    }

    val turnLabel: String get() = if (isPersian) "نوبت" else "Turn"
    val armiesLabel: String get() = if (isPersian) "ارتش" else "Armies"
    val territoriesLabel: String get() = if (isPersian) "سرزمین" else "Territories"
    val cardsLabel: String get() = if (isPersian) "کارت جنگی" else "War Cards"
    val missionLabel: String get() = if (isPersian) "مأموریت" else "Mission"
    val continentsLabel: String get() = if (isPersian) "قاره‌ها" else "Continents"
    val battleLogLabel: String get() = if (isPersian) "گزارش نبرد" else "War Log"
    val rulesLabel: String get() = if (isPersian) "قوانین" else "Rules"
    val zoomResetLabel: String get() = if (isPersian) "نمای کامل" else "Fit"

    // Action prompts
    val claimPrompt: String get() = if (isPersian) "یک سرزمین بی‌صاحب روی نقشه لمس کنید تا تصرف شود." else "Tap any unclaimed territory on the map to claim it."
    val setupReinforcePrompt: String get() = if (isPersian) "یکی از سرزمین‌های خود را لمس کنید تا ۱ نیرو مستقر شود." else "Tap one of your territories to deploy +1 starting army."
    val reinforcePrompt: String get() = if (isPersian) "یکی از سرزمین‌های خود را برای استقرار نیروهای جدید لمس کنید." else "Tap your territories to deploy reinforcements."
    val forcedCardTradeAlert: String get() = if (isPersian) "۵ کارت یا بیشتر دارید — پیش از ادامه یک ست مبادله کنید!" else "5+ War Cards held — trade a set before deploying!"
    val selectAttackerPrompt: String get() = if (isPersian) "سرزمین خودی با حداقل ۲ ارتش را انتخاب کنید." else "Tap an owned territory (2+ armies) to launch an attack."
    val selectTargetPrompt: String get() = if (isPersian) "اکنون یک سرزمین همسایه دشمن (خط‌چین سرخ) را لمس کنید." else "Now tap an adjacent enemy territory highlighted in crimson."
    val selectFortifyOriginPrompt: String get() = if (isPersian) "سرزمین مبدأ خودی (۲+ ارتش) را برای جابه‌جایی انتخاب کنید یا پایان دهید." else "Tap a friendly origin (2+ armies) to fortify, or finish turn."
    val selectFortifyTargetPrompt: String get() = if (isPersian) "سرزمین مقصد متصل (هایلایت یشمی) را لمس کنید." else "Tap any connected friendly territory highlighted in jade."

    // Compact 3-Step Phase Stepper + Contextual Micro-Hints
    val stepperReinforceLabel: String get() = if (isPersian) "تقویت" else "Reinforce"
    val stepperAttackLabel: String get() = if (isPersian) "حمله" else "Attack"
    val stepperFortifyLabel: String get() = if (isPersian) "تجدید" else "Fortify"

    fun contextualMicroHint(
        phase: RiskPhase,
        canLocalAct: Boolean,
        mustTradeCards: Boolean,
        hasOrigin: Boolean,
        hasTarget: Boolean,
        pendingArmies: Int,
    ): String {
        if (!canLocalAct) return waitingForCommander
        if (mustTradeCards) return forcedCardTradeAlert
        return when (phase) {
            RiskPhase.SETUP_CLAIM -> if (isPersian) "سرزمین خالی را روی نقشه لمس کنید." else "Tap any open territory on the map to claim."
            RiskPhase.SETUP_REINFORCE -> if (isPersian) "سرزمین خودی را برای +۱ ارتش لمس کنید." else "Tap your territory to station +1 starting army."
            RiskPhase.SETUP_CAPITALS -> if (isPersian) "یک سرزمین خودی را به عنوان پایتخت برگزینید." else "Tap one of your territories to establish your Capital."
            RiskPhase.REINFORCE -> when {
                pendingArmies > 0 -> if (isPersian) "روی سرزمین‌های خودی بزنید (${digits(pendingArmies)} ارتش باقی‌مانده)." else "Tap owned territories to deploy (${digits(pendingArmies)} left)."
                else -> if (isPersian) "تأیید و حمله را بزنید یا چیدمان را واگرد کنید." else "Review placements, Undo, or Confirm & Attack."
            }
            RiskPhase.STARTING_MANEUVER -> if (isPersian) "نیرو را در مرز متصل جابه‌جا کنید یا رد شوید." else "Relocate troops along connected borders or skip."
            RiskPhase.ATTACK -> when {
                !hasOrigin -> if (isPersian) "سرزمین مهاجم خودی (۲+ ارتش) را انتخاب کنید." else "Select an owned territory (2+ armies) to attack from."
                !hasTarget -> if (isPersian) "سرزمین دشمن با حاشیه سرخ را لمس کنید." else "Tap an adjacent crimson enemy territory to target."
                else -> if (isPersian) "تاس را پرتاب کنید یا حمله سریع (Blitz) بزنید." else "Roll dice volley or launch Quick-Blitz below."
            }
            RiskPhase.OCCUPY -> if (isPersian) "تعداد نیروهای پیشرو را انتخاب و تأیید کنید." else "Choose troops to advance into conquered territory."
            RiskPhase.FORTIFY -> when {
                !hasOrigin -> if (isPersian) "مبدأ خودی (۲+ ارتش) را بزنید یا پایان نوبت." else "Pick a friendly origin (2+ armies) or End Turn."
                !hasTarget -> if (isPersian) "مقصد متصل با هایلایت یشمی را لمس کنید." else "Tap a connected jade-highlighted destination."
                else -> if (isPersian) "تعداد نیرو را تنظیم و تجدید آرایش را تأیید کنید." else "Set army count and confirm Fortify to end turn."
            }
            RiskPhase.PLACE_AIRFIELD -> if (isPersian) "یک سرزمین خودی برای پایگاه هوایی انتخاب کنید." else "Tap an owned territory to build your Airfield."
            RiskPhase.GAME_OVER -> victoryTitle
        }
    }

    val deployLabel: String get() = if (isPersian) "استقرار" else "Deploy"
    val allLabel: String get() = if (isPersian) "همه" else "All"
    val tradeCardsAction: String get() = if (isPersian) "مبادله کارت‌ها" else "Trade Cards"
    val autoPickSet: String get() = if (isPersian) "انتخاب خودکار بهترین ست" else "Auto-Pick Best Set"
    val confirmTrade: String get() = if (isPersian) "تأیید مبادله" else "Trade Selected Set"
    val nextSetBonusLabel: String get() = if (isPersian) "پاداش ست بعدی" else "Next Set Bonus"
    val matchingBonusNote: String get() = if (isPersian) "اگر سرزمین روی کارت را داشته باشید، +۲ نیروی اضافه همان‌جا قرار می‌گیرد." else "Owning a territory shown on a traded card grants +2 bonus armies there."

    // Combat
    val attackDiceLabel: String get() = if (isPersian) "تاس مهاجم" else "Attack Dice"
    val rollVolleyBtn: String get() = if (isPersian) "پرتاب تاس" else "Roll Volley"
    val autoBlitzBtn: String get() = if (isPersian) "حمله سریع (Blitz)" else "Auto-Blitz"
    val endAttackBtn: String get() = if (isPersian) "پایان حمله ← تجدید آرایش" else "End Attack → Fortify"
    val occupyTitle: String get() = if (isPersian) "سرزمین فتح شد! پیشروی نیروها" else "Territory Conquered! Advance Troops"
    val confirmOccupyBtn: String get() = if (isPersian) "تأیید استقرار نیرو" else "Confirm Advance"
    val fortifyConfirmBtn: String get() = if (isPersian) "جابه‌جایی و پایان نوبت" else "Fortify & End Turn"
    val skipFortifyBtn: String get() = if (isPersian) "رد کردن و پایان نوبت" else "End Turn"
    val conqueredBanner: String get() = if (isPersian) "فتح شد!" else "CONQUERED!"
    val attackerLabel: String get() = if (isPersian) "مهاجم" else "Attacker"
    val defenderLabel: String get() = if (isPersian) "مدافع" else "Defender"
    val lossesLabel: String get() = if (isPersian) "تلفات" else "Losses"
    val minLabel: String get() = if (isPersian) "حداقل" else "Min"
    val halfLabel: String get() = if (isPersian) "نیمی" else "Half"
    val maxLabel: String get() = if (isPersian) "حداکثر" else "Max"

    // Privacy Curtain & Wait
    val passDeviceTo: String get() = if (isPersian) "دستگاه را تحویل دهید به" else "Pass Device To"
    val privacySecretNotice: String get() = if (isPersian) "کارت‌های جنگی و مأموریت مخفی تا زمان لمس دکمه پنهان می‌مانند." else "War Cards and Secret Mission dossiers remain sealed until unlocked."
    val takeCommandBtn: String get() = if (isPersian) "بله، آماده فرماندهی‌ام" else "Take Command"
    val waitingForCommander: String get() = if (isPersian) "در انتظار نوبت فرمانده..." else "Waiting for commander..."
    val botThinkingLabel: String get() = if (isPersian) "فرمانده ربات در حال طرح‌ریزی است..." else "Tactical Bot planning maneuver..."

    // Secret Mission & Rules
    val secretDossierTitle: String get() = if (isPersian) "پرونده مأموریت مخفی" else "Secret Mission Dossier"
    val worldDominationGoal: String get() = if (isPersian) "هدف: فتح هر ۴۲ سرزمین جهان یا حذف تمام فرماندهان رقیب." else "Objective: Conquer all 42 territories or eliminate every rival commander."
    val continentBonusesTitle: String get() = if (isPersian) "پاداش قاره‌ها و قواعد نبرد" else "Continent Bonuses & Field Manual"
    val escalatingLadderTitle: String get() = if (isPersian) "نردبان افزایشی کارت‌های جنگی" else "Escalating War Card Ladder"
    val escalatingLadderBody: String get() = if (isPersian) "ست‌های پی‌درپی: ۴ ← ۶ ← ۸ ← ۱۰ ← ۱۲ ← ۱۵ ← ۲۰ ← ۲۵ (+۵). داشتن ۵ کارت یا بیشتر مبادله را الزامی می‌کند." else "Consecutive sets award 4 → 6 → 8 → 10 → 12 → 15 → 20 → 25 (+5). Holding 5+ cards requires trading a set."
    val combatRulesTitle: String get() = if (isPersian) "قواعد نبرد و تاس" else "Combat & Dice Rules"
    val combatRulesBody: String get() = if (isPersian) "مهاجم ۱ تا ۳ تاس (کمتر از تعداد نیروهایش) و مدافع ۱ یا ۲ تاس می‌ریزد. تاس‌های بالاتر با هم مقایسه می‌شوند و در تساوی مدافع برنده است." else "Attacker rolls 1–3 dice (leaving ≥1 army behind); Defender rolls 1–2 dice. Highest dice are compared pairwise — ties go to the Defender."
    val closeBtn: String get() = if (isPersian) "بستن" else "Close"

    // Victory Ceremony
    val victoryTitle: String get() = if (isPersian) "پیروزی بزرگ جهانی!" else "Global Victory!"
    val standingsHeader: String get() = if (isPersian) "رده‌بندی فرماندهان" else "Final Standings"
    val rematchBtn: String get() = if (isPersian) "نبرد دوباره" else "Rematch"
    val exitToHubBtn: String get() = if (isPersian) "بازگشت به تالار" else "Return to GuildHall"
    val eliminatedTag: String get() = if (isPersian) "حذف‌شده" else "Eliminated"

    // Collapsible History Log
    val historyLogTitle: String get() = if (isPersian) "تاریخچه نبرد" else "War Chronicle"
    val expandHistoryLabel: String get() = if (isPersian) "باز کردن تاریخچه" else "Expand History"
    val collapseHistoryLabel: String get() = if (isPersian) "بستن تاریخچه" else "Collapse History"
    val filterAllLabel: String get() = if (isPersian) "همه" else "All"
    val filterBattlesLabel: String get() = if (isPersian) "نبردها" else "Battles"
    val filterReinforceLabel: String get() = if (isPersian) "تقویت" else "Reinforce"
    val filterMovesLabel: String get() = if (isPersian) "جابه‌جایی" else "Moves"
    val emptyHistoryLabel: String get() = if (isPersian) "هنوز رویدادی در این دسته ثبت نشده است." else "No events recorded in this category yet."

    // Custom Dice Roller (Manual Input + Quick-Blitz)
    val diceRollerTitle: String get() = if (isPersian) "تاس‌انداز تاکتیکی" else "Tactical Dice Tray"
    val digitalRollMode: String get() = if (isPersian) "پرتاب دیجیتال" else "Digital Roll"
    val manualInputMode: String get() = if (isPersian) "ورود دستی تاس" else "Manual Input"
    val tapDieToCycleHint: String get() = if (isPersian) "برای تغییر عدد هر تاس (۱ تا ۶) رویش بزنید" else "Tap any die to cycle 1–6 or pick face below"
    val resolveManualRollBtn: String get() = if (isPersian) "ثبت و حل نبرد" else "Resolve Dice"
    val quickBlitzBtn: String get() = if (isPersian) "حمله سریع" else "Quick-Blitz"
    val keepArmiesLabel: String get() = if (isPersian) "حفظ نیرو" else "Keep"
    val defenderDiceLabel: String get() = if (isPersian) "تاس مدافع" else "Defender Dice"
    val dicePreviewHeader: String get() = if (isPersian) "تاس‌های نبرد" else "Combat Dice"
    fun rolledKeepSummary(rolled: Int, kept: Int): String =
        if (isPersian) "${digits(rolled)} ← ${digits(kept)} برتر" else "${digits(rolled)} → top ${digits(kept)}"
    val onlineFairRngNote: String get() = if (isPersian) "تاس دیجیتال منصفانه در بازی آنلاین" else "Fair digital dice active online"

    // Reinforcement Undo & Confirm
    val undoReinforceBtn: String get() = if (isPersian) "واگرد" else "Undo"
    val resetReinforceBtn: String get() = if (isPersian) "بازنشانی" else "Reset"
    val finalizeReinforceBtn: String get() = if (isPersian) "تأیید و حمله" else "Confirm & Attack"
    val readyToFinalizePrompt: String get() = if (isPersian) "همه نیروها مستقر شدند — بازبینی، واگرد یا آغاز حمله!" else "All armies deployed — review, Undo, or confirm to Attack!"

    // Map Visual Data Layer & Auto-Zoom
    val dataLayerFlagsLabel: String get() = if (isPersian) "پرچم‌ها" else "Flags"
    val dataLayerCompactLabel: String get() = if (isPersian) "ساده" else "Clean"
    val autoZoomLabel: String get() = if (isPersian) "زوم خودکار" else "Auto-Zoom"
    val autoZoomOnContentDesc: String get() = if (isPersian) "زوم خودکار فعال" else "Auto-Zoom On"
    val autoZoomOffContentDesc: String get() = if (isPersian) "زوم خودکار غیرفعال" else "Auto-Zoom Off"
    val rivalDiceLabel: String get() = if (isPersian) "تاس حریف" else "Rival Dice"
    val rivalDiceOnDesc: String get() = if (isPersian) "نمایش تاس سایر بازیکنان فعال" else "Show Other Players' Dice: On"
    val rivalDiceOffDesc: String get() = if (isPersian) "نمایش تاس سایر بازیکنان غیرفعال" else "Show Other Players' Dice: Off"

    // Battle Animation Overlay
    val battleManualBadge: String get() = if (isPersian) "تاس دستی" else "MANUAL DICE"
    val battleVolleyBadge: String get() = if (isPersian) "نبرد تاکتیکی" else "VOLLEY CLASH"
    val battleBlitzBadge: String get() = if (isPersian) "حمله سریع" else "QUICK-BLITZ"
    val roundsLabel: String get() = if (isPersian) "دور" else "rounds"
    val tapToDismissLabel: String get() = if (isPersian) "برای بستن لمس کنید" else "Tap to continue"
    val diceRollingStatus: String get() = if (isPersian) "در حال پرتاب تاس‌ها..." else "Rolling dice..."
    val diceResolvingBattleStatus: String get() = if (isPersian) "اجرای نبرد روی نقشه..." else "Resolving battle..."
    val diceTapToResolveHint: String get() = if (isPersian) "لمس برای اجرای فوری" else "Tap to resolve now"

    // Revised Edition Quick-Roll Simulation
    val quickRollSimTitle: String get() = if (isPersian) "شبیه‌سازی پرتاب سریع" else "Quick-Roll Simulation"
    val quickRollUntilEndLabel: String get() = if (isPersian) "تا فتح یا اتمام نیرو" else "Until Dominate / Out"
    val quickRollCustomLabel: String get() = if (isPersian) "تعداد پرتاب دلخواه" else "Roll Count"
    val quickRollUnlimitedShort: String get() = if (isPersian) "تا پایان" else "∞"
    fun quickRollCtaLabel(maxRounds: Int?): String = when {
        maxRounds == null -> if (isPersian) "سریع · تا پایان" else "Quick · ∞"
        else -> if (isPersian) "سریع · ${digits(maxRounds)}×" else "Quick · ${digits(maxRounds)}×"
    }
    fun quickRollVolleyProgress(current: Int, total: Int, isUnlimited: Boolean): String = if (isPersian) {
        if (isUnlimited) "دور ${digits(current)} از ${digits(total)}" else "پرتاب ${digits(current)} از ${digits(total)}"
    } else {
        if (isUnlimited) "Roll ${digits(current)} / ${digits(total)}" else "Roll ${digits(current)} / ${digits(total)}"
    }
    val quickRollOutOfTroopsBanner: String get() = if (isPersian) "نیروی مهاجم تمام شد" else "No Attacking Troops Left"
    val quickRollGarrisonFloorBanner: String get() = if (isPersian) "توقف در حد نصاب پادگان" else "Garrison Floor Reached"
    fun quickRollCompletedRollsBanner(rounds: Int, target: Int): String =
        if (isPersian) "${digits(rounds)} از ${digits(target)} پرتاب شبیه‌سازی شد"
        else "Simulated ${digits(rounds)} of ${digits(target)} Rolls"
    val quickRollTapSkipHint: String get() = if (isPersian) "لمس برای رد کردن" else "Tap to skip"

    // Attack primary CTA
    val attackPrimaryBtn: String get() = if (isPersian) "حمله (پرتاب تاس)" else "Attack · Roll Volley"
    val diceOptionsHeader: String get() = if (isPersian) "تنظیمات حمله" else "Attack Options"

    // Bot Difficulty (Global & Per-Seat)
    val botDifficultyHeader: String get() = if (isPersian) "سطح هوش ربات‌ها" else "BOT DIFFICULTY"
    val botDifficultyMatchDefault: String get() = if (isPersian) "پیش‌فرض اتاق" else "Match Default"
    fun botDifficultyLabel(difficulty: com.example.games.risk.model.RiskBotDifficulty): String =
        difficulty.title(isPersian)
    fun botDifficultyOverrideLabel(raw: String?, fallback: com.example.games.risk.model.RiskBotDifficulty): String {
        return if (raw == null) {
            "${botDifficultyMatchDefault} (${fallback.title(isPersian)})"
        } else {
            com.example.games.risk.model.RiskBotDifficulty.fromNameSafe(raw).title(isPersian)
        }
    }

    // Commanders Roster, 1:30 Reconnect Grace, Kick-to-Bot & Seat Reclaim
    val commandersRosterBtn: String get() = if (isPersian) "فرماندهان" else "Players"
    val commandersRosterTitle: String get() = if (isPersian) "فهرست فرماندهان نبرد" else "Commanders Roster"
    val hostBadgeLabel: String get() = if (isPersian) "میزبان" else "Host"
    val connectedTag: String get() = if (isPersian) "متصل" else "Online"
    val reconnectingLabel: String get() = if (isPersian) "در حال اتصال مجدد" else "Reconnecting"
    val replaceWithBotBtn: String get() = if (isPersian) "جایگزینی با ربات" else "Replace w/ Bot"
    val replaceWithBotConfirmTitle: String get() = if (isPersian) "جایگزینی بازیکن با ربات؟" else "Replace Commander with Bot?"
    fun replaceWithBotConfirmBody(name: String, diff: com.example.games.risk.model.RiskBotDifficulty): String =
        if (isPersian) "«$name» از فرماندهی کنار گذاشته می‌شود و یک ربات (${diff.titleFa}) جای او بازی را ادامه می‌دهد. در صورت بازگشت، می‌تواند صندلی خود را پس بگیرد."
        else "$name will be kicked from active control and replaced by a ${diff.titleEn} Bot. If they return, they can reclaim their seat."
    val confirmKickBtn: String get() = if (isPersian) "جایگزین شود" else "Replace with Bot"
    val cancelBtn: String get() = if (isPersian) "انصراف" else "Cancel"
    val reclaimSeatBtn: String get() = if (isPersian) "بازپس‌گیری صندلی" else "Reclaim Seat"
    val reclaimSeatBannerTitle: String get() = if (isPersian) "ربات موقتاً جای شما بازی می‌کند" else "A Bot Is Holding Your Seat"
    val reclaimSeatBannerBody: String get() = if (isPersian) "برای بازگشت به فرماندهی ارتش خود دکمه زیر را لمس کنید." else "Tap to take back command of your armies immediately."
    val replacedByBotTimeoutTag: String get() = if (isPersian) "ربات (قطع اتصال)" else "Bot (Timed Out)"
    val replacedByBotHostTag: String get() = if (isPersian) "ربات (توسط میزبان)" else "Bot (Replaced)"
    fun formatCountdownMmSs(remainingMs: Long): String {
        val totalSec = ((remainingMs + 999L) / 1000L).coerceAtLeast(0L)
        val min = (totalSec / 60L).toInt()
        val sec = (totalSec % 60L).toInt()
        val mm = digits(min).padStart(2, if (isPersian) '۰' else '0')
        val ss = digits(sec).padStart(2, if (isPersian) '۰' else '0')
        return "$mm:$ss"
    }

    // Revised Edition (2008) — Objectives, Hidden Rewards, Cities, Capitals, Airfields & Star Cards
    val objectivesLabel: String get() = if (isPersian) "اهداف" else "Objectives"
    val objectivesBoardTitle: String get() = if (isPersian) "تابلوی اهداف و پاداش‌های مخفی" else "Command Room Objectives"
    val minorObjectivesHeader: String get() = if (isPersian) "اهداف فرعی (۴)" else "MINOR OBJECTIVES (4)"
    val majorObjectivesHeader: String get() = if (isPersian) "اهداف اصلی (۴)" else "MAJOR OBJECTIVES (4)"
    val rivalsObjectivesSummaryTitle: String get() = if (isPersian) "اهداف سایر فرماندهان" else "Rivals' Objectives"
    fun objectivesClaimedTotalBadge(claimed: Int, total: Int): String =
        if (isPersian) "${digits(claimed)} از ${digits(total)} تکمیل‌شده"
        else "${digits(claimed)}/${digits(total)} Claimed"
    fun activeObjectivesClosestFirstHeader(count: Int): String =
        if (isPersian) "اهداف فعال — نزدیک‌ترین‌ها در ابتدا (${digits(count)})"
        else "ACTIVE OBJECTIVES — CLOSEST FIRST (${digits(count)})"
    fun claimedObjectivesHeader(count: Int): String =
        if (isPersian) "اهداف تکمیل‌شده (${digits(count)})"
        else "CLAIMED OBJECTIVES (${digits(count)})"
    val closestObjectiveTag: String get() = if (isPersian) "نزدیک‌ترین" else "CLOSEST"
    val readyToClaimTag: String get() = if (isPersian) "آماده ثبت" else "READY"
    val hiddenRewardLabel: String get() = if (isPersian) "پاداش مخفی — پس از تکمیل آشکار می‌شود" else "Hidden Reward — Revealed on Claim"
    val claimObjectiveBtn: String get() = if (isPersian) "ثبت هدف و افشای پاداش" else "Claim & Reveal Reward"
    val claimedByLabel: String get() = if (isPersian) "تصرف‌شده توسط" else "Claimed by"
    val objectiveLimitPerTurnNote: String get() = if (isPersian) "در هر نوبت حداکثر ۱ هدف قابل ثبت است. برای پیروزی، ۳ هدف + کنترل پایتخت خود لازم است." else "Claim up to 1 Objective per turn. Win by claiming 3 Objectives while holding your Home Capital."
    val homeCapitalHeldTag: String get() = if (isPersian) "پایتخت در کنترل شماست" else "Home Capital Held"
    val homeCapitalLostTag: String get() = if (isPersian) "پایتخت سقوط کرده! برای پیروزی پس بگیرید" else "Home Capital Lost! Reclaim to Win"
    val rewardRevealedTitle: String get() = if (isPersian) "پاداش مخفی آشکار شد!" else "Hidden Reward Revealed!"
    val rewardContinueBtn: String get() = if (isPersian) "ادامه نبرد" else "Continue"
    val setupCapitalPrompt: String get() = if (isPersian) "یکی از سرزمین‌های غیرشهری خود را به‌عنوان پایتخت (HQ) انتخاب کنید. پایتخت با حداکثر ۳ تاس دفاع می‌کند و معادل یک سرزمین اضافه نیرو می‌دهد." else "Tap one of your non-city territories to establish your Home Capital (HQ). Capitals defend with up to 3 dice and count double for reinforcements."
    val placeMinorAirfieldPrompt: String get() = if (isPersian) "سرزمین خودی را برای استقرار پایگاه هوایی دفاعی لمس کنید (+۱ به بالاترین تاس دفاع در همان سرزمین و همسایه‌ها)." else "Tap one of your territories to deploy your Minor Defense Airfield (+1 to highest Defense die there & adjacent)."
    val placeMajorAirfieldPrompt: String get() = if (isPersian) "سرزمین خودی را برای استقرار پایگاه هوایی فرماندهی لمس کنید (+۱ به بالاترین تاس حمله و دفاع در همان سرزمین و همسایه‌ها)." else "Tap one of your territories to deploy your Major Command Airfield (+1 to highest Attack & Defense die there & adjacent)."
    val startingManeuverPrompt: String get() = if (isPersian) "پاداش مانور آغازین فعال است! پیش از حمله یک جابه‌جایی رایگان بین سرزمین‌های متصل انجام دهید یا رد کنید." else "Starting Maneuver active! Move troops along connected friendly territories before Attack, or skip."
    val confirmStartingManeuverBtn: String get() = if (isPersian) "تأیید مانور و آغاز حمله" else "Move & Begin Attack"
    val skipStartingManeuverBtn: String get() = if (isPersian) "رد کردن ← مرحله حمله" else "Skip → Attack"
    val fortifyContinueBtn: String get() = if (isPersian) "جابه‌جایی (۱ باقی‌مانده)" else "Fortify (1 Move Left)"
    val revisedSetupNote: String get() = if (isPersian) "در نسخه ۲۰۰۸، نقشه و ۱۲ شهر به‌طور متعادل توزیع می‌شوند و سپس هر فرمانده پایتخت خود را انتخاب می‌کند." else "Revised Edition auto-deals the map & 12 balanced Cities, then each commander picks their Home Capital."
    val starCardsTitle: String get() = if (isPersian) "کارت‌های ستاره‌دار" else "Star War Cards"
    val starCardsRuleNote: String get() = if (isPersian) "تعداد ستاره‌ها نیرو می‌دهد (بدون سقف ۵ کارت و بدون پاداش سرزمین). هر ترکیبی از ۲★ تا ۱۰★ را می‌توانید مبادله کنید." else "Only Star totals count (no 5-card limit, no territory match bonus). Trade any combination summing 2★ to 10★."
    val starPayoutChartLabel: String get() = if (isPersian) "جدول ستاره: ۲★=۲ · ۳★=۴ · ۴★=۷ · ۵★=۱۰ · ۶★=۱۳ · ۷★=۱۷ · ۸★=۲۱ · ۹★=۲۵ · ۱۰★=۳۰" else "Stars: 2★=2 · 3★=4 · 4★=7 · 5★=10 · 6★=13 · 7★=17 · 8★=21 · 9★=25 · 10★=30"
    val autoPickStarsBtn: String get() = if (isPersian) "بهترین ترکیب ستاره" else "Best Star Trade"
    fun tradeStarsCta(stars: Int, troops: Int): String =
        if (isPersian) "مبادله ${digits(stars)}★ ← +${digits(troops)} ارتش"
        else "Trade ${digits(stars)}★ → +${digits(troops)} Armies"
    val cityBadgeLabel: String get() = if (isPersian) "شهر" else "City"
    val capitalBadgeLabel: String get() = if (isPersian) "پایتخت" else "Capital"
    val majorAirfieldBadgeLabel: String get() = if (isPersian) "پایگاه فرماندهی (+۱ حمله/دفاع)" else "Command Airfield (+1 Atk/Def)"
    val minorAirfieldBadgeLabel: String get() = if (isPersian) "پایگاه دفاعی (+۱ دفاع)" else "Defense Airfield (+1 Def)"
    val citiesAndCapitalsLabel: String get() = if (isPersian) "شهرها و پایتخت‌ها" else "Cities & Capitals"
    val activeRewardsLabel: String get() = if (isPersian) "پاداش‌های فعال" else "Active Rewards"
    val revisedRulesTitle: String get() = if (isPersian) "قواعد نسخه بازنگری‌شده (۲۰۰۸)" else "Revised Edition (2008) Rules"
    val revisedRulesBody: String get() = if (isPersian) "• تقویت نوبتی: حداکثر ۳ یا (تعداد سرزمین‌ها + شهرها + پایتخت‌ها) ÷ ۳ + پاداش قاره‌ها.\n• کارت‌های ستاره‌دار: ۱۴ کارت ۲★ و ۲۸ کارت ۱★ (بدون سقف ۵ کارت). مبادله ۲★ تا ۱۰★ بین ۲ تا ۳۰ ارتش می‌دهد.\n• پایتخت: با ۳+ ارتش، تا ۳ تاس دفاع می‌ریزد (۲ تاس بالاتر نگه داشته می‌شود).\n• اهداف و پاداش‌های مخفی: ۴ هدف فرعی و ۴ هدف اصلی مشترک؛ هر هدف یک پاداش مخفی دارد (پایگاه هوایی، تاس اضافه، مانور، کارت تضمینی یا +۲ نیرو). اولین فرمانده با ۳ هدف + حفظ پایتخت خود برنده است!" else "• Reinforcements: max(3, (Territories + Cities + Capitals) ÷ 3) + Continent Bonuses.\n• Star Cards: 14×2★ & 28×1★ deck (no 5-card cap). Trade any 2★–10★ combo for +2 to +30 armies.\n• Capitals: Defend with up to 3 dice when garrisoned by 3+ armies (keep highest 2).\n• Objectives & Hidden Rewards: 4 Minor + 4 Major shared objectives, each hiding a permanent Reward (Airfields, Bonus Dice, Extra Maneuvers, Guaranteed Card, or +2 Troops). First to 3 Objectives while holding their Home Capital wins!"

    // Map Options Floating Popover (Benchmarked Map Layers Control)
    val mapOptionsTitle: String get() = if (isPersian) "تنظیمات نقشه" else "Map Options"
    val mapOptionsBtnDesc: String get() = if (isPersian) "باز کردن تنظیمات نقشه" else "Open map options"
    val autoZoomTitle: String get() = if (isPersian) "زوم خودکار نبرد" else "Auto-Zoom"
    val autoZoomSubtitle: String get() = if (isPersian) "تمرکز روی حمله شما و رقبا" else "Focus on active attacks"
    val territoryFlagsTitle: String get() = if (isPersian) "پرچم سرزمین‌ها" else "Territory Flags"
    val territoryFlagsSubtitle: String get() = if (isPersian) "نمایش پرچم و راهنمای جناح‌ها" else "Show faction flags & legend"
    val rivalDiceTitle: String get() = if (isPersian) "تاس رقیبان" else "Rival Dice Rolls"
    val rivalDiceSubtitle: String get() = if (isPersian) "نمایش تاس نبرد سایر بازیکنان" else "Watch opponents' battle dice"
    val resetMapViewBtn: String get() = if (isPersian) "بازنشانی نمای نقشه" else "Reset Map View"
    val mapAtFullViewLabel: String get() = if (isPersian) "نمای کامل" else "Full View"

    // Nearby In-Match Reconnect Banner
    val nearbyLostConnectionTitle: String get() = if (isPersian) "اتصال به میزبان قطع شد" else "Connection to Host Lost"
    val nearbyLostConnectionSubtitle: String get() = if (isPersian) "برای بازپس‌گیری صندلی خود دوباره متصل شوید" else "Tap to rejoin your exact seat without duplicating"
    val nearbyReconnectBtn: String get() = if (isPersian) "اتصال مجدد" else "Reconnect"
    val nearbyReconnectingLabel: String get() = if (isPersian) "در حال یافتن میزبان..." else "Searching for host..."

    // Enemy Territory Charge / Fortify Visual Alerts
    val enemyChargingTag: String get() = if (isPersian) "تقویت نیرو" else "CHARGING"
    val enemyFortifyingTag: String get() = if (isPersian) "انتقال نیرو" else "FORTIFYING"

    fun enemyChargingBanner(playerName: String, territoryName: String, added: Int, totalArmies: Int): String =
        if (isPersian) "$playerName: +${digits(added)} در $territoryName (${digits(totalArmies)})"
        else "$playerName +${digits(added)} → $territoryName (${digits(totalArmies)})"

    fun enemyFortifyingBanner(playerName: String, fromName: String, toName: String, moved: Int): String =
        if (isPersian) "$playerName (+${digits(moved)}): $fromName ← $toName"
        else "$playerName +${digits(moved)}: $fromName → $toName"

    // Tutorial
    val tutorialTitle: String get() = if (isPersian) "آموزش تعاملی ریسک" else "Risk Field Training"
    val tutorialNext: String get() = if (isPersian) "گام بعدی" else "Next Briefing"
    val tutorialPrev: String get() = if (isPersian) "قبلی" else "Previous"
    val tutorialFinish: String get() = if (isPersian) "تکمیل آموزش و بازگشت" else "Complete Briefing"
    val exitActionDesc: String get() = if (isPersian) "خروج" else "Exit"
    val soundToggleDesc: String get() = if (isPersian) "صدا" else "Sound"
    val roomChatActionDesc: String get() = if (isPersian) "گفتگوی اتاق" else "Room Chat"
    val zoomInDesc: String get() = if (isPersian) "بزرگ‌نمایی" else "Zoom In"
    val zoomOutDesc: String get() = if (isPersian) "کوچک‌نمایی" else "Zoom Out"
    val vsLabel: String get() = if (isPersian) "در برابر" else "VS"
    val vsCompactLabel: String get() = if (isPersian) "ب" else "VS"
    fun turnPrefix(turn: Int): String = if (isPersian) "ن${digits(turn)}" else "T${digits(turn)}"

    // Unified Game Options Panel (Match Rules, Static 2008 Setup, Troop Supply Limit & Prep)
    val matchOptionsHeader: String get() = if (isPersian) "تنظیمات بازی" else "GAME OPTIONS"
    val optionsSummaryLabel: String get() = if (isPersian) "خلاصه قوانین" else "Ruleset Summary"
    val hostReadOnlyOptionsNote: String get() = if (isPersian) "میزبان قوانین مسابقه را تنظیم می‌کند — همگام‌سازی زنده" else "Host controls match rules — synced live to all commanders"
    val mapDeploymentHeader: String get() = if (isPersian) "چیدمان نقشه ۲۰۰۸" else "2008 MAP DEPLOYMENT"
    val revisedDeploymentBalancedTitle: String get() = if (isPersian) "تصادفی متعادل" else "Balanced Random"
    val revisedDeploymentBalancedDesc: String get() = if (isPersian) "۱۲ شهر متعادل، ۸ هدف تصادفی و انتخاب پایتخت توسط بازیکنان." else "12 balanced Cities, 8 Objectives & manual Home Capital placement."
    val revisedDeploymentStaticTitle: String get() = if (isPersian) "چیدمان ثابت ۲۰۰۸ (رسمی)" else "Official 2008 Static Setup"
    val revisedDeploymentStaticDesc: String get() = if (isPersian) "آرایش دقیق دفترچه برای ۳ تا ۵ نفر؛ ۱۵ شهر، پایتخت و کارت‌های آغازین از پیش مستقر." else "Exact Hasbro rulebook map for 3–5 players, 15 Cities & pre-placed Capitals."
    val staticSetupRequires3To5Hint: String get() = if (isPersian) "چیدمان رسمی برای ۳ تا ۵ نفر است؛ با ۲ یا ۶ بازیکن به‌طور خودکار توزیع تصادفی متعادل اجرا می‌شود." else "Official chart is defined for 3–5 commanders; 2 or 6 players use Balanced Random."
    val staticSetupShortTag: String get() = if (isPersian) "ثابت ۲۰۰۸" else "2008 Static"
    val randomSetupShortTag: String get() = if (isPersian) "تصادفی متعادل" else "Balanced Random"
    val prepOptionSectionHeader: String get() = if (isPersian) "تدارکات پیش از نبرد" else "PRE-MATCH PREPARATION"
    val prepOnShortTag: String get() = if (isPersian) "تمرین تاس روشن" else "Dice Prep On"
    val prepOffShortTag: String get() = if (isPersian) "شروع مستقیم" else "Instant Start"

    // Troop Supply Limit
    val troopLimitHeader: String get() = if (isPersian) "محدودیت تعداد نیرو" else "TROOP SUPPLY LIMIT"
    val troopLimitSubnote: String get() = if (isPersian) "حداکثر مهره ارتش مجاز برای هر رنگ" else "Maximum army pieces allowed per color"

    fun troopLimitTitle(mode: RiskTroopLimitMode): String = when (mode) {
        RiskTroopLimitMode.UNLIMITED -> if (isPersian) "نامحدود" else "Unlimited"
        RiskTroopLimitMode.OFFICIAL_REVISED_80 -> if (isPersian) "رسمی ۲۰۰۸ (${digits(80)})" else "Revised (${digits(80)})"
        RiskTroopLimitMode.OFFICIAL_CLASSIC_180 -> if (isPersian) "کلاسیک (${digits(180)})" else "Classic (${digits(180)})"
    }

    fun troopLimitDesc(mode: RiskTroopLimitMode): String = when (mode) {
        RiskTroopLimitMode.UNLIMITED -> if (isPersian) "بدون سقف نیرو برای هر رنگ — ارتش‌ها آزادانه افزایش می‌یابند." else "No army cap per color — unlimited reinforcement scaling."
        RiskTroopLimitMode.OFFICIAL_REVISED_80 -> if (isPersian) "سقف جعبه ۲۰۰۸ (۳۵ مهره تکی + ۱۵ مهره سه‌تایی = ${digits(80)} نیرو برای هر رنگ)." else "Official 2008 box supply cap (${digits(80)} armies max per color)."
        RiskTroopLimitMode.OFFICIAL_CLASSIC_180 -> if (isPersian) "سقف جعبه کلاسیک (${digits(180)} نیرو برای هر رنگ)." else "Official Classic box supply cap (${digits(180)} armies max per color)."
    }

    fun troopLimitShortTag(mode: RiskTroopLimitMode): String = when (mode) {
        RiskTroopLimitMode.UNLIMITED -> if (isPersian) "نامحدود" else "Unlimited"
        RiskTroopLimitMode.OFFICIAL_REVISED_80 -> if (isPersian) "سقف ${digits(80)}/رنگ" else "Cap ${digits(80)}/Color"
        RiskTroopLimitMode.OFFICIAL_CLASSIC_180 -> if (isPersian) "سقف ${digits(180)}/رنگ" else "Cap ${digits(180)}/Color"
    }

    // In-Match Troop Supply HUD
    fun supplyPillLabel(deployed: Int, limit: Int): String =
        if (isPersian) "سقف ${digits(deployed)}/${digits(limit)}"
        else "Supply ${digits(deployed)}/${digits(limit)}"

    fun supplyAtLimitWarning(limit: Int): String =
        if (isPersian) "سقف ${digits(limit)} نیرو پر شده — تا زمانی که نیرویی از دست ندهید ارتش جدیدی دریافت نمی‌کنید."
        else "Troop supply cap (${digits(limit)}) reached — lose armies before deploying more."

    fun supplyRemainingLabel(remaining: Int, limit: Int): String =
        if (isPersian) "ظرفیت ارتش باقی‌مانده: ${digits(remaining)} از ${digits(limit)}"
        else "Supply capacity left: ${digits(remaining)} / ${digits(limit)}"

    fun setupShortSummary(options: RiskMatchOptions): List<String> {
        val safe = options.normalized()
        val setupTag = if (safe.victoryMode == RiskVictoryMode.REVISED_COMMAND_ROOM) {
            if (safe.revisedStaticSetup) staticSetupShortTag else randomSetupShortTag
        } else {
            setupStyleTitle(safe.setupStyle)
        }
        return listOf(
            victoryModeTitle(safe.victoryMode),
            setupTag,
            troopLimitShortTag(safe.troopLimitMode),
            botDifficultyLabel(safe.botDifficulty),
            if (safe.preparationStageEnabled) prepOnShortTag else prepOffShortTag,
        )
    }
}
