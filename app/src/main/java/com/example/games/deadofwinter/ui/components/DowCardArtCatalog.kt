package com.example.games.deadofwinter.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.model.DowCrisisDef
import com.example.games.deadofwinter.model.DowCrossroadsDef
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowItemKind

/**
 * Unified painterly card-art catalog for Dead of Winter, matching GuildHall's
 * Terraforming Mars framed illustration system (`res/drawable-nodpi/img_*_card_*.jpg`).
 *
 * Every Dead of Winter card family (Items, Crisis, Crossroads, Main/Secret/Betrayer/Exile
 * Objectives, Panic, and Scavenger Gear) maps to a dedicated oil-painted artwork window.
 */
object DowCardArtCatalog {

    private val itemArtBaseIds: List<String> = listOf(
        "scav_insulated_ration_tin",
        "scav_winter_flare_pistol",
        "scav_reinforced_crowbar",
        "scav_tactical_snowshoes",
        "scav_trauma_field_pack",
        "scav_signal_walkie",
        "lone_wolf_cache",
        "scav_siphon_rig",
        "baseball_bat",
        "library_book",
        "canned_food",
        "fuel_tanker",
        "painkillers",
        "raxxon_pill",
        "bandit_loot",
        "war_bullets",
        "flashlight",
        "raxxon_log",
        "trail_mix",
        "water_jug",
        "junk_cans",
        "empty_can",
        "fuel_can",
        "antidote",
        "fire_axe",
        "city_map",
        "ammo_box",
        "crowbar",
        "toolbox",
        "molotov",
        "refugee",
        "medkit",
        "pistol",
        "wrench",
        "orphan",
        "serum",
        "knife",
        "rifle",
        "radio",
        "scrap",
        "rope",
        "trap"
    )

    @DrawableRes
    fun itemArtworkRes(item: DowItemDef): Int {
        val baseId = itemArtBaseIds.firstOrNull { item.id == it || item.id.startsWith("${it}_") } ?: return itemArtworkRes(item.kind)
        return when (baseId) {
            "canned_food" -> R.drawable.img_dow_item_canned_food
            "trail_mix" -> R.drawable.img_dow_item_trail_mix
            "water_jug" -> R.drawable.img_dow_item_water_jug
            "fuel_can" -> R.drawable.img_dow_item_fuel_can
            "fuel_tanker" -> R.drawable.img_dow_item_fuel_tanker
            "medkit" -> R.drawable.img_dow_item_medkit
            "painkillers" -> R.drawable.img_dow_item_painkillers
            "antidote" -> R.drawable.img_dow_item_antidote
            "serum" -> R.drawable.img_dow_item_serum
            "knife" -> R.drawable.img_dow_item_knife
            "baseball_bat" -> R.drawable.img_dow_item_baseball_bat
            "pistol" -> R.drawable.img_dow_item_pistol
            "rifle" -> R.drawable.img_dow_item_rifle
            "fire_axe" -> R.drawable.img_dow_item_fire_axe
            "crowbar" -> R.drawable.img_dow_item_crowbar
            "flashlight" -> R.drawable.img_dow_item_flashlight
            "toolbox" -> R.drawable.img_dow_item_toolbox
            "wrench" -> R.drawable.img_dow_item_wrench
            "rope" -> R.drawable.img_dow_item_rope
            "library_book" -> R.drawable.img_dow_item_library_book
            "city_map" -> R.drawable.img_dow_item_city_map
            "radio" -> R.drawable.img_dow_item_radio
            "trap" -> R.drawable.img_dow_item_trap
            "molotov" -> R.drawable.img_dow_item_molotov
            "ammo_box" -> R.drawable.img_dow_item_ammo_box
            "junk_cans" -> R.drawable.img_dow_item_junk_cans
            "scrap" -> R.drawable.img_dow_item_scrap
            "empty_can" -> R.drawable.img_dow_item_empty_can
            "refugee" -> R.drawable.img_dow_item_refugee
            "orphan" -> R.drawable.img_dow_item_orphan
            "raxxon_pill" -> R.drawable.img_dow_item_raxxon_pill
            "raxxon_log" -> R.drawable.img_dow_item_raxxon_log
            "bandit_loot" -> R.drawable.img_dow_item_bandit_loot
            "war_bullets" -> R.drawable.img_dow_item_war_bullets
            "lone_wolf_cache" -> R.drawable.img_dow_item_lone_wolf_cache
            "scav_reinforced_crowbar" -> R.drawable.img_dow_item_scav_reinforced_crowbar
            "scav_tactical_snowshoes" -> R.drawable.img_dow_item_scav_tactical_snowshoes
            "scav_winter_flare_pistol" -> R.drawable.img_dow_item_scav_winter_flare_pistol
            "scav_signal_walkie" -> R.drawable.img_dow_item_scav_signal_walkie
            "scav_trauma_field_pack" -> R.drawable.img_dow_item_scav_trauma_field_pack
            "scav_insulated_ration_tin" -> R.drawable.img_dow_item_scav_insulated_ration_tin
            "scav_siphon_rig" -> R.drawable.img_dow_item_scav_siphon_rig
            else -> itemArtworkRes(item.kind)
        }
    }

    @DrawableRes
    fun itemArtworkRes(kind: DowItemKind): Int = when (kind) {
        DowItemKind.MEDICINE,
        DowItemKind.WEAPON,
        DowItemKind.BULLET,
        DowItemKind.SURVIVOR,
        DowItemKind.EXPERIMENT -> R.drawable.img_dow_card_medical_combat

        DowItemKind.FOOD,
        DowItemKind.FUEL,
        DowItemKind.TOOL,
        DowItemKind.JUNK -> R.drawable.img_dow_card_supplies
    }

    fun itemTintColor(kind: DowItemKind): Color = when (kind) {
        DowItemKind.FOOD -> DeadOfWinterPalette.SymbolFood
        DowItemKind.FUEL -> DeadOfWinterPalette.SymbolFuel
        DowItemKind.MEDICINE -> DeadOfWinterPalette.SymbolMedicine
        DowItemKind.TOOL -> DeadOfWinterPalette.SymbolTool
        DowItemKind.WEAPON, DowItemKind.BULLET -> DeadOfWinterPalette.BiohazardCrimson
        DowItemKind.SURVIVOR -> DeadOfWinterPalette.GlacierIceDeep
        DowItemKind.EXPERIMENT -> DeadOfWinterPalette.ExilePurple
        DowItemKind.JUNK -> DeadOfWinterPalette.SymbolJunk
    }

    @DrawableRes
    fun crisisArtworkRes(@Suppress("UNUSED_PARAMETER") crisis: DowCrisisDef? = null): Int =
        R.drawable.img_dow_card_crisis

    @DrawableRes
    fun crossroadsArtworkRes(@Suppress("UNUSED_PARAMETER") card: DowCrossroadsDef? = null): Int =
        R.drawable.img_dow_card_crossroads

    @DrawableRes
    fun objectiveArtworkRes(
        @Suppress("UNUSED_PARAMETER") isBetrayer: Boolean = false,
        @Suppress("UNUSED_PARAMETER") isExiled: Boolean = false,
    ): Int = R.drawable.img_dow_card_objective

    @DrawableRes
    fun panicArtworkRes(): Int = R.drawable.img_dow_card_crisis

    @DrawableRes
    fun scavengerArtworkRes(): Int = R.drawable.img_dow_card_supplies
}

/**
 * Framed painterly card artwork window shared across Dead of Winter cards and dossiers.
 * Matches Terraforming Mars's crisp framed card art band with a subtle tint glaze and
 * dark bottom scrim so overlaid badges and titles always meet high-contrast legibility.
 */
@Composable
fun DowFramedCardArtBanner(
    @DrawableRes artRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    height: Dp = 88.dp,
    cornerRadius: Dp = 10.dp,
    borderColor: Color = BurnishedGold.copy(alpha = 0.65f),
    tintGlaze: Color = Color.Transparent,
    scrimAlpha: Float = 0.78f,
    testTag: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    overlayContent: @Composable BoxScope.() -> Unit = {},
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.94f))
            .border(1.dp, borderColor, shape)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        com.example.core.ui.AsyncDrawableImage(
            resId = artRes,
            contentDescription = contentDescription,
            contentScale = contentScale,
            placeholderColor = DeadOfWinterPalette.FrostTableNight,
            targetHeightDp = height,
            modifier = Modifier.fillMaxSize(),
        )
        if (tintGlaze != Color.Transparent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tintGlaze.copy(alpha = 0.14f)),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.14f),
                        0.45f to Color.Transparent,
                        1.0f to DeadOfWinterPalette.FrostTableNight.copy(alpha = scrimAlpha),
                    ),
                ),
        )
        overlayContent()
    }
}
