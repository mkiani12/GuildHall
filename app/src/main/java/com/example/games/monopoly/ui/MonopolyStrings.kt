package com.example.games.monopoly.ui

import com.example.games.monopoly.model.MonopolyPhase

/**
 * Complete bilingual (EN / FA) string bundle for Monopoly Classic.
 */
object MonopolyStrings {
    fun gameTitle(fa: Boolean) = if (fa) "مونوپولی کلاسیک" else "Monopoly Classic"
    fun subtitle(fa: Boolean) = if (fa) "آتلانتیک سیتی · نسخه سالن طلایی" else "Atlantic City · Gilded Parlor"
    fun rollDice(fa: Boolean) = if (fa) "انداختن تاس" else "Roll Dice"
    fun rollDoubles(fa: Boolean) = if (fa) "تاس دوباره (جفت!)" else "Roll Again (Doubles!)"
    fun buyProperty(fa: Boolean, price: Int) = if (fa) "خرید ملک ($$price)" else "Buy Deed ($$price)"
    fun declineToAuction(fa: Boolean, auctionsOn: Boolean) = when {
        auctionsOn && fa -> "رد خرید ← مزایده"
        auctionsOn -> "Decline → Auction"
        fa -> "رد خرید"
        else -> "Pass Purchase"
    }
    fun endTurn(fa: Boolean) = if (fa) "پایان نوبت" else "End Turn"
    fun trade(fa: Boolean) = if (fa) "معامله" else "Trade"
    fun payBail(fa: Boolean) = if (fa) "پرداخت وثیقه ($50)" else "Pay Bail ($50)"
    fun useJailCard(fa: Boolean) = if (fa) "استفاده از کارت آزادی" else "Use Jail-Free Card"
    fun rollForDoubles(fa: Boolean) = if (fa) "تاس برای جفت" else "Roll for Doubles"
    fun settleDebt(fa: Boolean, amount: Int) = if (fa) "پرداخت بدهی ($$amount)" else "Pay Debt ($$amount)"
    fun declareBankruptcy(fa: Boolean) = if (fa) "اعلام ورشکستگی" else "Declare Bankruptcy"
    fun raiseFundsPrompt(fa: Boolean, amount: Int) = if (fa) {
        "بدهی $$amount — خانه بفروشید یا ملک رهن بگذارید."
    } else {
        "Owe $$amount — sell buildings or mortgage deeds."
    }

    // Tabs & Panels
    fun tabAction(fa: Boolean) = if (fa) "نوبت" else "Turn"
    fun tabPortfolio(fa: Boolean) = if (fa) "املاک" else "Deeds"
    fun tabStandings(fa: Boolean) = if (fa) "بازیکنان" else "Players"
    fun roundLabel(fa: Boolean, round: Int) = if (fa) "دور $round" else "R$round"
    fun cashLabel(fa: Boolean) = if (fa) "نقد" else "Cash"
    fun netWorthLabel(fa: Boolean) = if (fa) "دارایی" else "Net"
    fun freeParkingPot(fa: Boolean, pot: Int) = if (fa) "صندوق پارکینگ: $$pot" else "Pot: $$pot"
    fun bankSupply(fa: Boolean, houses: Int, hotels: Int) =
        if (fa) "بانک: $houses خانه · $hotels هتل" else "Bank: $houses H · $hotels HTL"
    fun inJailBadge(fa: Boolean) = if (fa) "زندان" else "JAIL"
    fun bankruptBadge(fa: Boolean) = if (fa) "ورشکست" else "OUT"
    fun mortgagedBadge(fa: Boolean) = if (fa) "رهن" else "MORTGAGED"
    fun monopolyBadge(fa: Boolean) = if (fa) "انحصار کامل" else "MONOPOLY"
    fun botThinking(fa: Boolean) = if (fa) "ربات در حال تصمیم‌گیری..." else "Bot deciding..."

    // Phase Badges
    fun phaseLabel(phase: MonopolyPhase, fa: Boolean): String = when (phase) {
        MonopolyPhase.ROLL_DICE -> if (fa) "نوبت تاس" else "Roll"
        MonopolyPhase.RESOLVE_SPACE -> if (fa) "تصمیم خرید" else "Deed"
        MonopolyPhase.AUCTION -> if (fa) "مزایده زنده" else "Auction"
        MonopolyPhase.MANAGE_TURN -> if (fa) "مدیریت و ساخت" else "Manage"
        MonopolyPhase.DEBT_RECOVERY -> if (fa) "تأمین نقدینگی" else "Raise Funds"
        MonopolyPhase.GAME_OVER -> if (fa) "پایان بازی" else "Finished"
    }

    // Deed Inspector
    fun titleDeed(fa: Boolean) = if (fa) "سند مالکیت" else "Title Deed"
    fun listPrice(fa: Boolean) = if (fa) "قیمت خرید" else "List Price"
    fun baseRent(fa: Boolean) = if (fa) "اجاره پایه" else "Base Rent"
    fun monopolyRent(fa: Boolean) = if (fa) "اجاره انحصار (۲×)" else "Color Set (2×)"
    fun housesRent(fa: Boolean, count: Int) = if (fa) "با $count خانه" else "With $count House${if (count > 1) "s" else ""}"
    fun hotelRent(fa: Boolean) = if (fa) "با هتل" else "With Hotel"
    fun houseCost(fa: Boolean) = if (fa) "هزینه هر خانه" else "House Cost"
    fun mortgageVal(fa: Boolean) = if (fa) "ارزش رهن" else "Mortgage Value"
    fun unmortgageVal(fa: Boolean) = if (fa) "فک رهن (+۱۰٪)" else "Unmortgage (+10%)"
    fun buildHouse(fa: Boolean, isHotel: Boolean) = when {
        isHotel && fa -> "ساخت هتل"
        isHotel -> "Build Hotel"
        fa -> "ساخت خانه"
        else -> "Build House"
    }
    fun sellHouse(fa: Boolean, isHotel: Boolean) = when {
        isHotel && fa -> "فروش هتل"
        isHotel -> "Sell Hotel"
        fa -> "فروش خانه"
        else -> "Sell House"
    }
    fun mortgage(fa: Boolean) = if (fa) "رهن گذاشتن" else "Mortgage"
    fun unmortgage(fa: Boolean) = if (fa) "خروج از رهن" else "Unmortgage"
    fun ownerBank(fa: Boolean) = if (fa) "بانک (آزاد)" else "Unowned (Bank)"
    fun close(fa: Boolean) = if (fa) "بستن" else "Close"
    fun deedSubtitleAtlanticCity(fa: Boolean) = if (fa) "سند رسمی · آتلانتیک سیتی" else "TITLE DEED · ATLANTIC CITY"
    fun deedCurrentRent(fa: Boolean) = if (fa) "اجاره فعلی" else "Active Rent"
    fun deedRentScheduleTitle(fa: Boolean) = if (fa) "جدول تعرفه اجاره" else "Rent Schedule"
    fun deedBuildingCostsTitle(fa: Boolean) = if (fa) "جزئیات هزینه ساخت‌وساز" else "Building Cost Breakdown"
    fun deedHotelCostLabel(fa: Boolean) = if (fa) "هزینه هتل (+۴ خانه)" else "Hotel Cost (+4 Houses)"
    fun deedFullHotelTotal(fa: Boolean) = if (fa) "جمع کل از زمین خالی" else "Total Bare → Hotel"
    fun deedSellRefundLabel(fa: Boolean) = if (fa) "بازپرداخت فروش (۵۰٪)" else "Sellback Refund (50%)"
    fun deedMortgageBreakdownTitle(fa: Boolean) = if (fa) "جزئیات رهن و فک رهن" else "Mortgage & Lien Breakdown"
    fun deedMortgageProceeds(fa: Boolean) = if (fa) "وام رهن (۵۰٪ قیمت)" else "Mortgage Loan (50%)"
    fun deedInterestFee(fa: Boolean) = if (fa) "سود بانک (۱۰٪)" else "Bank Interest (10%)"
    fun deedTotalUnmortgage(fa: Boolean) = if (fa) "مبلغ کل فک رهن" else "Total Unmortgage Payoff"
    fun deedTransferFee(fa: Boolean) = if (fa) "کارمزد انتقال در رهن" else "Mortgaged Trade Fee"
    fun deedColorSetLabel(fa: Boolean, owned: Int, total: Int) = if (fa) "مجموعه رنگ: $owned از $total" else "Color Set: $owned/$total"
    fun deedMortgagedStamp(fa: Boolean) = if (fa) "در رهن بانک" else "MORTGAGED"
    fun deedEvenBuildRuleHint(fa: Boolean) = if (fa) "ساخت‌وساز باید در تمام خیابان‌های این رنگ یکنواخت باشد." else "Houses must be built & sold evenly across this color group."
    fun deedNeedMonopolyHint(fa: Boolean) = if (fa) "برای ساخت خانه باید همه خیابان‌های این رنگ را داشته باشید." else "Own every street in this color set to unlock building."
    fun deedMortgagedRentZero(fa: Boolean) = if (fa) "۰ دلار (در رهن)" else "$0 (Mortgaged)"
    fun deedRailroadTier(fa: Boolean, count: Int) = if (fa) "$count ایستگاه راه‌آهن" else "$count Railroad${if (count > 1) "s" else ""} Owned"
    fun deedUtilityTier(fa: Boolean, count: Int) = if (fa) "$count شرکت تأسیسات" else "$count Utilit${if (count > 1) "ies" else "y"} Owned"
    fun deedUtilityMultiplier(fa: Boolean, mult: Int) = if (fa) "${mult}× عدد تاس" else "${mult}× Dice Roll"
    fun deedBuildingStatusNone(fa: Boolean) = if (fa) "بدون ساختمان" else "Unimproved Lot"
    fun deedBuildingStatusHouses(fa: Boolean, count: Int) = if (fa) "$count خانه ساخته‌شده" else "$count House${if (count > 1) "s" else ""} Built"
    fun deedBuildingStatusHotel(fa: Boolean) = if (fa) "هتل فعال" else "Grand Hotel Built"

    // Trade Drawer
    fun tradeDeskTitle(fa: Boolean) = if (fa) "میز معامله روی نقشه" else "Tap-on-Board Trade Desk"
    fun tradeHint(fa: Boolean) = if (fa) {
        "برای انتخاب ملک، مستقیماً روی خانه‌های تخته ضربه بزنید."
    } else {
        "Tap owned properties directly on the board to add or remove them."
    }
    fun partnerLabel(fa: Boolean) = if (fa) "طرف معامله" else "Trade Partner"
    fun youGive(fa: Boolean) = if (fa) "پیشنهاد شما" else "You Offer"
    fun youReceive(fa: Boolean) = if (fa) "درخواست شما" else "You Request"
    fun sendOffer(fa: Boolean) = if (fa) "ارسال پیشنهاد" else "Send Trade Offer"
    fun acceptDeal(fa: Boolean) = if (fa) "قبول معامله" else "Accept Deal"
    fun declineDeal(fa: Boolean) = if (fa) "رد معامله" else "Decline"
    fun cancelOffer(fa: Boolean) = if (fa) "لغو پیشنهاد" else "Withdraw"
    fun incomingTradeTitle(fa: Boolean) = if (fa) "پیشنهاد معامله جدید" else "Incoming Trade Offer"
    fun jailCardShort(fa: Boolean) = if (fa) "کارت آزادی" else "Jail Card"

    // Trade Equity Calculator Helper
    fun equityCalcTitle(fa: Boolean) = if (fa) "محاسبه‌گر عدالت معامله" else "Trade Equity Calculator"
    fun equityCalcButton(fa: Boolean) = if (fa) "ترازوی معامله" else "Equity Helper"
    fun equityDeedValue(fa: Boolean) = if (fa) "ارزش اسناد" else "Deeds Base Value"
    fun equitySynergyBonus(fa: Boolean) = if (fa) "پاداش هم‌افزایی و انحصار" else "Set / Monopoly Synergy"
    fun equityMortgageDrag(fa: Boolean) = if (fa) "هزینه انتقال رهن (۱۰٪)" else "Mortgaged Transfer Cost"
    fun equityCompletesMonopoly(fa: Boolean) = if (fa) "انحصار کامل می‌سازد!" else "Completes Monopoly!"
    fun equityAutoBalanceBtn(fa: Boolean) = if (fa) "تنظیم خودکار پول عادلانه" else "Auto-Balance Cash"
    fun equityEmptyHint(fa: Boolean) = if (fa) "روی املاک تخته بزنید یا پول نقد را تنظیم کنید." else "Tap board deeds or adjust cash to compare."
    fun equityAlreadyFair(fa: Boolean) = if (fa) "این معامله از نظر ارزش کاملاً متوازن است." else "Deal is already balanced within fair equity."
    fun equitySuggestAddCash(fa: Boolean, cash: Int) = if (fa) {
        "پیشنهاد تعادل: $cash دلار پول نقد اضافه کنید."
    } else {
        "Fair balance: offer $$cash cash with your deeds."
    }
    fun equitySuggestAskCash(fa: Boolean, cash: Int) = if (fa) {
        "پیشنهاد تعادل: $cash دلار پول نقد درخواست کنید."
    } else {
        "Fair balance: request $$cash cash from partner."
    }
    fun equityCalcMethodologyNote(fa: Boolean) = if (fa) {
        "ارزش‌گذاری شامل قیمت سند، کسر هزینه انتقال رهن و پاداش تکمیل رنگ‌های پرتردد است."
    } else {
        "Weights list price, mortgage transfer burden, and high-traffic color set synergies."
    }

    // Drawn Card Reveal Dialog
    fun cardDeckChance(fa: Boolean) = if (fa) "کارت شانس" else "CHANCE"
    fun cardDeckChest(fa: Boolean) = if (fa) "صندوق همگانی" else "COMMUNITY CHEST"
    fun cardDrawnBy(fa: Boolean, name: String) = if (fa) "کشیده شده توسط $name" else "Drawn by $name"
    fun cardContinueBtn(fa: Boolean) = if (fa) "ادامه بازی" else "Continue"
    fun lastCardChip(fa: Boolean) = if (fa) "آخرین کارت" else "Last Card"

    // Auction Overlay
    fun liveAuctionTitle(fa: Boolean) = if (fa) "مزایده زنده سند" else "Live Property Auction"
    fun highestBidLabel(fa: Boolean) = if (fa) "بالاترین پیشنهاد" else "Highest Bid"
    fun noBidsYet(fa: Boolean) = if (fa) "هنوز پیشنهادی ثبت نشده" else "Opening Bid $10"
    fun bidderTurn(fa: Boolean, name: String) = if (fa) "نوبت پیشنهاد: $name" else "Bidding: $name"
    fun passAuction(fa: Boolean) = if (fa) "انصراف" else "Fold / Pass"
    fun bidButton(fa: Boolean, amount: Int) = if (fa) "پیشنهاد $$amount" else "Bid $$amount"

    // Live Transaction History Ticker Panel
    fun txTickerTitle(fa: Boolean) = if (fa) "نوار زنده معاملات" else "Live Transaction Ticker"
    fun txTickerShort(fa: Boolean) = if (fa) "تراکنش‌ها" else "Ticker"
    fun txEmptyTape(fa: Boolean) = if (fa) {
        "در انتظار اولین معامله، رهن یا مزایده..."
    } else {
        "Awaiting first trade, mortgage, or auction..."
    }
    fun txEmptyFiltered(fa: Boolean) = if (fa) {
        "هنوز تراکنشی در این دسته ثبت نشده است."
    } else {
        "No transactions recorded in this category yet."
    }
    fun txFilterAll(fa: Boolean) = if (fa) "همه" else "All"
    fun txFilterTrades(fa: Boolean) = if (fa) "معاملات" else "Trades"
    fun txFilterMortgages(fa: Boolean) = if (fa) "رهن‌ها" else "Mortgages"
    fun txFilterAuctions(fa: Boolean) = if (fa) "مزایده‌ها" else "Auctions"
    fun txBadgeTrade(fa: Boolean) = if (fa) "معامله" else "TRADE"
    fun txBadgeMortgage(fa: Boolean) = if (fa) "رهن" else "MORTGAGE"
    fun txBadgeUnmortgage(fa: Boolean) = if (fa) "فک رهن" else "UNMORTGAGE"
    fun txBadgeBid(fa: Boolean) = if (fa) "پیشنهاد" else "BID"
    fun txBadgeAuctionWin(fa: Boolean) = if (fa) "برنده مزایده" else "SOLD"

    // Match Settings Toggles
    fun settingAuctionsTitle(fa: Boolean) = if (fa) "مزایده رسمی املاک" else "Official Property Auctions"
    fun settingAuctionsDesc(fa: Boolean) = if (fa) {
        "وقتی بازیکنی ملک آزاد را نخرد، بلافاصله میان همه به مزایده گذاشته می‌شود."
    } else {
        "Declined unowned properties immediately go to a live table auction."
    }
    fun settingFreeParkingTitle(fa: Boolean) = if (fa) "صندوق جایزه پارکینگ آزاد" else "Free Parking Tax Jackpot"
    fun settingFreeParkingDesc(fa: Boolean) = if (fa) {
        "مالیات‌ها و جریمه‌ها در مرکز تخته جمع شده و به نفر بعدی در پارکینگ آزاد می‌رسد."
    } else {
        "Collect taxes and fines in the center pot for whoever lands on Free Parking."
    }
    fun settingDoubleGoTitle(fa: Boolean) = if (fa) "جایزه دوبرابر خانه شروع ($400)" else "Double GO Bonus ($400)"
    fun settingDoubleGoDesc(fa: Boolean) = if (fa) {
        "نشستن دقیق روی خانه شروع به جای ۲۰۰ دلار، ۴۰۰ دلار جایزه می‌دهد."
    } else {
        "Landing directly on GO pays $400 instead of the standard $200."
    }

    // Lobby & Handoff & Rules
    fun passDeviceTitle(fa: Boolean, name: String) = if (fa) "نوبت $name است" else "Pass Device to $name"
    fun passDeviceButton(fa: Boolean) = if (fa) "آماده‌ام · ادامه نوبت" else "Ready · Reveal Turn"
    fun logsTitle(fa: Boolean) = if (fa) "گزارش رویدادها" else "Parlor Ledger"
    fun rulesTitle(fa: Boolean) = if (fa) "راهنمای قوانین مونوپولی" else "Monopoly Classic Rules"
    fun victoryTitle(fa: Boolean) = if (fa) "سلطان آتلانتیک سیتی!" else "Atlantic City Tycoon!"
    fun endMatchByNetWorth(fa: Boolean) = if (fa) "پایان با دارایی خالص" else "End by Net Worth"
    fun newMatch(fa: Boolean) = if (fa) "مسابقه جدید" else "New Match"
    fun backToHall(fa: Boolean) = if (fa) "بازگشت به تالار" else "Return to Hall"

    fun rulesSections(fa: Boolean): List<Pair<String, String>> = if (fa) {
        listOf(
            "۱. حرکت و تاس جفت" to "با ۱۵۰۰ دلار شروع کنید. هر بار از خانه شروع عبور کنید ۲۰۰ دلار می‌گیرید (یا ۴۰۰ دلار در صورت فعال بودن جایزه دوبرابر). با آوردن جفت دوباره تاس می‌اندازید، اما سه جفت پیاپی شما را مستقیم به زندان می‌فرستد.",
            "۲. خرید و مزایده زنده" to "وقتی روی ملک آزاد می‌نشینید می‌توانید آن را به قیمت سند بخرید. اگر نخرید و قانون مزایده فعال باشد، همه بازیکنان از جمله خودتان وارد مزایده زنده می‌شوند.",
            "۳. انحصار و ساخت‌وساز یکنواخت" to "مالکیت تمام خانه‌های یک رنگ اجاره پایه را ۲ برابر می‌کند و اجازه ساخت خانه می‌دهد. خانه‌ها باید به صورت یکنواخت ساخته و فروخته شوند (حداکثر ۴ خانه و سپس هتل؛ موجودی بانک ۳۲ خانه و ۱۲ هتل).",
            "۴. معامله مستقیم روی نقشه" to "در نوبت خود می‌توانید کشوی معامله را باز کنید، روی خانه‌های تخته ضربه بزنید و املاک، پول نقد یا کارت آزادی از زندان را مبادله کنید (ملک‌های دارای ساختمان پیش از معامله باید خالی شوند).",
            "۵. رهن، بدهی و ورشکستگی" to "اگر نقدینگی شما برای اجاره یا مالیات کافی نباشد، وارد حالت تأمین نقدینگی می‌شوید تا با فروش خانه یا رهن املاک بدهی را بپردازید. در غیر این صورت اعلام ورشکستگی می‌کنید.",
        )
    } else {
        listOf(
            "1. Movement & Doubles" to "Start with $1,500. Passing GO pays $200 (or $400 on exact landing when Double GO is enabled). Rolling doubles grants another roll, but three consecutive doubles send you straight to Jail.",
            "2. Purchasing & Live Auctions" to "Landing on an unowned property lets you buy it at list price. If you decline and Official Auctions are enabled, all solvent players immediately bid in a live auction.",
            "3. Monopolies & Even Building" to "Owning every street in a color group doubles base rent and unlocks houses. Houses must be built and sold evenly across the set (up to 4 houses, then a Hotel; limited to 32 Houses and 12 Hotels in the Bank).",
            "4. Tap-on-Board Trading" to "Open the Trade Drawer to pick a partner, tap unimproved deeds directly on the board, adjust cash or Get Out of Jail Free cards, and close deals.",
            "5. Mortgages, Debt & Bankruptcy" to "When cash falls short of rent or taxes, enter Raise Funds mode to sell buildings at 50% or mortgage deeds. Unpayable debts result in bankruptcy—the last solvent tycoon wins!",
        )
    }

    // Board Zoom, Rent Heatmap & Wealth Analytics
    fun zoomInDesc(fa: Boolean) = if (fa) "بزرگ‌نمایی تخته" else "Zoom in board"
    fun zoomOutDesc(fa: Boolean) = if (fa) "کوچک‌نمایی تخته" else "Zoom out board"
    fun zoomResetDesc(fa: Boolean) = if (fa) "بازنشانی بزرگ‌نمایی تخته" else "Reset board zoom"
    fun heatmapToggleDesc(fa: Boolean) = if (fa) "نقشه حرارتی اجاره" else "Rent heatmap overlay"
    fun heatmapLegendTitle(fa: Boolean) = if (fa) "حرارت اجاره" else "Rent Heat"
    fun heatmapLowLabel(fa: Boolean) = if (fa) "کم" else "Low"
    fun heatmapHighLabel(fa: Boolean) = if (fa) "خطرناک" else "Lethal"
    fun wealthChartBtnDesc(fa: Boolean) = if (fa) "نمودار ثروت و اجاره" else "Wealth & rent chart"
    fun wealthChartTitle(fa: Boolean) = if (fa) "نمودار ثروت و خطرات اجاره" else "Tycoon Wealth & Rent Ledger"
    fun wealthChartSubtitle(fa: Boolean) = if (fa) "مقایسه نقدینگی، املاک و پرخطرترین تله‌های اجاره" else "Liquid Cash vs Deed Equity & Top Rent Traps"
    fun wealthLegendCash(fa: Boolean) = if (fa) "نقدینگی" else "Liquid Cash"
    fun wealthLegendEquity(fa: Boolean) = if (fa) "ارزش املاک و بناها" else "Deeds & Buildings"
    fun wealthRentThreatsTitle(fa: Boolean) = if (fa) "پرخطرترین اجاره‌های فعال روی تخته" else "Top Live Rent Threats"
    fun wealthNoOwnedDeeds(fa: Boolean) = if (fa) "هنوز ملکی خریداری نشده است." else "No properties are owned on the board yet."
    fun wealthStatsMeta(fa: Boolean, deeds: Int, monopolies: Int, buildings: Int) = if (fa) {
        "$deeds سند · $monopolies انحصار · $buildings بنا"
    } else {
        "$deeds deeds · $monopolies sets · $buildings bldgs"
    }
    fun wealthTapToInspectHint(fa: Boolean) = if (fa) "برای مشاهده سند ضربه بزنید" else "Tap any trap to inspect deed"
}
