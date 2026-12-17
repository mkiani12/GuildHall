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
            PowerEffect.GAIN_FOOD -> t("gain $amount $foodName", "گرفتن $amount $foodName")
            PowerEffect.LAY_EGG -> t("lay $amount egg", "گذاشتن $amount تخم")
            PowerEffect.DRAW_CARD -> t("draw $amount card", "کشیدن $amount کارت")
            PowerEffect.CACHE_FOOD -> t("cache $amount food (+$amount VP)", "ذخیره $amount غذا (+$amount امتیاز)")
            PowerEffect.TUCK_CARD -> t("tuck $amount card (+$amount VP)", "جاسازی $amount کارت (+$amount امتیاز)")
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
    fun turnsLeftText(n: Int): String = t("$n turns left", "${digits(n)} نوبت باقی‌مانده")
    fun playerTurnText(name: String): String = t("$name's turn", "نوبت $name")
    fun birdsCountText(n: Int): String = t("$n birds", "${digits(n)} پرنده")
    fun cardsCountText(n: Int): String = t("$n cards", "${digits(n)} کارت")
    fun diceCountText(n: Int): String = t("$n dice", "${digits(n)} تاس")
}
