package com.example.games.wingspan.ui

import com.example.games.wingspan.model.BirdCard
import com.example.games.wingspan.model.BirdPower
import com.example.games.wingspan.model.BonusCard
import com.example.games.wingspan.model.BonusCategory
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.GoalScoringMode
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.NestType
import com.example.games.wingspan.model.PowerEffect
import com.example.games.wingspan.model.PowerTrigger
import com.example.games.wingspan.model.RoundGoalType
import com.example.games.wingspan.model.WingspanExpansion

/** Bilingual copy for the Wingspan module. Bird species names stay in English (scientific common names). */
class WingspanStrings(val isPersian: Boolean) {
    fun t(en: String, fa: String): String = if (isPersian) fa else en

    fun digits(value: Any): String {
        val raw = value.toString()
        if (!isPersian) return raw
        val fa = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        return buildString { raw.forEach { c -> append(if (c in '0'..'9') fa[c - '0'] else c) } }
    }

    fun food(type: FoodType): String = when (type) {
        FoodType.INVERTEBRATE -> t("Invertebrate", "بی‌مهره")
        FoodType.SEED -> t("Seed", "دانه")
        FoodType.FISH -> t("Fish", "ماهی")
        FoodType.FRUIT -> t("Fruit", "میوه")
        FoodType.RODENT -> t("Rodent", "جوندگان")
        FoodType.NECTAR -> t("Nectar", "شهد")
    }

    fun foodShort(type: FoodType): String = when (type) {
        FoodType.INVERTEBRATE -> t("Worm", "کرم")
        FoodType.SEED -> t("Seed", "دانه")
        FoodType.FISH -> t("Fish", "ماهی")
        FoodType.FRUIT -> t("Fruit", "میوه")
        FoodType.RODENT -> t("Rodent", "جونده")
        FoodType.NECTAR -> t("Nectar", "شهد")
    }

    fun habitat(h: Habitat): String = when (h) {
        Habitat.FOREST -> t("Forest", "جنگل")
        Habitat.GRASSLAND -> t("Grassland", "چمنزار")
        Habitat.WETLAND -> t("Wetland", "تالاب")
    }

    fun habitatAction(h: Habitat): String = when (h) {
        Habitat.FOREST -> t("Gain Food", "گرفتن غذا")
        Habitat.GRASSLAND -> t("Lay Eggs", "تخم‌گذاری")
        Habitat.WETLAND -> t("Draw Cards", "کشیدن کارت")
    }

    fun habitatActionShort(h: Habitat): String = when (h) {
        Habitat.FOREST -> t("Food", "غذا")
        Habitat.GRASSLAND -> t("Eggs", "تخم")
        Habitat.WETLAND -> t("Cards", "کارت")
    }

    fun nest(n: NestType): String = when (n) {
        NestType.BOWL -> t("Bowl", "کاسه‌ای")
        NestType.CAVITY -> t("Cavity", "حفره‌ای")
        NestType.GROUND -> t("Ground", "زمینی")
        NestType.PLATFORM -> t("Platform", "سکویی")
        NestType.STAR -> t("Star", "ستاره‌ای")
    }

    fun expansion(e: WingspanExpansion): String = if (isPersian) e.titleFa else e.titleEn

    fun birdName(card: BirdCard): String = card.nameEn

    fun eggCount(n: Int): String = if (isPersian) "${digits(n)} تخم" else "$n egg${if (n == 1) "" else "s"}"

    fun vp(n: Int): String = if (isPersian) "${digits(n)} امتیاز" else "$n VP"

    fun powerTrigger(trigger: PowerTrigger): String = when (trigger) {
        PowerTrigger.WHEN_PLAYED -> t("When played", "هنگام بازی")
        PowerTrigger.ACTIVATED -> t("When activated", "هنگام فعال‌سازی")
        PowerTrigger.ROUND_END -> t("Round end", "پایان دور")
        PowerTrigger.GAME_END -> t("Game end", "پایان بازی")
    }

    fun powerEffect(power: BirdPower): String {
        val amount = digits(power.amount)
        val foodName = power.foodType?.let { foodShort(it) } ?: t("wild food", "غذای دلخواه")
        return when (power.effect) {
            PowerEffect.GAIN_FOOD -> t(
                "gain $amount $foodName",
                "گرفتن $amount $foodName"
            )
            PowerEffect.LAY_EGG -> if (power.amount == 1) t("lay 1 egg", "گذاشتن ۱ تخم") else t("lay $amount eggs", "گذاشتن $amount تخم")
            PowerEffect.DRAW_CARD -> if (power.amount == 1) t("draw 1 card", "کشیدن ۱ کارت") else t("draw $amount cards", "کشیدن $amount کارت")
            PowerEffect.CACHE_FOOD -> t("cache $amount food (+$amount VP)", "ذخیره $amount غذا (+$amount امتیاز)")
            PowerEffect.TUCK_CARD -> if (power.amount == 1) t("tuck 1 card (+1 VP)", "جاسازی ۱ کارت (+۱ امتیاز)") else t("tuck $amount cards (+$amount VP)", "جاسازی $amount کارت (+$amount امتیاز)")
            PowerEffect.SCORE_VP -> t("+$amount VP", "+$amount امتیاز")
        }
    }

    fun powerLabel(power: BirdPower): String {
        if (power.amount <= 0) return ""
        return "${powerTrigger(power.trigger)}: ${powerEffect(power)}."
    }

    fun roundGoal(type: RoundGoalType): String = when (type) {
        RoundGoalType.BIRDS_IN_FOREST -> t("Birds in forest", "پرندگان در جنگل")
        RoundGoalType.BIRDS_IN_GRASSLAND -> t("Birds in grassland", "پرندگان در چمنزار")
        RoundGoalType.BIRDS_IN_WETLAND -> t("Birds in wetland", "پرندگان در تالاب")
        RoundGoalType.EGGS_IN_FOREST -> t("Eggs in forest", "تخم‌ها در جنگل")
        RoundGoalType.EGGS_IN_GRASSLAND -> t("Eggs in grassland", "تخم‌ها در چمنزار")
        RoundGoalType.EGGS_IN_WETLAND -> t("Eggs in wetland", "تخم‌ها در تالاب")
        RoundGoalType.BIRDS_WITH_EGGS -> t("Birds with eggs", "پرندگان دارای تخم")
        RoundGoalType.NEST_BOWL -> t("Bowl-nest birds", "پرندگان آشیانه کاسه‌ای")
        RoundGoalType.NEST_CAVITY -> t("Cavity-nest birds", "پرندگان آشیانه حفره‌ای")
        RoundGoalType.NEST_GROUND -> t("Ground-nest birds", "پرندگان آشیانه زمینی")
        RoundGoalType.NEST_PLATFORM -> t("Platform-nest birds", "پرندگان آشیانه سکویی")
        RoundGoalType.NEST_STAR -> t("Star-nest birds", "پرندگان آشیانه ستاره‌ای")
        RoundGoalType.TOTAL_BIRDS -> t("Total birds", "مجموع پرندگان")
        RoundGoalType.LARGE_WINGSPAN_BIRDS -> t("Birds with 100+ cm wingspan", "پرندگان با طول بال ۱۰۰+ سانتی‌متر")
    }

    fun scoringMode(mode: GoalScoringMode): String = when (mode) {
        GoalScoringMode.GREEN_MAJORITY -> t("Majority · 5 / 2 / 1", "اکثریت · ۵ / ۲ / ۱")
        GoalScoringMode.BLUE_PER_TARGET -> t("1 VP each · max 5", "هر مورد ۱ امتیاز · حداکثر ۵")
    }

    fun bonusName(card: BonusCard): String = bonusCategory(card.category)

    fun bonusCategory(cat: BonusCategory): String = when (cat) {
        BonusCategory.FOREST_BIRDS -> t("Forest birds", "پرندگان جنگل")
        BonusCategory.GRASSLAND_BIRDS -> t("Grassland birds", "پرندگان چمنزار")
        BonusCategory.WETLAND_BIRDS -> t("Wetland birds", "پرندگان تالاب")
        BonusCategory.CAVITY_NESTS -> t("Cavity-nest birds", "پرندگان آشیانه حفره‌ای")
        BonusCategory.BOWL_NESTS -> t("Bowl-nest birds", "پرندگان آشیانه کاسه‌ای")
        BonusCategory.PLATFORM_NESTS -> t("Platform-nest birds", "پرندگان آشیانه سکویی")
        BonusCategory.GROUND_NESTS -> t("Ground-nest birds", "پرندگان آشیانه زمینی")
        BonusCategory.STAR_NESTS -> t("Star-nest birds", "پرندگان آشیانه ستاره‌ای")
        BonusCategory.LARGE_WINGSPAN -> t("Wide wings (100+ cm)", "بال‌های گسترده (۱۰۰+ سانتی‌متر)")
        BonusCategory.SMALL_WINGSPAN -> t("Tiny wings (≤ 40 cm)", "بال‌های کوچک (≤ ۴۰ سانتی‌متر)")
        BonusCategory.HIGH_EGG_LIMIT -> t("Egg layers (limit 4+)", "تخم‌گذاران (ظرفیت ۴+)")
        BonusCategory.FIVE_EGG_BIRDS -> t("Five-egg birds", "پرندگان پنج‌تخمی")
    }

    fun bonusDescription(card: BonusCard): String =
        t("1 VP for each bird you play that matches this card.", "به ازای هر پرنده هماهنگ با این کارت ۱ امتیاز.")

    // Screen-level copy
    val appTitle: String get() = "Wingspan"
    val tagline: String get() = t("A dawn expedition through forest, meadow and marsh.", "سفری سپیده‌دمی در جنگل، چمنزار و تالاب.")
    val back: String get() = t("Back", "بازگشت")
    val rules: String get() = t("Rules", "قوانین")
    val howToPlay: String get() = t("How to Play", "آموزش")
    val startExpedition: String get() = t("Begin Expedition", "آغاز سفر")
    val passAndPlaySubtitle: String get() = t("Pass & Play", "نوبتی روی دستگاه")
    val nearbySubtitle: String get() = t("Nearby P2P", "شبکه محلی")
    val hostTableLabel: String get() = t("Host Table", "میزبان شوید")
    val scanTablesLabel: String get() = t("Scan Tables", "جستجوی میز")
    val stopNearbyLabel: String get() = t("Stop", "توقف")
    val discoveredTablesLabel: String get() = t("Discovered Tables", "میزهای یافت‌شده")
    val connectedNaturalistsLabel: String get() = t("Connected Naturalists", "پرنده‌نگران متصل")
    val hostLabel: String get() = t("Host", "میزبان")
    val joinLabel: String get() = t("Join", "اتصال")
    val nearbyVoiceChatLabel: String get() = t("Nearby Voice Chat", "گفتگوی صوتی محلی")
    val scanPromptLabel: String get() = t("Tap Scan Tables to find nearby Wingspan tables.", "برای یافتن میزهای وینگ‌اسپن روی «جستجوی میز» بزنید.")
    val nearbyBotsHintLabel: String get() = t("Open seats are filled with Smart Bots when you launch.", "صندلی‌های خالی هنگام شروع با ربات هوشمند پر می‌شوند.")
    val tableSeatsTitle: String get() = t("Table & Seats", "میز و صندلی‌ها")
    val expeditionSettingsTitle: String get() = t("Expedition Settings", "تنظیمات سفر")
    val expeditionSettingsSubtitle: String get() = t("Expansions & Bots", "بسته‌ها و ربات‌ها")
    val customizeLabel: String get() = t("Customize", "سفارشی‌سازی")
    val botsTitle: String get() = t("Smart Bot Difficulty", "سطح ربات هوشمند")
    val noBotSeats: String get() = t("All seats are human — switch a seat to Smart Bot in the lobby to choose difficulty.", "همه صندلی‌ها انسانی هستند — برای انتخاب سطح، صندلی را در لابی به ربات هوشمند تغییر دهید.")
    val botLevelOne: String get() = t("Smart I", "هوشمند ۱")
    val botLevelTwo: String get() = t("Smart II", "هوشمند ۲")
    val decreasePlayers: String get() = t("Remove player", "کم کردن بازیکن")
    val increasePlayers: String get() = t("Add player", "افزودن بازیکن")
    val removeEgg: String get() = t("Remove an egg", "کم کردن یک تخم")
    val addEgg: String get() = t("Add an egg", "افزودن یک تخم")
    val closeLabel: String get() = t("Close", "بستن")
    val roundTrackerLabel: String get() = t("Rounds", "دورها")
    val slotsFillNote: String get() = t("Slots fill in order", "جایگاه‌ها به‌ترتیب پر می‌شوند")
    val freeSlot: String get() = t("Free", "رایگان")
    val handHidden: String get() = t("Hand hidden", "دست پنهان")
    val handHiddenNote: String get() = t("Bird cards stay face down during another player's turn.", "کارت‌های پرنده در نوبت بازیکن دیگر پشت‌رو می‌مانند.")
    val expansionsTitle: String get() = t("Expansions", "بسته‌های الحاقی")
    val expansionsSubtitle: String get() = t("Base game included. Switch on any combination of expansions.", "بازی پایه همراه است. هر ترکیبی از بسته‌ها را روشن کنید.")
    val baseOnly: String get() = t("Base only", "فقط پایه")
    val allExpansions: String get() = t("All expansions", "همه بسته‌ها")
    val tableTitle: String get() = t("The Table", "میز بازی")
    val playersLabel: String get() = t("Players", "بازیکنان")
    val youLabel: String get() = t("You", "شما")
    val botLabel: String get() = t("Smart Bot", "ربات هوشمند")
    val humanLabel: String get() = t("Human", "انسان")
    val roundLabel: String get() = t("Round", "دور")
    val turnLabel: String get() = t("Turn", "نوبت")
    val yourTurn: String get() = t("Your turn", "نوبت شما")
    val botThinking: String get() = t("is thinking…", "در حال فکر کردن…")
    val passTo: String get() = t("Pass to", "بدهید به")
    val birdTray: String get() = t("Bird Tray", "سینی پرندگان")
    val birdfeeder: String get() = t("Birdfeeder", "دان‌خوری پرندگان")
    val deckLabel: String get() = t("Deck", "دسته کارت")
    val discardLabel: String get() = t("Discard", "زیردستی")
    val handLabel: String get() = t("Your Hand", "دست شما")
    val playHint: String get() = t("Tap a bird in hand to inspect and play it.", "روی پرنده‌ای در دست بزنید تا ببینید و بازی کنید.")
    val bonusCardLabel: String get() = t("Bonus Card", "کارت امتیاز")
    val roundGoalLabel: String get() = t("Round Goal", "هدف دور")
    val chooseFoodTitle: String get() = t("Gain Food", "گرفتن غذا")
    val chooseEggsTitle: String get() = t("Lay Eggs", "تخم‌گذاری")
    val chooseCardsTitle: String get() = t("Draw Bird Cards", "کشیدن کارت پرنده")
    val confirm: String get() = t("Confirm", "تأیید")
    val cancel: String get() = t("Cancel", "انصراف")
    val autoPick: String get() = t("Auto-pick best", "انتخاب خودکار")
    val drawFromDeck: String get() = t("Draw from deck", "کشیدن از دسته")
    val discardForDie: String get() = t("Discard a card for +1 die", "دور انداختن یک کارت برای +۱ تاس")
    val payFoodForEgg: String get() = t("Pay 1 food for +1 egg", "پرداخت ۱ غذا برای +۱ تخم")
    val discardEggForCard: String get() = t("Discard 1 egg for +1 card", "دور انداختن ۱ تخم برای +۱ کارت")
    val optionalExtra: String get() = t("Optional bonus (2 or 4 birds in this row)", "پاداش اختیاری (۲ یا ۴ پرنده در این ردیف)")
    val chooseHabitat: String get() = t("Choose a habitat", "یک زیستگاه انتخاب کنید")
    val cannotPlay: String get() = t("Cannot play here", "اینجا نمی‌توان بازی کرد")
    val needEggs: String get() = t("Needs", "نیاز به")
    val notEnoughFood: String get() = t("Not enough food", "غذا کافی نیست")
    val notEnoughEggs: String get() = t("Not enough eggs", "تخم کافی نیست")
    val rowFull: String get() = t("Row full", "ردیف پر است")
    val fieldGuideTitle: String get() = t("Field Guide", "راهنمای میدانی")
    val matchLog: String get() = t("Expedition Log", "دفترچه سفر")
    val rivalTables: String get() = t("Birdwatchers", "پرنده‌نگران")
    val expeditionComplete: String get() = t("Expedition Complete", "سفر به پایان رسید")
    val playAgain: String get() = t("New Expedition", "سفر جدید")
    val exitToHub: String get() = t("Back to Guild Hall", "بازگشت به تالار صنف")
    val leaveTable: String get() = t("Leave Table", "ترک میز")
    val continueLabel: String get() = t("Continue", "ادامه")
    val tutorialTitle: String get() = t("How to Play Wingspan", "آموزش بازی وینگ‌اسپن")
    val tutorialStart: String get() = t("Set Up an Expedition", "چیدن میز و شروع")
    val startMatch: String get() = t("Start Match", "شروع بازی")
    val turnsPerRound: String get() = t("8 · 7 · 6 · 5 turns per player across 4 rounds", "۸ · ۷ · ۶ · ۵ نوبت برای هر بازیکن در ۴ دور")
    val currentGoal: String get() = t("Current Goal", "هدف فعلی")
    val remainingTurns: String get() = t("Turns left this round", "نوبت‌های باقی‌مانده این دور")
    val scoreLabel: String get() = t("Score", "امتیاز")
    val birdsLabel: String get() = t("Birds", "پرندگان")
    val eggsLabel: String get() = t("Eggs", "تخم‌ها")
    val foodLabel: String get() = t("Food", "غذا")
    val viewAll: String get() = t("View all", "مشاهده همه")
    fun roundsLeftText(round: Int): String = t("Round $round of 4", "دور ${digits(round)} از ۴")
    fun turnsLeftText(n: Int): String =
        if (n == 1) t("1 turn left", "۱ نوبت باقی‌مانده") else t("$n turns left", "${digits(n)} نوبت باقی‌مانده")
    fun playerTurnText(name: String): String = t("$name's turn", "نوبت $name")
    fun birdsCountText(n: Int): String =
        if (n == 1) t("1 bird", "۱ پرنده") else t("$n birds", "${digits(n)} پرنده")
    fun cardsCountText(n: Int): String =
        if (n == 1) t("1 card", "۱ کارت") else t("$n cards", "${digits(n)} کارت")
    fun diceCountText(n: Int): String =
        if (n == 1) t("1 die", "۱ تاس") else t("$n dice", "${digits(n)} تاس")
    fun vpShort(n: Int): String =
        if (isPersian) "${digits(n)} امتیاز" else "$n VP"

    fun expansionSummary(count: Int): String = when {
        count <= 0 -> t("Base game", "بازی پایه")
        count >= 4 -> t("4 of 4 expansions", "۴ از ۴ بسته الحاقی")
        else -> t("$count of 4 expansions", "${digits(count)} از ۴ بسته الحاقی")
    }

    fun botSummary(levels: Set<Int>): String = when {
        levels.isEmpty() -> ""
        levels == setOf(1) -> t("Smart Bots · I", "ربات‌ها · هوشمند ۱")
        levels == setOf(2) -> t("Smart Bots · II", "ربات‌ها · هوشمند ۲")
        else -> t("Smart Bots · I/II", "ربات‌ها · هوشمند ۱ و ۲")
    }

    fun seatsSummary(count: Int): String =
        if (isPersian) "${digits(count)} پرنده‌نگر" else "$count Naturalists"

    fun seatsBadge(count: Int): String =
        if (isPersian) "${digits(count)} نفره" else "${count}P"

    fun seatNameLabel(index: Int): String =
        if (index == 0) t("Name", "نام") else t("Seat ${index + 1}", "صندلی ${digits(index + 1)}")

    fun seatBotRowTitle(index: Int, name: String): String =
        "${t("Seat", "صندلی")} ${digits(index + 1)} · $name"

    fun habitatGuideBody(habitat: Habitat): String = when (habitat) {
        Habitat.FOREST -> t("Take food dice from the birdfeeder.", "تاس‌های غذا را از دان‌خوری بردارید.")
        Habitat.GRASSLAND -> t("Place eggs on your birds (1 VP each).", "روی پرندگان خود تخم بگذارید (هر تخم ۱ امتیاز).")
        Habitat.WETLAND -> t("Draw from the tray or the deck.", "از سینی یا دسته کارت بکشید.")
    }

    fun gainFoodSubtitle(rowCount: Int, strength: Int, extraAllowed: Boolean, canDiscard: Boolean): String {
        val n = digits(rowCount)
        val s = digits(strength)
        val dieWordEn = if (strength == 1) "die" else "dice"
        val ordinal = if (strength + 1 == 3) t("3rd", "سوم") else t("4th", "چهارم")
        return if (extraAllowed && canDiscard) {
            t(
                "$n forest birds → take $s food $dieWordEn, or discard a card for a $ordinal.",
                "$n پرنده در جنگل ← برداشتن $s تاس غذا، یا دور انداختن یک کارت برای تاس $ordinal."
            )
        } else {
            t(
                "$n forest birds → take $s food $dieWordEn from the birdfeeder.",
                "$n پرنده در جنگل ← برداشتن $s تاس غذا از دان‌خوری."
            )
        }
    }

    fun takeDiceLabel(total: Int): String =
        if (total == 1) t("Take 1 die", "برداشتن ۱ تاس") else t("Take $total dice", "برداشتن ${digits(total)} تاس")

    fun diceChosenText(selected: Int, total: Int): String = t(
        "$selected of $total dice chosen · ${total - selected} will be auto-picked.",
        "${digits(selected)} از ${digits(total)} تاس انتخاب شد · ${digits(total - selected)} تاس به‌صورت خودکار انتخاب می‌شود."
    )

    fun discardCandidateText(cardName: String, points: Int): String = t(
        "Discards $cardName ($points VP).",
        "کارت $cardName (${digits(points)} امتیاز) دور انداخته می‌شود."
    )

    fun layEggsSubtitle(rowCount: Int, total: Int): String = t(
        "$rowCount grassland birds → lay $total egg${if (total == 1) "" else "s"}.",
        "${digits(rowCount)} پرنده در چمنزار ← گذاشتن ${digits(total)} تخم."
    )

    fun layEggsConfirm(allocated: Int): String =
        "${confirm} · ${t("lay $allocated", "گذاشتن ${digits(allocated)}")}"

    fun eggsPlacedText(allocated: Int, total: Int): String =
        t("$allocated of $total eggs placed", "${digits(allocated)} از ${digits(total)} تخم گذاشته شد")

    fun birdEggsText(current: Int, limit: Int): String =
        t("$current / $limit eggs", "${digits(current)} / ${digits(limit)} تخم")

    fun drawCardsSubtitle(rowCount: Int, total: Int): String = t(
        "$rowCount wetland birds → draw $total card${if (total == 1) "" else "s"}. Tap tray cards to take them; the rest come from the deck.",
        "${digits(rowCount)} پرنده در تالاب ← کشیدن ${digits(total)} کارت. روی کارت‌های سینی بزنید؛ بقیه از دسته کشیده می‌شود."
    )

    fun drawCardsLabel(total: Int): String =
        if (total == 1) t("Draw 1 card", "کشیدن ۱ کارت") else t("Draw $total cards", "کشیدن ${digits(total)} کارت")

    fun trayDeckSplit(selected: Int, deck: Int): String =
        t("$selected tray · $deck deck", "${digits(selected)} سینی · ${digits(deck)} دسته")

    fun deckDrawNote(deckCount: Int): String = t(
        "The next $deckCount card(s) are drawn blindly from the deck.",
        "${digits(deckCount)} کارت بعدی به‌صورت تصادفی از دسته کشیده می‌شود."
    )

    fun roundGoalResultText(previousRound: Int, goalName: String): String =
        t("Round $previousRound goal — $goalName", "هدف دور ${digits(previousRound)} — $goalName")

    fun tieBreakerText(food: Int): String =
        t("Tie-breaker · unused food: $food", "شکستن تساوی · غذای استفاده‌نشده: ${digits(food)}")
}
