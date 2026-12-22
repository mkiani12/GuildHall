package com.example.games.deadofwinter.engine

import androidx.compose.runtime.Immutable
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionOutcome
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowColonyReport
import com.example.games.deadofwinter.model.DowExposureFace
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPhase

enum class DowBotActionKind {
    MOVE,
    ATTACK_ZOMBIE,
    ATTACK_BANDIT,
    SEARCH,
    BARRICADE,
    CLEAN_WASTE,
    ADD_TO_CRISIS,
    PLAY_ITEM,
    USE_ABILITY,
    ZOMBIE_SPAWN,
    EXILE_CALL,
    END_TURN,
}

@Immutable
data class DowBotActionBeat(
    val id: Long,
    val kind: DowBotActionKind,
    val actorId: String,
    val actorName: String,
    val actorColorIndex: Int,
    val actorAvatarId: Int,
    val actorIsBot: Boolean = true,
    val survivorNameEn: String? = null,
    val survivorNameFa: String? = null,
    val originLocationId: String? = null,
    val destinationLocationId: String? = null,
    val exposureFace: String? = null,
    val zombieDelta: Int = 0,
    val barricadeDelta: Int = 0,
    val cardsDelta: Int = 0,
    val headlineEn: String,
    val headlineFa: String,
    val detailEn: String = "",
    val detailFa: String = "",
    val durationMs: Long = 1_250L,
) {
    /** Location IDs that should illuminate on the board atlas during this beat. */
    fun highlightedLocationIds(): Set<String> = buildSet {
        originLocationId?.let(::add)
        destinationLocationId?.let(::add)
    }
}

enum class DowColonyPhaseStep(val index: Int) {
    FOOD(0),
    WASTE(1),
    CRISIS(2),
    ZOMBIES(3),
    ROUND_ADVANCE(4);

    fun nextOrNull(): DowColonyPhaseStep? = entries.getOrNull(index + 1)

    companion object {
        const val TOTAL_STEPS = 5
    }
}

@Immutable
data class DowColonyPhaseSequence(
    val id: Long,
    val report: DowColonyReport,
    val step: DowColonyPhaseStep = DowColonyPhaseStep.FOOD,
) {
    val totalSteps: Int
        get() = report.completedSteps.coerceIn(1, DowColonyPhaseStep.TOTAL_STEPS)
    val lastStepIndex: Int
        get() = (totalSteps - 1).coerceIn(0, DowColonyPhaseStep.entries.lastIndex)
    val isLastStep: Boolean
        get() = step.index >= lastStepIndex
    val stepNumber: Int
        get() = (step.index + 1).coerceAtMost(totalSteps)

    fun advanceOrNull(): DowColonyPhaseSequence? {
        if (isLastStep) return null
        val next = step.nextOrNull() ?: return null
        return copy(step = next)
    }
}

/**
 * Pure pacing, pause-gate, Exile vote deferral, and bot animation storyboard logic
 * for Dead of Winter.
 */
object DowPacingDirector {

    const val COLONY_STEP_AUTO_ADVANCE_MS = 3_400L
    const val BOT_STEP_ANIMATED_PRE_DELAY_MS = 480L
    const val BOT_STEP_FAST_DELAY_MS = 230L
    const val EXILE_BOT_REVEAL_ANIMATED_MS = 560L
    const val EXILE_BOT_REVEAL_FAST_MS = 85L

    /**
     * Returns true when any human player still needs to cast a ballot in the active Exile Council.
     * While true, ALL bot votes are held sealed and the rest of the game loop stays completely paused.
     */
    fun isWaitingOnHumanExileVote(state: DowGameState): Boolean {
        val pending = state.pendingExile ?: return false
        return pending.waitingFor.any { id -> state.playerById(id)?.isBot == false }
    }

    /**
     * Returns true ONLY when the human(s) have already cast their Exile ballot and one or more
     * bots remain in `pendingExile.waitingFor` ready to reveal their sealed votes.
     */
    fun canBotCastExileVoteNow(state: DowGameState): Boolean {
        val pending = state.pendingExile ?: return false
        if (isWaitingOnHumanExileVote(state)) return false
        return pending.waitingFor.any { id -> state.playerById(id)?.isBot == true }
    }

    /**
     * Global modal & animation pause gate: returns true whenever automated bot turns or automatic
     * Colony Phase resolution MUST pause until the player dismisses/resolves the active overlay.
     */
    fun shouldPauseBotLoop(
        state: DowGameState,
        privacyCurtainOpen: Boolean,
        colonySequenceActive: Boolean,
        colonyReportOpen: Boolean,
        starvationOverlayOpen: Boolean,
        crisisOverlayOpen: Boolean,
        moraleExilePromptOpen: Boolean,
        exileVerdictOpen: Boolean,
        manualExileOverlayOpen: Boolean,
        activeBotBeatPlaying: Boolean,
    ): Boolean {
        if (state.isOver()) return true
        if (privacyCurtainOpen) return true
        if (colonySequenceActive || colonyReportOpen || starvationOverlayOpen) return true
        if (crisisOverlayOpen) return true
        if (moraleExilePromptOpen || exileVerdictOpen || manualExileOverlayOpen) return true
        if (activeBotBeatPlaying) return true

        // Pending Exile: pause completely while waiting on any human ballot!
        if (state.pendingExile != null) {
            return isWaitingOnHumanExileVote(state)
        }

        // Human-facing blocking game states
        if (state.activeCrossroads != null) {
            val active = state.activeCrossroads
            if (state.crossroadsIsVote(active)) {
                // Pause only while a human still owes a vote; bots may cast their own ballots.
                if (state.crossroadsWaitingFor(active).any { state.playerById(it)?.isBot == false }) return true
            } else {
                val crossroadsOwner = state.playerById(active.playerId)
                if (crossroadsOwner?.isBot != true) return true
            }
        }
        if (state.activePanic != null) return true
        if (state.pendingSearch != null && state.playerById(state.pendingSearch.playerId)?.isBot != true) return true
        if (state.pendingScavenge != null && state.playerById(state.pendingScavenge.playerId)?.isBot != true) return true
        if (state.pendingBite != null) {
            val biteActor = state.pendingBite.waitingForPlayerId ?: state.pendingBite.targetPlayerId
            if (state.playerById(biteActor)?.isBot != true) return true
        }
        return false
    }

    fun botVoteDelayMs(animationsEnabled: Boolean): Long =
        if (animationsEnabled) EXILE_BOT_REVEAL_ANIMATED_MS else EXILE_BOT_REVEAL_FAST_MS

    fun botTurnDelayMs(animationsEnabled: Boolean, isColonyPhase: Boolean): Long = when {
        !animationsEnabled -> BOT_STEP_FAST_DELAY_MS
        isColonyPhase -> 700L
        else -> BOT_STEP_ANIMATED_PRE_DELAY_MS
    }

    /**
     * Converts a newly executed opponent action (bot or remote human) into an animated visual beat
     * for the Compact Frosted Stage Banner and synchronized board highlights.
     */
    fun extractBotActionBeat(
        previous: DowGameState,
        action: DowAction,
        outcome: DowActionOutcome,
        token: Long = System.nanoTime(),
        allowRemoteHuman: Boolean = false,
    ): DowBotActionBeat? {
        val actor = previous.playerById(action.senderId) ?: previous.activePlayer() ?: return null
        if (!actor.isBot && !allowRemoteHuman) return null

        val prevSurvivor = action.survivorId?.let { actor.survivorById(it) }
            ?: actor.livingSurvivors().firstOrNull()
        val survDef = prevSurvivor?.let { previous.survivorCard(it.cardId) }
        val survNameEn = survDef?.name
        val survNameFa = survDef?.nameFa
        val prevLocId = prevSurvivor?.locationId ?: action.locationId ?: DowBoard.COLONY_ID
        val exposureFace = outcome.rolls.firstOrNull { !it.face.isNullOrBlank() }?.face
        val exposureSuffixEn = exposureSummaryEn(exposureFace)
        val exposureSuffixFa = exposureSummaryFa(exposureFace)

        val next = outcome.state
        val prevTotalZombies = totalZombies(previous)
        val nextTotalZombies = totalZombies(next)
        val zombieDelta = nextTotalZombies - prevTotalZombies

        fun locEn(id: String?): String = when {
            id == null || id == DowBoard.COLONY_ID -> "Colony"
            else -> DowBoard.locationById(id)?.nameEn ?: id
        }

        fun locFa(id: String?): String = when {
            id == null || id == DowBoard.COLONY_ID -> "کلنی"
            else -> DowBoard.locationById(id)?.nameFa ?: id
        }

        val beat = when (action.actionType) {
            DowActionTypes.MOVE -> {
                val destId = action.destinationId ?: prevLocId
                DowBotActionBeat(
                    id = token,
                    kind = DowBotActionKind.MOVE,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorColorIndex = actor.colorIndex,
                    actorAvatarId = actor.avatarId,
                    actorIsBot = actor.isBot,
                    survivorNameEn = survNameEn,
                    survivorNameFa = survNameFa,
                    originLocationId = prevLocId,
                    destinationLocationId = destId,
                    exposureFace = exposureFace,
                    headlineEn = "${survNameEn ?: actor.name} travelled to ${locEn(destId)}",
                    headlineFa = "${survNameFa ?: actor.name} به ${locFa(destId)} سفر کرد",
                    detailEn = "${locEn(prevLocId)} → ${locEn(destId)}$exposureSuffixEn",
                    detailFa = "${locFa(prevLocId)} ← ${locFa(destId)}$exposureSuffixFa",
                    durationMs = 1_350L,
                )
            }

            DowActionTypes.ATTRACT -> {
                val targetLoc = action.locationId ?: prevLocId
                DowBotActionBeat(
                    id = token,
                    kind = DowBotActionKind.MOVE,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorColorIndex = actor.colorIndex,
                    actorAvatarId = actor.avatarId,
                    actorIsBot = actor.isBot,
                    survivorNameEn = survNameEn,
                    survivorNameFa = survNameFa,
                    originLocationId = targetLoc,
                    destinationLocationId = prevLocId,
                    headlineEn = "${survNameEn ?: actor.name} lured zombies toward ${locEn(prevLocId)}",
                    headlineFa = "${survNameFa ?: actor.name} زامبی‌ها را به ${locFa(prevLocId)} کشاند",
                    detailEn = "${locEn(targetLoc)} → ${locEn(prevLocId)}",
                    detailFa = "${locFa(targetLoc)} ← ${locFa(prevLocId)}",
                    durationMs = 1_200L,
                )
            }

            DowActionTypes.ATTACK_ZOMBIE -> {
                val killed = (-zombieDelta).coerceAtLeast(1)
                DowBotActionBeat(
                    id = token,
                    kind = DowBotActionKind.ATTACK_ZOMBIE,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorColorIndex = actor.colorIndex,
                    actorAvatarId = actor.avatarId,
                    actorIsBot = actor.isBot,
                    survivorNameEn = survNameEn,
                    survivorNameFa = survNameFa,
                    destinationLocationId = prevLocId,
                    exposureFace = exposureFace,
                    zombieDelta = -killed,
                    headlineEn = "${survNameEn ?: actor.name} killed $killed zombie at ${locEn(prevLocId)}",
                    headlineFa = "${survNameFa ?: actor.name} $killed زامبی را در ${locFa(prevLocId)} کشت",
                    detailEn = "Combat at ${locEn(prevLocId)}$exposureSuffixEn",
                    detailFa = "نبرد در ${locFa(prevLocId)}$exposureSuffixFa",
                    durationMs = 1_300L,
                )
            }

            DowActionTypes.ATTACK_BANDIT -> {
                DowBotActionBeat(
                    id = token,
                    kind = DowBotActionKind.ATTACK_BANDIT,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorColorIndex = actor.colorIndex,
                    actorAvatarId = actor.avatarId,
                    actorIsBot = actor.isBot,
                    survivorNameEn = survNameEn,
                    survivorNameFa = survNameFa,
                    destinationLocationId = prevLocId,
                    exposureFace = exposureFace,
                    headlineEn = "${survNameEn ?: actor.name} fought bandits at ${locEn(prevLocId)}",
                    headlineFa = "${survNameFa ?: actor.name} با راهزنان در ${locFa(prevLocId)} جنگید",
                    detailEn = "${locEn(prevLocId)}$exposureSuffixEn",
                    detailFa = "${locFa(prevLocId)}$exposureSuffixFa",
                    durationMs = 1_250L,
                )
            }

            DowActionTypes.SEARCH, DowActionTypes.RESOLVE_SEARCH, DowActionTypes.REPEAT_SEARCH -> {
                val lured = zombieDelta > 0
                DowBotActionBeat(
                    id = token,
                    kind = if (lured) DowBotActionKind.ZOMBIE_SPAWN else DowBotActionKind.SEARCH,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorColorIndex = actor.colorIndex,
                    actorAvatarId = actor.avatarId,
                    actorIsBot = actor.isBot,
                    survivorNameEn = survNameEn,
                    survivorNameFa = survNameFa,
                    destinationLocationId = prevLocId,
                    zombieDelta = zombieDelta.coerceAtLeast(0),
                    cardsDelta = 1,
                    headlineEn = if (lured) {
                        "Noise lured +$zombieDelta zombie at ${locEn(prevLocId)}!"
                    } else {
                        "${survNameEn ?: actor.name} searched ${locEn(prevLocId)}"
                    },
                    headlineFa = if (lured) {
                        "سر و صدا +$zombieDelta زامبی به ${locFa(prevLocId)} کشاند!"
                    } else {
                        "${survNameFa ?: actor.name} در ${locFa(prevLocId)} جستجو کرد"
                    },
                    detailEn = if (action.noise > 0) "Made ${action.noise} noise while scavenging" else "Quiet supply search",
                    detailFa = if (action.noise > 0) "ایجاد ${action.noise} سر و صدا هنگام جستجو" else "جستجوی بی‌سر و صدا",
                    durationMs = 1_150L,
                )
            }

            DowActionTypes.BARRICADE, DowActionTypes.BUILD_IMPROVEMENT -> {
                DowBotActionBeat(
                    id = token,
                    kind = DowBotActionKind.BARRICADE,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorColorIndex = actor.colorIndex,
                    actorAvatarId = actor.avatarId,
                    actorIsBot = actor.isBot,
                    survivorNameEn = survNameEn,
                    survivorNameFa = survNameFa,
                    destinationLocationId = prevLocId,
                    barricadeDelta = 1,
                    headlineEn = "${survNameEn ?: actor.name} fortified ${locEn(prevLocId)}",
                    headlineFa = "${survNameFa ?: actor.name} در ${locFa(prevLocId)} سنگر ساخت",
                    detailEn = if (action.actionType == DowActionTypes.BUILD_IMPROVEMENT) {
                        "Colony improvement constructed"
                    } else {
                        "+1 Barricade placed"
                    },
                    detailFa = if (action.actionType == DowActionTypes.BUILD_IMPROVEMENT) {
                        "بهسازی کلنی ساخته شد"
                    } else {
                        "+۱ سنگر دفاعی اضافه شد"
                    },
                    durationMs = 1_100L,
                )
            }

            DowActionTypes.CLEAN_WASTE -> {
                DowBotActionBeat(
                    id = token,
                    kind = DowBotActionKind.CLEAN_WASTE,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorColorIndex = actor.colorIndex,
                    actorAvatarId = actor.avatarId,
                    actorIsBot = actor.isBot,
                    survivorNameEn = survNameEn,
                    survivorNameFa = survNameFa,
                    destinationLocationId = DowBoard.COLONY_ID,
                    headlineEn = "${survNameEn ?: actor.name} cleaned the Waste Pile",
                    headlineFa = "${survNameFa ?: actor.name} انبوه زباله را پاکسازی کرد",
                    detailEn = "Removed up to 3 waste cards at Colony",
                    detailFa = "حذف تا ۳ کارت زباله در کلنی",
                    durationMs = 1_050L,
                )
            }

            DowActionTypes.ADD_TO_CRISIS -> {
                val count = action.cardIds.size.coerceAtLeast(1)
                DowBotActionBeat(
                    id = token,
                    kind = DowBotActionKind.ADD_TO_CRISIS,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorColorIndex = actor.colorIndex,
                    actorAvatarId = actor.avatarId,
                    actorIsBot = actor.isBot,
                    destinationLocationId = DowBoard.COLONY_ID,
                    cardsDelta = count,
                    headlineEn = "${actor.name} added $count facedown card${if (count > 1) "s" else ""} to Crisis",
                    headlineFa = "${actor.name} تعداد $count کارت مخفی به بحران اضافه کرد",
                    detailEn = "Sealed contribution awaiting Colony Phase",
                    detailFa = "کمک مخفی تا مرحله کلنی محفوظ می‌ماند",
                    durationMs = 1_150L,
                )
            }

            DowActionTypes.PLAY_ITEM, DowActionTypes.SPEND_FOOD, DowActionTypes.HAND_OFF -> {
                val item = action.itemId?.let(DowContent::itemById)
                val itemNameEn = item?.name ?: "a supply card"
                val itemNameFa = item?.nameFa ?: "یک کارت تدارکات"
                DowBotActionBeat(
                    id = token,
                    kind = DowBotActionKind.PLAY_ITEM,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorColorIndex = actor.colorIndex,
                    actorAvatarId = actor.avatarId,
                    actorIsBot = actor.isBot,
                    survivorNameEn = survNameEn,
                    survivorNameFa = survNameFa,
                    destinationLocationId = action.locationId ?: prevLocId,
                    headlineEn = when (action.actionType) {
                        DowActionTypes.SPEND_FOOD -> "${actor.name} spent food for an extra die boost"
                        DowActionTypes.HAND_OFF -> "${actor.name} handed off $itemNameEn"
                        else -> "${actor.name} used $itemNameEn"
                    },
                    headlineFa = when (action.actionType) {
                        DowActionTypes.SPEND_FOOD -> "${actor.name} برای تقویت تاس غذا مصرف کرد"
                        DowActionTypes.HAND_OFF -> "${actor.name} کارت $itemNameFa را تحویل داد"
                        else -> "${actor.name} از $itemNameFa استفاده کرد"
                    },
                    detailEn = if (zombieDelta > 0) "+$zombieDelta zombies arrived!" else "Supply action resolved",
                    detailFa = if (zombieDelta > 0) "+$zombieDelta زامبی اضافه شد!" else "کارت تدارکات اجرا شد",
                    zombieDelta = zombieDelta,
                    durationMs = 1_100L,
                )
            }

            DowActionTypes.USE_ABILITY, DowActionTypes.CONTAIN_RAXXON, DowActionTypes.RAID_RAXXON -> {
                DowBotActionBeat(
                    id = token,
                    kind = DowBotActionKind.USE_ABILITY,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorColorIndex = actor.colorIndex,
                    actorAvatarId = actor.avatarId,
                    actorIsBot = actor.isBot,
                    survivorNameEn = survNameEn,
                    survivorNameFa = survNameFa,
                    destinationLocationId = prevLocId,
                    headlineEn = "${survNameEn ?: actor.name} used survivor ability",
                    headlineFa = "${survNameFa ?: actor.name} از مهارت بازمانده استفاده کرد",
                    detailEn = locEn(prevLocId),
                    detailFa = locFa(prevLocId),
                    durationMs = 1_100L,
                )
            }

            DowActionTypes.VOTE_TO_EXILE -> {
                val targetName = action.targetPlayerId?.let { previous.playerById(it)?.name } ?: "a survivor"
                DowBotActionBeat(
                    id = token,
                    kind = DowBotActionKind.EXILE_CALL,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorColorIndex = actor.colorIndex,
                    actorAvatarId = actor.avatarId,
                    actorIsBot = actor.isBot,
                    headlineEn = "${actor.name} called an Exile Vote on $targetName",
                    headlineFa = "${actor.name} درخواست رأی‌گیری تبعید برای $targetName داد",
                    detailEn = "Colony Council convened — game paused for your vote",
                    detailFa = "شورای کلنی تشکیل شد — بازی تا ثبت رأی شما متوقف است",
                    durationMs = 950L,
                )
            }

            DowActionTypes.END_TURN -> {
                val nextName = next.activePlayer()?.name
                val enteringColony = next.phaseEnum() == DowPhase.COLONY_PHASE
                DowBotActionBeat(
                    id = token,
                    kind = DowBotActionKind.END_TURN,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorColorIndex = actor.colorIndex,
                    actorAvatarId = actor.avatarId,
                    actorIsBot = actor.isBot,
                    headlineEn = if (enteringColony) {
                        "${actor.name} ended turn — Colony Phase next"
                    } else {
                        "${actor.name} ended turn"
                    },
                    headlineFa = if (enteringColony) {
                        "نوبت ${actor.name} پایان یافت — مرحله کلنی"
                    } else {
                        "نوبت ${actor.name} پایان یافت"
                    },
                    detailEn = if (enteringColony) {
                        "Preparing Food, Waste, Crisis & Zombies"
                    } else {
                        nextName?.let { "Up next: $it" }.orEmpty()
                    },
                    detailFa = if (enteringColony) {
                        "آماده‌سازی غذا، زباله، بحران و زامبی‌ها"
                    } else {
                        nextName?.let { "نوبت بعدی: $it" }.orEmpty()
                    },
                    durationMs = 680L,
                )
            }

            else -> {
                if (zombieDelta > 0) {
                    DowBotActionBeat(
                        id = token,
                        kind = DowBotActionKind.ZOMBIE_SPAWN,
                        actorId = actor.id,
                        actorName = actor.name,
                        actorColorIndex = actor.colorIndex,
                        actorAvatarId = actor.avatarId,
                        actorIsBot = actor.isBot,
                        destinationLocationId = prevLocId,
                        zombieDelta = zombieDelta,
                        headlineEn = "+$zombieDelta zombies arrived near ${locEn(prevLocId)}",
                        headlineFa = "+$zombieDelta زامبی به ${locFa(prevLocId)} نزدیک شدند",
                        durationMs = 1_150L,
                    )
                } else {
                    null
                }
            }
        }
        return beat
    }

    /**
     * Synthesizes a compact visual beat on non-host Online/Nearby clients from a board state diff
     * whenever another player (bot or remote human) takes an action.
     */
    fun extractRemoteStateBeat(
        previous: DowGameState,
        next: DowGameState,
        localPlayerId: String,
        token: Long = System.nanoTime(),
    ): DowBotActionBeat? {
        if (previous.sessionId != next.sessionId || next.revision <= previous.revision) return null
        val actor = previous.activePlayer() ?: return null
        if (actor.id == localPlayerId) return null

        fun locEn(id: String?): String = when {
            id == null || id == DowBoard.COLONY_ID -> "Colony"
            else -> DowBoard.locationById(id)?.nameEn ?: id
        }

        fun locFa(id: String?): String = when {
            id == null || id == DowBoard.COLONY_ID -> "کلنی"
            else -> DowBoard.locationById(id)?.nameFa ?: id
        }

        val prevActor = previous.playerById(actor.id) ?: actor
        val nextActor = next.playerById(actor.id) ?: actor

        // 1. Check if one of the actor's survivors moved to a new location
        val movedPair = prevActor.survivors.firstNotNullOfOrNull { prevSurv ->
            val updated = nextActor.survivorById(prevSurv.instanceId)
            if (updated != null && updated.locationId != prevSurv.locationId) prevSurv to updated else null
        }
        if (movedPair != null) {
            val (before, after) = movedPair
            val def = next.survivorCard(after.cardId)
            return DowBotActionBeat(
                id = token,
                kind = DowBotActionKind.MOVE,
                actorId = actor.id,
                actorName = actor.name,
                actorColorIndex = actor.colorIndex,
                actorAvatarId = actor.avatarId,
                actorIsBot = actor.isBot,
                survivorNameEn = def?.name,
                survivorNameFa = def?.nameFa,
                originLocationId = before.locationId,
                destinationLocationId = after.locationId,
                headlineEn = "${def?.name ?: actor.name} travelled to ${locEn(after.locationId)}",
                headlineFa = "${def?.nameFa ?: actor.name} به ${locFa(after.locationId)} سفر کرد",
                detailEn = "${locEn(before.locationId)} → ${locEn(after.locationId)}",
                detailFa = "${locFa(before.locationId)} ← ${locFa(after.locationId)}",
                durationMs = 1_300L,
            )
        }

        // 2. Check zombie delta (combat elimination or lure arrival)
        val zombieDelta = totalZombies(next) - totalZombies(previous)
        if (zombieDelta < 0) {
            val locId = nextActor.livingSurvivors().firstOrNull()?.locationId ?: DowBoard.COLONY_ID
            return DowBotActionBeat(
                id = token,
                kind = DowBotActionKind.ATTACK_ZOMBIE,
                actorId = actor.id,
                actorName = actor.name,
                actorColorIndex = actor.colorIndex,
                actorAvatarId = actor.avatarId,
                actorIsBot = actor.isBot,
                destinationLocationId = locId,
                zombieDelta = zombieDelta,
                headlineEn = "${actor.name} eliminated ${-zombieDelta} zombie at ${locEn(locId)}",
                headlineFa = "${actor.name} تعداد ${-zombieDelta} زامبی را در ${locFa(locId)} نابود کرد",
                detailEn = locEn(locId),
                detailFa = locFa(locId),
                durationMs = 1_250L,
            )
        }
        if (zombieDelta > 0) {
            val locId = nextActor.livingSurvivors().firstOrNull()?.locationId ?: DowBoard.COLONY_ID
            return DowBotActionBeat(
                id = token,
                kind = DowBotActionKind.ZOMBIE_SPAWN,
                actorId = actor.id,
                actorName = actor.name,
                actorColorIndex = actor.colorIndex,
                actorAvatarId = actor.avatarId,
                actorIsBot = actor.isBot,
                destinationLocationId = locId,
                zombieDelta = zombieDelta,
                headlineEn = "+$zombieDelta zombies approached ${locEn(locId)}",
                headlineFa = "+$zombieDelta زامبی به ${locFa(locId)} نزدیک شدند",
                detailEn = actor.name,
                detailFa = actor.name,
                durationMs = 1_150L,
            )
        }

        // 3. Crisis contribution
        val crisisDelta = next.crisisContributions.size - previous.crisisContributions.size
        if (crisisDelta > 0) {
            return DowBotActionBeat(
                id = token,
                kind = DowBotActionKind.ADD_TO_CRISIS,
                actorId = actor.id,
                actorName = actor.name,
                actorColorIndex = actor.colorIndex,
                actorAvatarId = actor.avatarId,
                actorIsBot = actor.isBot,
                destinationLocationId = DowBoard.COLONY_ID,
                cardsDelta = crisisDelta,
                headlineEn = "${actor.name} contributed $crisisDelta card${if (crisisDelta > 1) "s" else ""} to Crisis",
                headlineFa = "${actor.name} تعداد $crisisDelta کارت به بحران اضافه کرد",
                detailEn = "Sealed contribution awaiting Colony Phase",
                detailFa = "کمک مخفی تا مرحله کلنی محفوظ می‌ماند",
                durationMs = 1_100L,
            )
        }

        // 4. Waste cleaned
        if (next.colony.waste.size < previous.colony.waste.size) {
            return DowBotActionBeat(
                id = token,
                kind = DowBotActionKind.CLEAN_WASTE,
                actorId = actor.id,
                actorName = actor.name,
                actorColorIndex = actor.colorIndex,
                actorAvatarId = actor.avatarId,
                actorIsBot = actor.isBot,
                destinationLocationId = DowBoard.COLONY_ID,
                headlineEn = "${actor.name} cleaned the Waste Pile",
                headlineFa = "${actor.name} انبوه زباله را پاکسازی کرد",
                detailEn = locEn(DowBoard.COLONY_ID),
                detailFa = locFa(DowBoard.COLONY_ID),
                durationMs = 1_050L,
            )
        }

        // 5. Turn ended / passed to next player
        if (next.activePlayerIndex != previous.activePlayerIndex || next.phase != previous.phase) {
            val nextName = next.activePlayer()?.name
            val enteringColony = next.phaseEnum() == DowPhase.COLONY_PHASE
            return DowBotActionBeat(
                id = token,
                kind = DowBotActionKind.END_TURN,
                actorId = actor.id,
                actorName = actor.name,
                actorColorIndex = actor.colorIndex,
                actorAvatarId = actor.avatarId,
                actorIsBot = actor.isBot,
                headlineEn = if (enteringColony) {
                    "${actor.name} ended turn — Colony Phase next"
                } else {
                    "${actor.name} ended turn"
                },
                headlineFa = if (enteringColony) {
                    "نوبت ${actor.name} پایان یافت — مرحله کلنی"
                } else {
                    "نوبت ${actor.name} پایان یافت"
                },
                detailEn = nextName?.let { "Up next: $it" }.orEmpty(),
                detailFa = nextName?.let { "نوبت بعدی: $it" }.orEmpty(),
                durationMs = 700L,
            )
        }

        return null
    }

    private fun totalZombies(state: DowGameState): Int =
        state.colony.entranceZombies.sum() + state.locations.values.sumOf { it.zombies + it.specialZombies }

    private fun exposureSummaryEn(face: String?): String = when (face) {
        DowExposureFace.BLANK.name -> " · Exposure: Safe"
        DowExposureFace.WOUND.name -> " · Exposure: Wound!"
        DowExposureFace.FROSTBITE.name -> " · Exposure: Frostbite!"
        DowExposureFace.BITTEN.name -> " · Exposure: BITTEN!"
        else -> ""
    }

    private fun exposureSummaryFa(face: String?): String = when (face) {
        DowExposureFace.BLANK.name -> " · تاس خطر: امن"
        DowExposureFace.WOUND.name -> " · تاس خطر: زخم!"
        DowExposureFace.FROSTBITE.name -> " · تاس خطر: سرمازدگی!"
        DowExposureFace.BITTEN.name -> " · تاس خطر: گازگرفتگی!"
        else -> ""
    }
}
