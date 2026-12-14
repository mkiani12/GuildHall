package com.example.games.deadofwinter.ui

import java.util.Locale

/**
 * Small game-scoped bilingual string helper. The catalogue itself keeps EN/FA on every card;
 * this helper covers HUD chrome, actions, stamps and tutorial copy.
 *
 * Numeric rule: every number that reaches the UI goes through [number] (bidi-isolated in Persian)
 * or [digit] (plain localized digits). [signed], [ratio], [percent], [doorNumber] and [doorCode]
 * are the compound helpers; they never leave Latin digits inside a Persian sentence.
 */
class DowStrings(val isPersian: Boolean) {

    fun t(en: String, fa: String): String = if (isPersian) fa else en

    val rtl: Boolean get() = isPersian

    val title: String get() = t("Dead of Winter", "مردگان زمستان")
    val subtitle: String get() = t("A Crossroads Game", "بازی چهارراه‌ها")
    val colony: String get() = t("The Colony", "کلنی")
    val morale: String get() = t("Morale", "روحیه")
    val food: String get() = t("Food", "غذا")
    val waste: String get() = t("Waste", "زباله")
    val helpless: String get() = t("Helpless", "درمانده")
    val round: String get() = t("Round", "دور")
    val crisis: String get() = t("Crisis", "بحران")
    val crossroads: String get() = t("Crossroads", "چهارراه")
    val survivors: String get() = t("Survivors", "بازمانده‌ها")
    val zombie: String get() = t("Zombie", "زامبی")
    val zombies: String get() = t("Zombies", "زامبی‌ها")
    val barricade: String get() = t("Barricade", "سنگر")
    val noise: String get() = t("Noise", "سر و صدا")
    val bandit: String get() = t("Bandit", "راهزن")
    val special: String get() = t("Experiment", "آزمایش")
    val items: String get() = t("Items", "کالاها")
    val hand: String get() = t("Hand", "دست")
    val equipped: String get() = t("Equipped", "تجهیزشده")
    val objective: String get() = t("Objective", "هدف")
    val secretObjective: String get() = t("Secret Objective", "هدف پنهان")
    val betrayer: String get() = t("Betrayer", "خیانتکار")
    val exile: String get() = t("Exile", "تبعید")
    val vote: String get() = t("Vote", "رأی")
    val turn: String get() = t("Turn", "نوبت")
    val endTurn: String get() = t("End Turn", "پایان نوبت")
    val colonyPhase: String get() = t("Colony Phase", "مرحله کلنی")
    val resolveColonyPhase: String get() = t("Resolve Colony Phase", "حل مرحله کلنی")
    val move: String get() = t("Move", "حرکت")
    val search: String get() = t("Search", "جست‌وجو")
    val attack: String get() = t("Attack", "حمله")
    val cleanWaste: String get() = t("Clean Waste", "پاک‌سازی زباله")
    val attract: String get() = t("Attract", "جذب")
    val playItem: String get() = t("Play Item", "بازی کالا")
    val addToCrisis: String get() = t("Add to Crisis", "کمک به بحران")
    val spendFood: String get() = t("Spend Food", "خرج غذا")
    val ability: String get() = t("Ability", "توانایی")
    val handOff: String get() = t("Hand Off", "تحویل کالا")
    val voteToExile: String get() = t("Vote to Exile", "رأی برای تبعید")
    val buildImprovement: String get() = t("Build Improvement", "ساخت بهسازی")
    val containRaxxon: String get() = t("Contain Raxxon", "مهار راکسون")
    val attackBandit: String get() = t("Attack Bandit", "حمله به راهزن")
    val stats: String get() = t("Statistics", "آمار")
    val log: String get() = t("Log", "گزارش")
    val rules: String get() = t("Rules", "قوانین")
    val stories: String get() = t("Stories", "داستان‌ها")
    val characters: String get() = t("Characters", "شخصیت‌ها")
    val settings: String get() = t("Setup", "تنظیمات")
    val modules: String get() = t("Modules", "ماژول‌ها")
    val variants: String get() = t("Variants", "حالت‌ها")
    val scenario: String get() = t("Story", "سناریو")
    val difficulty: String get() = t("Bot Difficulty", "سختی ربات")
    val start: String get() = t("Start the Story", "شروع داستان")
    val resume: String get() = t("Resume", "ادامه")
    val restart: String get() = t("Restart", "شروع دوباره")
    val close: String get() = t("Close", "بستن")
    val cancel: String get() = t("Cancel", "لغو")
    val confirm: String get() = t("Confirm", "تأیید")
    val passDevice: String get() = t("Pass the device", "دستگاه را بدهید")
    val reveal: String get() = t("Reveal", "نمایش")
    val hidden: String get() = t("Hidden", "پنهان")
    val winner: String get() = t("Winner", "برنده")
    val winners: String get() = t("Winners", "برندگان")
    val gameOver: String get() = t("The Story Ends", "داستان پایان می‌یابد")
    val remake: String get() = t("Play Again", "بازی دوباره")
    val exit: String get() = t("Exit to Guild Hall", "بازگشت به تالار صنف")
    val nearby: String get() = t("Local Wi-Fi", "وای‌فای محلی")
    val online: String get() = t("Online", "آنلاین")
    val passAndPlay: String get() = t("Pass & Play", "نوبتی یک دستگاه")
    val tutorial: String get() = t("Learn to Survive", "یادگیری بقا")
    val storyArchive: String get() = t("Story Archive", "بایگانی داستان‌ها")
    val death: String get() = t("Death", "مرگ")
    val frostbite: String get() = t("Frostbite", "سرمازدگی")
    val despair: String get() = t("Despair", "ناامیدی")
    val wounds: String get() = t("Wounds", "زخم")
    val influence: String get() = t("Influence", "نفوذ")
    val attackValue: String get() = t("Attack", "حمله")
    val searchValue: String get() = t("Search", "جست‌وجو")
    val deck: String get() = t("Deck", "دسته")
    val discard: String get() = t("Discard", "دورریز")
    val starvation: String get() = t("Starvation", "گرسنگی")
    val improvement: String get() = t("Improvement", "بهسازی")
    val experiment: String get() = t("Experiment", "آزمایش")
    val loneWolf: String get() = t("Lone Wolf", "گرگ تنها")
    val noOneWins: String get() = t("No one wins", "هیچ‌کس برنده نیست")
    val suspicion: String get() = t("Suspicion", "ظن")
    val trust: String get() = t("Trust", "اعتماد")
    val private: String get() = t("Private", "خصوصی")
    val public: String get() = t("Public", "عمومی")
    val story: String get() = t("Story", "داستان")
    val challenge: String get() = t("Hardcore", "سخت‌گیرانه")
    val setup: String get() = t("Setup", "آماده‌سازی")
    val goal: String get() = t("Goal", "هدف")
    val progress: String get() = t("Progress", "پیشرفت")
    val choose: String get() = t("Choose", "انتخاب")
    val back: String get() = t("Back", "بازگشت")
    val next: String get() = t("Next", "بعدی")
    val finish: String get() = t("Finish", "پایان")
    val yourTurn: String get() = t("Your turn", "نوبت شما")

    // ---------------------------------------------------------------------
    // Frostline Ledger additions — doors, colony instruments, card states.
    // ---------------------------------------------------------------------

    val door: String get() = t("Door", "در")
    val doors: String get() = t("Doors", "درها")
    val entrance: String get() = t("Entrance", "ورودی")
    val map: String get() = t("Map", "نقشه")
    val board: String get() = t("Board", "تخته")
    val overview: String get() = t("Overview", "نمای کلی")
    val outskirts: String get() = t("Outskirts", "حاشیه‌ها")
    val pantry: String get() = t("Pantry", "انبار غذا")
    val heap: String get() = t("Heap", "توده")
    val wasteHeap: String get() = t("Waste heap", "توده زباله")
    val workshop: String get() = t("Workshop", "کارگاه")
    val radio: String get() = t("Radio", "رادیو")
    val memorial: String get() = t("Memorial", "یادبود")
    val careCorner: String get() = t("Care corner", "گوشه پرستاری")
    val moraleRail: String get() = t("Morale rail", "ریل روحیه")
    val stove: String get() = t("Stove", "اجاق")
    val lamp: String get() = t("Lamp", "چراغ")
    val bunks: String get() = t("Bunks", "تخت‌ها")
    val inOurCare: String get() = t("In our care", "زیر پرستار ما")
    val quiet: String get() = t("Quiet", "آرام")
    val stirring: String get() = t("Stirring", "جنب‌وجوش")
    val sealed: String get() = t("Sealed", "مسدود")
    val full: String get() = t("Full", "پر")
    val overrun: String get() = t("Overrun", "درهم‌شکسته")
    val nextKills: String get() = t("Next kills", "نفر بعدی می‌کشد")
    val bitten: String get() = t("Bitten", "گاز گرفته")
    val lost: String get() = t("Lost", "از دست رفته")
    val selected: String get() = t("Selected", "انتخاب‌شده")
    val contributed: String get() = t("Contributed", "کمک‌شده")
    val narrativeOnly: String get() = t("Narrative", "روایی")
    val noMechanicalEffect: String get() = t("No mechanical effect in this edition", "در این نسخه اثر مکانیکی ندارد")
    val odds: String get() = t("Odds", "احتمال")
    val chainStops: String get() = t("The chain stops here", "زنجیره اینجا می‌ایستد")
    val needs: String get() = t("Needs", "نیاز")
    val capacity: String get() = t("Capacity", "ظرفیت")
    val occupants: String get() = t("Occupants", "ساکنان")
    val danger: String get() = t("Danger", "خطر")
    val searchDeck: String get() = t("Search deck", "دسته جست‌وجو")
    val itemDeck: String get() = t("Item deck", "دسته کالا")
    val attackStat: String get() = t("Attack", "حمله")
    val searchStat: String get() = t("Search", "جست‌وجو")
    val passive: String get() = t("Passive", "غیرفعال")
    val active: String get() = t("Active", "فعال")
    val storyVote: String get() = t("Table vote", "رأی میز")
    val mature: String get() = t("Mature", "بزرگسال")
    val secret: String get() = t("Secret", "پنهان")
    val personal: String get() = t("Personal", "شخصی")
    val supply: String get() = t("Supply", "تدارکات")
    val discardToUse: String get() = t("Discard to use", "برای استفاده دور بینداز")
    val equippable: String get() = t("Equippable", "قابل تجهیز")
    val noSymbol: String get() = t("No symbol", "بدون نماد")
    val onlyOne: String get() = t("Only one may survive", "فقط یکی می‌تواند زنده بماند")
    val lostToCold: String get() = t("Lost to the cold", "قربانی سرما")
    val theFallen: String get() = t("The Fallen", "افتادگان")
    val rollCall: String get() = t("Roll call", "خواندن نام‌ها")
    val finalState: String get() = t("Final state", "وضعیت نهایی")
    val returnToHall: String get() = t("Return to Hall", "بازگشت به تالار")
    val rematch: String get() = t("Rematch", "بازی دوباره")
    val quickResolve: String get() = t("Quick resolve", "حل سریع")
    val reduceMotion: String get() = t("Reduce motion", "کاهش حرکت")
    val soundAndHaptics: String get() = t("Sound & haptics", "صدا و لرزش")
    val keep: String get() = t("Keep", "نگه‌داشتن")
    val putBack: String get() = t("Put back", "برگرداندن")
    val contribute: String get() = t("Contribute", "کمک کردن")
    val travelHere: String get() = t("Travel here", "سفر به اینجا")
    val inspectSurvivors: String get() = t("Inspect survivors", "بررسی بازمانده‌ها")
    val barricadeDoor: String get() = t("Barricade door", "سنگر در")
    val searchHere: String get() = t("Search here", "جست‌وجو در اینجا")
    val attackHere: String get() = t("Attack here", "حمله در اینجا")
    val useAbility: String get() = t("Use ability", "استفاده از توانایی")
    val fieldRecord: String get() = t("Field record", "گزارش میدانی")

    // ---------------------------------------------------------------------
    // Rivals intel sheet — a read-only, public-information dossier of every seat.
    // ---------------------------------------------------------------------

    val rivals: String get() = t("Players", "بازیکنان")
    val rivalsOpen: String get() = t("Open players", "نمایش بازیکنان")
    val rivalsDossier: String get() = t("Public dossier of every player", "پرونده عمومی همه بازیکنان")
    val rivalsPublicOnly: String
        get() = t(
            "Public information only. Hands and secret objectives stay hidden; an exile reveals only the verdict.",
            "فقط اطلاعات عمومی. دست‌ها و اهداف پنهان مخفی می‌مانند؛ تبعید تنها حکم را برملا می‌کند.",
        )
    val rivalsYou: String get() = t("You", "شما")
    val rivalsFirst: String get() = t("First", "اول")
    val rivalsActed: String get() = t("Acted", "انجام‌شده")
    val rivalsActingNow: String get() = t("Acting now", "در حال نوبت")
    val rivalsUpNext: String get() = t("Up next", "بعدی")
    val rivalsWaiting: String get() = t("Waiting", "در انتظار")
    val rivalsEliminated: String get() = t("Eliminated", "حذف‌شده")
    val rivalsExiled: String get() = t("Exiled", "تبعیدشده")
    val rivalsBetrayer: String get() = t("Betrayer", "خیانتکار")
    val rivalsNotBetrayer: String get() = t("Not the Betrayer", "خیانتکار نبود")
    val rivalsRosterEmpty: String
        get() = t("No survivors remain on this roster.", "هیچ بازمانده‌ای در این فهرست نمانده است.")
    val rivalsActionDice: String get() = t("Unused dice", "تاس‌های باقی")
    val rivalsSurvivorsLost: String get() = t("Survivors lost", "تلفات بازمانده")
    val rivalsZombiesKilled: String get() = t("Zombies killed", "زامبی‌های کشته")
    val rivalsItemsFound: String get() = t("Items found", "کالاهای یافته")
    val rivalsCrisisCards: String get() = t("Crisis cards", "کارت بحران")

    fun rivalsTurn(turn: Int, total: Int): String =
        t(
            "Turn ${number(turn)} of ${number(total)}",
            "نوبت ${number(turn)} از ${number(total)}",
        )

    fun rivalsHandCount(count: Int): String =
        t("${number(count)} in hand", "${number(count)} در دست")

    fun rivalsRoster(living: Int, total: Int): String =
        t(
            "${number(living)} of ${number(total)} survivors",
            "${number(living)} از ${number(total)} بازمانده",
        )

    // Colony voice — short, human, original copy from the direction bible.
    val sixDoorsOneStove: String
        get() = t("Six doors. One stove. Everyone eats.", "شش در. یک اجاق. همه غذا می‌خورند.")
    val theyAreAtTheDoor: String get() = t("They're at the door.", "پشت در هستند.")
    val potIsEmpty: String get() = t("The pot is empty.", "دیگ خالی است.")
    val bittenTheyDontComeBack: String
        get() = t("Bitten. They don't come back.", "گاز گرفته شد. برنمی‌گردند.")
    val lampIsLow: String get() = t("The lamp is low.", "چراغ کم‌سو شده.")
    val colonyEndures: String get() = t("The colony endures. For now.", "کلنی دوام می‌آورد. برای حالا.")

    fun digit(value: Any): String {
        val raw = value.toString()
        if (!isPersian) return raw
        val map = mapOf(
            '0' to '۰', '1' to '۱', '2' to '۲', '3' to '۳', '4' to '۴',
            '5' to '۵', '6' to '۶', '7' to '۷', '8' to '۸', '9' to '۹',
        )
        return raw.map { map[it] ?: it }.joinToString("")
    }

    /**
     * The canonical number renderer. Persian numbers are wrapped in FSI/PDI so a number embedded
     * in an RTL sentence cannot reorder the words around it.
     */
    fun number(value: Any): String {
        val digits = digit(value)
        return if (isPersian && digits.isNotEmpty()) "\u2068$digits\u2069" else digits
    }

    fun signed(value: Int): String {
        val raw = when {
            value > 0 -> "+" + digit(value)
            value < 0 -> "−" + digit(-value)
            else -> digit(0)
        }
        return if (isPersian) "\u2068$raw\u2069" else raw
    }

    fun ratio(value: Int, max: Int): String {
        val raw = "${digit(value)}/${digit(max)}"
        return if (isPersian) "\u2068$raw\u2069" else raw
    }

    fun percent(fraction: Double, decimals: Int = 0): String {
        val safeFraction = fraction.coerceIn(0.0, 1.0)
        val raw = String.format(Locale.US, "%.${decimals.coerceIn(0, 2)}f", safeFraction * 100.0)
        val formatted = digit(raw) + if (isPersian) "٪" else "%"
        return if (isPersian) "\u2068$formatted\u2069" else formatted
    }

    /** 1-based door plate number, always two digits: 1 → `01`, 6 → `06`. */
    fun doorNumber(door: Int): String = digit(door.toString().padStart(2, '0'))

    /** 0-based engine entrance index → physical plate number: 0 → `01`, 5 → `06`. */
    fun doorCode(entranceIndex: Int): String = doorNumber(entranceIndex + 1)

    fun doorLabel(entranceIndex: Int): String = "${door} ${doorCode(entranceIndex)}"

    fun barricadeDoorLabel(entranceIndex: Int): String =
        "${t("Barricade door", "سنگر در")} ${doorCode(entranceIndex)}"

    fun doorIsFull(entranceIndex: Int): String =
        t(
            "Door ${doorCode(entranceIndex)} is full. The next one kills.",
            "در ${doorCode(entranceIndex)} پر است. نفر بعدی می‌کشد.",
        )

    fun needsFood(count: Int): String =
        t("Needs ${number(count)}", "نیاز ${number(count)}")

    fun inOurCareCount(count: Int): String =
        t("In our care ${number(count)}", "زیر پرستار ما ${number(count)}")

    fun starvationCount(count: Int): String =
        t("Starvation ${number(count)}", "گرسنگی ${number(count)}")

    fun tinsIntoPot(tins: Int, left: Int): String =
        t(
            "${number(tins)} tins into the pot. ${number(left)} left.",
            "${number(tins)} قوطی در دیگ. ${number(left)} باقی مانده.",
        )

    fun gone(name: String): String =
        t("$name is gone. They were in our care.", "$name رفت. آن‌ها زیر پرستار ما بودند.")

    fun chainStopsAt(name: String): String =
        t("The chain stops here. $name lives.", "زنجیره اینجا می‌ایستد. $name زنده می‌ماند.")

    fun selectedByName(name: String): String =
        t("Selected: $name", "انتخاب‌شده: $name")

    fun contributedBy(name: String): String =
        t("Contributed by $name", "کمک‌شده از سوی $name")

    fun roundsLeft(round: Int, max: Int): String =
        t(
            "Round ${number(round)} of ${number(max)}",
            "دور ${number(round)} از ${number(max)}",
        )

    fun moraleDelta(delta: Int): String =
        t("${signed(delta)} morale", "روحیه ${signed(delta)}")

    fun foodDelta(delta: Int): String =
        t("${signed(delta)} food", "غذا ${signed(delta)}")

    fun zombieDelta(delta: Int): String =
        t("${signed(delta)} zombies", "زامبی ${signed(delta)}")

    fun costLine(cost: Int): String = t("Cost ${number(cost)}", "هزینه ${number(cost)}")

    fun attackLine(value: Int): String = t("Attack ${number(value)}+", "حمله ${number(value)}+")

    fun searchLine(value: Int): String = t("Search ${number(value)}+", "جست‌وجو ${number(value)}+")

    fun pipsLine(value: Int, max: Int): String =
        t(
            "${number(value)} of ${number(max)}",
            "${number(value)} از ${number(max)}",
        )
}
