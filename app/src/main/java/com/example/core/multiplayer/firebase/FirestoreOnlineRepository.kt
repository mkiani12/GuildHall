package com.example.core.multiplayer.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.profile.PlayerNameUtils
import com.example.core.preparation.GamePreparationCodec
import com.example.core.preparation.GamePreparationState
import com.example.core.registry.GameCatalog
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.LedgerEvent
import com.example.games.chinatown.model.LotState
import com.example.games.chinatown.model.PlayerAction
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.StagedBuildPlacement
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeStatus
import com.example.games.risk.model.RiskMatchOptions
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PrivateSeatSnapshot(
    val roomId: String,
    val seatUid: String,
    val gameId: String,
    val revision: Int,
    val payload: Map<String, Any?>,
    val updatedAt: Timestamp? = null,
)

data class OnlinePrepSeatRequest(
    val seatUid: String,
    val nonce: String,
    val type: String,
    val round: Int? = null,
    val colorIndex: Int? = null,
)

@Keep
@IgnoreExtraProperties
data class OnlineRoomSummary(
    @DocumentId val id: String = "",
    val gameId: String = GameCatalog.CHINATOWN_ID,
    val roomCode: String = "",
    val hostUid: String = "",
    val memberUids: List<String> = emptyList(),
    val activeMemberUids: List<String> = emptyList(),
    val emptySince: Timestamp? = null,
    val status: String = "LOBBY",
    val year: Int = 1,
    val phase: String = GamePhase.DEAL_LOTS.name,
    val revision: Int = 0,
    val roster: List<LobbySeat> = emptyList(),
    val gameState: GameState? = null,
    val rawBoardState: Map<String, Any?> = emptyMap(),
    val prepRequests: Map<String, OnlinePrepSeatRequest> = emptyMap(),
    val winnerUids: List<String> = emptyList(),
    val finishedPlayerCount: Int? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val isPreparationEnabled: Boolean
        get() = (rawBoardState["prepEnabled"] as? Boolean) == true

    fun hasExplicitRiskOptions(): Boolean =
        rawBoardState.containsKey(RiskMatchOptions.BOARD_STATE_VICTORY_KEY) ||
            rawBoardState.containsKey(RiskMatchOptions.BOARD_STATE_SETUP_KEY) ||
            rawBoardState.containsKey(RiskMatchOptions.BOARD_STATE_STATIC_SETUP_KEY) ||
            rawBoardState.containsKey(RiskMatchOptions.BOARD_STATE_TROOP_LIMIT_KEY) ||
            rawBoardState.containsKey(RiskMatchOptions.BOARD_STATE_BOT_DIFFICULTY_KEY)

    fun riskMatchOptions(): RiskMatchOptions =
        RiskMatchOptions.fromBoardState(
            rawBoardState.mapNotNull { (k, v) -> v?.let { k to it } }.toMap()
        )

    fun decodedPreparationState(): GamePreparationState? =
        (rawBoardState["prepJson"] as? String)
            ?.takeIf { it.isNotBlank() }
            ?.let { GamePreparationCodec.decodeState(it) }
    val isUnfinished: Boolean
        get() = status == "LOBBY" || status == "IN_PROGRESS"

    fun remainingEmptySeconds(nowEpochMs: Long = System.currentTimeMillis()): Long? {
        if (activeMemberUids.isNotEmpty()) return null
        val sinceMs = emptySince?.toDate()?.time ?: return null
        val elapsedSec = ((nowEpochMs - sinceMs) / 1000L).coerceAtLeast(0L)
        return (EMPTY_ROOM_AUTO_DESTROY_SECONDS - elapsedSec).coerceAtLeast(0L)
    }

    fun isReadyForEmptyDestruction(nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        if (activeMemberUids.isNotEmpty()) return false
        val sinceMs = emptySince?.toDate()?.time ?: return false
        return (nowEpochMs - sinceMs) >= EMPTY_ROOM_AUTO_DESTROY_MS
    }

    fun lastActivityEpochMs(): Long? =
        updatedAt?.toDate()?.time ?: createdAt?.toDate()?.time

    fun isInactiveExpired(nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        val lastMs = lastActivityEpochMs() ?: return false
        return (nowEpochMs - lastMs) >= INACTIVE_ROOM_AUTO_DESTROY_MS
    }

    fun isReadyForAutoDestruction(nowEpochMs: Long = System.currentTimeMillis()): Boolean =
        isReadyForEmptyDestruction(nowEpochMs) || isInactiveExpired(nowEpochMs)

    fun remainingInactivitySeconds(nowEpochMs: Long = System.currentTimeMillis()): Long? {
        if (!isUnfinished) return null
        val lastMs = lastActivityEpochMs() ?: return null
        val elapsedSec = ((nowEpochMs - lastMs) / 1000L).coerceAtLeast(0L)
        return (INACTIVE_ROOM_AUTO_DESTROY_SECONDS - elapsedSec).coerceAtLeast(0L)
    }

    companion object {
        const val EMPTY_ROOM_AUTO_DESTROY_SECONDS = 90L
        const val EMPTY_ROOM_AUTO_DESTROY_MS = EMPTY_ROOM_AUTO_DESTROY_SECONDS * 1000L
        const val INACTIVE_ROOM_AUTO_DESTROY_SECONDS = 60L * 60L
        const val INACTIVE_ROOM_AUTO_DESTROY_MS = INACTIVE_ROOM_AUTO_DESTROY_SECONDS * 1000L
    }
}

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val gameId: String = GameCatalog.CHINATOWN_ID,
    val mode: String = "ONLINE",
    val playerName: String = "",
    val winnerName: String = "",
    val finalCash: Int = 0,
    val rank: Int = 1,
    val playerCount: Int = 3,
    val completedBusinesses: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class OnlineActionEnvelope(
    val actionId: String,
    val senderUid: String,
    val processed: Boolean,
    val action: PlayerAction,
    val rawPayload: Map<String, Any?> = emptyMap(),
)

@Keep
@IgnoreExtraProperties
data class RoomChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderUid: String = "",
    val senderName: String = "Guild Player",
    val senderAvatarId: Int = 0,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    companion object {
        const val MAX_MESSAGE_LENGTH = 400

        fun sanitizeText(raw: String): String =
            raw.trim().take(MAX_MESSAGE_LENGTH)

        fun formatTime(timestamp: Timestamp?): String {
            val date: Date = timestamp?.toDate() ?: return ""
            return SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
        }
    }
}

/**
 * Firestore repository for Live Online Multiplayer rooms, actions, and per-user career history.
 * Strictly uses R.string.firestore_database_id (never default DB) and requires Google Sign-In.
 */
class FirestoreOnlineRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to use Live Online multiplayer.")
    }

    fun generateRoomCode(): String = generateSecureRoomCode()

    companion object {
        private val ROOM_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val roomCodeRandom = java.security.SecureRandom()

        fun generateSecureRoomCode(): String = buildString(6) {
            repeat(6) { append(ROOM_CODE_ALPHABET[roomCodeRandom.nextInt(ROOM_CODE_ALPHABET.length)]) }
        }

        fun deduplicateLobbyRoster(roster: List<LobbySeat>): List<LobbySeat> =
            PlayerNameUtils.deduplicateNames(
                items = roster,
                nameSelector = { it.name },
                fallbackPrefix = "Player",
                updater = { seat, finalName -> seat.copy(name = finalName) },
            )

        /**
         * Encodes a Chinatown [GameState] into a Firestore map.
         * When [redactSecrets] is true, undealt decks (`lotDeck`, `discardLotDeck`, `shopBag`)
         * and non-viewer players' private hands/dealt lots/bot internals are stripped so public
         * room documents and guest `privateSeats` snapshots never leak opponents' hidden state.
         */
        fun encodeChinatownStateMap(
            state: GameState,
            viewerUid: String? = null,
            redactSecrets: Boolean = false,
        ): Map<String, Any> {
            val isGameOver = state.phaseEnum() == GamePhase.GAME_OVER
            val playersList = state.players.map { p ->
                val canSeePrivate = !redactSecrets || isGameOver || (viewerUid != null && p.id == viewerUid)
                buildMap<String, Any> {
                    put("id", p.id)
                    put("name", p.name)
                    put("colorIndex", p.colorIndex)
                    put("avatarId", p.avatarId)
                    put("isBot", p.isBot)
                    p.botDifficulty?.let { put("botDifficulty", it) }
                    if (!redactSecrets) {
                        p.botPersona?.let { put("botPersona", it) }
                        if (p.diplomacyTrust.isNotEmpty()) put("diplomacyTrust", p.diplomacyTrust)
                    }
                    put("replacedByBotFromHuman", p.replacedByBotFromHuman)
                    p.disconnectedAtEpochMs?.let { put("disconnectedAtEpochMs", it) }
                    put("cash", p.cash)
                    put("dealtLotIds", if (canSeePrivate) p.dealtLotIds else emptyList<Int>())
                    put("pendingKeptLotIds", if (canSeePrivate) p.pendingKeptLotIds else emptyList<Int>())
                    put("lotSelectionDone", p.lotSelectionDone)
                    put("shopsDrawnThisYear", p.shopsDrawnThisYear)
                    put("shopHand", if (canSeePrivate) p.shopHand else emptyList<String>())
                    put("doneTrading", p.doneTrading)
                    put("doneBuilding", p.doneBuilding)
                    put("lastRoundIncome", p.lastRoundIncome)
                    put("dealsClosed", p.dealsClosed)
                    put("cashSpentInTrades", p.cashSpentInTrades)
                }
            }
            val lotsMap = state.boardLots.entries
                .filter { it.value.ownerId != null || it.value.businessType != null }
                .associate { (k, v) ->
                    k to mapOf(
                        "ownerId" to v.ownerId,
                        "businessType" to v.businessType,
                    ).filterValues { it != null }.mapValues { it.value!! }
                }
            val offersSource = if (redactSecrets) {
                state.tradeOffers
                    .filter { offer ->
                        isGameOver ||
                            offer.status != "PENDING" ||
                            (viewerUid != null && (offer.fromPlayerId == viewerUid || offer.toPlayerId == viewerUid))
                    }
                    .takeLast(30)
            } else {
                state.tradeOffers
            }
            val offersList = offersSource.map { offer ->
                mapOf(
                    "offerId" to offer.offerId,
                    "fromPlayerId" to offer.fromPlayerId,
                    "toPlayerId" to offer.toPlayerId,
                    "offeredCash" to offer.offeredCash,
                    "offeredLots" to offer.offeredLots,
                    "offeredShops" to offer.offeredShops,
                    "requestedCash" to offer.requestedCash,
                    "requestedLots" to offer.requestedLots,
                    "requestedShops" to offer.requestedShops,
                    "status" to offer.status,
                    "createdYear" to offer.createdYear,
                    "offerIntent" to offer.offerIntent,
                    "counteringOfferId" to offer.counteringOfferId,
                ).filterValues { it != null }.mapValues { it.value!! }
            }
            val ledgerSource = if (redactSecrets) state.ledger.takeLast(40) else state.ledger
            val ledgerList = ledgerSource.map { e ->
                mapOf(
                    "id" to e.id,
                    "year" to e.year,
                    "summary" to e.summary,
                    "category" to e.category,
                )
            }
            val stagedBuildsList = state.stagedBuilds.map { sb ->
                mapOf(
                    "playerId" to sb.playerId,
                    "lotId" to sb.lotId,
                    "businessType" to sb.businessType,
                )
            }
            return buildMap {
                put("mode", state.mode)
                put("players", playersList)
                put("boardLots", lotsMap)
                put("lotDeck", if (redactSecrets) emptyList<Int>() else state.lotDeck)
                put("discardLotDeck", if (redactSecrets) emptyList<Int>() else state.discardLotDeck)
                put("shopBag", if (redactSecrets) emptyList<String>() else state.shopBag)
                put("tradeOffers", offersList)
                put("ledger", ledgerList)
                put("activeTurnPlayerIndex", state.activeTurnPlayerIndex)
                put("stagedBuilds", stagedBuildsList)
                if (redactSecrets && viewerUid == null) {
                    put("publicRedacted", true)
                }
            }
        }
    }

    private fun initialPhaseForGame(gameId: String): String = when (gameId) {
        GameCatalog.RISK_ID -> "REINFORCE"
        GameCatalog.MARS_ID -> "MARS_CORP_SELECT"
        GameCatalog.DEAD_OF_WINTER_ID -> "PLAYER_TURNS"
        GameCatalog.SHELEM_ID -> "BIDDING"
        GameCatalog.HOKM_ID -> "HAKEM_SELECTION"
        GameCatalog.HEARTS_ID -> "PASSING"
        GameCatalog.HAFT_KHABIS_ID -> "PLAYING"
        GameCatalog.MONOPOLY_ID -> "ROLL_DICE"
        GameCatalog.CATAN_ID -> "SETUP_SETTLEMENT_1"
        GameCatalog.WINGSPAN_ID -> "PLAYING"
        GameCatalog.POWERGRID_ID -> "AUCTION"
        else -> GamePhase.DEAL_LOTS.name
    }

    /**
     * Builds an optimistic host [OnlineRoomSummary] immediately after [createRoom] succeeds
     * so the Lobby renders instantaneously without waiting for the first snapshot round-trip.
     */
    fun buildInitialHostRoomSummary(
        roomCode: String,
        hostUid: String,
        playerName: String,
        avatarId: Int = 0,
        colorIndex: Int = 0,
        gameId: String = GameCatalog.CHINATOWN_ID,
        preparationStageEnabled: Boolean = false,
        initialExtraBoardState: Map<String, Any> = emptyMap(),
    ): OnlineRoomSummary {
        val code = roomCode.trim().uppercase()
        val resolvedGameId = if (gameId in GameCatalog.registeredGameIds) gameId else GameCatalog.CHINATOWN_ID
        val cleanName = playerName.trim().ifBlank { "Host" }.take(30)
        val hostSeat = LobbySeat(
            id = hostUid,
            name = cleanName,
            colorIndex = colorIndex.coerceIn(0, 4),
            avatarId = avatarId,
            isBot = false,
            ready = true,
            host = true,
        )
        val initialBoardState: Map<String, Any> = buildMap {
            putAll(initialExtraBoardState)
            if (preparationStageEnabled) {
                put("prepEnabled", true)
            } else {
                remove("prepEnabled")
            }
        }
        return OnlineRoomSummary(
            id = code,
            gameId = resolvedGameId,
            roomCode = code,
            hostUid = hostUid,
            memberUids = listOf(hostUid),
            activeMemberUids = listOf(hostUid),
            emptySince = null,
            status = "LOBBY",
            year = 1,
            phase = initialPhaseForGame(resolvedGameId),
            revision = 0,
            roster = listOf(hostSeat),
            gameState = null,
            rawBoardState = initialBoardState,
        )
    }

    suspend fun createRoom(
        playerName: String,
        colorIndex: Int = 0,
        avatarId: Int = 0,
        gameId: String = GameCatalog.CHINATOWN_ID,
        preparationStageEnabled: Boolean = false,
        initialExtraBoardState: Map<String, Any> = emptyMap(),
    ): Result<String> {
        val code = generateRoomCode()
        val path = "onlineRooms/$code"
        val resolvedGameId = if (gameId in GameCatalog.registeredGameIds) gameId else GameCatalog.CHINATOWN_ID
        return try {
            val uid = requireUserId()
            val cleanName = playerName.trim().ifBlank { "Host" }.take(30)
            val seatMap = mapOf(
                "uid" to uid,
                "name" to cleanName,
                "colorIndex" to colorIndex.coerceIn(0, 4),
                "avatarId" to avatarId,
                "isBot" to false,
                "ready" to true,
            )
            val initialPhase = initialPhaseForGame(resolvedGameId)
            val initialBoardState: Map<String, Any> = buildMap {
                putAll(initialExtraBoardState)
                if (preparationStageEnabled) {
                    put("prepEnabled", true)
                } else {
                    remove("prepEnabled")
                }
            }
            val payload = mapOf<String, Any?>(
                "gameId" to resolvedGameId,
                "roomCode" to code,
                "hostUid" to uid,
                "memberUids" to listOf(uid),
                "activeMemberUids" to listOf(uid),
                "emptySince" to null,
                "roster" to listOf(seatMap),
                "status" to "LOBBY",
                "year" to 1,
                "phase" to initialPhase,
                "revision" to 0,
                "boardState" to initialBoardState,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("onlineRooms").document(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(rawCode: String, playerName: String, avatarId: Int = 0): Result<String> =
        joinRoomReturningSummary(rawCode, playerName, avatarId).map { it.roomCode }

    /**
     * Atomically joins [rawCode] inside a Firestore transaction so simultaneous invite
     * acceptances retry cleanly without write collisions, returning the updated [OnlineRoomSummary].
     */
    suspend fun joinRoomReturningSummary(
        rawCode: String,
        playerName: String,
        avatarId: Int = 0,
    ): Result<OnlineRoomSummary> {
        val code = rawCode.trim().uppercase()
        if (!code.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character room code."))
        }
        val path = "onlineRooms/$code"
        return try {
            val uid = requireUserId()
            val cleanName = playerName.trim().ifBlank { "Player" }.take(30)
            val docRef = db.collection("onlineRooms").document(code)

            val updatedRoom = db.runTransaction { transaction ->
                val snap = transaction.get(docRef)
                if (!snap.exists()) {
                    throw IllegalArgumentException("Room $code was not found.")
                }
                val room = parseRoomSnapshot(snap)
                    ?: throw IllegalStateException("Room data could not be parsed.")

                if (room.status == "FINISHED") {
                    throw IllegalStateException("Room $code has already finished.")
                }
                if (room.isInactiveExpired()) {
                    throw IllegalStateException("Room $code expired after 1 hour of inactivity.")
                }

                if (uid in room.memberUids) {
                    val nextActive = (room.activeMemberUids + uid).distinct()
                    if (uid !in room.activeMemberUids || room.emptySince != null) {
                        transaction.update(
                            docRef,
                            mapOf(
                                "activeMemberUids" to nextActive,
                                "emptySince" to null,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    }
                    return@runTransaction room.copy(
                        activeMemberUids = nextActive,
                        emptySince = null,
                    )
                }

                if (room.status != "LOBBY") {
                    throw IllegalStateException("Room $code has already started.")
                }
                val maxSeats = GameCatalog.gameById(room.gameId)?.maxPlayers ?: 5
                if (room.memberUids.size >= maxSeats) {
                    throw IllegalStateException("Room $code is full ($maxSeats/$maxSeats players).")
                }

                val usedColors = room.roster.map { it.colorIndex }.toSet()
                val nextColor = (0 until maxSeats).firstOrNull { it !in usedColors } ?: (room.roster.size % maxSeats)
                val newSeat = LobbySeat(
                    id = uid,
                    name = cleanName,
                    colorIndex = nextColor,
                    avatarId = avatarId,
                    isBot = false,
                    ready = true,
                    host = false,
                )
                val dedupedNewName = deduplicateLobbyRoster(room.roster + newSeat).lastOrNull()?.name ?: cleanName
                val finalNewSeat = newSeat.copy(name = dedupedNewName)
                val newRoster = room.roster + finalNewSeat
                val existingRawSeats = (snap.get("roster") as? List<*>)
                    ?.mapNotNull { entry ->
                        @Suppress("UNCHECKED_CAST")
                        (entry as? Map<String, Any?>)?.toMap()
                    }
                    ?: room.roster.map { seat ->
                        mapOf(
                            "uid" to seat.id,
                            "name" to seat.name,
                            "colorIndex" to seat.colorIndex,
                            "avatarId" to seat.avatarId,
                            "isBot" to seat.isBot,
                            "ready" to seat.ready,
                        )
                    }
                val newSeatMap = mapOf(
                    "uid" to finalNewSeat.id,
                    "name" to finalNewSeat.name,
                    "colorIndex" to finalNewSeat.colorIndex,
                    "avatarId" to finalNewSeat.avatarId,
                    "isBot" to finalNewSeat.isBot,
                    "ready" to finalNewSeat.ready,
                )
                val newRosterMaps = existingRawSeats + newSeatMap
                val newMembers = room.memberUids + uid
                val newActive = (room.activeMemberUids + uid).distinct()

                transaction.update(
                    docRef,
                    mapOf(
                        "memberUids" to newMembers,
                        "activeMemberUids" to newActive,
                        "emptySince" to null,
                        "roster" to newRosterMaps,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                room.copy(
                    memberUids = newMembers,
                    activeMemberUids = newActive,
                    emptySince = null,
                    roster = newRoster,
                )
            }.await()

            Result.success(updatedRoom)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: IllegalStateException) {
            if (e.message?.contains("expired", ignoreCase = true) == true) {
                runCatching { destroyRoomIfExpired(code) }
            }
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveLobby(room: OnlineRoomSummary, terminateIfHost: Boolean = true): Result<Unit> {
        val path = "onlineRooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("onlineRooms").document(room.roomCode)
            if (room.hostUid == uid && room.status == "LOBBY") {
                if (terminateIfHost) {
                    docRef.delete().await()
                } else {
                    markPresenceLeft(room.roomCode)
                }
            } else if (uid in room.memberUids && room.status == "LOBBY") {
                db.runTransaction { transaction ->
                    val snap = transaction.get(docRef)
                    if (!snap.exists()) return@runTransaction
                    val currentStatus = snap.getString("status") ?: "LOBBY"
                    if (currentStatus != "LOBBY") return@runTransaction
                    val currentMembers = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: room.memberUids
                    if (uid !in currentMembers) return@runTransaction
                    val currentActive = (snap.get("activeMemberUids") as? List<*>)?.filterIsInstance<String>() ?: room.activeMemberUids
                    val remainingMembers = currentMembers.filterNot { it == uid }
                    val remainingActive = currentActive.filterNot { it == uid }
                    val existingRawSeats = (snap.get("roster") as? List<*>)
                        ?.mapNotNull { entry ->
                            @Suppress("UNCHECKED_CAST")
                            (entry as? Map<String, Any?>)?.toMap()
                        }
                        ?: room.roster.map { seat ->
                            mapOf(
                                "uid" to seat.id,
                                "name" to seat.name,
                                "colorIndex" to seat.colorIndex,
                                "avatarId" to seat.avatarId,
                                "isBot" to seat.isBot,
                                "ready" to seat.ready,
                            )
                        }
                    val remainingRoster = existingRawSeats.filterNot { (it["uid"] as? String) == uid }
                    val emptyTs: Any? = if (remainingActive.isEmpty()) FieldValue.serverTimestamp() else null
                    transaction.update(
                        docRef,
                        mapOf(
                            "memberUids" to remainingMembers,
                            "activeMemberUids" to remainingActive,
                            "emptySince" to emptyTs,
                            "roster" to remainingRoster,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }.await()
            } else if (uid in room.memberUids && room.status == "IN_PROGRESS") {
                markPresenceLeft(room.roomCode)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Explicitly terminates an online room when the HOST chooses to end the game for everyone.
     * - While in `LOBBY`: deletes the room document immediately.
     * - While `IN_PROGRESS`: transitions status to `FINISHED` and phase to `GAME_OVER` under
     *   Firestore rule Action 4 (host state commit) so all players exit and the room leaves
     *   every player's Unfinished Online Matches list.
     */
    suspend fun terminateOnlineRoomAsHost(room: OnlineRoomSummary): Result<Unit> {
        val path = "onlineRooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            if (room.hostUid != uid) {
                return Result.failure(IllegalStateException("Only the host can terminate this room."))
            }
            val docRef = db.collection("onlineRooms").document(room.roomCode)
            if (room.status == "LOBBY") {
                docRef.delete().await()
            } else if (room.status == "IN_PROGRESS") {
                docRef.update(
                    mapOf(
                        "status" to "FINISHED",
                        "phase" to "GAME_OVER",
                        "revision" to (room.revision + 1),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun getRoomByCode(roomCode: String): Result<OnlineRoomSummary?> {
        val code = roomCode.trim().uppercase()
        val path = "onlineRooms/$code"
        return try {
            requireUserId()
            val snap = db.collection("onlineRooms").document(code).get().await()
            Result.success(if (snap.exists()) parseRoomSnapshot(snap) else null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Marks the signed-in member as actively present inside [roomCode], clearing any pending
     * 1:30 empty-room auto-destruction countdown.
     */
    suspend fun markPresenceEntered(roomCode: String): Result<Unit> {
        val code = roomCode.trim().uppercase()
        val path = "onlineRooms/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("onlineRooms").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val room = parseRoomSnapshot(snap) ?: return Result.success(Unit)
            if (uid !in room.memberUids || room.status == "FINISHED") return Result.success(Unit)
            if (room.isInactiveExpired()) {
                destroyRoomIfExpired(code)
                return Result.success(Unit)
            }
            val nextActive = (room.activeMemberUids + uid).filter { it in room.memberUids }.distinct()
            if (uid in room.activeMemberUids && room.emptySince == null) return Result.success(Unit)
            docRef.update(
                mapOf(
                    "activeMemberUids" to nextActive,
                    "emptySince" to null,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Marks the signed-in member as having temporarily left [roomCode].
     * When the last active player leaves, sets `emptySince = FieldValue.serverTimestamp()`,
     * starting the server-enforced 1:30 (90-second) empty-room auto-destruction timer.
     */
    suspend fun markPresenceLeft(roomCode: String): Result<Boolean> {
        val code = roomCode.trim().uppercase()
        val path = "onlineRooms/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("onlineRooms").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(false)
            val room = parseRoomSnapshot(snap) ?: return Result.success(false)
            if (uid !in room.memberUids || room.status == "FINISHED") return Result.success(false)
            val nextActive = room.activeMemberUids.filter { it in room.memberUids && it != uid }.distinct()
            val becameEmpty = nextActive.isEmpty()
            val emptySinceValue: Any? = when {
                !becameEmpty -> null
                room.emptySince != null -> room.emptySince
                else -> FieldValue.serverTimestamp()
            }
            docRef.update(
                mapOf(
                    "activeMemberUids" to nextActive,
                    "emptySince" to emptySinceValue,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(becameEmpty)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Destroys an online room ONLY if zero active players remain AND at least 1:30 (90 seconds)
     * have elapsed since `emptySince`, or once >= 1 hour of inactivity has elapsed.
     */
    suspend fun destroyRoomIfEmptyFor90Seconds(roomCode: String): Result<Boolean> =
        destroyRoomIfExpired(roomCode)

    /**
     * Auto-deletes an online room if it is empty for >= 90s OR inactive (`updatedAt`/`createdAt`)
     * for >= 1 hour. Includes a safe transition fallback for legacy rooms if server rules on
     * an existing Firebase project have not yet been re-deployed.
     */
    suspend fun destroyRoomIfExpired(roomCode: String): Result<Boolean> {
        val code = roomCode.trim().uppercase()
        return try {
            val uid = requireUserId()
            val docRef = db.collection("onlineRooms").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(false)
            val room = parseRoomSnapshot(snap) ?: return Result.success(false)
            if (!room.isReadyForAutoDestruction()) {
                return Result.success(false)
            }
            try {
                docRef.delete().await()
                Result.success(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseFirestoreException) {
                if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    return Result.failure(e)
                }
                when {
                    room.isInactiveExpired() && room.status == "IN_PROGRESS" && room.hostUid == uid -> {
                        docRef.update(
                            mapOf(
                                "status" to "FINISHED",
                                "phase" to "GAME_OVER",
                                "revision" to (room.revision + 1),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                        Result.success(true)
                    }
                    room.isInactiveExpired() && uid in room.activeMemberUids && room.isUnfinished -> {
                        markPresenceLeft(code)
                    }
                    else -> Result.failure(e)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Expected PERMISSION_DENIED if another player rejoined or thresholds were not yet reached
            Result.failure(e)
        }
    }

    suspend fun publishHostLobbyPreparation(
        roomCode: String,
        roomRevision: Int,
        prepEnabled: Boolean,
        prepState: GamePreparationState?,
        updatedRoster: List<LobbySeat>? = null,
        preservedBoardEntries: Map<String, Any> = emptyMap(),
    ): Result<Unit> {
        val path = "onlineRooms/$roomCode"
        return try {
            requireUserId()
            val boardMap = preservedBoardEntries.toMutableMap()
            boardMap["prepEnabled"] = prepEnabled
            if (prepState != null) {
                boardMap["prepJson"] = GamePreparationCodec.encodeState(prepState)
            } else {
                boardMap.remove("prepJson")
            }
            val updates = mutableMapOf<String, Any>(
                "revision" to (roomRevision + 1),
                "boardState" to boardMap,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (updatedRoster != null) {
                updates["roster"] = updatedRoster.map { seat ->
                    mapOf(
                        "uid" to seat.id,
                        "name" to seat.name,
                        "colorIndex" to seat.colorIndex,
                        "avatarId" to seat.avatarId,
                        "isBot" to seat.isBot,
                        "ready" to seat.ready,
                    )
                }
            }
            db.collection("onlineRooms").document(roomCode).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishHostLobbyBoardOptions(
        roomCode: String,
        roomRevision: Int,
        currentBoardState: Map<String, Any?>,
        optionsEntries: Map<String, Any>,
    ): Result<Unit> {
        val path = "onlineRooms/$roomCode"
        return try {
            requireUserId()
            val nextBoard = mutableMapOf<String, Any>()
            currentBoardState.forEach { (k, v) -> if (v != null) nextBoard[k] = v }
            nextBoard.putAll(optionsEntries)
            db.collection("onlineRooms").document(roomCode).update(
                mapOf(
                    "revision" to (roomRevision + 1),
                    "boardState" to nextBoard,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun submitGuestPreparationRequest(
        roomCode: String,
        type: String,
        round: Int? = null,
        colorIndex: Int? = null,
    ): Result<Unit> {
        val code = roomCode.trim().uppercase()
        val path = "onlineRooms/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("onlineRooms").document(code)
            val nonce = UUID.randomUUID().toString()
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val status = snap.getString("status") ?: "LOBBY"
                if (status != "LOBBY") {
                    throw IllegalStateException("Room is no longer in preparation lobby.")
                }
                val rosterRaw = snap.get("roster") as? List<*>
                    ?: throw IllegalStateException("Room roster missing.")
                var foundSelf = false
                val updatedRoster = rosterRaw.mapNotNull { entry ->
                    val m = (entry as? Map<String, Any?>)?.toMutableMap() ?: return@mapNotNull null
                    if (m["uid"] == uid) {
                        foundSelf = true
                        m["prepReqNonce"] = nonce
                        m["prepReqType"] = type
                        if (round != null) m["prepReqRound"] = round else m.remove("prepReqRound")
                        if (colorIndex != null) m["prepReqColor"] = colorIndex else m.remove("prepReqColor")
                    }
                    m.filterValues { it != null }
                }
                if (!foundSelf) {
                    throw IllegalStateException("You are not seated in this room.")
                }
                tx.update(
                    docRef,
                    mapOf(
                        "roster" to updatedRoster,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishHostGameState(
        roomCode: String,
        state: GameState,
        status: String = if (state.phaseEnum() == GamePhase.GAME_OVER) "FINISHED" else "IN_PROGRESS",
        updatedRoster: List<LobbySeat>? = null,
        memberUids: List<String>? = null,
        removedMemberUids: List<String> = emptyList(),
    ): Result<Unit> {
        val code = roomCode.trim().uppercase()
        val path = "onlineRooms/$code"
        return try {
            val hostUid = requireUserId()
            val kickedSet = (removedMemberUids + state.players.filter { it.hostKicked }.map { it.id })
                .filter { it.isNotBlank() && it != hostUid }
                .toSet()
            val publicBoardMap = encodePublicGameStateToMap(state)
            val updates = mutableMapOf<String, Any>(
                "status" to status,
                "year" to state.year,
                "phase" to state.phase,
                "revision" to state.revision,
                "boardState" to publicBoardMap,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (removedMemberUids.isNotEmpty()) {
                val safeRemoved = removedMemberUids.filter { it.isNotBlank() && it != hostUid }.distinct()
                if (safeRemoved.isNotEmpty()) {
                    updates["memberUids"] = FieldValue.arrayRemove(*safeRemoved.toTypedArray())
                    updates["activeMemberUids"] = FieldValue.arrayRemove(*safeRemoved.toTypedArray())
                }
            }
            if (status == "FINISHED") {
                val topCash = state.players.maxOfOrNull { it.cash } ?: Int.MIN_VALUE
                val winners = state.players
                    .filter { it.cash == topCash && !it.isBot && !it.hostKicked }
                    .map { it.id }
                    .distinct()
                    .take(6)
                updates["winnerUids"] = winners
                updates["finishedPlayerCount"] = state.players.size.coerceIn(1, 6)
            }
            if (updatedRoster != null) {
                updates["roster"] = updatedRoster.map { seat ->
                    mapOf(
                        "uid" to seat.id,
                        "name" to seat.name,
                        "colorIndex" to seat.colorIndex,
                        "avatarId" to seat.avatarId,
                        "isBot" to seat.isBot,
                        "ready" to seat.ready,
                    )
                }
            }
            val humanTargets = (memberUids?.takeIf { it.isNotEmpty() }
                ?: state.players.filter { (!it.isBot || it.replacedByBotFromHuman) && !it.hostKicked }.map { it.id })
                .filter { it.isNotBlank() && !it.startsWith("bot_") && it !in kickedSet }
                .distinct()
            val roomDocRef = db.collection("onlineRooms").document(code)
            if (humanTargets.isNotEmpty() || kickedSet.isNotEmpty()) {
                val batch = db.batch()
                batch.update(roomDocRef, updates)
                for (seatUid in humanTargets) {
                    val payload = if (seatUid == hostUid) {
                        encodeGameStateToMap(state, viewerUid = null, redactSecrets = false)
                    } else {
                        encodeGameStateToMap(state, viewerUid = seatUid, redactSecrets = true)
                    }
                    val seatRef = roomDocRef.collection("privateSeats").document(seatUid)
                    batch.set(
                        seatRef,
                        mapOf(
                            "roomId" to code,
                            "seatUid" to seatUid,
                            "gameId" to GameCatalog.CHINATOWN_ID,
                            "revision" to state.revision,
                            "payload" to payload,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                for (removedUid in removedMemberUids.filter { it.isNotBlank() && it != hostUid }.distinct()) {
                    batch.delete(roomDocRef.collection("privateSeats").document(removedUid))
                }
                batch.commit().await()
            } else {
                roomDocRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishHostRawBoardState(
        roomCode: String,
        status: String,
        turnNumber: Int,
        phase: String,
        revision: Int,
        boardMap: Map<String, Any>,
        updatedRoster: List<LobbySeat>? = null,
        gameId: String? = null,
        privateSeatPayloads: Map<String, Map<String, Any>> = emptyMap(),
        winnerUids: List<String>? = null,
        finishedPlayerCount: Int? = null,
        removedMemberUids: List<String> = emptyList(),
    ): Result<Unit> {
        val code = roomCode.trim().uppercase()
        val path = "onlineRooms/$code"
        return try {
            val hostUid = requireUserId()
            val safeRemoved = removedMemberUids.filter { it.isNotBlank() && it != hostUid }.distinct()
            val removedSet = safeRemoved.toSet()
            val updates = mutableMapOf<String, Any>(
                "status" to status,
                "year" to turnNumber.coerceIn(1, 500),
                "phase" to phase,
                "revision" to revision,
                "boardState" to boardMap,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (safeRemoved.isNotEmpty()) {
                updates["memberUids"] = FieldValue.arrayRemove(*safeRemoved.toTypedArray())
                updates["activeMemberUids"] = FieldValue.arrayRemove(*safeRemoved.toTypedArray())
            }
            if (winnerUids != null) {
                updates["winnerUids"] = winnerUids.distinct().take(6)
            }
            if (finishedPlayerCount != null) {
                updates["finishedPlayerCount"] = finishedPlayerCount.coerceIn(1, 6)
            }
            if (updatedRoster != null) {
                updates["roster"] = updatedRoster.map { seat ->
                    mapOf(
                        "uid" to seat.id,
                        "name" to seat.name,
                        "colorIndex" to seat.colorIndex,
                        "avatarId" to seat.avatarId,
                        "isBot" to seat.isBot,
                        "ready" to seat.ready,
                    )
                }
            }
            val roomDocRef = db.collection("onlineRooms").document(code)
            val validPrivateSeats = privateSeatPayloads.filterKeys {
                it.isNotBlank() && !it.startsWith("bot_") && it !in removedSet
            }
            if ((validPrivateSeats.isNotEmpty() && !gameId.isNullOrBlank()) || safeRemoved.isNotEmpty()) {
                val batch = db.batch()
                batch.update(roomDocRef, updates)
                if (!gameId.isNullOrBlank()) {
                    for ((seatUid, payload) in validPrivateSeats) {
                        val seatRef = roomDocRef.collection("privateSeats").document(seatUid)
                        batch.set(
                            seatRef,
                            mapOf(
                                "roomId" to code,
                                "seatUid" to seatUid,
                                "gameId" to gameId,
                                "revision" to revision.coerceIn(0, 100_000),
                                "payload" to payload,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    }
                }
                for (removedUid in safeRemoved) {
                    batch.delete(roomDocRef.collection("privateSeats").document(removedUid))
                }
                batch.commit().await()
            } else {
                roomDocRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitRawRoomAction(
        room: OnlineRoomSummary,
        actionType: String,
        payloadMap: Map<String, Any>,
        actionId: String = UUID.randomUUID().toString(),
    ): Result<Unit> {
        val path = "onlineRooms/${room.roomCode}/actions/$actionId"
        return try {
            val uid = requireUserId()
            val docMap = mapOf(
                "roomId" to room.roomCode,
                "senderUid" to uid,
                "hostUid" to room.hostUid,
                "memberUids" to room.memberUids,
                "actionType" to actionType,
                "payload" to payloadMap,
                "processed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("onlineRooms")
                .document(room.roomCode)
                .collection("actions")
                .document(actionId)
                .set(docMap)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitPlayerAction(
        room: OnlineRoomSummary,
        action: PlayerAction,
    ): Result<Unit> {
        val actionId = action.actionId.ifBlank { UUID.randomUUID().toString() }
        val path = "onlineRooms/${room.roomCode}/actions/$actionId"
        return try {
            val uid = requireUserId()
            val payloadMap = encodeActionPayloadToMap(action)
            val docMap = mapOf(
                "roomId" to room.roomCode,
                "senderUid" to uid,
                "hostUid" to room.hostUid,
                "memberUids" to room.memberUids,
                "actionType" to action.actionType,
                "payload" to payloadMap,
                "processed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("onlineRooms")
                .document(room.roomCode)
                .collection("actions")
                .document(actionId)
                .set(docMap)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markActionProcessed(roomCode: String, actionId: String): Result<Unit> {
        val path = "onlineRooms/$roomCode/actions/$actionId"
        return try {
            requireUserId()
            db.collection("onlineRooms")
                .document(roomCode)
                .collection("actions")
                .document(actionId)
                .update(
                    mapOf(
                        "processed" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyRooms(): Flow<List<OnlineRoomSummary>> = flow {
        val uid = requireUserId()
        val path = "onlineRooms"
        emitAll(
            db.collection("onlineRooms")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { parseRoomSnapshot(it) }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<OnlineRoomSummary?> = flow {
        val uid = requireUserId()
        val code = roomCode.trim().uppercase()
        val path = "onlineRooms/$code"
        emitAll(
            db.collection("onlineRooms")
                .document(code)
                .snapshots()
                .map { snap -> if (snap.exists()) parseRoomSnapshot(snap) else null }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Strictly observes ONLY the caller's own `privateSeats/{uid}` document (single-doc GET, never list).
     * Emits null while the room is still in LOBBY or before the host writes the first seat snapshot.
     */
    fun observeMyPrivateSeat(roomCode: String): Flow<PrivateSeatSnapshot?> = flow {
        val uid = requireUserId()
        val code = roomCode.trim().uppercase()
        emitAll(
            db.collection("onlineRooms")
                .document(code)
                .collection("privateSeats")
                .document(uid)
                .snapshots()
                .map { snap -> if (snap.exists()) parsePrivateSeatSnapshot(snap, code, uid) else null }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    // Gracefully fall back to null if the room was deleted or caller is no longer seated.
                    emit(null)
                }
        )
    }

    /**
     * Combines the public room metadata with the caller's strictly-locked `privateSeats/{uid}` snapshot.
     * Whenever the host publishes a redacted public `boardState` (`publicRedacted == true`), this hydrates
     * `rawBoardState` (and Chinatown `gameState`) from the caller's own private seat document so guests
     * see only their own private cards/secrets while public room documents remain leak-free.
     */
    fun observeRoomForSession(roomCode: String): Flow<OnlineRoomSummary?> = flow {
        val uid = requireUserId()
        val code = roomCode.trim().uppercase()
        emitAll(
            combine(
                observeRoom(code),
                observeMyPrivateSeat(code).onStart { emit(null) },
            ) { room, privateSeat -> room to privateSeat }
                .transform { (room, privateSeat) ->
                    if (room == null) {
                        emit(null)
                        return@transform
                    }
                    if (room.status == "LOBBY") {
                        emit(room)
                        return@transform
                    }
                    val isPublicRedacted = room.rawBoardState["publicRedacted"] == true
                    val hasPrivateMatch = privateSeat != null &&
                        privateSeat.roomId == room.roomCode &&
                        privateSeat.revision >= room.revision &&
                        privateSeat.payload.isNotEmpty()
                    if (hasPrivateMatch) {
                        val hydratedChinatown = if (room.gameId == GameCatalog.CHINATOWN_ID) {
                            decodeGameStateFromMap(
                                sessionId = room.roomCode,
                                year = room.year,
                                phase = room.phase,
                                revision = privateSeat!!.revision,
                                map = privateSeat.payload,
                            )
                        } else {
                            room.gameState
                        }
                        emit(
                            room.copy(
                                rawBoardState = privateSeat!!.payload,
                                gameState = hydratedChinatown,
                            )
                        )
                    } else if (room.status != "IN_PROGRESS" || !isPublicRedacted || uid !in room.memberUids) {
                        emit(room)
                    }
                }
        )
    }

    fun observeRoomActions(roomCode: String): Flow<List<OnlineActionEnvelope>> = flow {
        val uid = requireUserId()
        val path = "onlineRooms/$roomCode/actions"
        emitAll(
            db.collection("onlineRooms")
                .document(roomCode)
                .collection("actions")
                .whereEqualTo("hostUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { parseActionSnapshot(it) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Real-time bounded room chat listener matching firestore.rules (`request.query.limit <= 100`).
     * Queries latest 80 messages descending and returns them in chronological ascending order.
     */
    fun observeRoomMessages(roomCode: String): Flow<List<RoomChatMessage>> = flow {
        val uid = requireUserId()
        val code = roomCode.trim().uppercase()
        val path = "onlineRooms/$code/messages"
        emitAll(
            db.collection("onlineRooms")
                .document(code)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(80)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                ?: return@mapNotNull null
                            val text = (data["text"] as? String)?.takeIf { it.isNotBlank() }
                                ?: return@mapNotNull null
                            RoomChatMessage(
                                id = doc.id,
                                roomId = data["roomId"] as? String ?: code,
                                senderUid = data["senderUid"] as? String ?: "",
                                senderName = data["senderName"] as? String ?: "Guild Player",
                                senderAvatarId = (data["senderAvatarId"] as? Number)?.toInt()?.coerceIn(0, 29) ?: 0,
                                text = text,
                                createdAt = data["createdAt"] as? Timestamp,
                            )
                        }
                        .sortedWith(
                            compareBy<RoomChatMessage>(
                                { it.createdAt?.seconds ?: Long.MAX_VALUE },
                                { it.createdAt?.nanoseconds ?: Int.MAX_VALUE },
                                { it.id },
                            )
                        )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendRoomMessage(
        roomCode: String,
        senderName: String,
        senderAvatarId: Int,
        rawText: String,
    ): Result<Unit> {
        val code = roomCode.trim().uppercase()
        if (!code.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException("Invalid room code."))
        }
        val cleanText = RoomChatMessage.sanitizeText(rawText)
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty."))
        }
        val messageId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "onlineRooms/$code/messages/$messageId"
        return try {
            val uid = requireUserId()
            val cleanName = senderName.trim().ifBlank { "Guild Player" }.take(40)
            val payload = mapOf(
                "roomId" to code,
                "senderUid" to uid,
                "senderName" to cleanName,
                "senderAvatarId" to senderAvatarId.coerceIn(0, 29),
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("onlineRooms")
                .document(code)
                .collection("messages")
                .document(messageId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun archiveMatchRecord(record: MatchRecord): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matchHistory"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("matchHistory").document()
            path = docRef.path
            val resolvedGameId = if (record.gameId in GameCatalog.registeredGameIds) {
                record.gameId
            } else {
                GameCatalog.CHINATOWN_ID
            }
            val payload = mapOf(
                "gameId" to resolvedGameId,
                "mode" to record.mode,
                "playerName" to record.playerName.trim().ifBlank { "Player" }.take(40),
                "winnerName" to record.winnerName.trim().ifBlank { "Winner" }.take(40),
                "finalCash" to record.finalCash.coerceIn(0, 50_000_000),
                "rank" to record.rank.coerceIn(1, 6),
                "playerCount" to record.playerCount.coerceIn(1, 6),
                "completedBusinesses" to record.completedBusinesses.coerceIn(0, 42),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeMatchHistory(): Flow<List<MatchRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/matchHistory"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("matchHistory")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatchRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun archiveHokmMatchRecord(
        record: com.example.games.hokm.stats.HokmMatchRecord,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/hokmMatches"
        return try {
            val uid = requireUserId()
            val docId = com.example.games.hokm.stats.HokmStatsStore.sanitizeDocumentId(record.matchId)
            val docRef = db.collection("users").document(uid).collection("hokmMatches").document(docId)
            path = docRef.path
            val normalizedRecord = record.copy(matchId = docId, syncedToCloud = true)
            val encodedJson = com.example.games.hokm.stats.HokmStatsStore.encodeRecordJson(normalizedRecord)
                .let { raw ->
                    if (raw.length <= 15_500) raw
                    else com.example.games.hokm.stats.HokmStatsStore.encodeRecordJson(
                        normalizedRecord.copy(rounds = normalizedRecord.rounds.takeLast(12)),
                    ).take(15_900)
                }
            val storageMode = when (record.mode) {
                com.example.games.hokm.model.HokmPlayMode.ONLINE -> "ONLINE"
                com.example.games.hokm.model.HokmPlayMode.NEARBY -> "NEARBY_LOCAL"
                com.example.games.hokm.model.HokmPlayMode.PASS_AND_PLAY -> "PASS_AND_PLAY"
            }
            val payload = mapOf(
                "matchId" to docId,
                "mode" to storageMode,
                "wonMatch" to record.wonMatch,
                "localTeamScore" to record.localTeamScore.coerceIn(0, 30),
                "opponentTeamScore" to record.opponentTeamScore.coerceIn(0, 30),
                "targetScore" to record.targetScore.coerceIn(1, 30),
                "handsPlayed" to record.handsPlayed.coerceIn(0, 40),
                "handsWon" to record.handsWon.coerceIn(0, 40),
                "tricksWon" to record.tricksWon.coerceIn(0, 520),
                "tricksLost" to record.tricksLost.coerceIn(0, 520),
                "kotWins" to record.kotWins.coerceIn(0, 20),
                "hakemKotiWins" to record.hakemKotiWins.coerceIn(0, 20),
                "baamWins" to record.baamWins.coerceIn(0, 5),
                "recordJson" to encodedJson,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeHokmMatchRecords(): Flow<List<com.example.games.hokm.stats.HokmMatchRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/hokmMatches"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("hokmMatches")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val rawJson = doc.getString("recordJson")
                        val decoded = com.example.games.hokm.stats.HokmStatsStore.decodeRecordJson(rawJson)
                        decoded?.copy(matchId = doc.id, syncedToCloud = true)
                    }.sortedByDescending { it.playedAtEpochMs }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    // --- Native Map/List Serialization Helpers (Zero raw JSON strings in Firestore) ---

    @Suppress("UNCHECKED_CAST")
    private fun parseRoomSnapshot(doc: DocumentSnapshot): OnlineRoomSummary? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val gameId = (data["gameId"] as? String)?.takeIf { it.isNotBlank() } ?: GameCatalog.CHINATOWN_ID
        val roomCode = data["roomCode"] as? String ?: doc.id
        val hostUid = data["hostUid"] as? String ?: ""
        val memberUids = (data["memberUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val activeMemberUids = if (data.containsKey("activeMemberUids")) {
            (data["activeMemberUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        } else {
            memberUids
        }
        val emptySince = data["emptySince"] as? Timestamp
        val status = data["status"] as? String ?: "LOBBY"
        val year = (data["year"] as? Number)?.toInt() ?: 1
        val phase = data["phase"] as? String ?: GamePhase.DEAL_LOTS.name
        val revision = (data["revision"] as? Number)?.toInt() ?: 0

        val rosterRaw = data["roster"] as? List<*> ?: emptyList<Any>()
        val prepRequests = mutableMapOf<String, OnlinePrepSeatRequest>()
        val rawRoster = rosterRaw.mapNotNull { entry ->
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            val uid = m["uid"] as? String ?: return@mapNotNull null
            val reqNonce = m["prepReqNonce"] as? String
            val reqType = m["prepReqType"] as? String
            if (!reqNonce.isNullOrBlank() && !reqType.isNullOrBlank()) {
                prepRequests[uid] = OnlinePrepSeatRequest(
                    seatUid = uid,
                    nonce = reqNonce,
                    type = reqType,
                    round = (m["prepReqRound"] as? Number)?.toInt(),
                    colorIndex = (m["prepReqColor"] as? Number)?.toInt(),
                )
            }
            LobbySeat(
                id = uid,
                name = m["name"] as? String ?: "Player",
                colorIndex = (m["colorIndex"] as? Number)?.toInt() ?: 0,
                avatarId = (m["avatarId"] as? Number)?.toInt() ?: 0,
                isBot = m["isBot"] as? Boolean ?: false,
                ready = m["ready"] as? Boolean ?: true,
                host = uid == hostUid,
            )
        }
        val roster = deduplicateLobbyRoster(rawRoster)

        val boardStateMap = data["boardState"] as? Map<String, Any?>
        val parsedGameState = if (
            gameId == GameCatalog.CHINATOWN_ID &&
            status != "LOBBY" &&
            boardStateMap != null &&
            boardStateMap.isNotEmpty()
        ) {
            decodeGameStateFromMap(roomCode, year, phase, revision, boardStateMap)
        } else null

        val winnerUids = (data["winnerUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val finishedPlayerCount = (data["finishedPlayerCount"] as? Number)?.toInt()

        return OnlineRoomSummary(
            id = doc.id,
            gameId = gameId,
            roomCode = roomCode,
            hostUid = hostUid,
            memberUids = memberUids,
            activeMemberUids = activeMemberUids,
            emptySince = emptySince,
            status = status,
            year = year,
            phase = phase,
            revision = revision,
            roster = roster,
            gameState = parsedGameState,
            rawBoardState = boardStateMap ?: emptyMap(),
            prepRequests = prepRequests,
            winnerUids = winnerUids,
            finishedPlayerCount = finishedPlayerCount,
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp,
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parsePrivateSeatSnapshot(
        doc: DocumentSnapshot,
        fallbackRoomCode: String,
        fallbackSeatUid: String,
    ): PrivateSeatSnapshot? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val payload = data["payload"] as? Map<String, Any?> ?: return null
        return PrivateSeatSnapshot(
            roomId = data["roomId"] as? String ?: fallbackRoomCode,
            seatUid = data["seatUid"] as? String ?: fallbackSeatUid,
            gameId = data["gameId"] as? String ?: "",
            revision = (data["revision"] as? Number)?.toInt() ?: 0,
            payload = payload,
            updatedAt = data["updatedAt"] as? Timestamp,
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseActionSnapshot(doc: DocumentSnapshot): OnlineActionEnvelope? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val senderUid = data["senderUid"] as? String ?: return null
        val actionType = data["actionType"] as? String ?: return null
        val processed = data["processed"] as? Boolean ?: false
        val payload = data["payload"] as? Map<String, Any?> ?: emptyMap()

        val keptLots = (payload["keptLotIds"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
        val targetLotId = (payload["targetLotId"] as? Number)?.toInt()
        val shopType = payload["shopType"] as? String
        val tradeOfferId = payload["tradeOfferId"] as? String
        val acceptTrade = payload["acceptTrade"] as? Boolean ?: false
        val doneFlag = payload["doneFlag"] as? Boolean ?: true
        val undoAll = payload["undoAll"] as? Boolean ?: false
        val offerMap = payload["tradeOffer"] as? Map<String, Any?>
        val offer = offerMap?.let { decodeTradeOffer(it) }

        return OnlineActionEnvelope(
            actionId = doc.id,
            senderUid = senderUid,
            processed = processed,
            action = PlayerAction(
                actionId = doc.id,
                senderId = senderUid,
                actionType = actionType,
                keptLotIds = keptLots,
                targetLotId = targetLotId,
                shopType = shopType,
                tradeOffer = offer,
                tradeOfferId = tradeOfferId,
                acceptTrade = acceptTrade,
                doneFlag = doneFlag,
                undoAll = undoAll,
            ),
            rawPayload = payload,
        )
    }

    private fun encodeActionPayloadToMap(action: PlayerAction): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "keptLotIds" to action.keptLotIds,
            "targetLotId" to action.targetLotId,
            "shopType" to action.shopType,
            "tradeOfferId" to action.tradeOfferId,
            "acceptTrade" to action.acceptTrade,
            "doneFlag" to action.doneFlag,
            "undoAll" to action.undoAll,
            "tradeOffer" to action.tradeOffer?.let { encodeTradeOffer(it) },
        )
        return raw.filterValues { it != null }.mapValues { it.value!! }
    }

    private fun encodePublicGameStateToMap(state: GameState): Map<String, Any> =
        encodeChinatownStateMap(state, viewerUid = null, redactSecrets = true)

    private fun encodeGameStateToMap(
        state: GameState,
        viewerUid: String? = null,
        redactSecrets: Boolean = false,
    ): Map<String, Any> = encodeChinatownStateMap(state, viewerUid = viewerUid, redactSecrets = redactSecrets)

    @Suppress("UNCHECKED_CAST")
    private fun decodeGameStateFromMap(
        sessionId: String,
        year: Int,
        phase: String,
        revision: Int,
        map: Map<String, Any?>,
    ): GameState {
        val mode = map["mode"] as? String ?: "ONLINE"
        val players = (map["players"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            PlayerState(
                id = id,
                name = m["name"] as? String ?: "Player",
                colorIndex = (m["colorIndex"] as? Number)?.toInt() ?: 0,
                avatarId = (m["avatarId"] as? Number)?.toInt() ?: 0,
                isBot = m["isBot"] as? Boolean ?: false,
                botDifficulty = m["botDifficulty"] as? String,
                botPersona = m["botPersona"] as? String,
                diplomacyTrust = (m["diplomacyTrust"] as? Map<*, *>)?.mapNotNull { (k, v) ->
                    val key = k as? String ?: return@mapNotNull null
                    val score = (v as? Number)?.toInt() ?: return@mapNotNull null
                    key to score
                }?.toMap() ?: emptyMap(),
                disconnectedAtEpochMs = (m["disconnectedAtEpochMs"] as? Number)?.toLong(),
                replacedByBotFromHuman = m["replacedByBotFromHuman"] as? Boolean ?: false,
                cash = (m["cash"] as? Number)?.toInt() ?: 50_000,
                dealtLotIds = (m["dealtLotIds"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList(),
                pendingKeptLotIds = (m["pendingKeptLotIds"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList(),
                lotSelectionDone = m["lotSelectionDone"] as? Boolean ?: false,
                shopsDrawnThisYear = m["shopsDrawnThisYear"] as? Boolean ?: false,
                shopHand = (m["shopHand"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                doneTrading = m["doneTrading"] as? Boolean ?: false,
                doneBuilding = m["doneBuilding"] as? Boolean ?: false,
                lastRoundIncome = (m["lastRoundIncome"] as? Number)?.toInt() ?: 0,
                dealsClosed = (m["dealsClosed"] as? Number)?.toInt() ?: 0,
                cashSpentInTrades = (m["cashSpentInTrades"] as? Number)?.toInt() ?: 0,
            )
        } ?: emptyList()

        val rawLots = map["boardLots"] as? Map<String, Any?> ?: emptyMap()
        val boardLots = (1..85).associate { lotId ->
            val key = lotId.toString()
            val lotMap = rawLots[key] as? Map<String, Any?>
            key to LotState(
                lotId = lotId,
                ownerId = lotMap?.get("ownerId") as? String,
                businessType = lotMap?.get("businessType") as? String,
            )
        }

        val lotDeck = (map["lotDeck"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
        val discardLotDeck = (map["discardLotDeck"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
        val shopBag = (map["shopBag"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val tradeOffers = (map["tradeOffers"] as? List<*>)?.mapNotNull {
            (it as? Map<String, Any?>)?.let { m -> decodeTradeOffer(m) }
        } ?: emptyList()
        val ledger = (map["ledger"] as? List<*>)?.mapIndexedNotNull { idx, entry ->
            val m = entry as? Map<String, Any?> ?: return@mapIndexedNotNull null
            LedgerEvent(
                id = (m["id"] as? String)?.takeIf { it.isNotBlank() } ?: "ledger_${revision}_$idx",
                year = (m["year"] as? Number)?.toInt() ?: year,
                summary = m["summary"] as? String ?: "",
                category = m["category"] as? String ?: "INFO",
            )
        } ?: emptyList()

        val stagedBuilds = (map["stagedBuilds"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            val pid = m["playerId"] as? String ?: return@mapNotNull null
            val lid = (m["lotId"] as? Number)?.toInt() ?: return@mapNotNull null
            val biz = m["businessType"] as? String ?: return@mapNotNull null
            StagedBuildPlacement(playerId = pid, lotId = lid, businessType = biz)
        } ?: emptyList()

        return GameState(
            sessionId = sessionId,
            mode = mode,
            year = year,
            phase = phase,
            revision = revision,
            players = players,
            boardLots = boardLots,
            lotDeck = lotDeck,
            discardLotDeck = discardLotDeck,
            shopBag = shopBag,
            tradeOffers = tradeOffers,
            ledger = ledger,
            activeTurnPlayerIndex = (map["activeTurnPlayerIndex"] as? Number)?.toInt() ?: 0,
            stagedBuilds = stagedBuilds,
        )
    }

    private fun encodeTradeOffer(offer: TradeOffer): Map<String, Any> = mapOf(
        "offerId" to offer.offerId,
        "fromPlayerId" to offer.fromPlayerId,
        "toPlayerId" to offer.toPlayerId,
        "offeredCash" to offer.offeredCash,
        "offeredLots" to offer.offeredLots,
        "offeredShops" to offer.offeredShops,
        "requestedCash" to offer.requestedCash,
        "requestedLots" to offer.requestedLots,
        "requestedShops" to offer.requestedShops,
        "status" to offer.status,
        "createdYear" to offer.createdYear,
        "offerIntent" to offer.offerIntent,
        "counteringOfferId" to offer.counteringOfferId,
    ).filterValues { it != null }.mapValues { it.value!! }

    private fun decodeTradeOffer(m: Map<String, Any?>): TradeOffer? {
        val offerId = m["offerId"] as? String ?: return null
        val fromId = m["fromPlayerId"] as? String ?: return null
        val toId = m["toPlayerId"] as? String ?: return null
        return TradeOffer(
            offerId = offerId,
            fromPlayerId = fromId,
            toPlayerId = toId,
            offeredCash = (m["offeredCash"] as? Number)?.toInt() ?: 0,
            offeredLots = (m["offeredLots"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList(),
            offeredShops = (m["offeredShops"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            requestedCash = (m["requestedCash"] as? Number)?.toInt() ?: 0,
            requestedLots = (m["requestedLots"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList(),
            requestedShops = (m["requestedShops"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            status = m["status"] as? String ?: TradeStatus.PENDING.name,
            createdYear = (m["createdYear"] as? Number)?.toInt() ?: 1,
            offerIntent = m["offerIntent"] as? String,
            counteringOfferId = m["counteringOfferId"] as? String,
        )
    }
}
