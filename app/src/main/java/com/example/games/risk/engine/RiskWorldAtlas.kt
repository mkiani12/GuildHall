package com.example.games.risk.engine

import com.example.games.risk.model.MapPoint
import com.example.games.risk.model.RiskCard
import com.example.games.risk.model.RiskCardType
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskMissionKind
import com.example.games.risk.model.RiskSecretMissionDef
import com.example.games.risk.model.RiskTerritoryDef
import com.example.games.risk.model.SeaLaneDef

/**
 * Classic 42-Territory World Atlas in 1000x540 cartographic coordinate space.
 * All 6 continents, exact classic neighbor symmetries, sea-lane bridges (including
 * Alaska <-> Kamchatka wrap-around), Territory Cards deck, and 12 Secret Missions.
 */
object RiskWorldAtlas {

    const val MAP_WIDTH = 1000f
    const val MAP_HEIGHT = 540f

    private fun poly(vararg pairs: Pair<Float, Float>): List<MapPoint> =
        pairs.map { MapPoint(it.first, it.second) }

    val territories: List<RiskTerritoryDef> = listOf(
        // ==================== NORTH AMERICA (9, +5) ====================
        RiskTerritoryDef(
            id = "alaska",
            nameEn = "Alaska",
            nameFa = "آلاسکا",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(72f, 108f),
            polygon = poly(26f to 86f, 110f to 70f, 114f to 132f, 66f to 144f, 24f to 124f),
            neighbors = listOf("northwest_territory", "alberta", "kamchatka"),
        ),
        RiskTerritoryDef(
            id = "northwest_territory",
            nameEn = "NW Territory",
            nameFa = "قلمرو شمال‌غربی",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(168f, 98f),
            polygon = poly(112f to 70f, 232f to 62f, 238f to 124f, 116f to 128f),
            neighbors = listOf("alaska", "alberta", "ontario", "greenland"),
        ),
        RiskTerritoryDef(
            id = "greenland",
            nameEn = "Greenland",
            nameFa = "گرینلند",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(312f, 70f),
            polygon = poly(254f to 36f, 360f to 28f, 368f to 82f, 314f to 116f, 260f to 96f),
            neighbors = listOf("northwest_territory", "ontario", "quebec", "iceland"),
        ),
        RiskTerritoryDef(
            id = "alberta",
            nameEn = "Alberta",
            nameFa = "آلبرتا",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(132f, 162f),
            polygon = poly(86f to 134f, 178f to 130f, 180f to 192f, 92f to 194f),
            neighbors = listOf("alaska", "northwest_territory", "ontario", "western_us"),
        ),
        RiskTerritoryDef(
            id = "ontario",
            nameEn = "Ontario",
            nameFa = "انتاریو",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(214f, 164f),
            polygon = poly(180f to 128f, 248f to 126f, 250f to 194f, 182f to 194f),
            neighbors = listOf("northwest_territory", "alberta", "western_us", "eastern_us", "quebec", "greenland"),
        ),
        RiskTerritoryDef(
            id = "quebec",
            nameEn = "Quebec",
            nameFa = "کبک",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(284f, 164f),
            polygon = poly(250f to 126f, 322f to 132f, 316f to 196f, 252f to 194f),
            neighbors = listOf("ontario", "eastern_us", "greenland"),
        ),
        RiskTerritoryDef(
            id = "western_us",
            nameEn = "Western US",
            nameFa = "غرب آمریکا",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(144f, 228f),
            polygon = poly(94f to 196f, 194f to 196f, 192f to 260f, 114f to 258f, 92f to 232f),
            neighbors = listOf("alberta", "ontario", "eastern_us", "central_america"),
        ),
        RiskTerritoryDef(
            id = "eastern_us",
            nameEn = "Eastern US",
            nameFa = "شرق آمریکا",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(234f, 230f),
            polygon = poly(196f to 196f, 286f to 198f, 266f to 262f, 194f to 260f),
            neighbors = listOf("ontario", "quebec", "western_us", "central_america"),
        ),
        RiskTerritoryDef(
            id = "central_america",
            nameEn = "Central America",
            nameFa = "آمریکای مرکزی",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(172f, 294f),
            polygon = poly(126f to 262f, 214f to 262f, 220f to 318f, 166f to 326f, 134f to 298f),
            neighbors = listOf("western_us", "eastern_us", "venezuela"),
        ),

        // ==================== SOUTH AMERICA (4, +2) ====================
        RiskTerritoryDef(
            id = "venezuela",
            nameEn = "Venezuela",
            nameFa = "ونزوئلا",
            continent = RiskContinent.SOUTH_AMERICA,
            center = MapPoint(232f, 354f),
            polygon = poly(186f to 332f, 276f to 332f, 266f to 374f, 196f to 376f),
            neighbors = listOf("central_america", "peru", "brazil"),
        ),
        RiskTerritoryDef(
            id = "peru",
            nameEn = "Peru",
            nameFa = "پرو",
            continent = RiskContinent.SOUTH_AMERICA,
            center = MapPoint(222f, 412f),
            polygon = poly(190f to 378f, 250f to 378f, 246f to 444f, 196f to 438f),
            neighbors = listOf("venezuela", "brazil", "argentina"),
        ),
        RiskTerritoryDef(
            id = "brazil",
            nameEn = "Brazil",
            nameFa = "برزیل",
            continent = RiskContinent.SOUTH_AMERICA,
            center = MapPoint(296f, 404f),
            polygon = poly(252f to 374f, 336f to 370f, 344f to 424f, 298f to 450f, 250f to 440f),
            neighbors = listOf("venezuela", "peru", "argentina", "north_africa"),
        ),
        RiskTerritoryDef(
            id = "argentina",
            nameEn = "Argentina",
            nameFa = "آرژانتین",
            continent = RiskContinent.SOUTH_AMERICA,
            center = MapPoint(252f, 480f),
            polygon = poly(208f to 446f, 292f to 450f, 270f to 516f, 224f to 514f),
            neighbors = listOf("peru", "brazil"),
        ),

        // ==================== EUROPE (7, +5) ====================
        RiskTerritoryDef(
            id = "iceland",
            nameEn = "Iceland",
            nameFa = "ایسلند",
            continent = RiskContinent.EUROPE,
            center = MapPoint(406f, 108f),
            polygon = poly(378f to 90f, 434f to 88f, 436f to 126f, 378f to 124f),
            neighbors = listOf("greenland", "great_britain", "scandinavia"),
        ),
        RiskTerritoryDef(
            id = "scandinavia",
            nameEn = "Scandinavia",
            nameFa = "اسکاندیناوی",
            continent = RiskContinent.EUROPE,
            center = MapPoint(496f, 104f),
            polygon = poly(456f to 66f, 538f to 64f, 536f to 142f, 464f to 138f),
            neighbors = listOf("iceland", "great_britain", "northern_europe", "ukraine"),
        ),
        RiskTerritoryDef(
            id = "great_britain",
            nameEn = "Great Britain",
            nameFa = "بریتانیا",
            continent = RiskContinent.EUROPE,
            center = MapPoint(416f, 170f),
            polygon = poly(386f to 144f, 444f to 144f, 442f to 196f, 386f to 194f),
            neighbors = listOf("iceland", "scandinavia", "northern_europe", "western_europe"),
        ),
        RiskTerritoryDef(
            id = "northern_europe",
            nameEn = "N. Europe",
            nameFa = "اروپای شمالی",
            continent = RiskContinent.EUROPE,
            center = MapPoint(494f, 180f),
            polygon = poly(454f to 150f, 534f to 150f, 536f to 206f, 456f to 206f),
            neighbors = listOf("great_britain", "scandinavia", "ukraine", "southern_europe", "western_europe"),
        ),
        RiskTerritoryDef(
            id = "western_europe",
            nameEn = "W. Europe",
            nameFa = "اروپای غربی",
            continent = RiskContinent.EUROPE,
            center = MapPoint(432f, 238f),
            polygon = poly(394f to 208f, 470f to 208f, 466f to 266f, 396f to 264f),
            neighbors = listOf("great_britain", "northern_europe", "southern_europe", "north_africa"),
        ),
        RiskTerritoryDef(
            id = "southern_europe",
            nameEn = "S. Europe",
            nameFa = "اروپای جنوبی",
            continent = RiskContinent.EUROPE,
            center = MapPoint(512f, 240f),
            polygon = poly(472f to 208f, 550f to 210f, 548f to 266f, 474f to 266f),
            neighbors = listOf("western_europe", "northern_europe", "ukraine", "middle_east", "egypt", "north_africa"),
        ),
        RiskTerritoryDef(
            id = "ukraine",
            nameEn = "Ukraine",
            nameFa = "اوکراین",
            continent = RiskContinent.EUROPE,
            center = MapPoint(578f, 162f),
            polygon = poly(540f to 88f, 616f to 88f, 616f to 230f, 548f to 228f, 538f to 150f),
            neighbors = listOf("scandinavia", "northern_europe", "southern_europe", "ural", "afghanistan", "middle_east"),
        ),

        // ==================== AFRICA (6, +3) ====================
        RiskTerritoryDef(
            id = "north_africa",
            nameEn = "North Africa",
            nameFa = "شمال آفریقا",
            continent = RiskContinent.AFRICA,
            center = MapPoint(456f, 332f),
            polygon = poly(396f to 292f, 504f to 292f, 504f to 368f, 412f to 372f, 392f to 336f),
            neighbors = listOf("brazil", "western_europe", "southern_europe", "egypt", "east_africa", "congo"),
        ),
        RiskTerritoryDef(
            id = "egypt",
            nameEn = "Egypt",
            nameFa = "مصر",
            continent = RiskContinent.AFRICA,
            center = MapPoint(542f, 322f),
            polygon = poly(506f to 292f, 578f to 294f, 576f to 352f, 506f to 352f),
            neighbors = listOf("southern_europe", "middle_east", "east_africa", "north_africa"),
        ),
        RiskTerritoryDef(
            id = "congo",
            nameEn = "Congo",
            nameFa = "کنگو",
            continent = RiskContinent.AFRICA,
            center = MapPoint(500f, 402f),
            polygon = poly(456f to 372f, 538f to 372f, 536f to 430f, 464f to 432f),
            neighbors = listOf("north_africa", "east_africa", "south_africa"),
        ),
        RiskTerritoryDef(
            id = "east_africa",
            nameEn = "East Africa",
            nameFa = "شرق آفریقا",
            continent = RiskContinent.AFRICA,
            center = MapPoint(574f, 394f),
            polygon = poly(540f to 354f, 608f to 362f, 602f to 434f, 540f to 430f),
            neighbors = listOf("egypt", "middle_east", "north_africa", "congo", "south_africa", "madagascar"),
        ),
        RiskTerritoryDef(
            id = "south_africa",
            nameEn = "South Africa",
            nameFa = "آفریقای جنوبی",
            continent = RiskContinent.AFRICA,
            center = MapPoint(528f, 474f),
            polygon = poly(480f to 434f, 576f to 434f, 560f to 512f, 496f to 510f),
            neighbors = listOf("congo", "east_africa", "madagascar"),
        ),
        RiskTerritoryDef(
            id = "madagascar",
            nameEn = "Madagascar",
            nameFa = "ماداگاسکار",
            continent = RiskContinent.AFRICA,
            center = MapPoint(622f, 472f),
            polygon = poly(604f to 440f, 640f to 440f, 636f to 504f, 604f to 502f),
            neighbors = listOf("east_africa", "south_africa"),
        ),

        // ==================== ASIA (12, +7) ====================
        RiskTerritoryDef(
            id = "ural",
            nameEn = "Ural",
            nameFa = "اورال",
            continent = RiskContinent.ASIA,
            center = MapPoint(654f, 126f),
            polygon = poly(618f to 74f, 692f to 74f, 690f to 180f, 618f to 178f),
            neighbors = listOf("ukraine", "siberia", "china", "afghanistan"),
        ),
        RiskTerritoryDef(
            id = "siberia",
            nameEn = "Siberia",
            nameFa = "سیبری",
            continent = RiskContinent.ASIA,
            center = MapPoint(728f, 114f),
            polygon = poly(694f to 62f, 768f to 62f, 764f to 166f, 694f to 166f),
            neighbors = listOf("ural", "yakutsk", "irkutsk", "mongolia", "china"),
        ),
        RiskTerritoryDef(
            id = "yakutsk",
            nameEn = "Yakutsk",
            nameFa = "یاکوتسک",
            continent = RiskContinent.ASIA,
            center = MapPoint(816f, 90f),
            polygon = poly(770f to 58f, 864f to 60f, 858f to 120f, 770f to 118f),
            neighbors = listOf("siberia", "kamchatka", "irkutsk"),
        ),
        RiskTerritoryDef(
            id = "kamchatka",
            nameEn = "Kamchatka",
            nameFa = "کامچاتکا",
            continent = RiskContinent.ASIA,
            center = MapPoint(918f, 104f),
            polygon = poly(866f to 62f, 972f to 74f, 964f to 146f, 872f to 142f),
            neighbors = listOf("yakutsk", "irkutsk", "mongolia", "japan", "alaska"),
        ),
        RiskTerritoryDef(
            id = "irkutsk",
            nameEn = "Irkutsk",
            nameFa = "ایرکوتسک",
            continent = RiskContinent.ASIA,
            center = MapPoint(808f, 152f),
            polygon = poly(766f to 122f, 862f to 124f, 856f to 182f, 766f to 180f),
            neighbors = listOf("siberia", "yakutsk", "kamchatka", "mongolia"),
        ),
        RiskTerritoryDef(
            id = "mongolia",
            nameEn = "Mongolia",
            nameFa = "مغولستان",
            continent = RiskContinent.ASIA,
            center = MapPoint(820f, 208f),
            polygon = poly(766f to 184f, 872f to 184f, 870f to 232f, 768f to 232f),
            neighbors = listOf("siberia", "irkutsk", "kamchatka", "japan", "china"),
        ),
        RiskTerritoryDef(
            id = "japan",
            nameEn = "Japan",
            nameFa = "ژاپن",
            continent = RiskContinent.ASIA,
            center = MapPoint(938f, 212f),
            polygon = poly(910f to 176f, 966f to 178f, 964f to 248f, 912f to 244f),
            neighbors = listOf("kamchatka", "mongolia"),
        ),
        RiskTerritoryDef(
            id = "afghanistan",
            nameEn = "Afghanistan",
            nameFa = "افغانستان",
            continent = RiskContinent.ASIA,
            center = MapPoint(654f, 214f),
            polygon = poly(618f to 180f, 694f to 180f, 694f to 250f, 616f to 248f),
            neighbors = listOf("ukraine", "ural", "china", "india", "middle_east"),
        ),
        RiskTerritoryDef(
            id = "china",
            nameEn = "China",
            nameFa = "چین",
            continent = RiskContinent.ASIA,
            center = MapPoint(784f, 266f),
            polygon = poly(698f to 234f, 864f to 234f, 864f to 300f, 738f to 300f, 698f to 272f),
            neighbors = listOf("ural", "siberia", "mongolia", "afghanistan", "india", "siam"),
        ),
        RiskTerritoryDef(
            id = "middle_east",
            nameEn = "Middle East",
            nameFa = "خاورمیانه",
            continent = RiskContinent.ASIA,
            center = MapPoint(618f, 294f),
            polygon = poly(576f to 252f, 666f to 252f, 664f to 336f, 582f to 338f),
            neighbors = listOf("ukraine", "southern_europe", "egypt", "east_africa", "afghanistan", "india"),
        ),
        RiskTerritoryDef(
            id = "india",
            nameEn = "India",
            nameFa = "هند",
            continent = RiskContinent.ASIA,
            center = MapPoint(706f, 314f),
            polygon = poly(668f to 274f, 746f to 278f, 738f to 356f, 682f to 356f),
            neighbors = listOf("middle_east", "afghanistan", "china", "siam"),
        ),
        RiskTerritoryDef(
            id = "siam",
            nameEn = "Siam",
            nameFa = "سیام",
            continent = RiskContinent.ASIA,
            center = MapPoint(784f, 332f),
            polygon = poly(748f to 302f, 828f to 304f, 822f to 362f, 750f to 360f),
            neighbors = listOf("india", "china", "indonesia"),
        ),

        // ==================== AUSTRALIA (4, +2) ====================
        RiskTerritoryDef(
            id = "indonesia",
            nameEn = "Indonesia",
            nameFa = "اندونزی",
            continent = RiskContinent.AUSTRALIA,
            center = MapPoint(796f, 408f),
            polygon = poly(752f to 384f, 840f to 386f, 838f to 432f, 754f to 430f),
            neighbors = listOf("siam", "new_guinea", "western_australia"),
        ),
        RiskTerritoryDef(
            id = "new_guinea",
            nameEn = "New Guinea",
            nameFa = "گینه نو",
            continent = RiskContinent.AUSTRALIA,
            center = MapPoint(904f, 402f),
            polygon = poly(862f to 380f, 948f to 382f, 946f to 424f, 864f to 422f),
            neighbors = listOf("indonesia", "western_australia", "eastern_australia"),
        ),
        RiskTerritoryDef(
            id = "western_australia",
            nameEn = "W. Australia",
            nameFa = "غرب استرالیا",
            continent = RiskContinent.AUSTRALIA,
            center = MapPoint(834f, 480f),
            polygon = poly(782f to 448f, 878f to 448f, 876f to 514f, 786f to 512f),
            neighbors = listOf("indonesia", "new_guinea", "eastern_australia"),
        ),
        RiskTerritoryDef(
            id = "eastern_australia",
            nameEn = "E. Australia",
            nameFa = "شرق استرالیا",
            continent = RiskContinent.AUSTRALIA,
            center = MapPoint(922f, 480f),
            polygon = poly(880f to 448f, 964f to 448f, 956f to 514f, 880f to 514f),
            neighbors = listOf("new_guinea", "western_australia"),
        ),
    )

    val byId: Map<String, RiskTerritoryDef> = territories.associateBy { it.id }

    val territoriesByContinent: Map<RiskContinent, List<RiskTerritoryDef>> =
        territories.groupBy { it.continent }

    val seaLanes: List<SeaLaneDef> = listOf(
        SeaLaneDef("alaska", "kamchatka", isWrapAround = true),
        SeaLaneDef("greenland", "iceland"),
        SeaLaneDef("iceland", "great_britain"),
        SeaLaneDef("iceland", "scandinavia"),
        SeaLaneDef("great_britain", "scandinavia"),
        SeaLaneDef("great_britain", "northern_europe"),
        SeaLaneDef("great_britain", "western_europe"),
        SeaLaneDef("western_europe", "north_africa"),
        SeaLaneDef("southern_europe", "north_africa"),
        SeaLaneDef("southern_europe", "egypt"),
        SeaLaneDef("brazil", "north_africa"),
        SeaLaneDef("east_africa", "madagascar"),
        SeaLaneDef("south_africa", "madagascar"),
        SeaLaneDef("siam", "indonesia"),
        SeaLaneDef("indonesia", "new_guinea"),
        SeaLaneDef("indonesia", "western_australia"),
        SeaLaneDef("new_guinea", "western_australia"),
        SeaLaneDef("new_guinea", "eastern_australia"),
        SeaLaneDef("japan", "kamchatka"),
        SeaLaneDef("japan", "mongolia"),
    )

    fun areNeighbors(a: String, b: String): Boolean =
        byId[a]?.neighbors?.contains(b) == true

    /**
     * Builds the classic 44-card Risk deck: 42 territory cards evenly distributed across
     * Infantry / Cavalry / Artillery (14 each) + 2 Wild cards.
     */
    fun buildStandardCardDeck(): List<RiskCard> {
        val types = listOf(RiskCardType.INFANTRY, RiskCardType.CAVALRY, RiskCardType.ARTILLERY)
        val territoryCards = territories.mapIndexed { idx, t ->
            RiskCard(
                id = "card_${t.id}",
                territoryId = t.id,
                type = types[idx % types.size].name,
            )
        }
        val wilds = listOf(
            RiskCard(id = "card_wild_1", territoryId = null, type = RiskCardType.WILD.name),
            RiskCard(id = "card_wild_2", territoryId = null, type = RiskCardType.WILD.name),
        )
        return territoryCards + wilds
    }

    /**
     * Classic Risk Secret Mission deck (10 rich, well-balanced secret objectives).
     */
    val secretMissions: List<RiskSecretMissionDef> = listOf(
        RiskSecretMissionDef(
            id = "mission_na_af",
            kind = RiskMissionKind.CONQUER_TWO_CONTINENTS,
            titleEn = "Atlantic Hegemony",
            titleFa = "سلطه اقیانوس اطلس",
            descEn = "Conquer all of North America and Africa.",
            descFa = "کل آمریکای شمالی و آفریقا را فتح کنید.",
            requiredContinents = listOf(RiskContinent.NORTH_AMERICA, RiskContinent.AFRICA),
        ),
        RiskSecretMissionDef(
            id = "mission_na_au",
            kind = RiskMissionKind.CONQUER_TWO_CONTINENTS,
            titleEn = "Pacific Empire",
            titleFa = "امپراتوری اقیانوس آرام",
            descEn = "Conquer all of North America and Australia.",
            descFa = "کل آمریکای شمالی و استرالیا را فتح کنید.",
            requiredContinents = listOf(RiskContinent.NORTH_AMERICA, RiskContinent.AUSTRALIA),
        ),
        RiskSecretMissionDef(
            id = "mission_as_sa",
            kind = RiskMissionKind.CONQUER_TWO_CONTINENTS,
            titleEn = "Silk & Jungle",
            titleFa = "جاده ابریشم و آمازون",
            descEn = "Conquer all of Asia and South America.",
            descFa = "کل آسیا و آمریکای جنوبی را فتح کنید.",
            requiredContinents = listOf(RiskContinent.ASIA, RiskContinent.SOUTH_AMERICA),
        ),
        RiskSecretMissionDef(
            id = "mission_as_af",
            kind = RiskMissionKind.CONQUER_TWO_CONTINENTS,
            titleEn = "Old World Crown",
            titleFa = "تاج دنیای کهن",
            descEn = "Conquer all of Asia and Africa.",
            descFa = "کل آسیا و آفریقا را فتح کنید.",
            requiredContinents = listOf(RiskContinent.ASIA, RiskContinent.AFRICA),
        ),
        RiskSecretMissionDef(
            id = "mission_eu_sa_plus",
            kind = RiskMissionKind.CONQUER_TWO_CONTINENTS_PLUS_THIRD,
            titleEn = "Tri-Continental Marshal",
            titleFa = "مارشال سه قاره",
            descEn = "Conquer Europe, South America, and any 1 additional continent.",
            descFa = "اروپا، آمریکای جنوبی و ۱ قاره دیگر به انتخاب خود را فتح کنید.",
            requiredContinents = listOf(RiskContinent.EUROPE, RiskContinent.SOUTH_AMERICA),
        ),
        RiskSecretMissionDef(
            id = "mission_eu_au_plus",
            kind = RiskMissionKind.CONQUER_TWO_CONTINENTS_PLUS_THIRD,
            titleEn = "Imperial Armada",
            titleFa = "ناوگان امپراتوری",
            descEn = "Conquer Europe, Australia, and any 1 additional continent.",
            descFa = "اروپا، استرالیا و ۱ قاره دیگر به انتخاب خود را فتح کنید.",
            requiredContinents = listOf(RiskContinent.EUROPE, RiskContinent.AUSTRALIA),
        ),
        RiskSecretMissionDef(
            id = "mission_24_territories",
            kind = RiskMissionKind.CONTROL_24_TERRITORIES,
            titleEn = "Grand Expansion",
            titleFa = "گسترش بزرگ",
            descEn = "Control at least 24 territories anywhere on the world map.",
            descFa = "حداقل ۲۴ سرزمین را در سراسر نقشه جهان تحت کنترل بگیرید.",
        ),
        RiskSecretMissionDef(
            id = "mission_18_two_armies",
            kind = RiskMissionKind.CONTROL_18_WITH_TWO_ARMIES,
            titleEn = "Iron Garrison",
            titleFa = "پادگان آهنین",
            descEn = "Control at least 18 territories with 2 or more armies in each.",
            descFa = "حداقل ۱۸ سرزمین را با حداقل ۲ سرباز در هر کدام در اختیار بگیرید.",
        ),
        RiskSecretMissionDef(
            id = "mission_elim_0",
            kind = RiskMissionKind.ELIMINATE_TARGET_OR_24,
            titleEn = "Eliminate Crimson",
            titleFa = "حذف ارتش سرخ",
            descEn = "Eliminate the Crimson army (or control 24 territories if you are Crimson or someone else eliminates them).",
            descFa = "ارتش سرخ را حذف کنید (یا اگر خودتان سرخ هستید ۲۴ سرزمین تصاحب کنید).",
            targetColorIndex = 0,
        ),
        RiskSecretMissionDef(
            id = "mission_elim_1",
            kind = RiskMissionKind.ELIMINATE_TARGET_OR_24,
            titleEn = "Eliminate Jade",
            titleFa = "حذف ارتش یشمی",
            descEn = "Eliminate the Imperial Jade army (or control 24 territories if you are Jade or someone else eliminates them).",
            descFa = "ارتش یشمی را حذف کنید (یا اگر خودتان یشمی هستید ۲۴ سرزمین تصاحب کنید).",
            targetColorIndex = 1,
        ),
    )

    val missionById: Map<String, RiskSecretMissionDef> = secretMissions.associateBy { it.id }
}
