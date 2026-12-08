package com.example.games.deadofwinter.data

import androidx.compose.runtime.Immutable
import com.example.games.deadofwinter.model.DowEffectDef
import com.example.games.deadofwinter.model.DowEffectType
import com.example.games.deadofwinter.model.DowGameState

/**
 * Resolution choice printed on a Dead of Winter Panic card.
 */
@Immutable
data class DowPanicOption(
    val labelEn: String,
    val labelFa: String,
    val consequenceEn: String,
    val consequenceFa: String,
    val effects: List<DowEffectDef>,
)

/**
 * Physical Panic Card definition drawn whenever aggregate Colony & Outskirts noise exceeds
 * [DowPanicDeck.NOISE_THRESHOLD].
 */
@Immutable
data class DowPanicCardDef(
    val id: String,
    val titleEn: String,
    val titleFa: String,
    val storyEn: String,
    val storyFa: String,
    val severityTagEn: String,
    val severityTagFa: String,
    val options: List<DowPanicOption>,
)

/**
 * Authoritative Panic Card Deck and noise threshold rules for Dead of Winter's Colony Hub.
 */
object DowPanicDeck {
    /** Aggregate Colony + Outskirts noise threshold that triggers a Panic card draw. */
    const val NOISE_THRESHOLD = 4

    /** Number of noise tokens calmed/cleared after resolving a Panic consequence. */
    const val NOISE_CLEARED_ON_RESOLVE = 2

    private fun fx(type: DowEffectType, value: Int = 1) = DowEffectDef(type, value)

    val cards: List<DowPanicCardDef> = listOf(
        DowPanicCardDef(
            id = "panic_shattered_barricades",
            titleEn = "Shattered Barricades",
            titleFa = "سنگرهای درهم‌شکسته",
            storyEn = "The clamor echoes across the frozen yards. Dozens of frostbitten hands hammer against the Colony doors at once.",
            storyFa = "سر و صدا در حیاط یخ‌زده می‌پیچد. ده‌ها دست سرمازده هم‌زمان به درهای کلنی می‌کوبند.",
            severityTagEn = "PERIMETER BREACH",
            severityTagFa = "شکاف محیطی",
            options = listOf(
                DowPanicOption(
                    labelEn = "Brace the gates",
                    labelFa = "مهار کردن درها",
                    consequenceEn = "+2 Zombies at Colony entrances",
                    consequenceFa = "+۲ زامبی در ورودی‌های کلنی",
                    effects = listOf(fx(DowEffectType.ZOMBIES_COLONY, 2)),
                ),
                DowPanicOption(
                    labelEn = "Sound a false lure",
                    labelFa = "ایجاد طعمه انحرافی",
                    consequenceEn = "-1 Morale, +1 Zombie at Colony",
                    consequenceFa = "-۱ روحیه، +۱ زامبی در کلنی",
                    effects = listOf(fx(DowEffectType.MORALE, -1), fx(DowEffectType.ZOMBIES_COLONY, 1)),
                ),
            ),
        ),
        DowPanicCardDef(
            id = "panic_whispered_rumors",
            titleEn = "Whispered Rumors",
            titleFa = "شایعات نجواشده",
            storyEn = "In the noise and dark, tempers snap inside the hall. Accusations fly faster than anyone can calm the room.",
            storyFa = "در هیاهو و تاریکی، اعصاب‌ها در سالن درهم می‌شکند و اتهام‌ها بی‌امان رد و بدل می‌شود.",
            severityTagEn = "COLONY UNREST",
            severityTagFa = "ناآرامی کلنی",
            options = listOf(
                DowPanicOption(
                    labelEn = "Let tempers burn out",
                    labelFa = "رها کردن تنش‌ها",
                    consequenceEn = "-1 Morale, +1 Waste",
                    consequenceFa = "-۱ روحیه، +۱ زباله",
                    effects = listOf(fx(DowEffectType.MORALE, -1), fx(DowEffectType.WASTE, 1)),
                ),
                DowPanicOption(
                    labelEn = "Distribute warm rations",
                    labelFa = "پخش جیره گرم",
                    consequenceEn = "-1 Food (or -1 Morale if empty), +1 Waste",
                    consequenceFa = "-۱ غذا (یا -۱ روحیه)، +۱ زباله",
                    effects = listOf(fx(DowEffectType.FOOD, -1), fx(DowEffectType.WASTE, 1)),
                ),
            ),
        ),
        DowPanicCardDef(
            id = "panic_stampede_pantry",
            titleEn = "Stampede at the Pantry",
            titleFa = "هجوم به انبار غذا",
            storyEn = "Convinced the perimeter is falling, panicking survivors knock over crates of canned goods in a frantic scramble.",
            storyFa = "بازماندگان وحشت‌زده به گمان سقوط دیوارها به انبار هجوم می‌برند و جعبه‌های کنسرو را واژگون می‌کنند.",
            severityTagEn = "SUPPLY LOSS",
            severityTagFa = "اتلاف تدارکات",
            options = listOf(
                DowPanicOption(
                    labelEn = "Salvage what remains",
                    labelFa = "نجات باقی‌مانده‌ها",
                    consequenceEn = "-1 Food, +2 Waste",
                    consequenceFa = "-۱ غذا، +۲ زباله",
                    effects = listOf(fx(DowEffectType.FOOD, -1), fx(DowEffectType.WASTE, 2)),
                ),
                DowPanicOption(
                    labelEn = "Lock the pantry doors",
                    labelFa = "قفل کردن در انبار",
                    consequenceEn = "-1 Morale, +1 Zombie at Colony",
                    consequenceFa = "-۱ روحیه، +۱ زامبی در کلنی",
                    effects = listOf(fx(DowEffectType.MORALE, -1), fx(DowEffectType.ZOMBIES_COLONY, 1)),
                ),
            ),
        ),
        DowPanicCardDef(
            id = "panic_abandoned_watch",
            titleEn = "Abandoned Watch",
            titleFa = "پست نگهبانی رهاشده",
            storyEn = "Howls in the blizzard drive a watchman off the roof without gloves, leaving a flank exposed to the dead.",
            storyFa = "زوزه‌ها در کولاک نگهبان را بی‌دستکش از بام فراری می‌دهد و یک جناح کلنی بی‌دفاع می‌ماند.",
            severityTagEn = "WINTER EXPOSURE",
            severityTagFa = "سرمازدگی",
            options = listOf(
                DowPanicOption(
                    labelEn = "Pull the watchman inside",
                    labelFa = "بازگرداندن نگهبان",
                    consequenceEn = "1 Survivor wounded, +1 Zombie at Colony",
                    consequenceFa = "۱ بازمانده زخمی، +۱ زامبی در کلنی",
                    effects = listOf(fx(DowEffectType.WOUND_RANDOM, 1), fx(DowEffectType.ZOMBIES_COLONY, 1)),
                ),
                DowPanicOption(
                    labelEn = "Hold the watch alone",
                    labelFa = "ادامه نگهبانی در سرما",
                    consequenceEn = "1 Exposure roll, -1 Morale",
                    consequenceFa = "۱ تاس مواجهه، -۱ روحیه",
                    effects = listOf(fx(DowEffectType.EXPOSURE, 1), fx(DowEffectType.MORALE, -1)),
                ),
            ),
        ),
        DowPanicCardDef(
            id = "panic_echoing_gunfire",
            titleEn = "Echoing Gunfire",
            titleFa = "پژواک تیراندازی",
            storyEn = "A nervous trigger finger fires blindly into the fog. The gunshot draws walkers from every block around.",
            storyFa = "انگشت لرزانی بی‌هدف به دل مه شلیک می‌کند. صدای گلوله مردگان را از تمام خیابان‌ها می‌کشاند.",
            severityTagEn = "HORDE SURGE",
            severityTagFa = "هجوم گله",
            options = listOf(
                DowPanicOption(
                    labelEn = "Absorb the surge",
                    labelFa = "مقابله با موج هجوم",
                    consequenceEn = "+2 Zombies at Colony, 1 Survivor wounded",
                    consequenceFa = "+۲ زامبی در کلنی، ۱ بازمانده زخمی",
                    effects = listOf(fx(DowEffectType.ZOMBIES_COLONY, 2), fx(DowEffectType.WOUND_RANDOM, 1)),
                ),
                DowPanicOption(
                    labelEn = "Confiscate ammunition",
                    labelFa = "ضبط کردن مهمات",
                    consequenceEn = "-1 Morale, +2 Zombies at Colony",
                    consequenceFa = "-۱ روحیه، +۲ زامبی در کلنی",
                    effects = listOf(fx(DowEffectType.MORALE, -1), fx(DowEffectType.ZOMBIES_COLONY, 2)),
                ),
            ),
        ),
        DowPanicCardDef(
            id = "panic_frozen_generator",
            titleEn = "Frozen Generator",
            titleFa = "ژنراتور یخ‌زده",
            storyEn = "A frantic surge overloads the colony's sputtering heater. Ice creeps across the windows as the lamps flicker out.",
            storyFa = "فشار ناگهانی بخاری کلنی را از کار می‌اندازد. یخ روی پنجره‌ها می‌خزد و چراغ‌ها خاموش می‌شوند.",
            severityTagEn = "BLACKOUT",
            severityTagFa = "قطعی برق",
            options = listOf(
                DowPanicOption(
                    labelEn = "Huddle through the dark",
                    labelFa = "تحمل تاریکی و سرما",
                    consequenceEn = "-1 Morale, 1 Survivor wounded",
                    consequenceFa = "-۱ روحیه، ۱ بازمانده زخمی",
                    effects = listOf(fx(DowEffectType.MORALE, -1), fx(DowEffectType.WOUND_RANDOM, 1)),
                ),
                DowPanicOption(
                    labelEn = "Burn scrap pallets",
                    labelFa = "سوزاندن تخته‌های کهنه",
                    consequenceEn = "+2 Waste, +1 Zombie at Colony",
                    consequenceFa = "+۲ زباله، +۱ زامبی در کلنی",
                    effects = listOf(fx(DowEffectType.WASTE, 2), fx(DowEffectType.ZOMBIES_COLONY, 1)),
                ),
            ),
        ),
        DowPanicCardDef(
            id = "panic_desperate_flight",
            titleEn = "Desperate Flight",
            titleFa = "فرار شتاب‌زده",
            storyEn = "Startled scavengers drop packs in the snowdrift, scattering debris that rattles down the alleyways.",
            storyFa = "جست‌وجوگران وحشت‌زده کوله‌ها را در برف رها می‌کنند و آشغال‌ها در کوچه‌ها پراکنده می‌شود.",
            severityTagEn = "CHAOS",
            severityTagFa = "آشوب",
            options = listOf(
                DowPanicOption(
                    labelEn = "Abandon the spilled gear",
                    labelFa = "رها کردن وسایل ریخته",
                    consequenceEn = "+2 Waste, +1 Zombie at Colony",
                    consequenceFa = "+۲ زباله، +۱ زامبی در کلنی",
                    effects = listOf(fx(DowEffectType.WASTE, 2), fx(DowEffectType.ZOMBIES_COLONY, 1)),
                ),
            ),
        ),
        DowPanicCardDef(
            id = "panic_horde_convergence",
            titleEn = "Horde Convergence",
            titleFa = "تجمع گله مردگان",
            storyEn = "Every siren, gunshot, and broken pane finally converges on one snowbound yard. The dead press against every gate.",
            storyFa = "تمام سر و صداها سرانجام به این حیاط برفی ختم می‌شود. مردگان به تمام دروازه‌ها فشار می‌آورند.",
            severityTagEn = "CRITICAL SURGE",
            severityTagFa = "موج بحرانی",
            options = listOf(
                DowPanicOption(
                    labelEn = "Stand the perimeter",
                    labelFa = "ایستادگی در محیط کلنی",
                    consequenceEn = "+3 Zombies at Colony entrances",
                    consequenceFa = "+۳ زامبی در ورودی‌های کلنی",
                    effects = listOf(fx(DowEffectType.ZOMBIES_COLONY, 3)),
                ),
                DowPanicOption(
                    labelEn = "Bar the inner hall",
                    labelFa = "بستن سالن داخلی",
                    consequenceEn = "-1 Morale, +2 Zombies at Colony",
                    consequenceFa = "-۱ روحیه، +۲ زامبی در کلنی",
                    effects = listOf(fx(DowEffectType.MORALE, -1), fx(DowEffectType.ZOMBIES_COLONY, 2)),
                ),
            ),
        ),
    )

    private val byId: Map<String, DowPanicCardDef> = cards.associateBy { it.id }

    fun cardById(id: String?): DowPanicCardDef? = id?.let(byId::get)

    fun allIds(): List<String> = cards.map { it.id }

    /**
     * Computes aggregate Colony & Outskirts noise level compared against [NOISE_THRESHOLD].
     */
    fun totalNoise(state: DowGameState): Int =
        state.colony.noise.coerceAtLeast(0) + state.locations.values.sumOf { it.noise.coerceAtLeast(0) }

    fun isThresholdExceeded(state: DowGameState): Boolean = totalNoise(state) >= NOISE_THRESHOLD
}
