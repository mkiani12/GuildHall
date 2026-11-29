package com.example.games.chinatown.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.achievements.AchievementEvaluator
import com.example.core.achievements.LocalAchievementState
import com.example.core.achievements.UnlockedBadgeAward
import com.example.core.audio.BoardSfx
import com.example.core.audio.GuildSoundManager
import com.example.core.i18n.AppLanguage
import com.example.core.multiplayer.firebase.FirestoreOnlineRepository
import com.example.core.multiplayer.firebase.MatchRecord
import com.example.core.multiplayer.firebase.OnlineActionEnvelope
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyConnectionsManager
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.missions.DailyMissionManager
import com.example.core.missions.DailyMissionsState
import com.example.core.missions.MissionEvent
import com.example.core.profile.UserPreferencesStore
import com.example.core.registry.GameCatalog
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.engine.ChinatownSmartBotEngine
import com.example.games.chinatown.model.ActionTypes
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.LobbySeat
import com.example.games.chinatown.model.PlayerAction
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface OnlineUiState<out T> {
    data object Idle : OnlineUiState<Nothing>
    data object Loading : OnlineUiState<Nothing>
    data class Success<T>(val data: T) : OnlineUiState<T>
    data class Error(val message: String) : OnlineUiState<Nothing>
}

data class TradeDraft(
    val partnerId: String = "",
    val offeredCash: Int = 0,
    val offeredLots: Set<Int> = emptySet(),
    val offeredShops: List<String> = emptyList(),
    val requestedCash: Int = 0,
    val requestedLots: Set<Int> = emptySet(),
    val requestedShops: List<String> = emptyList(),
    val counteringOfferId: String? = null,
)

data class SessionUiState(
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val tutorialCompleted: Boolean? = null,
    val soundEnabled: Boolean = true,
    val localDisplayName: String = "Guild Player",
    val localAvatarId: Int = 0,
    val localPlayerId: String = "local_${UUID.randomUUID().toString().take(8)}",
    // Pass-and-play setup
    val passAndPlaySeats: List<LobbySeat> = listOf(
        LobbySeat("p1", "Mei Lin", 0, ready = true, host = true, avatarId = 0),
        LobbySeat("p2", "Raymond", 1, ready = true, avatarId = 7),
        LobbySeat("p3", "David", 2, ready = true, avatarId = 15),
    ),
    // Nearby Local setup
    val nearbyRoster: List<LobbySeat> = emptyList(),
    // Active match
    val gameState: GameState? = null,
    val viewingPlayerId: String? = null,
    val privacyCurtainForPlayerId: String? = null,
    val focusedBlockId: Int? = null,
    val selectedKeepLots: Set<Int> = emptySet(),
    val selectedShopToBuild: String? = null,
    val inspectedLotId: Int? = null,
    val tradeDraft: TradeDraft = TradeDraft(),
    // Online state
    val activeOnlineRoomCode: String? = null,
    val activeOnlineRoom: OnlineRoomSummary? = null,
    val onlineRoomsState: OnlineUiState<List<OnlineRoomSummary>> = OnlineUiState.Idle,
    val matchHistoryState: OnlineUiState<List<MatchRecord>> = OnlineUiState.Idle,
    val isOnlineBusy: Boolean = false,
    val archivedMatchSessionIds: Set<String> = emptySet(),
    // Local Achievement Tracker
    val achievementState: LocalAchievementState = LocalAchievementState(),
    val pendingEndGameAwards: List<UnlockedBadgeAward> = emptyList(),
    val lastMatchEarnedAwards: List<UnlockedBadgeAward> = emptyList(),
    val evaluatedAchievementSessionIds: Set<String> = emptySet(),
    // Daily Missions & Guild Coins
    val dailyMissionsState: DailyMissionsState = DailyMissionsState(),
    // Feedback
    val bannerMessage: String? = null,
)

class GameSessionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferencesStore(application)
    val soundManager = GuildSoundManager(application)
    val nearbyManager = NearbyConnectionsManager(application)
    private var cachedFirestoreRepo: FirestoreOnlineRepository? = null

    private fun getFirestoreRepo(): FirestoreOnlineRepository? {
        cachedFirestoreRepo?.let { return it }
        return runCatching { FirestoreOnlineRepository(getApplication()) }
            .getOrNull()
            ?.also { cachedFirestoreRepo = it }
    }

    private fun currentOnlineUser() = runCatching { Firebase.auth.currentUser }.getOrNull()

    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    val nearbyState: StateFlow<NearbyConnectionUiState> = nearbyManager.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NearbyConnectionUiState())

    private var myRoomsJob: Job? = null
    private var historyJob: Job? = null
    private var activeRoomJob: Job? = null
    private var roomActionsJob: Job? = null

    private val nearbyEndpointToPlayerId = mutableMapOf<String, String>()
    private val nearbyRawSeats = mutableListOf<LobbySeat>()
    private val processedOnlineActionIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            prefs.displayName.collect { savedName ->
                _uiState.update { it.copy(localDisplayName = savedName) }
            }
        }
        viewModelScope.launch {
            prefs.avatarId.collect { savedAvatar ->
                _uiState.update { current ->
                    val updatedSeats = current.passAndPlaySeats.mapIndexed { idx, seat ->
                        if (idx == 0) seat.copy(avatarId = savedAvatar) else seat
                    }
                    current.copy(localAvatarId = savedAvatar, passAndPlaySeats = updatedSeats)
                }
            }
        }
        viewModelScope.launch {
            prefs.appLanguage.collect { lang ->
                _uiState.update { it.copy(appLanguage = lang) }
            }
        }
        viewModelScope.launch {
            prefs.tutorialCompleted.collect { done ->
                _uiState.update { it.copy(tutorialCompleted = done) }
            }
        }
        viewModelScope.launch {
            prefs.soundEnabled.collect { enabled ->
                soundManager.setMuted(!enabled)
                _uiState.update { it.copy(soundEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.achievementState.collect { savedAchievements ->
                _uiState.update { it.copy(achievementState = savedAchievements) }
            }
        }
        viewModelScope.launch {
            prefs.dailyMissionsState.collect { savedMissions ->
                val ensured = DailyMissionManager.ensureDailyMissions(savedMissions)
                _uiState.update { it.copy(dailyMissionsState = ensured) }
                if (ensured != savedMissions) {
                    prefs.saveDailyMissionsState(ensured)
                }
            }
        }
        observeNearbyPackets()
        observeNearbyDisconnects()
        observeAndDriveBots()
        observeGameOverForAchievements()
        observeGameplayTransitionsForMissions()
    }

    private fun observeGameOverForAchievements() {
        viewModelScope.launch {
            uiState
                .map { state ->
                    val g = state.gameState
                    if (g != null && g.phaseEnum() == GamePhase.GAME_OVER) g.sessionId else null
                }
                .distinctUntilChanged()
                .collect { finishedSessionId ->
                    if (finishedSessionId == null) return@collect
                    val snapshot = _uiState.value
                    val game = snapshot.gameState ?: return@collect
                    if (game.sessionId != finishedSessionId) return@collect
                    if (finishedSessionId in snapshot.evaluatedAchievementSessionIds) return@collect

                    val targetIds = when (game.modeEnum()) {
                        GameMode.PASS_AND_PLAY -> game.players.filter { !it.isBot }.map { it.id }.toSet()
                        GameMode.NEARBY_LOCAL -> setOfNotNull(snapshot.viewingPlayerId ?: snapshot.localPlayerId)
                        GameMode.ONLINE -> setOfNotNull(currentOnlineUser()?.uid ?: snapshot.viewingPlayerId)
                    }

                    val result = AchievementEvaluator.evaluateMatchEnd(
                        gameState = game,
                        targetPlayerIds = targetIds,
                        existingState = snapshot.achievementState,
                    )

                    // Prioritize newly unlocked badges first, followed by any repeat milestones earned
                    val popupQueue = result.newlyUnlocked +
                        result.matchMilestones.filter { !it.isFirstTimeUnlock }

                    _uiState.update {
                        it.copy(
                            achievementState = result.updatedState,
                            pendingEndGameAwards = popupQueue,
                            lastMatchEarnedAwards = popupQueue,
                            evaluatedAchievementSessionIds = it.evaluatedAchievementSessionIds + finishedSessionId,
                        )
                    }
                    prefs.saveAchievementState(result.updatedState)
                    if (popupQueue.isNotEmpty()) {
                        soundManager.play(BoardSfx.MILESTONE_FANFARE)
                    }

                    // Update Daily Missions for MatchFinished (Win, Play Match, Monopolies)
                    val topCash = game.players.maxOfOrNull { it.cash } ?: 0
                    val humanTargets = game.players.filter { it.id in targetIds && !it.isBot }
                    val didWin = humanTargets.any { it.cash == topCash }
                    val chains = ChinatownEngine.computeAllBusinessChains(game.boardLots)
                    val completedMonopolies = humanTargets.sumOf { p ->
                        chains.count { it.ownerId == p.id && it.complete }
                    }
                    recordMissionEvent(
                        MissionEvent.MatchFinished(
                            gameId = GameCatalog.CHINATOWN_ID,
                            won = didWin,
                            completedMonopolies = completedMonopolies,
                        )
                    )
                }
        }
    }

    /**
     * Tracks live mid-match gameplay transitions (deeds claimed, shops built, trades closed,
     * annual income rounds collected) across Pass-and-Play, Nearby Local, and Online modes.
     */
    private fun observeGameplayTransitionsForMissions() {
        viewModelScope.launch {
            var previous: GameState? = null
            uiState
                .map { it.gameState }
                .distinctUntilChanged { a, b -> a?.sessionId == b?.sessionId && a?.revision == b?.revision }
                .collect { current ->
                    val prev = previous
                    previous = current
                    if (prev == null || current == null) return@collect
                    if (prev.sessionId != current.sessionId || current.revision <= prev.revision) return@collect

                    val snap = _uiState.value
                    val targetIds = when (current.modeEnum()) {
                        GameMode.PASS_AND_PLAY -> current.players.filter { !it.isBot }.map { it.id }.toSet()
                        GameMode.NEARBY_LOCAL -> setOfNotNull(snap.viewingPlayerId ?: snap.localPlayerId)
                        GameMode.ONLINE -> setOfNotNull(currentOnlineUser()?.uid ?: snap.viewingPlayerId)
                    }
                    val targetHumans = current.players.filter { it.id in targetIds && !it.isBot }

                    // 1. Building deeds claimed
                    var lotsClaimedDelta = 0
                    for (p in targetHumans) {
                        val oldP = prev.playerById(p.id) ?: continue
                        if (!oldP.lotSelectionDone && p.lotSelectionDone) {
                            val oldOwned = prev.boardLots.values.count { it.ownerId == p.id }
                            val newOwned = current.boardLots.values.count { it.ownerId == p.id }
                            lotsClaimedDelta += (newOwned - oldOwned).coerceAtLeast(1)
                        }
                    }
                    if (lotsClaimedDelta > 0) {
                        recordMissionEvent(MissionEvent.LotsClaimed(count = lotsClaimedDelta))
                    }

                    // 2. Shop tiles constructed on owned plots
                    val prevShops = prev.boardLots.values.count { it.ownerId in targetIds && it.businessType != null }
                    val newShops = current.boardLots.values.count { it.ownerId in targetIds && it.businessType != null }
                    if (newShops > prevShops) {
                        recordMissionEvent(MissionEvent.ShopPlaced(count = newShops - prevShops))
                    }

                    // 3. Trade offers accepted involving target human players
                    val newlyAcceptedOffers = current.tradeOffers.filter { offer ->
                        offer.status == TradeStatus.ACCEPTED.name &&
                            prev.tradeOffers.none { it.offerId == offer.offerId && it.status == TradeStatus.ACCEPTED.name } &&
                            (offer.fromPlayerId in targetIds || offer.toPlayerId in targetIds)
                    }
                    for (offer in newlyAcceptedOffers) {
                        val spent = (if (offer.fromPlayerId in targetIds) offer.offeredCash else 0) +
                            (if (offer.toPlayerId in targetIds) offer.requestedCash else 0)
                        recordMissionEvent(MissionEvent.TradeClosed(cashSpent = spent))
                    }

                    // 4. Annual income ledger collected
                    if (prev.phaseEnum() != GamePhase.INCOME && current.phaseEnum() == GamePhase.INCOME) {
                        recordMissionEvent(MissionEvent.IncomeCollected())
                    }
                }
        }
    }

    private fun recordMissionEvent(event: MissionEvent) {
        val currentState = _uiState.value.dailyMissionsState
        val update = DailyMissionManager.applyEvent(currentState, event)
        if (update.updatedState != currentState) {
            _uiState.update { it.copy(dailyMissionsState = update.updatedState) }
            viewModelScope.launch {
                prefs.saveDailyMissionsState(update.updatedState)
            }
            if (update.newlyCompletedTemplates.isNotEmpty()) {
                val first = update.newlyCompletedTemplates.first()
                soundManager.play(BoardSfx.MILESTONE_FANFARE)
                postBanner("Daily Mission Ready: ${first.titleEn} (+${first.coinReward} Coins)")
            }
        }
    }

    fun refreshDailyMissionsIfNewDay() {
        val current = _uiState.value.dailyMissionsState
        val ensured = DailyMissionManager.ensureDailyMissions(current)
        if (ensured != current) {
            _uiState.update { it.copy(dailyMissionsState = ensured) }
            viewModelScope.launch { prefs.saveDailyMissionsState(ensured) }
        }
    }

    fun claimDailyMission(templateId: String) {
        val current = _uiState.value.dailyMissionsState
        val result = DailyMissionManager.claimMission(current, templateId) ?: return
        val (nextState, _) = result
        soundManager.play(BoardSfx.TRADE_ACCEPTED)
        _uiState.update { it.copy(dailyMissionsState = nextState) }
        viewModelScope.launch { prefs.saveDailyMissionsState(nextState) }
    }

    fun claimDailyChestBonus() {
        val current = _uiState.value.dailyMissionsState
        val result = DailyMissionManager.claimDailyChestBonus(current) ?: return
        val (nextState, _) = result
        soundManager.play(BoardSfx.MILESTONE_FANFARE)
        _uiState.update { it.copy(dailyMissionsState = nextState) }
        viewModelScope.launch { prefs.saveDailyMissionsState(nextState) }
    }

    fun rerollDailyMissions() {
        val current = _uiState.value.dailyMissionsState
        if (!current.canRerollToday) return
        val nextState = DailyMissionManager.rerollUnclaimedMissions(current)
        soundManager.play(BoardSfx.DRAW_TILES)
        _uiState.update { it.copy(dailyMissionsState = nextState) }
        viewModelScope.launch { prefs.saveDailyMissionsState(nextState) }
    }

    fun dismissEndGameAwards() {
        _uiState.update { it.copy(pendingEndGameAwards = emptyList()) }
    }

    fun replayEndGameAwards() {
        _uiState.update { it.copy(pendingEndGameAwards = it.lastMatchEarnedAwards) }
    }

    fun setAppLanguage(language: AppLanguage) {
        _uiState.update { it.copy(appLanguage = language) }
        viewModelScope.launch { prefs.saveLanguage(language) }
    }

    fun toggleSoundEnabled() {
        val next = !_uiState.value.soundEnabled
        soundManager.setMuted(!next)
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) {
            soundManager.play(BoardSfx.BUTTON_CLICK)
        }
        viewModelScope.launch { prefs.saveSoundEnabled(next) }
    }

    fun markTutorialCompleted() {
        _uiState.update { it.copy(tutorialCompleted = true) }
        viewModelScope.launch { prefs.setTutorialCompleted(true) }
        recordMissionEvent(MissionEvent.TutorialCompleted())
    }

    fun focusBlock(blockId: Int?) {
        _uiState.update { it.copy(focusedBlockId = blockId) }
    }

    fun updateDisplayName(name: String) {
        val trimmed = name.take(24)
        _uiState.update { it.copy(localDisplayName = trimmed) }
        viewModelScope.launch { prefs.saveDisplayName(trimmed) }
    }

    fun updateProfile(name: String, avatarId: Int) {
        val trimmed = name.trim().ifBlank { "Guild Player" }.take(24)
        val safeAvatar = avatarId.coerceIn(0, 29)
        _uiState.update { current ->
            val updatedSeats = current.passAndPlaySeats.mapIndexed { idx, seat ->
                if (idx == 0) seat.copy(name = trimmed, avatarId = safeAvatar) else seat
            }
            current.copy(
                localDisplayName = trimmed,
                localAvatarId = safeAvatar,
                passAndPlaySeats = updatedSeats,
            )
        }
        viewModelScope.launch {
            prefs.saveDisplayName(trimmed)
            prefs.saveAvatarId(safeAvatar)
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    private fun postBanner(msg: String) {
        _uiState.update { it.copy(bannerMessage = msg) }
    }

    // ==================== PASS-AND-PLAY ====================

    fun updatePassAndPlaySeatName(seatId: String, name: String) {
        _uiState.update { state ->
            state.copy(
                passAndPlaySeats = state.passAndPlaySeats.map {
                    if (it.id == seatId) it.copy(name = name.take(20)) else it
                }
            )
        }
    }

    fun cyclePassAndPlaySeatColor(seatId: String) {
        _uiState.update { state ->
            state.copy(
                passAndPlaySeats = state.passAndPlaySeats.map {
                    if (it.id == seatId) it.copy(colorIndex = (it.colorIndex + 1) % 5) else it
                }
            )
        }
    }

    fun updatePassAndPlaySeatAvatar(seatId: String, avatarId: Int) {
        val safeAvatar = avatarId.coerceIn(0, 29)
        _uiState.update { state ->
            state.copy(
                passAndPlaySeats = state.passAndPlaySeats.map {
                    if (it.id == seatId) it.copy(avatarId = safeAvatar) else it
                }
            )
        }
    }

    fun togglePassAndPlaySeatBot(seatId: String) {
        _uiState.update { state ->
            val target = state.passAndPlaySeats.firstOrNull { it.id == seatId } ?: return@update state
            // Always keep at least 1 human player at the table
            val humanCount = state.passAndPlaySeats.count { !it.isBot }
            if (!target.isBot && humanCount <= 1) return@update state
            state.copy(
                passAndPlaySeats = state.passAndPlaySeats.map {
                    if (it.id == seatId) it.copy(isBot = !it.isBot) else it
                }
            )
        }
    }

    fun addPassAndPlaySeat() {
        _uiState.update { state ->
            if (state.passAndPlaySeats.size >= 5) return@update state
            val nextNum = state.passAndPlaySeats.size + 1
            val used = state.passAndPlaySeats.map { it.colorIndex }.toSet()
            val nextColor = (0..4).firstOrNull { it !in used } ?: (nextNum % 5)
            val usedAvatars = state.passAndPlaySeats.map { it.avatarId }.toSet()
            val nextAvatar = (0..29).firstOrNull { it !in usedAvatars } ?: ((nextNum * 6) % 30)
            val defaultNames = listOf("Mei Lin", "Raymond", "David", "Grace", "Victor")
            state.copy(
                passAndPlaySeats = state.passAndPlaySeats + LobbySeat(
                    id = "p$nextNum",
                    name = defaultNames.getOrElse(nextNum - 1) { "Player $nextNum" },
                    colorIndex = nextColor,
                    avatarId = nextAvatar,
                )
            )
        }
    }

    fun removePassAndPlaySeat(seatId: String) {
        _uiState.update { state ->
            if (state.passAndPlaySeats.size <= 3) return@update state
            state.copy(passAndPlaySeats = state.passAndPlaySeats.filterNot { it.id == seatId })
        }
    }

    fun startPassAndPlayMatch() {
        val seats = _uiState.value.passAndPlaySeats.mapIndexed { index, seat ->
            seat.copy(name = seat.name.trim().ifBlank { "Player ${index + 1}" })
        }
        val state = ChinatownEngine.createNewGame(
            sessionId = "local_${UUID.randomUUID().toString().take(8)}",
            mode = GameMode.PASS_AND_PLAY,
            seats = seats,
        )
        val humanPlayers = state.players.filter { !it.isBot }
        val firstId = (humanPlayers.firstOrNull() ?: state.players.first()).id
        val showCurtain = humanPlayers.size > 1
        _uiState.update {
            it.copy(
                gameState = state,
                viewingPlayerId = firstId,
                privacyCurtainForPlayerId = if (showCurtain) firstId else null,
                focusedBlockId = null,
                selectedKeepLots = emptySet(),
                selectedShopToBuild = null,
                inspectedLotId = null,
                tradeDraft = TradeDraft(),
                pendingEndGameAwards = emptyList(),
                lastMatchEarnedAwards = emptyList(),
                bannerMessage = null,
            )
        }
    }

    fun revealPrivacyCurtain() {
        _uiState.update { it.copy(privacyCurtainForPlayerId = null) }
    }

    fun switchPassAndPlayViewingPlayer(playerId: String, showCurtain: Boolean = true) {
        val current = _uiState.value.gameState ?: return
        if (current.modeEnum() != GameMode.PASS_AND_PLAY) return
        if (current.playerById(playerId) == null) return
        _uiState.update {
            it.copy(
                viewingPlayerId = playerId,
                privacyCurtainForPlayerId = if (showCurtain) playerId else null,
                focusedBlockId = null,
                selectedKeepLots = emptySet(),
                selectedShopToBuild = null,
                tradeDraft = TradeDraft(),
            )
        }
    }

    // ==================== LOCAL NEARBY (WI-FI / BLUETOOTH) ====================

    fun startNearbyHost() {
        val name = _uiState.value.localDisplayName.ifBlank { "Host" }
        val localId = _uiState.value.localPlayerId
        val avatarId = _uiState.value.localAvatarId
        nearbyEndpointToPlayerId.clear()
        val hostSeat = LobbySeat(
            id = localId,
            name = name,
            colorIndex = 0,
            ready = true,
            host = true,
            avatarId = avatarId,
        )
        nearbyRawSeats.clear()
        nearbyRawSeats.add(hostSeat)
        _uiState.update { it.copy(nearbyRoster = listOf(hostSeat), gameState = null) }
        nearbyManager.startHosting(name, localId, avatarId, gameId = GameCatalog.CHINATOWN_ID)
    }

    fun startNearbyScan() {
        val name = _uiState.value.localDisplayName.ifBlank { "Player" }
        val localId = _uiState.value.localPlayerId
        val avatarId = _uiState.value.localAvatarId
        _uiState.update { it.copy(nearbyRoster = emptyList(), gameState = null) }
        nearbyManager.startScanning(name, localId, avatarId, gameId = GameCatalog.CHINATOWN_ID)
    }

    fun connectToNearbyTable(endpointId: String, tableName: String) {
        nearbyManager.connectToTable(endpointId, tableName)
    }

    fun stopNearbySession() {
        nearbyManager.stopAll()
        nearbyEndpointToPlayerId.clear()
        nearbyRawSeats.clear()
        _uiState.update { it.copy(nearbyRoster = emptyList()) }
    }

    fun startNearbyMatchAsHost() {
        if (nearbyManager.state.value.role != NearbyRole.HOST) return
        val roster = if (nearbyRawSeats.isNotEmpty()) nearbyRawSeats.toList() else _uiState.value.nearbyRoster
        if (roster.size !in 3..5) {
            postBanner("Need 3 to 5 connected players at the table to start.")
            return
        }
        val state = ChinatownEngine.createNewGame(
            sessionId = "nearby_${UUID.randomUUID().toString().take(8)}",
            mode = GameMode.NEARBY_LOCAL,
            seats = roster,
        )
        _uiState.update {
            it.copy(
                gameState = state,
                viewingPlayerId = it.localPlayerId,
                privacyCurtainForPlayerId = null,
                selectedKeepLots = emptySet(),
                selectedShopToBuild = null,
                tradeDraft = TradeDraft(),
            )
        }
        nearbyManager.broadcastGameState(state)
    }

    private fun observeNearbyPackets() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                when (packet.type) {
                    "HELLO" -> {
                        if (nearbyManager.state.value.role == NearbyRole.HOST) {
                            val pid = packet.senderPlayerId ?: endpointId
                            val pname = packet.senderName?.ifBlank { "Guest" } ?: "Guest"
                            nearbyEndpointToPlayerId[endpointId] = pid
                            val existingIndex = nearbyRawSeats.indexOfFirst { it.id == pid }
                            if (existingIndex >= 0) {
                                val existing = nearbyRawSeats[existingIndex]
                                nearbyRawSeats[existingIndex] = existing.copy(
                                    name = pname,
                                    avatarId = packet.senderAvatarId ?: existing.avatarId,
                                )
                            } else if (nearbyRawSeats.size < 5) {
                                val usedColors = nearbyRawSeats.map { it.colorIndex }.toSet()
                                val nextColor = (0..4).firstOrNull { it !in usedColors } ?: (nearbyRawSeats.size % 5)
                                val guestAvatar = packet.senderAvatarId ?: ((nearbyRawSeats.size * 5) % 30)
                                nearbyRawSeats.add(
                                    LobbySeat(
                                        id = pid,
                                        name = pname,
                                        colorIndex = nextColor,
                                        ready = true,
                                        host = false,
                                        avatarId = guestAvatar,
                                    )
                                )
                            }
                            val dedupRoster = ChinatownEngine.deduplicateSeatNames(nearbyRawSeats)
                            _uiState.update { it.copy(nearbyRoster = dedupRoster) }
                            nearbyManager.broadcastRoster(dedupRoster)
                            // If match already running (reconnecting guest), restore human control & re-sync state
                            _uiState.value.gameState?.let { active ->
                                val restored = ChinatownEngine.restoreHumanPlayer(active, pid)
                                if (restored.revision != active.revision) {
                                    _uiState.update { it.copy(gameState = restored) }
                                    nearbyManager.broadcastGameState(restored)
                                } else {
                                    nearbyManager.broadcastGameState(active)
                                }
                            }
                        }
                    }
                    "ROSTER_SYNC" -> {
                        packet.roster?.let { roster ->
                            _uiState.update { it.copy(nearbyRoster = roster) }
                        }
                    }
                    "STATE_SYNC" -> {
                        packet.gameState?.let { incomingState ->
                            _uiState.update { current ->
                                if (current.gameState == null || incomingState.revision >= current.gameState.revision) {
                                    current.copy(
                                        gameState = incomingState,
                                        viewingPlayerId = current.localPlayerId,
                                        privacyCurtainForPlayerId = null,
                                    )
                                } else current
                            }
                        }
                    }
                    "PLAYER_ACTION" -> {
                        if (nearbyManager.state.value.role == NearbyRole.HOST) {
                            val action = packet.action ?: return@collect
                            val current = _uiState.value.gameState ?: return@collect
                            ChinatownEngine.applyAction(current, action)
                                .onSuccess { updated ->
                                    _uiState.update { it.copy(gameState = updated) }
                                    nearbyManager.broadcastGameState(updated)
                                }
                                .onFailure { err ->
                                    postBanner(err.message ?: "Invalid player move ignored.")
                                }
                        }
                    }
                }
            }
        }
    }

    private fun observeNearbyDisconnects() {
        viewModelScope.launch {
            nearbyManager.disconnectedEndpoints.collect { endpointId ->
                if (nearbyManager.state.value.role != NearbyRole.HOST) return@collect
                val pid = nearbyEndpointToPlayerId.remove(endpointId) ?: return@collect
                val active = _uiState.value.gameState
                if (active != null && active.phaseEnum() != GamePhase.GAME_OVER) {
                    val replaced = ChinatownEngine.replacePlayerWithBot(active, pid)
                    if (replaced.revision != active.revision) {
                        val pName = active.playerById(pid)?.name ?: "Player"
                        _uiState.update { it.copy(gameState = replaced) }
                        nearbyManager.broadcastGameState(replaced)
                        postBanner("$pName left — Smart Bot took over!")
                    }
                } else {
                    // Still in lobby: remove disconnected guest from waiting roster
                    nearbyRawSeats.removeAll { it.id == pid }
                    val dedupRoster = ChinatownEngine.deduplicateSeatNames(nearbyRawSeats)
                    _uiState.update { it.copy(nearbyRoster = dedupRoster) }
                    nearbyManager.broadcastRoster(dedupRoster)
                }
            }
        }
    }

    /**
     * Replaces a player who leaves mid-match with an active-trading Smart Bot.
     * Callable in Pass-and-Play (for any seat when >=2 humans remain) or by Host in Nearby/Online.
     */
    fun replacePlayerWithBot(playerId: String) {
        val current = _uiState.value.gameState ?: return
        if (current.phaseEnum() == GamePhase.GAME_OVER) return
        val target = current.playerById(playerId) ?: return
        if (target.isBot) return

        val updated = ChinatownEngine.replacePlayerWithBot(current, playerId)
        if (updated.revision == current.revision) return

        when (current.modeEnum()) {
            GameMode.PASS_AND_PLAY -> {
                val humansLeft = updated.players.filter { !it.isBot }
                val nextViewing = if (_uiState.value.viewingPlayerId == playerId) {
                    resolveNextPassAndPlayPlayer(current, updated, null)
                } else {
                    _uiState.value.viewingPlayerId ?: humansLeft.firstOrNull()?.id ?: updated.players.first().id
                }
                _uiState.update {
                    it.copy(
                        gameState = updated,
                        viewingPlayerId = nextViewing,
                        privacyCurtainForPlayerId = if (humansLeft.size > 1 && nextViewing != it.viewingPlayerId) nextViewing else null,
                        bannerMessage = "${target.name} handed off to Smart Bot.",
                    )
                }
            }
            GameMode.NEARBY_LOCAL -> {
                if (nearbyManager.state.value.role == NearbyRole.HOST) {
                    _uiState.update {
                        it.copy(
                            gameState = updated,
                            bannerMessage = "${target.name} replaced by Smart Bot.",
                        )
                    }
                    nearbyManager.broadcastGameState(updated)
                }
            }
            GameMode.ONLINE -> {
                val repo = getFirestoreRepo() ?: return
                val room = _uiState.value.activeOnlineRoom ?: return
                val uid = currentOnlineUser()?.uid ?: return
                if (room.hostUid == uid) {
                    _uiState.update {
                        it.copy(
                            gameState = updated,
                            bannerMessage = "${target.name} replaced by Smart Bot.",
                        )
                    }
                    viewModelScope.launch {
                        repo.publishHostGameState(room.roomCode, updated)
                    }
                }
            }
        }
    }

    /**
     * Authoritative Smart Bot loop: watches gameState revisions and executes natural-paced
     * decisions (lot selection, shop draw, active trading, building) for any seat with isBot = true.
     */
    private fun observeAndDriveBots() {
        viewModelScope.launch {
            _uiState
                .map { state ->
                    val gs = state.gameState
                    Triple(gs?.sessionId, gs?.revision, gs?.phase)
                }
                .distinctUntilChanged()
                .collect {
                    val snapshot = _uiState.value.gameState ?: return@collect
                    if (snapshot.phaseEnum() == GamePhase.GAME_OVER) return@collect
                    if (snapshot.players.none { it.isBot }) return@collect

                    val isAuthoritative = when (snapshot.modeEnum()) {
                        GameMode.PASS_AND_PLAY -> true
                        GameMode.NEARBY_LOCAL -> nearbyManager.state.value.role == NearbyRole.HOST
                        GameMode.ONLINE -> {
                            val uid = currentOnlineUser()?.uid
                            val room = _uiState.value.activeOnlineRoom
                            uid != null && room != null && room.hostUid == uid
                        }
                    }
                    if (!isAuthoritative) return@collect

                    // Small human-readable cadence so players see bots acting naturally
                    delay(650L)

                    val latest = _uiState.value.gameState ?: return@collect
                    if (latest.sessionId != snapshot.sessionId || latest.revision != snapshot.revision) {
                        return@collect
                    }
                    if (latest.phaseEnum() == GamePhase.GAME_OVER) return@collect

                    // Pick the first bot that has an actionable move right now
                    var chosenAction: PlayerAction? = null
                    for (bot in latest.players.filter { it.isBot }) {
                        val action = ChinatownSmartBotEngine.nextActionForBot(latest, bot.id)
                        if (action != null) {
                            chosenAction = action
                            break
                        }
                    }
                    val actionToApply = chosenAction ?: return@collect

                    ChinatownEngine.applyAction(latest, actionToApply).onSuccess { updated ->
                        val viewerId = _uiState.value.viewingPlayerId
                        if (actionToApply.actionType == ActionTypes.PROPOSE_TRADE &&
                            actionToApply.tradeOffer?.toPlayerId == viewerId
                        ) {
                            soundManager.play(BoardSfx.TRADE_PROPOSE)
                        } else if (actionToApply.actionType == ActionTypes.RESPOND_TRADE && actionToApply.acceptTrade) {
                            soundManager.play(BoardSfx.TRADE_ACCEPTED)
                        }

                        when (updated.modeEnum()) {
                            GameMode.PASS_AND_PLAY -> {
                                val nextViewing = resolveNextPassAndPlayPlayer(latest, updated, _uiState.value.viewingPlayerId)
                                val humanCount = updated.players.count { !it.isBot }
                                val needCurtain = humanCount > 1 &&
                                    nextViewing != _uiState.value.viewingPlayerId &&
                                    updated.phaseEnum() !in setOf(GamePhase.INCOME, GamePhase.GAME_OVER)
                                _uiState.update {
                                    it.copy(
                                        gameState = updated,
                                        viewingPlayerId = nextViewing,
                                        privacyCurtainForPlayerId = if (needCurtain) nextViewing else it.privacyCurtainForPlayerId,
                                    )
                                }
                            }
                            GameMode.NEARBY_LOCAL -> {
                                _uiState.update { it.copy(gameState = updated) }
                                nearbyManager.broadcastGameState(updated)
                            }
                            GameMode.ONLINE -> {
                                _uiState.update { it.copy(gameState = updated) }
                                val roomCode = _uiState.value.activeOnlineRoom?.roomCode
                                if (roomCode != null) {
                                    getFirestoreRepo()?.publishHostGameState(roomCode, updated)
                                }
                            }
                        }
                    }
                }
        }
    }

    // ==================== LIVE ONLINE (FIREBASE FIRESTORE) ====================

    fun startOnlineObserversForSignedInUser(uid: String) {
        if (uid.isBlank()) return
        stopOnlineObservers()
        val repo = getFirestoreRepo()
        if (repo == null) {
            _uiState.update {
                it.copy(
                    onlineRoomsState = OnlineUiState.Error(
                        "Online multiplayer is unavailable in this build (Firebase config not bundled)."
                    ),
                    matchHistoryState = OnlineUiState.Error(
                        "Match history requires Firebase configuration."
                    ),
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                onlineRoomsState = OnlineUiState.Loading,
                matchHistoryState = OnlineUiState.Loading,
            )
        }
        myRoomsJob = viewModelScope.launch {
            repo.observeMyRooms()
                .map<List<OnlineRoomSummary>, OnlineUiState<List<OnlineRoomSummary>>> { OnlineUiState.Success(it) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(OnlineUiState.Error((fsErr ?: error).message ?: "Failed to load online rooms."))
                }
                .collect { state ->
                    _uiState.update { it.copy(onlineRoomsState = state) }
                }
        }
        historyJob = viewModelScope.launch {
            repo.observeMatchHistory()
                .map<List<MatchRecord>, OnlineUiState<List<MatchRecord>>> { OnlineUiState.Success(it) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(OnlineUiState.Error((fsErr ?: error).message ?: "Failed to load match history."))
                }
                .collect { state ->
                    _uiState.update { it.copy(matchHistoryState = state) }
                }
        }
    }

    fun stopOnlineObservers() {
        myRoomsJob?.cancel()
        historyJob?.cancel()
        activeRoomJob?.cancel()
        roomActionsJob?.cancel()
        myRoomsJob = null
        historyJob = null
        activeRoomJob = null
        roomActionsJob = null
        processedOnlineActionIds.clear()
        _uiState.update {
            it.copy(
                activeOnlineRoomCode = null,
                activeOnlineRoom = null,
                onlineRoomsState = OnlineUiState.Idle,
                matchHistoryState = OnlineUiState.Idle,
            )
        }
    }

    fun createOnlineRoom(
        gameId: String = GameCatalog.CHINATOWN_ID,
        onCreated: (String) -> Unit = {},
    ) {
        val repo = getFirestoreRepo()
        if (repo == null) {
            postBanner("Online multiplayer requires Firebase configuration in this build.")
            return
        }
        val currentUser = currentOnlineUser()
        if (currentUser == null) {
            postBanner("Sign in with Google first to create an online room.")
            return
        }
        val playerName = _uiState.value.localDisplayName.ifBlank { currentUser.displayName ?: "Host" }
        val avatarId = _uiState.value.localAvatarId
        viewModelScope.launch {
            _uiState.update { it.copy(isOnlineBusy = true) }
            repo.createRoom(playerName, avatarId = avatarId, gameId = gameId)
                .onSuccess { code ->
                    _uiState.update { it.copy(isOnlineBusy = false) }
                    openOnlineRoom(code)
                    onCreated(code)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isOnlineBusy = false) }
                    postBanner(err.message ?: "Could not create online room.")
                }
        }
    }

    fun joinOnlineRoom(roomCode: String, onJoined: (String) -> Unit = {}) {
        val repo = getFirestoreRepo()
        if (repo == null) {
            postBanner("Online multiplayer requires Firebase configuration in this build.")
            return
        }
        val currentUser = currentOnlineUser()
        if (currentUser == null) {
            postBanner("Sign in with Google first to join a room.")
            return
        }
        val playerName = _uiState.value.localDisplayName.ifBlank { currentUser.displayName ?: "Player" }
        val avatarId = _uiState.value.localAvatarId
        viewModelScope.launch {
            _uiState.update { it.copy(isOnlineBusy = true) }
            repo.joinRoom(roomCode, playerName, avatarId = avatarId)
                .onSuccess { code ->
                    _uiState.update { it.copy(isOnlineBusy = false) }
                    openOnlineRoom(code)
                    onJoined(code)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isOnlineBusy = false) }
                    postBanner(err.message ?: "Could not join room.")
                }
        }
    }

    fun openOnlineRoom(roomCode: String) {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        activeRoomJob?.cancel()
        roomActionsJob?.cancel()
        processedOnlineActionIds.clear()
        _uiState.update { it.copy(activeOnlineRoomCode = roomCode) }

        activeRoomJob = viewModelScope.launch {
            repo.observeRoom(roomCode)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    postBanner((fsErr ?: error).message ?: "Lost connection to online room.")
                }
                .collect { room ->
                    if (room == null) {
                        _uiState.update { it.copy(activeOnlineRoom = null, activeOnlineRoomCode = null) }
                        return@collect
                    }
                    _uiState.update { current ->
                        val nextGame = room.gameState
                        current.copy(
                            activeOnlineRoom = room,
                            gameState = if (room.status != "LOBBY" && nextGame != null) nextGame else current.gameState,
                            viewingPlayerId = if (room.status != "LOBBY") uid else current.viewingPlayerId,
                            privacyCurtainForPlayerId = null,
                        )
                    }
                    if (room.hostUid == uid && room.status == "IN_PROGRESS" && roomActionsJob == null) {
                        startHostOnlineActionProcessor(roomCode)
                    }
                    if (room.status == "FINISHED" && room.gameState != null) {
                        maybeArchiveOnlineMatch(room.gameState, uid)
                    }
                }
        }
    }

    private fun startHostOnlineActionProcessor(roomCode: String) {
        val repo = getFirestoreRepo() ?: return
        roomActionsJob?.cancel()
        roomActionsJob = viewModelScope.launch {
            repo.observeRoomActions(roomCode)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    postBanner((fsErr ?: error).message ?: "Error syncing player moves.")
                }
                .collect { envelopes ->
                    processPendingOnlineActions(roomCode, envelopes)
                }
        }
    }

    private suspend fun processPendingOnlineActions(
        roomCode: String,
        envelopes: List<OnlineActionEnvelope>,
    ) {
        val repo = getFirestoreRepo() ?: return
        val pending = envelopes.filter { !it.processed && it.actionId !in processedOnlineActionIds }
        if (pending.isEmpty()) return
        var latestState = _uiState.value.activeOnlineRoom?.gameState ?: _uiState.value.gameState ?: return

        var mutated = false
        for (env in pending) {
            processedOnlineActionIds.add(env.actionId)
            ChinatownEngine.applyAction(latestState, env.action)
                .onSuccess { updated ->
                    latestState = updated
                    mutated = true
                }
            repo.markActionProcessed(roomCode, env.actionId)
        }
        if (mutated) {
            repo.publishHostGameState(roomCode, latestState)
                .onFailure { err -> postBanner(err.message ?: "Failed to sync room state.") }
        }
    }

    fun startOnlineMatchAsHost() {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        val room = _uiState.value.activeOnlineRoom ?: return
        if (room.hostUid != uid) return
        if (room.roster.size !in 3..5) {
            postBanner("Need 3 to 5 players in the online lobby to deal Year 1.")
            return
        }
        val state = ChinatownEngine.createNewGame(
            sessionId = room.roomCode,
            mode = GameMode.ONLINE,
            seats = room.roster,
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isOnlineBusy = true) }
            repo.publishHostGameState(room.roomCode, state, status = "IN_PROGRESS")
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isOnlineBusy = false,
                            gameState = state,
                            viewingPlayerId = uid,
                            privacyCurtainForPlayerId = null,
                        )
                    }
                    startHostOnlineActionProcessor(room.roomCode)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isOnlineBusy = false) }
                    postBanner(err.message ?: "Failed to start online match.")
                }
        }
    }

    fun leaveActiveOnlineLobby() {
        val room = _uiState.value.activeOnlineRoom ?: return
        activeRoomJob?.cancel()
        roomActionsJob?.cancel()
        activeRoomJob = null
        roomActionsJob = null
        viewModelScope.launch {
            getFirestoreRepo()?.leaveLobby(room)
            _uiState.update {
                it.copy(activeOnlineRoomCode = null, activeOnlineRoom = null, gameState = null)
            }
        }
    }

    private fun maybeArchiveOnlineMatch(state: GameState, uid: String) {
        val repo = getFirestoreRepo() ?: return
        if (state.sessionId in _uiState.value.archivedMatchSessionIds) return
        val me = state.playerById(uid) ?: return
        val sorted = state.players.sortedByDescending { it.cash }
        val rank = (sorted.indexOfFirst { it.id == uid } + 1).coerceIn(1, 5)
        val winnerName = sorted.firstOrNull()?.name ?: me.name
        val completedCount = ChinatownEngine.computeAllBusinessChains(state.boardLots)
            .count { it.ownerId == uid && it.complete }
        _uiState.update { it.copy(archivedMatchSessionIds = it.archivedMatchSessionIds + state.sessionId) }
        val activeGameId = _uiState.value.activeOnlineRoom?.gameId ?: GameCatalog.CHINATOWN_ID
        viewModelScope.launch {
            repo.archiveMatchRecord(
                MatchRecord(
                    gameId = activeGameId,
                    mode = state.mode,
                    playerName = me.name,
                    winnerName = winnerName,
                    finalCash = me.cash,
                    rank = rank,
                    playerCount = state.players.size,
                    completedBusinesses = completedCount,
                )
            )
        }
    }

    // ==================== UNIFIED GAMEPLAY ACTIONS ====================

    fun toggleKeepLotSelection(lotId: Int) {
        val state = _uiState.value.gameState ?: return
        val activeId = _uiState.value.viewingPlayerId ?: return
        val player = state.playerById(activeId) ?: return
        if (lotId !in player.dealtLotIds) return
        val quota = ChinatownEngine.quotaFor(state.players.size, state.year)
        val maxKeep = minOf(quota.keepLots, player.dealtLotIds.size)
        val blockId = ChinatownBoardLayout.lotById[lotId]?.blockId

        _uiState.update { current ->
            val next = current.selectedKeepLots.toMutableSet()
            if (lotId in next) {
                next.remove(lotId)
            } else if (next.size < maxKeep) {
                next.add(lotId)
            } else {
                return@update current.copy(bannerMessage = "You can keep at most $maxKeep plots this year.")
            }
            current.copy(
                selectedKeepLots = next,
                inspectedLotId = lotId,
                focusedBlockId = blockId ?: current.focusedBlockId,
            )
        }
    }

    fun confirmKeepLots() {
        val activeId = _uiState.value.viewingPlayerId ?: return
        val kept = _uiState.value.selectedKeepLots.sorted()
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.KEEP_LOTS,
                keptLotIds = kept,
            )
        )
    }

    fun drawShopsForActivePlayer() {
        val activeId = _uiState.value.viewingPlayerId ?: return
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.DRAW_SHOPS,
            )
        )
    }

    fun selectShopToBuild(shopType: String?) {
        _uiState.update {
            it.copy(selectedShopToBuild = if (it.selectedShopToBuild == shopType) null else shopType)
        }
    }

    fun onLotTappedOnBoard(lotId: Int) {
        val ui = _uiState.value
        val state = ui.gameState ?: return
        val activeId = ui.viewingPlayerId ?: return

        when (state.phaseEnum()) {
            GamePhase.DEAL_LOTS -> {
                val player = state.playerById(activeId)
                if (player != null && lotId in player.dealtLotIds && !player.lotSelectionDone) {
                    toggleKeepLotSelection(lotId)
                } else {
                    _uiState.update { it.copy(inspectedLotId = lotId) }
                }
            }
            GamePhase.BUILD -> {
                val chosenShop = ui.selectedShopToBuild
                val lot = state.lot(lotId)
                if (chosenShop != null && lot.ownerId == activeId && lot.businessType == null) {
                    dispatchAction(
                        PlayerAction(
                            actionId = UUID.randomUUID().toString(),
                            senderId = activeId,
                            actionType = ActionTypes.PLACE_SHOP,
                            targetLotId = lotId,
                            shopType = chosenShop,
                        )
                    )
                } else {
                    _uiState.update { it.copy(inspectedLotId = lotId) }
                }
            }
            else -> {
                _uiState.update { it.copy(inspectedLotId = lotId) }
            }
        }
    }

    fun updateTradeDraft(transform: (TradeDraft) -> TradeDraft) {
        _uiState.update { it.copy(tradeDraft = transform(it.tradeDraft)) }
    }

    fun prepareCounterOffer(offer: TradeOffer) {
        val activeId = _uiState.value.viewingPlayerId ?: return
        // Swap sides so the recipient drafts a counter back to the original sender
        val counterDraft = TradeDraft(
            partnerId = if (offer.fromPlayerId == activeId) offer.toPlayerId else offer.fromPlayerId,
            offeredCash = offer.requestedCash,
            offeredLots = offer.requestedLots.toSet(),
            offeredShops = offer.requestedShops,
            requestedCash = offer.offeredCash,
            requestedLots = offer.offeredLots.toSet(),
            requestedShops = offer.offeredShops,
            counteringOfferId = offer.offerId,
        )
        _uiState.update { it.copy(tradeDraft = counterDraft) }
    }

    fun sendTradeOffer() {
        val ui = _uiState.value
        val state = ui.gameState ?: return
        val activeId = ui.viewingPlayerId ?: return
        val draft = ui.tradeDraft
        if (draft.partnerId.isBlank()) {
            postBanner("Select a trading partner first.")
            return
        }
        // If countering an existing pending offer, decline it first so the desk stays tidy
        draft.counteringOfferId?.let { originalId ->
            val orig = state.tradeOffers.firstOrNull { it.offerId == originalId && it.status == TradeStatus.PENDING.name }
            if (orig != null && orig.toPlayerId == activeId) {
                respondToTradeOffer(originalId, accept = false)
            }
        }
        val offer = TradeOffer(
            offerId = UUID.randomUUID().toString(),
            fromPlayerId = activeId,
            toPlayerId = draft.partnerId,
            offeredCash = draft.offeredCash,
            offeredLots = draft.offeredLots.sorted(),
            offeredShops = draft.offeredShops,
            requestedCash = draft.requestedCash,
            requestedLots = draft.requestedLots.sorted(),
            requestedShops = draft.requestedShops,
            createdYear = state.year,
        )
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.PROPOSE_TRADE,
                tradeOffer = offer,
            )
        )
        _uiState.update { it.copy(tradeDraft = TradeDraft(partnerId = draft.partnerId)) }
    }

    fun respondToTradeOffer(offerId: String, accept: Boolean) {
        val activeId = _uiState.value.viewingPlayerId ?: return
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.RESPOND_TRADE,
                tradeOfferId = offerId,
                acceptTrade = accept,
            )
        )
    }

    fun toggleDoneTrading(done: Boolean) {
        val activeId = _uiState.value.viewingPlayerId ?: return
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.TOGGLE_DONE_TRADING,
                doneFlag = done,
            )
        )
    }

    fun toggleDoneBuilding(done: Boolean) {
        val activeId = _uiState.value.viewingPlayerId ?: return
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.TOGGLE_DONE_BUILDING,
                doneFlag = done,
            )
        )
    }

    fun advanceFromIncome() {
        val activeId = _uiState.value.viewingPlayerId ?: return
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.ADVANCE_INCOME,
            )
        )
    }

    private fun dispatchAction(action: PlayerAction) {
        val current = _uiState.value.gameState ?: return
        when (current.modeEnum()) {
            GameMode.PASS_AND_PLAY -> {
                ChinatownEngine.applyAction(current, action)
                    .onSuccess { updated ->
                        val nextViewingId = resolveNextPassAndPlayPlayer(current, updated, _uiState.value.viewingPlayerId)
                        val humanCount = updated.players.count { !it.isBot }
                        val needCurtain = humanCount > 1 &&
                            nextViewingId != _uiState.value.viewingPlayerId &&
                            updated.phaseEnum() !in setOf(GamePhase.INCOME, GamePhase.GAME_OVER)
                        _uiState.update {
                            it.copy(
                                gameState = updated,
                                viewingPlayerId = nextViewingId,
                                privacyCurtainForPlayerId = if (needCurtain) nextViewingId else null,
                                selectedKeepLots = emptySet(),
                                selectedShopToBuild = if (action.actionType == ActionTypes.PLACE_SHOP) null else it.selectedShopToBuild,
                                bannerMessage = null,
                            )
                        }
                    }
                    .onFailure { err ->
                        postBanner(err.message ?: "Action could not be completed.")
                    }
            }
            GameMode.NEARBY_LOCAL -> {
                if (nearbyManager.state.value.role == NearbyRole.HOST) {
                    ChinatownEngine.applyAction(current, action)
                        .onSuccess { updated ->
                            _uiState.update {
                                it.copy(
                                    gameState = updated,
                                    selectedKeepLots = emptySet(),
                                    selectedShopToBuild = if (action.actionType == ActionTypes.PLACE_SHOP) null else it.selectedShopToBuild,
                                    bannerMessage = null,
                                )
                            }
                            nearbyManager.broadcastGameState(updated)
                        }
                        .onFailure { err ->
                            postBanner(err.message ?: "Invalid move.")
                        }
                } else {
                    nearbyManager.sendActionToHost(action)
                    _uiState.update {
                        it.copy(
                            selectedKeepLots = emptySet(),
                            selectedShopToBuild = if (action.actionType == ActionTypes.PLACE_SHOP) null else it.selectedShopToBuild,
                        )
                    }
                }
            }
            GameMode.ONLINE -> {
                val repo = getFirestoreRepo() ?: return
                val uid = currentOnlineUser()?.uid ?: return
                val room = _uiState.value.activeOnlineRoom ?: return
                if (room.hostUid == uid) {
                    ChinatownEngine.applyAction(current, action)
                        .onSuccess { updated ->
                            _uiState.update {
                                it.copy(
                                    gameState = updated,
                                    selectedKeepLots = emptySet(),
                                    selectedShopToBuild = if (action.actionType == ActionTypes.PLACE_SHOP) null else it.selectedShopToBuild,
                                    bannerMessage = null,
                                )
                            }
                            viewModelScope.launch {
                                repo.publishHostGameState(room.roomCode, updated)
                                    .onFailure { err -> postBanner(err.message ?: "Failed to sync move.") }
                            }
                        }
                        .onFailure { err ->
                            postBanner(err.message ?: "Invalid move.")
                        }
                } else {
                    viewModelScope.launch {
                        repo.submitPlayerAction(room, action)
                            .onSuccess {
                                _uiState.update {
                                    it.copy(
                                        selectedKeepLots = emptySet(),
                                        selectedShopToBuild = if (action.actionType == ActionTypes.PLACE_SHOP) null else it.selectedShopToBuild,
                                    )
                                }
                            }
                            .onFailure { err ->
                                postBanner(err.message ?: "Could not send move to host.")
                            }
                    }
                }
            }
        }
    }

    private fun resolveNextPassAndPlayPlayer(
        previous: GameState,
        updated: GameState,
        currentViewingId: String?,
    ): String {
        val phase = updated.phaseEnum()
        val humans = updated.players.filter { !it.isBot }
        val fallbackId = (humans.firstOrNull() ?: updated.players.first()).id
        return when (phase) {
            GamePhase.DEAL_LOTS -> humans.firstOrNull { !it.lotSelectionDone }?.id
                ?: fallbackId
            GamePhase.DRAW_SHOPS -> humans.firstOrNull { !it.shopsDrawnThisYear }?.id
                ?: fallbackId
            GamePhase.TRADE -> {
                if (previous.phaseEnum() != GamePhase.TRADE) {
                    fallbackId
                } else {
                    val cur = humans.firstOrNull { it.id == currentViewingId }
                    if (cur != null && !cur.doneTrading) cur.id
                    else humans.firstOrNull { !it.doneTrading }?.id ?: fallbackId
                }
            }
            GamePhase.BUILD -> {
                if (previous.phaseEnum() != GamePhase.BUILD) {
                    fallbackId
                } else {
                    val cur = humans.firstOrNull { it.id == currentViewingId }
                    if (cur != null && !cur.doneBuilding) cur.id
                    else humans.firstOrNull { !it.doneBuilding }?.id ?: fallbackId
                }
            }
            GamePhase.INCOME, GamePhase.GAME_OVER -> {
                val cur = humans.firstOrNull { it.id == currentViewingId }
                cur?.id ?: fallbackId
            }
        }
    }

    fun exitMatchToHub() {
        val currentMode = _uiState.value.gameState?.modeEnum()
        if (currentMode == GameMode.NEARBY_LOCAL) {
            stopNearbySession()
        }
        activeRoomJob?.cancel()
        roomActionsJob?.cancel()
        activeRoomJob = null
        roomActionsJob = null
        _uiState.update {
            it.copy(
                gameState = null,
                viewingPlayerId = null,
                privacyCurtainForPlayerId = null,
                focusedBlockId = null,
                selectedKeepLots = emptySet(),
                selectedShopToBuild = null,
                inspectedLotId = null,
                tradeDraft = TradeDraft(),
                activeOnlineRoomCode = null,
                activeOnlineRoom = null,
                pendingEndGameAwards = emptyList(),
                lastMatchEarnedAwards = emptyList(),
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundManager.release()
        nearbyManager.stopAll()
        stopOnlineObservers()
    }
}
