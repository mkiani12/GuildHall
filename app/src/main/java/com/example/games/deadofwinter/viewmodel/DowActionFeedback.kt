package com.example.games.deadofwinter.viewmodel

import com.example.core.audio.BoardSfx
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowPacingDirector
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionOutcome
import com.example.games.deadofwinter.model.DowActionStory
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowExposureFace
import com.example.games.deadofwinter.model.DowSurvivorState

/**
 * Short-lived tabletop focus target published for the Risk-like action-focus camera.
 * Kept transport-free: it is derived in the ViewModel and consumed only by the match workspace.
 */
data class DowActionFocus(
    val sequence: Long,
    val actionType: String,
    val labelEn: String,
    val labelFa: String,
    val locationId: String?,
    val survivorId: String?,
    /**
     * True when the local viewer performed this action. The portrait workspace keeps its old
     * behavior (no blocking pulse for your own taps); the board camera animates every action.
     */
    val ownAction: Boolean = false,
)

/**
 * Pure mapping from an accepted engine action to (a) the focus target used by the optional
 * zoom/pulse camera and (b) the synthesized tabletop cues played by the ViewModel.
 */
object DowActionFeedback {

    fun label(type: String): Pair<String, String> = when (type) {
        DowActionTypes.MOVE -> "Move" to "حرکت"
        DowActionTypes.ATTACK_ZOMBIE, DowActionTypes.ATTACK_SURVIVOR, DowActionTypes.ATTACK_BANDIT ->
            "Attack" to "حمله"
        DowActionTypes.SEARCH, DowActionTypes.RESOLVE_SEARCH -> "Search" to "جست‌وجو"
        DowActionTypes.BARRICADE -> "Barricade" to "سنگر"
        DowActionTypes.CLEAN_WASTE -> "Clean Waste" to "پاک‌سازی زباله"
        DowActionTypes.PLAY_ITEM -> "Play Item" to "بازی کالا"
        DowActionTypes.ADD_TO_CRISIS -> "Crisis" to "بحران"
        DowActionTypes.SPEND_FOOD -> "Food" to "غذا"
        DowActionTypes.USE_ABILITY -> "Ability" to "توانایی"
        DowActionTypes.BUILD_IMPROVEMENT -> "Improvement" to "بهسازی"
        DowActionTypes.CONTAIN_RAXXON -> "Raxxon" to "راکسون"
        DowActionTypes.END_TURN -> "End Turn" to "پایان نوبت"
        DowActionTypes.RESOLVE_COLONY_PHASE -> "Colony Phase" to "مرحله کلنی"
        DowActionTypes.RESOLVE_CROSSROADS -> "Crossroads" to "چهارراه"
        DowActionTypes.DRAW_PANIC_CARD, DowActionTypes.RESOLVE_PANIC -> "Panic" to "وحشت"
        DowActionTypes.TOGGLE_REST -> "Rest" to "استراحت"
        DowActionTypes.DRAW_SCAVENGER_GEAR, DowActionTypes.RESOLVE_SCAVENGER_GEAR -> "Gear" to "تجهیزات"
        DowActionTypes.CHOOSE_BITE_SPREAD -> "Bite" to "گاز"
        DowActionTypes.VOTE_TO_EXILE, DowActionTypes.CAST_EXILE_VOTE -> "Vote" to "رأی"
        DowActionTypes.HAND_OFF -> "Hand Off" to "تحویل کالا"
        DowActionTypes.REQUEST_CARD -> "Request Card" to "درخواست کارت"
        DowActionTypes.RESPOND_CARD_REQUEST -> "Card Request" to "پاسخ به درخواست"
        DowActionTypes.ATTRACT -> "Attract" to "جذب"
        else -> "Action" to "اقدام"
    }

    fun focusFor(
        sequence: Long,
        previous: DowGameState?,
        next: DowGameState,
        action: DowAction?,
    ): DowActionFocus? {
        if (action == null) return null
        if (action.actionType == DowActionTypes.HEARTBEAT ||
            action.actionType == DowActionTypes.DISCONNECT ||
            action.actionType == DowActionTypes.RECLAIM_SEAT
        ) {
            return null
        }
        val actor = resolveFocusSurvivor(previous, next, action)
        val locationId = resolveFocusLocation(previous, next, action, actor)
        val (labelEn, labelFa) = label(action.actionType)
        return DowActionFocus(
            sequence = sequence,
            actionType = action.actionType,
            labelEn = labelEn,
            labelFa = labelFa,
            locationId = locationId,
            survivorId = actor?.instanceId,
        )
    }

    /**
     * Builds the 7-second story moment for one accepted action, regardless of who performed it.
     * Uses the pacing director's action storyboard when available and fills in every remaining
     * action type so no accepted action is left without a story.
     */
    fun storyFor(
        sequence: Long,
        previous: DowGameState?,
        next: DowGameState,
        action: DowAction?,
        outcome: DowActionOutcome,
        localPlayerId: String?,
    ): DowActionStory? {
        if (action == null) return null
        if (action.actionType == DowActionTypes.HEARTBEAT ||
            action.actionType == DowActionTypes.DISCONNECT ||
            action.actionType == DowActionTypes.RECLAIM_SEAT
        ) {
            return null
        }
        val actor = previous?.playerById(action.senderId) ?: next.playerById(action.senderId) ?: return null
        val (labelEn, labelFa) = label(action.actionType)
        val actorSurvivor = resolveFocusSurvivor(previous, next, action)
        val actorDef = actorSurvivor?.let { next.survivorCard(it.cardId) ?: previous?.survivorCard(it.cardId) }
        val targetSurvivor = action.targetSurvivorId?.let { id ->
            next.allSurvivors().firstOrNull { it.second.instanceId == id }?.second
                ?: previous?.allSurvivors()?.firstOrNull { it.second.instanceId == id }?.second
        }
        val targetOwnerId = targetSurvivor?.instanceId?.let { id ->
            next.players.firstOrNull { p -> p.survivors.any { it.instanceId == id } }?.id
                ?: previous?.players?.firstOrNull { p -> p.survivors.any { it.instanceId == id } }?.id
        }
        val targetColor = targetOwnerId?.let { next.playerById(it) ?: previous?.playerById(it) }?.colorIndex ?: 0

        val prevReference = previous ?: next
        val baseBeat = if (previous != null) {
            runCatching {
                DowPacingDirector.extractBotActionBeat(
                    previous = previous,
                    action = action,
                    outcome = outcome,
                    token = sequence,
                    allowRemoteHuman = true,
                )
            }.getOrNull()
        } else {
            null
        }
        val locId = action.locationId ?: action.destinationId ?: actorSurvivor?.locationId
            ?: next.activePlayer()?.livingSurvivors()?.firstOrNull()?.locationId ?: DowBoard.COLONY_ID
        val locEn = DowBoard.nameFor(locId, false)
        val locFa = DowBoard.nameFor(locId, true)
        val actorLabelEn = actorDef?.name ?: actor.name
        val actorLabelFa = actorDef?.nameFa ?: actor.name
        val item = action.itemId?.let { DowContent.itemById(it) }
        val foundCard = outcome.searchCards.firstOrNull()?.let { DowContent.itemById(it) }

        val fallbackHeadlineEn: String
        val fallbackHeadlineFa: String
        val fallbackDetailEn: String
        val fallbackDetailFa: String
        when (action.actionType) {
            DowActionTypes.ATTACK_SURVIVOR -> {
                val targetDef = targetSurvivor?.let { next.survivorCard(it.cardId) ?: previous?.survivorCard(it.cardId) }
                fallbackHeadlineEn = "$actorLabelEn attacked ${targetDef?.name ?: "another survivor"}"
                fallbackHeadlineFa = "$actorLabelFa به ${targetDef?.nameFa ?: "بازمانده دیگر"} حمله کرد"
                fallbackDetailEn = "Conflict at $locEn"
                fallbackDetailFa = "درگیری در $locFa"
            }
            DowActionTypes.CHOOSE_BITE_SPREAD -> {
                fallbackHeadlineEn = "Zombie bite spread at $locEn"
                fallbackHeadlineFa = "گازگرفتگی زامبی در $locFa گسترش یافت"
                fallbackDetailEn = action.biteChoice ?: "Bite chain resolved"
                fallbackDetailFa = "زنجیره گازگرفتگی حل شد"
            }
            DowActionTypes.TOGGLE_REST -> {
                val restingNow = actorSurvivor?.isResting == true
                fallbackHeadlineEn = if (restingNow) "$actorLabelEn is resting" else "$actorLabelEn woke up"
                fallbackHeadlineFa = if (restingNow) "$actorLabelFa در حال استراحت است" else "$actorLabelFa بیدار شد"
                fallbackDetailEn = if (restingNow) "Recovering at $locEn" else "Back on duty at $locEn"
                fallbackDetailFa = if (restingNow) "در حال بهبودی در $locFa" else "بازگشت به مأموریت در $locFa"
            }
            DowActionTypes.RESOLVE_CROSSROADS -> {
                fallbackHeadlineEn = "${actor.name} resolved a Crossroads card"
                fallbackHeadlineFa = "${actor.name} کارت چهارراه را حل کرد"
                fallbackDetailEn = "The story takes a new turn"
                fallbackDetailFa = "داستان مسیر تازه‌ای گرفت"
            }
            DowActionTypes.DRAW_PANIC_CARD, DowActionTypes.RESOLVE_PANIC -> {
                fallbackHeadlineEn = "Panic spread through the Colony"
                fallbackHeadlineFa = "وحشت در کلنی گسترش یافت"
                fallbackDetailEn = "Morale and order are tested"
                fallbackDetailFa = "روحیه و نظم آزمایش می‌شود"
            }
            DowActionTypes.VOTE_TO_EXILE -> {
                val targetName = action.targetPlayerId?.let { next.playerById(it)?.name ?: previous?.playerById(it)?.name } ?: "a player"
                fallbackHeadlineEn = "${actor.name} called an Exile Vote on $targetName"
                fallbackHeadlineFa = "${actor.name} درخواست رأی‌گیری تبعید برای $targetName داد"
                fallbackDetailEn = "The Colony Council is convened"
                fallbackDetailFa = "شورای کلنی تشکیل شد"
            }
            DowActionTypes.CAST_EXILE_VOTE -> {
                fallbackHeadlineEn = "${actor.name} cast an Exile vote: ${if (action.voteYes) "Exile" else "Keep"}"
                fallbackHeadlineFa = "${actor.name} رأی تبعید خود را ثبت کرد: ${if (action.voteYes) "تبعید" else "ماندن"}"
                fallbackDetailEn = "Sealed ballot counted"
                fallbackDetailFa = "رأی مخفی شمارش شد"
            }
            DowActionTypes.REQUEST_CARD -> {
                val targetName = action.targetPlayerId?.let { next.playerById(it)?.name ?: previous?.playerById(it)?.name } ?: "another player"
                fallbackHeadlineEn = "${actor.name} requested a card from $targetName"
                fallbackHeadlineFa = "${actor.name} از $targetName درخواست کارت کرد"
                fallbackDetailEn = "The given card will be revealed and played immediately"
                fallbackDetailFa = "کارت داده‌شده بلافاصله رو و بازی می‌شود"
            }
            DowActionTypes.RESPOND_CARD_REQUEST -> {
                val givenItem = action.itemId?.let { DowContent.itemById(it) }
                val requester = previous?.pendingCardRequest?.let { req ->
                    previous.playerById(req.requesterId) ?: next.playerById(req.requesterId)
                }
                val requesterName = requester?.name ?: "the requester"
                if (givenItem == null) {
                    fallbackHeadlineEn = "${actor.name} declined the card request"
                    fallbackHeadlineFa = "${actor.name} درخواست کارت را رد کرد"
                    fallbackDetailEn = "No card changed hands"
                    fallbackDetailFa = "کارتی جابه‌جا نشد"
                } else {
                    val itemNameEn = givenItem.name
                    val itemNameFa = givenItem.nameFa
                    fallbackHeadlineEn = "${actor.name} gave $itemNameEn to $requesterName — revealed and played immediately"
                    fallbackHeadlineFa = "${actor.name} کارت $itemNameFa را به $requesterName داد — فوراً رو و بازی شد"
                    fallbackDetailEn = if (givenItem.equippable) {
                        "Equipped directly to the requester's survivor; it never entered a hand."
                    } else {
                        "Effect resolved now; the card went to the waste pile and cannot be added to the Crisis."
                    }
                    fallbackDetailFa = if (givenItem.equippable) {
                        "مستقیماً روی بازمانده درخواست‌کننده تجهیز شد و وارد دست نشد."
                    } else {
                        "اثرش همان لحظه اجرا شد و کارت به زباله‌دان رفت؛ به بحران اضافه نمی‌شود."
                    }
                }
            }
            else -> {
                fallbackHeadlineEn = "${actorLabelEn} — $labelEn"
                fallbackHeadlineFa = "${actorLabelFa} — $labelFa"
                val itemSuffixEn = item?.let { " · ${it.name}" } ?: ""
                val itemSuffixFa = item?.let { " · ${it.nameFa}" } ?: ""
                fallbackDetailEn = "$locEn$itemSuffixEn"
                fallbackDetailFa = "$locFa$itemSuffixFa"
            }
        }
        var headlineEn = baseBeat?.headlineEn ?: fallbackHeadlineEn
        var headlineFa = baseBeat?.headlineFa ?: fallbackHeadlineFa
        var detailEn = baseBeat?.detailEn?.takeIf { it.isNotBlank() } ?: fallbackDetailEn
        var detailFa = baseBeat?.detailFa?.takeIf { it.isNotBlank() } ?: fallbackDetailFa
        if (foundCard != null) {
            val foundSuffixEn = " · Found ${foundCard.name}"
            val foundSuffixFa = " · یافت شد: ${foundCard.nameFa}"
            if (!detailEn.contains(foundCard.name)) detailEn = (detailEn + foundSuffixEn).trimStart(' ', '·')
            if (!detailFa.contains(foundCard.nameFa)) detailFa = (detailFa + foundSuffixFa).trimStart(' ', '·')
            if (!headlineEn.contains(foundCard.name)) headlineEn = headlineEn + foundSuffixEn
            if (!headlineFa.contains(foundCard.nameFa)) headlineFa = headlineFa + foundSuffixFa
        }
        val pendingSearch = next.pendingSearch
        if ((action.actionType == DowActionTypes.SEARCH || action.actionType == DowActionTypes.REPEAT_SEARCH) &&
            pendingSearch != null && pendingSearch.abilityExtraCount > 0
        ) {
            val abilityDef = pendingSearch.abilitySurvivorId?.let { id ->
                next.allSurvivors().firstOrNull { it.second.instanceId == id }?.second
            }?.let { next.survivorCard(it.cardId) }
            val abilityNameEn = abilityDef?.name ?: "Search ability"
            val abilityNameFa = abilityDef?.nameFa ?: abilityNameEn
            detailEn = listOf(detailEn, "Ability: $abilityNameEn revealed ${pendingSearch.abilityExtraCount} extra card(s)")
                .filter { it.isNotBlank() }.joinToString(" · ")
            detailFa = listOf(detailFa, "توانایی $abilityNameFa: ${pendingSearch.abilityExtraCount} کارت اضافه رو شد")
                .filter { it.isNotBlank() }.joinToString(" · ")
        }
        val exposureFace = outcome.rolls.firstOrNull {
            it.label == "Exposure" && !it.face.isNullOrBlank()
        }?.face
        val rollValues = outcome.rolls.filter { it.label != "Exposure" && it.label != "Noise Die" }.flatMap { it.values }
        val rollEn = when {
            exposureFace != null -> when (exposureFace.uppercase()) {
                DowExposureFace.BLANK.name -> "Exposure: Safe"
                DowExposureFace.WOUND.name -> "Exposure: Wound +1"
                DowExposureFace.FROSTBITE.name -> "Exposure: Frostbite +1"
                DowExposureFace.BITTEN.name -> "Exposure: BITTEN"
                else -> "Exposure rolled"
            }
            rollValues.isNotEmpty() -> "Rolled ${rollValues.joinToString(" · ")}"
            else -> ""
        }
        val rollFa = when {
            exposureFace != null -> when (exposureFace.uppercase()) {
                DowExposureFace.BLANK.name -> "تاس خطر: امن"
                DowExposureFace.WOUND.name -> "تاس خطر: زخم +۱"
                DowExposureFace.FROSTBITE.name -> "تاس خطر: سرمازدگی +۱"
                DowExposureFace.BITTEN.name -> "تاس خطر: گازگرفتگی"
                else -> "تاس خطر ریخته شد"
            }
            rollValues.isNotEmpty() -> "نتیجه تاس: ${rollValues.joinToString(" · ")}"
            else -> ""
        }
        val zombiesDelta = totalZombies(next) - totalZombies(prevReference)
        val woundsDelta = totalWounds(next) - totalWounds(prevReference)
        val frostbiteDelta = totalFrostbite(next) - totalFrostbite(prevReference)
        val barricadesDelta = totalBarricades(next) - totalBarricades(prevReference)
        val moraleDelta = next.colony.morale - prevReference.colony.morale
        val wasteDelta = next.colony.waste.size - prevReference.colony.waste.size
        val foodDelta = next.colony.food - prevReference.colony.food
        val cardsAdded = (baseBeat?.cardsDelta ?: 0).coerceAtLeast(
            when (action.actionType) {
                DowActionTypes.ADD_TO_CRISIS -> action.cardIds.size.coerceAtLeast(1)
                DowActionTypes.SEARCH, DowActionTypes.RESOLVE_SEARCH, DowActionTypes.REPEAT_SEARCH -> outcome.searchCards.size
                else -> 0
            },
        )
        return DowActionStory(
            id = sequence,
            actionType = action.actionType,
            actorName = actor.name,
            actorColorIndex = actor.colorIndex,
            actorIsBot = actor.isBot,
            actorIsLocal = localPlayerId == actor.id && !actor.isBot,
            survivorCardId = actorSurvivor?.cardId,
            survivorNameEn = actorDef?.name,
            survivorNameFa = actorDef?.nameFa,
            targetSurvivorCardId = targetSurvivor?.cardId,
            targetColorIndex = targetColor,
            fromLocationId = baseBeat?.originLocationId ?: actorSurvivor?.locationId,
            toLocationId = baseBeat?.destinationLocationId ?: locId,
            labelEn = labelEn,
            labelFa = labelFa,
            headlineEn = headlineEn,
            headlineFa = headlineFa,
            detailEn = detailEn,
            detailFa = detailFa,
            itemId = action.itemId,
            foundItemId = foundCard?.id,
            rollSummaryEn = rollEn,
            rollSummaryFa = rollFa,
            zombiesDelta = zombiesDelta,
            woundsDelta = woundsDelta,
            frostbiteDelta = frostbiteDelta,
            moraleDelta = moraleDelta,
            barricadesDelta = barricadesDelta,
            wasteDelta = wasteDelta,
            foodDelta = foodDelta,
            cardsAdded = cardsAdded,
        )
    }

    /** Converts a remote/nearby board-diff storyboard beat into a universal story moment. */
    fun storyForBeat(
        sequence: Long,
        previous: DowGameState?,
        next: DowGameState,
        beat: com.example.games.deadofwinter.engine.DowBotActionBeat,
        localPlayerId: String?,
    ): DowActionStory {
        val actorPrev = previous?.playerById(beat.actorId) ?: next.playerById(beat.actorId)
        val actorNext = next.playerById(beat.actorId) ?: actorPrev
        val actor = actorNext ?: actorPrev
        val survivor = actorPrev?.livingSurvivors()?.firstOrNull { surv ->
            val def = previous?.survivorCard(surv.cardId) ?: next.survivorCard(surv.cardId)
            beat.survivorNameEn != null && def?.name == beat.survivorNameEn
        } ?: actorPrev?.livingSurvivors()?.firstOrNull()
        val survivorDef = survivor?.let { previous?.survivorCard(it.cardId) ?: next.survivorCard(it.cardId) }
        val actionType = when (beat.kind) {
            com.example.games.deadofwinter.engine.DowBotActionKind.MOVE -> DowActionTypes.MOVE
            com.example.games.deadofwinter.engine.DowBotActionKind.ATTACK_ZOMBIE -> DowActionTypes.ATTACK_ZOMBIE
            com.example.games.deadofwinter.engine.DowBotActionKind.ATTACK_BANDIT -> DowActionTypes.ATTACK_BANDIT
            com.example.games.deadofwinter.engine.DowBotActionKind.SEARCH -> DowActionTypes.SEARCH
            com.example.games.deadofwinter.engine.DowBotActionKind.ZOMBIE_SPAWN -> DowActionTypes.SEARCH
            com.example.games.deadofwinter.engine.DowBotActionKind.BARRICADE -> DowActionTypes.BARRICADE
            com.example.games.deadofwinter.engine.DowBotActionKind.CLEAN_WASTE -> DowActionTypes.CLEAN_WASTE
            com.example.games.deadofwinter.engine.DowBotActionKind.ADD_TO_CRISIS -> DowActionTypes.ADD_TO_CRISIS
            com.example.games.deadofwinter.engine.DowBotActionKind.PLAY_ITEM -> DowActionTypes.PLAY_ITEM
            com.example.games.deadofwinter.engine.DowBotActionKind.USE_ABILITY -> DowActionTypes.USE_ABILITY
            com.example.games.deadofwinter.engine.DowBotActionKind.EXILE_CALL -> DowActionTypes.VOTE_TO_EXILE
            com.example.games.deadofwinter.engine.DowBotActionKind.END_TURN -> DowActionTypes.END_TURN
            else -> DowActionTypes.END_TURN
        }
        val (labelEn, labelFa) = label(actionType)
        val prevRef = previous ?: next
        return DowActionStory(
            id = sequence,
            actionType = actionType,
            actorName = beat.actorName,
            actorColorIndex = beat.actorColorIndex,
            actorIsBot = beat.actorIsBot,
            actorIsLocal = localPlayerId == beat.actorId && !beat.actorIsBot,
            survivorCardId = survivor?.cardId,
            survivorNameEn = survivorDef?.name ?: beat.survivorNameEn,
            survivorNameFa = survivorDef?.nameFa ?: beat.survivorNameFa,
            fromLocationId = beat.originLocationId,
            toLocationId = beat.destinationLocationId,
            labelEn = labelEn,
            labelFa = labelFa,
            headlineEn = beat.headlineEn,
            headlineFa = beat.headlineFa,
            detailEn = beat.detailEn,
            detailFa = beat.detailFa,
            rollSummaryEn = beat.exposureFace?.let { face ->
                when (face.uppercase()) {
                    DowExposureFace.BLANK.name -> "Exposure: Safe"
                    DowExposureFace.WOUND.name -> "Exposure: Wound +1"
                    DowExposureFace.FROSTBITE.name -> "Exposure: Frostbite +1"
                    DowExposureFace.BITTEN.name -> "Exposure: BITTEN"
                    else -> ""
                }
            }.orEmpty(),
            rollSummaryFa = beat.exposureFace?.let { face ->
                when (face.uppercase()) {
                    DowExposureFace.BLANK.name -> "تاس خطر: امن"
                    DowExposureFace.WOUND.name -> "تاس خطر: زخم +۱"
                    DowExposureFace.FROSTBITE.name -> "تاس خطر: سرمازدگی +۱"
                    DowExposureFace.BITTEN.name -> "تاس خطر: گازگرفتگی"
                    else -> ""
                }
            }.orEmpty(),
            zombiesDelta = totalZombies(next) - totalZombies(prevRef),
            woundsDelta = totalWounds(next) - totalWounds(prevRef),
            frostbiteDelta = totalFrostbite(next) - totalFrostbite(prevRef),
            moraleDelta = next.colony.morale - prevRef.colony.morale,
            barricadesDelta = totalBarricades(next) - totalBarricades(prevRef),
            wasteDelta = next.colony.waste.size - prevRef.colony.waste.size,
            foodDelta = next.colony.food - prevRef.colony.food,
            cardsAdded = beat.cardsDelta,
        )
    }

    fun totalWounds(state: DowGameState): Int =
        state.players.sumOf { player -> player.survivors.sumOf { it.wounds } }

    fun totalBarricades(state: DowGameState): Int =
        state.colony.entranceBarricades.sum() + state.locations.values.sumOf { it.barricades }

    fun sfxFor(
        previous: DowGameState?,
        next: DowGameState,
        action: DowAction?,
        outcome: DowActionOutcome,
    ): List<BoardSfx> {
        if (previous == null && action == null) return emptyList()
        val cues = mutableListOf<BoardSfx>()
        if (action != null) {
            val fuelUsed = action.itemId?.let { DowContent.itemById(it)?.playEffect == DowPlayEffect.FUEL_MOVE } == true
            when (action.actionType) {
                DowActionTypes.MOVE -> cues += if (fuelUsed) BoardSfx.DOW_FUEL else BoardSfx.DOW_MOVE
                DowActionTypes.PLAY_ITEM -> if (fuelUsed) cues += BoardSfx.DOW_FUEL
                DowActionTypes.ATTRACT -> cues += BoardSfx.DOW_WALK
            }
        }

        val frostBefore = previous?.let(::totalFrostbite) ?: 0
        val frostAfter = totalFrostbite(next)
        if (frostAfter > frostBefore) cues += BoardSfx.DOW_FROSTBITE

        val damageBefore = previous?.let(::totalDamage) ?: 0
        if (totalDamage(next) > damageBefore && frostAfter <= frostBefore) {
            cues += BoardSfx.DOW_DAMAGE
        }

        val zombiesBefore = previous?.let(::totalZombies) ?: 0
        val zombiesAfter = totalZombies(next)
        if (zombiesAfter > zombiesBefore) cues += BoardSfx.DOW_ZOMBIE_ADDED

        if (next.activeCrossroads?.cardId != previous?.activeCrossroads?.cardId &&
            next.activeCrossroads != null
        ) {
            cues += BoardSfx.DOW_CROSSROADS
        }

        // A triggering crossroads also deserves its parchment cue even if the outcome is
        // transported separately (e.g. host-published state without a local action).
        if (outcome.triggeredCrossroadsId != null && BoardSfx.DOW_CROSSROADS !in cues) {
            cues += BoardSfx.DOW_CROSSROADS
        }
        return cues.distinct()
    }

    fun totalZombies(state: DowGameState): Int =
        state.colony.entranceZombies.sum() + (state.raxxon?.specialZombies ?: 0) +
            state.locations.values.sumOf { it.zombies + it.specialZombies + it.bandits }

    fun totalDamage(state: DowGameState): Int =
        state.players.sumOf { player ->
            player.survivors.sumOf { survivor ->
                survivor.wounds + survivor.despair + (if (survivor.isDead) 1 else 0)
            }
        }

    fun totalFrostbite(state: DowGameState): Int =
        state.players.sumOf { player -> player.survivors.sumOf { it.frostbite } }

    private fun resolveFocusSurvivor(
        previous: DowGameState?,
        next: DowGameState,
        action: DowAction,
    ): DowSurvivorState? {
        val pendingSearchSurvivorId = if (
            action.actionType == DowActionTypes.RESOLVE_SEARCH ||
            action.actionType == DowActionTypes.REPEAT_SEARCH
        ) {
            (previous?.pendingSearch ?: next.pendingSearch)?.survivorId
        } else {
            null
        }
        val explicitId = action.survivorId ?: pendingSearchSurvivorId ?: action.targetSurvivorId
        if (explicitId != null) {
            val explicit = next.allSurvivors().firstOrNull { it.second.instanceId == explicitId }?.second
            if (explicit != null) return explicit
            previous?.allSurvivors()?.firstOrNull { it.second.instanceId == explicitId }?.let { return it.second }
        }
        val actorId = action.senderId
        if (actorId.isNotBlank()) {
            val actorPlayer = next.playerById(actorId) ?: previous?.playerById(actorId)
            actorPlayer?.livingSurvivors()?.firstOrNull()?.let { return it }
        }
        return next.activePlayer()?.livingSurvivors()?.firstOrNull()
    }

    private fun resolveFocusLocation(
        previous: DowGameState?,
        next: DowGameState,
        action: DowAction,
        survivor: DowSurvivorState?,
    ): String? {
        if (action.actionType == DowActionTypes.END_TURN) {
            val prior = previous?.activePlayer()?.livingSurvivors()?.firstOrNull()
            if (prior != null) return prior.locationId
        }
        if (action.actionType == DowActionTypes.RESOLVE_COLONY_PHASE ||
            action.actionType == DowActionTypes.CLEAN_WASTE ||
            action.actionType == DowActionTypes.SPEND_FOOD ||
            action.actionType == DowActionTypes.ADD_TO_CRISIS ||
            action.actionType == DowActionTypes.RESOLVE_PANIC ||
            action.actionType == DowActionTypes.DRAW_PANIC_CARD
        ) {
            return DowBoard.COLONY_ID
        }
        return survivor?.locationId
            ?: action.destinationId
            ?: action.locationId
            ?: next.activePlayer()?.livingSurvivors()?.firstOrNull()?.locationId
            ?: DowBoard.COLONY_ID
    }
}
