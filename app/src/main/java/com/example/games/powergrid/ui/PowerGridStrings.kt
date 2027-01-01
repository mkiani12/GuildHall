package com.example.games.powergrid.ui

import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.model.PowerGridFabledCard
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridMapPack
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridPlant
import com.example.games.powergrid.model.PowerGridPlantType
import com.example.games.powergrid.model.PowerGridResource

/** Bilingual EN/FA copy for Power Grid. Proper city and map names stay in their local spelling. */
class PowerGridStrings(val isPersian: Boolean) {
    fun t(en: String, fa: String): String = if (isPersian) fa else en

    fun digits(value: Any): String {
        val raw = value.toString()
        if (!isPersian) return raw
        val fa = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        return buildString { raw.forEach { c -> append(if (c in '0'..'9') fa[c - '0'] else c) } }
    }

    fun money(amount: Int): String = if (isPersian) "${digits(amount)} الکترو" else "$amount E"

    fun cityCount(count: Int): String = t("$count cities", "${digits(count)} شهر")

    fun plantCount(count: Int): String = t("$count plants", "${digits(count)} نیروگاه")

    fun roundStep(round: Int, step: Int): String =
        t("Round $round · Step $step", "دور ${digits(round)} · مرحله ${digits(step)}")

    fun phaseLabel(phase: PowerGridPhase): String = when (phase) {
        PowerGridPhase.AUCTION -> t("Auction", "مزایده")
        PowerGridPhase.BUY_RESOURCES -> t("Buy Fuel", "خرید سوخت")
        PowerGridPhase.BUILD_NETWORK -> t("Build Grid", "ساخت شبکه")
        PowerGridPhase.BUREAUCRACY -> t("Bureaucracy", "بوروکراسی")
        PowerGridPhase.GAME_OVER -> t("Final Scoring", "امتیازدهی نهایی")
    }

    fun resource(resource: PowerGridResource, biogas: Boolean = false): String = when (resource) {
        PowerGridResource.COAL -> t("Coal", "زغال‌سنگ")
        PowerGridResource.OIL -> t("Oil", "نفت")
        PowerGridResource.GARBAGE -> if (biogas) t("Biogas", "بیوگاز") else t("Garbage", "زباله")
        PowerGridResource.URANIUM -> t("Uranium", "اورانیوم")
    }

    fun resourceShort(resource: PowerGridResource, biogas: Boolean = false): String = when (resource) {
        PowerGridResource.COAL -> t("Coal", "زغال")
        PowerGridResource.OIL -> t("Oil", "نفت")
        PowerGridResource.GARBAGE -> if (biogas) t("Biogas", "بیوگاز") else t("Waste", "زباله")
        PowerGridResource.URANIUM -> t("Uranium", "اورانیوم")
    }

    fun plantType(type: PowerGridPlantType): String = when (type) {
        PowerGridPlantType.COAL -> t("Coal", "زغال‌سنگ")
        PowerGridPlantType.OIL -> t("Oil", "نفت")
        PowerGridPlantType.GARBAGE -> t("Garbage", "زباله")
        PowerGridPlantType.URANIUM -> t("Uranium", "اورانیوم")
        PowerGridPlantType.HYBRID -> t("Hybrid", "هیبریدی")
        PowerGridPlantType.WIND -> t("Wind", "بادی")
        PowerGridPlantType.SOLAR -> t("Solar", "خورشیدی")
    }

    fun plantSummary(plant: PowerGridPlant): String = if (plant.type.isRenewable) {
        t("${plant.production} cities · free", "${digits(plant.production)} شهر · رایگان")
    } else {
        t(
            "${plant.production} cities · ${plant.resourceCost} ${plantType(plant.type)}",
            "${digits(plant.production)} شهر · ${digits(plant.resourceCost)} ${plantType(plant.type)}",
        )
    }

    fun plantName(plant: PowerGridPlant): String =
        t("Plant #${plant.number}", "نیروگاه ${digits(plant.number)}")

    fun map(map: PowerGridMap): String = if (isPersian) map.titleFa else map.titleEn

    fun mapSubtitle(map: PowerGridMap): String = if (isPersian) map.subtitleFa else map.subtitleEn

    fun mapPack(pack: PowerGridMapPack): String = if (isPersian) pack.titleFa else pack.titleEn

    fun module(module: PowerGridModule): String = if (isPersian) module.titleFa else module.titleEn

    fun moduleDescription(module: PowerGridModule): String = if (isPersian) module.descFa else module.descEn

    fun fabledCard(card: PowerGridFabledCard): String = if (isPersian) card.titleFa else card.titleEn

    fun fabledCardDescription(card: PowerGridFabledCard): String = if (isPersian) card.descFa else card.descEn

    fun allFabledCards() = PowerGridPlantCatalog.fabledCards

    // Lobby
    val appTitle: String get() = t("Power Grid", "شبکه برق")
    val tagline: String get() = t("Auction. Fuel. Network. Power.", "مزایده. سوخت. شبکه. برق.")
    val passAndPlaySubtitle: String get() = t("Pass & Play", "نوبتی روی دستگاه")
    val nearbySubtitle: String get() = t("Nearby P2P", "شبکه محلی")
    val hostTableLabel: String get() = t("Host Table", "میزبان شوید")
    val scanTablesLabel: String get() = t("Scan Tables", "جستجوی میز")
    val stopNearbyLabel: String get() = t("Stop", "توقف")
    val discoveredTablesLabel: String get() = t("Discovered Tables", "میزهای یافت‌شده")
    val connectedEngineersLabel: String get() = t("Connected Engineers", "مهندسان متصل")
    val hostLabel: String get() = t("Host", "میزبان")
    val joinLabel: String get() = t("Join", "اتصال")
    val nearbyVoiceChatLabel: String get() = t("Nearby Voice Chat", "گفتگوی صوتی محلی")
    val scanPromptLabel: String get() = t("Tap Scan Tables to find nearby Power Grid tables.", "برای یافتن میزهای شبکه برق روی «جستجوی میز» بزنید.")
    val nearbyBotsHintLabel: String get() = t("Open seats are filled with Smart Bots when you launch.", "صندلی‌های خالی هنگام شروع با ربات هوشمند پر می‌شوند.")
    val tableSeatsTitle: String get() = t("Table & Seats", "میز و صندلی‌ها")
    val gridSettingsTitle: String get() = t("Grid Settings", "تنظیمات شبکه")
    val gridSettingsSubtitle: String get() = t("Map & modules", "نقشه و ماژول‌ها")
    val customizeLabel: String get() = t("Customize", "سفارشی‌سازی")
    val botsTitle: String get() = t("Smart Bot Difficulty", "سطح ربات هوشمند")
    val noBotSeats: String get() = t("All seats are human — switch a seat to Smart Bot to choose difficulty.", "همه صندلی‌ها انسانی هستند — برای انتخاب سطح، صندلی را به ربات تبدیل کنید.")
    val botLevelOne: String get() = t("Smart I", "هوشمند ۱")
    val botLevelTwo: String get() = t("Smart II", "هوشمند ۲")
    val botLevelThree: String get() = t("Smart III", "هوشمند ۳")
    val playersLabel: String get() = t("Players", "بازیکنان")
    val decreasePlayers: String get() = t("Remove player", "کم کردن بازیکن")
    val increasePlayers: String get() = t("Add player", "افزودن بازیکن")
    val startGrid: String get() = t("Start Power Grid", "آغاز شبکه برق")
    val howToPlay: String get() = t("How to Play", "آموزش")
    val rules: String get() = t("Rules", "قوانین")
    val back: String get() = t("Back", "بازگشت")
    val closeLabel: String get() = t("Close", "بستن")
    val resume: String get() = t("Resume", "ادامه")
    val resumeSavedGrid: String get() = t("Resume Saved Grid", "ادامه شبکه ذخیره‌شده")
    val discardSavedMatch: String get() = t("Discard saved match", "حذف بازی ذخیره‌شده")
    val mapPackLabel: String get() = t("Map Pack", "بسته نقشه")
    val mapLabel: String get() = t("Map", "نقشه")
    val modulesLabel: String get() = t("Expansions & Promos", "بسته‌ها و افزودنی‌ها")
    val selectAll: String get() = t("Select All", "همه")
    val clearAll: String get() = t("Clear", "پاک کردن")
    val modulesSelected: String get() = t("modules", "ماژول")
    val allModulesEnabled: String get() = t("All modules enabled", "همه ماژول‌ها فعال")
    val noModulesEnabled: String get() = t("Base rules", "قوانین پایه")
    val mapRuleLabel: String get() = t("Map Special Rule", "قانون ویژه نقشه")
    val fabledChapterLabel: String get() = t("Fabled Chapter", "فصل افسانه‌ای")
    val randomChapter: String get() = t("Random chapter", "فصل تصادفی")
    fun modulesSummary(count: Int): String = t("$count modules", "${digits(count)} ماژول")
    fun seatsSummary(count: Int): String = t("$count engineers", "${digits(count)} مهندس")
    fun botSummary(levels: Set<Int>): String = when {
        levels.isEmpty() -> ""
        levels.size == 1 -> when (levels.first()) {
            1 -> botLevelOne
            2 -> botLevelTwo
            else -> botLevelThree
        }
        else -> t("Mixed bots", "ربات‌های ترکیبی")
    }
    val mapCountLabel: String get() = t("Germany & USA boards · 10 modules", "نقشه‌های آلمان و آمریکا · ۱۰ ماژول")
    val playerSeat: String get() = t("Seat", "صندلی")
    val botSeat: String get() = t("Bot", "ربات")
    val humanSeat: String get() = t("Human", "انسانی")
    val editNameHint: String get() = t("Player name", "نام بازیکن")

    // HUD & phases
    val cashLabel: String get() = t("Cash", "نقدینگی")
    val citiesLabel: String get() = t("Cities", "شهرها")
    val plantsLabel: String get() = t("Plants", "نیروگاه‌ها")
    val powerCapacityLabel: String get() = t("Power", "ظرفیت")
    val yourTurn: String get() = t("Your turn", "نوبت شما")
    val botThinking: String get() = t("Smart Bot is calculating…", "ربات هوشمند در حال محاسبه است…")
    val waitingFor: String get() = t("Waiting for", "در انتظار")
    val passDeviceTitle: String get() = t("Pass the device", "دستگاه را رد کنید")
    val passDeviceBody: String get() = t("Hand the table to the next engineer.", "میز را به مهندس بعدی بسپارید.")
    val tapToContinue: String get() = t("Tap to continue", "برای ادامه بزنید")
    val auctionTitle: String get() = t("Power Plant Auction", "مزایده نیروگاه")
    val currentMarketLabel: String get() = t("Current Market", "بازار فعلی")
    val futureMarketLabel: String get() = t("Future Market", "بازار آینده")
    val deckLabel: String get() = t("Draw Stack", "دسته کارت")
    val openAuction: String get() = t("Open Auction", "آغاز مزایده")
    val startAuctionAt: String get() = t("Open at", "شروع با")
    val currentBidLabel: String get() = t("Current Bid", "پیشنهاد فعلی")
    val highBidderLabel: String get() = t("Highest Bidder", "بالاترین پیشنهاد")
    val bidLabel: String get() = t("Bid", "پیشنهاد")
    val passLabel: String get() = t("Pass", "رد کردن")
    val passAuctionLabel: String get() = t("Pass Auction", "انصراف از مزایده")
    val auctionHint: String get() = t("Pick a current-market plant to open an auction, or pass.", "یک نیروگاه بازار فعلی را برای مزایده انتخاب کنید یا انصراف دهید.")
    val auctionActiveHint: String get() = t("Raise the bid or pass. The highest bidder pays and takes the plant.", "پیشنهاد را بالا ببرید یا رد کنید. بالاترین پیشنهاد می‌پردازد و نیروگاه را می‌برد.")
    val minimumBid: String get() = t("Minimum", "حداقل")
    val roundOneMustBuy: String get() = t("Round 1: every engineer must buy a plant.", "دور ۱: هر مهندس باید یک نیروگاه بخرد.")
    val noAuctionActive: String get() = t("No auction active", "مزایده فعالی نیست")
    val fuelMarketTitle: String get() = t("Fuel Market", "بازار سوخت")
    val fuelMarketHint: String get() = t("Tap fuel directly on the board track or expand it for full steppers.", "مستقیماً روی نوار سوخت تخته بزنید یا نمای کامل آن را باز کنید.")
    val buyFuelLabel: String get() = t("Buy Fuel", "خرید سوخت")
    val skipLabel: String get() = t("Skip", "رد شدن")
    val confirmLabel: String get() = t("Confirm", "تأیید")
    val cancelLabel: String get() = t("Cancel", "لغو")
    val totalCostLabel: String get() = t("Total Cost", "هزینه کل")
    val storageLabel: String get() = t("Storage", "انبار")
    val capacityLabel: String get() = t("Capacity", "ظرفیت")
    val availableLabel: String get() = t("Available", "موجود")
    val marketChoiceLabel: String get() = t("Resource Market", "بازار منابع")
    val marketOne: String get() = t("Market A", "بازار الف")
    val marketTwo: String get() = t("Market B", "بازار ب")
    val buildTitle: String get() = t("Build Network", "ساخت شبکه")
    val buildHint: String get() = t("Tap a city on the board to preview the cheapest route, then connect it.", "برای دیدن ارزان‌ترین مسیر روی شهر بزنید و سپس آن را متصل کنید.")
    val startNewGridLabel: String get() = t("Start a new grid", "آغاز شبکه جدید")
    val buildHereLabel: String get() = t("Connect City", "اتصال شهر")
    val endBuildTurnLabel: String get() = t("End Build Turn", "پایان نوبت ساخت")
    val connectionCostLabel: String get() = t("Connection", "اتصال")
    val citySlotCostLabel: String get() = t("City Slot", "جایگاه شهر")
    val externalCityLocked: String get() = t("External city opens in Step 2", "شهر بیرونی در مرحله ۲ باز می‌شود")
    val bureaucracyTitle: String get() = t("Bureaucracy", "بوروکراسی")
    val bureaucracyHint: String get() = t("Power your connected cities with stored fuel, collect income, then the next round begins.", "با سوخت ذخیره‌شده به شهرهای متصل برق برسانید، درآمد بگیرید و دور بعد آغاز می‌شود.")
    val collectPayoutsLabel: String get() = t("Power Cities & Collect", "برق‌رسانی و دریافت درآمد")
    val poweredCitiesLabel: String get() = t("Cities Powered", "شهرهای برق‌دار")
    val incomeLabel: String get() = t("Income", "درآمد")
    val fuelBurnedLabel: String get() = t("Fuel Burned", "سوخت مصرفی")
    val finalStandingsTitle: String get() = t("Final Standings", "نتایج نهایی")
    val winnerLabel: String get() = t("Grid Champion", "قهرمان شبکه")
    val powerableCitiesLabel: String get() = t("Powerable Cities", "شهرهای قابل برق‌رسانی")
    val playAgainLabel: String get() = t("Play Again", "بازی مجدد")
    val returnToHubLabel: String get() = t("Return to Hub", "بازگشت به هاب")
    val shareLabel: String get() = t("Shares", "سهم‌ها")
    val buyShareLabel: String get() = t("Buy Share (10 E)", "خرید سهم (۱۰ الکترو)")
    val useEspionageLabel: String get() = t("Use Espionage (5 E)", "استفاده از جاسوسی (۵ الکترو)")
    val buySubstationLabel: String get() = t("Install Substation (20 E)", "نصب پست برق (۲۰ الکترو)")
    val buyStorageTokenLabel: String get() = t("Pumped Storage (10 E)", "ذخیره‌سازی پمپی (۱۰ الکترو)")
    val ownedPlantsTitle: String get() = t("Your Power Plants", "نیروگاه‌های شما")
    val noPlantsLabel: String get() = t("No plants yet — win an auction first.", "هنوز نیروگاهی ندارید — ابتدا در مزایده برنده شوید.")
    val storedFuelLabel: String get() = t("Stored Fuel", "سوخت ذخیره‌شده")
    val networkLabel: String get() = t("Network", "شبکه")
    val logTitle: String get() = t("Grid Log", "گزارش شبکه")
    val menuTitle: String get() = t("Match Menu", "منوی بازی")
    val statusLabel: String get() = t("Status", "وضعیت")
    val mapLegendLabel: String get() = t("Map Legend", "راهنمای نقشه")
    val zoomInLabel: String get() = t("Zoom in", "بزرگ‌نمایی")
    val zoomOutLabel: String get() = t("Zoom out", "کوچک‌نمایی")
    val fitMapLabel: String get() = t("Fit Map", "نمایش کامل نقشه")
    val zoomHintLabel: String get() = t("Pinch to zoom · drag to pan · double-tap to fit", "برای بزرگ‌نمایی دو انگشتی بکشید · برای جابه‌جایی بکشید · دوبار بزنید تا کامل شود")
    val cityInspectorLabel: String get() = t("City Inspector", "بازرس شهر")
    val germanyFocusNote: String get() = t("Illustrated 42-city Germany (Step-3 Nuclear Phase-Out) & USA (Abundant Coal) tabletop boards with 10 optional expansion modules.", "تخته‌های مصور ۴۲ شهر آلمان (خروج هسته‌ای در مرحله ۳) و آمریکا (زغال‌سنگ فراوان) با ۱۰ ماژول اختیاری.")
    val legendCity: String get() = t("City node · houses show ownership", "گره شهر · خانه‌ها مالکیت را نشان می‌دهند")
    val legendEdge: String get() = t("Connection cost in Elektro", "هزینه اتصال به الکترو")
    val legendPath: String get() = t("Highlighted path = cheapest route", "مسیر روشن = ارزان‌ترین مسیر")
    val legendExternal: String get() = t("Dashed ring = external city (Step 2)", "حلقه خط‌چین = شهر بیرونی (مرحله ۲)")
    val legendBusbar: String get() = t("Copper busbar = connection", "شینه مسی = اتصال")
    val legendSockets: String get() = t("City lug · 3 sockets (10/15/20)", "گره شهر · ۳ جایگاه (۱۰/۱۵/۲۰)")
    val legendPlaque: String get() = t("Printed cost plaque", "پلاک هزینه چاپی")
    val legendRegion: String get() = t("Region wash + hatch", "رنگ و هاشور منطقه")
    val legendLeader: String get() = t("Leader line = displaced label", "خط راهنما = برچسب جابه‌جا‌شده")
    val operatingNoteTitle: String get() = t("Operating Note", "یادداشت عملیاتی")
    val operatingNoteBase: String get() = t("50 Elektro start · 10/15/20 city slots · Step 2 at 10/7/7/6/5 cities (2–6P) · 17 cities ends the game", "شروع با ۵۰ الکترو · جایگاه شهر ۱۰/۱۵/۲۰ · مرحله ۲ در ۱۰/۷/۷/۶/۵ شهر (۲ تا ۶ نفر) · پایان با ۱۷ شهر")
    val operatingNoteModules: String get() = t("Active modules", "ماژول‌های فعال")
    val inspectorPathLabel: String get() = t("Cheapest path", "ارزان‌ترین مسیر")
    val inspectorNoPathLabel: String get() = t("No route yet", "هنوز مسیری نیست")
    val disconnectedLabel: String get() = t("Disconnected", "قطع شده")
    val reconnectGraceLabel: String get() = t("Reconnect grace", "فرصت اتصال مجدد")
    val botTakeoverLabel: String get() = t("Smart Bot takeover", "کنترل ربات هوشمند")
    val reclaimSeatLabel: String get() = t("Reclaim Seat", "بازپس‌گیری صندلی")
    val selectPlantForToolLabel: String get() = t("Choose a plant", "یک نیروگاه انتخاب کنید")
    val toolAppliedLabel: String get() = t("Module action applied", "اقدام ماژول انجام شد")
    val mapRuleDefault: String get() = t("Standard Power Grid rules.", "قوانین استاندارد شبکه برق.")
    val roundBannerLabel: String get() = t("Round", "دور")
    val stepBannerLabel: String get() = t("Step", "مرحله")

    // Tutorial & rules
    val tutorialTitle: String get() = t("How to Play Power Grid", "آموزش شبکه برق")
    val tutorialSubtitle: String get() = t("A 60-second briefing for the grid.", "یک توجیه ۶۰ ثانیه‌ای برای شبکه.")
    val tutorialStep1Title: String get() = t("1 · Auction Power Plants", "۱ · مزایده نیروگاه‌ها")
    val tutorialStep1Body: String get() = t("The starter opens a current-market plant at its minimum bid. Others raise or pass. The winner pays and takes the plant; each engineer buys at most one plant per round.", "آغازکننده یک نیروگاه بازار فعلی را با حداقل قیمت پیشنهاد می‌دهد. دیگران پیشنهاد را بالا می‌برند یا رد می‌کنند. برنده می‌پردازد و نیروگاه را می‌برد؛ هر مهندس در هر دور حداکثر یک نیروگاه می‌خرد.")
    val tutorialStep2Title: String get() = t("2 · Buy Fuel", "۲ · خرید سوخت")
    val tutorialStep2Body: String get() = t("In reverse turn order, buy coal, oil, garbage (or biogas), and uranium. Each plant stores twice its fuel requirement. Fuel gets more expensive as the cheap spaces empty.", "به ترتیب معکوس نوبت، زغال‌سنگ، نفت، زباله (یا بیوگاز) و اورانیوم بخرید. هر نیروگاه دو برابر نیاز سوخت خود را ذخیره می‌کند. با خالی شدن جایگاه‌های ارزان، سوخت گران‌تر می‌شود.")
    val tutorialStep3Title: String get() = t("3 · Build the Network", "۳ · ساخت شبکه")
    val tutorialStep3Body: String get() = t("Your first city costs 10 Elektro. Later cities cost the cheapest route from your grid plus the next empty city slot (10 / 15 / 20). Step 2 opens second slots; Step 3 opens third slots.", "شهر اول ۱۰ الکترو هزینه دارد. شهرهای بعدی هزینه ارزان‌ترین مسیر از شبکه شما به‌علاوه جایگاه خالی بعدی شهر (۱۰ / ۱۵ / ۲۰) را دارند. مرحله ۲ جایگاه دوم و مرحله ۳ جایگاه سوم را باز می‌کند.")
    val tutorialStep4Title: String get() = t("4 · Bureaucracy", "۴ · بوروکراسی")
    val tutorialStep4Body: String get() = t("Burn stored fuel to power connected cities and earn Elektro from the payout table. Fuel replenishes each round, and the most-connected engineer starts next round.", "با سوزاندن سوخت ذخیره‌شده به شهرهای متصل برق برسانید و از جدول پرداخت الکترو بگیرید. هر دور سوخت بازپُر می‌شود و مهندس با بیشترین شهر دور بعد را آغاز می‌کند.")
    val tutorialStep5Title: String get() = t("5 · Expansions & Victory", "۵ · بسته‌ها و پیروزی")
    val tutorialStep5Body: String get() = t("Play on the 42-city Germany board with 10 optional module toggles. The game ends when an engineer reaches 17 cities. Most powerable cities wins; ties go to cash, then city count.", "روی نقشه ۴۲ شهری آلمان با ۱۰ ماژول اختیاری بازی کنید. بازی وقتی تمام می‌شود که یک مهندس به ۱۷ شهر برسد. بیشترین شهر قابل برق‌رسانی برنده است؛ در تساوی، نقدینگی و سپس تعداد شهرها ملاک است.")
    val tutorialStartSetup: String get() = t("Set Up a Grid", "چیدمان شبکه")
    val rulesTitle: String get() = t("Power Grid Rules", "قوانین شبکه برق")
    val rulesQuickStartTitle: String get() = t("Quick Start", "شروع سریع")
    val rulesQuickStartBody: String get() = t("Each engineer starts with 50 Elektro. Every round: auction plants, buy fuel in reverse order, build cities in reverse order, then power cities for income.", "هر مهندس با ۵۰ الکترو شروع می‌کند. هر دور: مزایده نیروگاه، خرید سوخت به ترتیب معکوس، ساخت شهر به ترتیب معکوس و سپس برق‌رسانی برای درآمد.")
    val rulesScoringTitle: String get() = t("End Game & Tie-Breakers", "پایان بازی و تساوی")
    val rulesScoringBody: String get() = t("Reaching 17 cities ends the match after building. Rank by powerable cities, then cash (including share value), then connected cities.", "رسیدن به ۱۷ شهر بازی را پس از ساخت پایان می‌دهد. رتبه‌بندی بر اساس شهرهای قابل برق‌رسانی، سپس نقدینگی (با ارزش سهم‌ها) و سپس شهرهای متصل است.")
    val rulesExpansionTitle: String get() = t("Board & Modules", "نقشه و ماژول‌ها")
    val rulesExpansionBody: String get() = t("Play the Germany board with optional module toggles (Deck 2, Flux Generator, Substations, Storage, Stock Companies, Fabled chapters, and more). Additional regional maps are planned for future updates.", "نقشه آلمان را با ماژول‌های اختیاری (دسته ۲، مولد شارش، پست برق، انبار، شرکت‌های سهامی، فصل‌های افسانه‌ای و موارد دیگر) بازی کنید. نقشه‌های منطقه‌ای بیشتر برای به‌روزرسانی‌های آینده برنامه‌ریزی شده‌اند.")
    val rulesBotTitle: String get() = t("Smart Bots & Disconnects", "ربات‌های هوشمند و قطعی")
    val rulesBotBody: String get() = t("Disconnected engineers get a 90-second grace window before a deterministic Smart Bot takes over. Reconnecting reclaims the seat immediately.", "مهندس قطع‌شده ۹۰ ثانیه فرصت دارد تا ربات هوشمند کنترل را بگیرد. با اتصال مجدد، صندلی فوراً بازپس گرفته می‌شود.")
}
