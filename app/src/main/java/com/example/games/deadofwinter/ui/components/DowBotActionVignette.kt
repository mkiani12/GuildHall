package com.example.games.deadofwinter.ui.components

import android.animation.ValueAnimator
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowBotActionNotice
import com.example.games.deadofwinter.ui.DowStrings

/** Small action-specific scene, attached to the notice whose lifetime gates the next action. */
@Composable
fun DowBotActionVignette(notice: DowBotActionNotice, strings: DowStrings) {
    val progress = remember(notice.id) { Animatable(0f) }
    val motion = remember { Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled() }
    LaunchedEffect(notice.id) {
        if (motion) progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        else progress.snapTo(1f)
    }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val color = MaterialTheme.colorScheme.primary
    val attack = notice.actionType in listOf(DowActionTypes.ATTACK_ZOMBIE, DowActionTypes.ATTACK_SURVIVOR, DowActionTypes.ATTACK_BANDIT)
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).testTag("dow_bot_action_scene"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (notice.actionType == DowActionTypes.MOVE && notice.fromLocationId != null && notice.toLocationId != null) {
            Text(
                strings.t("From", "از") + " " + DowBoard.nameFor(notice.fromLocationId, strings.isPersian) + " · " +
                    strings.t("To", "به") + " " + DowBoard.nameFor(notice.toLocationId, strings.isPersian),
                style = MaterialTheme.typography.labelSmall,
            )
            BoxWithConstraints(Modifier.fillMaxWidth().height(36.dp)) {
                val travel = with(LocalDensity.current) { (maxWidth - 28.dp).toPx() }
                Canvas(Modifier.fillMaxWidth().height(32.dp)) {
                    drawLine(color.copy(alpha = 0.25f), androidx.compose.ui.geometry.Offset(14.dp.toPx(), size.height / 2), androidx.compose.ui.geometry.Offset(size.width - 14.dp.toPx(), size.height / 2), 2.dp.toPx())
                }
                Box(Modifier.size(28.dp).graphicsLayer { translationX = travel * progress.value * direction }) {
                    if (notice.survivorCardId != null) DowSurvivorPortraitMedallion(
                        cardId = notice.survivorCardId,
                        displayName = notice.playerName,
                        playerColorIndex = notice.playerColorIndex,
                        size = 28.dp,
                        selected = true,
                    ) else Icon(Icons.Default.Person, strings.t("Survivor moving", "حرکت بازمانده"), tint = color)
                }
            }
        } else if (attack) {
            Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.matchParentSize()) {
                    val reach = 20.dp.toPx() * progress.value
                    val center = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2)
                    val offset = androidx.compose.ui.geometry.Offset(reach, reach * 0.5f)
                    drawLine(color.copy(alpha = 1f - progress.value), center - offset, center + offset, 3.dp.toPx())
                }
                Icon(Icons.Default.GpsFixed, strings.t("Attack resolved", "حمله انجام شد"), tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp).graphicsLayer {
                        scaleX = 1f + 0.25f * kotlin.math.sin(progress.value * Math.PI).toFloat()
                        scaleY = scaleX
                    }.drawBehind {
                        drawCircle(color.copy(alpha = 1f - progress.value), radius = size.minDimension * (0.5f + progress.value), style = Stroke(2.dp.toPx()))
                    })
            }
        }
        if (notice.zombiesDelta != 0) {
            Text(strings.t("Zombies", "زامبی‌ها") + " ${strings.signed(notice.zombiesDelta)}",
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 8.dp).testTag("dow_bot_zombie_delta"))
        }
    }
}
