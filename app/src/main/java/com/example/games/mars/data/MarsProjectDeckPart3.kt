package com.example.games.mars.data

import com.example.games.mars.model.CardResourceType
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsResourceBundle
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTag
import com.example.games.mars.model.MarsTileType

/**
 * Official Base Game + Corporate Era Project Cards #141–#208, plus the unified [MarsCardCatalog].
 * Total deck: 208 official cards (137 Base Game + 71 Corporate Era).
 */
internal object MarsProjectDeckPart3 {

    private val B = MarsCardCategory.ACTIVE_BLUE
    private val G = MarsCardCategory.AUTOMATED_GREEN
    private val R = MarsCardCategory.EVENT_RED

    private fun res(
        mc: Int = 0,
        st: Int = 0,
        ti: Int = 0,
        pl: Int = 0,
        en: Int = 0,
        ht: Int = 0,
    ) = MarsResourceBundle(mc, st, ti, pl, en, ht)

    private fun vp(n: Int) = MarsVpFormula.Fixed(n)

    val cards: List<MarsCardSpec> = listOf(
        MarsCardSpec(
            id = "c141_power_plant", number = 141,
            nameEn = "Power Plant", nameFa = "نیروگاه برق",
            cost = 4, category = G, tags = listOf(MarsTag.POWER, MarsTag.BUILDING),
            productionDelta = res(en = 1),
            summaryEn = "+1 Energy production.",
            summaryFa = "+۱ تولید انرژی.",
        ),
        MarsCardSpec(
            id = "c142_mohole_area", number = 142,
            nameEn = "Mohole Area", nameFa = "منطقه موهول",
            cost = 20, category = G, tags = listOf(MarsTag.BUILDING),
            productionDelta = res(ht = 4), placeTile = MarsTileType.MOHOLE_AREA,
            summaryEn = "+4 Heat prod. Place Mohole Area on an Ocean-reserved space.",
            summaryFa = "+۴ تولید گرما. ساخت موهول روی یک خانه اقیانوسی.",
        ),
        MarsCardSpec(
            id = "c143_large_convoy", number = 143,
            nameEn = "Large Convoy", nameFa = "کاروان بزرگ",
            cost = 36, category = R, tags = listOf(MarsTag.EARTH, MarsTag.SPACE, MarsTag.EVENT),
            oceanCount = 1, drawCards = 2, resourceDelta = res(pl = 5),
            vpFormula = vp(2),
            summaryEn = "Place 1 Ocean, draw 2 cards, gain 5 Plants (or add 4 Animals). 2 VP.",
            summaryFa = "ساخت ۱ اقیانوس، کشیدن ۲ کارت و دریافت ۵ گیاه. ۲ امتیاز.",
        ),
        MarsCardSpec(
            id = "c144_titanium_mine", number = 144,
            nameEn = "Titanium Mine", nameFa = "معدن تیتانیوم",
            cost = 7, category = G, tags = listOf(MarsTag.BUILDING), corporateEra = true,
            productionDelta = res(ti = 1),
            summaryEn = "+1 Titanium production.",
            summaryFa = "+۱ تولید تیتانیوم.",
        ),
        MarsCardSpec(
            id = "c145_tectonic_stress_power", number = 145,
            nameEn = "Tectonic Stress Power", nameFa = "نیروگاه تنش تکتونیکی",
            cost = 18, category = G, tags = listOf(MarsTag.POWER, MarsTag.BUILDING),
            requirement = MarsCardRequirement(requiredTags = mapOf(MarsTag.SCIENCE to 2)),
            productionDelta = res(en = 3), vpFormula = vp(1),
            summaryEn = "Requires 2 Science tags. +3 Energy prod. 1 VP.",
            summaryFa = "نیاز به ۲ نشان علم. +۳ تولید انرژی. ۱ امتیاز.",
        ),
        MarsCardSpec(
            id = "c146_nitrophilic_moss", number = 146,
            nameEn = "Nitrophilic Moss", nameFa = "خزه نیتروژن‌دوست",
            cost = 8, category = G, tags = listOf(MarsTag.PLANT),
            requirement = MarsCardRequirement(minOceans = 3),
            resourceDelta = res(pl = -2), productionDelta = res(pl = 2),
            specialKey = "REQUIRES_2_PLANTS",
            summaryEn = "Requires 3 Oceans and losing 2 Plants. +2 Plant prod.",
            summaryFa = "نیاز به ۳ اقیانوس و خرج ۲ گیاه. +۲ تولید گیاه.",
        ),
        MarsCardSpec(
            id = "c147_herbivores", number = 147,
            nameEn = "Herbivores", nameFa = "گیاه‌خواران",
            cost = 12, category = B, tags = listOf(MarsTag.ANIMAL),
            requirement = MarsCardRequirement(minOxygen = 8),
            decreaseOpponentProduction = MarsResourceType.PLANTS to 1,
            cardResourceType = CardResourceType.ANIMAL, initialCardResources = 1,
            passive = MarsPassiveEffect(scienceTagDrawOrEffect = "HERBIVORES"),
            vpFormula = MarsVpFormula.PerCardResource(2, 1),
            summaryEn = "Requires 8% O₂. +1 Animal, -1 any Plant prod. Effect: +1 Animal whenever you place Greenery. 1 VP/2.",
            summaryFa = "نیاز به ۸٪ اکسیژن. +۱ حیوان، -۱ تولید گیاه حریف. با هر فضای سبز شما +۱ حیوان. هر ۲ حیوان ۱ امتیاز.",
        ),
        MarsCardSpec(
            id = "c148_insects", number = 148,
            nameEn = "Insects", nameFa = "حشرات",
            cost = 9, category = G, tags = listOf(MarsTag.MICROBE),
            requirement = MarsCardRequirement(minOxygen = 6),
            gainPlantProdPerPlantTag = true,
            summaryEn = "Requires 6% O₂. +1 Plant prod per Plant tag you have.",
            summaryFa = "نیاز به ۶٪ اکسیژن. +۱ تولید گیاه به ازای هر نشان گیاه شما.",
        ),
        MarsCardSpec(
            id = "c149_ceos_favorite_project", number = 149,
            nameEn = "CEO's Favorite Project", nameFa = "پروژه محبوب مدیرعامل",
            cost = 1, category = R, tags = listOf(MarsTag.EVENT), corporateEra = true,
            specialKey = "ADD_1_TO_ANY_CARD_WITH_RES",
            summaryEn = "Add 1 resource to any card you own that already has at least 1 resource.",
            summaryFa = "افزودن ۱ منبع به کارتی که از قبل حداقل ۱ منبع دارد.",
        ),
        MarsCardSpec(
            id = "c150_anti_gravity_technology", number = 150,
            nameEn = "Anti-Gravity Technology", nameFa = "فناوری ضدجاذبه",
            cost = 14, category = B, tags = listOf(MarsTag.SCIENCE), corporateEra = true,
            requirement = MarsCardRequirement(requiredTags = mapOf(MarsTag.SCIENCE to 7)),
            passive = MarsPassiveEffect(discountAllCards = 2),
            vpFormula = vp(3),
            summaryEn = "Requires 7 Science tags. Effect: All cards you play cost 2 M€ less. 3 VP.",
            summaryFa = "نیاز به ۷ نشان علم. همه کارت‌های شما ۲ M€ ارزان‌ترند. ۳ امتیاز.",
        ),
        MarsCardSpec(
            id = "c151_investment_loan", number = 151,
            nameEn = "Investment Loan", nameFa = "وام سرمایه‌گذاری",
            cost = 3, category = R, tags = listOf(MarsTag.EARTH, MarsTag.EVENT), corporateEra = true,
            productionDelta = res(mc = -1), resourceDelta = res(mc = 10),
            summaryEn = "-1 M€ prod, immediately gain 10 M€.",
            summaryFa = "-۱ تولید M€ و دریافت فوری ۱۰ M€.",
        ),
        MarsCardSpec(
            id = "c152_insulation", number = 152,
            nameEn = "Insulation", nameFa = "عایق‌بندی حرارتی",
            cost = 2, category = G, tags = emptyList(),
            specialKey = "INSULATION_HEAT_TO_MC_PROD",
            summaryEn = "Convert up to all your Heat production into M€ production (converts half rounded up).",
            summaryFa = "تبدیل نیمی از تولید گرما به تولید M€.",
        ),
        MarsCardSpec(
            id = "c153_adaptation_technology", number = 153,
            nameEn = "Adaptation Technology", nameFa = "فناوری سازگاری",
            cost = 12, category = B, tags = listOf(MarsTag.SCIENCE),
            passive = MarsPassiveEffect(globalRequirementTolerance = 2),
            vpFormula = vp(1),
            summaryEn = "Effect: Your global parameter requirements are ±2 steps. 1 VP.",
            summaryFa = "اثر: شرط‌های جهانی شما ۲± گام انعطاف دارند. ۱ امتیاز.",
        ),
        MarsCardSpec(
            id = "c154_caretaker_contract", number = 154,
            nameEn = "Caretaker Contract", nameFa = "قرارداد نگهداری",
            cost = 3, category = B, tags = emptyList(),
            requirement = MarsCardRequirement(minTemp = 0),
            action = MarsCardActionSpec(
                id = "act_caretaker", labelEn = "Spend 8 Heat -> +1 TR",
                labelFa = "خرج ۸ گرما -> +۱ TR",
                heatCost = 8, gainTr = 1,
            ),
            summaryEn = "Requires 0°C. Action: Spend 8 Heat to raise your TR 1 step.",
            summaryFa = "نیاز به ۰ درجه. اقدام: با ۸ گرما، TR خود را +۱ کنید.",
        ),
        MarsCardSpec(
            id = "c155_designed_microorganisms", number = 155,
            nameEn = "Designed Microorganisms", nameFa = "ریزموجودات مهندسی‌شده",
            cost = 16, category = G, tags = listOf(MarsTag.SCIENCE, MarsTag.MICROBE),
            requirement = MarsCardRequirement(maxTemp = -14),
            productionDelta = res(pl = 2),
            summaryEn = "Max -14°C. +2 Plant production.",
            summaryFa = "حداکثر ۱۴- درجه. +۲ تولید گیاه.",
        ),
        MarsCardSpec(
            id = "c156_standard_technology", number = 156,
            nameEn = "Standard Technology", nameFa = "فناوری استاندارد",
            cost = 6, category = B, tags = listOf(MarsTag.SCIENCE), corporateEra = true,
            passive = MarsPassiveEffect(discountStandardProjects = 3),
            summaryEn = "Effect: Gain 3 M€ back whenever you use a Standard Project (except Sell Patents).",
            summaryFa = "اثر: پس از هر پروژه استاندارد (جز فروش اختراع) ۳ M€ برگردانید.",
        ),
        MarsCardSpec(
            id = "c157_nitrite_reducing_bacteria", number = 157,
            nameEn = "Nitrite Reducing Bacteria", nameFa = "باکتری کاهنده نیتریت",
            cost = 11, category = B, tags = listOf(MarsTag.MICROBE),
            cardResourceType = CardResourceType.MICROBE, initialCardResources = 3,
            action = MarsCardActionSpec(
                id = "act_nitrite", labelEn = "+1 Microbe (or spend 3 -> +1 TR)",
                labelFa = "+۱ میکروب (یا خرج ۳ میکروب -> +۱ TR)",
                specialKey = "MICROBE_OR_TR_3",
            ),
            summaryEn = "Starts with 3 Microbes. Action: Add 1 Microbe OR spend 3 Microbes for +1 TR.",
            summaryFa = "شروع با ۳ میکروب. اقدام: +۱ میکروب یا خرج ۳ میکروب برای +۱ TR.",
        ),
        MarsCardSpec(
            id = "c158_industrial_microbes", number = 158,
            nameEn = "Industrial Microbes", nameFa = "میکروب‌های صنعتی",
            cost = 12, category = G, tags = listOf(MarsTag.MICROBE, MarsTag.BUILDING),
            productionDelta = res(en = 1, st = 1),
            summaryEn = "+1 Energy prod and +1 Steel prod.",
            summaryFa = "+۱ تولید انرژی و +۱ تولید فولاد.",
        ),
        MarsCardSpec(
            id = "c159_lichen", number = 159,
            nameEn = "Lichen", nameFa = "گلسنگ",
            cost = 7, category = G, tags = listOf(MarsTag.PLANT),
            requirement = MarsCardRequirement(minTemp = -24),
            productionDelta = res(pl = 1),
            summaryEn = "Requires -24°C. +1 Plant production.",
            summaryFa = "نیاز به ۲۴- درجه. +۱ تولید گیاه.",
        ),
        MarsCardSpec(
            id = "c160_power_supply_consortium", number = 160,
            nameEn = "Power Supply Consortium", nameFa = "کنسرسیوم تامین نیرو",
            cost = 5, category = G, tags = listOf(MarsTag.POWER), corporateEra = true,
            requirement = MarsCardRequirement(requiredTags = mapOf(MarsTag.POWER to 2)),
            productionDelta = res(en = 1),
            decreaseOpponentProduction = MarsResourceType.ENERGY to 1,
            summaryEn = "Requires 2 Power tags. -1 any Energy prod, +1 your Energy prod.",
            summaryFa = "نیاز به ۲ نشان نیرو. -۱ تولید انرژی حریف، +۱ تولید انرژی شما.",
        ),
        MarsCardSpec(
            id = "c161_convoy_from_europa", number = 161,
            nameEn = "Convoy From Europa", nameFa = "کاروان از اروپا",
            cost = 15, category = R, tags = listOf(MarsTag.SPACE, MarsTag.EVENT),
            oceanCount = 1, drawCards = 1,
            summaryEn = "Place 1 Ocean tile and draw 1 card.",
            summaryFa = "ساخت ۱ اقیانوس و کشیدن ۱ کارت.",
        ),
        MarsCardSpec(
            id = "c162_imported_ghg", number = 162,
            nameEn = "Imported GHG", nameFa = "گاز گلخانه‌ای وارداتی",
            cost = 7, category = R, tags = listOf(MarsTag.EARTH, MarsTag.SPACE, MarsTag.EVENT),
            productionDelta = res(ht = 1), resourceDelta = res(ht = 3),
            summaryEn = "+1 Heat prod and gain 3 Heat.",
            summaryFa = "+۱ تولید گرما و +۳ گرما.",
        ),
        MarsCardSpec(
            id = "c163_imported_nitrogen", number = 163,
            nameEn = "Imported Nitrogen", nameFa = "نیتروژن وارداتی",
            cost = 23, category = R, tags = listOf(MarsTag.EARTH, MarsTag.SPACE, MarsTag.EVENT),
            trDelta = 1, resourceDelta = res(pl = 4),
            addResourcesToAnyCardType = CardResourceType.MICROBE, addResourcesToAnyCardCount = 3,
            specialKey = "IMPORTED_NITROGEN_ANIMALS",
            summaryEn = "+1 TR, +4 Plants, +3 Microbes to a card, +2 Animals to a card.",
            summaryFa = "+۱ TR، +۴ گیاه، +۳ میکروب و +۲ حیوان به کارت‌هایتان.",
        ),
        MarsCardSpec(
            id = "c164_micro_mills", number = 164,
            nameEn = "Micro-Mills", nameFa = "آسیاب‌های میکرو",
            cost = 3, category = G, tags = emptyList(),
            productionDelta = res(ht = 1),
            summaryEn = "+1 Heat production.",
            summaryFa = "+۱ تولید گرما.",
        ),
        MarsCardSpec(
            id = "c165_magnetic_field_generators", number = 165,
            nameEn = "Magnetic Field Generators", nameFa = "ژنراتور میدان مغناطیسی",
            cost = 20, category = G, tags = listOf(MarsTag.BUILDING),
            productionDelta = res(en = -4, pl = 2), trDelta = 3,
            summaryEn = "-4 Energy prod, +2 Plant prod, +3 TR.",
            summaryFa = "-۴ تولید انرژی، +۲ تولید گیاه و +۳ TR.",
        ),
        MarsCardSpec(
            id = "c166_shuttles", number = 166,
            nameEn = "Shuttles", nameFa = "شاتل‌های فضایی",
            cost = 10, category = B, tags = listOf(MarsTag.SPACE),
            requirement = MarsCardRequirement(minOxygen = 5),
            productionDelta = res(en = -1, mc = 2),
            passive = MarsPassiveEffect(discountTag = MarsTag.SPACE, discountTagAmount = 2),
            vpFormula = vp(1),
            summaryEn = "Requires 5% O₂. -1 Energy prod, +2 M€ prod. Space cards cost 2 M€ less. 1 VP.",
            summaryFa = "نیاز به ۵٪ اکسیژن. -۱ تولید انرژی، +۲ تولید M€، تخفیف ۲ M€ روی کارت فضایی. ۱ امتیاز.",
        ),
        MarsCardSpec(
            id = "c167_import_of_advanced_ghg", number = 167,
            nameEn = "Import Of Advanced GHG", nameFa = "واردات گاز گلخانه‌ای پیشرفته",
            cost = 9, category = R, tags = listOf(MarsTag.EARTH, MarsTag.SPACE, MarsTag.EVENT),
            productionDelta = res(ht = 2),
            summaryEn = "+2 Heat production.",
            summaryFa = "+۲ تولید گرما.",
        ),
        MarsCardSpec(
            id = "c168_windmills", number = 168,
            nameEn = "Windmills", nameFa = "توربین‌های بادی",
            cost = 6, category = G, tags = listOf(MarsTag.POWER, MarsTag.BUILDING),
            requirement = MarsCardRequirement(minOxygen = 7),
            productionDelta = res(en = 1), vpFormula = vp(1),
            summaryEn = "Requires 7% O₂. +1 Energy prod. 1 VP.",
            summaryFa = "نیاز به ۷٪ اکسیژن. +۱ تولید انرژی. ۱ امتیاز.",
        ),
        MarsCardSpec(
            id = "c169_tundra_farming", number = 169,
            nameEn = "Tundra Farming", nameFa = "کشاورزی توندرا",
            cost = 16, category = G, tags = listOf(MarsTag.PLANT),
            requirement = MarsCardRequirement(minTemp = -6),
            productionDelta = res(mc = 2, pl = 1), resourceDelta = res(pl = 1),
            vpFormula = vp(2),
            summaryEn = "Requires -6°C. +2 M€ prod, +1 Plant prod, +1 Plant. 2 VP.",
            summaryFa = "نیاز به ۶- درجه. +۲ تولید M€، +۱ تولید گیاه، +۱ گیاه. ۲ امتیاز.",
        ),
        MarsCardSpec(
            id = "c170_aerobraked_ammonia_asteroid", number = 170,
            nameEn = "Aerobraked Ammonia Asteroid", nameFa = "سیارک آمونیاکی ترمزدار",
            cost = 26, category = R, tags = listOf(MarsTag.SPACE, MarsTag.EVENT),
            productionDelta = res(ht = 3, pl = 1),
            addResourcesToAnyCardType = CardResourceType.MICROBE, addResourcesToAnyCardCount = 2,
            summaryEn = "+3 Heat prod, +1 Plant prod, add 2 Microbes to another card.",
            summaryFa = "+۳ تولید گرما، +۱ تولید گیاه و +۲ میکروب به یک کارت.",
        ),
        MarsCardSpec(
            id = "c171_magnetic_field_dome", number = 171,
            nameEn = "Magnetic Field Dome", nameFa = "گنبد میدان مغناطیسی",
            cost = 5, category = G, tags = listOf(MarsTag.BUILDING),
            productionDelta = res(en = -2, pl = 1), trDelta = 1,
            summaryEn = "-2 Energy prod, +1 Plant prod, +1 TR.",
            summaryFa = "-۲ تولید انرژی، +۱ تولید گیاه و +۱ TR.",
        ),
        MarsCardSpec(
            id = "c172_pets", number = 172,
            nameEn = "Pets", nameFa = "حیوانات خانگی",
            cost = 10, category = B, tags = listOf(MarsTag.EARTH, MarsTag.ANIMAL), corporateEra = true,
            cardResourceType = CardResourceType.ANIMAL, initialCardResources = 1,
            passive = MarsPassiveEffect(anyCityGainAnimal = true),
            vpFormula = MarsVpFormula.PerCardResource(2, 1),
            summaryEn = "+1 Animal here. Effect: Add 1 Animal here whenever ANY City is placed. Animals cannot be removed. 1 VP/2.",
            summaryFa = "+۱ حیوان. با ساخت هر شهر +۱ حیوان اینجا. غیرقابل حذف. هر ۲ حیوان ۱ امتیاز.",
        ),
        MarsCardSpec(
            id = "c173_protected_habitats", number = 173,
            nameEn = "Protected Habitats", nameFa = "زیستگاه‌های محافظت‌شده",
            cost = 5, category = B, tags = emptyList(), corporateEra = true,
            passive = MarsPassiveEffect(protectPlantsAndMicrobesAndAnimals = true),
            summaryEn = "Effect: Opponents may NOT remove your Plants, Animals, or Microbes.",
            summaryFa = "اثر: حریفان نمی‌توانند گیاهان، حیوانات یا میکروب‌های شما را حذف کنند.",
        ),
        MarsCardSpec(
            id = "c174_protected_valley", number = 174,
            nameEn = "Protected Valley", nameFa = "دره محافظت‌شده",
            cost = 23, category = G, tags = listOf(MarsTag.PLANT, MarsTag.BUILDING),
            productionDelta = res(mc = 2), placeTile = MarsTileType.GREENERY,
            specialKey = "GREENERY_ON_OCEAN",
            summaryEn = "+2 M€ prod. Place a Greenery tile on an Ocean-reserved space (+1% O₂).",
            summaryFa = "+۲ تولید M€ و ساخت فضای سبز روی یک خانه اقیانوسی (+۱٪ اکسیژن).",
        ),
        MarsCardSpec(
            id = "c175_satellites", number = 175,
            nameEn = "Satellites", nameFa = "ماهواره‌ها",
            cost = 10, category = G, tags = listOf(MarsTag.SPACE), corporateEra = true,
            gainMcProdPerTag = MarsTag.SPACE to 1,
            summaryEn = "+1 M€ prod for each Space tag you have (including this).",
            summaryFa = "+۱ تولید M€ به ازای هر نشان فضایی شما.",
        ),
        MarsCardSpec(
            id = "c176_noctis_farming", number = 176,
            nameEn = "Noctis Farming", nameFa = "کشاورزی نوکتیس",
            cost = 10, category = G, tags = listOf(MarsTag.PLANT, MarsTag.BUILDING),
            requirement = MarsCardRequirement(minTemp = -20),
            productionDelta = res(mc = 1), resourceDelta = res(pl = 2),
            vpFormula = vp(1),
            summaryEn = "Requires -20°C. +1 M€ prod and gain 2 Plants. 1 VP.",
            summaryFa = "نیاز به ۲۰- درجه. +۱ تولید M€ و +۲ گیاه. ۱ امتیاز.",
        ),
        MarsCardSpec(
            id = "c177_water_splitting_plant", number = 177,
            nameEn = "Water Splitting Plant", nameFa = "کارخانه تجزیه آب",
            cost = 12, category = B, tags = listOf(MarsTag.BUILDING),
            requirement = MarsCardRequirement(minOceans = 2),
            action = MarsCardActionSpec(
                id = "act_water_split", labelEn = "Spend 3 Energy -> +1% O₂",
                labelFa = "خرج ۳ انرژی -> +۱٪ اکسیژن",
                energyCost = 3, raiseOxygen = 1,
            ),
            summaryEn = "Requires 2 Oceans. Action: Spend 3 Energy to raise Oxygen 1%.",
            summaryFa = "نیاز به ۲ اقیانوس. اقدام: با ۳ انرژی، +۱٪ اکسیژن بگیرید.",
        ),
        MarsCardSpec(
            id = "c178_heat_trappers", number = 178,
            nameEn = "Heat Trappers", nameFa = "تله‌های حرارتی",
            cost = 6, category = G, tags = listOf(MarsTag.POWER, MarsTag.BUILDING), corporateEra = true,
            productionDelta = res(en = 1),
            decreaseOpponentProduction = MarsResourceType.HEAT to 2,
            vpFormula = vp(-1),
            summaryEn = "-2 any Heat prod, +1 your Energy prod. -1 VP.",
            summaryFa = "-۲ تولید گرمای حریف، +۱ تولید انرژی شما. ۱- امتیاز.",
        ),
        MarsCardSpec(
            id = "c179_soil_factory", number = 179,
            nameEn = "Soil Factory", nameFa = "کارخانه خاک",
            cost = 9, category = G, tags = listOf(MarsTag.BUILDING),
            productionDelta = res(en = -1, pl = 1), vpFormula = vp(1),
            summaryEn = "-1 Energy prod, +1 Plant prod. 1 VP.",
            summaryFa = "-۱ تولید انرژی، +۱ تولید گیاه. ۱ امتیاز.",
        ),
        MarsCardSpec(
            id = "c180_fuel_factory", number = 180,
            nameEn = "Fuel Factory", nameFa = "کارخانه سوخت",
            cost = 6, category = G, tags = listOf(MarsTag.BUILDING), corporateEra = true,
            productionDelta = res(en = -1, ti = 1, mc = 1),
            summaryEn = "-1 Energy prod, +1 Titanium prod, +1 M€ prod.",
            summaryFa = "-۱ تولید انرژی، +۱ تولید تیتانیوم، +۱ تولید M€.",
        ),
        MarsCardSpec(
            id = "c181_ice_cap_melting", number = 181,
            nameEn = "Ice Cap Melting", nameFa = "ذوب کلاهک قطبی",
            cost = 5, category = R, tags = listOf(MarsTag.EVENT),
            requirement = MarsCardRequirement(minTemp = 2),
            oceanCount = 1,
            summaryEn = "Requires +2°C. Place 1 Ocean tile.",
            summaryFa = "نیاز به ۲+ درجه. ساخت ۱ اقیانوس.",
        ),
        MarsCardSpec(
            id = "c182_corporate_stronghold", number = 182,
            nameEn = "Corporate Stronghold", nameFa = "دژ شرکتی",
            cost = 11, category = G, tags = listOf(MarsTag.CITY, MarsTag.BUILDING), corporateEra = true,
            productionDelta = res(en = -1, mc = 3),
            placeTile = MarsTileType.CITY, vpFormula = vp(-2),
            summaryEn = "-1 Energy prod, +3 M€ prod, place City. -2 VP.",
            summaryFa = "-۱ تولید انرژی، +۳ تولید M€، ساخت شهر. ۲- امتیاز.",
        ),
        MarsCardSpec(
            id = "c183_biomass_combustors", number = 183,
            nameEn = "Biomass Combustors", nameFa = "کوره‌های زیست‌توده",
            cost = 4, category = G, tags = listOf(MarsTag.POWER, MarsTag.BUILDING), corporateEra = true,
            requirement = MarsCardRequirement(minOxygen = 6),
            productionDelta = res(en = 2),
            decreaseOpponentProduction = MarsResourceType.PLANTS to 1,
            vpFormula = vp(-1),
            summaryEn = "Requires 6% O₂. -1 any Plant prod, +2 Energy prod. -1 VP.",
            summaryFa = "نیاز به ۶٪ اکسیژن. -۱ تولید گیاه حریف، +۲ تولید انرژی. ۱- امتیاز.",
        ),
        MarsCardSpec(
            id = "c184_livestock", number = 184,
            nameEn = "Livestock", nameFa = "دامداری",
            cost = 13, category = B, tags = listOf(MarsTag.ANIMAL),
            requirement = MarsCardRequirement(minOxygen = 9),
            productionDelta = res(pl = -1, mc = 2),
            cardResourceType = CardResourceType.ANIMAL,
            action = MarsCardActionSpec(
                id = "act_livestock", labelEn = "Add 1 Animal to Livestock (1 VP)",
                labelFa = "افزودن ۱ حیوان (۱ امتیاز)", addSelfCardResources = 1,
            ),
            vpFormula = MarsVpFormula.PerCardResource(1, 1),
            summaryEn = "Requires 9% O₂. -1 Plant prod, +2 M€ prod. Action: Add 1 Animal here. 1 VP/Animal.",
            summaryFa = "نیاز به ۹٪ اکسیژن. -۱ تولید گیاه، +۲ تولید M€. اقدام: +۱ حیوان (۱ امتیاز).",
        ),
        MarsCardSpec(
            id = "c185_olympus_conference", number = 185,
            nameEn = "Olympus Conference", nameFa = "کنفرانس المپوس",
            cost = 10, category = B, tags = listOf(MarsTag.SCIENCE, MarsTag.EARTH, MarsTag.BUILDING), corporateEra = true,
            cardResourceType = CardResourceType.SCIENCE,
            passive = MarsPassiveEffect(scienceTagDrawOrEffect = "OLYMPUS_CONFERENCE"),
            vpFormula = vp(1),
            summaryEn = "Effect: On Science tag (incl. this), add 1 Science here OR remove 1 to draw a card. 1 VP.",
            summaryFa = "اثر: با هر نشان علم، ۱ علم اضافه کنید یا با حذف ۱ علم کارت بکشید. ۱ امتیاز.",
        ),
        MarsCardSpec(
            id = "c186_rad_suits", number = 186,
            nameEn = "Rad-Suits", nameFa = "لباس‌های ضدتشعشع",
            cost = 6, category = G, tags = emptyList(), corporateEra = true,
            requirement = MarsCardRequirement(requiresAnyCityOnMars = true),
            productionDelta = res(mc = 1), vpFormula = vp(1),
            specialKey = "REQUIRES_2_CITIES",
            summaryEn = "Requires 2 Cities in play. +1 M€ prod. 1 VP.",
            summaryFa = "نیاز به ۲ شهر در بازی. +۱ تولید M€. ۱ امتیاز.",
        ),
        MarsCardSpec(
            id = "c187_aquifer_pumping", number = 187,
            nameEn = "Aquifer Pumping", nameFa = "پمپاژ سفره آب",
            cost = 18, category = B, tags = listOf(MarsTag.BUILDING),
            action = MarsCardActionSpec(
                id = "act_aquifer_pump", labelEn = "Pay 8 M€ (Steel usable) -> Place Ocean",
                labelFa = "پرداخت ۸ M€ (قابل پرداخت با فولاد) -> ۱ اقیانوس",
                mcCost = 8, specialKey = "PLACE_OCEAN_STEEL",
            ),
            summaryEn = "Action: Pay 8 M€ (Steel usable) to place 1 Ocean tile.",
            summaryFa = "اقدام: با ۸ M€ (یا فولاد) یک اقیانوس بسازید.",
        ),
        MarsCardSpec(
            id = "c188_flooding", number = 188,
            nameEn = "Flooding", nameFa = "سیلاب",
            cost = 7, category = R, tags = listOf(MarsTag.EVENT),
            oceanCount = 1, removeOpponentResource = MarsResourceType.MC to 4,
            vpFormula = vp(-1),
            summaryEn = "Place 1 Ocean; if next to opponent tile, remove up to 4 M€ from them. -1 VP.",
            summaryFa = "ساخت ۱ اقیانوس و کسر حداکثر ۴ M€ از حریف. ۱- امتیاز.",
        ),
        MarsCardSpec(
            id = "c189_energy_saving", number = 189,
            nameEn = "Energy Saving", nameFa = "صرفه‌جویی انرژی",
            cost = 15, category = G, tags = listOf(MarsTag.POWER),
            specialKey = "ENERGY_PROD_PER_CITY",
            summaryEn = "+1 Energy production for each City tile in play.",
            summaryFa = "+۱ تولید انرژی به ازای هر شهر در بازی.",
        ),
        MarsCardSpec(
            id = "c190_local_heat_trapping", number = 190,
            nameEn = "Local Heat Trapping", nameFa = "به‌دام‌اندازی گرمای محلی",
            cost = 1, category = R, tags = listOf(MarsTag.EVENT),
            resourceDelta = res(ht = -5, pl = 4), specialKey = "REQUIRES_5_HEAT",
            summaryEn = "Spend 5 Heat to gain 4 Plants (or add 2 Animals to a card).",
            summaryFa = "خرج ۵ گرما و دریافت ۴ گیاه.",
        ),
        MarsCardSpec(
            id = "c191_permafrost_extraction", number = 191,
            nameEn = "Permafrost Extraction", nameFa = "استخراج خاک منجمد",
            cost = 8, category = R, tags = listOf(MarsTag.EVENT),
            requirement = MarsCardRequirement(minTemp = -8),
            oceanCount = 1,
            summaryEn = "Requires -8°C. Place 1 Ocean tile.",
            summaryFa = "نیاز به ۸- درجه. ساخت ۱ اقیانوس.",
        ),
        MarsCardSpec(
            id = "c192_invention_contest", number = 192,
            nameEn = "Invention Contest", nameFa = "مسابقه اختراعات",
            cost = 2, category = R, tags = listOf(MarsTag.SCIENCE, MarsTag.EVENT), corporateEra = true,
            drawCards = 1,
            summaryEn = "Look at top 3 cards, keep 1 (streamlined: draw 1 card).",
            summaryFa = "کشیدن ۱ کارت جدید به دست.",
        ),
        MarsCardSpec(
            id = "c193_plantation", number = 193,
            nameEn = "Plantation", nameFa = "مزرعه جنگلی",
            cost = 15, category = G, tags = listOf(MarsTag.PLANT),
            requirement = MarsCardRequirement(requiredTags = mapOf(MarsTag.SCIENCE to 2)),
            placeTile = MarsTileType.GREENERY,
            summaryEn = "Requires 2 Science tags. Place a Greenery tile (+1% O₂).",
            summaryFa = "نیاز به ۲ نشان علم. ساخت ۱ فضای سبز (+۱٪ اکسیژن).",
        ),
        MarsCardSpec(
            id = "c194_power_infrastructure", number = 194,
            nameEn = "Power Infrastructure", nameFa = "زیرساخت برق",
            cost = 4, category = B, tags = listOf(MarsTag.POWER, MarsTag.BUILDING), corporateEra = true,
            action = MarsCardActionSpec(
                id = "act_power_infra", labelEn = "Convert all Energy -> equal M€",
                labelFa = "تبدیل کل انرژی به همان مقدار M€",
                specialKey = "POWER_INFRASTRUCTURE",
            ),
            summaryEn = "Action: Spend any amount of Energy to gain that much M€.",
            summaryFa = "اقدام: تبدیل انرژی‌های موجود به همان مقدار M€.",
        ),
        MarsCardSpec(
            id = "c195_indentured_workers", number = 195,
            nameEn = "Indentured Workers", nameFa = "کارگران قراردادی",
            cost = 0, category = R, tags = listOf(MarsTag.EVENT), corporateEra = true,
            specialKey = "INDENTURED_WORKERS", vpFormula = vp(-1),
            summaryEn = "The next card you play this generation costs 8 M€ less. -1 VP.",
            summaryFa = "کارت بعدی شما در این نسل ۸ M€ ارزان‌تر است. ۱- امتیاز.",
        ),
        MarsCardSpec(
            id = "c196_lagrange_observatory", number = 196,
            nameEn = "Lagrange Observatory", nameFa = "رصدخانه لاگرانژ",
            cost = 9, category = G, tags = listOf(MarsTag.SCIENCE, MarsTag.SPACE), corporateEra = true,
            drawCards = 1, vpFormula = vp(1),
            summaryEn = "Draw 1 card. 1 VP.",
            summaryFa = "کشیدن ۱ کارت. ۱ امتیاز.",
        ),
        MarsCardSpec(
            id = "c197_terraforming_ganymede", number = 197,
            nameEn = "Terraforming Ganymede", nameFa = "زمینی‌سازی گانیمد",
            cost = 33, category = G, tags = listOf(MarsTag.JOVIAN, MarsTag.SPACE), corporateEra = true,
            specialKey = "TR_PER_JOVIAN", vpFormula = vp(2),
            summaryEn = "Raise your TR 1 step per Jovian tag you have (incl. this). 2 VP.",
            summaryFa = "افزایش TR به تعداد نشان‌های مشتری شما (شامل این کارت). ۲ امتیاز.",
        ),
        MarsCardSpec(
            id = "c198_immigration_shuttles", number = 198,
            nameEn = "Immigration Shuttles", nameFa = "شاتل‌های مهاجرت",
            cost = 31, category = G, tags = listOf(MarsTag.EARTH, MarsTag.SPACE),
            productionDelta = res(mc = 5),
            vpFormula = MarsVpFormula.PerCityOnMars(3, allPlayers = true),
            summaryEn = "+5 M€ production. 1 VP per 3 Cities in play.",
            summaryFa = "+۵ تولید M€. ۱ امتیاز به ازای هر ۳ شهر در بازی.",
        ),
        MarsCardSpec(
            id = "c199_restricted_area", number = 199,
            nameEn = "Restricted Area", nameFa = "منطقه ممنوعه",
            cost = 11, category = B, tags = listOf(MarsTag.SCIENCE), corporateEra = true,
            placeTile = MarsTileType.RESTRICTED_AREA,
            action = MarsCardActionSpec(
                id = "act_restricted_area", labelEn = "Pay 2 M€ -> Draw 1 card",
                labelFa = "پرداخت ۲ M€ -> کشیدن ۱ کارت",
                mcCost = 2, drawCards = 1,
            ),
            summaryEn = "Place Restricted Area tile. Action: Pay 2 M€ to draw 1 card.",
            summaryFa = "ساخت منطقه ممنوعه. اقدام: با ۲ M€ یک کارت بکشید.",
        ),
        MarsCardSpec(
            id = "c200_immigrant_city", number = 200,
            nameEn = "Immigrant City", nameFa = "شهر مهاجران",
            cost = 13, category = B, tags = listOf(MarsTag.CITY, MarsTag.BUILDING),
            productionDelta = res(en = -1, mc = -2),
            placeTile = MarsTileType.CITY,
            passive = MarsPassiveEffect(scienceTagDrawOrEffect = "IMMIGRANT_CITY"),
            summaryEn = "-1 Energy prod, -2 M€ prod, place City. Effect: +1 M€ prod whenever ANY City is placed.",
            summaryFa = "-۱ تولید انرژی، -۲ تولید M€، ساخت شهر. اثر: با ساخت هر شهر +۱ تولید M€.",
        ),
        MarsCardSpec(
            id = "c201_energy_tapping", number = 201,
            nameEn = "Energy Tapping", nameFa = "انشعاب انرژی",
            cost = 3, category = G, tags = listOf(MarsTag.POWER), corporateEra = true,
            productionDelta = res(en = 1),
            decreaseOpponentProduction = MarsResourceType.ENERGY to 1,
            vpFormula = vp(-1),
            summaryEn = "-1 any Energy prod, +1 your Energy prod. -1 VP.",
            summaryFa = "-۱ تولید انرژی حریف، +۱ تولید انرژی شما. ۱- امتیاز.",
        ),
        MarsCardSpec(
            id = "c202_underground_detonations", number = 202,
            nameEn = "Underground Detonations", nameFa = "انفجارهای زیرزمینی",
            cost = 6, category = B, tags = listOf(MarsTag.BUILDING),
            action = MarsCardActionSpec(
                id = "act_ug_det", labelEn = "Pay 10 M€ -> +2 Heat prod",
                labelFa = "پرداخت ۱۰ M€ -> +۲ تولید گرما",
                mcCost = 10, specialKey = "INC_HEAT_PROD_2",
            ),
            summaryEn = "Action: Pay 10 M€ to increase Heat production 2 steps.",
            summaryFa = "اقدام: با ۱۰ M€ تولید گرما را +۲ کنید.",
        ),
        MarsCardSpec(
            id = "c203_soletta", number = 203,
            nameEn = "Soletta", nameFa = "سولتا",
            cost = 35, category = G, tags = listOf(MarsTag.SPACE),
            productionDelta = res(ht = 7),
            summaryEn = "+7 Heat production.",
            summaryFa = "+۷ تولید گرما.",
        ),
        MarsCardSpec(
            id = "c204_technology_demonstration", number = 204,
            nameEn = "Technology Demonstration", nameFa = "نمایش فناوری",
            cost = 5, category = R, tags = listOf(MarsTag.SCIENCE, MarsTag.SPACE, MarsTag.EVENT), corporateEra = true,
            drawCards = 2,
            summaryEn = "Draw 2 cards.",
            summaryFa = "کشیدن ۲ کارت.",
        ),
        MarsCardSpec(
            id = "c205_rad_chem_factory", number = 205,
            nameEn = "Rad-Chem Factory", nameFa = "کارخانه رادیوشیمی",
            cost = 8, category = G, tags = listOf(MarsTag.BUILDING),
            productionDelta = res(en = -1), trDelta = 2,
            summaryEn = "-1 Energy prod, +2 TR.",
            summaryFa = "-۱ تولید انرژی و +۲ TR.",
        ),
        MarsCardSpec(
            id = "c206_special_design", number = 206,
            nameEn = "Special Design", nameFa = "طراحی ویژه",
            cost = 4, category = R, tags = listOf(MarsTag.SCIENCE, MarsTag.EVENT),
            specialKey = "SPECIAL_DESIGN",
            summaryEn = "The next card you play this generation has ±2 step global parameter tolerance.",
            summaryFa = "کارت بعدی شما در این نسل ۲± گام انعطاف شرط جهانی دارد.",
        ),
        MarsCardSpec(
            id = "c207_medical_lab", number = 207,
            nameEn = "Medical Lab", nameFa = "آزمایشگاه پزشکی",
            cost = 13, category = G, tags = listOf(MarsTag.SCIENCE, MarsTag.BUILDING), corporateEra = true,
            specialKey = "MC_PROD_PER_2_BUILDINGS", vpFormula = vp(1),
            summaryEn = "+1 M€ prod for every 2 Building tags you have (incl. this). 1 VP.",
            summaryFa = "+۱ تولید M€ به ازای هر ۲ نشان ساختمان شما. ۱ امتیاز.",
        ),
        MarsCardSpec(
            id = "c208_ai_central", number = 208,
            nameEn = "AI Central", nameFa = "هوش مصنوعی مرکزی",
            cost = 21, category = B, tags = listOf(MarsTag.SCIENCE, MarsTag.BUILDING), corporateEra = true,
            requirement = MarsCardRequirement(requiredTags = mapOf(MarsTag.SCIENCE to 3)),
            productionDelta = res(en = -1),
            action = MarsCardActionSpec(
                id = "act_ai_central", labelEn = "Draw 2 cards",
                labelFa = "کشیدن ۲ کارت", drawCards = 2,
            ),
            vpFormula = vp(1),
            summaryEn = "Requires 3 Science tags. -1 Energy prod. Action: Draw 2 cards. 1 VP.",
            summaryFa = "نیاز به ۳ نشان علم. -۱ تولید انرژی. اقدام: کشیدن ۲ کارت. ۱ امتیاز.",
        ),
    )
}

/**
 * Unified catalog of all 208 official Base + Corporate Era Terraforming Mars project cards.
 */
object MarsCardCatalog {

    val allCards: List<MarsCardSpec> =
        MarsProjectDeckPart1.cards + MarsProjectDeckPart2.cards + MarsProjectDeckPart3.cards

    val preludeCards: List<MarsCardSpec> = MarsPreludeDeck.preludeCards

    val preludeProjectCards: List<MarsCardSpec> = MarsPreludeDeck.preludeProjectCards

    val expansionProjectCards: List<MarsCardSpec> = MarsExpansionsDeck.expansionProjectCards

    val expansionPreludeCards: List<MarsCardSpec> = MarsExpansionsDeck.expansionPreludeCards

    val allCardsIncludingPrelude: List<MarsCardSpec> =
        allCards + preludeProjectCards + preludeCards

    val allCatalogCards: List<MarsCardSpec> =
        allCardsIncludingPrelude + expansionProjectCards + expansionPreludeCards

    val byId: Map<String, MarsCardSpec> = allCatalogCards.associateBy { it.id }

    fun get(id: String): MarsCardSpec? = byId[id]

    fun deckForRuleset(
        corporateEra: Boolean,
        preludeEnabled: Boolean = false,
        bonusExpansionsEnabled: Boolean = false,
    ): List<MarsCardSpec> {
        val base = if (corporateEra) allCards else allCards.filterNot { it.corporateEra }
        return buildList {
            addAll(base)
            if (preludeEnabled) addAll(preludeProjectCards)
            if (bonusExpansionsEnabled) addAll(expansionProjectCards)
        }
    }

    fun preludeDeckForRuleset(bonusExpansionsEnabled: Boolean = false): List<MarsCardSpec> =
        if (bonusExpansionsEnabled) preludeCards + expansionPreludeCards else preludeCards
}
