package com.example

import com.example.core.multiplayer.firebase.FirestoreOnlineRepository
import com.example.core.multiplayer.model.LobbySeat
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.engine.CatanSeatSpec
import com.example.games.catan.model.CatanDevCard
import com.example.games.catan.model.CatanDevCardType
import com.example.games.catan.model.CatanStateCodec
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.GameMode
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowStateCodec
import com.example.games.haftkhabis.engine.HaftKhabisEngine
import com.example.games.haftkhabis.engine.HaftKhabisStateCodec
import com.example.games.haftkhabis.model.HaftKhabisCard
import com.example.games.haftkhabis.model.HaftKhabisLobbyConfig
import com.example.games.haftkhabis.model.HaftKhabisPlayMode
import com.example.games.haftkhabis.model.HaftKhabisRank
import com.example.games.haftkhabis.model.HaftKhabisRules
import com.example.games.haftkhabis.model.HaftKhabisSeatDraft
import com.example.games.haftkhabis.model.HaftKhabisSuit
import com.example.games.hearts.engine.HeartsEngine
import com.example.games.hearts.engine.HeartsStateCodec
import com.example.games.hearts.model.HeartsLobbyConfig
import com.example.games.hearts.model.HeartsPlayMode
import com.example.games.hearts.model.HeartsSeatDraft
import com.example.games.hokm.engine.HokmEngine
import com.example.games.hokm.engine.HokmStateCodec
import com.example.games.hokm.model.HokmLobbyConfig
import com.example.games.hokm.model.HokmPlayMode
import com.example.games.hokm.model.HokmSeatDraft
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsSeatConfig
import com.example.games.mars.viewmodel.MarsStateCodec
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.engine.MonopolySeatSpec
import com.example.games.monopoly.model.MonopolyStateCodec
import com.example.games.monopoly.model.MonopolyToken
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskStateCodec
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.engine.ShelemStateCodec
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemSeatDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Verifies GAME-01 across all 10 GuildHall games:
 * 1. Public `boardState` maps always carry `publicRedacted = true` and strip hidden hands,
 *    undealt decks, secret objectives, and RNG seeds.
 * 2. Per-seat `privateSeats` payloads give each guest ONLY their own hidden state while
 *    giving the authoritative host the full unredacted checkpoint.
 */
class OnlineStateRedactionTest {

    private val hostUid = "uid_host"
    private val guestUid = "uid_guest"

    @Test
    fun hokmRedactsPublicBoardAndScopingPrivateSeats() {
        val initial = HokmEngine.createMatch(
            config = HokmLobbyConfig(
                mode = HokmPlayMode.ONLINE,
                seats = listOf(
                    HokmSeatDraft(id = hostUid, name = "Host", isBot = false),
                    HokmSeatDraft(id = guestUid, name = "Guest", isBot = false),
                    HokmSeatDraft(id = "bot_2", name = "Bot 2", isBot = true),
                    HokmSeatDraft(id = "bot_3", name = "Bot 3", isBot = true),
                ),
            ),
            sessionId = "ROOMHK",
            random = Random(42),
        )
        val state = HokmEngine.reduce(
            state = initial,
            action = com.example.games.hokm.engine.HokmAction.ConfirmHakemDraw,
            random = Random(42),
        ).state
        val publicMap = HokmStateCodec.encodeBoardMap(state)
        assertEquals(true, publicMap["publicRedacted"])
        val publicDecoded = HokmStateCodec.decodeBoardMap(publicMap)!!
        assertEquals(state.players.map { it.hand.size }, publicDecoded.players.map { it.hand.size })
        assertTrue(publicDecoded.players.any { it.hand.isNotEmpty() })
        assertTrue(publicDecoded.players.all { p -> p.hand.all { it.id.startsWith("HIDDEN_") } })
        assertTrue(publicDecoded.pendingDealHands.isEmpty())

        val seats = HokmStateCodec.encodePrivateSeatPayloads(state, listOf(hostUid, guestUid), hostUid)
        val guestDecoded = HokmStateCodec.decodeBoardMap(seats[guestUid]!!)!!
        val hostDecoded = HokmStateCodec.decodeBoardMap(seats[hostUid]!!)!!
        assertEquals(state.players[1].hand, guestDecoded.players[1].hand)
        assertEquals(state.players[0].hand.size, guestDecoded.players[0].hand.size)
        assertTrue(guestDecoded.players[0].hand.all { it.id.startsWith("HIDDEN_") })
        assertTrue(guestDecoded.pendingDealHands.isEmpty())
        assertEquals(state.players[0].hand, hostDecoded.players[0].hand)
        assertEquals(state.pendingDealHands, hostDecoded.pendingDealHands)
    }

    @Test
    fun heartsRedactsPublicBoardAndScopingPrivateSeats() {
        val state = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(
                mode = HeartsPlayMode.ONLINE,
                seats = listOf(
                    HeartsSeatDraft(id = hostUid, name = "Host", isBot = false),
                    HeartsSeatDraft(id = guestUid, name = "Guest", isBot = false),
                    HeartsSeatDraft(id = "bot_2", name = "Bot 2", isBot = true),
                    HeartsSeatDraft(id = "bot_3", name = "Bot 3", isBot = true),
                ),
            ),
            sessionId = "ROOMHT",
            random = Random(42),
        )
        val publicMap = HeartsStateCodec.encodeBoardMap(state)
        assertEquals(true, publicMap["publicRedacted"])
        val publicDecoded = HeartsStateCodec.decodeBoardMap(publicMap)!!
        assertEquals(state.players.map { it.hand.size }, publicDecoded.players.map { it.hand.size })
        assertTrue(publicDecoded.players.all { p -> p.hand.isNotEmpty() && p.hand.all { it.id.startsWith("HIDDEN_") } })

        val seats = HeartsStateCodec.encodePrivateSeatPayloads(state, listOf(hostUid, guestUid), hostUid)
        val guestDecoded = HeartsStateCodec.decodeBoardMap(seats[guestUid]!!)!!
        assertEquals(state.players[1].hand, guestDecoded.players[1].hand)
        assertEquals(state.players[0].hand.size, guestDecoded.players[0].hand.size)
        assertTrue(guestDecoded.players[0].hand.all { it.id.startsWith("HIDDEN_") })
    }

    @Test
    fun shelemRedactsPublicBoardAndScopingPrivateSeats() {
        val state = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                mode = ShelemPlayMode.ONLINE,
                seats = listOf(
                    ShelemSeatDraft(id = hostUid, name = "Host", isBot = false),
                    ShelemSeatDraft(id = guestUid, name = "Guest", isBot = false),
                    ShelemSeatDraft(id = "bot_2", name = "Bot 2", isBot = true),
                    ShelemSeatDraft(id = "bot_3", name = "Bot 3", isBot = true),
                ),
            ),
            sessionId = "ROOMSH",
            random = Random(42),
        )
        val publicMap = ShelemStateCodec.encodeBoardMap(state)
        assertEquals(true, publicMap["publicRedacted"])
        val publicDecoded = ShelemStateCodec.decodeBoardMap(publicMap)!!
        assertTrue(publicDecoded.players.all { p -> p.hand.all { it.id.startsWith("HIDDEN_") } })
        assertTrue(publicDecoded.widow.all { it.id.startsWith("HIDDEN_WIDOW_") })
        assertTrue(publicDecoded.dealtWidow.isEmpty())

        val seats = ShelemStateCodec.encodePrivateSeatPayloads(state, listOf(hostUid, guestUid), hostUid)
        val guestDecoded = ShelemStateCodec.decodeBoardMap(seats[guestUid]!!)!!
        assertEquals(state.players[1].hand, guestDecoded.players[1].hand)
        assertTrue(guestDecoded.players[0].hand.all { it.id.startsWith("HIDDEN_") })
        assertTrue(guestDecoded.widow.all { it.id.startsWith("HIDDEN_WIDOW_") })
    }

    @Test
    fun haftKhabisRedactsPublicBoardAndScopingPrivateSeats() {
        val state = HaftKhabisEngine.createMatch(
            config = HaftKhabisLobbyConfig(
                mode = HaftKhabisPlayMode.ONLINE,
                rules = HaftKhabisRules.DEFAULT.copy(playerCount = 3),
                seats = listOf(
                    HaftKhabisSeatDraft(seat = 0, playerId = hostUid, name = "Host", isBot = false),
                    HaftKhabisSeatDraft(seat = 1, playerId = guestUid, name = "Guest", isBot = false),
                    HaftKhabisSeatDraft(seat = 2, playerId = "bot_2", name = "Bot 2", isBot = true),
                ),
            ),
            seed = 42L,
            sessionId = "ROOM7K",
        )
        val withDrawn = state.copy(drawnPlayableCardId = "HEARTS_7")
        val placeholder = HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.TWO)
        val publicMap = HaftKhabisStateCodec.encodeBoardMap(withDrawn)
        assertEquals(true, publicMap["publicRedacted"])
        val publicDecoded = HaftKhabisStateCodec.decodeBoardMap(publicMap)!!
        assertTrue(publicDecoded.players.all { p -> p.hand.all { it == placeholder } })
        assertEquals(withDrawn.drawStock.size, publicDecoded.drawStock.size)
        assertTrue(publicDecoded.drawStock.all { it == placeholder })
        assertNull(publicDecoded.drawnPlayableCardId)

        val seats = HaftKhabisStateCodec.encodePrivateSeatPayloads(withDrawn, listOf(hostUid, guestUid), hostUid)
        val guestDecoded = HaftKhabisStateCodec.decodeBoardMap(seats[guestUid]!!)!!
        assertEquals(withDrawn.players[1].hand, guestDecoded.players[1].hand)
        assertTrue(guestDecoded.players[0].hand.all { it == placeholder })
        assertTrue(guestDecoded.drawStock.all { it == placeholder })
        if (withDrawn.currentSeat == 1) {
            assertEquals("HEARTS_7", guestDecoded.drawnPlayableCardId)
        } else {
            assertNull(guestDecoded.drawnPlayableCardId)
        }
    }

    @Test
    fun catanRedactsPublicBoardAndPreservesDevDeckSize() {
        val base = CatanEngine.createMatch(
            seats = listOf(
                CatanSeatSpec(id = hostUid, name = "Host", avatarId = 0, colorIndex = 0, isBot = false),
                CatanSeatSpec(id = guestUid, name = "Guest", avatarId = 1, colorIndex = 1, isBot = false),
                CatanSeatSpec(id = "bot_2", name = "Bot 2", avatarId = 2, colorIndex = 2, isBot = true),
            ),
            matchId = "ROOMCT",
            seed = 42L,
        )
        val state = base.copy(
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(devCards = listOf(CatanDevCard(id = "vp1", type = CatanDevCardType.VICTORY_POINT, boughtOnTurn = 1)))
                else if (idx == 1) p.copy(devCards = listOf(CatanDevCard(id = "m1", type = CatanDevCardType.MONOPOLY, boughtOnTurn = 1)))
                else p
            },
        )
        val publicMap = CatanStateCodec.toFirestoreBoardState(state)
        assertEquals(true, publicMap["publicRedacted"])
        val publicDecoded = CatanStateCodec.fromFirestoreBoardState(publicMap)!!
        assertEquals(0L, publicDecoded.rngSeed)
        assertEquals(state.devDeck.size, publicDecoded.devDeck.size)
        assertTrue(publicDecoded.devDeck.all { it == CatanDevCardType.KNIGHT })
        assertTrue(publicDecoded.players[0].devCards.all { it.type == CatanDevCardType.KNIGHT })

        val seats = CatanStateCodec.encodePrivateSeatPayloads(state, listOf(hostUid, guestUid), hostUid)
        val guestDecoded = CatanStateCodec.fromFirestoreBoardState(seats[guestUid]!!)!!
        assertEquals(listOf(CatanDevCardType.MONOPOLY), guestDecoded.players[1].devCards.map { it.type })
        assertTrue(guestDecoded.players[0].devCards.all { it.type == CatanDevCardType.KNIGHT })
    }

    @Test
    fun monopolyRedactsCardDecksAndRngSeed() {
        val state = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec(id = hostUid, name = "Host", avatarId = 0, isBot = false, token = MonopolyToken.forSeat(0)),
                MonopolySeatSpec(id = guestUid, name = "Guest", avatarId = 1, isBot = false, token = MonopolyToken.forSeat(1)),
            ),
            matchId = "ROOMMN",
            seed = 42L,
        )
        val publicMap = MonopolyStateCodec.toFirestoreBoardState(state)
        assertEquals(true, publicMap["publicRedacted"])
        val publicDecoded = MonopolyStateCodec.fromFirestoreBoardState(publicMap)!!
        assertEquals(0L, publicDecoded.rngSeed)
        assertTrue(publicDecoded.chanceDeck.isEmpty())
        assertTrue(publicDecoded.communityChestDeck.isEmpty())

        val seats = MonopolyStateCodec.encodePrivateSeatPayloads(state, listOf(hostUid, guestUid), hostUid)
        val hostDecoded = MonopolyStateCodec.fromFirestoreBoardState(seats[hostUid]!!)!!
        assertEquals(state.chanceDeck, hostDecoded.chanceDeck)
        assertEquals(state.rngSeed, hostDecoded.rngSeed)
    }

    @Test
    fun riskRedactsPublicCardsMissionsDeckAndBotMinds() {
        val state = RiskEngine.createNewMatch(
            seats = listOf(
                LobbySeat(id = hostUid, name = "Host", colorIndex = 0, host = true),
                LobbySeat(id = guestUid, name = "Guest", colorIndex = 1),
                LobbySeat(id = "bot_2", name = "Bot 2", colorIndex = 2, isBot = true),
            ),
            mode = GameMode.ONLINE,
            victoryMode = RiskVictoryMode.SECRET_MISSIONS,
            sessionId = "ROOMRK",
            random = Random(42),
        )
        val stateWithObjectives = state.copy(
            objectives = listOf(
                com.example.games.risk.model.RiskObjectiveCard(
                    id = "obj_unclaimed",
                    tier = "MINOR",
                    type = "CONQUER_CONTINENT",
                    rewardType = "EXTRA_TWO_TROOPS",
                    claimedByPlayerId = null,
                ),
                com.example.games.risk.model.RiskObjectiveCard(
                    id = "obj_claimed",
                    tier = "MAJOR",
                    type = "HOLD_TERRITORIES",
                    rewardType = "RECRUIT_BOOST",
                    claimedByPlayerId = hostUid,
                    claimedTurn = 1,
                ),
            ),
        )
        val publicMap = RiskStateCodec.encodeStateToFirestoreMap(stateWithObjectives, viewerPlayerId = null, redactSecrets = true)
        assertEquals(true, publicMap["publicRedacted"])
        val publicDecoded = RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = "ROOMRK",
            turnNumber = stateWithObjectives.turnNumber,
            phase = stateWithObjectives.phase,
            revision = stateWithObjectives.revision,
            map = publicMap,
        )!!
        assertTrue(publicDecoded.cardDeck.isEmpty())
        assertTrue(publicDecoded.players.all { it.secretMissionId == null })
        assertTrue(publicDecoded.botMinds.isEmpty())
        // SEC-05: Unclaimed objective rewardType is hidden; claimed rewardType stays visible
        assertEquals("HIDDEN", publicDecoded.objectives.first { it.id == "obj_unclaimed" }.rewardType)
        assertEquals("RECRUIT_BOOST", publicDecoded.objectives.first { it.id == "obj_claimed" }.rewardType)

        val seats = RiskStateCodec.encodePrivateSeatPayloads(stateWithObjectives, listOf(hostUid, guestUid), hostUid)
        val guestDecoded = RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = "ROOMRK",
            turnNumber = stateWithObjectives.turnNumber,
            phase = stateWithObjectives.phase,
            revision = stateWithObjectives.revision,
            map = seats[guestUid]!!,
        )!!
        assertEquals(stateWithObjectives.players[1].secretMissionId, guestDecoded.players[1].secretMissionId)
        assertNull(guestDecoded.players[0].secretMissionId)
        assertTrue(guestDecoded.cardDeck.isEmpty())
        assertEquals("HIDDEN", guestDecoded.objectives.first { it.id == "obj_unclaimed" }.rewardType)
    }

    @Test
    fun deadOfWinterRedactsSecretObjectivesHandsDecksAndRng() {
        val state = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat(id = hostUid, name = "Host", colorIndex = 0, host = true),
                LobbySeat(id = guestUid, name = "Guest", colorIndex = 1),
                LobbySeat(id = "bot_2", name = "Bot 2", colorIndex = 2, isBot = true),
            ),
            mode = GameMode.ONLINE,
            sessionId = "ROOMDW",
            random = Random(42),
        )
        val enrichedState = state.copy(
            players = state.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(exileObjectiveId = "exile_secret_host")
                else if (idx == 1) p.copy(exileObjectiveId = "exile_secret_guest")
                else p
            },
            activeCrossroads = com.example.games.deadofwinter.model.DowActiveCrossroads(
                cardId = "cr_test_secret",
                playerId = hostUid,
                triggeredByAction = "MOVE",
            ),
            log = state.log + listOf(
                com.example.games.deadofwinter.model.DowLogEntry(
                    id = "log_host_private",
                    round = 1,
                    summary = "Host secret peek",
                    privateToPlayerId = hostUid,
                ),
                com.example.games.deadofwinter.model.DowLogEntry(
                    id = "log_guest_private",
                    round = 1,
                    summary = "Guest secret peek",
                    privateToPlayerId = guestUid,
                ),
            ),
        )
        val publicMap = DowStateCodec.encodeStateToFirestoreMap(enrichedState)
        assertEquals(true, publicMap["publicRedacted"])
        val publicDecoded = DowStateCodec.decodeStateFromFirestoreMap(
            sessionId = "ROOMDW",
            turnNumber = enrichedState.round,
            phase = enrichedState.phase,
            revision = enrichedState.revision,
            map = publicMap,
        )!!
        assertTrue(publicDecoded.survivorDeck.isEmpty())
        assertTrue(publicDecoded.crisisDeck.isEmpty())
        assertTrue(publicDecoded.players.all { it.secretObjectiveId == null })
        assertTrue(publicDecoded.players.all { it.exileObjectiveId == null })
        assertNull(publicDecoded.activeCrossroads)
        assertTrue(publicDecoded.log.none { it.privateToPlayerId != null })
        assertTrue(publicDecoded.botMinds.isEmpty())

        val seats = DowStateCodec.encodePrivateSeatPayloads(enrichedState, listOf(hostUid, guestUid), hostUid)
        val guestDecoded = DowStateCodec.decodeStateFromFirestoreMap(
            sessionId = "ROOMDW",
            turnNumber = enrichedState.round,
            phase = enrichedState.phase,
            revision = enrichedState.revision,
            map = seats[guestUid]!!,
        )!!
        assertEquals(enrichedState.players[1].secretObjectiveId, guestDecoded.players[1].secretObjectiveId)
        assertEquals("exile_secret_guest", guestDecoded.players[1].exileObjectiveId)
        assertNull(guestDecoded.players[0].secretObjectiveId)
        assertNull(guestDecoded.players[0].exileObjectiveId)
        assertNull(guestDecoded.activeCrossroads)
        assertTrue(guestDecoded.log.any { it.id == "log_guest_private" })
        assertTrue(guestDecoded.log.none { it.id == "log_host_private" })
        assertFalse(guestDecoded.players[0].isBetrayer)
    }

    @Test
    fun marsRedactsPublicDecksAndOpponentHands() {
        val state = MarsRulesEngine.createMatch(
            matchId = "ROOMMR",
            mode = MarsPlayMode.ONLINE,
            seats = listOf(
                MarsSeatConfig(id = hostUid, name = "Host", colorHex = 0xFFE08E45L, isBot = false),
                MarsSeatConfig(id = guestUid, name = "Guest", colorHex = 0xFF3FA9F5L, isBot = false),
            ),
            seed = 42L,
        )
        val stateWithPrompt = state.copy(
            pendingPrompt = com.example.games.mars.model.MarsPendingPrompt(
                kind = com.example.games.mars.model.MarsPromptKind.CHOOSE_KEEP_CARDS,
                playerId = hostUid,
                candidateCardIds = listOf("c001_colonizer_training_camp", "c006_inventors_guild"),
            ),
        )
        val publicMap = MarsStateCodec.encodeBoardMap(stateWithPrompt)
        assertEquals(true, publicMap["publicRedacted"])
        val publicDecoded = MarsStateCodec.decodeState(publicMap["marsStateJson"] as String)!!
        assertEquals(0L, publicDecoded.seed)
        assertTrue(publicDecoded.deckIds.all { it.startsWith("HIDDEN_DECK_") })
        assertTrue(publicDecoded.players.all { it.offeredCorpIds.isEmpty() && it.offeredCardIds.isEmpty() })
        assertTrue(publicDecoded.pendingPrompt!!.candidateCardIds.isEmpty())

        val seats = MarsStateCodec.encodePrivateSeatPayloads(stateWithPrompt, listOf(hostUid, guestUid), hostUid)
        val guestDecoded = MarsStateCodec.decodeState(seats[guestUid]!!["marsStateJson"] as String)!!
        val hostDecoded = MarsStateCodec.decodeState(seats[hostUid]!!["marsStateJson"] as String)!!
        assertEquals(stateWithPrompt.players[1].offeredCorpIds, guestDecoded.players[1].offeredCorpIds)
        assertTrue(guestDecoded.players[0].offeredCorpIds.isEmpty())
        assertTrue(guestDecoded.pendingPrompt!!.candidateCardIds.isEmpty())
        assertEquals(
            listOf("c001_colonizer_training_camp", "c006_inventors_guild"),
            hostDecoded.pendingPrompt!!.candidateCardIds,
        )
    }

    @Test
    fun chinatownRedactsPublicDecksAndOpponentHands() {
        val state = ChinatownEngine.createNewGame(
            sessionId = "ROOMCN",
            mode = GameMode.ONLINE,
            seats = listOf(
                LobbySeat(id = hostUid, name = "Host", colorIndex = 0, host = true),
                LobbySeat(id = guestUid, name = "Guest", colorIndex = 1),
                LobbySeat(id = "bot_2", name = "Bot 2", colorIndex = 2, isBot = true),
            ),
            seed = 42L,
        )
        val stateWithTrades = state.copy(
            tradeOffers = listOf(
                com.example.games.chinatown.model.TradeOffer(
                    offerId = "tr_host_bot",
                    fromPlayerId = hostUid,
                    toPlayerId = "bot_2",
                    offeredCash = 50_000,
                    status = "PENDING",
                ),
                com.example.games.chinatown.model.TradeOffer(
                    offerId = "tr_host_guest",
                    fromPlayerId = hostUid,
                    toPlayerId = guestUid,
                    offeredCash = 20_000,
                    status = "PENDING",
                ),
            ),
        )
        val publicMap = FirestoreOnlineRepository.encodeChinatownStateMap(
            state = stateWithTrades,
            viewerUid = null,
            redactSecrets = true,
        )
        assertEquals(true, publicMap["publicRedacted"])
        assertEquals(emptyList<Int>(), publicMap["lotDeck"])
        assertEquals(emptyList<String>(), publicMap["shopBag"])
        assertTrue((publicMap["tradeOffers"] as List<*>).isEmpty())
        @Suppress("UNCHECKED_CAST")
        val publicPlayers = publicMap["players"] as List<Map<String, Any>>
        assertTrue(publicPlayers.all { (it["dealtLotIds"] as List<*>).isEmpty() && (it["shopHand"] as List<*>).isEmpty() })

        val guestMap = FirestoreOnlineRepository.encodeChinatownStateMap(
            state = stateWithTrades,
            viewerUid = guestUid,
            redactSecrets = true,
        )
        assertNull(guestMap["publicRedacted"])
        @Suppress("UNCHECKED_CAST")
        val guestOffers = guestMap["tradeOffers"] as List<Map<String, Any>>
        assertEquals(listOf("tr_host_guest"), guestOffers.map { it["offerId"] })
        @Suppress("UNCHECKED_CAST")
        val guestPlayers = guestMap["players"] as List<Map<String, Any>>
        assertNotNull(guestPlayers.first { it["id"] == guestUid }["dealtLotIds"])
        assertEquals(stateWithTrades.players[1].dealtLotIds, guestPlayers.first { it["id"] == guestUid }["dealtLotIds"])
        assertTrue((guestPlayers.first { it["id"] == hostUid }["dealtLotIds"] as List<*>).isEmpty())

        // Nearby P2P viewer redaction helper (SEC-18 + SEC-05)
        val nearbyGuestState = ChinatownEngine.redactStateForViewer(stateWithTrades, viewerPlayerId = guestUid)
        assertTrue(nearbyGuestState.lotDeck.isEmpty())
        assertTrue(nearbyGuestState.shopBag.isEmpty())
        assertEquals(listOf("tr_host_guest"), nearbyGuestState.tradeOffers.map { it.offerId })
        assertEquals(stateWithTrades.players[1].dealtLotIds, nearbyGuestState.playerById(guestUid)!!.dealtLotIds)
        assertTrue(nearbyGuestState.playerById(hostUid)!!.dealtLotIds.isEmpty())
        assertTrue(nearbyGuestState.playerById(hostUid)!!.shopHand.isEmpty())
    }

    @Test
    fun riskNearbyRedactedJsonHidesOpponentMissionsAndDeck() {
        val state = RiskEngine.createNewMatch(
            seats = listOf(
                LobbySeat(id = hostUid, name = "Host", colorIndex = 0, host = true),
                LobbySeat(id = guestUid, name = "Guest", colorIndex = 1),
                LobbySeat(id = "bot_2", name = "Bot 2", colorIndex = 2, isBot = true),
            ),
            mode = GameMode.NEARBY_LOCAL,
            victoryMode = RiskVictoryMode.SECRET_MISSIONS,
            sessionId = "NEARBYRK",
            random = Random(99),
        )
        val json = RiskStateCodec.stateToRedactedJson(state, viewerPlayerId = guestUid)
        val decoded = RiskStateCodec.stateFromJson(json)!!
        assertTrue(decoded.cardDeck.isEmpty())
        assertTrue(decoded.botMinds.isEmpty())
        assertEquals(state.playerById(guestUid)!!.secretMissionId, decoded.playerById(guestUid)!!.secretMissionId)
        assertNull(decoded.playerById(hostUid)!!.secretMissionId)
    }
}
