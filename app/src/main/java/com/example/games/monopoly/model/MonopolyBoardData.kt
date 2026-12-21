package com.example.games.monopoly.model

import androidx.compose.runtime.Immutable

@Immutable
data class MonopolySpaceSpec(
    val index: Int,
    val nameEn: String,
    val nameFa: String,
    val shortEn: String,
    val shortFa: String,
    val type: MonopolySpaceType,
    val group: MonopolyColorGroup = MonopolyColorGroup.NONE,
    val price: Int = 0,
    /** Rent tiers: [base, 1H, 2H, 3H, 4H, Hotel] for streets; empty for railroads/utilities/specials */
    val rents: List<Int> = emptyList(),
    val taxAmount: Int = 0,
) {
    val isBuyable: Boolean
        get() = type == MonopolySpaceType.PROPERTY ||
            type == MonopolySpaceType.RAILROAD ||
            type == MonopolySpaceType.UTILITY

    val mortgageValue: Int get() = price / 2
    val unmortgageCost: Int get() = ((mortgageValue * 11) + 9) / 10 // +10% rounded up
    val houseCost: Int get() = group.houseCost

    fun name(isPersian: Boolean): String = if (isPersian) nameFa else nameEn
    fun shortName(isPersian: Boolean): String = if (isPersian) shortFa else shortEn
}

sealed interface MonopolyCardEffect {
    data class MoveTo(val targetSpace: Int, val collectGoIfPassing: Boolean = true) : MonopolyCardEffect
    data class MoveBack(val steps: Int) : MonopolyCardEffect
    data object AdvanceNearestRailroadDoubleRent : MonopolyCardEffect
    data object AdvanceNearestUtilityTenTimes : MonopolyCardEffect
    data class CollectBank(val amount: Int) : MonopolyCardEffect
    data class PayBank(val amount: Int) : MonopolyCardEffect
    data class CollectFromEachPlayer(val amount: Int) : MonopolyCardEffect
    data class PayEachPlayer(val amount: Int) : MonopolyCardEffect
    data class Repairs(val perHouse: Int, val perHotel: Int) : MonopolyCardEffect
    data object GoToJail : MonopolyCardEffect
    data object GetOutOfJailFree : MonopolyCardEffect
}

@Immutable
data class MonopolyCardSpec(
    val id: String,
    val deck: MonopolyCardDeck,
    val titleEn: String,
    val titleFa: String,
    val bodyEn: String,
    val bodyFa: String,
    val effect: MonopolyCardEffect,
)

/**
 * Classic Atlantic City 40-space board definition + 16 Chance & 16 Community Chest cards.
 */
object MonopolyBoardData {

    const val BOARD_SIZE = 40
    const val GO_SPACE = 0
    const val JAIL_SPACE = 10
    const val FREE_PARKING_SPACE = 20
    const val GO_TO_JAIL_SPACE = 30
    const val GO_SALARY = 200
    const val JAIL_BAIL = 50
    const val MAX_BANK_HOUSES = 32
    const val MAX_BANK_HOTELS = 12

    val spaces: List<MonopolySpaceSpec> = listOf(
        MonopolySpaceSpec(0, "GO", "شروع (GO)", "GO", "شروع", MonopolySpaceType.GO),
        MonopolySpaceSpec(
            1, "Mediterranean Ave", "خیابان مدیترانه", "Medit.", "مدیترانه",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.BROWN, 60,
            listOf(2, 10, 30, 90, 160, 250),
        ),
        MonopolySpaceSpec(2, "Community Chest", "صندوق همگانی", "Chest", "صندوق", MonopolySpaceType.COMMUNITY_CHEST),
        MonopolySpaceSpec(
            3, "Baltic Avenue", "خیابان بالتیک", "Baltic", "بالتیک",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.BROWN, 60,
            listOf(4, 20, 60, 180, 320, 450),
        ),
        MonopolySpaceSpec(4, "Income Tax", "مالیات درآمد", "Inc. Tax", "مالیات", MonopolySpaceType.INCOME_TAX, taxAmount = 200),
        MonopolySpaceSpec(
            5, "Reading Railroad", "راه‌آهن ردینگ", "Reading", "ردینگ",
            MonopolySpaceType.RAILROAD, MonopolyColorGroup.RAILROAD, 200,
        ),
        MonopolySpaceSpec(
            6, "Oriental Avenue", "خیابان شرقی", "Oriental", "شرقی",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.LIGHT_BLUE, 100,
            listOf(6, 30, 90, 270, 400, 550),
        ),
        MonopolySpaceSpec(7, "Chance", "شانس", "Chance", "شانس", MonopolySpaceType.CHANCE),
        MonopolySpaceSpec(
            8, "Vermont Avenue", "خیابان ورمونت", "Vermont", "ورمونت",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.LIGHT_BLUE, 100,
            listOf(6, 30, 90, 270, 400, 550),
        ),
        MonopolySpaceSpec(
            9, "Connecticut Ave", "خیابان کنتیکت", "Conn.", "کنتیکت",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.LIGHT_BLUE, 120,
            listOf(8, 40, 100, 300, 450, 600),
        ),
        MonopolySpaceSpec(10, "Jail / Just Visiting", "زندان / ملاقات", "JAIL", "زندان", MonopolySpaceType.JAIL),
        MonopolySpaceSpec(
            11, "St. Charles Place", "میدان سنت چارلز", "St. Chas", "سنت چارلز",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.PINK, 140,
            listOf(10, 50, 150, 450, 625, 750),
        ),
        MonopolySpaceSpec(
            12, "Electric Company", "شرکت برق", "Electric", "برق",
            MonopolySpaceType.UTILITY, MonopolyColorGroup.UTILITY, 150,
        ),
        MonopolySpaceSpec(
            13, "States Avenue", "خیابان استیتس", "States", "استیتس",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.PINK, 140,
            listOf(10, 50, 150, 450, 625, 750),
        ),
        MonopolySpaceSpec(
            14, "Virginia Avenue", "خیابان ویرجینیا", "Virginia", "ویرجینیا",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.PINK, 160,
            listOf(12, 60, 180, 500, 700, 900),
        ),
        MonopolySpaceSpec(
            15, "Pennsylvania RR", "راه‌آهن پنسیلوانیا", "Penn RR", "پنسیلوانیا",
            MonopolySpaceType.RAILROAD, MonopolyColorGroup.RAILROAD, 200,
        ),
        MonopolySpaceSpec(
            16, "St. James Place", "میدان سنت جیمز", "St. James", "سنت جیمز",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.ORANGE, 180,
            listOf(14, 70, 200, 550, 750, 950),
        ),
        MonopolySpaceSpec(17, "Community Chest", "صندوق همگانی", "Chest", "صندوق", MonopolySpaceType.COMMUNITY_CHEST),
        MonopolySpaceSpec(
            18, "Tennessee Avenue", "خیابان تنسی", "Tenn.", "تنسی",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.ORANGE, 180,
            listOf(14, 70, 200, 550, 750, 950),
        ),
        MonopolySpaceSpec(
            19, "New York Avenue", "خیابان نیویورک", "New York", "نیویورک",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.ORANGE, 200,
            listOf(16, 80, 220, 600, 800, 1000),
        ),
        MonopolySpaceSpec(20, "Free Parking", "پارکینگ آزاد", "PARKING", "پارکینگ", MonopolySpaceType.FREE_PARKING),
        MonopolySpaceSpec(
            21, "Kentucky Avenue", "خیابان کنتاکی", "Kentucky", "کنتاکی",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.RED, 220,
            listOf(18, 90, 250, 700, 875, 1050),
        ),
        MonopolySpaceSpec(22, "Chance", "شانس", "Chance", "شانس", MonopolySpaceType.CHANCE),
        MonopolySpaceSpec(
            23, "Indiana Avenue", "خیابان ایندیانا", "Indiana", "ایندیانا",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.RED, 220,
            listOf(18, 90, 250, 700, 875, 1050),
        ),
        MonopolySpaceSpec(
            24, "Illinois Avenue", "خیابان ایلینوی", "Illinois", "ایلینوی",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.RED, 240,
            listOf(20, 100, 300, 750, 925, 1100),
        ),
        MonopolySpaceSpec(
            25, "B. & O. Railroad", "راه‌آهن B&O", "B & O", "B&O",
            MonopolySpaceType.RAILROAD, MonopolyColorGroup.RAILROAD, 200,
        ),
        MonopolySpaceSpec(
            26, "Atlantic Avenue", "خیابان آتلانتیک", "Atlantic", "آتلانتیک",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.YELLOW, 260,
            listOf(22, 110, 330, 800, 975, 1150),
        ),
        MonopolySpaceSpec(
            27, "Ventnor Avenue", "خیابان ونتنور", "Ventnor", "ونتنور",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.YELLOW, 260,
            listOf(22, 110, 330, 800, 975, 1150),
        ),
        MonopolySpaceSpec(
            28, "Water Works", "اداره آب", "Water", "آب",
            MonopolySpaceType.UTILITY, MonopolyColorGroup.UTILITY, 150,
        ),
        MonopolySpaceSpec(
            29, "Marvin Gardens", "باغ‌های ماروین", "Marvin", "ماروین",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.YELLOW, 280,
            listOf(24, 120, 360, 850, 1025, 1200),
        ),
        MonopolySpaceSpec(30, "Go To Jail", "برو به زندان", "TO JAIL", "به زندان", MonopolySpaceType.GO_TO_JAIL),
        MonopolySpaceSpec(
            31, "Pacific Avenue", "خیابان پاسیفیک", "Pacific", "پاسیفیک",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.GREEN, 300,
            listOf(26, 130, 390, 900, 1100, 1275),
        ),
        MonopolySpaceSpec(
            32, "North Carolina Ave", "خیابان کارولینای شمالی", "N. Car.", "کارولینا",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.GREEN, 300,
            listOf(26, 130, 390, 900, 1100, 1275),
        ),
        MonopolySpaceSpec(33, "Community Chest", "صندوق همگانی", "Chest", "صندوق", MonopolySpaceType.COMMUNITY_CHEST),
        MonopolySpaceSpec(
            34, "Pennsylvania Ave", "خیابان پنسیلوانیا", "Penn.", "پنسیلوانیا",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.GREEN, 320,
            listOf(28, 150, 450, 1000, 1200, 1400),
        ),
        MonopolySpaceSpec(
            35, "Short Line", "راه‌آهن شورت لاین", "Short Ln", "شورت‌لاین",
            MonopolySpaceType.RAILROAD, MonopolyColorGroup.RAILROAD, 200,
        ),
        MonopolySpaceSpec(36, "Chance", "شانس", "Chance", "شانس", MonopolySpaceType.CHANCE),
        MonopolySpaceSpec(
            37, "Park Place", "پارک پلیس", "Park Pl", "پارک پلیس",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.DARK_BLUE, 350,
            listOf(35, 175, 500, 1100, 1300, 1500),
        ),
        MonopolySpaceSpec(38, "Luxury Tax", "مالیات تجملات", "Lux Tax", "تجملات", MonopolySpaceType.LUXURY_TAX, taxAmount = 100),
        MonopolySpaceSpec(
            39, "Boardwalk", "بوردواک", "Boardwk", "بوردواک",
            MonopolySpaceType.PROPERTY, MonopolyColorGroup.DARK_BLUE, 400,
            listOf(50, 200, 600, 1400, 1700, 2000),
        ),
    )

    val spaceByIndex: Map<Int, MonopolySpaceSpec> = spaces.associateBy { it.index }

    val spacesByGroup: Map<MonopolyColorGroup, List<MonopolySpaceSpec>> =
        spaces.filter { it.group != MonopolyColorGroup.NONE }.groupBy { it.group }

    val railroadIndices: List<Int> = listOf(5, 15, 25, 35)
    val utilityIndices: List<Int> = listOf(12, 28)

    fun space(index: Int): MonopolySpaceSpec = spaces[index.mod(BOARD_SIZE)]

    val chanceCards: List<MonopolyCardSpec> = listOf(
        MonopolyCardSpec(
            "ch_go", MonopolyCardDeck.CHANCE,
            "Advance to GO", "حرکت به خانه شروع",
            "Advance directly to GO and collect $200.",
            "مستقیماً به خانه شروع بروید و ۲۰۰ دلار دریافت کنید.",
            MonopolyCardEffect.MoveTo(0, true),
        ),
        MonopolyCardSpec(
            "ch_illinois", MonopolyCardDeck.CHANCE,
            "Advance to Illinois Ave", "حرکت به خیابان ایلینوی",
            "Advance to Illinois Avenue. If you pass GO, collect $200.",
            "به خیابان ایلینوی بروید. در صورت عبور از شروع ۲۰۰ دلار بگیرید.",
            MonopolyCardEffect.MoveTo(24, true),
        ),
        MonopolyCardSpec(
            "ch_st_charles", MonopolyCardDeck.CHANCE,
            "Advance to St. Charles Place", "حرکت به میدان سنت چارلز",
            "Advance to St. Charles Place. If you pass GO, collect $200.",
            "به میدان سنت چارلز بروید. در صورت عبور از شروع ۲۰۰ دلار بگیرید.",
            MonopolyCardEffect.MoveTo(11, true),
        ),
        MonopolyCardSpec(
            "ch_utility", MonopolyCardDeck.CHANCE,
            "Advance to Nearest Utility", "حرکت به نزدیک‌ترین تأسیسات",
            "Advance to the nearest Utility. If owned, pay 10× your dice roll.",
            "به نزدیک‌ترین تأسیسات بروید. اگر مالک دارد، ۱۰ برابر تاس بپردازید.",
            MonopolyCardEffect.AdvanceNearestUtilityTenTimes,
        ),
        MonopolyCardSpec(
            "ch_rr1", MonopolyCardDeck.CHANCE,
            "Express Railroad", "قطار سریع‌السیر",
            "Advance to the nearest Railroad and pay owner twice the rental.",
            "به نزدیک‌ترین راه‌آهن بروید و دو برابر اجاره بپردازید.",
            MonopolyCardEffect.AdvanceNearestRailroadDoubleRent,
        ),
        MonopolyCardSpec(
            "ch_rr2", MonopolyCardDeck.CHANCE,
            "Grand Line Ticket", "بلیط خط بزرگ راه‌آهن",
            "Advance to the nearest Railroad and pay owner twice the rental.",
            "به نزدیک‌ترین راه‌آهن بروید و دو برابر اجاره بپردازید.",
            MonopolyCardEffect.AdvanceNearestRailroadDoubleRent,
        ),
        MonopolyCardSpec(
            "ch_dividend", MonopolyCardDeck.CHANCE,
            "Bank Dividend", "سود سهام بانک",
            "Bank pays you a gilded dividend of $50.",
            "بانک ۵۰ دلار سود سهام به شما پرداخت می‌کند.",
            MonopolyCardEffect.CollectBank(50),
        ),
        MonopolyCardSpec(
            "ch_jail_free", MonopolyCardDeck.CHANCE,
            "Get Out of Jail Free", "کارت آزادی رایگان از زندان",
            "Keep this card until needed or trade it with another tycoon.",
            "این کارت را نگه دارید یا با سایر بازیکنان معامله کنید.",
            MonopolyCardEffect.GetOutOfJailFree,
        ),
        MonopolyCardSpec(
            "ch_back3", MonopolyCardDeck.CHANCE,
            "Detour Back 3 Spaces", "بازگشت ۳ خانه به عقب",
            "Go back 3 spaces along the Atlantic City avenue.",
            "۳ خانه در مسیر خیابان به عقب برگردید.",
            MonopolyCardEffect.MoveBack(3),
        ),
        MonopolyCardSpec(
            "ch_go_jail", MonopolyCardDeck.CHANCE,
            "Go Directly to Jail", "مستقیماً به زندان بروید",
            "Go directly to Jail. Do not pass GO, do not collect $200.",
            "مستقیماً به زندان بروید؛ از شروع عبور نکنید و جایزه نگیرید.",
            MonopolyCardEffect.GoToJail,
        ),
        MonopolyCardSpec(
            "ch_repairs", MonopolyCardDeck.CHANCE,
            "General Property Repairs", "تعمیرات عمومی املاک",
            "Pay $25 for each house and $100 for each hotel you own.",
            "بابت هر خانه ۲۵ دلار و هر هتل ۱۰۰ دلار بپردازید.",
            MonopolyCardEffect.Repairs(25, 100),
        ),
        MonopolyCardSpec(
            "ch_speeding", MonopolyCardDeck.CHANCE,
            "Speeding Fine", "جریمه سرعت غیرمجاز",
            "Pay a parlor carriage speeding fine of $15.",
            "۱۵ دلار جریمه سرعت غیرمجاز بپردازید.",
            MonopolyCardEffect.PayBank(15),
        ),
        MonopolyCardSpec(
            "ch_reading", MonopolyCardDeck.CHANCE,
            "Trip to Reading Railroad", "سفر به راه‌آهن ردینگ",
            "Take a trip to Reading Railroad. If you pass GO, collect $200.",
            "به راه‌آهن ردینگ بروید. در صورت عبور از شروع ۲۰۰ دلار بگیرید.",
            MonopolyCardEffect.MoveTo(5, true),
        ),
        MonopolyCardSpec(
            "ch_boardwalk", MonopolyCardDeck.CHANCE,
            "Walk on Boardwalk", "قدم‌زدن در بوردواک",
            "Advance token directly to Boardwalk.",
            "مهره خود را مستقیماً به بوردواک ببرید.",
            MonopolyCardEffect.MoveTo(39, true),
        ),
        MonopolyCardSpec(
            "ch_chairman", MonopolyCardDeck.CHANCE,
            "Chairman of the Board", "رئیس هیئت‌مدیره",
            "You have been elected Chairman. Pay each active player $50.",
            "رئیس هیئت‌مدیره شدید. به هر بازیکن فعال ۵۰ دلار بپردازید.",
            MonopolyCardEffect.PayEachPlayer(50),
        ),
        MonopolyCardSpec(
            "ch_loan", MonopolyCardDeck.CHANCE,
            "Building Loan Matures", "سررسید وام ساختمانی",
            "Your gilded building loan matures. Collect $150.",
            "وام ساختمانی شما به سررسید رسید. ۱۵۰ دلار دریافت کنید.",
            MonopolyCardEffect.CollectBank(150),
        ),
    )

    val communityChestCards: List<MonopolyCardSpec> = listOf(
        MonopolyCardSpec(
            "cc_go", MonopolyCardDeck.COMMUNITY_CHEST,
            "Advance to GO", "حرکت به خانه شروع",
            "Advance to GO and collect $200.",
            "به خانه شروع بروید و ۲۰۰ دلار دریافت کنید.",
            MonopolyCardEffect.MoveTo(0, true),
        ),
        MonopolyCardSpec(
            "cc_bank_error", MonopolyCardDeck.COMMUNITY_CHEST,
            "Bank Error in Your Favor", "خطای بانکی به سود شما",
            "A ledger error works in your favor. Collect $200.",
            "خطای حسابداری بانک به نفع شما شد. ۲۰۰ دلار بگیرید.",
            MonopolyCardEffect.CollectBank(200),
        ),
        MonopolyCardSpec(
            "cc_doctor", MonopolyCardDeck.COMMUNITY_CHEST,
            "Doctor's Fee", "حق‌الزحمه پزشک",
            "Pay $50 to the parlor physician.",
            "۵۰ دلار بابت حق‌الزحمه پزشک بپردازید.",
            MonopolyCardEffect.PayBank(50),
        ),
        MonopolyCardSpec(
            "cc_stock", MonopolyCardDeck.COMMUNITY_CHEST,
            "Sale of Stock", "فروش سهام",
            "From sale of gilded stock you collect $50.",
            "از فروش سهام ۵۰ دلار به دست آوردید.",
            MonopolyCardEffect.CollectBank(50),
        ),
        MonopolyCardSpec(
            "cc_jail_free", MonopolyCardDeck.COMMUNITY_CHEST,
            "Get Out of Jail Free", "کارت آزادی رایگان از زندان",
            "Keep this card until needed or trade it with another tycoon.",
            "این کارت را نگه دارید یا با سایر بازیکنان معامله کنید.",
            MonopolyCardEffect.GetOutOfJailFree,
        ),
        MonopolyCardSpec(
            "cc_go_jail", MonopolyCardDeck.COMMUNITY_CHEST,
            "Go to Jail", "برو به زندان",
            "Go directly to Jail. Do not pass GO, do not collect $200.",
            "مستقیماً به زندان بروید و جایزه شروع نگیرید.",
            MonopolyCardEffect.GoToJail,
        ),
        MonopolyCardSpec(
            "cc_holiday", MonopolyCardDeck.COMMUNITY_CHEST,
            "Holiday Fund Matures", "سررسید صندوق تعطیلات",
            "Your holiday fund matures. Receive $100.",
            "صندوق تعطیلات شما آزاد شد. ۱۰۰ دلار دریافت کنید.",
            MonopolyCardEffect.CollectBank(100),
        ),
        MonopolyCardSpec(
            "cc_tax_refund", MonopolyCardDeck.COMMUNITY_CHEST,
            "Income Tax Refund", "بازپرداخت مالیات",
            "Treasury issues an income tax refund. Collect $20.",
            "خزانه ۲۰ دلار مالیات اضافه را به شما برمی‌گرداند.",
            MonopolyCardEffect.CollectBank(20),
        ),
        MonopolyCardSpec(
            "cc_birthday", MonopolyCardDeck.COMMUNITY_CHEST,
            "Grand Birthday Gala", "جشن تولد بزرگ",
            "It is your birthday! Collect $10 from every active player.",
            "تولد شماست! از هر بازیکن فعال ۱۰ دلار هدیه بگیرید.",
            MonopolyCardEffect.CollectFromEachPlayer(10),
        ),
        MonopolyCardSpec(
            "cc_insurance", MonopolyCardDeck.COMMUNITY_CHEST,
            "Life Insurance Matures", "سررسید بیمه عمر",
            "Your policy matures. Collect $100.",
            "بیمه شما به سررسید رسید. ۱۰۰ دلار دریافت کنید.",
            MonopolyCardEffect.CollectBank(100),
        ),
        MonopolyCardSpec(
            "cc_hospital", MonopolyCardDeck.COMMUNITY_CHEST,
            "Hospital Fees", "هزینه بیمارستان",
            "Pay $100 in hospital fees.",
            "۱۰۰ دلار بابت هزینه‌های بیمارستان بپردازید.",
            MonopolyCardEffect.PayBank(100),
        ),
        MonopolyCardSpec(
            "cc_school", MonopolyCardDeck.COMMUNITY_CHEST,
            "Academy Tuition", "شهریه آکادمی",
            "Pay $50 in academy tuition fees.",
            "۵۰ دلار بابت شهریه آکادمی بپردازید.",
            MonopolyCardEffect.PayBank(50),
        ),
        MonopolyCardSpec(
            "cc_consult", MonopolyCardDeck.COMMUNITY_CHEST,
            "Consultancy Fee", "حق مشاوره",
            "Receive $25 consultancy fee from the Guild.",
            "۲۵ دلار حق مشاوره از انجمن دریافت کنید.",
            MonopolyCardEffect.CollectBank(25),
        ),
        MonopolyCardSpec(
            "cc_street_repairs", MonopolyCardDeck.COMMUNITY_CHEST,
            "Street Repair Assessment", "عوارض نوسازی خیابان",
            "Pay $40 per house and $115 per hotel you own.",
            "بابت هر خانه ۴۰ دلار و هر هتل ۱۱۵ دلار بپردازید.",
            MonopolyCardEffect.Repairs(40, 115),
        ),
        MonopolyCardSpec(
            "cc_beauty", MonopolyCardDeck.COMMUNITY_CHEST,
            "Parlor Design Prize", "جایزه طراحی سالن",
            "You won second prize in a parlor design contest. Collect $10.",
            "جایزه دوم طراحی را برنده شدید. ۱۰ دلار دریافت کنید.",
            MonopolyCardEffect.CollectBank(10),
        ),
        MonopolyCardSpec(
            "cc_inherit", MonopolyCardDeck.COMMUNITY_CHEST,
            "Estate Inheritance", "ارثیه خانوادگی",
            "You inherit $100 from a gilded estate.",
            "۱۰۰ دلار ارثیه دریافت می‌کنید.",
            MonopolyCardEffect.CollectBank(100),
        ),
    )

    val cardById: Map<String, MonopolyCardSpec> =
        (chanceCards + communityChestCards).associateBy { it.id }
}
