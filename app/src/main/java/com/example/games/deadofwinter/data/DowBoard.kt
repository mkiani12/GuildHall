package com.example.games.deadofwinter.data

import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowLocationDef
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowSet

/**
 * Static board definition. Dead of Winter is not adjacency-limited: a survivor may move to any
 * location with a free survivor space. The visual ring is only a presentation choice.
 */
object DowBoard {
    const val COLONY_ID = "colony"

    const val GROCERY = "grocery_store"
    const val SCHOOL = "school"
    const val GAS = "gas_station"
    const val POLICE = "police_station"
    const val HOSPITAL = "hospital"
    const val LIBRARY = "library"
    const val RAXXON = "raxxon"
    const val BANDIT_HIDEOUT = "bandits_hideout"
    const val GRAVEYARD = "graveyard"
    const val LONE_WOLF_DEN = "lone_wolf_den"

    val baseLocations: List<DowLocationDef> = listOf(
        DowLocationDef(
            id = GROCERY,
            nameEn = "Grocery Store",
            nameFa = "فروشگاه مواد غذایی",
            subtitleEn = "Canned goods, cooking supplies, and a lot of noise.",
            subtitleFa = "کنسرو، لوازم آشپزی و سر و صدای زیاد.",
            deck = "GROCERY",
            survivorCapacity = 4,
            zombieCapacity = 3,
            accent = 0xFF8C7A52L,
            icon = "GROCERY",
            descriptionEn = "The shelves are picked over, but there is always something left in the back.",
            descriptionFa = "قفسه‌ها تقریباً خالی شده‌اند، اما همیشه چیزی در انبار عقب باقی می‌ماند.",
        ),
        DowLocationDef(
            id = SCHOOL,
            nameEn = "School",
            nameFa = "مدرسه",
            subtitleEn = "Tool closets, textbooks, and children's drawings.",
            subtitleFa = "انبار ابزار، کتاب‌های درسی و نقاشی کودکان.",
            deck = "SCHOOL",
            survivorCapacity = 4,
            zombieCapacity = 3,
            accent = 0xFF6D7D63L,
            icon = "SCHOOL",
            descriptionEn = "The halls still smell of chalk. The gym is the safest place to sleep.",
            descriptionFa = "راهروها هنوز بوی گچ می‌دهند. سالن ورزش امن‌ترین جای خواب است.",
        ),
        DowLocationDef(
            id = GAS,
            nameEn = "Gas Station",
            nameFa = "پمپ بنزین",
            subtitleEn = "Fuel, tools, and the smell of gasoline.",
            subtitleFa = "سوخت، ابزار و بوی بنزین.",
            deck = "GAS",
            survivorCapacity = 4,
            zombieCapacity = 3,
            accent = 0xFF6E6A55L,
            icon = "GAS",
            descriptionEn = "The pumps are dry, but the repair bay still has useful things.",
            descriptionFa = "پمپ‌ها خالی‌اند، اما تعمیرگاه هنوز چیزهای مفیدی دارد.",
        ),
        DowLocationDef(
            id = POLICE,
            nameEn = "Police Station",
            nameFa = "کلانتری",
            subtitleEn = "Weapons, ammunition, and old case files.",
            subtitleFa = "سلاح، مهمات و پرونده‌های قدیمی.",
            deck = "POLICE",
            survivorCapacity = 4,
            zombieCapacity = 3,
            accent = 0xFF4F6178L,
            icon = "POLICE",
            descriptionEn = "The armory held out longer than the rest of the town.",
            descriptionFa = "زرادخانه بیشتر از بقیه شهر دوام آورد.",
        ),
        DowLocationDef(
            id = HOSPITAL,
            nameEn = "Hospital",
            nameFa = "بیمارستان",
            subtitleEn = "Medicine, bandages, and the first outbreak.",
            subtitleFa = "دارو، باند و اولین شیوع بیماری.",
            deck = "HOSPITAL",
            survivorCapacity = 4,
            zombieCapacity = 3,
            accent = 0xFF7E8D93L,
            icon = "HOSPITAL",
            descriptionEn = "The quarantine ward is sealed. Whatever is inside has stopped knocking.",
            descriptionFa = "بخش قرنطینه بسته است. هر چه داخل است، دیگر در نمی‌زند.",
        ),
        DowLocationDef(
            id = LIBRARY,
            nameEn = "Library",
            nameFa = "کتابخانه",
            subtitleEn = "Manuals, maps, and quiet corners.",
            subtitleFa = "دفترچه‌های راهنما، نقشه و گوشه‌های ساکت.",
            deck = "LIBRARY",
            survivorCapacity = 4,
            zombieCapacity = 3,
            accent = 0xFF8A7358L,
            icon = "LIBRARY",
            descriptionEn = "If anyone wrote down how to survive, it is probably here.",
            descriptionFa = "اگر کسی راه زنده ماندن را نوشته باشد، احتمالاً اینجاست.",
        ),
    )

    val longNightLocations: List<DowLocationDef> = listOf(
        DowLocationDef(
            id = RAXXON,
            nameEn = "Raxxon",
            nameFa = "راکسون",
            subtitleEn = "Experimental pills, sealed labs, and very bad ideas.",
            subtitleFa = "قرص‌های آزمایشی، آزمایشگاه‌های مهروموم و ایده‌های بسیار بد.",
            deck = "RAXXON",
            survivorCapacity = 4,
            zombieCapacity = 3,
            accent = 0xFF5C6F5AL,
            icon = "LAB",
            set = DowSet.LONG_NIGHT,
            module = DowModule.RAXXON,
            descriptionEn = "The corporation kept working after the world ended. Some of it is still working.",
            descriptionFa = "شرکت بعد از پایان جهان هم به کار ادامه داد. بخشی از آن هنوز کار می‌کند.",
        ),
        DowLocationDef(
            id = BANDIT_HIDEOUT,
            nameEn = "Bandits' Hideout",
            nameFa = "مخفیگاه راهزنان",
            subtitleEn = "Stolen supplies and dangerous company.",
            subtitleFa = "تدارکات دزدیده‌شده و همراهان خطرناک.",
            deck = "BANDIT",
            survivorCapacity = 4,
            zombieCapacity = 3,
            accent = 0xFF7A5B4CL,
            icon = "BANDIT",
            set = DowSet.LONG_NIGHT,
            module = DowModule.BANDITS,
            searchable = true,
            descriptionEn = "The bandits trade what they steal. They do not trade politely.",
            descriptionFa = "راهزنان آنچه می‌دزدند را معامله می‌کنند. البته مؤدبانه نه.",
        ),
        DowLocationDef(
            id = GRAVEYARD,
            nameEn = "Graveyard",
            nameFa = "قبرستان",
            subtitleEn = "Nothing good grows here anymore.",
            subtitleFa = "دیگر چیز خوبی اینجا رشد نمی‌کند.",
            deck = "GRAVEYARD",
            survivorCapacity = 4,
            zombieCapacity = 3,
            accent = 0xFF5D5A58L,
            icon = "GRAVE",
            set = DowSet.LONG_NIGHT,
            descriptionEn = "The fences are down. The graves are not always quiet.",
            descriptionFa = "حصارها فرو ریخته‌اند. قبرها همیشه ساکت نیستند.",
        ),
    )

    val warringColoniesLocations: List<DowLocationDef> = listOf(
        DowLocationDef(
            id = LONE_WOLF_DEN,
            nameEn = "Lone Wolf Den",
            nameFa = "لانه گرگ تنها",
            subtitleEn = "A private shelter for someone who trusts no colony.",
            subtitleFa = "پناهگاهی خصوصی برای کسی که به هیچ کلنی اعتماد ندارد.",
            deck = "LONE_WOLF",
            survivorCapacity = 4,
            zombieCapacity = 0,
            accent = 0xFF6A6E7CL,
            icon = "WOLF",
            set = DowSet.WARRING_COLONIES,
            searchable = false,
            descriptionEn = "No zombies can ever be placed here. No one is invited either.",
            descriptionFa = "هرگز زامبی‌ای اینجا گذاشته نمی‌شود. هیچ‌کس هم دعوت نمی‌شود.",
        ),
    )

    val allLocations: List<DowLocationDef> =
        baseLocations + longNightLocations + warringColoniesLocations

    fun locationsFor(settings: DowGameSettings): List<DowLocationDef> {
        val active = mutableListOf<DowLocationDef>()
        if (settings.hasSet(DowSet.BASE) || settings.hasSet(DowSet.LONG_NIGHT) || settings.hasSet(DowSet.WARRING_COLONIES)) {
            active += baseLocations
        }
        if (settings.hasSet(DowSet.LONG_NIGHT)) {
            active += longNightLocations.filter { location ->
                when (location.module) {
                    DowModule.RAXXON -> settings.hasModule(DowModule.RAXXON)
                    DowModule.BANDITS -> settings.hasModule(DowModule.BANDITS)
                    else -> true
                }
            }
        }
        if (settings.isLoneWolf()) active += warringColoniesLocations
        return active
    }

    fun locationById(id: String?): DowLocationDef? =
        allLocations.firstOrNull { it.id == id }

    fun nameFor(id: String, persian: Boolean): String = when (id) {
        COLONY_ID -> if (persian) "کلنی" else "The Colony"
        LONE_WOLF_DEN -> if (persian) "لانه گرگ تنها" else "Lone Wolf Den"
        else -> locationById(id)?.let { if (persian) it.nameFa else it.nameEn } ?: id
    }

    fun deckFor(locationId: String): String? = when (locationId) {
        GROCERY -> "GROCERY"
        SCHOOL -> "SCHOOL"
        GAS -> "GAS"
        POLICE -> "POLICE"
        HOSPITAL -> "HOSPITAL"
        LIBRARY -> "LIBRARY"
        RAXXON -> "RAXXON"
        BANDIT_HIDEOUT -> "BANDIT"
        GRAVEYARD -> "GRAVEYARD"
        else -> null
    }
}
