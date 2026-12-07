package com.example.games.chinatown.model

/**
 * Selectable strategic intelligence tier for Chinatown 1965 AI seats.
 */
enum class ChinatownBotDifficulty(
    val futureYearDiscount: Double,
    val baseSurplusShare: Double,
    val maxProposalsPerYear: Int,
    val maxProposalsPerPartnerPerYear: Int,
    val maxCountersPerPartnerPerYear: Int,
    val leaderTaxRate: Double,
    val enableComplexBundles: Boolean,
    val enableBuildDiscipline: Boolean,
    val enableTradeBaitLotSelection: Boolean,
    val titleEn: String,
    val titleFa: String,
    val shortEn: String,
    val shortFa: String,
    val descEn: String,
    val descFa: String,
) {
    EASY(
        futureYearDiscount = 0.65,
        baseSurplusShare = 0.35,
        maxProposalsPerYear = 2,
        maxProposalsPerPartnerPerYear = 1,
        maxCountersPerPartnerPerYear = 1,
        leaderTaxRate = 0.0,
        enableComplexBundles = false,
        enableBuildDiscipline = false,
        enableTradeBaitLotSelection = false,
        titleEn = "Easy",
        titleFa = "آسان",
        shortEn = "Easy",
        shortFa = "آسان",
        descEn = "Friendly local traders — simple swaps & forgiving offers.",
        descFa = "معامله‌گران خوش‌برخورد — تبادل ساده و پیشنهادهای انعطاف‌پذیر.",
    ),
    MEDIUM(
        futureYearDiscount = 0.85,
        baseSurplusShare = 0.50,
        maxProposalsPerYear = 3,
        maxProposalsPerPartnerPerYear = 2,
        maxCountersPerPartnerPerYear = 2,
        leaderTaxRate = 0.12,
        enableComplexBundles = true,
        enableBuildDiscipline = true,
        enableTradeBaitLotSelection = false,
        titleEn = "Medium",
        titleFa = "متوسط",
        shortEn = "Med",
        shortFa = "متوسط",
        descEn = "Savvy families — balanced win-win swaps, counters & cluster plans.",
        descFa = "خاندان‌های باتجربه — معاملات برد-برد، چانه‌زنی و برنامه‌ریزی خوشه‌ای.",
    ),
    HARD(
        futureYearDiscount = 0.96,
        baseSurplusShare = 0.58,
        maxProposalsPerYear = 4,
        maxProposalsPerPartnerPerYear = 2,
        maxCountersPerPartnerPerYear = 2,
        leaderTaxRate = 0.22,
        enableComplexBundles = true,
        enableBuildDiscipline = true,
        enableTradeBaitLotSelection = true,
        titleEn = "Hard",
        titleFa = "سخت",
        shortEn = "Hard",
        shortFa = "سخت",
        descEn = "Mott Street moguls — complex multi-asset bundles, leader taxes & coalitions.",
        descFa = "سرمایه‌داران خیابان مات — بسته‌های ترکیبی، مالیات پیشتاز و ائتلاف.",
    );

    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
    fun shortLabel(isPersian: Boolean): String = if (isPersian) shortFa else shortEn
    fun description(isPersian: Boolean): String = if (isPersian) descFa else descEn

    fun next(): ChinatownBotDifficulty = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromNameSafe(raw: String?): ChinatownBotDifficulty =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

/**
 * Distinct human-like negotiation personalities assigned to Mott Street bot families.
 */
enum class ChinatownBotPersona(
    val initialTrust: Int,
    val surplusBias: Double,
    val winWinBonusWeight: Double,
    val diplomacyMultiplier: Double,
    val landBias: Double,
    val shopBias: Double,
    val titleEn: String,
    val titleFa: String,
    val shortEn: String,
    val shortFa: String,
) {
    BROKER(
        initialTrust = 6,
        surplusBias = -0.05,
        winWinBonusWeight = 1.25,
        diplomacyMultiplier = 1.15,
        landBias = 1.0,
        shopBias = 1.0,
        titleEn = "Deal Broker",
        titleFa = "کارگزار معامله",
        shortEn = "Broker",
        shortFa = "کارگزار",
    ),
    TYCOON(
        initialTrust = -5,
        surplusBias = 0.07,
        winWinBonusWeight = 0.90,
        diplomacyMultiplier = 0.95,
        landBias = 1.08,
        shopBias = 0.98,
        titleEn = "Hard Tycoon",
        titleFa = "تاجر سرسخت",
        shortEn = "Tycoon",
        shortFa = "سرسخت",
    ),
    ARCHITECT(
        initialTrust = 0,
        surplusBias = 0.02,
        winWinBonusWeight = 1.15,
        diplomacyMultiplier = 1.0,
        landBias = 1.12,
        shopBias = 1.06,
        titleEn = "Chain Architect",
        titleFa = "معمار زنجیره",
        shortEn = "Architect",
        shortFa = "معمار",
    ),
    DIPLOMAT(
        initialTrust = 10,
        surplusBias = -0.03,
        winWinBonusWeight = 1.35,
        diplomacyMultiplier = 1.35,
        landBias = 0.98,
        shopBias = 1.04,
        titleEn = "Block Diplomat",
        titleFa = "دیپلمات محله",
        shortEn = "Diplomat",
        shortFa = "دیپلمات",
    );

    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
    fun shortLabel(isPersian: Boolean): String = if (isPersian) shortFa else shortEn

    companion object {
        fun fromNameSafe(raw: String?): ChinatownBotPersona =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ARCHITECT

        fun forSeat(index: Int, id: String): ChinatownBotPersona {
            val hash = kotlin.math.abs(id.hashCode() + index * 31)
            return entries[hash % entries.size]
        }
    }
}

/**
 * Bilateral diplomatic stance between a bot family and a specific counterparty.
 */
enum class DiplomacyStance(
    val labelEn: String,
    val labelFa: String,
) {
    ALLY("Ally", "متحد"),
    FRIENDLY("Friendly", "دوستانه"),
    NEUTRAL("Neutral", "خنثی"),
    WARY("Wary", "محتاط"),
    RIVAL("Rival", "رقیب");

    fun label(isPersian: Boolean): String = if (isPersian) labelFa else labelEn

    companion object {
        fun fromTrust(trust: Int, isRunawayLeader: Boolean): DiplomacyStance = when {
            trust <= -30 || (isRunawayLeader && trust < 15) -> RIVAL
            trust <= -12 -> WARY
            trust >= 25 -> ALLY
            trust >= 8 -> FRIENDLY
            else -> NEUTRAL
        }
    }
}

/**
 * Strategic intent attached to bot proposals so players understand why the deal helps both sides.
 */
enum class TradeOfferIntent(
    val badgeEn: String,
    val badgeFa: String,
    val pitchEn: String,
    val pitchFa: String,
) {
    WIN_WIN_SWAP(
        badgeEn = "Win-Win Swap",
        badgeFa = "معامله برد-برد",
        pitchEn = "We each hold a piece the other family needs — let's swap cleanly.",
        pitchFa = "هر دو قطعه مورد نیاز هم را داریم؛ یک معاوضه منصفانه انجام دهیم.",
    ),
    COMPLEX_BUNDLE(
        badgeEn = "Synergy Bundle",
        badgeFa = "بسته هم‌افزایی",
        pitchEn = "Bundled plots & shop tiles to unlock chains on both sides.",
        pitchFa = "بسته ترکیبی زمین و کاشی برای تکمیل هم‌زمان زنجیره‌های دو طرف.",
    ),
    MONOPOLY_PUSH(
        badgeEn = "Chain Completion",
        badgeFa = "تکمیل زنجیره",
        pitchEn = "This completes a full chain — willing to pay a fair premium.",
        pitchFa = "این معامله یک زنجیره کامل می‌سازد؛ حاضرم بهای منصفانه بپردازم.",
    ),
    STRATEGIC_SALE(
        badgeEn = "Smart Sale",
        badgeFa = "فروش هوشمند",
        pitchEn = "I see how valuable this piece is to your block — make it worth mine.",
        pitchFa = "ارزش بالای این قطعه برای بلوک شما مشخص است؛ سود منصفانه تقسیم شود.",
    ),
    ALLIANCE_DEAL(
        badgeEn = "Coalition Deal",
        badgeFa = "توافق ائتلافی",
        pitchEn = "Let's trade favorably together to catch the table leader.",
        pitchFa = "بیایید با معامله‌ای هماهنگ به پیشتاز میز برسیم.",
    ),
    FAIR_COUNTER(
        badgeEn = "Balanced Counter",
        badgeFa = "پیشنهاد متقابل",
        pitchEn = "Close! Adjusting the balance so both families profit.",
        pitchFa = "نزدیک است؛ با اصلاح جزئی هر دو خاندان سود می‌کنند.",
    ),
    LEADER_TAX(
        badgeEn = "Leader Premium",
        badgeFa = "حق‌الزحمه پیشتاز",
        pitchEn = "You're leading Mott Street — helping your empire costs extra.",
        pitchFa = "شما پیشتاز جدول هستید؛ امتیاز دادن به صدرنشین نرخ بالاتری دارد.",
    ),
    CASH_BUYOUT(
        badgeEn = "Cash Offer",
        badgeFa = "خرید نقدی",
        pitchEn = "Solid cash buyout for a plot that fits my district plan.",
        pitchFa = "پیشنهاد نقدی مستقیم برای قطعه هماهنگ با نقشه بلوک من.",
    );

    fun badgeLabel(isPersian: Boolean): String = if (isPersian) badgeFa else badgeEn
    fun pitchLine(isPersian: Boolean): String = if (isPersian) pitchFa else pitchEn

    companion object {
        fun fromNameSafe(raw: String?): TradeOfferIntent? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}
