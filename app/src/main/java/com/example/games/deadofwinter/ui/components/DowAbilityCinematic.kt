package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.model.DowAbilityKind
import com.example.games.deadofwinter.ui.DowStrings
import kotlinx.coroutines.delay

/**
 * Animation families for survivor abilities. Every [DowAbilityKind] maps to exactly one family;
 * the flash overlay uses the family for its glyph, accent and motion, so two abilities of the
 * same family read alike and different families never look the same.
 */
enum class DowAbilityFamily {
    STRIKE,      // against zombies / attacks without exposure
    MEND,        // wounds, frostbite, despair, bite mitigation
    SCAVENGE,    // item and food generation
    MOBILITY,    // extra moves, movement without exposure
    MANIPULATE,  // rerolls, influence, study, face overrides
    PROTECT,     // barricades, spread immunity, upkeep
    OTHER,
}

fun abilityFamilyFor(kind: DowAbilityKind?): DowAbilityFamily = when (kind) {
    DowAbilityKind.KILL_ZOMBIES, DowAbilityKind.ATTACK_NO_EXPOSURE -> DowAbilityFamily.STRIKE
    DowAbilityKind.HEAL_WOUND, DowAbilityKind.REMOVE_DESPAIR,
    DowAbilityKind.BITE_TO_WOUND, DowAbilityKind.BITE_SPREAD_IMMUNE,
    DowAbilityKind.BITE_SPREAD_IGNORED -> DowAbilityFamily.MEND
    DowAbilityKind.DRAW_ITEM, DowAbilityKind.SEARCH_EXTRA, DowAbilityKind.GAIN_FOOD -> DowAbilityFamily.SCAVENGE
    DowAbilityKind.EXTRA_MOVE, DowAbilityKind.MOVE_NO_EXPOSURE -> DowAbilityFamily.MOBILITY
    DowAbilityKind.REROLL_DIE, DowAbilityKind.REROLL_DICE, DowAbilityKind.INFLUENCE_BONUS,
    DowAbilityKind.CRISIS_STUDY, DowAbilityKind.EXPOSURE_FACE_OVERRIDE -> DowAbilityFamily.MANIPULATE
    DowAbilityKind.FREE_BARRICADE, DowAbilityKind.FOOD_UPKEEP -> DowAbilityFamily.PROTECT
    DowAbilityKind.NONE -> DowAbilityFamily.OTHER
    else -> DowAbilityFamily.OTHER
}

/** Accent + label used by the ability flash and the survivor dossier chips. */
fun abilityFamilyAccent(family: DowAbilityFamily): Color = when (family) {
    DowAbilityFamily.STRIKE -> DeadOfWinterPalette.BiohazardCrimson
    DowAbilityFamily.MEND -> DeadOfWinterPalette.MoraleSafeJade
    DowAbilityFamily.SCAVENGE -> DeadOfWinterPalette.SymbolFuel
    DowAbilityFamily.MOBILITY -> DeadOfWinterPalette.GlacierIce
    DowAbilityFamily.MANIPULATE -> DeadOfWinterPalette.NoiseAmber
    DowAbilityFamily.PROTECT -> DeadOfWinterPalette.BarricadeTimber
    DowAbilityFamily.OTHER -> DeadOfWinterPalette.SnowdriftPaper
}

private fun abilityFamilyLabel(family: DowAbilityFamily, strings: DowStrings): String = when (family) {
    DowAbilityFamily.STRIKE -> strings.t("Strike", "ضربه")
    DowAbilityFamily.MEND -> strings.t("Mend", "مداوا")
    DowAbilityFamily.SCAVENGE -> strings.t("Scavenge", "تهیه")
    DowAbilityFamily.MOBILITY -> strings.t("Mobility", "تحرک")
    DowAbilityFamily.MANIPULATE -> strings.t("Manipulate", "دست‌کاری")
    DowAbilityFamily.PROTECT -> strings.t("Protect", "محافظت")
    DowAbilityFamily.OTHER -> strings.ability
}

/**
 * One-shot cinematic shown when a survivor uses their ability on the board table: the family
 * glyph stamps in, scales down with a short overshoot-free settle, then fades while the camera
 * holds. Keyed on [sequence] so repeated uses replay; static (no motion) when animations are off.
 */
@Composable
fun DowAbilityFlashOverlay(
    sequence: Long?,
    abilityKind: DowAbilityKind?,
    survivorName: String?,
    animationsEnabled: Boolean,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    if (sequence == null) return
    val family = abilityFamilyFor(abilityKind)
    val accent = abilityFamilyAccent(family)
    val progress = remember { Animatable(0f) }
    val currentEnabled by rememberUpdatedState(animationsEnabled)

    LaunchedEffect(sequence) {
        if (!currentEnabled) {
            // Reduced motion: a static stamp; the board consumes the focus after its beat.
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        delay(620)
        progress.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
    }

    val p = progress.value
    val scale = if (currentEnabled) 0.86f + 0.14f * p else 1f
    val alpha = if (currentEnabled) {
        (p * 2f).coerceAtMost(1f) * (1f - (p - 0.72f).coerceAtLeast(0f) / 0.28f)
    } else {
        1f
    }

    Box(modifier = modifier.fillMaxSize().testTag("dow_ability_flash"), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.alpha(alpha.coerceIn(0f, 1f)).scale(scale),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.88f),
                border = androidx.compose.foundation.BorderStroke(1.6.dp, accent.copy(alpha = 0.9f)),
                shadowElevation = 12.dp,
            ) {
                Box(modifier = Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(64.dp)) {
                        drawAbilityFamilyGlyph(family, accent)
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.85f),
            ) {
                Text(
                    text = "${abilityFamilyLabel(family, strings)} · ${survivorName ?: ""}".trim().trimEnd('·').trim(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

private fun DrawScope.drawAbilityFamilyGlyph(family: DowAbilityFamily, accent: Color) {
    val c = center
    val r = size.minDimension * 0.4f
    when (family) {
        DowAbilityFamily.STRIKE -> {
            rotate(-35f, pivot = c) {
                drawLine(accent, Offset(c.x - r * 0.8f, c.y), Offset(c.x + r * 0.8f, c.y), strokeWidth = r * 0.26f, cap = StrokeCap.Round)
                drawLine(accent, Offset(c.x, c.y - r * 0.8f), Offset(c.x, c.y + r * 0.8f), strokeWidth = r * 0.26f, cap = StrokeCap.Round)
            }
        }
        DowAbilityFamily.MEND -> {
            drawCircle(accent, radius = r, center = c, style = Stroke(width = r * 0.16f))
            drawLine(accent, Offset(c.x - r * 0.55f, c.y), Offset(c.x + r * 0.55f, c.y), strokeWidth = r * 0.26f, cap = StrokeCap.Round)
            drawLine(accent, Offset(c.x, c.y - r * 0.55f), Offset(c.x, c.y + r * 0.55f), strokeWidth = r * 0.26f, cap = StrokeCap.Round)
        }
        DowAbilityFamily.SCAVENGE -> {
            for (i in 2 downTo 0) {
                val off = i * r * 0.14f
                drawRoundRect(
                    color = if (i == 0) accent else accent.copy(alpha = 0.5f),
                    topLeft = Offset(c.x - r * 0.55f + off, c.y - r * 0.75f - off),
                    size = androidx.compose.ui.geometry.Size(r * 1.1f, r * 1.5f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * 0.12f, r * 0.12f),
                )
            }
        }
        DowAbilityFamily.MOBILITY -> {
            val arrow = Path().apply {
                moveTo(c.x - r * 0.8f, c.y)
                lineTo(c.x + r * 0.2f, c.y)
                lineTo(c.x + r * 0.2f, c.y - r * 0.4f)
                lineTo(c.x + r * 0.85f, c.y + r * 0.05f)
                lineTo(c.x + r * 0.2f, c.y + r * 0.5f)
                lineTo(c.x + r * 0.2f, c.y + r * 0.15f)
                lineTo(c.x - r * 0.8f, c.y + r * 0.15f)
                close()
            }
            drawPath(arrow, accent)
        }
        DowAbilityFamily.MANIPULATE -> {
            drawRoundRect(
                color = accent,
                topLeft = Offset(c.x - r * 0.55f, c.y - r * 0.55f),
                size = androidx.compose.ui.geometry.Size(r * 1.1f, r * 1.1f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * 0.2f, r * 0.2f),
                style = Stroke(width = r * 0.18f),
            )
            listOf(Offset(c.x, c.y)).forEach { drawCircle(accent, radius = r * 0.16f, center = it) }
            drawArc(accent, startAngle = -70f, sweepAngle = 260f, useCenter = false,
                topLeft = Offset(c.x - r * 0.32f, c.y - r * 0.32f),
                size = androidx.compose.ui.geometry.Size(r * 0.64f, r * 0.64f),
                style = Stroke(width = r * 0.14f))
        }
        DowAbilityFamily.PROTECT -> {
            val shield = Path().apply {
                moveTo(c.x, c.y - r * 0.9f)
                lineTo(c.x + r * 0.8f, c.y - r * 0.45f)
                lineTo(c.x + r * 0.55f, c.y + r * 0.55f)
                lineTo(c.x, c.y + r * 0.9f)
                lineTo(c.x - r * 0.55f, c.y + r * 0.55f)
                lineTo(c.x - r * 0.8f, c.y - r * 0.45f)
                close()
            }
            drawPath(shield, accent.copy(alpha = 0.25f))
            drawPath(shield, accent, style = Stroke(width = r * 0.16f))
        }
        DowAbilityFamily.OTHER -> {
            drawCircle(accent, radius = r * 0.6f, center = c, style = Stroke(width = r * 0.18f))
            drawCircle(accent, radius = r * 0.14f, center = c)
        }
    }
}