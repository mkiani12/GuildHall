package com.example.games.deadofwinter.data

import com.example.games.deadofwinter.model.DowExperimentDef
import com.example.games.deadofwinter.model.DowImprovementDef

/** The Long Night module content: colony improvements and Raxxon experiments. */
object DowModules {

    val improvements: List<DowImprovementDef> = listOf(
        DowImprovementDef(
            "improvement_heating", "Reinforced Heating", "گرمایش تقویت‌شده",
            "The colony spends 1 less food during Pay Food (minimum 1).",
            "کلنی در مرحله پرداخت غذا ۱ واحد کمتر خرج می‌کند (حداقل ۱).",
            requiredAdvancement = 3, effect = "FOOD_DISCOUNT", value = 1,
        ),
        DowImprovementDef(
            "improvement_watchtower", "Watchtower", "برج دیده‌بانی",
            "Add 1 fewer zombie at the colony during the Add Zombies step.",
            "در مرحله افزودن زامبی، ۱ زامبی کمتر به کلنی اضافه می‌شود.",
            requiredAdvancement = 3, effect = "ZOMBIE_REDUCTION", value = 1,
        ),
        DowImprovementDef(
            "improvement_kitchen", "Community Kitchen", "آشپزخانه اشتراکی",
            "Gain 2 food at the start of every colony phase.",
            "در شروع هر مرحله کلنی ۲ غذا بگیرید.",
            requiredAdvancement = 3, effect = "FOOD_INCOME", value = 2,
        ),
        DowImprovementDef(
            "improvement_infirmary", "Infirmary", "درمانگاه",
            "At the end of the colony phase, remove 1 wound from a survivor at the colony.",
            "در پایان مرحله کلنی، ۱ زخم از یک بازمانده در کلنی بردارید.",
            requiredAdvancement = 3, effect = "HEAL", value = 1,
        ),
        DowImprovementDef(
            "improvement_wall", "Reinforced Wall", "دیوار تقویت‌شده",
            "Gain 2 barricades at the colony when completed.",
            "هنگام تکمیل، ۲ سنگر در کلنی بگیرید.",
            requiredAdvancement = 2, effect = "BARRICADE", value = 2,
        ),
        DowImprovementDef(
            "improvement_workshop", "Workshop", "کارگاه",
            "Each search action may draw 1 extra card once per round.",
            "هر جست‌وجو یک بار در هر دور می‌تواند ۱ کارت اضافه بکشد.",
            requiredAdvancement = 4, effect = "SEARCH_BONUS", value = 1,
        ),
        DowImprovementDef(
            "improvement_radio", "Radio Tower", "برج رادیو",
            "Gain 1 morale when completed and at the start of each round if morale is below 4.",
            "هنگام تکمیل ۱ روحیه بگیرید و در شروع هر دور اگر روحیه زیر ۴ است ۱ روحیه بگیرید.",
            requiredAdvancement = 3, effect = "MORALE", value = 1,
        ),
        DowImprovementDef(
            "improvement_sanitation", "Sanitation System", "سیستم بهداشتی",
            "Remove 1 waste at the start of every colony phase.",
            "در شروع هر مرحله کلنی ۱ زباله را حذف کنید.",
            requiredAdvancement = 2, effect = "WASTE_REDUCTION", value = 1,
        ),
        DowImprovementDef(
            "improvement_armory", "Armory", "زرادخانه",
            "The first attack each round at the colony does not roll exposure.",
            "اولین حمله هر دور در کلنی تاس مواجهه نمی‌ریزد.",
            requiredAdvancement = 4, effect = "ATTACK_SAFETY", value = 1,
        ),
        DowImprovementDef(
            "improvement_greenhouse", "Greenhouse", "گلخانه",
            "Gain 1 food at the start of each round. The colony can grow something again.",
            "در شروع هر دور ۱ غذا بگیرید. کلنی دوباره می‌تواند چیزی بکارد.",
            requiredAdvancement = 5, effect = "FOOD_ROUND", value = 1,
        ),
    )

    val experiments: List<DowExperimentDef> = listOf(
        DowExperimentDef(
            "exp_test_subject", "Test Subject 112", "آزمودنی ۱۱۲",
            "The subject is still wearing a Raxxon badge. It is still breathing. Add 2 special zombies at Raxxon.",
            "آزمودنی هنوز نشان راکسون دارد. هنوز نفس می‌کشد. ۲ زامبی ویژه در راکسون اضافه کنید.",
            zombies = 2, wounds = 1,
        ),
        DowExperimentDef(
            "exp_hound", "Subject H-9", "آزمودنی H-9",
            "It moves on four limbs and does not stop when it should. Add 1 special zombie and 1 wound to a survivor there.",
            "روی چهار دست‌وپا حرکت می‌کند و وقتی باید متوقف نمی‌شود. ۱ زامبی ویژه و ۱ زخم به بازمانده‌ای آنجا بدهید.",
            zombies = 1, wounds = 1,
        ),
        DowExperimentDef(
            "exp_mist", "Green Mist", "مه سبز",
            "The ventilation releases something that makes the air taste of copper. Add 1 despair to each survivor at Raxxon.",
            "تهویه چیزی آزاد می‌کند که هوا را مزه مس می‌دهد. به هر بازمانده در راکسون ۱ ناامیدی بدهید.",
            zombies = 1, wounds = 0,
        ),
        DowExperimentDef(
            "exp_hive", "The Hive", "کندو",
            "The experiment is not a single creature. Add 3 special zombies at Raxxon.",
            "آزمایش یک موجود واحد نیست. ۳ زامبی ویژه در راکسون اضافه کنید.",
            zombies = 3,
        ),
        DowExperimentDef(
            "exp_containment", "Containment Breach", "شکست مهار",
            "Every sealed door opens at once. Add 2 zombies to two random locations.",
            "هر در مهروموم هم‌زمان باز می‌شود. ۲ زامبی به دو مکان تصادفی اضافه کنید.",
            zombies = 2,
        ),
        DowExperimentDef(
            "exp_cure", "The Cure", "درمان",
            "A vial labeled CURE is intact. Remove 2 wounds or 2 despair from survivors at Raxxon.",
            "ویالی با برچسب درمان سالم است. ۲ زخم یا ۲ ناامیدی از بازمانده‌های راکسون بردارید.",
            zombies = 0,
        ),
        DowExperimentDef(
            "exp_siren", "Siren", "آژیر",
            "The lab's alarm has been screaming for years. It gets louder. Add 1 zombie to every location.",
            "آژیر آزمایشگاه سال‌هاست جیغ می‌کشد. بلندتر می‌شود. ۱ زامبی به هر مکان اضافه کنید.",
            zombies = 1,
        ),
        DowExperimentDef(
            "exp_family", "Family Unit", "واحد خانوادگی",
            "Three subjects are holding hands. They stop when the lights go out. Add 2 special zombies; the colony loses 1 morale.",
            "سه آزمودنی دست هم را گرفته‌اند. وقتی چراغ‌ها خاموش می‌شوند می‌ایستند. ۲ زامبی ویژه اضافه کنید و کلنی ۱ روحیه از دست بدهد.",
            zombies = 2,
        ),
        DowExperimentDef(
            "exp_growth", "Rapid Growth", "رشد سریع",
            "The biomass on the ceiling is not mold. Add 2 special zombies and 1 waste.",
            "زیست‌توده روی سقف کپک نیست. ۲ زامبی ویژه و ۱ زباله اضافه کنید.",
            zombies = 2,
        ),
        DowExperimentDef(
            "exp_whisper", "The Whisper", "نجوا",
            "The intercom repeats your name in a voice you recognize. Add 2 despair to a survivor at Raxxon.",
            "بلندگو نام شما را با صدایی آشنا تکرار می‌کند. ۲ ناامیدی به بازمانده‌ای در راکسون بدهید.",
            zombies = 1,
        ),
        DowExperimentDef(
            "exp_breeder", "Breeder", "مولد",
            "The experiment has been making more of itself. Add 4 special zombies at Raxxon.",
            "آزمایش دارد از خودش بیشتر می‌سازد. ۴ زامبی ویژه در راکسون اضافه کنید.",
            zombies = 4,
        ),
        DowExperimentDef(
            "exp_silence", "Silence", "سکوت",
            "The experiment is gone from its tank. Nothing is added. That is worse.",
            "آزمایش از مخزنش رفته است. چیزی اضافه نمی‌شود. این بدتر است.",
            zombies = 0,
        ),
    )

    fun improvementById(id: String?): DowImprovementDef? = improvements.firstOrNull { it.id == id }
    fun experimentById(id: String?): DowExperimentDef? = experiments.firstOrNull { it.id == id }
}
