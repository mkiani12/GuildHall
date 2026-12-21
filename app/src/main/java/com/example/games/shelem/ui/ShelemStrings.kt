package com.example.games.shelem.ui

import com.example.games.shelem.model.ShelemBotNames
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemRulesText
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemTableTheme

/**
 * Self-contained bilingual copy for the Shelem module. The root GuildHall
 * locale is passed in, so switching EN/FA in settings updates every screen.
 */
class ShelemStringBundle(val isPersian: Boolean) {

    private fun t(en: String, fa: String): String = if (isPersian) fa else en

    fun digits(value: Int): String =
        if (isPersian) ShelemRulesText.toPersianDigits(value) else value.toString()

    fun number(value: Int): String = digits(value)

    fun seatName(rawName: String): String = ShelemBotNames.displayName(rawName, isPersian)

    val title: String get() = t("Shelem", "شلم")
    val subtitle: String get() = t(
        "Persian bidding and trick-taking, played counter-clockwise.",
        "حراج و دست‌خوانی ایرانی، در جهت خلاف عقربه‌های ساعت.",
    )
    val tagline: String get() = t(
        "Bid the table, name the trump, and bury the widow.",
        "تعهد بده، حکم را تعیین کن و زمین را دفن کن.",
    )

    val back: String get() = t("Back", "بازگشت")
    val close: String get() = t("Close", "بستن")
    val cancel: String get() = t("Cancel", "انصراف")
    val confirm: String get() = t("Confirm", "تأیید")
    val apply: String get() = t("Apply", "اعمال")
    val rules: String get() = t("Rules", "قوانین")
    val tutorial: String get() = t("How to play", "آموزش بازی")
    val scoreboard: String get() = t("Scoreboard", "جدول امتیاز")
    val history: String get() = t("Table log", "تاریخ میز")
    val designStudio: String get() = t("Deck & table studio", "استودیوی دسته و میز")
    val settings: String get() = t("Settings", "تنظیمات")

    val play: String get() = t("Play", "بازی")
    val resume: String get() = t("Resume", "ادامه")
    val restart: String get() = t("Restart", "شروع دوباره")
    val startMatch: String get() = t("Deal the first hand", "پخش دست اول")
    val ready: String get() = t("Ready", "آماده")
    val waiting: String get() = t("Waiting", "در انتظار")
    val you: String get() = t("You", "شما")
    val bot: String get() = t("Bot", "ربات")
    val host: String get() = t("Host", "میزبان")
    val guest: String get() = t("Guest", "مهمان")
    val open: String get() = t("Open", "باز")
    val join: String get() = t("Join", "پیوستن")
    val scan: String get() = t("Scan nearby tables", "جستجوی میزهای نزدیک")
    val hostNearby: String get() = t("Host a nearby table", "میزبانی میز نزدیک")
    val nearby: String get() = t("Nearby Wi-Fi / Bluetooth", "وای‌فای / بلوتوث نزدیک")
    val passAndPlay: String get() = t("Pass & Play", "همه روی یک دستگاه")
    val online: String get() = t("Online room", "اتاق آنلاین")
    val leaveTable: String get() = t("Leave table", "ترک میز")
    val leaveTableBody: String get() = t(
        "Your local match is saved automatically. Leave the table?",
        "مسابقه محلی شما خودکار ذخیره می‌شود. میز را ترک می‌کنید؟",
    )
    val yourTeam: String get() = t("Your team", "تیم شما")
    val opponents: String get() = t("Opponents", "حریفان")
    val exitMatch: String get() = t("Exit match", "خروج از مسابقه")
    val tableRules: String get() = t("Table rules", "قواعد میز")

    val players: String get() = t("Players", "بازیکنان")
    val playerCount: String get() = t("Table size", "تعداد بازیکنان")
    val threePlayers: String get() = t("3 players", "۳ نفره")
    val fourPlayers: String get() = t("4 players", "۴ نفره")
    val fivePlayers: String get() = t("5 players", "۵ نفره")
    val classicDeck: String get() = t("Classic deck", "دسته کلاسیک")
    val jokerDeck: String get() = t("With jokers", "با جوکر")
    val targetScore: String get() = t("Target score", "امتیاز هدف")
    val seats: String get() = t("Seats", "صندلی‌ها")
    val addSeat: String get() = t("Add seat", "افزودن صندلی")
    val removeSeat: String get() = t("Remove seat", "حذف صندلی")
    val playerName: String get() = t("Player name", "نام بازیکن")
    val difficulty: String get() = t("Difficulty", "سختی")
    val easy: String get() = t("Easy", "آسان")
    val medium: String get() = t("Medium", "متوسط")
    val hard: String get() = t("Hard", "سخت")
    val human: String get() = t("Human", "انسان")
    val makeBot: String get() = t("Make bot", "تبدیل به ربات")
    val makeHuman: String get() = t("Make human", "تبدیل به انسان")

    fun difficultyLabel(value: ShelemDifficulty): String = when (value) {
        ShelemDifficulty.EASY -> easy
        ShelemDifficulty.MEDIUM -> medium
        ShelemDifficulty.HARD -> hard
    }

    fun playerCountLabel(value: ShelemPlayerCount): String = when (value) {
        ShelemPlayerCount.THREE -> threePlayers
        ShelemPlayerCount.FOUR -> fourPlayers
        ShelemPlayerCount.FIVE -> fivePlayers
    }

    fun deckSkinName(skin: ShelemDeckSkin): String = if (isPersian) skin.nameFa else skin.nameEn
    fun deckSkinBlurb(skin: ShelemDeckSkin): String = if (isPersian) skin.blurbFa else skin.blurbEn
    fun tableThemeName(theme: ShelemTableTheme): String = if (isPersian) theme.nameFa else theme.nameEn
    fun tableThemeBlurb(theme: ShelemTableTheme): String = if (isPersian) theme.blurbFa else theme.blurbEn

    val deckPreview: String get() = t("Unified deck", "دسته یکپارچه")
    val tablePreview: String get() = t("Carpet table", "میز فرش")
    val chooseDeck: String get() = t("Choose a deck", "یک دسته انتخاب کنید")
    val chooseTable: String get() = t("Choose a table", "یک میز انتخاب کنید")
    val designLiveHint: String get() = t(
        "Every card, opponent stack, trick and scoreboard uses the same chosen deck.",
        "همه کارت‌ها، دست حریفان، دست‌های وسط و جدول امتیاز از همین دسته استفاده می‌کنند.",
    )
    val barcodeCard: String get() = t("Barcode (5 players)", "بارکد (۵ نفره)")
    val threePlayerClassicNote: String get() = t(
        "Classic three-player deals 15 cards each + a 7-card widow for 180 points. Choose Jokers for your custom 16 + 6 deal and the 220-point table.",
        "سه‌نفره کلاسیک ۱۵ کارت برای هر نفر و ۷ کارت زمین می‌دهد (۱۸۰ امتیاز). برای میز سفارشی ۱۶ + ۶ و ۲۲۰ امتیازی، جوکر را انتخاب کنید.",
    )
    val fivePlayerClassicNote: String get() = t(
        "The five-player table always uses the full 55-card deck: both jokers and the 25-point Barcode. That deals 10 cards each and leaves a 5-card widow, for 215 points.",
        "میز پنج‌نفره همیشه با دسته ۵۵ کارتی کامل بازی می‌شود: هر دو جوکر و بارکد ۲۵ امتیازی. ۱۰ کارت برای هر نفر و ۵ کارت زمین، در مجموع ۲۱۵ امتیاز.",
    )
    val barcodeHelp: String get() = t(
        "Worth 25 points. It beats the red joker and appears only in the five-player table.",
        "۲۵ امتیاز دارد، از جوکر قرمز بالاتر است و فقط در میز پنج‌نفره ظاهر می‌شود.",
    )

    // Look studio (Cinema Majlis projection booth)
    val themeStudio: String get() = t("Theme studio", "استودیوی تم")
    val lookPickerTitle: String get() = t("The projection booth", "اتاق نمایش")
    val lookPickerHint: String get() = t(
        "Faces, backs, stacks and the table recolour together.",
        "رو، پشت، دسته‌ها، دست حریفان و میز با هم رنگ می‌گیرند.",
    )
    val cardFront: String get() = t("Card front", "روی کارت")
    val cardBack: String get() = t("Card back", "پشت کارت")
    val frontAndBack: String get() = t("Front and back", "رو و پشت")
    val flipCard: String get() = t("Flip card", "برگرداندن کارت")
    val showBack: String get() = t("Show back", "نمایش پشت")
    val showFront: String get() = t("Show front", "نمایش رو")
    val selectedState: String get() = t("Selected", "انتخاب‌شده")
    val applyLook: String get() = t("Apply look", "اعمال ظاهر")
    val done: String get() = t("Done", "انجام شد")

    fun deckStyleDescription(name: String): String =
        t("$name, front and back", "$name، رو و پشت")

    fun tableThemeDescription(name: String): String =
        t("$name, table theme", "$name، تم میز")

    val trump: String get() = t("Trump", "حکم")
    val noTrumpYet: String get() = t("Trump not named yet", "حکم هنوز مشخص نشده")
    val declarer: String get() = t("Declarer", "حاکم")
    val partner: String get() = t("Partner", "شریک")
    val solo: String get() = t("Solo", "تنها")
    val declaringTeam: String get() = t("Declaring team", "تیم حاکم")
    val defendingTeam: String get() = t("Defending team", "تیم مدافع")
    val partnerTeam: String get() = t("Partnered 3 vs 2", "۳ در برابر ۲")
    val soloTeam: String get() = t("Solo 1 vs 4", "تنها ۱ در برابر ۴")
    val team: String get() = t("Team", "تیم")

    val bidding: String get() = t("Bidding", "حراج")
    val bid: String get() = t("Bid", "تعهد")
    val pass: String get() = t("Pass", "پاس")
    val passBid: String get() = t("Pass bid", "پاس دادن")
    val currentBid: String get() = t("Current bid", "تعهد فعلی")
    val highestBid: String get() = t("Highest bid", "بالاترین تعهد")
    val noBid: String get() = t("No bid yet", "هنوز تعهدی نیست")
    val openingBid: String get() = t("Opening bid", "تعهد آغازین")
    val bidAmount: String get() = t("Bid amount", "مبلغ تعهد")
    val makeBid: String get() = t("Make this bid", "این تعهد را می‌دهم")
    val bidHint: String get() = t(
        "Bids rise in fives. Pass once and you are out of this auction.",
        "تعهدها پنج‌پنج بالا می‌روند. یک بار پاس بدهید، از این حراج خارج می‌شوید.",
    )
    val waitingForBid: String get() = t("Waiting for a bid…", "در انتظار تعهد…")
    val allPassRedeal: String get() = t("Everyone passed — redealing.", "همه پاس دادند — دوباره پخش می‌شود.")
    val bidWon: String get() = t("Bid won", "حراج برده شد")
    val partnerSelection: String get() = t("Partner selection", "انتخاب شریک")
    val choosePartner: String get() = t("Ask someone to partner", "از کسی برای شریک شدن بخواه")
    val partnerAskHint: String get() = t(
        "In five-player Shelem the declarer may recruit one partner. If nobody accepts, play solo 1 vs 4.",
        "در شلم پنج‌نفره حاکم می‌تواند یک شریک انتخاب کند. اگر کسی قبول نکند، تنها و ۱ در برابر ۴ بازی می‌کند.",
    )
    val goSolo: String get() = t("Play solo", "تنها بازی می‌کنم")
    val asking: String get() = t("Asking", "در حال پرسیدن")
    val accept: String get() = t("Accept", "قبول")
    val decline: String get() = t("Decline", "رد")
    val partnerAccepted: String get() = t("Partner accepted", "شریک پذیرفت")
    val partnerDeclined: String get() = t("Partner declined", "شریک رد کرد")
    val recommended: String get() = t("Recommended", "پیشنهادی")
    val previousHighest: String get() = t("Previous highest bidder", "بالاترین تعهد قبلی")
    val highestBidderLabel: String get() = t("Highest bidder", "بالاترین پیشنهاددهنده")

    // Phase console / bid stepper
    val consoleAuction: String get() = t("The auction", "حراج")
    val consolePlay: String get() = t("The play", "بازی")
    val consoleBury: String get() = t("The bury", "دفن")
    val minimumBid: String get() = t("Minimum", "کمینه")
    val maximumBid: String get() = t("Maximum", "بیشینه")
    val bidStepLabel: String get() = t("Step", "گام")
    val decreaseBid: String get() = t("Decrease bid", "کاهش تعهد")
    val increaseBid: String get() = t("Increase bid", "افزایش تعهد")
    val confirmBid: String get() = t("Confirm bid", "ثبت تعهد")
    val shelemShortcut: String get() = t("SUPER SHELEM", "سوپر شلم")
    val yourCue: String get() = t("Your cue", "نوبت شما")
    val burySelectedShort: String get() = t("Bury selected", "دفن انتخاب‌شده‌ها")
    val noLegalBid: String get() = t(
        "No legal bid remains at this table.",
        "در این میز تعهد مجاز دیگری نمانده است.",
    )
    val highestBidderCannotPass: String get() = t(
        "The highest bidder cannot pass.",
        "بالاترین پیشنهاددهنده نمی‌تواند پاس کند.",
    )

    fun minMaxLine(minimum: Int, maximum: Int): String = t(
        "MIN ${digits(minimum)} · MAX ${digits(maximum)}",
        "کمینه ${digits(minimum)} · بیشینه ${digits(maximum)}",
    )

    fun toBid(playerName: String): String =
        t("$playerName to bid", "نوبت $playerName")

    fun waitingForPlayer(playerName: String): String =
        t("Waiting · $playerName", "در انتظار · $playerName")

    fun buryCount(count: Int): String =
        t("Bury ${digits(count)}", "دفن ${digits(count)}")

    fun yourCueFollow(suit: String): String =
        t("Your cue · follow ${suit.uppercase()}", "نوبت شما · $suit را دنبال کن")

    fun bidValueAnnouncement(value: Int, minimum: Int, maximum: Int): String = t(
        "Bid ${digits(value)}, minimum ${digits(minimum)}, maximum ${digits(maximum)}",
        "تعهد ${digits(value)}، کمینه ${digits(minimum)}، بیشینه ${digits(maximum)}",
    )

    fun confirmBidValue(value: Int): String =
        t("Confirm bid ${digits(value)}", "ثبت تعهد ${digits(value)}")

    fun decreaseBidBy(step: Int): String =
        t("Decrease bid by ${digits(step)}", "کاهش تعهد به اندازه ${digits(step)}")

    fun increaseBidBy(step: Int): String =
        t("Increase bid by ${digits(step)}", "افزایش تعهد به اندازه ${digits(step)}")

    val widow: String get() = t("Widow", "زمین")
    val widowHint: String get() = t(
        "You took the widow. Bury the same number of cards face-down; their points still count for your team.",
        "زمین را برداشتید. به همان تعداد کارت رو‌به‌پایین دفن کنید؛ امتیازشان برای تیم شما حساب می‌شود.",
    )
    val buried: String get() = t("Buried", "دفن‌شده")
    val chooseCardsToBury: String get() = t("Choose cards to bury", "کارت‌های دفن را انتخاب کنید")
    val burySelected: String get() = t("Bury selected cards", "دفن کارت‌های انتخاب‌شده")
    val selectedCount: String get() = t("Selected", "انتخاب‌شده")

    val soloTrump: String get() = t("Declare Hokm", "اعلام حکم")
    val soloTrumpHint: String get() = t(
        "Only the five-player Solo table declares Hokm before trick 1. The declarer then leads a card of that suit. Every other table declares trump with the first suit card played.",
        "فقط میز تک‌نفره پنج‌نفره حکم را پیش از دست اول اعلام می‌کند و حاکم باید کارت اول را از همان خال بازی کند. در بقیه میزها اولین کارت خال، حکم را مشخص می‌کند.",
    )
    val firstLeadDeclaresHokm: String get() = t("First card declares Hokm", "کارت اول حکم را اعلام می‌کند")
    val firstLeadDeclaresHokmHint: String get() = t(
        "Hokm is not declared after the bury. The first suit card led sets trump; Jokers and Barcode cannot open this lead.",
        "حکم پس از دفن اعلام نمی‌شود. اولین کارت خالِ بازی‌شده حکم را مشخص می‌کند؛ جوکر و بارکد نمی‌توانند شروع کنند.",
    )
    val widowPickedLegend: String get() = t(
        "Gold-glowed cards came from the widow you picked up.",
        "کارت‌های با درخشش طلایی از زمینی هستند که برداشتید.",
    )
    val singletonReveal: String get() = t("Singleton trump revealed", "حکم تک‌کارت رو شد")
    val forcedCards: String get() = t("Forced singleton trumps", "حکم‌های تک‌کارت اجباری")

    val playing: String get() = t("Playing", "در حال بازی")
    val yourTurn: String get() = t("Your turn", "نوبت شما")
    val turnOf: String get() = t("Turn", "نوبت")
    val openingLead: String get() = t("Opening lead names trump", "کارت اول حکم را مشخص می‌کند")
    val openingLeadHint: String get() = t(
        "After the bury, the declarer leads a suit card; that suit becomes Hokm. Jokers and Barcode cannot open this lead. Only five-player Solo declares Hokm up front.",
        "پس از دفن، حاکم یک کارت خال بازی می‌کند و همان خال حکم می‌شود. جوکر و بارکد نمی‌توانند شروع کنند. فقط تک‌نفره پنج‌نفره حکم را از پیش اعلام می‌کند.",
    )
    val followSuit: String get() = t("Follow the led suit", "خالِ بازی‌شده را دنبال کن")
    val freePlay: String get() = t("You are void — play any card", "خالی هستید — هر کارتی می‌توانید بازی کنید")
    val trick: String get() = t("Trick", "دست")
    val trickPoints: String get() = t("Trick points", "امتیاز دست")
    val tricksWon: String get() = t("Tricks", "دست‌ها")
    val pointsCaptured: String get() = t("Points", "امتیاز")
    val cardsLeft: String get() = t("Cards", "کارت")
    val hand: String get() = t("Your hand", "دست شما")
    val tableCenter: String get() = t("Table", "میز")
    val discardPile: String get() = t("Buried pile", "پشته دفن")
    val cards: String get() = t("cards", "کارت")
    val noCards: String get() = t("No cards", "بدون کارت")
    val waitingForOthers: String get() = t("Waiting for the table…", "در انتظار میز…")
    val botThinking: String get() = t("Thinking…", "در حال فکر…")
    val lastTrick: String get() = t("Last trick", "دست قبلی")
    val wonBy: String get() = t("Won by", "برنده")
    val youWonTrick: String get() = t("You won the trick", "دست را بردید")
    val mazo: String get() = t("Counter-clockwise", "خلاف عقربه‌های ساعت")

    // Stage, plaques and identity strip
    val scene: String get() = t("SCENE", "صحنه")
    val take: String get() = t("TAKE", "برداشت")
    val dealer: String get() = t("Dealer", "پخش‌کننده")
    val dealing: String get() = t("Dealing…", "در حال پخش…")
    val dealInProgress: String get() = t(
        "Deal in progress",
        "پخش دست در جریان است",
    )
    val stock: String get() = t("Stock", "دسته")
    val scores: String get() = t("Scores", "امتیازها")
    val seatLabel: String get() = t("Seat", "صندلی")
    val passed: String get() = t("Passed", "پاس‌شده")
    val revealed: String get() = t("Revealed", "روشده")
    val defender: String get() = t("Defender", "مدافع")
    val cardsShort: String get() = t("Cards", "کارت")
    val pointsShort: String get() = t("Pts", "امتیاز")
    val tricksShort: String get() = t("Tricks", "دست")
    val tableTotal: String get() = t("Table total", "مجموع میز")

    val handScoring: String get() = t("Hand scored", "امتیاز دست")
    val contractMade: String get() = t("Contract made", "تعهد انجام شد")
    val contractFailed: String get() = t("Contract failed", "تعهد انجام نشد")
    val doubleNegative: String get() = t("Double negative (yassa)", "منفی دوبرابر (یاسا)")
    val slam: String get() = t("Super Shelem — all the points", "سوپر شلم — همه امتیازها")
    val round: String get() = t("Hand", "دست")
    val total: String get() = t("Total", "مجموع")
    val nextHand: String get() = t("Next hand", "دست بعد")
    val matchOver: String get() = t("Match over", "پایان مسابقه")
    val matchClosed: String get() = t("Match closed", "مسابقه بسته شد")
    val matchClosedBody: String get() = t(
        "The online room is no longer available. You can return to the hall.",
        "اتاق آنلاین دیگر در دسترس نیست. می‌توانید به تالار برگردید.",
    )
    val winner: String get() = t("Winner", "برنده")
    val teamWins: String get() = t("wins the match", "برنده مسابقه شد")
    val playAgain: String get() = t("New match", "مسابقه جدید")
    val backToLobby: String get() = t("Back to lobby", "بازگشت به لابی")
    val targetReached: String get() = t("Target reached", "به امتیاز هدف رسید")
    val cardPoints: String get() = t("Card points", "امتیاز کارت")
    val trickPointsLabel: String get() = t("Trick points", "امتیاز دست‌ها")
    val earned: String get() = t("Earned", "کسب‌شده")
    val delta: String get() = t("This hand", "این دست")
    val cumulative: String get() = t("Match total", "مجموع مسابقه")

    // Score ribbon, standings and penalty band
    val declaringShort: String get() = t("Declaring", "حاکم")
    val defendingShort: String get() = t("Defending", "مدافع")
    val lastHandChip: String get() = t("Last hand", "دست قبل")
    val yourSide: String get() = t("Your side", "طرف شما")
    val leadingBid: String get() = t("Leading bid", "تعهد پیشرو")
    val fieldLabel: String get() = t("Field", "میدان")
    val contractShort: String get() = t("Contract", "تعهد")
    val highBid: String get() = t("High bid", "بالاترین تعهد")
    val roundShort: String get() = t("Round", "دست")
    val targetLabel: String get() = t("Target", "هدف")
    val standings: String get() = t("Standings", "رتبه‌بندی")
    val penaltyThreshold: String get() = t("Penalty threshold", "آستانه جریمه")
    val penaltyZones: String get() = t("Penalty zones", "بازه‌های جریمه")
    val simplePenalty: String get() = t("Simple penalty", "جریمه ساده")
    val doublePenalty: String get() = t("Double penalty", "جریمه دوبرابر")
    val noDouble: String get() = t("No double", "بدون دوبرابر")
    val cardPointsShort: String get() = t("CP", "امتیاز کارت")

    fun defendersAtOrAbove(threshold: Int): String =
        t("DEF ≥ ${digits(threshold)} CP", "مدافع ≥ ${digits(threshold)} امتیاز کارت")

    fun declarerBelow(threshold: Int): String =
        t("DECL < ${digits(threshold)} CP", "حاکم < ${digits(threshold)} امتیاز کارت")

    fun simplePenaltyAmount(amount: Int): String =
        t("Simple −${digits(amount)}", "ساده −${digits(amount)}")

    fun doublePenaltyAmount(amount: Int): String =
        t("Double −${digits(amount)}", "دوبرابر −${digits(amount)}")

    fun simplePenaltyAnnouncement(amount: Int): String =
        t("Simple penalty ${digits(amount)}", "جریمه ساده ${digits(amount)}")

    fun doublePenaltyAnnouncement(amount: Int): String =
        t("Double penalty ${digits(amount)}", "جریمه دوبرابر ${digits(amount)}")

    fun scoreBarDescription(
        leftName: String,
        leftScore: Int,
        rightName: String,
        rightScore: Int,
        target: Int,
    ): String = t(
        "$leftName ${digits(leftScore)}, $rightName ${digits(rightScore)}, target ${digits(target)}",
        "$leftName ${digits(leftScore)}، $rightName ${digits(rightScore)}، هدف ${digits(target)}",
    )

    val privacyCurtainTitle: String get() = t("Pass the device", "دستگاه را رد کنید")
    val privacyCurtainBody: String get() = t(
        "Hand the table to the next player. Cards stay covered until they are ready.",
        "میز را به بازیکن بعدی بدهید. کارت‌ها تا آماده‌شدن او پوشیده می‌مانند.",
    )
    val privacyCurtainReady: String get() = t("I am ready", "آماده‌ام")
    val privacyCurtainNext: String get() = t("Next seat", "صندلی بعدی")
    val privacyCurtainBot: String get() = t("Bots play with covered hands", "ربات‌ها با دست پوشیده بازی می‌کنند")

    val savedMatch: String get() = t("Saved match", "مسابقه ذخیره‌شده")
    val resumeSaved: String get() = t("Resume saved match", "ادامه مسابقه ذخیره‌شده")
    val discardSaved: String get() = t("Discard save", "حذف ذخیره")
    val noSavedMatch: String get() = t("No saved Shelem match", "مسابقه ذخیره‌شده‌ای نیست")
    val saveProgress: String get() = t(
        "Pass-and-play matches save automatically between hands.",
        "مسابقه‌های همه‌روی-یک-دستگاه بین دست‌ها خودکار ذخیره می‌شوند.",
    )
    val onlineWaiting: String get() = t("Waiting for the host to deal", "در انتظار شروع میزبان")
    val onlineRoom: String get() = t("Online room", "اتاق آنلاین")
    val onlineReadyHint: String get() = t(
        "The host controls the deal, bots and table flow. Your hand is shown only on your device.",
        "میزبان پخش، ربات‌ها و جریان میز را کنترل می‌کند. دست شما فقط روی دستگاه خودتان دیده می‌شود.",
    )
    val connectionLost: String get() = t("Connection lost", "ارتباط قطع شد")
    val reconnecting: String get() = t("Reconnecting…", "در حال اتصال…")
    val reconnect: String get() = t("Reconnect", "اتصال دوباره")
    val reconnectHint: String get() = t(
        "The table resyncs automatically when the link returns.",
        "با بازگشت ارتباط، میز به‌طور خودکار هم‌گام می‌شود.",
    )
    val waitingForHost: String get() = t("Waiting for the host", "در انتظار میزبان")
    val youAreHost: String get() = t("You are the host", "شما میزبان هستید")

    val rulesIntro: String get() = t(
        "Shelem is a Persian point-trick game. In the classic four-player table the declarer's team must collect at least its bid; the defenders always keep what they take. The declarer's buried widow counts as one extra trick.",
        "شلم یک بازی امتیازی ایرانی است. در میز کلاسیک چهارنفره، تیم حاکم باید حداقل به اندازه تعهدش امتیاز بگیرد؛ تیم مدافع همیشه آنچه گرفته را نگه می‌دارد. کارت‌های دفن‌شده حاکم یک دست اضافه حساب می‌شوند.",
    )

    fun rulesSections(rules: ShelemRules): List<Pair<String, String>> = listOf(
        t("The deck", "دسته") to t(
            "Standard 52 cards. A, 10 and 5 score; A and 10 are 10 points, 5 is 5. Each trick is 5 points. Jokers are optional: black = 15, red = 20. The five-player table adds the 25-point Barcode above the red joker.",
            "۵۲ کارت استاندارد. تک و ده ۱۰ امتیاز، پنج ۵ امتیاز. هر دست ۵ امتیاز. جوکرها اختیاری‌اند: سیاه ۱۵ و قرمز ۲۰. میز پنج‌نفره کارت ۲۵ امتیازی بارکد را بالاتر از جوکر قرمز اضافه می‌کند.",
        ),
        t("The deal", "پخش") to t(
            "Cards are dealt counter-clockwise. Four-player: 12 each plus a 4-card widow (6 with jokers). Three-player custom table: 16 each plus 6 on the table with jokers. Five-player: 10 each plus a 5-card widow with jokers and Barcode.",
            "کارت‌ها خلاف عقربه‌های ساعت پخش می‌شوند. چهارنفره: ۱۲ کارت برای هر نفر و ۴ کارت زمین (با جوکر ۶). سه‌نفره سفارشی: با جوکر ۱۶ کارت هر نفر و ۶ کارت زمین. پنج‌نفره: با جوکر و بارکد ۱۰ کارت هر نفر و ۵ کارت زمین.",
        ),
        t("Bidding", "حراج") to t(
            "The player left of the dealer opens. Bids are multiples of 5 from 100 up to all the points on the table. A player who passes is out. The highest bidder becomes the declarer, takes the widow and buries the same number of cards. The Super Shelem button bids the full table total on every table size.",
            "بازیکن سمت چپ پخش‌کننده شروع می‌کند. تعهدها مضربی از ۵ از ۱۰۰ تا تمام امتیازهای میز هستند. هر کس پاس بدهد خارج می‌شود. بالاترین پیشنهاد حاکم می‌شود، زمین را برمی‌دارد و به همان تعداد کارت دفن می‌کند. دکمه سوپر شلم در همه حالت‌های بازیکن، کل امتیاز میز را تعهد می‌دهد.",
        ),
        t("Trump", "حکم") to t(
            "After the bury the declarer leads first, and that first suit card becomes trump (Hokm). Jokers and Barcode cannot make that opening lead. Only the five-player solo table announces Hokm up front before trick 1.",
            "پس از دفن، حاکم اول بازی می‌کند و اولین کارت خال، حکم می‌شود. جوکر و بارکد نمی‌توانند شروع کنند. فقط میز تک‌نفره پنج‌نفره حکم را پیش از دست اول اعلام می‌کند.",
        ),
        t("Following suit", "دنبال کردن خال") to t(
            "Follow the led suit if you can. Jokers and Barcode have no suit and never count as following it. If you are void you may play any card, including trump or a special. A special-led trick has no led suit, so anyone may play anything. The highest trump wins a trick; if no trump is played, the highest card of the led suit wins. Barcode beats red joker beats black joker.",
            "اگر می‌توانید خالِ بازی‌شده را دنبال کنید. جوکر و بارکد خال ندارند و هرگز به‌عنوان دنبال کردن خال حساب نمی‌شوند. اگر خالی هستید هر کارتی می‌توانید بازی کنید، از جمله حکم یا کارت ویژه. دستی که با کارت ویژه شروع شود خالِ شروع ندارد و همه هر کارتی می‌توانند بازی کنند. بالاترین حکم دست را می‌برد؛ اگر حکمی بازی نشود، بالاترین کارت خالِ شروع. بارکد از جوکر قرمز و جوکر قرمز از جوکر سیاه بالاتر است.",
        ),
        t("Scoring", "امتیازدهی") to t(
            "In 4P the declaring team scores the points it actually took, while each defender keeps their own capture. In 3P/5P scoring is individual: every declaring seat (the declarer and a recruited 5P partner) receives the contract result; made normal bids pay the bid per seat, and a failed contract is −bid per seat. A normal-bid Shelem (the declaring side wins every trick) pays 2× the bid per seat (e.g. 120 → 240). Super Shelem (bidding the full table total) pays 3× the max score if every trick is won (4P 200 → 600), loses the max score if even one trick is lost (4P −200), and doubles that loss to −2× the max score when the declaring side fails to reach half the table (3P below 110, 4P below 100, 5P below 110). Defenders always score only the cards and tricks they personally captured.",
            "در ۴ نفره تیم حاکم امتیاز واقعی خودش را می‌گیرد و هر مدافع امتیاز دست‌های خودش را. در ۳ و ۵ نفره امتیازها فردی است: هر صندلی حاکم (حاکم و شریک انتخابی ۵ نفره) نتیجه قرارداد را می‌گیرد؛ تعهد عادی ساخته‌شده برای هر صندلی به اندازه تعهد است و تعهد شکسته −تعهد است. شلم با تعهد عادی (بردن همه دست‌ها) برای هر صندلی ۲ برابر تعهد است (مثلاً ۱۲۰ → ۲۴۰). سوپر شلم (تعهد کل امتیاز میز) در صورت بردن همه دست‌ها ۳× بیشترین امتیاز را می‌دهد (۴نفره ۲۰۰ → ۶۰۰)، با از دست دادن حتی یک دست کل امتیاز میز را منفی می‌کند (۴نفره ۲۰۰−)، و اگر به نصف امتیاز میز هم نرسد (۳نفره کمتر از ۱۱۰، ۴نفره کمتر از ۱۰۰، ۵نفره کمتر از ۱۱۰) جریمه ۲× کل امتیاز میز می‌شود. مدافع همیشه فقط کارت و دست‌های خودش را می‌گیرد.",
        ),
        t("Custom variants", "واریانت‌های سفارشی") to t(
            "Three-player is 1 vs 2 with no partner, so a failed normal 3P contract is a single −bid unless the bid was 110 or more and defenders took more than half the table. Five-player lets the declarer recruit a partner for 3 vs 2; if nobody accepts, the declarer plays solo 1 vs 4. A 5P solo failure on a normal bid is also a single −bid; only a partnered 5P failure below half the table doubles both declaring seats. Super Shelem always doubles below half on every table, including 5P Solo. Because the sides rotate each hand, 3p/5p matches track individual cumulative scores; a tie at the target is broken by captured cards in the deciding hand.",
            "سه‌نفره ۱ در برابر ۲ و بدون شریک است، پس تعهد عادی شکسته سه‌نفره فقط یک −تعهد است، مگر آنکه تعهد ۱۱۰ یا بالاتر بوده و مدافعان بیش از نصف میز را گرفته باشند که در این صورت دو برابر می‌شود. پنج‌نفره به حاکم اجازه می‌دهد برای ۳ در برابر ۲ شریک بگیرد؛ اگر کسی قبول نکند، حاکم تنها و ۱ در برابر ۴ بازی می‌کند. شکست تعهد عادی تک‌نفره پنج‌نفره هم فقط یک −تعهد است؛ تنها شکست شریک‌دار پنج‌نفره زیر نصف میز، هر دو صندلی حاکم را دو برابر می‌کند. سوپر شلم در همه میزها از جمله تک‌نفره پنج‌نفره زیر نصف امتیاز، جریمه دوبرابر دارد. چون طرف‌ها هر دست عوض می‌شوند، امتیاز مسابقه سه و پنج‌نفره برای هر بازیکن جداگانه حساب می‌شود؛ در صورت تساوی در امتیاز هدف، کارت‌های جمع‌شده در دست تعیین‌کننده، برنده را مشخص می‌کند.",
        ),
        t("This table", "این میز") to if (isPersian) {
            ShelemRulesText.totalPointsNoteFa(rules) +
                " شلم با تعهد عادی ۲× تعهد می‌دهد؛ سوپر شلم ${ShelemRulesText.toPersianDigits(rules.slamBid)} در صورت بردن همه دست‌ها ۳× (${ShelemRulesText.toPersianDigits(rules.slamBid * 3)})، با از دست دادن حتی یک دست −${ShelemRulesText.toPersianDigits(rules.slamBid)} و زیر نصف امتیاز میز −${ShelemRulesText.toPersianDigits(rules.slamBid * 2)} است. شکست تعهد عادی سه‌نفره با تعهد زیر ۱۱۰ یا تک‌نفره پنج‌نفره فقط −تعهد است."
        } else {
            ShelemRulesText.totalPointsNoteEn(rules) +
                " Normal-bid Shelem pays 2× bid; Super Shelem ${rules.slamBid} pays 3× (${rules.slamBid * 3}) on all tricks, −${rules.slamBid} on any lost trick, and −${rules.slamBid * 2} below half the table. Normal 3P bids below 110 and 5P Solo failures are −bid."
        },
    )

    val tutorialIntro: String get() = t(
        "Four quick lessons: bid, bury, trump, take tricks.",
        "چهار درس کوتاه: تعهد، دفن، حکم، بردن دست.",
    )

    fun tutorialStep(index: Int): Triple<String, String, String> = when (index) {
        0 -> Triple(
            t("1 · Bid the table", "۱ · برای میز تعهد بده"),
            t(
                "Look at your points (A, 10, 5), long suits and high trumps. Bid in fives. The highest bidder becomes the declarer and must make that many points.",
                "امتیازهای کارت (تک، ده، پنج)، خال‌های بلند و حکم‌های بالا را ببینید. پنج‌پنج تعهد بدهید. بالاترین پیشنهاد حاکم می‌شود و باید آن امتیاز را بسازد.",
            ),
            "A♠ K♥ 10♦ 5♣ · 130",
        )
        1 -> Triple(
            t("2 · Take the widow", "۲ · زمین را بردار"),
            t(
                "The declarer picks up the widow and buries the same number of cards. Buried point cards still score for the declaring team; in 4p/5p the pile also counts as one extra trick.",
                "حاکم زمین را برمی‌دارد و به همان تعداد کارت دفن می‌کند. کارت‌های امتیازی دفن‌شده هم برای تیم حاکم حساب می‌شوند و در ۴ و ۵ نفره پشته دفن یک دست اضافه است.",
            ),
            "12 + 4 → 12",
        )
        2 -> Triple(
            t("3 · Set the trump", "۳ · حکم را مشخص کن"),
            t(
                "The declarer's first lead is a suit card and that suit becomes trump. No separate declaration is needed — except in a five-player solo, where Hokm is named before the first card. Follow the led suit when you can; Jokers and Barcode never count as following.",
                "کارت اول حاکم از یک خال است و همان خال حکم می‌شود. اعلام جداگانه‌ای لازم نیست — به‌جز تک‌نفره پنج‌نفره که حکم پیش از کارت اول اعلام می‌شود. تا می‌توانید خالِ شروع را دنبال کنید؛ جوکر و بارکد هرگز دنبال کردن خال حساب نمی‌شوند.",
            ),
            "♠ → trump",
        )
        else -> Triple(
            t("4 · Score the hand", "۴ · امتیاز دست"),
            t(
                "The declaring side needs its bid. Win every trick on a normal bid for a Shelem worth 2× your bid. Super Shelem pays 3× the max score on all tricks, loses the max score if any trick is lost, and double-negatives below half. Defenders keep only their own captured cards and tricks.",
                "طرف حاکم باید تعهدش را بسازد. در شلم با تعهد عادی، بردن همه دست‌ها ۲× تعهد می‌دهد. سوپر شلم با بردن همه دست‌ها ۳× بیشترین امتیاز می‌دهد، با از دست دادن هر دست بیشترین امتیاز را منفی می‌کند و زیر نصف امتیاز میز منفی دوبرابر دارد. مدافع فقط کارت و دست‌های خودش را نگه می‌دارد.",
            ),
            t("Shelem: 2× bid · Super Shelem: 3× max", "شلم: ۲× تعهد · سوپر شلم: ۳× بیشترین"),
        )
    }

    val tutorialFinish: String get() = t("Done", "پایان")
    val tutorialSkip: String get() = t("Skip to table", "رد کردن و ورود به میز")

    fun phaseLabel(phase: ShelemPhase): String = when (phase) {
        ShelemPhase.BIDDING -> bidding
        ShelemPhase.PARTNER_SELECTION -> partnerSelection
        ShelemPhase.PARTNER_RESPONSE -> t("Partner reply", "پاسخ شریک")
        ShelemPhase.WIDOW_DISCARD -> widow
        ShelemPhase.SOLO_TRUMP -> soloTrump
        ShelemPhase.PLAYING -> playing
        ShelemPhase.HAND_SCORING -> handScoring
        ShelemPhase.MATCH_OVER -> matchOver
    }

    fun suitName(suit: ShelemSuit): String = if (isPersian) suit.nameFa else suit.nameEn

    fun contractLine(bid: Int, rules: ShelemRules): String = if (bid == rules.slamBid) {
        t("Super Shelem · $bid", "سوپر شلم · ${digits(bid)}")
    } else {
        t("Contract $bid", "تعهد ${digits(bid)}")
    }

    fun scoreSummaryLine(rules: ShelemRules): String =
        t(
            "${rules.totalPoints} points live · ${rules.deckSize} cards · counter-clockwise",
            "${digits(rules.totalPoints)} امتیاز در جریان · ${digits(rules.deckSize)} کارت · خلاف عقربه‌های ساعت",
        )

    fun seatStatus(playerName: String, isCurrent: Boolean): String =
        if (isCurrent) t("$playerName is thinking", "$playerName در حال فکر است") else playerName

    fun bidAction(amount: Int): String = t("Bid ${digits(amount)}", "تعهد ${digits(amount)}")
    fun points(value: Int): String = t("${digits(value)} pts", "${digits(value)} امتیاز")
    fun cards(value: Int): String = t("${digits(value)} cards", "${digits(value)} کارت")
    fun tricks(value: Int): String = t("${digits(value)} tricks", "${digits(value)} دست")
}
