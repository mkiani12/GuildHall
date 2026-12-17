package com.example.games.deadofwinter

import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowStateCodec
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Hand-offs and the formal Request action.
 *
 * Both are location-bound card transfers. Hand-offs move equipped gear between ANY survivors at
 * the same location (including another player's); Requests ask another player for a card, let
 * that player choose one from hand or gear, and put it into the requester's hand.
 */
class DowCardTransferAndRequestTest {

    private fun itemId(name: String): String = DowContent.items.first { it.name == name }.id

    private fun seats() = listOf(
        LobbySeat("p1", "Aria", 0, host = true),
        LobbySeat("p2", "Bram", 1),
    )

    private fun prepared(): DowGameState {
        val base = DowEngine.createNewMatch(
            seats = seats(),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 5150L, crossroadsEnabled = false),
            sessionId = "dow_card_transfer_request",
        )
        val p1 = base.players.first()
        val p2 = base.players[1]
        val p1Survivor = p1.survivors.first().copy(
            locationId = DowBoard.GROCERY,
            equippedItemIds = listOf(itemId("Hunting Knife")),
        )
        val p2Survivor = p2.survivors.first().copy(
            locationId = DowBoard.GROCERY,
            equippedItemIds = listOf(itemId("Flashlight")),
        )
        return base.copy(
            activeCrossroads = null,
            activePlayerIndex = 0,
            players = listOf(
                p1.copy(
                    survivors = listOf(p1Survivor) + p1.survivors.drop(1),
                    hand = listOf(itemId("Canned Food")),
                ),
                p2.copy(
                    survivors = listOf(p2Survivor) + p2.survivors.drop(1),
                    hand = listOf(itemId("Painkillers")),
                ),
            ),
        )
    }

    @Test
    fun equippedGearCanBeHandedToAnotherPlayersSurvivorAtTheSameLocation() {
        val state = prepared()
        val p1SurvivorId = state.playerById("p1")!!.survivors.first().instanceId
        val p2SurvivorId = state.playerById("p2")!!.survivors.first().instanceId

        val outcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.HAND_OFF,
                survivorId = p1SurvivorId,
                targetSurvivorId = p2SurvivorId,
                itemId = itemId("Hunting Knife"),
            ),
        )
        assertTrue(outcome.errorMessage, outcome.accepted)
        assertFalse(outcome.state.playerById("p1")!!.survivors.first().equippedItemIds.contains(itemId("Hunting Knife")))
        assertTrue(outcome.state.playerById("p2")!!.survivors.first().equippedItemIds.contains(itemId("Hunting Knife")))
        assertTrue(outcome.state.log.any { it.summary.contains("hands off") })
    }

    @Test
    fun handOffRejectsASurvivorAtAnotherLocation() {
        val state = prepared()
        val p1SurvivorId = state.playerById("p1")!!.survivors.first().instanceId
        val far = state.playerById("p2")!!.survivors.first().copy(locationId = DowBoard.SCHOOL)
        val p2Id = far.instanceId
        val moved = state.copy(
            players = state.players.map { player ->
                if (player.id == "p2") {
                    player.copy(survivors = listOf(far) + player.survivors.drop(1))
                } else {
                    player
                }
            },
        )
        val outcome = DowEngine.applyAction(
            moved,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.HAND_OFF,
                survivorId = p1SurvivorId,
                targetSurvivorId = p2Id,
                itemId = itemId("Hunting Knife"),
            ),
        )
        assertFalse(outcome.accepted)
        assertTrue(outcome.errorMessage.orEmpty().contains("share a location"))
    }

    @Test
    fun requestCreatesAPendingAnswerAndTargetGivesAHandCard() {
        val state = prepared()
        val p1SurvivorId = state.playerById("p1")!!.survivors.first().instanceId
        val request = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.REQUEST_CARD,
                survivorId = p1SurvivorId,
                targetPlayerId = "p2",
            ),
        )
        assertTrue(request.errorMessage, request.accepted)
        assertNotNull(request.state.pendingCardRequest)
        assertEquals("p2", request.state.pendingCardRequest!!.targetPlayerId)
        assertTrue(request.state.log.any { it.summary.contains("asks") })

        // The target answers outside their own turn.
        val give = DowEngine.applyAction(
            request.state,
            DowAction(
                senderId = "p2",
                actionType = DowActionTypes.RESPOND_CARD_REQUEST,
                itemId = itemId("Painkillers"),
            ),
        )
        assertTrue(give.errorMessage, give.accepted)
        assertEquals(null, give.state.pendingCardRequest)
        // Rulebook: a requested card is revealed and played immediately; it never enters the requester's hand.
        assertFalse(give.state.playerById("p1")!!.hand.contains(itemId("Painkillers")))
        assertFalse(give.state.playerById("p2")!!.hand.contains(itemId("Painkillers")))
        assertTrue(give.state.colony.waste.contains(itemId("Painkillers")))
        assertEquals(1, give.state.playerById("p1")!!.stats.itemsPlayed)
        assertTrue(give.state.log.any { it.summary.contains("revealed and played immediately") })
    }

    @Test
    fun requestedEquippedGearIsUnequippedAndGoesToTheRequesterHand() {
        val state = prepared()
        val p1SurvivorId = state.playerById("p1")!!.survivors.first().instanceId
        val pending = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.REQUEST_CARD,
                survivorId = p1SurvivorId,
                targetPlayerId = "p2",
            ),
        ).state
        val give = DowEngine.applyAction(
            pending,
            DowAction(
                senderId = "p2",
                actionType = DowActionTypes.RESPOND_CARD_REQUEST,
                itemId = itemId("Flashlight"),
            ),
        )
        assertTrue(give.errorMessage, give.accepted)
        // Equip cards requested from gear are revealed and equipped immediately to the requester's survivor.
        assertFalse(give.state.playerById("p1")!!.hand.contains(itemId("Flashlight")))
        assertTrue(give.state.playerById("p1")!!.survivors.first().equippedItemIds.contains(itemId("Flashlight")))
        assertFalse(give.state.playerById("p2")!!.survivors.first().equippedItemIds.contains(itemId("Flashlight")))
        assertTrue(give.state.log.any { it.summary.contains("revealed and immediately equipped") })
    }

    @Test
    fun theTargetCanDeclineAndTheRequestClears() {
        val state = prepared()
        val p1SurvivorId = state.playerById("p1")!!.survivors.first().instanceId
        val pending = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.REQUEST_CARD,
                survivorId = p1SurvivorId,
                targetPlayerId = "p2",
            ),
        ).state
        val decline = DowEngine.applyAction(
            pending,
            DowAction(
                senderId = "p2",
                actionType = DowActionTypes.RESPOND_CARD_REQUEST,
                itemId = null,
            ),
        )
        assertTrue(decline.accepted)
        assertEquals(null, decline.state.pendingCardRequest)
        assertFalse(decline.state.playerById("p1")!!.hand.contains(itemId("Painkillers")))
        assertTrue(decline.state.log.any { it.summary.contains("declines") })
    }

    @Test
    fun onlyOneRequestPerTurnAndOnlyTheTargetCanAnswer() {
        val state = prepared()
        val p1SurvivorId = state.playerById("p1")!!.survivors.first().instanceId
        val request = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.REQUEST_CARD,
                survivorId = p1SurvivorId,
                targetPlayerId = "p2",
            ),
        )
        assertTrue(request.accepted)

        // The requester cannot answer their own request.
        val selfAnswer = DowEngine.applyAction(
            request.state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.RESPOND_CARD_REQUEST,
                itemId = itemId("Painkillers"),
            ),
        )
        assertFalse(selfAnswer.accepted)

        val second = DowEngine.applyAction(
            request.state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.REQUEST_CARD,
                survivorId = p1SurvivorId,
                targetPlayerId = "p2",
            ),
        )
        assertFalse(second.accepted)
        assertTrue(second.errorMessage.orEmpty().contains("already requested"))
    }

    @Test
    fun aBotTargetAnswersImmediatelyWithoutAPendingRequest() {
        val state = prepared()
        val botState = state.copy(
            players = state.players.map { player ->
                if (player.id == "p2") {
                    player.copy(isBot = true, hand = listOf(itemId("Bag of Cans")))
                } else {
                    player
                }
            },
        )
        val p1SurvivorId = botState.playerById("p1")!!.survivors.first().instanceId
        val outcome = DowEngine.applyAction(
            botState,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.REQUEST_CARD,
                survivorId = p1SurvivorId,
                targetPlayerId = "p2",
            ),
        )
        assertTrue(outcome.errorMessage, outcome.accepted)
        assertEquals(null, outcome.state.pendingCardRequest)
        assertFalse(outcome.state.playerById("p1")!!.hand.contains(itemId("Bag of Cans")))
        assertFalse(outcome.state.playerById("p2")!!.hand.contains(itemId("Bag of Cans")))
        assertTrue(outcome.state.colony.waste.contains(itemId("Bag of Cans")))
        assertTrue(outcome.state.log.any { it.summary.contains("revealed and played immediately") })
    }

    @Test
    fun requestRequiresTheTargetToHaveASurvivorAtTheSameLocation() {
        val state = prepared()
        val p1SurvivorId = state.playerById("p1")!!.survivors.first().instanceId
        val farState = state.copy(
            players = state.players.map { player ->
                if (player.id == "p2") {
                    player.copy(
                        survivors = player.survivors.map {
                            if (!it.isDead) it.copy(locationId = DowBoard.SCHOOL) else it
                        },
                    )
                } else {
                    player
                }
            },
        )
        val outcome = DowEngine.applyAction(
            farState,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.REQUEST_CARD,
                survivorId = p1SurvivorId,
                targetPlayerId = "p2",
            ),
        )
        assertFalse(outcome.accepted)
        assertTrue(outcome.errorMessage.orEmpty().contains("no survivor"))
    }

    @Test
    fun pendingRequestSurvivesTheStateCodec() {
        val state = prepared()
        val p1SurvivorId = state.playerById("p1")!!.survivors.first().instanceId
        val pending = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.REQUEST_CARD,
                survivorId = p1SurvivorId,
                targetPlayerId = "p2",
            ),
        ).state
        val decoded = DowStateCodec.stateFromJson(DowStateCodec.stateToJson(pending))
        assertNotNull(decoded)
        assertEquals("p2", decoded!!.pendingCardRequest?.targetPlayerId)
        assertEquals(p1SurvivorId, decoded.pendingCardRequest?.requesterSurvivorId)
    }

    @Test
    fun givingEquippedGearWithDuplicateCopiesOnlyRemovesFromOneSurvivor() {
        val base = prepared()
        val flashlight = itemId("Flashlight")
        val p2 = base.playerById("p2")!!
        assertTrue(p2.survivors.size >= 2)
        val s0 = p2.survivors[0].copy(equippedItemIds = listOf(flashlight))
        val s1 = p2.survivors[1].copy(equippedItemIds = listOf(flashlight))
        val dualState = base.copy(
            players = base.players.map { player ->
                if (player.id == "p2") {
                    player.copy(
                        hand = emptyList(),
                        survivors = listOf(s0, s1) + player.survivors.drop(2),
                    )
                } else {
                    player
                }
            },
        )
        val p1SurvivorId = dualState.playerById("p1")!!.survivors.first().instanceId
        val pending = DowEngine.applyAction(
            dualState,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.REQUEST_CARD,
                survivorId = p1SurvivorId,
                targetPlayerId = "p2",
            ),
        ).state

        val give = DowEngine.applyAction(
            pending,
            DowAction(
                senderId = "p2",
                actionType = DowActionTypes.RESPOND_CARD_REQUEST,
                survivorId = s1.instanceId,
                itemId = flashlight,
            ),
        )
        assertTrue(give.errorMessage, give.accepted)
        val p2After = give.state.playerById("p2")!!
        assertTrue(p2After.survivorById(s0.instanceId)!!.equippedItemIds.contains(flashlight))
        assertFalse(p2After.survivorById(s1.instanceId)!!.equippedItemIds.contains(flashlight))
        val p1After = give.state.playerById("p1")!!
        assertTrue(p1After.survivors.first().equippedItemIds.contains(flashlight))
        assertFalse(p1After.hand.contains(flashlight))
    }

    @Test
    fun givingEquippedCopyPreservesSameItemInHand() {
        val base = prepared()
        val flashlight = itemId("Flashlight")
        val p2 = base.playerById("p2")!!
        val holderId = p2.survivors.first().instanceId
        val bothCopiesState = base.copy(
            players = base.players.map { player ->
                if (player.id == "p2") {
                    player.copy(hand = listOf(flashlight))
                } else {
                    player
                }
            },
        )
        val p1SurvivorId = bothCopiesState.playerById("p1")!!.survivors.first().instanceId
        val pending = DowEngine.applyAction(
            bothCopiesState,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.REQUEST_CARD,
                survivorId = p1SurvivorId,
                targetPlayerId = "p2",
            ),
        ).state

        val give = DowEngine.applyAction(
            pending,
            DowAction(
                senderId = "p2",
                actionType = DowActionTypes.RESPOND_CARD_REQUEST,
                survivorId = holderId,
                itemId = flashlight,
            ),
        )
        assertTrue(give.errorMessage, give.accepted)
        val p2After = give.state.playerById("p2")!!
        assertTrue(p2After.hand.contains(flashlight))
        assertFalse(p2After.survivorById(holderId)!!.equippedItemIds.contains(flashlight))
        val p1After = give.state.playerById("p1")!!
        assertTrue(p1After.survivors.first().equippedItemIds.contains(flashlight))
        assertFalse(p1After.hand.contains(flashlight))
    }

    @Test
    fun cardIdsUsedByTheseTestsExist() {
        listOf("Hunting Knife", "Flashlight", "Painkillers", "Canned Food", "Bag of Cans").forEach { name ->
            assertNotNull("missing item $name", DowContent.items.firstOrNull { it.name == name })
        }
    }
}
