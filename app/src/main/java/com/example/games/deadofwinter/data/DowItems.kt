package com.example.games.deadofwinter.data

import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowSymbol
import kotlin.random.Random

/**
 * Item and search-deck catalog. Every physical copy receives a unique id so a deck can hold
 * several copies of the same printed card and the waste pile can track each one separately.
 */
object DowItems {

    private data class Template(
        val baseId: String,
        val nameEn: String,
        val nameFa: String,
        val set: DowSet,
        val kind: DowItemKind,
        val symbols: List<DowSymbol>,
        val playEffect: DowPlayEffect = DowPlayEffect.NONE,
        val effectValue: Int = 1,
        val textEn: String = "",
        val textFa: String = "",
        val equippable: Boolean = false,
        val attackBonus: Int = 0,
        val searchBonus: Int = 0,
        val influenceBonus: Int = 0,
        val module: DowModule? = null,
        val counts: Map<String, Int> = emptyMap(),
        val attackNoExposure: Boolean = false,
    )

    private val templates: List<Template> = listOf(
        Template(
            "canned_food", "Canned Food", "غذای کنسروی", DowSet.BASE, DowItemKind.FOOD,
            listOf(DowSymbol.FOOD), DowPlayEffect.ADD_FOOD, 2,
            "Add 2 food tokens to the colony supply.", "۲ واحد غذا به انبار کلنی اضافه کنید.",
            counts = mapOf("STARTER" to 3, "GROCERY" to 5, "SCHOOL" to 1, "HOSPITAL" to 1, "GRAVEYARD" to 1),
        ),
        Template(
            "trail_mix", "Trail Mix", "آجیل و خشکبار", DowSet.BASE, DowItemKind.FOOD,
            listOf(DowSymbol.FOOD), DowPlayEffect.ADD_FOOD, 1,
            "Add 1 food token to the colony supply.", "۱ واحد غذا به انبار کلنی اضافه کنید.",
            counts = mapOf("STARTER" to 2, "GROCERY" to 3, "SCHOOL" to 2, "RANDOM" to 2),
        ),
        Template(
            "water_jug", "Water Jug", "ظرف آب", DowSet.BASE, DowItemKind.FOOD,
            listOf(DowSymbol.FOOD), DowPlayEffect.ADD_FOOD, 2,
            "Add 2 food tokens to the colony supply.", "۲ واحد غذا به انبار کلنی اضافه کنید.",
            counts = mapOf("GROCERY" to 2, "RANDOM" to 2),
        ),
        Template(
            "fuel_can", "Can of Fuel", "ظرف سوخت", DowSet.BASE, DowItemKind.FUEL,
            listOf(DowSymbol.FUEL), DowPlayEffect.FUEL_MOVE, 1,
            "Play while moving: that survivor does not roll for exposure.", "هنگام حرکت بازی کنید: آن بازمانده تاس مواجهه نمی‌ریزد.",
            counts = mapOf("STARTER" to 3, "GAS" to 6, "SCHOOL" to 1, "LIBRARY" to 1, "GRAVEYARD" to 1),
        ),
        Template(
            "fuel_tanker", "Fuel Tanker Hose", "شیلنگ مخزن سوخت", DowSet.BASE, DowItemKind.FUEL,
            listOf(DowSymbol.FUEL), DowPlayEffect.ADD_FOOD, 0,
            "Add 3 fuel symbols to the crisis? Instead, this card is pure fuel for trade.", "این کارت برای معامله و بحران سوخت ارزش بالایی دارد.",
            counts = mapOf("GAS" to 2),
        ),
        Template(
            "medkit", "First Aid Kit", "جعبه کمک‌های اولیه", DowSet.BASE, DowItemKind.MEDICINE,
            listOf(DowSymbol.MEDICINE), DowPlayEffect.HEAL_WOUND, 1,
            "Remove 1 wound or frostbite token from one of your survivors.", "۱ نشانه زخم یا سرمازدگی را از یکی از بازمانده‌های خود بردارید.",
            counts = mapOf("STARTER" to 2, "HOSPITAL" to 5, "SCHOOL" to 1, "POLICE" to 1, "LIBRARY" to 1, "RAXXON" to 2, "GRAVEYARD" to 1),
        ),
        Template(
            "painkillers", "Painkillers", "مسکن", DowSet.BASE, DowItemKind.MEDICINE,
            listOf(DowSymbol.MEDICINE), DowPlayEffect.HEAL_WOUND, 1,
            "Remove 1 wound or frostbite token from one of your survivors.", "۱ نشانه زخم یا سرمازدگی را از یکی از بازمانده‌های خود بردارید.",
            counts = mapOf("HOSPITAL" to 4, "RANDOM" to 2),
        ),
        Template(
            "antidote", "Antidote", "پادزهر", DowSet.LONG_NIGHT, DowItemKind.MEDICINE,
            listOf(DowSymbol.MEDICINE), DowPlayEffect.REMOVE_DESPAIR, 1,
            "Remove 1 despair token from one of your survivors.", "۱ نشانه ناامیدی را از یکی از بازمانده‌های خود بردارید.",
            counts = mapOf("HOSPITAL" to 2, "RAXXON" to 1, "RANDOM" to 1),
        ),
        Template(
            "serum", "Raxxon Serum", "سرم راکسون", DowSet.LONG_NIGHT, DowItemKind.MEDICINE,
            listOf(DowSymbol.MEDICINE), DowPlayEffect.HEAL_WOUND, 2,
            "Remove up to 2 wound or frostbite tokens from one of your survivors.", "تا ۲ نشانه زخم یا سرمازدگی را از یکی از بازمانده‌های خود بردارید.",
            module = DowModule.RAXXON,
            counts = mapOf("RAXXON" to 3),
        ),
        Template(
            "knife", "Hunting Knife", "چاقوی شکار", DowSet.BASE, DowItemKind.WEAPON,
            listOf(DowSymbol.WEAPON), equippable = true, attackBonus = 1,
            textEn = "Equip: +1 to attack action-die results.", textFa = "تجهیز: +۱ به نتیجه تاس حمله.",
            counts = mapOf("STARTER" to 3, "POLICE" to 2, "BANDIT" to 2, "GRAVEYARD" to 1, "RANDOM" to 1),
        ),
        Template(
            "baseball_bat", "Baseball Bat", "چوب بیسبال", DowSet.BASE, DowItemKind.WEAPON,
            listOf(DowSymbol.WEAPON), equippable = true, attackBonus = 0,
            textEn = "Equip: When this survivor attacks a zombie, do not roll the exposure die.",
            textFa = "تجهیز: وقتی این بازمانده به زامبی حمله می‌کند، تاس خطر (مواجهه) ریخته نمی‌شود.",
            counts = mapOf("STARTER" to 1, "GAS" to 1, "POLICE" to 1, "SCHOOL" to 1),
            attackNoExposure = true,
        ),
        Template(
            "pistol", "Pistol", "تپانچه", DowSet.BASE, DowItemKind.WEAPON,
            listOf(DowSymbol.WEAPON, DowSymbol.BULLET), equippable = true, attackBonus = 2,
            textEn = "Equip: +2 to attack action-die results.", textFa = "تجهیز: +۲ به نتیجه تاس حمله.",
            counts = mapOf("POLICE" to 3, "BANDIT" to 1, "RANDOM" to 1),
        ),
        Template(
            "rifle", "Hunting Rifle", "تفنگ شکاری", DowSet.BASE, DowItemKind.WEAPON,
            listOf(DowSymbol.WEAPON, DowSymbol.BULLET), equippable = true, attackBonus = 2,
            textEn = "Equip: +2 to attack action-die results.", textFa = "تجهیز: +۲ به نتیجه تاس حمله.",
            counts = mapOf("POLICE" to 2, "RANDOM" to 1),
        ),
        Template(
            "fire_axe", "Fire Axe", "تبر آتش‌نشانی", DowSet.BASE, DowItemKind.WEAPON,
            listOf(DowSymbol.WEAPON, DowSymbol.TOOL), equippable = true, attackBonus = 2,
            textEn = "Equip: +2 to attack action-die results.", textFa = "تجهیز: +۲ به نتیجه تاس حمله.",
            counts = mapOf("GAS" to 1, "GRAVEYARD" to 1, "RANDOM" to 1),
        ),
        Template(
            "crowbar", "Crowbar", "دیلم", DowSet.BASE, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL), equippable = true, searchBonus = 1,
            textEn = "Equip: +1 to search action-die results.", textFa = "تجهیز: +۱ به نتیجه تاس جست‌وجو.",
            counts = mapOf("STARTER" to 1, "SCHOOL" to 2, "GAS" to 1, "POLICE" to 1, "RANDOM" to 1),
        ),
        Template(
            "flashlight", "Flashlight", "چراغ‌قوه", DowSet.BASE, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL), equippable = true, searchBonus = 1,
            textEn = "Equip: +1 to search action-die results.", textFa = "تجهیز: +۱ به نتیجه تاس جست‌وجو.",
            counts = mapOf("STARTER" to 1, "SCHOOL" to 2, "POLICE" to 2, "LIBRARY" to 1, "GRAVEYARD" to 1),
        ),
        Template(
            "toolbox", "Toolbox", "جعبه‌ابزار", DowSet.BASE, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL), DowPlayEffect.ADD_BARRICADE, 1,
            "Place 1 barricade at your location.", "۱ سنگر در مکان خود بگذارید.",
            counts = mapOf("SCHOOL" to 2, "GAS" to 2, "GRAVEYARD" to 1),
        ),
        Template(
            "wrench", "Pipe Wrench", "آچار لوله‌کش", DowSet.BASE, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL, DowSymbol.WEAPON), equippable = true, influenceBonus = 1,
            textEn = "Equip: +1 influence while votes are counted.", textFa = "تجهیز: هنگام شمارش رأی‌ها +۱ نفوذ.",
            counts = mapOf("GAS" to 1, "SCHOOL" to 1, "RANDOM" to 1),
        ),
        Template(
            "rope", "Rope", "طناب", DowSet.BASE, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL), DowPlayEffect.ADD_BARRICADE, 1,
            "Place 1 barricade at your location.", "۱ سنگر در مکان خود بگذارید.",
            counts = mapOf("SCHOOL" to 2, "LIBRARY" to 1, "RANDOM" to 1),
        ),
        Template(
            "library_book", "Survival Manual", "راهنمای بقا", DowSet.BASE, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL), equippable = true, searchBonus = 1,
            textEn = "Equip: +1 to search action-die results.", textFa = "تجهیز: +۱ به نتیجه تاس جست‌وجو.",
            counts = mapOf("LIBRARY" to 5, "SCHOOL" to 1),
        ),
        Template(
            "city_map", "City Map", "نقشه شهر", DowSet.BASE, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL), equippable = true, searchBonus = 2,
            textEn = "Equip: +2 to search action-die results.", textFa = "تجهیز: +۲ به نتیجه تاس جست‌وجو.",
            counts = mapOf("LIBRARY" to 3),
        ),
        Template(
            "radio", "Shortwave Radio", "بی‌سیم موج کوتاه", DowSet.BASE, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL), DowPlayEffect.GAIN_MORALE, 1,
            "Raise colony morale by 1. A voice on the other end proves you are not alone.",
            "روحیه کلنی را ۱ افزایش دهید. صدایی از آن سوی خط ثابت می‌کند تنها نیستید.",
            counts = mapOf("LIBRARY" to 1, "POLICE" to 1, "RANDOM" to 1),
        ),
        Template(
            "trap", "Improvised Trap", "تله دست‌ساز", DowSet.BASE, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL, DowSymbol.WEAPON), DowPlayEffect.KILL_ZOMBIE, 1,
            "Kill 1 zombie at your location without rolling exposure.", "۱ زامبی را در مکان خود بدون تاس مواجهه بکشید.",
            counts = mapOf("SCHOOL" to 1, "GAS" to 1, "RANDOM" to 1),
        ),
        Template(
            "molotov", "Molotov Cocktail", "کوکتل مولوتوف", DowSet.BASE, DowItemKind.WEAPON,
            listOf(DowSymbol.WEAPON, DowSymbol.FUEL), DowPlayEffect.KILL_ZOMBIE, 2,
            "Kill up to 2 zombies at your location. Add 1 noise there.", "تا ۲ زامبی را در مکان خود بکشید. ۱ سر و صدا اضافه کنید.",
            counts = mapOf("GAS" to 1, "RANDOM" to 1),
        ),
        Template(
            "ammo_box", "Box of Ammunition", "جعبه فشنگ", DowSet.BASE, DowItemKind.BULLET,
            listOf(DowSymbol.BULLET, DowSymbol.WEAPON), DowPlayEffect.NONE, 0,
            "Counts as a weapon/bullet symbol for crises. Keep it for a trade or a vote.",
            "برای بحران نماد سلاح/گلوله دارد. آن را برای معامله یا رأی نگه دارید.",
            counts = mapOf("POLICE" to 4, "BANDIT" to 2, "RANDOM" to 2),
        ),
        Template(
            "junk_cans", "Bag of Cans", "کیسه قوطی‌ها", DowSet.BASE, DowItemKind.JUNK,
            listOf(DowSymbol.JUNK), DowPlayEffect.NONE, 0,
            "Junk. Playing it only fills the waste pile.", "آشغال. بازی کردنش فقط زباله‌دان را پر می‌کند.",
            counts = mapOf("STARTER" to 2, "GROCERY" to 2, "SCHOOL" to 2, "GAS" to 2, "POLICE" to 1, "HOSPITAL" to 1, "LIBRARY" to 1, "GRAVEYARD" to 3, "RANDOM" to 1),
        ),
        Template(
            "scrap", "Scrap Metal", "آهن‌پاره", DowSet.BASE, DowItemKind.JUNK,
            listOf(DowSymbol.JUNK, DowSymbol.TOOL), DowPlayEffect.NONE, 0,
            "Junk with a tool symbol. Useful only in a crisis or a trade.",
            "آشغال با نماد ابزار. فقط در بحران یا معامله به کار می‌آید.",
            counts = mapOf("STARTER" to 1, "GAS" to 1, "SCHOOL" to 1, "GRAVEYARD" to 2, "RANDOM" to 1),
        ),
        Template(
            "empty_can", "Empty Can", "قوطی خالی", DowSet.BASE, DowItemKind.JUNK,
            listOf(DowSymbol.JUNK), DowPlayEffect.NONE, 0,
            "Junk. Nothing more.", "آشغال. همین.",
            counts = mapOf("GROCERY" to 1, "SCHOOL" to 1, "GRAVEYARD" to 1),
        ),
        Template(
            "refugee", "Desperate Refugee", "پناهجوی درمانده", DowSet.BASE, DowItemKind.SURVIVOR,
            listOf(DowSymbol.SURVIVOR), DowPlayEffect.ADD_SURVIVOR, 1,
            "Add a new survivor from the survivor deck to the colony.", "یک بازمانده جدید از دسته بازماندگان به کلنی اضافه کنید.",
            counts = mapOf("STARTER" to 1, "SCHOOL" to 1, "HOSPITAL" to 1, "RANDOM" to 1),
        ),
        Template(
            "orphan", "Orphan", "یتیم", DowSet.BASE, DowItemKind.SURVIVOR,
            listOf(DowSymbol.SURVIVOR), DowPlayEffect.ADD_HELPLESS, 1,
            "Add 1 helpless survivor token to the colony.", "۱ نشانه بازمانده درمانده به کلنی اضافه کنید.",
            counts = mapOf("GROCERY" to 1, "SCHOOL" to 1, "RANDOM" to 1),
        ),
        Template(
            "raxxon_pill", "Raxxon Experimental Pill", "قرص آزمایشی راکسون", DowSet.LONG_NIGHT, DowItemKind.EXPERIMENT,
            listOf(DowSymbol.MEDICINE), DowPlayEffect.DRAW_ITEM, 1,
            "Draw 1 Raxxon item. Then roll exposure: a bite is a bad reaction.",
            "۱ کالای راکسون بکشید. سپس تاس مواجهه بریزید: گاز گرفتن یعنی واکنش بد.",
            module = DowModule.RAXXON,
            counts = mapOf("RAXXON" to 5),
        ),
        Template(
            "raxxon_log", "Raxxon Audio Log", "گزارش صوتی راکسون", DowSet.LONG_NIGHT, DowItemKind.EXPERIMENT,
            listOf(DowSymbol.TOOL), DowPlayEffect.DRAW_ITEM, 1,
            "Listen to a log: draw 1 item from Raxxon.", "به یک گزارش گوش دهید: ۱ کالا از راکسون بکشید.",
            module = DowModule.RAXXON,
            counts = mapOf("RAXXON" to 2),
        ),
        Template(
            "bandit_loot", "Bandit Loot", "غنیمت راهزنان", DowSet.WARRING_COLONIES, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL, DowSymbol.FOOD), DowPlayEffect.ADD_FOOD, 2,
            "Add 2 food. The bandits will want it back.", "۲ غذا اضافه کنید. راهزنان آن را پس می‌خواهند.",
            counts = mapOf("BANDIT" to 3, "RANDOM" to 1),
        ),
        Template(
            "war_bullets", "Box of Bullets", "جعبه گلوله", DowSet.WARRING_COLONIES, DowItemKind.BULLET,
            listOf(DowSymbol.BULLET), DowPlayEffect.NONE, 0,
            "Spend in colony combat (Warring Colonies content).", "در نبرد کلنی‌ها خرج کنید (محتوای مستعمره‌های متخاصم).",
            counts = mapOf("POLICE" to 2, "BANDIT" to 2, "RANDOM" to 2),
        ),
        Template(
            "lone_wolf_cache", "Lone Wolf Cache", "ذخیره گرگ تنها", DowSet.WARRING_COLONIES, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL, DowSymbol.FOOD), DowPlayEffect.ADD_FOOD, 2,
            "A private stash. Add 2 food.", "ذخیره‌ای خصوصی. ۲ غذا اضافه کنید.",
            counts = mapOf("LONE_WOLF" to 4, "RANDOM" to 1),
        ),
        // Specialized Colony Scavenger Cache gear cards
        Template(
            "scav_reinforced_crowbar", "Reinforced Crowbar", "دیلم تقویت‌شده", DowSet.BASE, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL, DowSymbol.WEAPON), equippable = true, attackBonus = 1, searchBonus = 1,
            textEn = "Equip: +1 Attack and +1 Search on action-die rolls.",
            textFa = "تجهیز: +۱ حمله و +۱ جستجو روی تاس عمل.",
            counts = mapOf("SCAVENGER" to 2),
        ),
        Template(
            "scav_tactical_snowshoes", "Tactical Snowshoes", "کفش برفی تاکتیکی", DowSet.BASE, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL), equippable = true, searchBonus = 2,
            textEn = "Equip: +2 Search bonus when scavenging outer locations.",
            textFa = "تجهیز: +۲ امتیاز جستجو در مکان‌های بیرونی.",
            counts = mapOf("SCAVENGER" to 2),
        ),
        Template(
            "scav_winter_flare_pistol", "Winter Flare Pistol", "تپانچه منور زمستانی", DowSet.BASE, DowItemKind.WEAPON,
            listOf(DowSymbol.WEAPON, DowSymbol.FUEL), equippable = true, attackBonus = 2,
            textEn = "Equip: +2 Attack bonus against undead hordes.",
            textFa = "تجهیز: +۲ امتیاز حمله در برابر زامبی‌ها.",
            counts = mapOf("SCAVENGER" to 2),
        ),
        Template(
            "scav_signal_walkie", "Signal Walkie-Talkie", "بی‌سیم سیگنال", DowSet.BASE, DowItemKind.TOOL,
            listOf(DowSymbol.TOOL), equippable = true, influenceBonus = 10, searchBonus = 1,
            textEn = "Equip: +10 Influence and +1 Search coordination bonus.",
            textFa = "تجهیز: +۱۰ نفوذ و +۱ امتیاز هماهنگی جستجو.",
            counts = mapOf("SCAVENGER" to 2),
        ),
        Template(
            "scav_trauma_field_pack", "Trauma Field Pack", "بسته ترومای میدانی", DowSet.BASE, DowItemKind.MEDICINE,
            listOf(DowSymbol.MEDICINE), DowPlayEffect.HEAL_WOUND, 2,
            textEn = "Play to remove up to 2 wound or frostbite tokens from one of your survivors.",
            textFa = "بازی کنید تا حداکثر ۲ نشانه زخم یا سرمازدگی را از یکی از بازمانده‌های خود بردارید.",
            counts = mapOf("SCAVENGER" to 2),
        ),
        Template(
            "scav_insulated_ration_tin", "Insulated Ration Tin", "قوطی جیره عایق‌بندی‌شده", DowSet.BASE, DowItemKind.FOOD,
            listOf(DowSymbol.FOOD), DowPlayEffect.ADD_FOOD, 2,
            textEn = "Play to stock 2 emergency Food tokens in the Colony pantry.",
            textFa = "بازی کنید تا ۲ واحد غذای اضطراری به انبار کلنی اضافه شود.",
            counts = mapOf("SCAVENGER" to 2),
        ),
        Template(
            "scav_siphon_rig", "Winter Fuel Siphon", "سیفون سوخت زمستانی", DowSet.BASE, DowItemKind.FUEL,
            listOf(DowSymbol.FUEL, DowSymbol.TOOL), DowPlayEffect.FUEL_MOVE, 1,
            textEn = "Play while moving to travel safely without rolling Exposure.",
            textFa = "هنگام حرکت بازی کنید تا بدون تاس مواجهه جابه‌جا شوید.",
            counts = mapOf("SCAVENGER" to 2),
        ),
    )

    val catalog: List<DowItemDef> = buildList {
        templates.forEach { template ->
            template.counts.forEach { (deck, count) ->
                repeat(count) { index ->
                    add(
                        DowItemDef(
                            id = "${template.baseId}_${deck.lowercase()}_${index + 1}",
                            name = template.nameEn,
                            nameFa = template.nameFa,
                            set = template.set,
                            deck = deck,
                            kind = template.kind,
                            symbols = template.symbols,
                            playEffect = template.playEffect,
                            effectValue = template.effectValue,
                            text = template.textEn,
                            textFa = template.textFa,
                            equippable = template.equippable,
                            attackBonus = template.attackBonus,
                            searchBonus = template.searchBonus,
                            influenceBonus = template.influenceBonus,
                            equipText = template.textEn,
                            equipTextFa = template.textFa,
                            tags = listOf(deck),
                            attackNoExposure = template.attackNoExposure,
                        )
                    )
                }
            }
        }
    }

    val byId: Map<String, DowItemDef> = catalog.associateBy { it.id }

    fun itemById(id: String?): DowItemDef? = id?.let { byId[it] }

    fun isAllowed(item: DowItemDef, settings: DowGameSettings): Boolean = when (item.moduleTag()) {
        DowModule.RAXXON -> settings.hasModule(DowModule.RAXXON)
        DowModule.BANDITS -> settings.hasModule(DowModule.BANDITS)
        else -> settings.hasSet(item.set) ||
            (item.set == DowSet.BASE && (
                settings.hasSet(DowSet.BASE) ||
                    settings.hasSet(DowSet.LONG_NIGHT) ||
                    settings.hasSet(DowSet.WARRING_COLONIES)
                ))
    }

    private fun DowItemDef.moduleTag(): DowModule? = when {
        deck == "RAXXON" -> DowModule.RAXXON
        deck == "BANDIT" -> DowModule.BANDITS
        else -> null
    }

    fun buildDeck(deck: String, settings: DowGameSettings, random: Random): MutableList<String> {
        val cards = catalog.filter { it.deck == deck && isAllowed(it, settings) }.map { it.id }.toMutableList()
        if (settings.hasModule(DowModule.RANDOM_ITEMS) && deck != "STARTER" && deck != "RANDOM") {
            val randomCards = catalog.filter { it.deck == "RANDOM" && isAllowed(it, settings) }
                .shuffled(random)
                .take(5)
                .map { it.id }
            cards += randomCards
        }
        cards.shuffle(random)
        return cards
    }

    fun starterDeck(settings: DowGameSettings, random: Random): MutableList<String> {
        val cards = catalog.filter { it.deck == "STARTER" && isAllowed(it, settings) }.map { it.id }.toMutableList()
        cards.shuffle(random)
        return cards
    }

    fun randomDeck(settings: DowGameSettings, random: Random): MutableList<String> {
        val cards = catalog.filter { it.deck == "RANDOM" && isAllowed(it, settings) }.map { it.id }.toMutableList()
        cards.shuffle(random)
        return cards
    }

    fun scavengerDeck(random: Random): MutableList<String> {
        val cards = catalog.filter { it.deck == "SCAVENGER" }.map { it.id }.toMutableList()
        cards.shuffle(random)
        return cards
    }

    fun cardMarketValue(item: DowItemDef): Int = when (item.kind) {
        DowItemKind.MEDICINE -> 4
        DowItemKind.WEAPON -> 3 + item.attackBonus
        DowItemKind.FOOD -> 2 + item.effectValue
        DowItemKind.FUEL -> 2
        DowItemKind.TOOL -> 2 + item.searchBonus
        DowItemKind.SURVIVOR -> 4
        DowItemKind.BULLET -> 2
        DowItemKind.EXPERIMENT -> 3
        DowItemKind.JUNK -> 0
    }

    /**
     * The real composition of one location's search deck, ordered from most to least
     * common: the printed scarcity order for that site. Counts come from the same
     * templates that build the live deck, so the UI can never drift from the game.
     */
    fun deckDistribution(deckId: String): List<Pair<DowSymbol, Int>> {
        // Template counts use compact deck keys ("POLICE"); board locations use full ids
        // ("police_station"). Accept either so the UI cannot silently show an empty strip.
        val deckKey = normalizeDeckKey(deckId)
        val totals = mutableMapOf<DowSymbol, Int>()
        templates.forEach { template ->
            val copies = template.counts[deckKey] ?: 0
            if (copies <= 0) return@forEach
            template.symbols.distinct().forEach { symbol ->
                totals[symbol] = (totals[symbol] ?: 0) + copies
            }
        }
        return totals.entries
            .sortedWith(compareByDescending<Map.Entry<DowSymbol, Int>> { it.value }.thenBy { it.key.ordinal })
            .map { it.key to it.value }
    }

    /**
     * Printed scarcity order for a site, most common first and least common last.
     *
     * This is captured once from the deck's starting composition and is deliberately
     * independent of the live location deck. Searching draws cards, but the strip must keep
     * showing the same order — it communicates scarcity, never how many cards are left.
     */
    fun scarcityOrder(deckId: String): List<DowSymbol> =
        printedScarcityOrder[normalizeDeckKey(deckId)].orEmpty()

    private val printedScarcityOrder: Map<String, List<DowSymbol>> by lazy {
        listOf(
            "GROCERY", "SCHOOL", "GAS", "POLICE", "HOSPITAL", "LIBRARY", "GRAVEYARD",
            "RAXXON", "BANDIT", "LONE_WOLF", "SCAVENGER",
        ).associateWith { key -> deckDistribution(key).map { it.first } }
    }

    private fun normalizeDeckKey(deckId: String): String {
        // Board locations carry their own deck key ("graveyard" -> "GRAVEYARD"), so resolve
        // through the full location catalog instead of a hand-maintained six-site list.
        return DowBoard.allLocations.firstOrNull { it.id == deckId }?.deck ?: deckId
    }
}
