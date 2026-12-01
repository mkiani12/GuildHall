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
 * Features realistic multi-vertex real-world coastlines, peninsulas, bays, and islands
 * matching the physical Risk tabletop board game, along with exact classic neighbor symmetries,
 * sea-lane bridges (including Alaska <-> Kamchatka Pacific wrap-around), the 44-card deck,
 * and 10 Secret Missions.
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
            center = MapPoint(66f, 102f),
            polygon = poly(
                18f to 96f, 34f to 78f, 64f to 66f, 108f to 68f,
                108f to 132f, 88f to 134f, 70f to 124f, 48f to 142f,
                26f to 146f, 36f to 126f, 16f to 114f,
            ),
            neighbors = listOf("northwest_territory", "alberta", "kamchatka"),
        ),
        RiskTerritoryDef(
            id = "northwest_territory",
            nameEn = "NW Territory",
            nameFa = "قلمرو شمال‌غربی",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(168f, 98f),
            polygon = poly(
                108f to 68f, 140f to 58f, 178f to 54f, 214f to 64f,
                244f to 62f, 250f to 84f, 224f to 96f, 226f to 118f,
                188f to 126f, 108f to 132f,
            ),
            neighbors = listOf("alaska", "alberta", "ontario", "greenland"),
        ),
        RiskTerritoryDef(
            id = "greenland",
            nameEn = "Greenland",
            nameFa = "گرینلند",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(312f, 66f),
            polygon = poly(
                266f to 42f, 294f to 26f, 336f to 22f, 366f to 36f,
                364f to 62f, 342f to 90f, 318f to 116f, 296f to 112f,
                278f to 88f, 260f to 68f,
            ),
            neighbors = listOf("northwest_territory", "ontario", "quebec", "iceland"),
        ),
        RiskTerritoryDef(
            id = "alberta",
            nameEn = "Alberta",
            nameFa = "آلبرتا",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(132f, 162f),
            polygon = poly(
                108f to 132f, 188f to 126f, 184f to 192f,
                102f to 192f, 90f to 176f, 84f to 152f, 88f to 134f,
            ),
            neighbors = listOf("alaska", "northwest_territory", "ontario", "western_us"),
        ),
        RiskTerritoryDef(
            id = "ontario",
            nameEn = "Ontario",
            nameFa = "انتاریو",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(216f, 164f),
            polygon = poly(
                188f to 126f, 226f to 118f, 238f to 136f, 252f to 144f,
                250f to 190f, 224f to 194f, 184f to 192f,
            ),
            neighbors = listOf("northwest_territory", "alberta", "western_us", "eastern_us", "quebec", "greenland"),
        ),
        RiskTerritoryDef(
            id = "quebec",
            nameEn = "Quebec",
            nameFa = "کبک",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(280f, 162f),
            polygon = poly(
                252f to 144f, 264f to 122f, 294f to 124f, 320f to 140f,
                326f to 164f, 304f to 178f, 294f to 196f, 250f to 190f,
            ),
            neighbors = listOf("ontario", "eastern_us", "greenland"),
        ),
        RiskTerritoryDef(
            id = "western_us",
            nameEn = "Western US",
            nameFa = "غرب آمریکا",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(144f, 224f),
            polygon = poly(
                102f to 192f, 184f to 192f, 198f to 194f, 194f to 256f,
                156f to 258f, 122f to 256f, 102f to 240f, 94f to 216f,
            ),
            neighbors = listOf("alberta", "ontario", "eastern_us", "central_america"),
        ),
        RiskTerritoryDef(
            id = "eastern_us",
            nameEn = "Eastern US",
            nameFa = "شرق آمریکا",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(234f, 226f),
            polygon = poly(
                198f to 194f, 250f to 190f, 294f to 196f, 282f to 218f,
                268f to 240f, 256f to 268f, 244f to 268f, 242f to 252f,
                218f to 252f, 194f to 256f,
            ),
            neighbors = listOf("ontario", "quebec", "western_us", "central_america"),
        ),
        RiskTerritoryDef(
            id = "central_america",
            nameEn = "Central America",
            nameFa = "آمریکای مرکزی",
            continent = RiskContinent.NORTH_AMERICA,
            center = MapPoint(168f, 288f),
            polygon = poly(
                122f to 256f, 194f to 256f, 218f to 252f, 200f to 274f,
                202f to 286f, 204f to 300f, 218f to 316f, 224f to 328f,
                204f to 330f, 182f to 316f, 152f to 304f, 128f to 284f,
                118f to 266f,
            ),
            neighbors = listOf("western_us", "eastern_us", "venezuela"),
        ),

        // ==================== SOUTH AMERICA (4, +2) ====================
        RiskTerritoryDef(
            id = "venezuela",
            nameEn = "Venezuela",
            nameFa = "ونزوئلا",
            continent = RiskContinent.SOUTH_AMERICA,
            center = MapPoint(234f, 352f),
            polygon = poly(
                204f to 330f, 224f to 328f, 252f to 328f, 280f to 340f,
                286f to 356f, 260f to 368f, 230f to 372f, 198f to 368f,
                194f to 348f,
            ),
            neighbors = listOf("central_america", "peru", "brazil"),
        ),
        RiskTerritoryDef(
            id = "peru",
            nameEn = "Peru",
            nameFa = "پرو",
            continent = RiskContinent.SOUTH_AMERICA,
            center = MapPoint(224f, 408f),
            polygon = poly(
                198f to 368f, 230f to 372f, 248f to 386f, 258f to 414f,
                252f to 440f, 220f to 442f, 204f to 424f, 190f to 396f,
            ),
            neighbors = listOf("venezuela", "brazil", "argentina"),
        ),
        RiskTerritoryDef(
            id = "brazil",
            nameEn = "Brazil",
            nameFa = "برزیل",
            continent = RiskContinent.SOUTH_AMERICA,
            center = MapPoint(296f, 402f),
            polygon = poly(
                230f to 372f, 260f to 368f, 286f to 356f, 314f to 366f,
                342f to 382f, 348f to 404f, 332f to 428f, 306f to 446f,
                282f to 454f, 252f to 440f, 258f to 414f, 248f to 386f,
            ),
            neighbors = listOf("venezuela", "peru", "argentina", "north_africa"),
        ),
        RiskTerritoryDef(
            id = "argentina",
            nameEn = "Argentina",
            nameFa = "آرژانتین",
            continent = RiskContinent.SOUTH_AMERICA,
            center = MapPoint(254f, 478f),
            polygon = poly(
                220f to 442f, 252f to 440f, 282f to 454f, 286f to 474f,
                268f to 500f, 254f to 522f, 238f to 520f, 226f to 494f,
                218f to 466f,
            ),
            neighbors = listOf("peru", "brazil"),
        ),

        // ==================== EUROPE (7, +5) ====================
        RiskTerritoryDef(
            id = "iceland",
            nameEn = "Iceland",
            nameFa = "ایسلند",
            continent = RiskContinent.EUROPE,
            center = MapPoint(406f, 102f),
            polygon = poly(
                384f to 96f, 400f to 84f, 424f to 86f, 434f to 100f,
                424f to 116f, 398f to 118f, 382f to 110f,
            ),
            neighbors = listOf("greenland", "great_britain", "scandinavia"),
        ),
        RiskTerritoryDef(
            id = "scandinavia",
            nameEn = "Scandinavia",
            nameFa = "اسکاندیناوی",
            continent = RiskContinent.EUROPE,
            center = MapPoint(496f, 102f),
            polygon = poly(
                460f to 116f, 464f to 92f, 482f to 68f, 514f to 58f,
                542f to 66f, 546f to 94f, 536f to 124f, 520f to 132f,
                506f to 114f, 496f to 136f, 476f to 138f, 464f to 128f,
            ),
            neighbors = listOf("iceland", "great_britain", "northern_europe", "ukraine"),
        ),
        RiskTerritoryDef(
            id = "great_britain",
            nameEn = "Great Britain",
            nameFa = "بریتانیا",
            continent = RiskContinent.EUROPE,
            center = MapPoint(416f, 168f),
            polygon = poly(
                404f to 138f, 422f to 136f, 432f to 156f, 438f to 180f,
                432f to 194f, 404f to 194f, 394f to 182f, 400f to 160f,
            ),
            neighbors = listOf("iceland", "scandinavia", "northern_europe", "western_europe"),
        ),
        RiskTerritoryDef(
            id = "northern_europe",
            nameEn = "N. Europe",
            nameFa = "اروپای شمالی",
            continent = RiskContinent.EUROPE,
            center = MapPoint(492f, 178f),
            polygon = poly(
                454f to 166f, 476f to 152f, 510f to 150f, 538f to 154f,
                542f to 198f, 502f to 206f, 464f to 204f, 448f to 188f,
            ),
            neighbors = listOf("great_britain", "scandinavia", "ukraine", "southern_europe", "western_europe"),
        ),
        RiskTerritoryDef(
            id = "western_europe",
            nameEn = "W. Europe",
            nameFa = "اروپای غربی",
            continent = RiskContinent.EUROPE,
            center = MapPoint(432f, 232f),
            polygon = poly(
                420f to 202f, 448f to 188f, 464f to 204f, 470f to 234f,
                450f to 252f, 432f to 268f, 404f to 268f, 396f to 246f,
                412f to 232f, 406f to 216f,
            ),
            neighbors = listOf("great_britain", "northern_europe", "southern_europe", "north_africa"),
        ),
        RiskTerritoryDef(
            id = "southern_europe",
            nameEn = "S. Europe",
            nameFa = "اروپای جنوبی",
            continent = RiskContinent.EUROPE,
            center = MapPoint(512f, 232f),
            polygon = poly(
                464f to 204f, 502f to 206f, 542f to 198f, 558f to 224f,
                554f to 254f, 536f to 266f, 522f to 252f, 514f to 268f,
                500f to 262f, 492f to 242f, 470f to 234f,
            ),
            neighbors = listOf("western_europe", "northern_europe", "ukraine", "middle_east", "egypt", "north_africa"),
        ),
        RiskTerritoryDef(
            id = "ukraine",
            nameEn = "Ukraine",
            nameFa = "اوکراین",
            continent = RiskContinent.EUROPE,
            center = MapPoint(580f, 154f),
            polygon = poly(
                542f to 66f, 578f to 68f, 616f to 76f, 618f to 176f,
                614f to 228f, 580f to 236f, 558f to 224f, 542f to 198f,
                538f to 154f, 536f to 124f, 546f to 94f,
            ),
            neighbors = listOf("scandinavia", "northern_europe", "southern_europe", "ural", "afghanistan", "middle_east"),
        ),

        // ==================== AFRICA (6, +3) ====================
        RiskTerritoryDef(
            id = "north_africa",
            nameEn = "North Africa",
            nameFa = "شمال آفریقا",
            continent = RiskContinent.AFRICA,
            center = MapPoint(452f, 330f),
            polygon = poly(
                412f to 288f, 456f to 282f, 504f to 292f, 506f to 350f,
                492f to 372f, 456f to 374f, 424f to 372f, 396f to 354f,
                388f to 326f, 396f to 302f,
            ),
            neighbors = listOf("brazil", "western_europe", "southern_europe", "egypt", "east_africa", "congo"),
        ),
        RiskTerritoryDef(
            id = "egypt",
            nameEn = "Egypt",
            nameFa = "مصر",
            continent = RiskContinent.AFRICA,
            center = MapPoint(540f, 320f),
            polygon = poly(
                504f to 292f, 558f to 292f, 574f to 306f, 582f to 342f,
                542f to 354f, 506f to 350f,
            ),
            neighbors = listOf("southern_europe", "middle_east", "east_africa", "north_africa"),
        ),
        RiskTerritoryDef(
            id = "congo",
            nameEn = "Congo",
            nameFa = "کنگو",
            continent = RiskContinent.AFRICA,
            center = MapPoint(500f, 400f),
            polygon = poly(
                456f to 374f, 492f to 372f, 538f to 372f, 540f to 430f,
                478f to 434f, 464f to 406f,
            ),
            neighbors = listOf("north_africa", "east_africa", "south_africa"),
        ),
        RiskTerritoryDef(
            id = "east_africa",
            nameEn = "East Africa",
            nameFa = "شرق آفریقا",
            continent = RiskContinent.AFRICA,
            center = MapPoint(574f, 390f),
            polygon = poly(
                506f to 350f, 542f to 354f, 582f to 342f, 600f to 362f,
                622f to 368f, 608f to 402f, 592f to 436f, 540f to 430f,
                538f to 372f, 492f to 372f,
            ),
            neighbors = listOf("egypt", "middle_east", "north_africa", "congo", "south_africa", "madagascar"),
        ),
        RiskTerritoryDef(
            id = "south_africa",
            nameEn = "South Africa",
            nameFa = "آفریقای جنوبی",
            continent = RiskContinent.AFRICA,
            center = MapPoint(528f, 472f),
            polygon = poly(
                478f to 434f, 540f to 430f, 592f to 436f, 578f to 476f,
                554f to 508f, 524f to 516f, 502f to 504f, 486f to 472f,
            ),
            neighbors = listOf("congo", "east_africa", "madagascar"),
        ),
        RiskTerritoryDef(
            id = "madagascar",
            nameEn = "Madagascar",
            nameFa = "ماداگاسکار",
            continent = RiskContinent.AFRICA,
            center = MapPoint(622f, 468f),
            polygon = poly(
                624f to 436f, 638f to 444f, 634f to 474f, 622f to 502f,
                608f to 498f, 610f to 468f,
            ),
            neighbors = listOf("east_africa", "south_africa"),
        ),

        // ==================== ASIA (12, +7) ====================
        RiskTerritoryDef(
            id = "ural",
            nameEn = "Ural",
            nameFa = "اورال",
            continent = RiskContinent.ASIA,
            center = MapPoint(654f, 126f),
            polygon = poly(
                616f to 76f, 650f to 62f, 692f to 68f, 696f to 166f,
                692f to 180f, 618f to 176f,
            ),
            neighbors = listOf("ukraine", "siberia", "china", "afghanistan"),
        ),
        RiskTerritoryDef(
            id = "siberia",
            nameEn = "Siberia",
            nameFa = "سیبری",
            continent = RiskContinent.ASIA,
            center = MapPoint(730f, 114f),
            polygon = poly(
                692f to 68f, 730f to 52f, 772f to 58f, 766f to 122f,
                764f to 180f, 738f to 204f, 696f to 166f,
            ),
            neighbors = listOf("ural", "yakutsk", "irkutsk", "mongolia", "china"),
        ),
        RiskTerritoryDef(
            id = "yakutsk",
            nameEn = "Yakutsk",
            nameFa = "یاکوتسک",
            continent = RiskContinent.ASIA,
            center = MapPoint(816f, 88f),
            polygon = poly(
                772f to 58f, 822f to 52f, 868f to 60f, 862f to 120f,
                766f to 122f,
            ),
            neighbors = listOf("siberia", "kamchatka", "irkutsk"),
        ),
        RiskTerritoryDef(
            id = "kamchatka",
            nameEn = "Kamchatka",
            nameFa = "کامچاتکا",
            continent = RiskContinent.ASIA,
            center = MapPoint(914f, 102f),
            polygon = poly(
                868f to 60f, 922f to 62f, 976f to 74f, 972f to 104f,
                944f to 118f, 938f to 156f, 920f to 158f, 906f to 132f,
                884f to 148f, 862f to 120f,
            ),
            neighbors = listOf("yakutsk", "irkutsk", "mongolia", "japan", "alaska"),
        ),
        RiskTerritoryDef(
            id = "irkutsk",
            nameEn = "Irkutsk",
            nameFa = "ایرکوتسک",
            continent = RiskContinent.ASIA,
            center = MapPoint(812f, 152f),
            polygon = poly(
                766f to 122f, 862f to 120f, 884f to 148f, 868f to 180f,
                764f to 180f,
            ),
            neighbors = listOf("siberia", "yakutsk", "kamchatka", "mongolia"),
        ),
        RiskTerritoryDef(
            id = "mongolia",
            nameEn = "Mongolia",
            nameFa = "مغولستان",
            continent = RiskContinent.ASIA,
            center = MapPoint(820f, 206f),
            polygon = poly(
                764f to 180f, 868f to 180f, 888f to 198f, 878f to 228f,
                848f to 234f, 756f to 232f, 738f to 204f,
            ),
            neighbors = listOf("siberia", "irkutsk", "kamchatka", "japan", "china"),
        ),
        RiskTerritoryDef(
            id = "japan",
            nameEn = "Japan",
            nameFa = "ژاپن",
            continent = RiskContinent.ASIA,
            center = MapPoint(938f, 212f),
            polygon = poly(
                934f to 172f, 954f to 180f, 958f to 204f, 946f to 234f,
                920f to 248f, 908f to 238f, 928f to 216f, 926f to 190f,
            ),
            neighbors = listOf("kamchatka", "mongolia"),
        ),
        RiskTerritoryDef(
            id = "afghanistan",
            nameEn = "Afghanistan",
            nameFa = "افغانستان",
            continent = RiskContinent.ASIA,
            center = MapPoint(658f, 214f),
            polygon = poly(
                618f to 176f, 692f to 180f, 710f to 214f, 696f to 252f,
                656f to 254f, 614f to 228f,
            ),
            neighbors = listOf("ukraine", "ural", "china", "india", "middle_east"),
        ),
        RiskTerritoryDef(
            id = "china",
            nameEn = "China",
            nameFa = "چین",
            continent = RiskContinent.ASIA,
            center = MapPoint(790f, 266f),
            polygon = poly(
                696f to 166f, 738f to 204f, 756f to 232f, 848f to 234f,
                874f to 248f, 876f to 278f, 848f to 304f, 804f to 306f,
                746f to 298f, 714f to 278f, 696f to 252f, 710f to 214f,
                692f to 180f,
            ),
            neighbors = listOf("ural", "siberia", "mongolia", "afghanistan", "india", "siam"),
        ),
        RiskTerritoryDef(
            id = "middle_east",
            nameEn = "Middle East",
            nameFa = "خاورمیانه",
            continent = RiskContinent.ASIA,
            center = MapPoint(618f, 290f),
            polygon = poly(
                558f to 224f, 580f to 236f, 614f to 228f, 656f to 254f,
                674f to 282f, 656f to 318f, 628f to 344f, 602f to 338f,
                584f to 302f, 574f to 274f, 554f to 254f,
            ),
            neighbors = listOf("ukraine", "southern_europe", "egypt", "east_africa", "afghanistan", "india"),
        ),
        RiskTerritoryDef(
            id = "india",
            nameEn = "India",
            nameFa = "هند",
            continent = RiskContinent.ASIA,
            center = MapPoint(708f, 310f),
            polygon = poly(
                656f to 254f, 696f to 252f, 714f to 278f, 746f to 298f,
                736f to 332f, 712f to 372f, 698f to 370f, 682f to 326f,
                674f to 282f,
            ),
            neighbors = listOf("middle_east", "afghanistan", "china", "siam"),
        ),
        RiskTerritoryDef(
            id = "siam",
            nameEn = "Siam",
            nameFa = "سیام",
            continent = RiskContinent.ASIA,
            center = MapPoint(784f, 326f),
            polygon = poly(
                746f to 298f, 804f to 306f, 824f to 330f, 816f to 356f,
                792f to 354f, 788f to 378f, 774f to 378f, 766f to 344f,
                736f to 332f,
            ),
            neighbors = listOf("india", "china", "indonesia"),
        ),

        // ==================== AUSTRALIA (4, +2) ====================
        RiskTerritoryDef(
            id = "indonesia",
            nameEn = "Indonesia",
            nameFa = "اندونزی",
            continent = RiskContinent.AUSTRALIA,
            center = MapPoint(796f, 408f),
            polygon = poly(
                754f to 386f, 776f to 386f, 804f to 396f, 838f to 392f,
                848f to 412f, 828f to 428f, 788f to 432f, 760f to 416f,
            ),
            neighbors = listOf("siam", "new_guinea", "western_australia"),
        ),
        RiskTerritoryDef(
            id = "new_guinea",
            nameEn = "New Guinea",
            nameFa = "گینه نو",
            continent = RiskContinent.AUSTRALIA,
            center = MapPoint(904f, 400f),
            polygon = poly(
                862f to 388f, 888f to 378f, 922f to 386f, 954f to 404f,
                944f to 420f, 910f to 416f, 872f to 410f,
            ),
            neighbors = listOf("indonesia", "western_australia", "eastern_australia"),
        ),
        RiskTerritoryDef(
            id = "western_australia",
            nameEn = "W. Australia",
            nameFa = "غرب استرالیا",
            continent = RiskContinent.AUSTRALIA,
            center = MapPoint(838f, 476f),
            polygon = poly(
                812f to 444f, 856f to 438f, 880f to 444f, 880f to 506f,
                852f to 500f, 822f to 512f, 792f to 506f, 786f to 478f,
                796f to 456f,
            ),
            neighbors = listOf("indonesia", "new_guinea", "eastern_australia"),
        ),
        RiskTerritoryDef(
            id = "eastern_australia",
            nameEn = "E. Australia",
            nameFa = "شرق استرالیا",
            continent = RiskContinent.AUSTRALIA,
            center = MapPoint(922f, 476f),
            polygon = poly(
                880f to 444f, 902f to 446f, 916f to 428f, 930f to 444f,
                954f to 466f, 962f to 494f, 944f to 518f, 916f to 522f,
                894f to 512f, 880f to 506f,
            ),
            neighbors = listOf("new_guinea", "western_australia"),
        ),
    )

    val byId: Map<String, RiskTerritoryDef> = territories.associateBy { it.id }

    val territoriesByContinent: Map<RiskContinent, List<RiskTerritoryDef>> =
        territories.groupBy { it.continent }

    val seaLanes: List<SeaLaneDef> = listOf(
        SeaLaneDef("alaska", "kamchatka", isWrapAround = true),
        SeaLaneDef("greenland", "northwest_territory"),
        SeaLaneDef("greenland", "ontario"),
        SeaLaneDef("greenland", "quebec"),
        SeaLaneDef("greenland", "iceland"),
        SeaLaneDef("iceland", "great_britain"),
        SeaLaneDef("iceland", "scandinavia"),
        SeaLaneDef("great_britain", "scandinavia"),
        SeaLaneDef("great_britain", "northern_europe"),
        SeaLaneDef("great_britain", "western_europe"),
        SeaLaneDef("northern_europe", "scandinavia"),
        SeaLaneDef("western_europe", "north_africa"),
        SeaLaneDef("southern_europe", "north_africa"),
        SeaLaneDef("southern_europe", "egypt"),
        SeaLaneDef("egypt", "middle_east"),
        SeaLaneDef("east_africa", "middle_east"),
        SeaLaneDef("brazil", "north_africa"),
        SeaLaneDef("east_africa", "madagascar"),
        SeaLaneDef("south_africa", "madagascar"),
        SeaLaneDef("siam", "indonesia"),
        SeaLaneDef("indonesia", "new_guinea"),
        SeaLaneDef("indonesia", "western_australia"),
        SeaLaneDef("new_guinea", "western_australia"),
        SeaLaneDef("new_guinea", "eastern_australia"),
        SeaLaneDef("kamchatka", "mongolia"),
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
                stars = 1,
            )
        }
        val wilds = listOf(
            RiskCard(id = "card_wild_1", territoryId = null, type = RiskCardType.WILD.name, stars = 1),
            RiskCard(id = "card_wild_2", territoryId = null, type = RiskCardType.WILD.name, stars = 1),
        )
        return territoryCards + wilds
    }

    /**
     * 14 iconic territories across all 6 continents that carry 2 Stars in the official
     * 2008 Risk Revised Edition 42-card deck (remaining 28 territories carry 1 Star).
     */
    val revisedTwoStarTerritoryIds: Set<String> = setOf(
        // North America (3)
        "eastern_us", "western_us", "ontario",
        // South America (1)
        "brazil",
        // Europe (3)
        "great_britain", "western_europe", "ukraine",
        // Africa (2)
        "egypt", "south_africa",
        // Asia (4)
        "china", "india", "japan", "middle_east",
        // Australia (1)
        "eastern_australia",
    )

    /**
     * Official 2008 Risk Revised Edition 42-card Star deck:
     * 14 territories with 2★ and 28 territories with 1★ (no Wild cards).
     */
    fun buildRevisedStarCardDeck(): List<RiskCard> {
        val types = listOf(RiskCardType.INFANTRY, RiskCardType.CAVALRY, RiskCardType.ARTILLERY)
        return territories.mapIndexed { idx, t ->
            RiskCard(
                id = "star_${t.id}",
                territoryId = t.id,
                type = types[idx % types.size].name,
                stars = if (t.id in revisedTwoStarTerritoryIds) 2 else 1,
            )
        }
    }

    /**
     * Places 12 balanced Cities across all 6 continents (3 NA, 1 SA, 2 EU, 2 AF, 3 AS, 1 AU)
     * matching the 2008 Risk Revised Edition board setup.
     */
    fun pickBalancedRevisedCities(random: kotlin.random.Random = kotlin.random.Random.Default): List<String> {
        val countsByContinent = mapOf(
            RiskContinent.NORTH_AMERICA to 3,
            RiskContinent.SOUTH_AMERICA to 1,
            RiskContinent.EUROPE to 2,
            RiskContinent.AFRICA to 2,
            RiskContinent.ASIA to 3,
            RiskContinent.AUSTRALIA to 1,
        )
        val picked = mutableListOf<String>()
        for ((continent, count) in countsByContinent) {
            val pool = territoriesByContinent[continent].orEmpty().map { it.id }.shuffled(random)
            picked.addAll(pool.take(count))
        }
        return picked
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
