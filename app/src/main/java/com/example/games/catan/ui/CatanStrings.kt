package com.example.games.catan.ui

import com.example.games.catan.model.CatanBoardPreset
import com.example.games.catan.model.CatanBotDifficulty
import com.example.games.catan.model.CatanDevCardType
import com.example.games.catan.model.CatanHarborType
import com.example.games.catan.model.CatanPhase
import com.example.games.catan.model.CatanResource
import com.example.games.catan.model.CatanTerrain

/**
 * Bilingual EN / FA (Persian) copy catalog for Catan Classic in GuildHall.
 */
object CatanStrings {

    fun title(fa: Boolean) = if (fa) "کاتان کلاسیک" else "Catan Classic"
    fun subtitle(fa: Boolean) = if (fa) "جزیره ۱۹خانه‌ای · تجارت، ساخت‌وساز و پیروزی" else "19-Hex Island · Trade, Build & Settle"

    fun resourceName(res: CatanResource, fa: Boolean): String = when (res) {
        CatanResource.LUMBER -> if (fa) "چوب" else "Lumber"
        CatanResource.BRICK -> if (fa) "آجر" else "Brick"
        CatanResource.WOOL -> if (fa) "پشم" else "Wool"
        CatanResource.GRAIN -> if (fa) "گندم" else "Grain"
        CatanResource.ORE -> if (fa) "سنگ آهن" else "Ore"
    }

    fun resourceShort(res: CatanResource, fa: Boolean): String = when (res) {
        CatanResource.LUMBER -> if (fa) "چوب" else "LUM"
        CatanResource.BRICK -> if (fa) "آجر" else "BRK"
        CatanResource.WOOL -> if (fa) "پشم" else "WOL"
        CatanResource.GRAIN -> if (fa) "گندم" else "GRN"
        CatanResource.ORE -> if (fa) "آهن" else "ORE"
    }

    fun terrainName(terrain: CatanTerrain, fa: Boolean): String = when (terrain) {
        CatanTerrain.FOREST -> if (fa) "جنگل" else "Forest"
        CatanTerrain.HILLS -> if (fa) "تپه رسی" else "Hills"
        CatanTerrain.PASTURE -> if (fa) "چراگاه" else "Pasture"
        CatanTerrain.FIELDS -> if (fa) "گندم‌زار" else "Fields"
        CatanTerrain.MOUNTAINS -> if (fa) "کوهستان" else "Mountains"
        CatanTerrain.DESERT -> if (fa) "کویر" else "Desert"
        CatanTerrain.GOLD_RIVER -> if (fa) "رود طلا" else "Gold River"
    }

    fun harborLabel(type: CatanHarborType, fa: Boolean): String = when (type) {
        CatanHarborType.GENERIC_3_1 -> "3:1"
        CatanHarborType.LUMBER_2_1 -> if (fa) "۲:۱ چوب" else "2:1 LUM"
        CatanHarborType.BRICK_2_1 -> if (fa) "۲:۱ آجر" else "2:1 BRK"
        CatanHarborType.WOOL_2_1 -> if (fa) "۲:۱ پشم" else "2:1 WOL"
        CatanHarborType.GRAIN_2_1 -> if (fa) "۲:۱ گندم" else "2:1 GRN"
        CatanHarborType.ORE_2_1 -> if (fa) "۲:۱ آهن" else "2:1 ORE"
    }

    fun devCardTitle(type: CatanDevCardType, fa: Boolean): String = when (type) {
        CatanDevCardType.KNIGHT -> if (fa) "شوالیه" else "Knight"
        CatanDevCardType.VICTORY_POINT -> if (fa) "امتیاز پیروزی" else "Victory Point"
        CatanDevCardType.ROAD_BUILDING -> if (fa) "راه‌سازی" else "Road Building"
        CatanDevCardType.YEAR_OF_PLENTY -> if (fa) "سال فراوانی" else "Year of Plenty"
        CatanDevCardType.MONOPOLY -> if (fa) "انحصار" else "Monopoly"
    }

    fun devCardDesc(type: CatanDevCardType, fa: Boolean): String = when (type) {
        CatanDevCardType.KNIGHT -> if (fa) {
            "راهزن را جابه‌جا کنید و یک منبع از رقیب مجاور بدزدید. به بزرگ‌ترین ارتش کمک می‌کند."
        } else {
            "Move the Robber and steal 1 resource from an adjacent rival. Counts toward Largest Army."
        }
        CatanDevCardType.VICTORY_POINT -> if (fa) {
            "+۱ امتیاز پیروزی مخفی که در محاسبه برد شما لحاظ می‌شود."
        } else {
            "+1 hidden Victory Point counted immediately toward winning on your turn."
        }
        CatanDevCardType.ROAD_BUILDING -> if (fa) {
            "۲ جاده رایگان مستقیماً روی نقشه بسازید."
        } else {
            "Place 2 roads for free directly on the island."
        }
        CatanDevCardType.YEAR_OF_PLENTY -> if (fa) {
            "۲ منبع دلخواه از بانک بردارید."
        } else {
            "Take any 2 resource cards of your choice from the bank."
        }
        CatanDevCardType.MONOPOLY -> if (fa) {
            "یک نوع منبع انتخاب کنید و همه کارت‌های آن را از سایر بازیکنان بگیرید."
        } else {
            "Name 1 resource and collect every card of that type from all rivals."
        }
    }

    fun boardPresetLabel(preset: CatanBoardPreset, fa: Boolean): String = when (preset) {
        CatanBoardPreset.RANDOM_BALANCED -> if (fa) "جزیره تصادفی متعادل" else "Random Balanced"
        CatanBoardPreset.BEGINNER_FIXED -> if (fa) "چیدمان استاندارد شروع" else "Balanced Beginner"
    }

    fun botDifficultyLabel(diff: CatanBotDifficulty, fa: Boolean): String = when (diff) {
        CatanBotDifficulty.CASUAL -> if (fa) "آسان" else "Casual"
        CatanBotDifficulty.BALANCED -> if (fa) "متعادل" else "Balanced"
        CatanBotDifficulty.RUTHLESS -> if (fa) "بی‌رحم" else "Ruthless"
    }

    fun phasePrompt(phase: CatanPhase, activeName: String, isMyTurn: Boolean, freeRoads: Int, fa: Boolean): String {
        if (!isMyTurn && phase != CatanPhase.DISCARD_SEVEN && phase != CatanPhase.GAME_OVER) {
            return if (fa) "نوبت $activeName..." else "$activeName's turn..."
        }
        return when (phase) {
            CatanPhase.SETUP_SETTLEMENT_1 -> if (fa) "روی یک نقطه طلایی بزنید تا اولین آبادی را بسازید" else "Tap a glowing corner to place your 1st Settlement"
            CatanPhase.SETUP_ROAD_1 -> if (fa) "روی یک مسیر مجاور بزنید تا جاده اول را بکشید" else "Tap an adjacent glowing path for your 1st Road"
            CatanPhase.SETUP_SETTLEMENT_2 -> if (fa) "دومین آبادی را بگذارید (منابع آغازین می‌گیرید)" else "Place your 2nd Settlement (grants starting resources)"
            CatanPhase.SETUP_ROAD_2 -> if (fa) "دومین جاده آغازین را وصل کنید" else "Connect your 2nd starting Road"
            CatanPhase.PRE_ROLL -> if (fa) "تاس بیندازید (یا پیش از تاس شوالیه بازی کنید)" else "Roll Dice (or play a Knight before rolling)"
            CatanPhase.DISCARD_SEVEN -> if (fa) "عدد ۷ آمد! بازیکنان با بیش از ۷ کارت باید نیمی را بسوزانند" else "7 Rolled! Players with >7 cards must discard half"
            CatanPhase.MOVE_ROBBER -> if (fa) "روی یک شش‌ضلعی جدید بزنید تا راهزن را جابه‌جا کنید" else "Tap a new hex to move the Robber"
            CatanPhase.STEAL_CARD -> if (fa) "رقیبی را برای گرفتن ۱ منبع تصادفی انتخاب کنید" else "Choose an adjacent rival to raid 1 resource"
            CatanPhase.ROAD_BUILDING_FREE -> if (fa) "روی نقشه بزنید تا $freeRoads جاده رایگان بکشید" else "Tap glowing edges to place $freeRoads free road(s)"
            CatanPhase.GOLD_HARVEST_CHOICE -> if (fa) "رود طلا جاری شد! منابع دلخواه خود را بردارید" else "Gold River flows! Claim your chosen resources"
            CatanPhase.MAIN_TURN -> if (fa) "بسازید، معامله کنید یا نوبت را تمام کنید" else "Tap glowing spots to build, trade, or end turn"
            CatanPhase.GAME_OVER -> if (fa) "مسابقه به پایان رسید!" else "Match Complete!"
        }
    }

    fun rollDice(fa: Boolean) = if (fa) "انداختن تاس" else "Roll Dice"
    fun endTurn(fa: Boolean) = if (fa) "پایان نوبت" else "End Turn"
    fun trade(fa: Boolean) = if (fa) "معامله" else "Trade"
    fun devCards(fa: Boolean) = if (fa) "کارت پیشرفت" else "Dev Cards"
    fun buyDev(fa: Boolean) = if (fa) "خرید کارت" else "Buy Dev"
    fun road(fa: Boolean) = if (fa) "جاده" else "Road"
    fun settlement(fa: Boolean) = if (fa) "آبادی" else "Settle"
    fun city(fa: Boolean) = if (fa) "شهر" else "City"
    fun longestRoad(fa: Boolean) = if (fa) "طولانی‌ترین جاده" else "Longest Road"
    fun largestArmy(fa: Boolean) = if (fa) "بزرگ‌ترین ارتش" else "Largest Army"
    fun victoryPointsShort(fa: Boolean) = if (fa) "امتیاز" else "VP"
    fun friendlyRobber(fa: Boolean) = if (fa) "راهزن مهربان (<۳ امتیاز)" else "Friendly Robber (<3 VP)"
    fun targetVp(fa: Boolean) = if (fa) "امتیاز هدف" else "Target VP"
    fun buildCosts(fa: Boolean) = if (fa) "جدول هزینه‌های ساخت" else "Building Costs"
    fun matchLog(fa: Boolean) = if (fa) "گزارش نوبت‌ها" else "Island Chronicle"
    fun rulesGuide(fa: Boolean) = if (fa) "راهنمای قوانین" else "Rules Reference"
    fun playerTradeTab(fa: Boolean) = if (fa) "معامله با بازیکنان" else "Players"
    fun maritimeTab(fa: Boolean) = if (fa) "بانک و بنادر" else "Bank & Ports"
    fun youGive(fa: Boolean) = if (fa) "شما می‌دهید" else "You Offer"
    fun youWant(fa: Boolean) = if (fa) "درخواست شما" else "You Request"
    fun sendOffer(fa: Boolean) = if (fa) "ارسال پیشنهاد" else "Send Offer"
    fun tradeWithPort(fa: Boolean) = if (fa) "مبادله دریایی" else "Execute Port Trade"
    fun allRivals(fa: Boolean) = if (fa) "همه رقبا" else "All Rivals"
    fun accept(fa: Boolean) = if (fa) "قبول" else "Accept"
    fun decline(fa: Boolean) = if (fa) "رد" else "Decline"
    fun finalizeDeal(fa: Boolean) = if (fa) "تایید معامله" else "Confirm Swap"
    fun cancel(fa: Boolean) = if (fa) "لغو" else "Cancel"
    fun continueLabel(fa: Boolean) = if (fa) "ادامه" else "Continue"
    fun playCard(fa: Boolean) = if (fa) "بازی کردن" else "Play"
    fun discardTitle(fa: Boolean) = if (fa) "یورش راهزن (۷)" else "Robber Raid (7)"
    fun confirmDiscard(fa: Boolean) = if (fa) "تایید واگذاری" else "Confirm Discard"

    // Maritime Harbor Fleet & Ship Indicators
    fun activePortsTitle(fa: Boolean) = if (fa) "کشتی‌ها و بنادر فعال شما" else "Your Docked Trade Ships"
    fun noHarborsUnlockedHint(fa: Boolean) = if (fa) {
        "روی اسکله‌های ساحلی (۳:۱ یا ۲:۱) آبادی بسازید تا کشتی تجاری فعال شود."
    } else {
        "Settle coastal piers to unlock 3:1 General & 2:1 Specialty trade ships."
    }
    fun specialtyPortBadge(fa: Boolean) = if (fa) "کشتی اختصاصی ۲:۱" else "2:1 Specialty Ship"
    fun genericPortBadge(fa: Boolean) = if (fa) "بندر عمومی ۳:۱" else "3:1 General Port"
    fun inlandBankBadge(fa: Boolean) = if (fa) "بانک دریایی ۴:۱" else "4:1 Inland Bank"
    fun portReadyLabel(fa: Boolean) = if (fa) "آماده مبادله" else "Ready"
    fun bankStockLabel(fa: Boolean, remaining: Int) = if (fa) "موجودی بانک: $remaining" else "Bank: $remaining left"
    fun tapShipHint(fa: Boolean) = if (fa) "برای تجارت سریع روی کشتی‌های ساحلی بزنید" else "Tap docked coastal ships to open Maritime Trade"

    // Vintage Parchment Victory Celebration Modal
    fun victoryGuildHeader(fa: Boolean) = if (fa) "منشور پیروزی تالار گیلدهال" else "GUILDHALL ROYAL CHARTER OF VICTORY"
    fun victoryLordOfCatan(fa: Boolean, name: String) = if (fa) "فاتح جزیره کاتان: $name" else "Sovereign of Catan · $name"
    fun victoryMatchMeta(fa: Boolean, turns: Int, vp: Int, targetVp: Int) = if (fa) {
        "$vp از $targetVp امتیاز پیروزی · پایان در نوبت $turns"
    } else {
        "$vp / $targetVp Victory Points · Crowned on Turn $turns"
    }
    fun victoryResourceChartTitle(fa: Boolean) = if (fa) "نمودار برداشت منابع جزیره" else "Island Resource Harvest Breakdown"
    fun victoryResourceLegendAll(fa: Boolean) = if (fa) "کل جزیره" else "Island Total"
    fun victoryResourceLegendWinner(fa: Boolean) = if (fa) "سهم فاتح" else "Champion Share"
    fun victoryVpCompositionTitle(fa: Boolean) = if (fa) "ترکیب امتیازات پیروزی فاتح" else "Champion Victory Point Ledger"
    fun victoryMvpSectionTitle(fa: Boolean) = if (fa) "نشان‌های افتخار و برترین‌ها (MVP)" else "GuildHall MVP Honors"
    fun victoryStandingsTitle(fa: Boolean) = if (fa) "جدول نهایی کاشفان" else "Final Settler Standings"
    fun victoryHarvestedShort(fa: Boolean, count: Int) = if (fa) "$count برداشت" else "$count harvested"
    fun victoryTradesShort(fa: Boolean, count: Int) = if (fa) "$count معامله" else "$count trades"
    fun victoryKnightsShort(fa: Boolean, count: Int) = if (fa) "$count شوالیه" else "$count knights"
    fun victoryRoadShort(fa: Boolean, length: Int) = if (fa) "جاده $length" else "Road $length"
    fun victoryPlayAgain(fa: Boolean) = if (fa) "مسابقه جدید" else "Play Again"
    fun victoryReturnHall(fa: Boolean) = if (fa) "بازگشت به تالار" else "Return to Hall"

    fun mvpTitle(kind: com.example.games.catan.engine.CatanMvpAwardKind, fa: Boolean): String = when (kind) {
        com.example.games.catan.engine.CatanMvpAwardKind.MASTER_HARVESTER -> if (fa) "استاد برداشت" else "Master Harvester"
        com.example.games.catan.engine.CatanMvpAwardKind.MASTER_TRADER -> if (fa) "تاجر بزرگ بندر" else "Master Trader"
        com.example.games.catan.engine.CatanMvpAwardKind.ROAD_ARCHITECT -> if (fa) "معمار جاده‌ها" else "Road Architect"
        com.example.games.catan.engine.CatanMvpAwardKind.ISLAND_WARLORD -> if (fa) "فرمانده شوالیه‌ها" else "Island Warlord"
        com.example.games.catan.engine.CatanMvpAwardKind.METROPOLIS_BUILDER -> if (fa) "بنیان‌گذار کلان‌شهر" else "Metropolis Builder"
    }

    fun mvpMetricLabel(kind: com.example.games.catan.engine.CatanMvpAwardKind, value: Int, fa: Boolean): String = when (kind) {
        com.example.games.catan.engine.CatanMvpAwardKind.MASTER_HARVESTER -> if (fa) "$value کارت منبع" else "$value cards"
        com.example.games.catan.engine.CatanMvpAwardKind.MASTER_TRADER -> if (fa) "$value معامله" else "$value trades"
        com.example.games.catan.engine.CatanMvpAwardKind.ROAD_ARCHITECT -> if (fa) "$value قطعه جاده" else "$value road links"
        com.example.games.catan.engine.CatanMvpAwardKind.ISLAND_WARLORD -> if (fa) "$value شوالیه" else "$value knights"
        com.example.games.catan.engine.CatanMvpAwardKind.METROPOLIS_BUILDER -> if (fa) "$value شهر" else "$value cities"
    }

    // Robber Raid & Knight Charge Action Banners
    fun robberRaidBannerTitle(fa: Boolean) = if (fa) "یورش راهزن!" else "ROBBER RAID!"
    fun robberRaidSevenSub(fa: Boolean) = if (fa) "عدد ۷ آمد — کاروان‌ها هدف غارت قرار گرفتند" else "Seven Rolled — Brigands Sweep the Island"
    fun robberRaidMovedSub(fa: Boolean, terrain: String) = if (fa) "راهزن به $terrain یورش برد" else "Robber occupies $terrain"
    fun knightChargeBannerTitle(fa: Boolean) = if (fa) "یورش شوالیه!" else "KNIGHT CHARGE!"
    fun knightChargeSub(fa: Boolean, playerName: String, knights: Int) = if (fa) {
        "$playerName شوالیه #$knights را به میدان فرستاد!"
    } else {
        "$playerName leads Knight #$knights into battle!"
    }

    // Tactical Upgrade & Rule Variant Strings
    fun harborMaster(fa: Boolean) = if (fa) "استاد بندرها (+۲)" else "Harbor Master (+2 VP)"
    fun harborMasterShort(fa: Boolean) = if (fa) "استاد بندر" else "Harbor Master"
    fun goldHexes(fa: Boolean) = if (fa) "شش‌ضلعی‌های رود طلا" else "Gold River Hexes"
    fun extendedMapBadge(fa: Boolean) = if (fa) "جزیره بزرگ ۳۰خانه‌ای (۵–۶ نفر)" else "30-Hex Extended Island (5–6P)"
    fun undoSettlement(fa: Boolean) = if (fa) "بازگردانی آبادی" else "Undo Settlement"
    fun counterOffer(fa: Boolean) = if (fa) "پیشنهاد متقابل" else "Counter-Offer"
    fun sendCounterOffer(fa: Boolean) = if (fa) "ارسال پیشنهاد متقابل" else "Send Counter-Offer"
    fun tacticalLedgerTitle(fa: Boolean) = if (fa) "دفترچه تاکتیکی جزیره" else "Island Tactical Ledger"
    fun productionForecastTab(fa: Boolean) = if (fa) "پیش‌بینی تولید" else "Production Odds"
    fun diceHistogramTab(fa: Boolean) = if (fa) "نمودار تاس‌ها" else "Dice Roll Chart"
    fun goldRiverHarvestTitle(fa: Boolean) = if (fa) "برداشت رود طلا" else "Gold River Harvest"
    fun pipHeatmapLabel(fa: Boolean) = if (fa) "نقشه گرمایی امتیازها" else "Pip-Yield Heatmap"
    fun tacticalStatsTooltip(fa: Boolean) = if (fa) "پیش‌بینی تولید و نمودار تاس" else "Production Odds & Dice Chart"
}
