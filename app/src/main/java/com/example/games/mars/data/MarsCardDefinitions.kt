package com.example.games.mars.data

import com.example.games.mars.model.CardResourceType
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsResourceBundle
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTag
import com.example.games.mars.model.MarsTileType

/**
 * Requirement gate evaluated before a project card may be played.
 * Global requirements automatically respect Inventrix / Adaptation Technology / Special Design +/-2 step tolerance.
 */
data class MarsCardRequirement(
    val minTemp: Int? = null,
    val maxTemp: Int? = null,
    val minOxygen: Int? = null,
    val maxOxygen: Int? = null,
    val minOceans: Int? = null,
    val maxOceans: Int? = null,
    val requiredTags: Map<MarsTag, Int> = emptyMap(),
    val minProduction: Map<MarsResourceType, Int> = emptyMap(),
    val requiresGreeneryOwned: Boolean = false,
    val requiresAnyCityOnMars: Boolean = false,
    val requiresTwoAdjacentCitiesSlot: Boolean = false,
)

/**
 * Dynamic Victory Point formulas for endgame scoring.
 */
sealed class MarsVpFormula {
    data class Fixed(val vp: Int) : MarsVpFormula()
    data class PerCardResource(val perResources: Int, val vpEach: Int = 1) : MarsVpFormula()
    data class PerTag(val tag: MarsTag, val perTags: Int = 1, val countAllPlayers: Boolean = false) : MarsVpFormula()
    data class PerCityOnMars(val perCities: Int = 3, val allPlayers: Boolean = true) : MarsVpFormula()
    data object CapitalOceans : MarsVpFormula()
    data object CommercialDistrictCities : MarsVpFormula()
    data object SearchForLifeThreeVp : MarsVpFormula()
}

/**
 * Active blue card once-per-generation action descriptor.
 */
data class MarsCardActionSpec(
    val id: String,
    val labelEn: String,
    val labelFa: String,
    val mcCost: Int = 0,
    val energyCost: Int = 0,
    val heatCost: Int = 0,
    val steelCost: Int = 0,
    val titaniumCost: Int = 0,
    val plantCost: Int = 0,
    val spendOwnCardResources: Int = 0,
    val addSelfCardResources: Int = 0,
    val addTargetCardResourceType: CardResourceType = CardResourceType.NONE,
    val addTargetCardResourceCount: Int = 0,
    val drawCards: Int = 0,
    val gainResources: MarsResourceBundle = MarsResourceBundle(),
    val gainTr: Int = 0,
    val raiseTemp: Int = 0,
    val raiseOxygen: Int = 0,
    val removeAnyPlant: Int = 0,
    val stealCardResourceType: CardResourceType = CardResourceType.NONE,
    val specialKey: String = "",
)

/**
 * Passive ongoing effect descriptor for blue active cards.
 */
data class MarsPassiveEffect(
    val discountAllCards: Int = 0,
    val discountTag: MarsTag? = null,
    val discountTagAmount: Int = 0,
    val discountStandardProjects: Int = 0,
    val steelValueBonus: Int = 0,
    val titaniumValueBonus: Int = 0,
    val globalRequirementTolerance: Int = 0,
    val protectPlantsAndMicrobesAndAnimals: Boolean = false,
    val eventRebateMc: Int = 0,
    val oceanGainPlants: Int = 0,
    val cityGainMc: Int = 0,
    val animalOrPlantTagAddSelfResource: Boolean = false,
    val plantTagGainMc: Int = 0,
    val scienceTagDrawOrEffect: String = "",
    val spaceEventRebateMc: Int = 0,
    val heatOnSpaceEvent: Int = 0,
    val anyCityGainAnimal: Boolean = false,
    val microbeTagGainMc: Int = 0,
    val cost20PlusRebateMc: Int = 0,
)

/**
 * Declarative specification for an official Terraforming Mars project card.
 */
data class MarsCardSpec(
    val id: String,
    val number: Int,
    val nameEn: String,
    val nameFa: String,
    val cost: Int,
    val category: MarsCardCategory,
    val tags: List<MarsTag>,
    val corporateEra: Boolean = false,
    val requirement: MarsCardRequirement = MarsCardRequirement(),
    val productionDelta: MarsResourceBundle = MarsResourceBundle(),
    val resourceDelta: MarsResourceBundle = MarsResourceBundle(),
    val trDelta: Int = 0,
    val tempSteps: Int = 0,
    val oxygenSteps: Int = 0,
    val oceanCount: Int = 0,
    val drawCards: Int = 0,
    val placeTile: MarsTileType? = null,
    val cardResourceType: CardResourceType = CardResourceType.NONE,
    val initialCardResources: Int = 0,
    val addResourcesToAnyCardType: CardResourceType = CardResourceType.NONE,
    val addResourcesToAnyCardCount: Int = 0,
    val removeOpponentResource: Pair<MarsResourceType, Int>? = null,
    val decreaseOpponentProduction: Pair<MarsResourceType, Int>? = null,
    val gainMcPerTag: Pair<MarsTag, Int>? = null,
    val gainMcProdPerTag: Pair<MarsTag, Int>? = null,
    val gainMcProdPerCity: Boolean = false,
    val gainMcProdPerAllCities: Boolean = false,
    val gainEnergyProdPerPowerTag: Boolean = false,
    val gainPlantProdPerPlantTag: Boolean = false,
    val gainHeatProdPerEnergyProd: Boolean = false,
    val passive: MarsPassiveEffect? = null,
    val action: MarsCardActionSpec? = null,
    val vpFormula: MarsVpFormula? = null,
    val specialKey: String = "",
    val summaryEn: String,
    val summaryFa: String = "",
) {
    fun name(isPersian: Boolean): String = if (isPersian && nameFa.isNotBlank()) nameFa else nameEn
    fun summary(isPersian: Boolean): String = if (isPersian && summaryFa.isNotBlank()) summaryFa else summaryEn
}

/**
 * Official Terraforming Mars Corporation specification.
 */
data class MarsCorpSpec(
    val id: String,
    val nameEn: String,
    val nameFa: String,
    val startingMc: Int,
    val startingResources: MarsResourceBundle = MarsResourceBundle(),
    val startingProduction: MarsResourceBundle = MarsResourceBundle(),
    val tags: List<MarsTag> = emptyList(),
    val corporateEra: Boolean = false,
    val isBeginner: Boolean = false,
    val accentHex: Long,
    val abilityEn: String,
    val abilityFa: String,
    val firstActionKey: String = "",
) {
    fun name(isPersian: Boolean): String = if (isPersian) nameFa else nameEn
    fun ability(isPersian: Boolean): String = if (isPersian) abilityFa else abilityEn
}

/**
 * All 12 official Base + Corporate Era corporations plus Beginner Corporation.
 */
object MarsCorpCatalog {

    const val BEGINNER = "corp_beginner"
    const val CREDICOR = "corp_credicor"
    const val ECOLINE = "corp_ecoline"
    const val HELION = "corp_helion"
    const val INTERPLANETARY = "corp_interplanetary"
    const val INVENTRIX = "corp_inventrix"
    const val MINING_GUILD = "corp_mining_guild"
    const val PHOBOLOG = "corp_phobolog"
    const val SATURN_SYSTEMS = "corp_saturn_systems"
    const val TERACTOR = "corp_teractor"
    const val THARSIS_REPUBLIC = "corp_tharsis_republic"
    const val THORGATE = "corp_thorgate"
    const val UNMI = "corp_unmi"

    val allCorporations: List<MarsCorpSpec> = listOf(
        MarsCorpSpec(
            id = BEGINNER,
            nameEn = "Beginner Corporation",
            nameFa = "شرکت آغازگر",
            startingMc = 42,
            isBeginner = true,
            accentHex = 0xFFD9A64AL,
            abilityEn = "Start with 42 M€ and keep all 10 starting project cards for free.",
            abilityFa = "با ۴۲ مگاکردیت شروع کنید و هر ۱۰ کارت اولیه را رایگان نگه دارید.",
        ),
        MarsCorpSpec(
            id = CREDICOR,
            nameEn = "Credicor",
            nameFa = "کردیکور",
            startingMc = 57,
            accentHex = 0xFFC84B31L,
            abilityEn = "Start with 57 M€. After paying for a card or standard project with basic cost ≥ 20 M€, gain 4 M€.",
            abilityFa = "شروع با ۵۷ M€. پس از پرداخت کارت یا پروژه استاندارد با هزینه پایه ۲۰+ M€، ۴ M€ برگردانید.",
        ),
        MarsCorpSpec(
            id = ECOLINE,
            nameEn = "Ecoline",
            nameFa = "اکولاین",
            startingMc = 36,
            startingResources = MarsResourceBundle(plants = 3),
            startingProduction = MarsResourceBundle(plants = 2),
            tags = listOf(MarsTag.PLANT),
            accentHex = 0xFF3DA35DL,
            abilityEn = "Start with 36 M€, 3 Plants, +2 Plant prod. You need only 7 Plants (instead of 8) to place a Greenery.",
            abilityFa = "شروع با ۳۶ M€، ۳ گیاه و +۲ تولید گیاه. برای ساخت فضای سبز به جای ۸ فقط ۷ گیاه لازم دارید.",
        ),
        MarsCorpSpec(
            id = HELION,
            nameEn = "Helion",
            nameFa = "هلیون",
            startingMc = 42,
            startingProduction = MarsResourceBundle(heat = 3),
            tags = listOf(MarsTag.SPACE),
            accentHex = 0xFFE86A33L,
            abilityEn = "Start with 42 M€ and +3 Heat prod. You may spend Heat resources as M€.",
            abilityFa = "شروع با ۴۲ M€ و +۳ تولید گرما. می‌توانید منابع گرما را به عنوان M€ خرج کنید.",
        ),
        MarsCorpSpec(
            id = INTERPLANETARY,
            nameEn = "Interplanetary Cinematics",
            nameFa = "سینماتیکس بین‌سیاره‌ای",
            startingMc = 30,
            startingResources = MarsResourceBundle(steel = 20),
            tags = listOf(MarsTag.BUILDING),
            accentHex = 0xFFD98E32L,
            abilityEn = "Start with 30 M€ and 20 Steel. Each time you play an Event card, gain 2 M€.",
            abilityFa = "شروع با ۳۰ M€ و ۲۰ فولاد. هر بار که کارت رویداد بازی کنید ۲ M€ می‌گیرید.",
        ),
        MarsCorpSpec(
            id = INVENTRIX,
            nameEn = "Inventrix",
            nameFa = "اینونتریکس",
            startingMc = 45,
            tags = listOf(MarsTag.SCIENCE),
            accentHex = 0xFF3E92CCL,
            abilityEn = "Start with 45 M€; first action: draw 3 cards. Your global parameter requirements are ±2 steps.",
            abilityFa = "شروع با ۴۵ M€ و کشیدن ۳ کارت اولیه. شرط‌های دما، اکسیژن و اقیانوس شما ۲± گام انعطاف دارند.",
            firstActionKey = "DRAW_3",
        ),
        MarsCorpSpec(
            id = MINING_GUILD,
            nameEn = "Mining Guild",
            nameFa = "انجمن معدن‌کاران",
            startingMc = 30,
            startingResources = MarsResourceBundle(steel = 5),
            startingProduction = MarsResourceBundle(steel = 1),
            tags = listOf(MarsTag.BUILDING, MarsTag.BUILDING),
            accentHex = 0xFFA46B42L,
            abilityEn = "Start with 30 M€, 5 Steel, +1 Steel prod. Gain +1 Steel prod whenever you get Steel or Titanium placement bonus.",
            abilityFa = "شروع با ۳۰ M€، ۵ فولاد و +۱ تولید فولاد. هر بار پاداش فولاد یا تیتانیوم نقشه بگیرید، +۱ تولید فولاد می‌گیرید.",
        ),
        MarsCorpSpec(
            id = PHOBOLOG,
            nameEn = "Phobolog",
            nameFa = "فوبولوگ",
            startingMc = 23,
            startingResources = MarsResourceBundle(titanium = 10),
            tags = listOf(MarsTag.SPACE),
            accentHex = 0xFF5D7399L,
            abilityEn = "Start with 23 M€ and 10 Titanium. Your Titanium resources are worth 4 M€ each instead of 3 M€.",
            abilityFa = "شروع با ۲۳ M€ و ۱۰ تیتانیوم. هر واحد تیتانیوم شما به جای ۳ M€ برابر ۴ M€ ارزش دارد.",
        ),
        MarsCorpSpec(
            id = SATURN_SYSTEMS,
            nameEn = "Saturn Systems",
            nameFa = "ساترن سیستمز",
            startingMc = 42,
            startingProduction = MarsResourceBundle(titanium = 1),
            tags = listOf(MarsTag.JOVIAN),
            corporateEra = true,
            accentHex = 0xFF8C62B8L,
            abilityEn = "Start with 42 M€ and +1 Titanium prod. Whenever any Jovian tag is played (including this), gain +1 M€ prod.",
            abilityFa = "شروع با ۴۲ M€ و +۱ تولید تیتانیوم. با بازی هر نشان مشتری (حتی این شرکت)، +۱ تولید M€ می‌گیرید.",
        ),
        MarsCorpSpec(
            id = TERACTOR,
            nameEn = "Teractor",
            nameFa = "تراکتور",
            startingMc = 60,
            tags = listOf(MarsTag.EARTH),
            corporateEra = true,
            accentHex = 0xFF2B7A9BL,
            abilityEn = "Start with 60 M€. When playing an Earth tag, pay 3 M€ less for it.",
            abilityFa = "شروع با ۶۰ M€. هنگام بازی کارت‌های دارای نشان زمین، ۳ M€ تخفیف می‌گیرید.",
        ),
        MarsCorpSpec(
            id = THARSIS_REPUBLIC,
            nameEn = "Tharsis Republic",
            nameFa = "جمهوری تارسیس",
            startingMc = 40,
            tags = listOf(MarsTag.BUILDING),
            accentHex = 0xFFC95A2BL,
            abilityEn = "Start with 40 M€; first action: place a City. Gain +1 M€ prod when any City is placed on Mars, and +3 M€ when you place a City.",
            abilityFa = "شروع با ۴۰ M€ و ساخت شهر اول. با ساخت هر شهر روی مریخ +۱ تولید M€ و با ساخت شهر خودتان +۳ M€ می‌گیرید.",
            firstActionKey = "PLACE_CITY",
        ),
        MarsCorpSpec(
            id = THORGATE,
            nameEn = "Thorgate",
            nameFa = "تورگیت",
            startingMc = 48,
            startingProduction = MarsResourceBundle(energy = 1),
            tags = listOf(MarsTag.POWER),
            accentHex = 0xFF9B51E0L,
            abilityEn = "Start with 48 M€ and +1 Energy prod. Power cards and Power Plant standard project cost 3 M€ less.",
            abilityFa = "شروع با ۴۸ M€ و +۱ تولید انرژی. کارت‌های انرژی و پروژه استاندارد نیروگاه ۳ M€ ارزان‌ترند.",
        ),
        MarsCorpSpec(
            id = UNMI,
            nameEn = "UN Mars Initiative",
            nameFa = "ابتکار مریخ سازمان ملل",
            startingMc = 40,
            tags = listOf(MarsTag.EARTH),
            accentHex = 0xFF2E86ABL,
            abilityEn = "Start with 40 M€. Action: If your TR was raised this generation, pay 3 M€ to raise TR 1 more step.",
            abilityFa = "شروع با ۴۰ M€. اقدام: اگر در این نسل TR شما بالا رفته، با پرداخت ۳ M€ آن را ۱ پله بیشتر بالا ببرید.",
        ),
    )

    val byId: Map<String, MarsCorpSpec> = allCorporations.associateBy { it.id }

    fun playableCorps(corporateEra: Boolean): List<MarsCorpSpec> =
        allCorporations.filter { !it.isBeginner && (corporateEra || !it.corporateEra) }

    fun get(id: String): MarsCorpSpec = byId[id] ?: allCorporations.first()
}
