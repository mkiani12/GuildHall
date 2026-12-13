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

    @DrawableRes
    fun itemArtworkRes(item: DowItemDef): Int = itemArtworkRes(item.kind)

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
    overlayContent: @Composable BoxScope.() -> Unit = {},
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .border(1.dp, borderColor, shape)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Image(
            painter = painterResource(id = artRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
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
