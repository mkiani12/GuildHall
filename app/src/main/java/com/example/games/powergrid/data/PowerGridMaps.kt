package com.example.games.powergrid.data

import com.example.games.powergrid.model.PowerGridCity
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridMapPack
import com.example.games.powergrid.model.PowerGridMapRules
import com.example.games.powergrid.model.PowerGridMapSpec
import com.example.games.powergrid.model.PowerGridRegion

/**
 * Data-driven catalog for all twenty official Power Grid maps (base USA/Germany plus the nine
 * two-map expansion boards). Each map declares five regions, twenty real cities, network groups,
 * and a [PowerGridMapRules] manifest consumed by the engine and UI.
 */
object PowerGridMapCatalog {
    private val anchors = listOf(
        0.21f to 0.22f,
        0.77f to 0.20f,
        0.50f to 0.48f,
        0.22f to 0.78f,
        0.79f to 0.76f,
    )
    private val offsets = listOf(
        -0.088f to -0.068f,
        0.088f to -0.068f,
        -0.088f to 0.072f,
        0.088f to 0.072f,
    )

    private fun build(
        map: PowerGridMap,
        regionsRaw: String,
        citiesRaw: String,
        rules: PowerGridMapRules = PowerGridMapRules(),
    ): PowerGridMapSpec {
        val regions = regionsRaw.split(';').mapIndexed { index, raw ->
            val parts = raw.split('|')
            val network = parts.getOrNull(2)?.trim()?.toIntOrNull() ?: 0
            val (x, y) = anchors[index % anchors.size]
            PowerGridRegion(
                index = index,
                nameEn = parts[0].trim(),
                nameFa = parts.getOrNull(1)?.trim().orEmpty().ifBlank { parts[0].trim() },
                networkId = network,
                x = x,
                y = y,
            )
        }
        val cities = mutableListOf<PowerGridCity>()
        citiesRaw.split(';').forEach { group ->
            val parts = group.split('|', limit = 2)
            val regionIndex = parts[0].trim().toIntOrNull() ?: return@forEach
            val region = regions.getOrNull(regionIndex) ?: return@forEach
            val names = parts.getOrNull(1).orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }
            names.forEachIndexed { idx, rawName ->
                val external = rawName.endsWith("*")
                val cleanName = rawName.removeSuffix("*").trim()
                val (dx, dy) = offsets[idx % offsets.size]
                val (ax, ay) = anchors[regionIndex % anchors.size]
                cities += PowerGridCity(
                    id = "${map.id}_${cities.size}",
                    name = cleanName,
                    regionIndex = regionIndex,
                    networkId = region.networkId,
                    x = (ax + dx + (regionIndex % 2) * 0.008f).coerceIn(0.08f, 0.92f),
                    y = (ay + dy + (idx % 2) * 0.006f).coerceIn(0.08f, 0.92f),
                    external = external,
                )
            }
        }
        return PowerGridMapSpec(map = map, regions = regions, cities = cities, rules = rules)
    }

    private val usa = build(
        PowerGridMap.USA,
        "Northeast|شمال شرق|0;Midwest|غرب میانه|0;South|جنوب|0;Plains|دشت‌ها|0;West|غرب|0",
        "0|New York,Boston,Philadelphia,Pittsburgh;1|Chicago,Detroit,Cleveland,St. Louis;2|Atlanta,Miami,New Orleans,Dallas;3|Denver,Kansas City,Minneapolis,Omaha;4|Los Angeles,San Francisco,Seattle,Phoenix",
    )
    private val germany = build(
        PowerGridMap.GERMANY,
        "North|شمال|0;East|شرق|0;South|جنوب|0;West|غرب|0;Central|مرکز|0",
        "0|Hamburg,Bremen,Kiel,Rostock;1|Berlin,Leipzig,Dresden,Magdeburg;2|Munich,Stuttgart,Nuremberg,Augsburg;3|Cologne,Düsseldorf,Dortmund,Essen;4|Frankfurt,Hanover,Kassel,Erfurt",
    )
    private val france = build(
        PowerGridMap.FRANCE,
        "North|شمال|0;East|شرق|0;South|جنوب|0;West|غرب|0;Center|مرکز|0",
        "0|Paris,Lille,Rouen,Le Havre;1|Strasbourg,Lyon,Dijon,Nancy;2|Marseille,Nice,Toulouse,Montpellier;3|Nantes,Bordeaux,Rennes,Brest;4|Tours,Orleans,Clermont-Ferrand,Limoges",
        PowerGridMapRules(
            uraniumStartDelta = 4,
            coalStartDelta = -3,
            garbageStartDelta = -3,
            nuclearAuctionDiscount = 1,
        ),
    )
    private val italy = build(
        PowerGridMap.ITALY,
        "North|شمال|0;Center|مرکز|0;South|جنوب|0;Northeast|شمال شرق|0;Islands|جزایر|0",
        "0|Milan,Turin,Genoa,Bologna;1|Rome,Florence,Pisa,Perugia;2|Naples,Bari,Palermo,Catania;3|Venice,Verona,Trieste,Padua;4|Cagliari,Sassari,Messina,Reggio Calabria",
        PowerGridMapRules(
            coalStartDelta = -6,
            oilStartDelta = -3,
            garbageStartDelta = 3,
        ),
    )
    private val benelux = build(
        PowerGridMap.BENELUX,
        "North Netherlands|شمال هلند|0;South Netherlands|جنوب هلند|0;Flanders|فلاندر|0;Wallonia|والونی|0;Luxembourg|لوکزامبورگ|0",
        "0|Amsterdam,Rotterdam,The Hague,Utrecht;1|Eindhoven,Maastricht,Breda,Groningen;2|Antwerp,Ghent,Bruges,Leuven;3|Brussels,Liège,Namur,Charleroi;4|Luxembourg City,Esch-sur-Alzette,Differdange,Ettelbruck",
        PowerGridMapRules(
            oilStartDelta = 6,
            garbageStartDelta = 3,
            connectionCostScalePercent = 90,
            nuclearAuctionDiscount = 1,
        ),
    )
    private val centralEurope = build(
        PowerGridMap.CENTRAL_EUROPE,
        "Poland|لهستان|0;Czechia|چک|0;Austria|اتریش|0;Hungary|مجارستان|0;Slovakia|اسلواکی|0",
        "0|Warsaw,Krakow,Wroclaw,Gdansk;1|Prague,Brno,Ostrava,Plzen;2|Vienna,Graz,Linz,Salzburg;3|Budapest,Debrecen,Szeged,Miskolc;4|Bratislava,Kosice,Zilina,Nitra",
        PowerGridMapRules(
            crossRegionSurcharge = 1,
            garbageStartDelta = 3,
        ),
    )
    private val china = build(
        PowerGridMap.CHINA,
        "North|شمال|0;East|شرق|0;South|جنوب|0;West|غرب|0;Central|مرکز|0",
        "0|Beijing,Tianjin,Shijiazhuang,Taiyuan;1|Shanghai,Hangzhou,Nanjing,Suzhou;2|Guangzhou,Shenzhen,Hong Kong,Xiamen;3|Chengdu,Chongqing,Xi'an,Kunming;4|Wuhan,Changsha,Zhengzhou,Hefei",
        PowerGridMapRules(
            resourceScarcity = true,
            plannedEconomy = true,
            connectionCostScalePercent = 95,
        ),
    )
    private val korea = build(
        PowerGridMap.KOREA,
        "North|شمال|0;Capital|پایتخت|0;Central|مرکز|0;South|جنوب|0;East|شرق|0",
        "0|Pyongyang,Hamhung,Chongjin,Sinuiju;1|Seoul,Incheon,Suwon,Uijeongbu;2|Daejeon,Cheongju,Jeonju,Chuncheon;3|Busan,Daegu,Gwangju,Ulsan;4|Gangneung,Pohang,Sokcho,Andong",
        PowerGridMapRules(
            twoResourceMarkets = true,
            resourcePurchaseSurcharge = 1,
            connectionCostScalePercent = 115,
            coalStartDelta = -3,
            oilStartDelta = -3,
        ),
    )
    private val brazil = build(
        PowerGridMap.BRAZIL,
        "North|شمال|0;Northeast|شمال شرق|0;Central-West|مرکز غرب|0;Southeast|جنوب شرق|0;South|جنوب|0",
        "0|Manaus,Belém,Porto Velho,Rio Branco;1|Salvador,Recife,Fortaleza,Natal;2|Brasília,Goiânia,Cuiabá,Campo Grande;3|São Paulo,Rio de Janeiro,Belo Horizonte,Vitória;4|Curitiba,Porto Alegre,Florianópolis,Londrina",
        PowerGridMapRules(
            biogas = true,
            garbageStartDelta = 9,
            coalStartDelta = -3,
            oilStartDelta = -3,
            resourceScarcity = true,
        ),
    )
    private val iberia = build(
        PowerGridMap.SPAIN_PORTUGAL,
        "Portugal|پرتغال|0;North Spain|شمال اسپانیا|0;Central Spain|مرکز اسپانیا|0;South Spain|جنوب اسپانیا|0;East Spain|شرق اسپانیا|0",
        "0|Lisbon,Porto,Coimbra,Faro;1|Bilbao,A Coruña,Oviedo,Valladolid;2|Madrid,Toledo,Zaragoza,Salamanca;3|Seville,Málaga,Granada,Córdoba;4|Barcelona,Valencia,Alicante,Palma",
        PowerGridMapRules(
            uraniumStartDelta = 2,
            uraniumStep2Bonus = 2,
            garbageStartDelta = -3,
        ),
    )
    private val russia = build(
        PowerGridMap.RUSSIA,
        "North-West|شمال غرب|0;Central|مرکز|0;Volga|ولگا|0;Ural|اورال|0;South|جنوب|0",
        "0|Murmansk,Arkhangelsk,Petrozavodsk,Pskov;1|Moscow,Tver,Yaroslavl,Kaluga;2|Nizhny Novgorod,Kazan,Samara,Volgograd;3|Yekaterinburg,Chelyabinsk,Perm,Ufa;4|Rostov-on-Don,Krasnodar,Sochi,Voronezh",
        PowerGridMapRules(
            marketDiscardCount = 2,
            plannedEconomy = true,
            oilStartDelta = 3,
            garbageStartDelta = -3,
        ),
    )
    private val japan = build(
        PowerGridMap.JAPAN,
        "Hokkaido|هوکایدو|0;Tohoku|توهوکو|0;Kanto|کانتو|0;Kansai|کانسای|1;Kyushu|کیوشو|1",
        "0|Sapporo,Hakodate,Asahikawa,Kushiro;1|Sendai,Aomori,Morioka,Niigata;2|Tokyo,Yokohama,Chiba,Saitama;3|Osaka,Kyoto,Kobe,Nagoya;4|Fukuoka,Kumamoto,Kagoshima,Hiroshima",
        PowerGridMapRules(
            maxNetworks = 2,
            secondNetworkBaseCost = 15,
            connectionCostScalePercent = 110,
        ),
    )
    private val ukIreland = build(
        PowerGridMap.UK_IRELAND,
        "Scotland|اسکاتلند|0;England North|شمال انگلستان|0;England South|جنوب انگلستان|0;Wales|ولز|0;Ireland|ایرلند|1",
        "0|Glasgow,Edinburgh,Aberdeen,Dundee;1|Manchester,Liverpool,Leeds,Newcastle;2|London,Birmingham,Bristol,Southampton;3|Cardiff,Swansea,Newport,Wrexham;4|Dublin,Cork,Galway,Limerick",
        PowerGridMapRules(
            maxNetworks = 2,
            secondNetworkBaseCost = 20,
            oilStartDelta = 3,
            garbageStartDelta = -3,
            uraniumStartDelta = -2,
        ),
    )
    private val northernEurope = build(
        PowerGridMap.NORTHERN_EUROPE,
        "Norway|نروژ|0;Sweden|سوئد|0;Finland|فنلاند|0;Denmark|دانمارک|0;Baltics|کشورهای بالتیک|0",
        "0|Oslo,Bergen,Trondheim,Stavanger;1|Stockholm,Gothenburg,Malmö,Uppsala;2|Helsinki,Tampere,Turku,Oulu;3|Copenhagen,Aarhus,Odense,Aalborg;4|Tallinn,Riga,Vilnius,Kaunas",
        PowerGridMapRules(
            extraNorthernPlants = true,
            uraniumStartDelta = -2,
            garbageStartDelta = 3,
        ),
    )
    private val australia = build(
        PowerGridMap.AUSTRALIA,
        "East Coast|ساحل شرقی|0;South-East|جنوب شرق|0;South|جنوب|0;West|غرب|1;North|شمال|0",
        "0|Sydney,Brisbane,Newcastle,Wollongong;1|Melbourne,Canberra,Geelong,Ballarat;2|Adelaide,Hobart,Launceston,Mount Gambier;3|Perth,Fremantle,Bunbury,Geraldton;4|Darwin,Cairns,Townsville,Alice Springs",
        PowerGridMapRules(
            maxNetworks = 2,
            secondNetworkBaseCost = 15,
            noUranium = true,
            maxConnectionCost = 20,
            maxPathConnectionCost = 20,
            connectionCostScalePercent = 105,
        ),
    )
    private val india = build(
        PowerGridMap.INDIAN_SUBCONTINENT,
        "North|شمال|0;West|غرب|0;South|جنوب|0;East|شرق|0;Central|مرکز|0",
        "0|Delhi,Jaipur,Lucknow,Chandigarh;1|Mumbai,Ahmedabad,Pune,Surat;2|Chennai,Bengaluru,Hyderabad,Kochi;3|Kolkata,Patna,Bhubaneswar,Guwahati;4|Bhopal,Nagpur,Indore,Raipur",
        PowerGridMapRules(
            resourceScarcity = true,
            maxConnectionCost = 20,
            maxPathConnectionCost = 20,
            connectionCostScalePercent = 110,
            garbageStartDelta = -3,
        ),
    )
    private val southAfrica = build(
        PowerGridMap.SOUTH_AFRICA,
        "Gauteng|خائوتنگ|0;Western Cape|کیپ غربی|0;KwaZulu-Natal|کواژولوناتال|0;Eastern Cape|کیپ شرقی|0;Northern|شمال|0",
        "0|Johannesburg,Pretoria,Soweto,Vereeniging;1|Cape Town,Stellenbosch,George,Saldanha;2|Durban,Pietermaritzburg,Richards Bay,Newcastle;3|Port Elizabeth,East London,Mthatha,Grahamstown;4|Polokwane,Bloemfontein,Kimberley,Rustenburg",
        PowerGridMapRules(
            coalStartDelta = 3,
            uraniumStartDelta = 1,
            connectionCostScalePercent = 105,
        ),
    )
    private val middleEast = build(
        PowerGridMap.MIDDLE_EAST,
        "Levant|شام|0;Gulf|خلیج فارس|0;Anatolia|آناتولی|0;Mesopotamia|بین‌النهرین|0;Persia|ایران|0",
        "0|Jerusalem,Tel Aviv,Amman,Beirut;1|Riyadh,Dubai,Doha,Kuwait City;2|Istanbul,Ankara,Izmir,Bursa;3|Baghdad,Basra,Erbil,Mosul;4|Tehran,Isfahan,Shiraz,Tabriz",
        PowerGridMapRules(
            oilStartDelta = 6,
            garbageStartDelta = -3,
            connectionCostScalePercent = 110,
        ),
    )
    private val quebec = build(
        PowerGridMap.QUEBEC,
        "Greater Montreal|مونترال بزرگ|0;Capitale-Nationale|پایتخت ملی|0;Mauricie|موریسی|0;Estrie|استری|0;Saguenay|سگنه|0",
        "0|Montreal,Laval,Longueuil,Terrebonne;1|Quebec City,Lévis,Baie-Comeau,Sept-Îles;2|Trois-Rivières,Shawinigan,Drummondville,Victoriaville;3|Sherbrooke,Granby,Magog,Saint-Jean-sur-Richelieu;4|Saguenay,Alma,Rouyn-Noranda,Val-d'Or",
        PowerGridMapRules(
            extraRenewablePlants = true,
            uraniumStartDelta = -2,
            garbageStartDelta = -3,
            oilStartDelta = -3,
        ),
    )
    private val baden = build(
        PowerGridMap.BADEN_WURTTEMBERG,
        "Stuttgart|اشتوتگارت|0;Rhine-Neckar|راین-نکار|0;Black Forest|جنگل سیاه|0;Upper Swabia|سوابیای علیا|0;Franconia|فرانکن|0",
        "0|Stuttgart,Esslingen,Ludwigsburg,Böblingen;1|Mannheim,Heidelberg,Karlsruhe,Pforzheim*;2|Freiburg,Offenburg,Baden-Baden,Villingen-Schwenningen;3|Ulm,Ravensburg,Friedrichshafen,Konstanz*;4|Heilbronn,Schwäbisch Hall,Crailsheim,Tauberbischofsheim*",
        PowerGridMapRules(
            externalCitiesFromStep = 2,
            omitPlant29 = true,
            uraniumStartDelta = -1,
        ),
    )

    val specs: Map<PowerGridMap, PowerGridMapSpec> = listOf(
        usa, germany, france, italy, benelux, centralEurope, china, korea, brazil, iberia,
        russia, japan, ukIreland, northernEurope, australia, india, southAfrica, middleEast,
        quebec, baden,
    ).associateBy { it.map }

    fun specFor(map: PowerGridMap): PowerGridMapSpec = when (map) {
        PowerGridMap.GERMANY -> PowerGridGermanyMap.spec()
        PowerGridMap.USA -> PowerGridUsaMap.spec()
        else -> specs[map] ?: error("Missing Power Grid map spec: $map")
    }

    fun mapsInPack(pack: PowerGridMapPack): List<PowerGridMap> =
        PowerGridMap.entries.filter { it.pack == pack }
}
