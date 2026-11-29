package com.example.core.audio

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Tactile tabletop haptic + synchronized GuildHall sound effect feedback palette.
 * Uses Android's semantic [HapticFeedbackConstants] via [View.performHapticFeedback]
 * paired with [GuildSoundManager] for cohesive multisensory feedback across all games.
 */
@Immutable
class BoardHaptics(
    private val view: View,
    private val soundManager: GuildSoundManager?,
) {

    /** Crisp mechanical detent + rising bamboo chime when zooming into a city block. */
    fun blockZoomIn() {
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        soundManager?.play(BoardSfx.ZOOM_IN)
    }

    /** Light release click + descending bamboo chime when returning to Full Map overview. */
    fun blockZoomOut() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        soundManager?.play(BoardSfx.ZOOM_OUT)
    }

    /** Subtle cardboard tap + rosewood abacus click for buttons, deeds, plots, or chips. */
    fun cardTap() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        soundManager?.play(BoardSfx.BUTTON_CLICK)
    }

    /** Subtle notch tick as the cash trade slider snaps across $10,000 steps. */
    fun sliderTick() {
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(code)
        soundManager?.play(BoardSfx.SLIDER_TICK)
    }

    /** Solid wooden thud + mahjong/bakelite tile clack when placing a business tile. */
    fun tilePlace() {
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(code)
        soundManager?.play(BoardSfx.TILE_PLACE)
    }

    /** Crisp tactile click + linen bag swish & clinking tiles when drawing shop tiles. */
    fun drawTiles() {
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        soundManager?.play(BoardSfx.DRAW_TILES)
    }

    /** Parchment fold & crimson wax-seal stamp when proposing or countering a trade deal. */
    fun tradeProposed() {
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        view.performHapticFeedback(code)
        soundManager?.play(BoardSfx.TRADE_PROPOSE)
    }

    /** Rewarding pulse + 1960s brass cash-register bell chime when winning/accepting a trade. */
    fun tradeAccepted() {
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(code)
        soundManager?.play(BoardSfx.TRADE_ACCEPTED)
    }

    /** Distinct rejection bump + hollow woodblock decline when declining or losing a trade. */
    fun tradeRejected() {
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(code)
        soundManager?.play(BoardSfx.TRADE_REJECTED)
    }

    /** Firm milestone confirmation + pentatonic chime fanfare for income, claiming plots, or victory. */
    fun milestoneConfirm() {
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        view.performHapticFeedback(code)
        soundManager?.play(BoardSfx.MILESTONE_FANFARE)
    }
}

@Composable
fun rememberBoardHaptics(): BoardHaptics {
    val view = LocalView.current
    val soundManager = LocalSoundManager.current
    return remember(view, soundManager) { BoardHaptics(view, soundManager) }
}
