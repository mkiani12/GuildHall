package com.example.games.shelem.ui.screens

import com.example.games.shelem.model.ShelemRules

/**
 * Presentational block-deal choreography step for the portrait tabletop stage.
 *
 * One packet flies to each seat in counter-clockwise order starting left of the
 * dealer, followed by the widow packet. The engine's underlying round-robin
 * shuffle and deal remain untouched.
 */
data class ShelemDealStep(
    val seat: Int?,
    val count: Int,
    val startAtMs: Int,
    val flightMs: Int,
    val isWidow: Boolean,
)

data class ShelemDealPlan(
    val token: String,
    val steps: List<ShelemDealStep>,
    val totalMs: Int,
    val localRevealAtMs: Int,
)

/**
 * Computes a deterministic block-deal schedule that stays comfortably inside
 * the 1.2s animation budget for 3-, 4-, and 5-player tables.
 */
fun shelemDealPlan(
    token: String,
    dealerSeat: Int,
    seatCount: Int,
    viewerSeat: Int?,
    rules: ShelemRules,
): ShelemDealPlan {
    val safeSeats = seatCount.coerceIn(3, 5)
    val gapMs = when (safeSeats) {
        3 -> 210
        4 -> 175
        else -> 150
    }
    val flightMs = 230
    val revealOffsetMs = 184 // 80% of flightMs

    val steps = buildList {
        for (offset in 1..safeSeats) {
            val seat = (dealerSeat + offset) % safeSeats
            val index = offset - 1
            add(
                ShelemDealStep(
                    seat = seat,
                    count = rules.cardsPerPlayer,
                    startAtMs = index * gapMs,
                    flightMs = flightMs,
                    isWidow = false,
                ),
            )
        }
        add(
            ShelemDealStep(
                seat = null,
                count = rules.widowSize,
                startAtMs = safeSeats * gapMs,
                flightMs = flightMs,
                isWidow = true,
            ),
        )
    }

    val totalMs = (safeSeats + 1) * gapMs + flightMs
    val viewerIndex = viewerSeat?.let { target ->
        steps.indexOfFirst { !it.isWidow && it.seat == target }
    }?.takeIf { it >= 0 } ?: 0
    val localRevealAtMs = viewerIndex * gapMs + revealOffsetMs

    return ShelemDealPlan(
        token = token,
        steps = steps,
        totalMs = totalMs,
        localRevealAtMs = localRevealAtMs,
    )
}
