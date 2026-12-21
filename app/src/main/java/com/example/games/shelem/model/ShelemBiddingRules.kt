package com.example.games.shelem.model

/**
 * Pure bidding composer for the Shelem match console.
 *
 * The engine remains the single authority for legal bids. This file only
 * turns [ShelemRules.validBidAmounts] into a cursor the UI can walk with
 * minus / plus without ever dispatching a bid. Nothing here mutates a
 * [ShelemMatchState] or talks to Compose/Android, so it runs on the JVM.
 *
 * Semantics mirrored from [com.example.games.shelem.engine.ShelemEngine]:
 *  - an opening bid is at least [ShelemRules.minimumBid] (100 by default);
 *  - a raise must beat the current highest bid;
 *  - every bid is aligned to [ShelemRules.bidStep] (5 by default);
 *  - the ceiling is [ShelemRules.maxBid] (all points on the table).
 *
 * For the default rules an aligned highest bid of 130 therefore opens the
 * draft at 135. A corrupted/non-aligned highest bid of 132 opens at the
 * next legal amount, which is 135, not 137: the engine only requires
 * `amount > highestBid` plus step alignment.
 */
data class ShelemBidDraft(
    val amounts: List<Int>,
    val minIndex: Int,
    val maxIndex: Int,
    val index: Int,
) {
    /** No legal bid exists (for example `bidStep <= 0`). */
    val isEmpty: Boolean
        get() = amounts.isEmpty()

    /**
     * Currently selected amount, or 0 when the draft has no legal amount.
     * Never throws for an out-of-range index.
     */
    val value: Int
        get() = amounts.getOrElse(index) { 0 }

    /** Lowest amount this draft may confirm, or null when nothing is legal. */
    val minimumAmount: Int?
        get() = amounts.getOrNull(minIndex)

    /** Table total / slam amount, or null when nothing is legal. */
    val maximumAmount: Int?
        get() = amounts.getOrNull(maxIndex)

    /** True when [index] can actually be confirmed (bounds + list sanity). */
    val isWithinBounds: Boolean
        get() = amounts.isNotEmpty() &&
            minIndex in amounts.indices &&
            maxIndex in amounts.indices &&
            index in minIndex..maxIndex

    val isAtMinimum: Boolean
        get() = isWithinBounds && index == minIndex

    val isAtMaximum: Boolean
        get() = isWithinBounds && index == maxIndex

    /** Minus is enabled only above the turn's floor. */
    val canDecrease: Boolean
        get() = isWithinBounds && index > minIndex

    /** Plus is enabled only below the table total. */
    val canIncrease: Boolean
        get() = isWithinBounds && index < maxIndex

    /** True when the cursor sits on the largest legal amount (Super Shelem). */
    val isSlam: Boolean
        get() = isWithinBounds && index == maxIndex && maxIndex == amounts.lastIndex

    /**
     * Moves one step up, never past [maxIndex]. Used only to change your
     * mind before confirming; it does not dispatch a bid.
     */
    fun increase(): ShelemBidDraft =
        if (canIncrease) copy(index = index + 1) else this

    /**
     * Moves one step down, never past [minIndex]. A draft can never be
     * lowered under the current minimum bid.
     */
    fun decrease(): ShelemBidDraft =
        if (canDecrease) copy(index = index - 1) else this

    /** Alias for [increase], matching the console's plus control. */
    fun plus(): ShelemBidDraft = increase()

    /** Alias for [decrease], matching the console's minus control. */
    fun minus(): ShelemBidDraft = decrease()

    /** Re-opens the cursor at the current minimum (a new turn or a rejected bid). */
    fun reset(): ShelemBidDraft = copy(index = minIndex)

    /**
     * Jumps to the table total (the SUPER SHELEM shortcut). Confirmation is still
     * a separate user action; this only moves the cursor.
     */
    fun setToSlam(): ShelemBidDraft =
        if (maxIndex in amounts.indices) copy(index = maxIndex) else this

    companion object {
        /**
         * Builds a draft from the legal ladder. [minIndex] is the first
         * amount strictly above [highestBid] when a bid already exists,
         * otherwise the opening amount. If no legal raise remains,
         * [minIndex] points one past the ladder and the draft cannot be
         * submitted (the UI shows the ceiling disabled).
         */
        fun open(amounts: List<Int>, highestBid: Int): ShelemBidDraft {
            if (amounts.isEmpty()) {
                return ShelemBidDraft(amounts = emptyList(), minIndex = 0, maxIndex = -1, index = 0)
            }
            val maxIndex = amounts.lastIndex
            val firstLegal = if (highestBid > 0) {
                amounts.indexOfFirst { it > highestBid }
            } else {
                0
            }
            val minIndex = if (firstLegal >= 0) firstLegal else amounts.size
            val index = if (minIndex in amounts.indices) minIndex else maxIndex
            return ShelemBidDraft(
                amounts = amounts,
                minIndex = minIndex,
                maxIndex = maxIndex,
                index = index,
            )
        }
    }
}

/**
 * Static helpers shared by the match console. Every function is pure and
 * idempotent so a rejected online/nearby bid can keep the same draft for a
 * retry.
 */
object ShelemBiddingRules {

    /** The legal ladder for this table, straight from [ShelemRules]. */
    fun amountsFor(rules: ShelemRules): List<Int> = rules.validBidAmounts

    fun open(rules: ShelemRules, highestBid: Int): ShelemBidDraft =
        ShelemBidDraft.open(rules.validBidAmounts, highestBid)

    fun open(amounts: List<Int>, highestBid: Int): ShelemBidDraft =
        ShelemBidDraft.open(amounts, highestBid)

    /** Lowest amount a player may bid right now, or null when none is legal. */
    fun nextMinimumAmount(rules: ShelemRules, highestBid: Int): Int? =
        open(rules, highestBid).let { if (it.isWithinBounds) it.value else null }

    /** Opening amount for this table (100 for the default rules). */
    fun openingAmount(rules: ShelemRules): Int? =
        rules.validBidAmounts.firstOrNull()

    /** Table total, also the Shelem contract. */
    fun maximumAmount(rules: ShelemRules): Int = rules.maxBid

    fun increase(draft: ShelemBidDraft): ShelemBidDraft = draft.increase()

    fun decrease(draft: ShelemBidDraft): ShelemBidDraft = draft.decrease()

    /** Alias for [increase]. */
    fun plus(draft: ShelemBidDraft): ShelemBidDraft = draft.plus()

    /** Alias for [decrease]. */
    fun minus(draft: ShelemBidDraft): ShelemBidDraft = draft.minus()

    fun reset(draft: ShelemBidDraft): ShelemBidDraft = draft.reset()

    fun setToSlam(draft: ShelemBidDraft): ShelemBidDraft = draft.setToSlam()

    /**
     * The only predicate the confirm button should use.
     *
     * This is deliberately stricter than "index in minIndex..maxIndex": it
     * also re-checks the engine's contract (turn, passed seat, amount above
     * the highest bid, step alignment and the table bounds). That way a
     * corrupted or stale draft can never dispatch a bid the engine would
     * reject.
     */
    fun canSubmit(
        draft: ShelemBidDraft,
        rules: ShelemRules,
        bidding: ShelemBiddingState?,
        seat: Int,
        canAct: Boolean,
    ): Boolean {
        if (!canAct) return false
        if (bidding == null || bidding.currentSeat != seat) return false
        if (draft.isEmpty || !draft.isWithinBounds) return false
        if (bidding.hasPassed(seat)) return false
        val amount = draft.value
        return amount > bidding.highestBid &&
            amount >= rules.minimumBid &&
            amount <= rules.maxBid &&
            rules.bidStep > 0 &&
            amount % rules.bidStep == 0 &&
            amount in rules.validBidAmounts
    }

    /**
     * Pass is separate from the stepper and never shares the confirm path.
     * Mirrors ShelemEngine.passBid: a passed seat and the current highest
     * bidder cannot pass.
     */
    fun passEnabled(
        bidding: ShelemBiddingState?,
        seat: Int,
        canAct: Boolean,
    ): Boolean {
        if (!canAct || bidding == null) return false
        if (bidding.currentSeat != seat) return false
        if (bidding.hasPassed(seat)) return false
        if (bidding.highestBid > 0 && bidding.highestBidderSeat == seat) return false
        return true
    }
}
