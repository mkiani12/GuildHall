package com.example.games.risk.ui

import androidx.compose.ui.graphics.Color
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskVictoryMode

/**
 * 6 high-contrast vintage brass-and-enamel faction colors tailored for Risk: Global Conquest.
 */
val RiskFactionColors = listOf(
    Color(0xFFB71C1C), // 0: Lacquer Crimson
    Color(0xFF1B6B52), // 1: Imperial Jade
    Color(0xFF1D5293), // 2: Admiral Cobalt
    Color(0xFFC98A12), // 3: Burnished Amber
    Color(0xFF743282), // 4: Royal Plum
    Color(0xFF9E5128), // 5: Copper Bronze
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
    }

    fun victoryModeDesc(mode: RiskVictoryMode): String = when (mode) {
        RiskVictoryMode.WORLD_DOMINATION -> if (isPersian) "همه ۴۲ سرزمین را فتح کنید یا آخرین فرمانده باشید." else "Conquer all 42 territories or be the last commander standing."
        RiskVictoryMode.SECRET_MISSIONS -> if (isPersian) "مأموریت محرمانه خود را پیش از رقیبان کامل کنید." else "Complete your private Secret Mission dossier first to win."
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
        RiskPhase.REINFORCE -> if (isPersian) "تقویت" else "Reinforce"
        RiskPhase.ATTACK -> if (isPersian) "حمله" else "Attack"
        RiskPhase.OCCUPY -> if (isPersian) "اشغال" else "Occupy"
        RiskPhase.FORTIFY -> if (isPersian) "تجدید آرایش" else "Fortify"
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
    val onlineFairRngNote: String get() = if (isPersian) "تاس دیجیتال منصفانه در بازی آنلاین" else "Fair digital dice active online"

    // Reinforcement Undo & Confirm
    val undoReinforceBtn: String get() = if (isPersian) "واگرد" else "Undo"
    val resetReinforceBtn: String get() = if (isPersian) "بازنشانی" else "Reset"
    val finalizeReinforceBtn: String get() = if (isPersian) "تأیید و حمله" else "Confirm & Attack"
    val readyToFinalizePrompt: String get() = if (isPersian) "همه نیروها مستقر شدند — بازبینی، واگرد یا آغاز حمله!" else "All armies deployed — review, Undo, or confirm to Attack!"

    // Map Visual Data Layer
    val dataLayerFlagsLabel: String get() = if (isPersian) "پرچم‌ها" else "Flags"
    val dataLayerCompactLabel: String get() = if (isPersian) "ساده" else "Clean"

    // Battle Animation Overlay
    val battleManualBadge: String get() = if (isPersian) "تاس دستی" else "MANUAL DICE"
    val battleVolleyBadge: String get() = if (isPersian) "نبرد تاکتیکی" else "VOLLEY CLASH"
    val battleBlitzBadge: String get() = if (isPersian) "حمله سریع" else "QUICK-BLITZ"
    val roundsLabel: String get() = if (isPersian) "دور" else "rounds"
    val tapToDismissLabel: String get() = if (isPersian) "برای بستن لمس کنید" else "Tap to continue"
    val diceRollingStatus: String get() = if (isPersian) "در حال پرتاب تاس‌ها..." else "Rolling dice..."
    val diceResolvingBattleStatus: String get() = if (isPersian) "اجرای نبرد روی نقشه..." else "Resolving battle..."
    val diceTapToResolveHint: String get() = if (isPersian) "لمس برای اجرای فوری" else "Tap to resolve now"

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

    // Tutorial
    val tutorialTitle: String get() = if (isPersian) "آموزش تعاملی ریسک" else "Risk Field Training"
    val tutorialNext: String get() = if (isPersian) "گام بعدی" else "Next Briefing"
    val tutorialPrev: String get() = if (isPersian) "قبلی" else "Previous"
    val tutorialFinish: String get() = if (isPersian) "تکمیل آموزش و بازگشت" else "Complete Briefing"
}
