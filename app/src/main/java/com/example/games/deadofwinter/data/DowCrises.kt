package com.example.games.deadofwinter.data

import com.example.games.deadofwinter.model.DowCrisisDef
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowSymbol as S

/**
 * Crisis deck. Players secretly contribute item cards; matching symbols prevent the crisis.
 * A failure is resolved in the colony phase with the printed penalty.
 */
object DowCrises {

    val all: List<DowCrisisDef> = listOf(
        DowCrisisDef(
            "food_shortage", DowSet.BASE, "Food Shortage", "کمبود غذا",
            "The pantry is down to crumbs. Every family is hiding something.",
            "انبار به ته رسیده است. هر خانواده چیزی را پنهان می‌کند.",
            listOf(S.FOOD), failureMorale = 1, failureZombiesColony = 1,
        ),
        DowCrisisDef(
            "fuel_shortage", DowSet.BASE, "Fuel Shortage", "کمبود سوخت",
            "The generator coughs and dies. Without fuel, the cold will finish what the dead started.",
            "ژنراتور سرفه می‌کند و می‌میرد. بدون سوخت، سرما کاری را که مردگان شروع کردند تمام می‌کند.",
            listOf(S.FUEL), failureMorale = 1, failureZombiesColony = 1,
        ),
        DowCrisisDef(
            "medical_emergency", DowSet.BASE, "Medical Emergency", "اورژانس پزشکی",
            "A fever is spreading through the dormitories. Medicine is the only vote that matters.",
            "تبی در خوابگاه‌ها پخش می‌شود. دارو تنها رأیی است که اهمیت دارد.",
            listOf(S.MEDICINE), failureMorale = 1, failureZombiesColony = 0, failureDespair = 1,
        ),
        DowCrisisDef(
            "weapons_cache", DowSet.BASE, "Weapons Cache", "انبار سلاح",
            "The armory lock is broken. Half the colony wants to defend the walls; the other half wants to leave.",
            "قفل زرادخانه شکسته است. نیمی از کلنی می‌خواهد از دیوارها دفاع کند؛ نیم دیگر می‌خواهد برود.",
            listOf(S.WEAPON), failureMorale = 1, failureZombiesColony = 2,
        ),
        DowCrisisDef(
            "structural_damage", DowSet.BASE, "Structural Damage", "آسیب سازه",
            "The north wall is bowing under the snow. If it falls, the dead will not need a door.",
            "دیوار شمالی زیر برف خم شده است. اگر بیفتد، مردگان به در نیازی ندارند.",
            listOf(S.TOOL), failureMorale = 1, failureZombiesColony = 2,
        ),
        DowCrisisDef(
            "zombie_surge", DowSet.BASE, "Zombie Surge", "موج زامبی",
            "Something has stirred the dead. They are moving toward the colony in a slow, certain tide.",
            "چیزی مردگان را به حرکت درآورده است. آن‌ها در جزر و مدی کند و قطعی به سمت کلنی می‌آیند.",
            listOf(S.WEAPON, S.TOOL), failureMorale = 1, failureZombiesColony = 3,
        ),
        DowCrisisDef(
            "contaminated_water", DowSet.BASE, "Contaminated Water", "آب آلوده",
            "The water tanks smell of rust and something worse. The children are already sick.",
            "مخازن آب بوی زنگ و چیزی بدتر می‌دهند. بچه‌ها כבר بیمار شده‌اند.",
            listOf(S.MEDICINE, S.FOOD), failureMorale = 1, failureDespair = 1,
        ),
        DowCrisisDef(
            "cold_snap", DowSet.BASE, "Cold Snap", "سرمای ناگهانی",
            "The temperature drops twenty degrees overnight. The weak will not wake up.",
            "دما یک‌شبه بیست درجه افت می‌کند. ضعیف‌ها بیدار نمی‌شوند.",
            listOf(S.FUEL), failureMorale = 2, failureZombiesColony = 0,
        ),
        DowCrisisDef(
            "rat_infestation", DowSet.BASE, "Rat Infestation", "هجوم موش",
            "The rats found the last of the grain. Now they are eyeing the infirmary.",
            "موش‌ها آخرین غله را پیدا کردند. حالا به درمانگاه چشم دارند.",
            listOf(S.FOOD, S.TOOL), failureMorale = 1, failureWaste = 2,
        ),
        DowCrisisDef(
            "ammunition_shortage", DowSet.BASE, "Ammunition Shortage", "کمبود مهمات",
            "The guards are counting bullets instead of watching the fence.",
            "نگهبان‌ها به‌جای تماشای حصار، گلوله می‌شمارند.",
            listOf(S.BULLET, S.WEAPON), failureMorale = 1, failureZombiesColony = 2,
        ),
        DowCrisisDef(
            "desertion", DowSet.BASE, "Desertion", "فرار",
            "A family packed their bags in the night. Their empty bunks make everyone else wonder.",
            "خانواده‌ای شبانه وسایلشان را بستند. تخت‌های خالی‌شان همه را به فکر می‌اندازد.",
            listOf(S.FOOD, S.TOOL), failureMorale = 2, failureDespair = 1,
        ),
        DowCrisisDef(
            "sickness_in_the_ranks", DowSet.BASE, "Sickness in the Ranks", "بیماری در صفوف",
            "The cough started in the kitchen. Now it is in every hallway.",
            "سرفه از آشپزخانه شروع شد. حالا در هر راهرویی هست.",
            listOf(S.MEDICINE), failureMorale = 1, failureDespair = 2,
        ),
        DowCrisisDef(
            "fire_in_the_colony", DowSet.BASE, "Fire in the Colony", "آتش در کلنی",
            "A lamp tipped in the storeroom. The fire is small, but the panic is not.",
            "چراغی در انبار افتاد. آتش کوچک است، اما وحشت نه.",
            listOf(S.TOOL, S.FOOD), failureMorale = 1, failureZombiesColony = 1, failureWaste = 2,
        ),
        DowCrisisDef(
            "lost_patrol", DowSet.BASE, "Lost Patrol", "گشت گمشده",
            "Four survivors went out at dawn. Only their rifles came back, carried by strangers.",
            "چهار بازمانده سپیده‌دم رفتند. فقط تفنگ‌هایشان برگشت، در دست غریبه‌ها.",
            listOf(S.WEAPON, S.FOOD), failureMorale = 1, failureZombiesColony = 2,
        ),
        DowCrisisDef(
            "sabotage", DowSet.BASE, "Sabotage", "خرابکاری",
            "Someone cut the generator line. Someone in the colony is not on the colony's side.",
            "کسی سیم ژنراتور را برید. کسی در کلنی طرف کلنی نیست.",
            listOf(S.TOOL, S.FUEL), failureMorale = 2, failureDespair = 1,
        ),
        DowCrisisDef(
            "the_herd", DowSet.LONG_NIGHT, "The Herd", "گله",
            "Hundreds of them, shoulder to shoulder, moving like a single animal toward the lights.",
            "صدها نفر، شانه به شانه، مانند یک حیوان واحد به سمت نورها حرکت می‌کنند.",
            listOf(S.WEAPON, S.FUEL), failureMorale = 1, failureZombiesColony = 4,
        ),
        DowCrisisDef(
            "frozen_pipes", DowSet.LONG_NIGHT, "Frozen Pipes", "لوله‌های یخ‌زده",
            "The pipes burst before dawn. The colony has water, but no heat.",
            "لوله‌ها پیش از سپیده‌دم ترکیدند. کلنی آب دارد، اما گرما ندارد.",
            listOf(S.TOOL), failureMorale = 1, failureDespair = 1,
        ),
        DowCrisisDef(
            "despair_spreads", DowSet.LONG_NIGHT, "Despair Spreads", "گسترش ناامیدی",
            "The sermons are shorter. The silences are longer. People are starting to agree with the dark.",
            "موعظه‌ها کوتاه‌ترند. سکوت‌ها طولانی‌تر. مردم کم‌کم با تاریکی هم‌عقیده می‌شوند.",
            listOf(S.FOOD, S.MEDICINE), failureMorale = 2, failureDespair = 2,
        ),
        DowCrisisDef(
            "raxxon_leak", DowSet.LONG_NIGHT, "Raxxon Leak", "نشت راکسون",
            "A green mist is seeping from the lab's ventilation. It smells like something learning.",
            "مه سبزی از تهویه آزمایشگاه بیرون می‌زند. بوی چیزی می‌دهد که دارد یاد می‌گیرد.",
            listOf(S.MEDICINE, S.TOOL), failureMorale = 1, failureZombiesColony = 2, failureDespair = 1,
            module = DowModule.RAXXON,
        ),
        DowCrisisDef(
            "experiment_escape", DowSet.LONG_NIGHT, "Experiment Escape", "فرار آزمایش",
            "The containment door is open. Whatever walked out is not a zombie, but it is not alive either.",
            "درِ مهار باز است. هر چه بیرون آمده زامبی نیست، اما زنده هم نیست.",
            listOf(S.WEAPON, S.MEDICINE), failureMorale = 1, failureZombiesColony = 3,
            module = DowModule.RAXXON,
        ),
        DowCrisisDef(
            "bandit_raid", DowSet.LONG_NIGHT, "Bandit Raid", "حمله راهزنان",
            "They took the medicine and left a note: next time, we take the walls.",
            "دارو را بردند و یادداشتی گذاشتند: دفعه بعد دیوارها را می‌بریم.",
            listOf(S.WEAPON, S.BULLET), failureMorale = 1, failureBandits = 2, failureZombiesColony = 1,
            module = DowModule.BANDITS,
        ),
        DowCrisisDef(
            "stolen_supplies", DowSet.LONG_NIGHT, "Stolen Supplies", "تدارکات دزدیده‌شده",
            "The bandits know where the pantry is. That means someone told them.",
            "راهزنان می‌دانند انبار کجاست. یعنی کسی به آن‌ها گفته است.",
            listOf(S.FOOD, S.TOOL), failureMorale = 1, failureBandits = 1, failureWaste = 2,
            module = DowModule.BANDITS,
        ),
        DowCrisisDef(
            "improvement_failure", DowSet.LONG_NIGHT, "Improvement Failure", "شکست بهسازی",
            "The new heating system failed on its first night. The colony is cold and embarrassed.",
            "سیستم گرمایش جدید در اولین شب از کار افتاد. کلنی سرد است و خجالت‌زده.",
            listOf(S.TOOL, S.FUEL), failureMorale = 1, failureDespair = 1,
            module = DowModule.IMPROVEMENTS,
        ),
        DowCrisisDef(
            "war_drums", DowSet.WARRING_COLONIES, "War Drums", "طبل جنگ",
            "The rival colony is moving supplies to the border. They are not planning a party.",
            "کلنی رقیب تدارکات را به مرز می‌برد. آن‌ها قصد مهمانی ندارند.",
            listOf(S.WEAPON, S.BULLET), failureMorale = 1, failureZombiesColony = 2,
        ),
        DowCrisisDef(
            "refugee_wave", DowSet.WARRING_COLONIES, "Refugee Wave", "موج پناهندگان",
            "A column of survivors is at the gate. Let them in, and the food runs out. Turn them away, and the colony loses something harder to replace.",
            "ستونی از بازمانده‌ها پشت دروازه است. اگر وارد شوند غذا تمام می‌شود. اگر ردشان کنید، کلنی چیز سختی‌تری را از دست می‌دهد.",
            listOf(S.FOOD, S.MEDICINE), failureMorale = 2, failureDespair = 1,
        ),
        DowCrisisDef(
            "border_skirmish", DowSet.WARRING_COLONIES, "Border Skirmish", "درگیری مرزی",
            "Shots in the night. By morning, both colonies claim the same street.",
            "شبانه تیراندازی شد. صبح، هر دو کلنی یک خیابان را مال خود می‌دانند.",
            listOf(S.WEAPON, S.BULLET), failureMorale = 1, failureZombiesColony = 2,
        ),
        DowCrisisDef(
            "supply_raid", DowSet.WARRING_COLONIES, "Supply Raid", "حمله به تدارکات",
            "The other colony hit the grocery store before your people arrived. They left the cans and took the medicine.",
            "کلنی دیگر پیش از رسیدن مردم شما به فروشگاه زد. قوطی‌ها را گذاشتند و دارو را بردند.",
            listOf(S.MEDICINE, S.FOOD), failureMorale = 1, failureBandits = 1, failureDespair = 1,
        ),
        DowCrisisDef(
            "the_graveyard_opens", DowSet.LONG_NIGHT, "The Graveyard Opens", "قبرستان باز می‌شود",
            "The earth is moving in the old cemetery. The dead here were buried before the outbreak, and they are not staying buried.",
            "خاک در قبرستان قدیمی تکان می‌خورد. مردگان اینجا پیش از شیوع دفن شدند و در قبر نمی‌مانند.",
            listOf(S.WEAPON, S.FUEL), failureMorale = 1, failureZombiesColony = 3,
        ),
        DowCrisisDef(
            "last_radio", DowSet.BASE, "Last Radio", "آخرین رادیو",
            "The emergency broadcast is fading. If the colony cannot power the receiver, the silence becomes permanent.",
            "پخش اضطراری محو می‌شود. اگر کلنی نتواند گیرنده را تغذیه کند، سکوت دائمی می‌شود.",
            listOf(S.FUEL, S.TOOL), failureMorale = 1, failureDespair = 2,
        ),
    )

    val byId: Map<String, DowCrisisDef> = all.associateBy { it.id }

    fun crisisById(id: String?): DowCrisisDef? = id?.let { byId[it] }

    fun poolFor(settings: com.example.games.deadofwinter.model.DowGameSettings): List<DowCrisisDef> =
        all.filter { crisis ->
            val setAllowed = settings.hasSet(crisis.set) ||
                (crisis.set == DowSet.BASE && (settings.hasSet(DowSet.LONG_NIGHT) || settings.hasSet(DowSet.WARRING_COLONIES)))
            val moduleAllowed = crisis.module == null || settings.hasModule(crisis.module)
            setAllowed && moduleAllowed
        }
}
