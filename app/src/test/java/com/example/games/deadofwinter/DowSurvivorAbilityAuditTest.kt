package com.example.games.deadofwinter

import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.debug.DowDebugScenarios
import com.example.games.deadofwinter.engine.DowDiceSystem
import com.example.games.deadofwinter.engine.DowDieSymbol
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowExposureCause
import com.example.games.deadofwinter.engine.DowRng
import com.example.games.deadofwinter.viewmodel.DowActionFeedback
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowAbilityKind
import com.example.games.deadofwinter.model.DowActiveCrossroads
import com.example.games.deadofwinter.model.DowHelplessState
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowRngState
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.model.isAbilitySpent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ceil
import kotlin.random.Random

/**
 * Audits all 74 survivor abilities against their printed card text, including optional choices,
 * once-per-round/game limits, costs, invalid targets and passive hooks.
 */
class DowSurvivorAbilityAuditTest {

    private val p1 = DowDebugScenarios.P1
    private val bot1 = DowDebugScenarios.BOT1
    private val bot2 = DowDebugScenarios.BOT2
    private val actorId = DowDebugScenarios.ACTOR
    private val allyId = DowDebugScenarios.ALLY

    private class FixedRandom(private val values: IntArray) : Random() {
        private var index = 0
        override fun nextBits(bitCount: Int): Int = 0
        override fun nextInt(from: Int, until: Int): Int {
            require(until > from) { "empty range" }
            val value = values[index % values.size]
            index++
            return from + Math.floorMod(value, until - from)
        }
    }

    private fun faceIndex(kindId: String, symbol: DowDieSymbol, occurrence: Int = 0): Int {
        var seen = 0
        DowDiceSystem.kind(kindId).faces.forEachIndexed { index, face ->
            if (face.symbol == symbol) {
                if (seen == occurrence) return index
                seen++
            }
        }
        error("No $symbol occurrence $occurrence in $kindId")
    }

    private val blankExposure: Int
        get() = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BLANK)
    private val woundExposure: Int
        get() = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.WOUND)
    private val frostbiteExposure: Int
        get() = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.FROSTBITE)
    private val biteExposure: Int
        get() = faceIndex(DowDiceSystem.EXPOSURE_STANDARD, DowDieSymbol.BITTEN)

    private val junkId: String get() = DowContent.items.first { it.kind == DowItemKind.JUNK }.id
    private val medicineId: String get() = DowContent.items.first { it.kind == DowItemKind.MEDICINE }.id
    private val fuelId: String get() = DowContent.items.first { it.playEffect == DowPlayEffect.FUEL_MOVE }.id
    private val foodCardId: String get() = DowContent.items.first { it.playEffect == DowPlayEffect.ADD_FOOD }.id
    private val weaponId: String get() = DowContent.items.first { it.kind == DowItemKind.WEAPON && it.equippable }.id
    private val bookId: String get() = DowContent.items.first { it.name.contains("Manual", true) || it.id.contains("book") }.id
    private val outsiderItemId: String get() = DowContent.items.first { it.kind == DowItemKind.SURVIVOR }.id
    private val realDeck: List<String> get() = DowContent.items.take(12).map { it.id }

    private fun neutral(seed: Long = 4242L): com.example.games.deadofwinter.model.DowGameState {
        var s = DowDebugScenarios.baseState(
            seed = seed,
            crossroads = false,
            variants = listOf(DowVariant.BETRAYAL),
            modules = listOf(DowModule.RAXXON, DowModule.IMPROVEMENTS, DowModule.BANDITS),
        )
        s = s.copy(
            phase = DowPhase.PLAYER_TURNS.name,
            activePlayerIndex = 0,
            firstPlayerIndex = 0,
            colony = s.colony.copy(
                morale = 6,
                food = 3,
                starvation = 0,
                waste = emptyList(),
                helpless = 0,
                helplessPeople = emptyList(),
                entranceZombies = List(6) { 0 },
                entranceBarricades = List(6) { 0 },
                noise = 0,
                bullets = 0,
                improvements = emptyList(),
            ),
            locations = s.locations.mapValues { (_, loc) ->
                loc.copy(zombies = 0, specialZombies = 0, barricades = 0, bandits = 0, noise = 0, traps = 0)
            },
            activeCrossroads = null,
            drawnCrossroadsId = null,
            pendingSearch = null,
            pendingBite = null,
            pendingExile = null,
            pendingCardRequest = null,
            activePanic = null,
            crisisContributions = emptyList(),
            currentCrisisId = null,
            crisisDeck = DowContent.crises.take(4).map { it.id },
            crisisHistory = emptyList(),
            raxxon = null,
            players = s.players.mapIndexed { idx, p ->
                if (idx == 0) {
                    p.copy(isEliminated = false, isExiled = false, hand = emptyList(), dice = emptyList(), unusedDice = emptyList(), usedDice = emptyList(), survivors = emptyList())
                } else {
                    p.copy(isEliminated = true, isExiled = false, hand = emptyList(), survivors = emptyList(), dice = emptyList(), unusedDice = emptyList(), usedDice = emptyList())
                }
            },
            rng = DowRngState(seed = seed + 17L, draws = 0L),
        )
        return s
    }

    private fun putP1(
        state: com.example.games.deadofwinter.model.DowGameState,
        survivors: List<com.example.games.deadofwinter.model.DowSurvivorState>,
        hand: List<String> = emptyList(),
        dice: List<Int> = listOf(6, 6, 6),
        food: Int? = null,
        morale: Int? = null,
    ): com.example.games.deadofwinter.model.DowGameState {
        var s = DowDebugScenarios.withPlayer(state, p1) { player ->
            player.copy(survivors = survivors, hand = hand)
        }
        s = DowDebugScenarios.withDice(s, p1, dice)
        if (food != null || morale != null) {
            s = s.copy(
                colony = s.colony.copy(
                    food = food ?: s.colony.food,
                    morale = morale ?: s.colony.morale,
                ),
            )
        }
        return s
    }

    private fun solo(
        cardId: String,
        location: String = DowBoard.COLONY_ID,
        hand: List<String> = emptyList(),
        dice: List<Int> = listOf(6, 6, 6),
        wounds: Int = 0,
        frostbite: Int = 0,
        despair: Int = 0,
        movedThisTurn: Boolean = false,
        isLeader: Boolean = true,
        food: Int? = null,
        morale: Int? = null,
        seed: Long = 4242L,
    ): com.example.games.deadofwinter.model.DowGameState {
        val actor = DowDebugScenarios.debugSurvivor(
            cardId = cardId,
            instanceId = actorId,
            locationId = location,
            isLeader = isLeader,
            wounds = wounds,
            frostbite = frostbite,
            despair = despair,
            movedThisTurn = movedThisTurn,
        )
        return putP1(neutral(seed), listOf(actor), hand, dice, food, morale)
    }

    private fun withOther(
        state: com.example.games.deadofwinter.model.DowGameState,
        survivorCardId: String = "mike_cho",
        location: String = DowBoard.COLONY_ID,
        hand: List<String> = emptyList(),
        equipped: List<String> = emptyList(),
        wounds: Int = 0,
        frostbite: Int = 0,
        despair: Int = 0,
        survivorId: String = allyId,
    ): com.example.games.deadofwinter.model.DowGameState {
        val other = DowDebugScenarios.debugSurvivor(
            cardId = survivorCardId,
            instanceId = survivorId,
            locationId = location,
            isLeader = true,
            wounds = wounds,
            frostbite = frostbite,
            despair = despair,
            equipped = equipped,
        )
        return DowDebugScenarios.withPlayer(state, bot1) { player ->
            player.copy(isEliminated = false, isExiled = false, hand = hand, survivors = listOf(other))
        }
    }

    private fun withAlly(
        state: com.example.games.deadofwinter.model.DowGameState,
        survivalCardId: String,
        location: String = DowBoard.COLONY_ID,
        wounds: Int = 0,
        frostbite: Int = 0,
        despair: Int = 0,
        equipped: List<String> = emptyList(),
    ): com.example.games.deadofwinter.model.DowGameState {
        val ally = DowDebugScenarios.debugSurvivor(
            cardId = survivalCardId,
            instanceId = allyId,
            locationId = location,
            wounds = wounds,
            frostbite = frostbite,
            despair = despair,
            equipped = equipped,
        )
        return DowDebugScenarios.withPlayer(state, p1) { it.copy(survivors = it.survivors + ally) }
    }

    private fun use(s: com.example.games.deadofwinter.model.DowGameState, action: DowAction, random: Random = Random(7)) =
        DowEngine.applyAction(
            s,
            action.copy(senderId = p1, actionType = DowActionTypes.USE_ABILITY, survivorId = action.survivorId ?: actorId, autoPick = false),
            random,
        )

    private fun ability(
        targetPlayerId: String? = null,
        targetSurvivorId: String? = null,
        locationId: String? = null,
        destinationId: String? = null,
        dieIndex: Int = -1,
        dieIndices: List<Int> = emptyList(),
        itemId: String? = null,
        cardIds: List<String> = emptyList(),
        optionIndex: Int = -1,
    ): DowAction = DowAction(
        actionType = DowActionTypes.USE_ABILITY,
        survivorId = actorId,
        targetPlayerId = targetPlayerId,
        targetSurvivorId = targetSurvivorId,
        locationId = locationId,
        destinationId = destinationId,
        dieIndex = dieIndex,
        dieIndices = dieIndices,
        itemId = itemId,
        cardIds = cardIds,
        optionIndex = optionIndex,
        autoPick = false,
    )

    private fun player(state: com.example.games.deadofwinter.model.DowGameState, id: String = p1) = state.playerById(id)!!
    private fun survivor(state: com.example.games.deadofwinter.model.DowGameState, id: String = actorId, playerId: String = p1) =
        player(state, playerId).survivorById(id)!!

    private fun move(s: com.example.games.deadofwinter.model.DowGameState, dest: String, itemId: String? = null, cardIds: List<String> = emptyList(), survivorId: String = actorId, random: Random = FixedRandom(intArrayOf(blankExposure))) =
        DowEngine.applyAction(
            s,
            DowAction(
                senderId = p1,
                actionType = DowActionTypes.MOVE,
                survivorId = survivorId,
                destinationId = dest,
                itemId = itemId,
                cardIds = cardIds,
                autoPick = false,
            ),
            random,
        )

    private fun search(
        s: com.example.games.deadofwinter.model.DowGameState,
        useBonus: Boolean,
        survivorId: String = actorId,
        dieIndex: Int = 0,
        random: Random = FixedRandom(intArrayOf(blankExposure)),
    ) = DowEngine.applyAction(
        s,
        DowAction(
            senderId = p1,
            actionType = DowActionTypes.SEARCH,
            survivorId = survivorId,
            dieIndex = dieIndex,
            useAbilityBonus = useBonus,
            autoPick = false,
        ),
        random,
    )

    private fun resolvePendingSearch(s: com.example.games.deadofwinter.model.DowGameState) =
        DowEngine.applyAction(
            s,
            DowAction(senderId = p1, actionType = DowActionTypes.RESOLVE_SEARCH, keepIndex = 0),
            FixedRandom(intArrayOf(blankExposure)),
        )

    // ------------------------------------------------------------------
    // Search specialists (optional once-per-round, David every search)
    // ------------------------------------------------------------------

    @Test
    fun allSearchSpecialistsAreOptionalAndCacheTheirBonusForALaterSearch() {
        val cases = listOf(
            Triple("alexis_grey", DowBoard.LIBRARY, 1),
            Triple("andrew_evans", DowBoard.GROCERY, 1),
            Triple("arthur_thurston", DowBoard.SCHOOL, 1),
            Triple("blue", DowBoard.RAXXON, 1),
            Triple("carla_thompson", DowBoard.POLICE, 1),
            Triple("janet_taylor", DowBoard.HOSPITAL, 1),
            Triple("jenny_clark", DowBoard.POLICE, 3),
        )
        cases.forEach { (cardId, loc, extra) ->
            var st = solo(cardId, loc, dice = listOf(6, 6, 6))
            st = DowDebugScenarios.withLocation(st, loc) { it.copy(itemDeck = realDeck) }
            val first = search(st, useBonus = false)
            assertTrue(first.errorMessage ?: "$cardId normal search accepted", first.accepted)
            assertEquals("$cardId declines bonus", 1, first.state.pendingSearch!!.drawnItemIds.size)
            assertFalse("$cardId bonus not consumed", survivor(first.state).abilityUsedThisRound)
            val resolved1 = resolvePendingSearch(first.state)
            assertTrue(resolved1.errorMessage ?: "", resolved1.accepted)

            val second = search(resolved1.state, useBonus = true)
            assertTrue(second.errorMessage ?: "$cardId bonus search accepted", second.accepted)
            assertEquals("$cardId uses bonus later", 1 + extra, second.state.pendingSearch!!.drawnItemIds.size)
            assertEquals("$cardId uses bonus later", extra, second.state.pendingSearch!!.abilityExtraCount)
            assertTrue("$cardId consumed after use", survivor(second.state).abilityUsedThisRound)
            val resolved2 = resolvePendingSearch(second.state)
            assertTrue(resolved2.errorMessage ?: "", resolved2.accepted)

            val third = search(resolved2.state, useBonus = true)
            assertTrue(third.errorMessage ?: "$cardId third search accepted", third.accepted)
            assertEquals("$cardId once per round", 1, third.state.pendingSearch!!.drawnItemIds.size)
        }
        // David's passive bonus is not once-per-round and remains available on later searches.
        var david = solo("david_garcia", DowBoard.POLICE, dice = listOf(6, 6, 6))
        david = DowDebugScenarios.withLocation(david, DowBoard.POLICE) { it.copy(itemDeck = realDeck) }
        val d0 = search(david, useBonus = false)
        assertEquals("David may decline his passive bonus", 1, d0.state.pendingSearch!!.drawnItemIds.size)
        assertFalse(survivor(d0.state).abilityUsedThisRound)
        val d1 = search(resolvePendingSearch(d0.state).state, useBonus = true)
        assertEquals(2, d1.state.pendingSearch!!.drawnItemIds.size)
        assertFalse("David's passive bonus is never consumed", survivor(d1.state).abilityUsedThisRound)
        val d2 = search(resolvePendingSearch(d1.state).state, useBonus = true)
        assertEquals(2, d2.state.pendingSearch!!.drawnItemIds.size)
    }

    @Test
    fun searchExtraBonusOfferReportsAbilityForConfirmationUi() {
        var st = solo("jenny_clark", DowBoard.POLICE)
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(itemDeck = realDeck) }
        val offer = DowEngine.searchExtraOffer(st, player(st), survivor(st))
        assertEquals(3, offer?.first)
        assertTrue(offer!!.second.contains("Jenny Clark"))
        // Wrong location offers nothing.
        var wrong = solo("andrew_evans", DowBoard.POLICE)
        wrong = DowDebugScenarios.withLocation(wrong, DowBoard.POLICE) { it.copy(itemDeck = realDeck) }
        assertNull(DowEngine.searchExtraOffer(wrong, player(wrong), survivor(wrong)))
    }

    @Test
    fun johnPriceCopiesSearchMoveAndAttackPassivesFromNeighbors() {
        var st = solo("john_price", DowBoard.LIBRARY)
        st = withAlly(st, "alexis_grey", DowBoard.LIBRARY)
        st = DowDebugScenarios.withLocation(st, DowBoard.LIBRARY) { it.copy(itemDeck = realDeck) }
        val searched = search(st, useBonus = true)
        assertTrue(searched.errorMessage ?: "", searched.accepted)
        assertEquals(2, searched.state.pendingSearch!!.drawnItemIds.size)
        val alexis = survivor(searched.state, allyId)
        assertTrue("Copied source ability is consumed", alexis.abilityUsedThisRound)

        var attackState = solo("john_price", DowBoard.POLICE)
        attackState = withAlly(attackState, "mike_cho", DowBoard.POLICE)
        attackState = DowDebugScenarios.withLocation(attackState, DowBoard.POLICE) { it.copy(zombies = 1) }
        val attacked = DowEngine.applyAction(
            attackState,
            DowAction(senderId = p1, actionType = DowActionTypes.ATTACK_ZOMBIE, survivorId = actorId, dieIndex = 0),
            FixedRandom(intArrayOf(biteExposure)),
        )
        assertTrue(attacked.errorMessage ?: "", attacked.accepted)
        assertTrue("John copies Mike's no-exposure attack", attacked.rolls.isEmpty())

        var moveState = solo("john_price", DowBoard.POLICE)
        moveState = withAlly(moveState, "rod_miller", DowBoard.POLICE)
        val moved = move(moveState, DowBoard.HOSPITAL)
        assertTrue(moved.errorMessage ?: "", moved.accepted)
        assertTrue("John copies Rod's safe move", moved.rolls.isEmpty())
    }

    @Test
    fun huangFenRequiresFuelToMoveAndGrantsFriendlySearchAura() {
        var st = solo("huang_fen", DowBoard.LIBRARY, hand = listOf(fuelId))
        st = withAlly(st, "alexis_grey", DowBoard.LIBRARY)
        val blocked = move(st, DowBoard.HOSPITAL)
        assertFalse("Huang cannot move without fuel", blocked.accepted)
        assertEquals(DowBoard.LIBRARY, survivor(blocked.state, actorId).locationId)

        val fueled = move(st, DowBoard.HOSPITAL, itemId = fuelId)
        assertTrue(fueled.errorMessage ?: "", fueled.accepted)
        assertEquals(DowBoard.HOSPITAL, survivor(fueled.state, actorId).locationId)
        assertFalse(fuelId in player(fueled.state).hand)
        assertTrue(fueled.rolls.isEmpty())

        var aura = solo("alexis_grey", DowBoard.LIBRARY)
        aura = withAlly(aura, "huang_fen", DowBoard.LIBRARY)
        aura = DowDebugScenarios.withLocation(aura, DowBoard.LIBRARY) { it.copy(itemDeck = realDeck) }
        val friendlySearch = search(aura, useBonus = false)
        assertTrue(friendlySearch.errorMessage ?: "", friendlySearch.accepted)
        assertEquals("Huang aura gives +1 without spending Alexis's ability", 2, friendlySearch.state.pendingSearch!!.drawnItemIds.size)
        assertFalse(survivor(friendlySearch.state, actorId).abilityUsedThisRound)
    }

    // ------------------------------------------------------------------
    // Manual combat/utility abilities
    // ------------------------------------------------------------------

    @Test
    fun ashleyRossBuildsAFreeBarricadeOncePerRound() {
        val st = putP1(neutral(), listOf(DowDebugScenarios.debugSurvivor("ashley_ross", actorId, DowBoard.COLONY_ID, true)))
        val out = use(st, ability())
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(1, out.state.colony.entranceBarricades.sum())
        assertEquals(3, player(out.state).dice.count { !it.spent })
        assertFalse(use(out.state, ability()).accepted)
    }

    @Test
    fun anitaWallaceKillsWithoutExposureOrWoundsASharedSurvivor() {
        var killState = solo("anita_wallace", DowBoard.POLICE)
        killState = DowDebugScenarios.withLocation(killState, DowBoard.POLICE) { it.copy(zombies = 1) }
        val killed = use(killState, ability(), FixedRandom(intArrayOf(biteExposure)))
        assertTrue(killed.errorMessage ?: "", killed.accepted)
        assertEquals(0, killed.state.locations.getValue(DowBoard.POLICE).zombies)
        assertTrue(killed.rolls.isEmpty())

        var woundState = solo("anita_wallace", DowBoard.POLICE)
        woundState = withOther(woundState, "mike_cho", DowBoard.POLICE, wounds = 0)
        val wounded = use(woundState, ability(targetSurvivorId = allyId))
        assertTrue(wounded.errorMessage ?: "", wounded.accepted)
        assertEquals(1, survivor(wounded.state, allyId, bot1).wounds)
        assertTrue("Wounding is not an exposure attack", wounded.rolls.isEmpty())
    }

    @Test
    fun annaleighChanInspectsOneRandomCardFromEachOtherHandPrivately() {
        var st = solo("annaleigh_chan", DowBoard.POLICE, hand = listOf(junkId))
        st = withOther(st, hand = listOf(foodCardId, medicineId))
        val out = use(st, ability(), FixedRandom(intArrayOf(1)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        val logs = out.state.log.filter { it.privateToPlayerId == p1 && it.summary.contains("Annaleigh Chan") }
        assertEquals(1, logs.size)
        assertTrue(logs.single().summary.contains("Winter Bot", ignoreCase = true) || logs.single().summary.contains("hand"))
        assertTrue(player(out.state).hand.contains(junkId))
        assertFalse(use(out.state, ability()).accepted)
    }

    @Test
    fun bevRussellNeedsHelplessAtColonyAndKillsTwoZombies() {
        var st = solo("bev_russell", DowBoard.COLONY_ID)
        st = st.copy(
            colony = st.colony.copy(
                entranceZombies = listOf(2, 0, 0, 0, 0, 0),
                helplessPeople = listOf(DowHelplessState("h1", "Ada", "آدا", 1, 1, status = "IN_CARE")),
            ),
        )
        val out = use(st, ability(dieIndex = 0))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(0, out.state.colony.entranceZombies.sum())
        assertTrue(out.rolls.isEmpty())

        val noHelpless = st.copy(colony = st.colony.copy(helplessPeople = emptyList(), helpless = 0))
        assertFalse(use(noHelpless, ability(dieIndex = 0)).accepted)
    }

    @Test
    fun danielSmithKillsTwoAndRollsExposureOnlyOnce() {
        var st = solo("daniel_smith", DowBoard.POLICE, dice = listOf(6, 3, 1))
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(zombies = 3) }
        val ok = use(st, ability(dieIndex = 0), FixedRandom(intArrayOf(blankExposure)))
        assertTrue(ok.errorMessage ?: "", ok.accepted)
        assertEquals(1, ok.state.locations.getValue(DowBoard.POLICE).zombies)
        assertEquals(1, ok.rolls.count { it.label == "Exposure" })
        assertTrue(player(ok.state).dice.first { it.id == "debug_die_0" }.spent)
        // Rank 3 cannot pay the (4+) cost.
        assertFalse(use(st.copy(players = DowDebugScenarios.withDice(st, p1, listOf(3)).players), ability(dieIndex = 0)).accepted)
    }

    @Test
    fun edwardWhiteSpendsMedicineAndKillsThreeWithoutExposure() {
        var st = solo("edward_white", DowBoard.POLICE, hand = listOf(junkId, medicineId))
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(zombies = 3) }
        val out = use(st, ability(dieIndex = 0, itemId = medicineId), FixedRandom(intArrayOf(biteExposure)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(0, out.state.locations.getValue(DowBoard.POLICE).zombies)
        assertFalse(medicineId in player(out.state).hand)
        assertTrue(junkId in player(out.state).hand)
        assertTrue(out.rolls.isEmpty())
        // Wrong card kind is rejected.
        assertFalse(use(st, ability(dieIndex = 0, itemId = junkId)).accepted)
        // Missing card is rejected.
        val noCard = st.copy(players = DowDebugScenarios.withPlayer(st, p1) { it.copy(hand = emptyList()) }.players)
        assertFalse(use(noCard, ability(dieIndex = 0)).accepted)
    }

    @Test
    fun enforcerKillsThreeAddsTwoNoiseAndSkipsExposure() {
        var st = solo("enforcer_the", DowBoard.POLICE)
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(zombies = 3, noise = 1) }
        val out = use(st, ability(dieIndex = 0), FixedRandom(intArrayOf(biteExposure)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(0, out.state.locations.getValue(DowBoard.POLICE).zombies)
        assertEquals(3, out.state.locations.getValue(DowBoard.POLICE).noise)
        assertTrue(out.rolls.isEmpty())
    }

    @Test
    fun kevinJacksonSnipesAZombieOrBanditAtAnyLocation() {
        var st = solo("kevin_jackson", DowBoard.COLONY_ID)
        st = DowDebugScenarios.withLocation(st, DowBoard.HOSPITAL) { it.copy(bandits = 1) }
        val out = use(st, ability(locationId = DowBoard.HOSPITAL))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(0, out.state.locations.getValue(DowBoard.HOSPITAL).bandits)
        assertTrue(out.rolls.isEmpty())

        var colonyZombies = solo("kevin_jackson", DowBoard.COLONY_ID)
        colonyZombies = colonyZombies.copy(colony = colonyZombies.colony.copy(entranceZombies = listOf(1, 0, 0, 0, 0, 0)))
        val colonyOut = use(colonyZombies, ability(locationId = DowBoard.COLONY_ID))
        assertTrue(colonyOut.errorMessage ?: "", colonyOut.accepted)
        assertEquals(0, colonyOut.state.colony.entranceZombies.sum())
    }

    @Test
    fun lilyMaePlacesExplosiveTrapThatDestroysAnEnteringZombie() {
        var st = solo("lily_mae", DowBoard.POLICE)
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(traps = 0) }
        val placed = use(st, ability(dieIndex = 0))
        assertTrue(placed.errorMessage ?: "", placed.accepted)
        assertEquals(1, placed.state.locations.getValue(DowBoard.POLICE).traps)

        val triggered = DowDebugScenarios.withLocation(placed.state, DowBoard.POLICE) { it.copy(zombies = 0) }
            .let { s ->
                // A colony-phase-like zombie placement is exposed through a search noise resolution:
                // use a direct Crossroads/phase-independent helper via a second full colony phase is
                // heavier, so verify through attack-free zombie add by normal search noise on the next round.
                val withZombieEvent = s.copy(
                    colony = s.colony.copy(food = 20),
                    phase = DowPhase.COLONY_PHASE.name,
                    players = s.players.map { p -> if (p.id == p1) p.copy(survivors = p.survivors.map { it.copy(locationId = DowBoard.COLONY_ID) }) else p },
                )
                // Move Lily back to a non-colony location with the trap before adding via location noise.
                val locState = withZombieEvent.copy(
                    phase = DowPhase.PLAYER_TURNS.name,
                    players = withZombieEvent.players.map { p ->
                        if (p.id == p1) p.copy(survivors = p.survivors.map { it.copy(locationId = DowBoard.POLICE) }) else p
                    },
                    locations = withZombieEvent.locations + (DowBoard.POLICE to withZombieEvent.locations.getValue(DowBoard.POLICE).copy(noise = 0, zombies = 0)),
                )
                locState
            }
        // Trigger trap via a noise-driven zombie placement in colony phase: place a survivor at POLICE.
        val phaseState = triggered.copy(
            phase = DowPhase.COLONY_PHASE.name,
            colony = triggered.colony.copy(food = 20),
            locations = triggered.locations + (DowBoard.POLICE to triggered.locations.getValue(DowBoard.POLICE).copy(traps = 1, zombies = 0)),
        )
        val resolved = DowEngine.applyAction(phaseState, DowAction(senderId = p1, actionType = DowActionTypes.RESOLVE_COLONY_PHASE), FixedRandom(intArrayOf(3, 3, 3, 0)))
        assertTrue(resolved.errorMessage ?: "", resolved.accepted)
        assertEquals("Trap consumes an incoming zombie", 0, resolved.state.locations.getValue(DowBoard.POLICE).traps)
        assertEquals("Trap prevents that zombie appearing", 0, resolved.state.locations.getValue(DowBoard.POLICE).zombies)

        val fullTrap = st.copy(locations = st.locations + (DowBoard.POLICE to st.locations.getValue(DowBoard.POLICE).copy(traps = 3)))
        assertFalse("Trap spaces are capped", use(fullTrap, ability(dieIndex = 0)).accepted)
    }

    @Test
    fun mariaLopezKillsOneZombieAtSchoolOnly() {
        var st = solo("maria_lopez", DowBoard.SCHOOL)
        st = DowDebugScenarios.withLocation(st, DowBoard.SCHOOL) { it.copy(zombies = 1) }
        val out = use(st, ability(dieIndex = 0), FixedRandom(intArrayOf(biteExposure)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(0, out.state.locations.getValue(DowBoard.SCHOOL).zombies)
        assertTrue(out.rolls.isEmpty())
        val wrong = solo("maria_lopez", DowBoard.POLICE).let {
            DowDebugScenarios.withLocation(it, DowBoard.POLICE) { loc -> loc.copy(zombies = 1) }
        }
        assertFalse(use(wrong, ability(dieIndex = 0)).accepted)
    }

    @Test
    fun richSommerWoundsHimselfOnThreeOrLessAndKillsThreeOnFourPlus() {
        var st = solo("rich_sommer", DowBoard.POLICE, wounds = 0)
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(zombies = 3) }
        val fail = use(st, ability(), FixedRandom(intArrayOf(2))) // 1 + 2 = 3
        assertTrue(fail.errorMessage ?: "", fail.accepted)
        assertEquals(1, survivor(fail.state).wounds)
        assertEquals(3, fail.state.locations.getValue(DowBoard.POLICE).zombies)
        assertEquals(listOf(3), fail.rolls.single().values)

        val success = use(st, ability(), FixedRandom(intArrayOf(3))) // 1 + 3 = 4
        assertTrue(success.errorMessage ?: "", success.accepted)
        assertEquals(0, success.state.locations.getValue(DowBoard.POLICE).zombies)
        assertEquals(0, survivor(success.state).wounds)
    }

    @Test
    fun rosaRodriguezKillsZombieOrBanditAtHerLocationWithoutExposure() {
        var banditState = solo("rosa_rodriguez", DowBoard.POLICE)
        banditState = DowDebugScenarios.withLocation(banditState, DowBoard.POLICE) { it.copy(bandits = 1, zombies = 0) }
        val banditOut = use(banditState, ability(), FixedRandom(intArrayOf(biteExposure)))
        assertTrue(banditOut.errorMessage ?: "", banditOut.accepted)
        assertEquals(0, banditOut.state.locations.getValue(DowBoard.POLICE).bandits)
        assertTrue(banditOut.rolls.isEmpty())

        var zombieState = solo("rosa_rodriguez", DowBoard.POLICE)
        zombieState = DowDebugScenarios.withLocation(zombieState, DowBoard.POLICE) { it.copy(zombies = 1) }
        val zombieOut = use(zombieState, ability(), FixedRandom(intArrayOf(biteExposure)))
        assertTrue(zombieOut.errorMessage ?: "", zombieOut.accepted)
        assertEquals(0, zombieOut.state.locations.getValue(DowBoard.POLICE).zombies)
        assertTrue(zombieOut.rolls.isEmpty())
    }

    @Test
    fun thomasHeartKillsTwoAtColonyForFivePlusAndNoExposure() {
        var st = solo("thomas_heart", DowBoard.COLONY_ID, dice = listOf(5, 4, 1))
        st = st.copy(colony = st.colony.copy(entranceZombies = listOf(2, 0, 0, 0, 0, 0)))
        val out = use(st, ability(dieIndex = 0), FixedRandom(intArrayOf(biteExposure)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(0, out.state.colony.entranceZombies.sum())
        assertTrue(out.rolls.isEmpty())
        assertTrue(player(out.state).dice.first { it.id == "debug_die_0" }.spent)
        val low = DowDebugScenarios.withDice(st, p1, listOf(4))
        assertFalse(use(low, ability(dieIndex = 0)).accepted)
    }

    @Test
    fun ruckusBurleyDiscardsJunkAndKillsWithoutExposure() {
        var st = solo("ruckus_burley", DowBoard.POLICE, hand = listOf(junkId), dice = listOf(4, 1))
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(zombies = 1) }
        val out = use(st, ability(dieIndex = 0, itemId = junkId), FixedRandom(intArrayOf(biteExposure)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(0, out.state.locations.getValue(DowBoard.POLICE).zombies)
        assertFalse(junkId in player(out.state).hand)
        assertTrue(out.rolls.isEmpty())
        val noJunk = st.copy(players = DowDebugScenarios.withPlayer(st, p1) { it.copy(hand = emptyList()) }.players)
        assertFalse(use(noJunk, ability(dieIndex = 0)).accepted)
    }

    @Test
    fun derekYoshidaHealsAnyWoundTypeMultipleTimesWithFoodFromHisTurn() {
        val st = solo("derek_yoshida", DowBoard.POLICE, wounds = 1, frostbite = 1, despair = 1, food = 3)
        val healFrost = use(st, ability(targetSurvivorId = actorId, optionIndex = 1))
        assertTrue(healFrost.errorMessage ?: "", healFrost.accepted)
        assertEquals(0, survivor(healFrost.state).frostbite)
        assertEquals(2, healFrost.state.colony.food)
        assertTrue(player(healFrost.state).dice.all { !it.spent })
        val healDespair = use(healFrost.state, ability(targetSurvivorId = actorId, optionIndex = 2))
        assertTrue(healDespair.errorMessage ?: "", healDespair.accepted)
        assertEquals(0, survivor(healDespair.state).despair)
        assertEquals(1, healDespair.state.colony.food)
        val healWound = use(healDespair.state, ability(targetSurvivorId = actorId, optionIndex = 0))
        assertTrue(healWound.errorMessage ?: "", healWound.accepted)
        assertEquals(0, survivor(healWound.state).wounds)
        assertEquals(0, healWound.state.colony.food)
        assertFalse("No food means no further heal", use(healWound.state, ability(targetSurvivorId = actorId)).accepted)
    }

    @Test
    fun giaNajjarHealsAnyTypeAtColonyOncePerRound() {
        var st = solo("gia_najjar", DowBoard.POLICE)
        st = withOther(st, "mike_cho", DowBoard.COLONY_ID, frostbite = 1)
        val out = use(st, ability(targetSurvivorId = allyId, optionIndex = 1))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(0, survivor(out.state, allyId, bot1).frostbite)
        assertFalse(use(out.state, ability(targetSurvivorId = allyId)).accepted)
        var nowhere = solo("gia_najjar", DowBoard.POLICE)
        nowhere = withOther(nowhere, "mike_cho", DowBoard.POLICE, wounds = 1)
        assertFalse("Gia only treats a survivor at the Colony", use(nowhere, ability(targetSurvivorId = allyId)).accepted)
    }

    @Test
    fun oliviaBrownHealsAnyWoundTypeOnAnySurvivorAtHerLocationIncludingSelf() {
        var st = solo("olivia_brown", DowBoard.POLICE, wounds = 0)
        st = withOther(st, "mike_cho", DowBoard.POLICE, wounds = 1, frostbite = 1)
        val other = use(st, ability(targetSurvivorId = allyId, optionIndex = 1))
        assertTrue(other.errorMessage ?: "", other.accepted)
        val healed = survivor(other.state, allyId, bot1)
        assertEquals(0, healed.frostbite)
        assertEquals(1, healed.wounds)
        val selfState = solo("olivia_brown", DowBoard.POLICE, wounds = 1)
        val self = use(selfState, ability(targetSurvivorId = actorId, optionIndex = 0))
        assertTrue(self.errorMessage ?: "", self.accepted)
        assertEquals(0, survivor(self.state).wounds)
    }

    @Test
    fun coleWintersSpendsANonEventCardToClearAllWoundsAndDespairAtHisLocation() {
        var st = solo("cole_winters", DowBoard.POLICE, hand = listOf(foodCardId), wounds = 2, frostbite = 1, despair = 1)
        st = withOther(st, "mike_cho", DowBoard.POLICE, wounds = 1, frostbite = 1, despair = 2)
        val out = use(st, ability(targetSurvivorId = allyId, itemId = foodCardId))
        assertTrue(out.errorMessage ?: "", out.accepted)
        val ally = survivor(out.state, allyId, bot1)
        assertEquals(0, ally.totalWounds())
        assertFalse(foodCardId in player(out.state).hand)
        assertFalse(use(out.state, ability(targetSurvivorId = actorId, itemId = foodCardId)).accepted)
        val noCard = st.copy(players = DowDebugScenarios.withPlayer(st, p1) { it.copy(hand = emptyList()) }.players)
        assertFalse(use(noCard, ability(targetSurvivorId = actorId)).accepted)
    }

    @Test
    fun fatherFitzpatrickRemovesDespairForFourPlusAndCanSkipCombatByPrayer() {
        var st = solo("father_fitzpatrick", DowBoard.POLICE, dice = listOf(6, 6), despair = 1)
        st = withOther(st, "mike_cho", DowBoard.POLICE, despair = 2)
        val remove = use(st, ability(targetSurvivorId = allyId, dieIndex = 0))
        assertTrue(remove.errorMessage ?: "", remove.accepted)
        assertEquals(1, survivor(remove.state, allyId, bot1).despair)
        assertTrue(player(remove.state).dice.first { it.id == "debug_die_0" }.spent)
        val lowDice = DowDebugScenarios.withDice(st, p1, listOf(3))
        assertFalse(use(lowDice, ability(targetSurvivorId = allyId, dieIndex = 0)).accepted)

        var combat = solo("father_fitzpatrick", DowBoard.POLICE, dice = listOf(6))
        combat = withAlly(combat, "mike_cho", DowBoard.POLICE)
        combat = DowDebugScenarios.withLocation(combat, DowBoard.POLICE) { it.copy(zombies = 1) }
        val skipped = DowEngine.applyAction(
            combat,
            DowAction(senderId = p1, actionType = DowActionTypes.ATTACK_ZOMBIE, survivorId = allyId, dieIndex = 0),
            FixedRandom(intArrayOf(3)), // prayer = 4
        )
        assertTrue(skipped.errorMessage ?: "", skipped.accepted)
        assertEquals(1, skipped.state.locations.getValue(DowBoard.POLICE).zombies)
        assertTrue("Skipped combat does not spend the attack die", player(skipped.state).dice.none { it.spent })
        val fought = DowEngine.applyAction(
            combat,
            DowAction(senderId = p1, actionType = DowActionTypes.ATTACK_ZOMBIE, survivorId = allyId, dieIndex = 0),
            FixedRandom(intArrayOf(0, blankExposure)), // prayer = 1, then exposure blank
        )
        assertTrue(fought.errorMessage ?: "", fought.accepted)
        assertEquals(0, fought.state.locations.getValue(DowBoard.POLICE).zombies)
    }

    @Test
    fun fatimaMaktabiRhodesMovesTwiceAndCanBanishACardToAvoidExposure() {
        var st = solo("fatima_maktabi_rhodes", DowBoard.POLICE, hand = listOf(junkId), movedThisTurn = true)
        val reset = use(st, ability())
        assertTrue(reset.errorMessage ?: "", reset.accepted)
        assertFalse(survivor(reset.state).movedThisTurn)

        val safeMove = move(reset.state, DowBoard.HOSPITAL, cardIds = listOf(junkId))
        assertTrue(safeMove.errorMessage ?: "", safeMove.accepted)
        assertEquals(DowBoard.HOSPITAL, survivor(safeMove.state).locationId)
        assertFalse(junkId in player(safeMove.state).hand)
        assertTrue("Banish avoids exposure", safeMove.rolls.isEmpty())
        assertFalse("Banished card is not put into waste", junkId in safeMove.state.colony.waste)

        val normalMove = move(reset.state, DowBoard.HOSPITAL, cardIds = emptyList(), random = FixedRandom(intArrayOf(blankExposure)))
        assertTrue(normalMove.errorMessage ?: "", normalMove.accepted)
        assertEquals(1, normalMove.rolls.count { it.label == "Exposure" })
        val bogus = move(reset.state, DowBoard.HOSPITAL, cardIds = listOf(foodCardId))
        assertFalse(bogus.accepted)
    }

    @Test
    fun forestPlumSacrificesHimselfForMoraleWithoutDeathPenalty() {
        val st = solo("forest_plum", DowBoard.COLONY_ID, morale = 5)
        val out = use(st, ability())
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertTrue(survivor(out.state).isDead)
        assertEquals(6, out.state.colony.morale)
        assertFalse(use(out.state, ability()).accepted)
        val maxMorale = solo("forest_plum", DowBoard.COLONY_ID, morale = 10)
        assertFalse("Sacrificing Forest at max morale would be a no-op", use(maxMorale, ability()).accepted)
    }

    @Test
    fun fernandaSuarezSpendsTwoActionDiceOncePerGameForMorale() {
        val st = solo("fernanda_suarez", DowBoard.COLONY_ID, dice = listOf(1, 1, 5), morale = 5)
        val wrongCount = use(st, ability(dieIndices = listOf(0)))
        assertFalse(wrongCount.accepted)
        val out = use(st, ability(dieIndices = listOf(0, 1)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(6, out.state.colony.morale)
        assertEquals(1, player(out.state).dice.count { !it.spent })
        assertTrue(survivor(out.state).abilityUsedThisGame)
        // Reset the round: ability must remain spent for the whole game.
        val nextRound = DowEngine.rollActionDice(out.state, FixedRandom(intArrayOf(0, 4)))
        assertFalse(survivor(nextRound).abilityUsedThisRound)
        assertTrue(survivor(nextRound).abilityUsedThisGame)
        assertFalse(use(nextRound, ability(dieIndices = listOf(0, 1))).accepted)
    }

    @Test
    fun scottWheelerExchangesBulletForFoodOrFoodForBullet() {
        val st = neutral().let { n ->
            putP1(n, listOf(DowDebugScenarios.debugSurvivor("scott_wheeler", actorId, DowBoard.COLONY_ID, true)))
                .let { s -> s.copy(colony = s.colony.copy(bullets = 1, food = 1)) }
        }
        val bulletToFood = use(st, ability(optionIndex = 0))
        assertTrue(bulletToFood.errorMessage ?: "", bulletToFood.accepted)
        assertEquals(0, bulletToFood.state.colony.bullets)
        assertEquals(2, bulletToFood.state.colony.food)
        val foodState = st.copy(colony = st.colony.copy(bullets = 0, food = 1))
        val foodToBullet = use(foodState, ability(optionIndex = 1))
        assertTrue(foodToBullet.errorMessage ?: "", foodToBullet.accepted)
        assertEquals(1, foodToBullet.state.colony.bullets)
        assertEquals(0, foodToBullet.state.colony.food)
        val empty = st.copy(colony = st.colony.copy(bullets = 0, food = 0))
        assertFalse(use(empty, ability(optionIndex = 0)).accepted)
        assertFalse(use(empty, ability(optionIndex = 1)).accepted)
    }

    @Test
    fun lorettaClayAddsTwoFoodForAFourPlusDie() {
        val st = solo("loretta_clay", DowBoard.COLONY_ID, dice = listOf(4, 3), food = 0)
        val out = use(st, ability(dieIndex = 0))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(2, out.state.colony.food)
        assertTrue(player(out.state).dice.first { it.id == "debug_die_0" }.spent)
        assertFalse(use(DowDebugScenarios.withDice(st, p1, listOf(3)), ability(dieIndex = 0)).accepted)
    }

    @Test
    fun bernadetteWilsonRaisesUpToTwoDiceOnlyAsLeader() {
        val st = solo("bernadette_wilson", DowBoard.COLONY_ID, dice = listOf(2, 6, 4), isLeader = true)
        val out = use(st, ability(dieIndices = listOf(0, 2)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(listOf(3, 6, 5), player(out.state).dice.map { it.rank })
        assertTrue("Raising dice costs no action die", player(out.state).dice.none { it.spent })
        val notLeader = solo("bernadette_wilson", DowBoard.COLONY_ID, dice = listOf(2, 6), isLeader = false)
        assertFalse(use(notLeader, ability(dieIndices = listOf(0))).accepted)
        val maxDice = solo("bernadette_wilson", DowBoard.COLONY_ID, dice = listOf(6, 6), isLeader = true)
        assertFalse(use(maxDice, ability(dieIndices = listOf(0))).accepted)
    }

    @Test
    fun brianLeeIncreasesOneUnusedDieByOne() {
        val st = solo("brian_lee", DowBoard.COLONY_ID, dice = listOf(2, 6))
        val out = use(st, DowAction(actionType = DowActionTypes.USE_ABILITY, survivorId = actorId, dieId = "debug_die_0", autoPick = false))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(3, player(out.state).dice.first { it.id == "debug_die_0" }.rank)
        assertFalse(use(st, DowAction(actionType = DowActionTypes.USE_ABILITY, survivorId = actorId, dieId = "debug_die_1", autoPick = false)).accepted)
    }

    @Test
    fun jamesMeyersRerollsAnyNumberOfUnusedDiceAndKeepsSecondResult() {
        val st = solo("james_meyers", DowBoard.COLONY_ID, dice = listOf(1, 2, 6))
        val out = use(st, ability(dieIndices = listOf(0, 1)), FixedRandom(intArrayOf(4, 0)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        val dice = player(out.state).dice
        assertEquals(5, dice[0].rank)
        assertEquals(1, dice[1].rank)
        assertEquals(6, dice[2].rank)
        assertTrue(survivor(out.state).abilityUsedThisRound)
        assertFalse(use(out.state, ability(dieIndices = listOf(0))).accepted)
        // Rerolling a spent die is rejected.
        val spentState = out.state.copy(players = DowDebugScenarios.withPlayer(out.state, p1) { p ->
            p.copy(dice = p.dice.map { it.copy(spent = true) }, unusedDice = emptyList())
        }.players)
        assertFalse(use(spentState, ability(dieIndices = listOf(0))).accepted)
    }

    // ------------------------------------------------------------------
    // Remaining abilities, passive hooks and edge cases
    // ------------------------------------------------------------------

    @Test
    fun alfonsoOrtegaSpendsTwoFoodToFindAWeaponAndEquipItAtColony() {
        var st = solo("alfonso_ortega", DowBoard.COLONY_ID, hand = listOf(junkId), food = 3)
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(itemDeck = listOf(foodCardId, weaponId, junkId)) }
        val out = use(st, ability(locationId = DowBoard.POLICE, targetSurvivorId = actorId))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(1, out.state.colony.food)
        assertTrue(weaponId in survivor(out.state).equippedItemIds)
        assertFalse(weaponId in out.state.locations.getValue(DowBoard.POLICE).itemDeck)
        assertEquals(DowBoard.COLONY_ID, survivor(out.state).locationId)

        val noFood = st.copy(colony = st.colony.copy(food = 1))
        assertFalse(use(noFood, ability(locationId = DowBoard.POLICE)).accepted)
        val noWeaponState = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(itemDeck = listOf(foodCardId, junkId)) }
        val noWeapon = use(noWeaponState, ability(locationId = DowBoard.POLICE))
        assertTrue(noWeapon.errorMessage ?: "", noWeapon.accepted)
        assertEquals("Food is still spent", 1, noWeapon.state.colony.food)
        assertTrue(noWeapon.state.log.any { it.summary.contains("finds no weapon") })
    }

    @Test
    fun atticusSandersAddsThreeBulletsWhenEnteringPlay() {
        val refugeeId = DowContent.items.first { it.playEffect == DowPlayEffect.ADD_SURVIVOR }.id
        var st = solo("alexis_grey", DowBoard.COLONY_ID, hand = listOf(refugeeId))
        st = st.copy(
            survivorDeck = listOf("atticus_sanders"),
            survivorDiscard = emptyList(),
            colony = st.colony.copy(bullets = 0),
        )
        val out = DowEngine.applyAction(
            st,
            DowAction(senderId = p1, actionType = DowActionTypes.PLAY_ITEM, itemId = refugeeId, survivorId = actorId),
            FixedRandom(intArrayOf(0)),
        )
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertTrue(player(out.state).survivors.any { it.cardId == "atticus_sanders" })
        assertEquals(3, out.state.colony.bullets)
    }

    @Test
    fun brandonKaneCleansFiveWasteAndHasNoManualButton() {
        var st = solo("brandon_kane", DowBoard.COLONY_ID, dice = listOf(1))
        val junk = DowContent.items.filter { it.kind == DowItemKind.JUNK }.map { it.id }
        st = st.copy(colony = st.colony.copy(waste = List(6) { idx -> junk[idx % junk.size] }))
        val def = DowContent.survivorById("brandon_kane")!!
        assertFalse("Brandon's ability is a passive Clean Waste replacement", def.isManualAbility)
        val out = DowEngine.applyAction(
            st,
            DowAction(senderId = p1, actionType = DowActionTypes.CLEAN_WASTE, survivorId = actorId, dieIndex = 0, autoPick = false),
            FixedRandom(intArrayOf(0)),
        )
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(1, out.state.colony.waste.size)
        assertTrue(player(out.state).dice.first().spent)
    }

    @Test
    fun buddyDavisSurvivesThreeWoundsAndDiesOnTheFourth() {
        val st = solo("buddy_davis", DowBoard.POLICE, wounds = 2)
        assertEquals(4, survivor(st).woundLimit)
        val three = DowEngine.resolveExposure(st, p1, actorId, DowExposureCause.MOVE, FixedRandom(intArrayOf(woundExposure)))
        assertFalse("Three wounds do not kill Buddy", survivor(three.state).isDead)
        assertEquals(3, survivor(three.state).wounds)
        val four = DowEngine.resolveExposure(three.state, p1, actorId, DowExposureCause.MOVE, FixedRandom(intArrayOf(woundExposure)))
        assertTrue("Fourth wound kills Buddy", survivor(four.state).isDead)
    }

    @Test
    fun charlotteRossLooksAtAndTakesAChosenEnemyCard() {
        var st = solo("charlotte_ross", DowBoard.POLICE)
        st = withOther(st, hand = listOf(junkId, foodCardId, medicineId))
        val out = use(st, ability(targetPlayerId = bot1, itemId = foodCardId))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertTrue(foodCardId in player(out.state).hand)
        assertFalse(foodCardId in player(out.state, bot1).hand)
        assertEquals(listOf(junkId, medicineId), player(out.state, bot1).hand)
        assertTrue(out.state.log.any { it.privateToPlayerId == p1 && it.summary.contains("Charlotte Ross looks") && it.summary.contains("Canned Food") })
        assertFalse(use(out.state, ability(targetPlayerId = bot1)).accepted)

        val noHand = solo("charlotte_ross", DowBoard.POLICE)
        assertFalse(use(noHand, ability()).accepted)
    }

    @Test
    fun chloeLarousseRemovesUpToTwoNoiseAtHerLocationOnly() {
        var st = solo("chloe_larousse", DowBoard.POLICE)
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(noise = 3) }
        val out = use(st, ability())
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(1, out.state.locations.getValue(DowBoard.POLICE).noise)
        assertFalse(use(out.state, ability()).accepted)
        val colony = solo("chloe_larousse", DowBoard.COLONY_ID).let { s -> s.copy(colony = s.colony.copy(noise = 2)) }
        assertFalse("Chloe's non-colony ability cannot clean colony noise", use(colony, ability()).accepted)
    }

    @Test
    fun danicaWalkerCannotSearchWithZombiesAndAttacksWithoutExposure() {
        var searchState = solo("danica_walker", DowBoard.POLICE)
        searchState = DowDebugScenarios.withLocation(searchState, DowBoard.POLICE) { it.copy(itemDeck = realDeck, zombies = 1) }
        assertFalse(search(searchState, useBonus = false).accepted)
        val specialOnly = DowDebugScenarios.withLocation(searchState, DowBoard.POLICE) { it.copy(zombies = 0, specialZombies = 1) }
        assertFalse("Even special zombies block Danica's search", search(specialOnly, useBonus = false).accepted)
        val clean = DowDebugScenarios.withLocation(searchState, DowBoard.POLICE) { it.copy(zombies = 0, specialZombies = 0) }
        val searched = search(clean, useBonus = false)
        assertTrue(searched.errorMessage ?: "", searched.accepted)

        var attackState = solo("danica_walker", DowBoard.POLICE, dice = listOf(6))
        attackState = DowDebugScenarios.withLocation(attackState, DowBoard.POLICE) { it.copy(zombies = 1) }
        val attacked = DowEngine.applyAction(
            attackState,
            DowAction(senderId = p1, actionType = DowActionTypes.ATTACK_ZOMBIE, survivorId = actorId, dieIndex = 0),
            FixedRandom(intArrayOf(biteExposure)),
        )
        assertTrue(attacked.errorMessage ?: "", attacked.accepted)
        assertTrue(attacked.rolls.isEmpty())
        assertEquals(0, attacked.state.locations.getValue(DowBoard.POLICE).zombies)
    }

    @Test
    fun elijahJordanMovesAllNoiseFromHisLocationToAnotherLocationWithSpace() {
        var st = solo("elijah_jordan", DowBoard.POLICE)
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(noise = 3) }
        st = DowDebugScenarios.withLocation(st, DowBoard.HOSPITAL) { it.copy(noise = 0) }
        val out = use(st, ability(locationId = DowBoard.HOSPITAL))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(0, out.state.locations.getValue(DowBoard.POLICE).noise)
        assertEquals(3, out.state.locations.getValue(DowBoard.HOSPITAL).noise)
        assertFalse(use(out.state, ability(locationId = DowBoard.HOSPITAL)).accepted)

        var noRoom = st.copy(
            locations = st.locations.mapValues { (id, loc) ->
                if (id == DowBoard.POLICE) loc else loc.copy(noise = 1)
            },
        )
        assertFalse("Need a destination with room for all moved noise", use(noRoom, ability(locationId = DowBoard.HOSPITAL)).accepted)
    }

    @Test
    fun emmaHanTakesOnlyABookFromTopFourAndShufflesTheRestBack() {
        var st = solo("emma_han", DowBoard.POLICE)
        val deck = listOf(foodCardId, bookId, weaponId, junkId) + realDeck.filter { it !in listOf(foodCardId, bookId, weaponId, junkId) }
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(itemDeck = deck) }
        val out = use(st, ability(), FixedRandom(intArrayOf(0, 0, 0)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertTrue(bookId in player(out.state).hand)
        assertEquals(deck.size - 1, out.state.locations.getValue(DowBoard.POLICE).itemDeck.size)
        assertTrue(out.state.log.any { it.summary.contains("Emma Han") && it.summary.contains("reveal") })

        val noBookDeck = listOf(foodCardId, weaponId, junkId, medicineId)
        val noBookState = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(itemDeck = noBookDeck) }
        val noBook = use(noBookState, ability(), FixedRandom(intArrayOf(0, 0, 0)))
        assertTrue(noBook.errorMessage ?: "", noBook.accepted)
        assertTrue("No book means no card added", player(noBook.state).hand.isEmpty())
        assertEquals(noBookDeck.size, noBook.state.locations.getValue(DowBoard.POLICE).itemDeck.size)
    }

    @Test
    fun ericParkerGivesHisLocationSafeMovesToAllSurvivors() {
        var escort = solo("alexis_grey", DowBoard.POLICE)
        escort = withAlly(escort, "eric_parker", DowBoard.POLICE)
        val safe = move(escort, DowBoard.HOSPITAL)
        assertTrue(safe.errorMessage ?: "", safe.accepted)
        assertTrue("Moving from Eric's location rolls no exposure", safe.rolls.isEmpty())

        val alone = solo("alexis_grey", DowBoard.POLICE)
        val exposed = move(alone, DowBoard.HOSPITAL)
        assertTrue(exposed.errorMessage ?: "", exposed.accepted)
        assertEquals(1, exposed.rolls.count { it.label == "Exposure" })
    }

    @Test
    fun feliciaDayCountsAsNamedSurvivorsForCrossroadsChecks() {
        val airplane = DowContent.crossroadsById("airplane")!!
        val withFelicia = solo("felicia_day", DowBoard.COLONY_ID)
        val without = solo("mike_cho", DowBoard.COLONY_ID)
        val ctx = com.example.games.deadofwinter.engine.DowCrossroadsTriggerContext(
            triggerType = com.example.games.deadofwinter.model.DowTriggerType.MOVE,
            actionType = "MOVE",
            locationId = DowBoard.COLONY_ID,
        )
        val met = com.example.games.deadofwinter.engine.DowCrossroadsEngine.evaluateActionTrigger(withFelicia, airplane, ctx)
        val unmet = com.example.games.deadofwinter.engine.DowCrossroadsEngine.evaluateActionTrigger(without, airplane, ctx)
        assertTrue("Felicia counts as the absent pilot", met.matched)
        assertFalse("Without Felicia no pilot is in play", unmet.matched)
        val live = com.example.games.deadofwinter.engine.DowCrossroadsEngine.evaluateLiveBoardWatch(withFelicia, airplane)
        assertTrue(live.checks.any { it.labelEn.contains("Pilot") && it.met })
    }

    @Test
    fun gabrielDiazTakesOnlyAnOutsiderFromTopFourAndShufflesTheRest() {
        var st = solo("gabriel_diaz", DowBoard.POLICE)
        val deck = listOf(foodCardId, outsiderItemId, weaponId, junkId) + realDeck.filter { it !in listOf(foodCardId, outsiderItemId, weaponId, junkId) }
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(itemDeck = deck) }
        val out = use(st, ability(), FixedRandom(intArrayOf(0, 0, 0)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertTrue(outsiderItemId in player(out.state).hand)
        assertEquals(deck.size - 1, out.state.locations.getValue(DowBoard.POLICE).itemDeck.size)

        val noOutsider = listOf(foodCardId, weaponId, junkId, medicineId)
        val noOutState = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(itemDeck = noOutsider) }
        val none = use(noOutState, ability(), FixedRandom(intArrayOf(0, 0, 0)))
        assertTrue(none.errorMessage ?: "", none.accepted)
        assertTrue(player(none.state).hand.isEmpty())
    }

    @Test
    fun georgeColemanReturnsPlayedCardOnASixAsLeader() {
        val st = solo("george_coleman", DowBoard.COLONY_ID, hand = listOf(foodCardId), food = 0)
        val success = DowEngine.applyAction(
            st,
            DowAction(senderId = p1, actionType = DowActionTypes.PLAY_ITEM, itemId = foodCardId, survivorId = actorId),
            FixedRandom(intArrayOf(5)), // d6 = 6
        )
        assertTrue(success.errorMessage ?: "", success.accepted)
        assertEquals("Card effect still resolved", 2, success.state.colony.food)
        assertTrue("The played card returns to hand", foodCardId in player(success.state).hand)
        val fail = DowEngine.applyAction(
            st,
            DowAction(senderId = p1, actionType = DowActionTypes.PLAY_ITEM, itemId = foodCardId, survivorId = actorId),
            FixedRandom(intArrayOf(4)), // d6 = 5
        )
        assertTrue(fail.errorMessage ?: "", fail.accepted)
        assertFalse(foodCardId in player(fail.state).hand)
        val notLeader = solo("george_coleman", DowBoard.COLONY_ID, hand = listOf(foodCardId), isLeader = false)
        val noReturn = DowEngine.applyAction(
            notLeader,
            DowAction(senderId = p1, actionType = DowActionTypes.PLAY_ITEM, itemId = foodCardId, survivorId = actorId),
            FixedRandom(intArrayOf(5)),
        )
        assertFalse(foodCardId in player(noReturn.state).hand)
    }

    @Test
    fun gigglesMakesNoiseWhenAttackingAndSearching() {
        var attackState = solo("giggles", DowBoard.POLICE, dice = listOf(6))
        attackState = DowDebugScenarios.withLocation(attackState, DowBoard.POLICE) { it.copy(zombies = 1) }
        val attacked = DowEngine.applyAction(
            attackState,
            DowAction(senderId = p1, actionType = DowActionTypes.ATTACK_ZOMBIE, survivorId = actorId, dieIndex = 0),
            FixedRandom(intArrayOf(blankExposure)),
        )
        assertTrue(attacked.errorMessage ?: "", attacked.accepted)
        assertEquals(1, attacked.state.locations.getValue(DowBoard.POLICE).noise)

        var searchState = solo("giggles", DowBoard.POLICE, dice = listOf(6))
        searchState = DowDebugScenarios.withLocation(searchState, DowBoard.POLICE) { it.copy(itemDeck = realDeck) }
        val searched = search(searchState, useBonus = false)
        assertTrue(searched.errorMessage ?: "", searched.accepted)
        assertEquals(1, searched.state.locations.getValue(DowBoard.POLICE).noise)
    }

    @Test
    fun grayBeardTakesARandomCardFromAnotherHand() {
        var st = solo("gray_beard", DowBoard.POLICE)
        st = withOther(st, hand = listOf(junkId, foodCardId, medicineId))
        val out = use(st, ability(), FixedRandom(intArrayOf(1)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(1, player(out.state).hand.size)
        assertEquals(2, player(out.state, bot1).hand.size)
        assertTrue(player(out.state).hand.single() in listOf(junkId, foodCardId, medicineId))
        assertFalse(use(out.state, ability()).accepted)
    }

    @Test
    fun harmanBrooksConvertsFrostbiteToANormalWound() {
        val st = solo("harman_brooks", DowBoard.POLICE)
        val out = DowEngine.resolveExposure(st, p1, actorId, DowExposureCause.MOVE, FixedRandom(intArrayOf(frostbiteExposure)))
        assertEquals(1, survivor(out.state).wounds)
        assertEquals(0, survivor(out.state).frostbite)
    }

    @Test
    fun hawkWheelerMovesZombiesThenHimselfWithUnavoidableExposure() {
        var st = solo("hawk_wheeler", DowBoard.POLICE, movedThisTurn = false)
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(zombies = 2) }
        st = DowDebugScenarios.withLocation(st, DowBoard.HOSPITAL) { it.copy(zombies = 0) }
        val out = use(st, ability(locationId = DowBoard.POLICE, destinationId = DowBoard.HOSPITAL), FixedRandom(intArrayOf(blankExposure)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(0, out.state.locations.getValue(DowBoard.POLICE).zombies)
        assertEquals(2, out.state.locations.getValue(DowBoard.HOSPITAL).zombies)
        assertEquals(DowBoard.HOSPITAL, survivor(out.state).locationId)
        assertTrue(survivor(out.state).movedThisTurn)
        assertEquals(1, out.rolls.count { it.label == "Exposure" })

        val noDest = st.copy(
            locations = st.locations.mapValues { (id, loc) ->
                if (id == DowBoard.POLICE) loc else loc.copy(zombies = 3)
            },
        )
        assertFalse("Hawk needs another location with entrance room", use(noDest, ability(locationId = DowBoard.POLICE)).accepted)
    }

    @Test
    fun honiahakaVoteCountsTwiceWithTwoHelplessAtColony() {
        val voteCard = DowContent.crossroads.first { it.vote && it.options.size >= 2 }
        fun prep(withHelpless: Boolean): com.example.games.deadofwinter.model.DowGameState {
            var st = solo("honiahaka", DowBoard.COLONY_ID)
            st = withOther(st, "mike_cho", DowBoard.COLONY_ID, survivorId = "b1_sv")
            st = DowDebugScenarios.withPlayer(st, bot2) { p ->
                p.copy(
                    isEliminated = false,
                    hand = emptyList(),
                    survivors = listOf(DowDebugScenarios.debugSurvivor("mike_cho", "b2_sv", DowBoard.COLONY_ID, true)),
                )
            }
            st = if (withHelpless) {
                st.copy(
                    colony = st.colony.copy(
                        helpless = 2,
                        helplessPeople = listOf(
                            DowHelplessState("h1", "Ada", "آدا", 1, 1, status = "IN_CARE"),
                            DowHelplessState("h2", "Ben", "بن", 2, 1, status = "IN_CARE"),
                        ),
                    ),
                )
            } else {
                st.copy(colony = st.colony.copy(helpless = 0, helplessPeople = emptyList()))
            }
            return st.copy(
                activeCrossroads = DowActiveCrossroads(
                    cardId = voteCard.id,
                    playerId = p1,
                    triggeredByAction = "TEST",
                    waitingFor = listOf(p1, bot1, bot2),
                ),
            )
        }
        fun castAll(st: com.example.games.deadofwinter.model.DowGameState): com.example.games.deadofwinter.model.DowGameState {
            var cur = st
            listOf(p1 to 0, bot1 to 1, bot2 to 1).forEach { (voter, option) ->
                val out = DowEngine.applyAction(
                    cur,
                    DowAction(senderId = voter, actionType = DowActionTypes.RESOLVE_CROSSROADS, optionIndex = option),
                    FixedRandom(intArrayOf(0)),
                )
                assertTrue(out.errorMessage ?: "", out.accepted)
                cur = out.state
            }
            return cur
        }
        val weighted = castAll(prep(true))
        assertEquals("Weighted tie goes to first player's option", 0, weighted.crossroadsHistory.last().optionIndex)
        val normal = castAll(prep(false))
        assertEquals("Normal votes choose majority option", 1, normal.crossroadsHistory.last().optionIndex)
    }

    @Test
    fun hugoValentineTreatsMoveWoundsAndFrostbiteAsBlankButNotBites() {
        val st = solo("hugo_valentine", DowBoard.POLICE)
        val wound = DowEngine.resolveExposure(st, p1, actorId, DowExposureCause.MOVE, FixedRandom(intArrayOf(woundExposure)))
        assertEquals(0, survivor(wound.state).totalWounds())
        val frost = DowEngine.resolveExposure(st, p1, actorId, DowExposureCause.MOVE, FixedRandom(intArrayOf(frostbiteExposure)))
        assertEquals(0, survivor(frost.state).totalWounds())
        val attackWound = DowEngine.resolveExposure(st, p1, actorId, DowExposureCause.ATTACK_ZOMBIE, FixedRandom(intArrayOf(woundExposure)))
        assertEquals("Hugo's override only applies to MOVE", 1, survivor(attackWound.state).wounds)
        val bite = DowEngine.resolveExposure(st, p1, actorId, DowExposureCause.MOVE, FixedRandom(intArrayOf(biteExposure)))
        assertTrue(survivor(bite.state).isDead)
    }

    @Test
    fun jamieGilmourLooksAtHandsOfPlayersSharingHisLocation() {
        var st = solo("jamie_gilmour", DowBoard.POLICE)
        st = withOther(st, "mike_cho", DowBoard.POLICE, hand = listOf(junkId, foodCardId))
        st = DowDebugScenarios.withPlayer(st, bot2) { p ->
            p.copy(
                isEliminated = false,
                hand = listOf(medicineId),
                survivors = listOf(DowDebugScenarios.debugSurvivor("mike_cho", "b2_sv", DowBoard.COLONY_ID, true)),
            )
        }
        val out = use(st, ability())
        assertTrue(out.errorMessage ?: "", out.accepted)
        val privateLogs = out.state.log.filter { it.privateToPlayerId == p1 && it.summary.contains("Jamie Gilmour looks") }
        assertEquals(1, privateLogs.size)
        assertTrue(privateLogs.single().summary.contains("Bag of Cans") || privateLogs.single().summary.contains("Canned Food"))
        assertFalse(privateLogs.single().summary.contains("Quiet Bot"))

        val nobodyShared = solo("jamie_gilmour", DowBoard.POLICE)
        nobodyShared.let { s ->
            val other = DowDebugScenarios.withPlayer(s, bot1) { p ->
                p.copy(isEliminated = false, hand = listOf(junkId), survivors = listOf(DowDebugScenarios.debugSurvivor("mike_cho", "b1_sv", DowBoard.COLONY_ID, true)))
            }
            assertFalse(use(other, ability()).accepted)
        }
    }

    @Test
    fun kdJamesUsesMedicineToForceABiteRerollAfterAttackOrMoveIntoHisLocation() {
        var st = solo("alexis_grey", DowBoard.POLICE, hand = listOf(medicineId))
        st = withAlly(st, "kd_james", DowBoard.POLICE)
        val out = DowEngine.resolveExposure(st, p1, actorId, DowExposureCause.ATTACK_ZOMBIE, FixedRandom(intArrayOf(biteExposure, blankExposure)))
        assertFalse("Reroll blank saves the survivor", survivor(out.state).isDead)
        assertFalse("Medicine was played without its effect", medicineId in player(out.state).hand)
        assertEquals(2, out.rolls.size)
        assertTrue(out.state.log.any { it.summary.contains("KD James immediately plays") })

        val noMedicine = solo("alexis_grey", DowBoard.POLICE)
        val noMedState = withAlly(noMedicine, "kd_james", DowBoard.POLICE)
        val killed = DowEngine.resolveExposure(noMedState, p1, actorId, DowExposureCause.ATTACK_ZOMBIE, FixedRandom(intArrayOf(biteExposure)))
        assertTrue(survivor(killed.state).isDead)
        val otherCause = DowEngine.resolveExposure(st, p1, actorId, DowExposureCause.SEARCH_RAXXON, FixedRandom(intArrayOf(biteExposure)))
        assertTrue("KD only triggers on attack or move", survivor(otherCause.state).isDead)
        assertTrue(medicineId in player(otherCause.state).hand)
    }

    @Test
    fun kodiakColbyExcludedFromFoodAndZombieCountsAndCannotUseNoise() {
        val kodiakGroup = neutral().let { n ->
            putP1(
                n,
                listOf(
                    DowDebugScenarios.debugSurvivor("kodiak_colby", actorId, DowBoard.COLONY_ID, true),
                    DowDebugScenarios.debugSurvivor("mike_cho", allyId, DowBoard.COLONY_ID),
                    DowDebugScenarios.debugSurvivor("alexis_grey", "third", DowBoard.COLONY_ID),
                ),
            )
        }
        val normalGroup = neutral().let { n ->
            putP1(
                n,
                listOf(
                    DowDebugScenarios.debugSurvivor("mike_cho", actorId, DowBoard.COLONY_ID, true),
                    DowDebugScenarios.debugSurvivor("alexis_grey", allyId, DowBoard.COLONY_ID),
                    DowDebugScenarios.debugSurvivor("arthur_thurston", "third", DowBoard.COLONY_ID),
                ),
            )
        }
        assertEquals(1, DowEngine.requiredFood(kodiakGroup))
        assertEquals(2, DowEngine.requiredFood(normalGroup))

        val kodiakPhase = kodiakGroup.copy(
            phase = DowPhase.COLONY_PHASE.name,
            colony = kodiakGroup.colony.copy(food = 20),
            players = kodiakGroup.players.map { p ->
                if (p.id == p1) p.copy(survivors = p.survivors.take(1)) else p
            },
        )
        val normalPhase = normalGroup.copy(
            phase = DowPhase.COLONY_PHASE.name,
            colony = normalGroup.colony.copy(food = 20),
            players = normalGroup.players.map { p ->
                if (p.id == p1) p.copy(survivors = p.survivors.take(1)) else p
            },
        )
        val kodiakOut = DowEngine.applyAction(kodiakPhase, DowAction(senderId = p1, actionType = DowActionTypes.RESOLVE_COLONY_PHASE), FixedRandom(intArrayOf(0)))
        val normalOut = DowEngine.applyAction(normalPhase, DowAction(senderId = p1, actionType = DowActionTypes.RESOLVE_COLONY_PHASE), FixedRandom(intArrayOf(0)))
        assertEquals(0, kodiakOut.colonyReport!!.colonyZombiesAdded)
        assertEquals(1, normalOut.colonyReport!!.colonyZombiesAdded)

        var searchState = solo("kodiak_colby", DowBoard.POLICE)
        searchState = DowDebugScenarios.withLocation(searchState, DowBoard.POLICE) { it.copy(itemDeck = realDeck) }
        val started = search(searchState, useBonus = false)
        assertTrue(started.errorMessage ?: "", started.accepted)
        val noise = DowEngine.applyAction(
            started.state,
            DowAction(senderId = p1, actionType = DowActionTypes.REPEAT_SEARCH, survivorId = actorId),
        )
        assertFalse(noise.accepted)
        assertTrue(noise.errorMessage.orEmpty().contains("Kodiak"))
    }

    @Test
    fun kumarSenCanPreventOneMoraleLossPerRoundOnFourPlus() {
        val goodSeed = (1L..500L).first { DowRng(it).nextInt(1, 7) >= 4 }
        val badSeed = (1L..500L).first { DowRng(it).nextInt(1, 7) < 4 }
        fun phaseState(seed: Long, useRound: Boolean = false) = neutral(seed).let { n ->
            val kumar = DowDebugScenarios.debugSurvivor("kumar_sen", actorId, DowBoard.COLONY_ID, true)
                .copy(abilityUsedThisRound = useRound)
            putP1(n, listOf(kumar), food = 0, morale = 6).copy(
                phase = DowPhase.COLONY_PHASE.name,
                rng = DowRngState(seed = seed, draws = 0L),
            )
        }
        val prevented = DowEngine.applyAction(
            phaseState(goodSeed),
            DowAction(senderId = p1, actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
            FixedRandom(intArrayOf(0)),
        )
        assertTrue(prevented.errorMessage ?: "", prevented.accepted)
        assertEquals("Kumar prevents the starvation morale loss", 6, prevented.state.colony.morale)
        assertTrue(prevented.state.log.any { it.summary.contains("Kumar Sen prevents") })

        val failed = DowEngine.applyAction(
            phaseState(badSeed),
            DowAction(senderId = p1, actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
            FixedRandom(intArrayOf(0)),
        )
        assertTrue(failed.errorMessage ?: "", failed.accepted)
        assertEquals(5, failed.state.colony.morale)

        val alreadyUsed = DowEngine.applyAction(
            phaseState(goodSeed, useRound = true),
            DowAction(senderId = p1, actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
            FixedRandom(intArrayOf(0)),
        )
        assertEquals(5, alreadyUsed.state.colony.morale)
    }

    @Test
    fun marcusJohnsonHasTwoCombatStrengthAndLogsItInCombat() {
        var st = solo("marcus_johnson", DowBoard.POLICE, dice = listOf(6))
        assertEquals(2, DowEngine.combatStrength(st, player(st), survivor(st)))
        val other = solo("mike_cho", DowBoard.POLICE, dice = listOf(6))
        assertEquals(1, DowEngine.combatStrength(other, player(other), survivor(other)))
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(zombies = 1) }
        val out = DowEngine.applyAction(
            st,
            DowAction(senderId = p1, actionType = DowActionTypes.ATTACK_ZOMBIE, survivorId = actorId, dieIndex = 0),
            FixedRandom(intArrayOf(blankExposure)),
        )
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertTrue(out.state.log.any { it.summary.contains("Marcus Johnson adds +2 combat strength") })
    }

    @Test
    fun melissaGuptaPlacesOneAdvancementTokenOnAnImprovement() {
        val improvementId = DowContent.improvements.first().id
        val st = neutral().let { n ->
            putP1(n, listOf(DowDebugScenarios.debugSurvivor("melissa_gupta", actorId, DowBoard.COLONY_ID, true)))
                .let { s ->
                    s.copy(
                        colony = s.colony.copy(
                            improvements = listOf(com.example.games.deadofwinter.model.DowImprovementState(improvementId, advancement = 0)),
                        ),
                    )
                }
        }
        val out = use(st, ability())
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(1, out.state.colony.improvements.first().advancement)
        assertFalse(use(out.state, ability()).accepted)
        val done = st.copy(colony = st.colony.copy(improvements = listOf(com.example.games.deadofwinter.model.DowImprovementState(improvementId, advancement = 3, completed = true))))
        assertFalse(use(done, ability()).accepted)
    }

    @Test
    fun merylWolfeShufflesCrisisContributionsAndTakesOneCardToHand() {
        var st = solo("meryl_wolfe", DowBoard.POLICE)
        st = st.copy(
            crisisContributions = listOf(
                com.example.games.deadofwinter.model.DowCrisisContribution(p1, listOf(junkId, foodCardId)),
                com.example.games.deadofwinter.model.DowCrisisContribution(bot1, listOf(medicineId)),
            ),
        )
        val out = use(st, ability(itemId = medicineId), FixedRandom(intArrayOf(0)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertTrue(medicineId in player(out.state).hand)
        assertTrue(out.state.crisisContributions.none { medicineId in it.itemIds })
        assertTrue(out.state.log.any { it.privateToPlayerId == p1 && it.summary.contains("Meryl Wolfe") })
        val empty = st.copy(crisisContributions = emptyList())
        assertFalse(use(empty, ability()).accepted)
    }

    @Test
    fun mikeChoAttacksWithoutExposure() {
        var st = solo("mike_cho", DowBoard.POLICE, dice = listOf(6))
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(zombies = 1) }
        val out = DowEngine.applyAction(
            st,
            DowAction(senderId = p1, actionType = DowActionTypes.ATTACK_ZOMBIE, survivorId = actorId, dieIndex = 0),
            FixedRandom(intArrayOf(biteExposure)),
        )
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertTrue(out.rolls.isEmpty())
        assertEquals(0, out.state.locations.getValue(DowBoard.POLICE).zombies)
        assertFalse("Mike's attack safety is passive, not a manual ability", use(st, ability()).accepted)
    }

    @Test
    fun nadiaRiversRollsADieAfterActionDiceAndLetsPlayersRaiseALowDie() {
        var st = solo("nadia_rivers", DowBoard.COLONY_ID)
        st = withOther(st, "mike_cho", DowBoard.COLONY_ID, survivorId = "b1_sv")
        // Four action dice (2 per living player) roll 1s; Nadia's next roll is a 4.
        val rolled = DowEngine.rollActionDice(st, FixedRandom(intArrayOf(0, 0, 0, 0, 3)))
        val p1Dice = player(rolled).dice.map { it.rank }
        val b1Dice = player(rolled, bot1).dice.map { it.rank }
        assertTrue(p1Dice.any { it == 4 } && p1Dice.any { it == 1 })
        assertTrue(b1Dice.any { it == 4 } && b1Dice.any { it == 1 })
        assertTrue(rolled.log.any { it.summary.contains("Nadia Rivers' ability rolls 4") })

        val exiledOwner = DowDebugScenarios.withPlayer(st, p1) { it.copy(isExiled = true) }
        val restricted = DowEngine.rollActionDice(exiledOwner, FixedRandom(intArrayOf(0, 0, 0, 0, 3)))
        assertTrue("Exiled Nadia only helps her controller", player(restricted).dice.any { it.rank == 4 })
        assertFalse("Other player does not receive exiled Nadia's die", player(restricted, bot1).dice.any { it.rank == 4 })
    }

    @Test
    fun oscarRiosReturnsFuelOnThreePlusWhenLeader() {
        val st = solo("oscar_rios", DowBoard.POLICE, hand = listOf(fuelId), isLeader = true)
        val out = DowEngine.applyAction(
            st,
            DowAction(senderId = p1, actionType = DowActionTypes.MOVE, survivorId = actorId, destinationId = DowBoard.HOSPITAL, itemId = fuelId),
            FixedRandom(intArrayOf(2)), // d6 = 3
        )
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(DowBoard.HOSPITAL, survivor(out.state).locationId)
        assertTrue("Fuel card returns to hand", fuelId in player(out.state).hand)
        val notLeader = solo("oscar_rios", DowBoard.POLICE, hand = listOf(fuelId), isLeader = false)
        val noReturn = DowEngine.applyAction(
            notLeader,
            DowAction(senderId = p1, actionType = DowActionTypes.MOVE, survivorId = actorId, destinationId = DowBoard.HOSPITAL, itemId = fuelId),
            FixedRandom(intArrayOf(2)),
        )
        assertFalse(fuelId in player(noReturn.state).hand)
    }

    @Test
    fun robertaPlumExchangesJunkForAnEquippedItemFromAnotherPlayer() {
        var st = solo("roberta_plum", DowBoard.COLONY_ID, hand = listOf(junkId))
        st = withOther(st, "mike_cho", DowBoard.COLONY_ID, equipped = listOf(weaponId))
        val out = use(st, ability(targetPlayerId = bot1))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertFalse(junkId in player(out.state).hand)
        assertTrue(junkId in player(out.state, bot1).hand)
        assertTrue(weaponId in survivor(out.state).equippedItemIds)
        assertTrue(survivor(out.state, allyId, bot1).equippedItemIds.isEmpty())
        assertFalse(use(out.state, ability(targetPlayerId = bot1)).accepted)
        val noJunk = st.copy(players = DowDebugScenarios.withPlayer(st, p1) { it.copy(hand = emptyList()) }.players)
        assertFalse(use(noJunk, ability(targetPlayerId = bot1)).accepted)
    }

    @Test
    fun roccoBelliniReducesColonyZombiesByTwoWithAHelplessSurvivor() {
        fun phaseState(cardIds: List<String>): com.example.games.deadofwinter.model.DowGameState {
            val survivors = cardIds.mapIndexed { idx, id ->
                DowDebugScenarios.debugSurvivor(id, if (idx == 0) actorId else "rocco_$idx", DowBoard.COLONY_ID, isLeader = idx == 0)
            }
            var st = putP1(neutral(), survivors, food = 20)
            st = st.copy(
                phase = DowPhase.COLONY_PHASE.name,
                colony = st.colony.copy(
                    helpless = 1,
                    helplessPeople = listOf(DowHelplessState("h1", "Ada", "آدا", 1, 1, status = "IN_CARE")),
                ),
            )
            return st
        }
        val withRocco = phaseState(listOf("rocco_bellini", "mike_cho", "alexis_grey", "arthur_thurston"))
        val without = phaseState(listOf("carla_thompson", "mike_cho", "alexis_grey", "arthur_thurston"))
        val rOut = DowEngine.applyAction(withRocco, DowAction(senderId = p1, actionType = DowActionTypes.RESOLVE_COLONY_PHASE), FixedRandom(intArrayOf(0)))
        val nOut = DowEngine.applyAction(without, DowAction(senderId = p1, actionType = DowActionTypes.RESOLVE_COLONY_PHASE), FixedRandom(intArrayOf(0)))
        assertTrue(rOut.errorMessage ?: "", rOut.accepted)
        assertEquals(1, rOut.colonyReport!!.colonyZombiesAdded)
        assertEquals(3, nOut.colonyReport!!.colonyZombiesAdded)
    }

    @Test
    fun rodMillerMovesWithoutExposure() {
        val st = solo("rod_miller", DowBoard.POLICE)
        val out = move(st, DowBoard.HOSPITAL)
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(DowBoard.HOSPITAL, survivor(out.state).locationId)
        assertTrue(out.rolls.isEmpty())
    }

    @Test
    fun rodneySmithMovesTwiceCostsExtraFoodAndCanApprehendAZombie() {
        val resetSt = solo("rodney_smith", DowBoard.POLICE, movedThisTurn = true)
        val reset = use(resetSt, ability())
        assertTrue(reset.errorMessage ?: "", reset.accepted)
        assertFalse(survivor(reset.state).movedThisTurn)
        val moved = move(reset.state, DowBoard.HOSPITAL)
        assertTrue(moved.errorMessage ?: "", moved.accepted)
        assertTrue("Rodney never rolls exposure when moving", moved.rolls.isEmpty())

        val foodState = solo("rodney_smith", DowBoard.COLONY_ID)
        assertEquals(2, DowEngine.requiredFood(foodState))
        val plainFood = solo("mike_cho", DowBoard.COLONY_ID)
        assertEquals(1, DowEngine.requiredFood(plainFood))

        var apprehend = solo("rodney_smith", DowBoard.POLICE, dice = listOf(6))
        apprehend = DowDebugScenarios.withLocation(apprehend, DowBoard.POLICE) { it.copy(zombies = 1) }
        val out = use(apprehend, ability(optionIndex = 1), FixedRandom(intArrayOf(blankExposure)))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(0, out.state.locations.getValue(DowBoard.POLICE).zombies)
        assertEquals(2, out.rolls.count { it.label == "Exposure" })
        assertTrue(player(out.state).dice.first().spent)
    }

    @Test
    fun rohanPatilRerollsAWoundedDieAndIgnoresDespair() {
        val st = solo("rohan_patil", DowBoard.POLICE, dice = listOf(2, 6))
        val out = DowEngine.resolveExposure(st, p1, actorId, DowExposureCause.MOVE, FixedRandom(intArrayOf(woundExposure, 5)))
        assertEquals(1, survivor(out.state).wounds)
        assertEquals(listOf(6, 6), player(out.state).dice.map { it.rank })
        assertTrue(out.state.log.any { it.summary.contains("Rohan Patil is wounded") })

        val sabotage = DowContent.crisisById("sabotage")!!
        val despairState = solo("rohan_patil", DowBoard.COLONY_ID).let { s ->
            s.copy(
                phase = DowPhase.COLONY_PHASE.name,
                currentCrisisId = sabotage.id,
                crisisContributions = emptyList(),
                colony = s.colony.copy(food = 20, morale = 6),
            )
        }
        val resolved = DowEngine.applyAction(despairState, DowAction(senderId = p1, actionType = DowActionTypes.RESOLVE_COLONY_PHASE), FixedRandom(intArrayOf(0)))
        assertTrue(resolved.errorMessage ?: "", resolved.accepted)
        assertEquals(0, survivor(resolved.state).despair)
        assertTrue(resolved.state.log.any { it.summary.contains("Rohan Patil ignores the despair") })
    }

    @Test
    fun sophieRobinsonPeeksTopCardOfChosenLocationAndLeavesItThere() {
        var st = solo("sophie_robinson", DowBoard.COLONY_ID)
        val deck = listOf(foodCardId, bookId, weaponId)
        st = DowDebugScenarios.withLocation(st, DowBoard.POLICE) { it.copy(itemDeck = deck) }
        val sophieAction = DowAction(
            senderId = p1,
            actionType = DowActionTypes.USE_ABILITY,
            survivorId = actorId,
            locationId = DowBoard.POLICE,
            autoPick = false,
        )
        val out = DowEngine.applyAction(st, sophieAction, Random(7))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals("Deck order is untouched", deck, out.state.locations.getValue(DowBoard.POLICE).itemDeck)
        assertTrue("Nothing moves into hand", player(out.state).hand.isEmpty())
        assertTrue(survivor(out.state).abilityUsedThisRound)
        val topName = DowContent.itemById(foodCardId)!!.name
        assertTrue(out.state.log.any { it.privateToPlayerId == p1 && it.summary.contains(topName) })
        assertTrue(out.state.log.any { it.summary.contains("Sophie Robinson") && it.summary.contains("top card") })
        val story = DowActionFeedback.storyFor(1L, st, out.state, sophieAction, out, p1)
        assertNotNull(story)
        assertTrue("Story popup must surface the peeked card name", story!!.detailEn.contains(topName))
        assertFalse("Once per round", use(out.state, ability(locationId = DowBoard.POLICE)).accepted)

        val empty = st.copy(locations = st.locations.mapValues { (_, loc) -> loc.copy(itemDeck = emptyList()) })
        assertFalse("No location deck means no effect", use(empty, ability(locationId = DowBoard.POLICE)).accepted)
    }

    @Test
    fun sparkyTurnsBiteIntoWoundAndIsIgnoredBySpread() {
        val st = solo("sparky", DowBoard.POLICE)
        val out = DowEngine.resolveExposure(st, p1, actorId, DowExposureCause.MOVE, FixedRandom(intArrayOf(biteExposure)))
        assertFalse(survivor(out.state).isDead)
        assertEquals(1, survivor(out.state).wounds)
        assertEquals(0, survivor(out.state).frostbite)
        assertNull(out.state.pendingBite)
        assertFalse(DowEngine.canReceiveSpreadBite(survivor(st)))
    }

    @Test
    fun taliaJonesPeeksAndReordersTopTwoCrisisCards() {
        val crisisDeck = DowContent.crises.take(3).map { it.id }
        val st = solo("talia_jones", DowBoard.COLONY_ID).let { it.copy(crisisDeck = crisisDeck) }
        val out = use(st, ability(optionIndex = 1))
        assertTrue(out.errorMessage ?: "", out.accepted)
        assertEquals(listOf(crisisDeck[1], crisisDeck[0], crisisDeck[2]), out.state.crisisDeck)
        assertEquals(listOf(crisisDeck[1], crisisDeck[0]), player(out.state).privateIntel)
        assertTrue(out.state.log.any { it.privateToPlayerId == p1 && it.summary.contains("Crisis deck") })
        assertFalse(use(out.state, ability(optionIndex = 1)).accepted)
        val keepOrder = use(st, ability(optionIndex = 0))
        assertTrue(keepOrder.errorMessage ?: "", keepOrder.accepted)
        assertEquals(crisisDeck, keepOrder.state.crisisDeck)
        val empty = st.copy(crisisDeck = emptyList())
        assertFalse(use(empty, ability()).accepted)
    }
}
