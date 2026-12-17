package com.example.games.deadofwinter.ui.components

import androidx.annotation.DrawableRes
import com.example.R

/**
 * Drawable map for the FLUX 3.1 generated Dead of Winter art assets.
 *
 * Resources are packaged in drawable-nodpi and intentionally referenced statically so the
 * release build keeps them. Missing ids fall back to the procedural Canvas artwork.
 */
object DowGeneratedArt {
    val survivorIds: Set<String> = setOf(
        "alexis_grey",
        "alfonso_ortega",
        "andrew_evans",
        "anita_wallace",
        "annaleigh_chan",
        "arthur_thurston",
        "ashley_ross",
        "atticus_sanders",
        "bernadette_wilson",
        "bev_russell",
        "blue",
        "brandon_kane",
        "brian_lee",
        "buddy_davis",
        "carla_thompson",
        "charlotte_ross",
        "chloe_larousse",
        "cole_winters",
        "danica_walker",
        "daniel_smith",
        "david_garcia",
        "derek_yoshida",
        "edward_white",
        "elijah_jordan",
        "emma_han",
        "enforcer_the",
        "eric_parker",
        "father_fitzpatrick",
        "fatima_maktabi_rhodes",
        "felicia_day",
        "fernanda_suarez",
        "forest_plum",
        "gabriel_diaz",
        "george_coleman",
        "gia_najjar",
        "giggles",
        "gray_beard",
        "harman_brooks",
        "hawk_wheeler",
        "honiahaka",
        "huang_fen",
        "hugo_valentine",
        "james_meyers",
        "jamie_gilmour",
        "janet_taylor",
        "jenny_clark",
        "john_price",
        "kd_james",
        "kevin_jackson",
        "kodiak_colby",
        "kumar_sen",
        "lily_mae",
        "loretta_clay",
        "marcus_johnson",
        "maria_lopez",
        "melissa_gupta",
        "meryl_wolfe",
        "mike_cho",
        "nadia_rivers",
        "olivia_brown",
        "oscar_rios",
        "rich_sommer",
        "roberta_plum",
        "rocco_bellini",
        "rod_miller",
        "rodney_smith",
        "rohan_patil",
        "rosa_rodriguez",
        "ruckus_burley",
        "scott_wheeler",
        "sophie_robinson",
        "sparky",
        "talia_jones",
        "thomas_heart",
    )

    @DrawableRes
    fun survivorRes(cardId: String): Int? = when (cardId) {
        "alexis_grey" -> R.drawable.img_dow_survivor_alexis_grey
        "alfonso_ortega" -> R.drawable.img_dow_survivor_alfonso_ortega
        "andrew_evans" -> R.drawable.img_dow_survivor_andrew_evans
        "anita_wallace" -> R.drawable.img_dow_survivor_anita_wallace
        "annaleigh_chan" -> R.drawable.img_dow_survivor_annaleigh_chan
        "arthur_thurston" -> R.drawable.img_dow_survivor_arthur_thurston
        "ashley_ross" -> R.drawable.img_dow_survivor_ashley_ross
        "atticus_sanders" -> R.drawable.img_dow_survivor_atticus_sanders
        "bernadette_wilson" -> R.drawable.img_dow_survivor_bernadette_wilson
        "bev_russell" -> R.drawable.img_dow_survivor_bev_russell
        "blue" -> R.drawable.img_dow_survivor_blue
        "brandon_kane" -> R.drawable.img_dow_survivor_brandon_kane
        "brian_lee" -> R.drawable.img_dow_survivor_brian_lee
        "buddy_davis" -> R.drawable.img_dow_survivor_buddy_davis
        "carla_thompson" -> R.drawable.img_dow_survivor_carla_thompson
        "charlotte_ross" -> R.drawable.img_dow_survivor_charlotte_ross
        "chloe_larousse" -> R.drawable.img_dow_survivor_chloe_larousse
        "cole_winters" -> R.drawable.img_dow_survivor_cole_winters
        "danica_walker" -> R.drawable.img_dow_survivor_danica_walker
        "daniel_smith" -> R.drawable.img_dow_survivor_daniel_smith
        "david_garcia" -> R.drawable.img_dow_survivor_david_garcia
        "derek_yoshida" -> R.drawable.img_dow_survivor_derek_yoshida
        "edward_white" -> R.drawable.img_dow_survivor_edward_white
        "elijah_jordan" -> R.drawable.img_dow_survivor_elijah_jordan
        "emma_han" -> R.drawable.img_dow_survivor_emma_han
        "enforcer_the" -> R.drawable.img_dow_survivor_enforcer_the
        "eric_parker" -> R.drawable.img_dow_survivor_eric_parker
        "father_fitzpatrick" -> R.drawable.img_dow_survivor_father_fitzpatrick
        "fatima_maktabi_rhodes" -> R.drawable.img_dow_survivor_fatima_maktabi_rhodes
        "felicia_day" -> R.drawable.img_dow_survivor_felicia_day
        "fernanda_suarez" -> R.drawable.img_dow_survivor_fernanda_suarez
        "forest_plum" -> R.drawable.img_dow_survivor_forest_plum
        "gabriel_diaz" -> R.drawable.img_dow_survivor_gabriel_diaz
        "george_coleman" -> R.drawable.img_dow_survivor_george_coleman
        "gia_najjar" -> R.drawable.img_dow_survivor_gia_najjar
        "giggles" -> R.drawable.img_dow_survivor_giggles
        "gray_beard" -> R.drawable.img_dow_survivor_gray_beard
        "harman_brooks" -> R.drawable.img_dow_survivor_harman_brooks
        "hawk_wheeler" -> R.drawable.img_dow_survivor_hawk_wheeler
        "honiahaka" -> R.drawable.img_dow_survivor_honiahaka
        "huang_fen" -> R.drawable.img_dow_survivor_huang_fen
        "hugo_valentine" -> R.drawable.img_dow_survivor_hugo_valentine
        "james_meyers" -> R.drawable.img_dow_survivor_james_meyers
        "jamie_gilmour" -> R.drawable.img_dow_survivor_jamie_gilmour
        "janet_taylor" -> R.drawable.img_dow_survivor_janet_taylor
        "jenny_clark" -> R.drawable.img_dow_survivor_jenny_clark
        "john_price" -> R.drawable.img_dow_survivor_john_price
        "kd_james" -> R.drawable.img_dow_survivor_kd_james
        "kevin_jackson" -> R.drawable.img_dow_survivor_kevin_jackson
        "kodiak_colby" -> R.drawable.img_dow_survivor_kodiak_colby
        "kumar_sen" -> R.drawable.img_dow_survivor_kumar_sen
        "lily_mae" -> R.drawable.img_dow_survivor_lily_mae
        "loretta_clay" -> R.drawable.img_dow_survivor_loretta_clay
        "marcus_johnson" -> R.drawable.img_dow_survivor_marcus_johnson
        "maria_lopez" -> R.drawable.img_dow_survivor_maria_lopez
        "melissa_gupta" -> R.drawable.img_dow_survivor_melissa_gupta
        "meryl_wolfe" -> R.drawable.img_dow_survivor_meryl_wolfe
        "mike_cho" -> R.drawable.img_dow_survivor_mike_cho
        "nadia_rivers" -> R.drawable.img_dow_survivor_nadia_rivers
        "olivia_brown" -> R.drawable.img_dow_survivor_olivia_brown
        "oscar_rios" -> R.drawable.img_dow_survivor_oscar_rios
        "rich_sommer" -> R.drawable.img_dow_survivor_rich_sommer
        "roberta_plum" -> R.drawable.img_dow_survivor_roberta_plum
        "rocco_bellini" -> R.drawable.img_dow_survivor_rocco_bellini
        "rod_miller" -> R.drawable.img_dow_survivor_rod_miller
        "rodney_smith" -> R.drawable.img_dow_survivor_rodney_smith
        "rohan_patil" -> R.drawable.img_dow_survivor_rohan_patil
        "rosa_rodriguez" -> R.drawable.img_dow_survivor_rosa_rodriguez
        "ruckus_burley" -> R.drawable.img_dow_survivor_ruckus_burley
        "scott_wheeler" -> R.drawable.img_dow_survivor_scott_wheeler
        "sophie_robinson" -> R.drawable.img_dow_survivor_sophie_robinson
        "sparky" -> R.drawable.img_dow_survivor_sparky
        "talia_jones" -> R.drawable.img_dow_survivor_talia_jones
        "thomas_heart" -> R.drawable.img_dow_survivor_thomas_heart
        else -> null
    }
}
