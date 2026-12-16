package com.example.games.risk

import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.preparation.GamePreparationEngine
import com.example.core.preparation.GamePreparationState
import com.example.core.preparation.PreparationPhase
import com.example.core.registry.GameCatalog
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Regression coverage for the color draft logic:
 * - Any unchosen color is selectable, even when it is a waiting commander's current lobby color.
 * - Taking a waiting commander's color swaps the two colors immediately, and the color's dealt
 *   territory distribution moves with it, so the map's colored regions never change.
 * - Footer/roster order follows first player to last player from the first pick onward.
 */
class RiskPreparationDraftColorLockTest {

    private fun territoryColorsByPosition(board: RiskGameState): Map<String, Int?> =
        board.territories.mapValues { (_, territory) ->
            territory.ownerId?.let { board.playerById(it)?.colorIndex }
        }

    private fun colorTerritoryCounts(board: RiskGameState): Map<Int, Int> =
        board.territories.values.groupingBy { board.playerById(it.ownerId)!!.colorIndex }.eachCount()

    private fun sixCommanderSeats(): List<LobbySeat> = listOf(
        LobbySeat("p1", "Commander", 0, ready = true, host = true, avatarId = 0, isBot = false),
        LobbySeat("p2", "General Vance", 1, ready = true, host = false, avatarId = 1, isBot = false),
        LobbySeat("p3", "Marshal Aria", 2, ready = true, host = false, avatarId = 2, isBot = false),
        LobbySeat("p4", "General Nova", 3, ready = true, host = false, avatarId = 3, isBot = false),
        LobbySeat("p5", "Colonel Raine", 4, ready = true, host = false, avatarId = 4, isBot = false),
        LobbySeat("p6", "Field Marshal", 5, ready = true, host = false, avatarId = 5, isBot = false),
    )

    private fun draftToColorDraft(
        prep: GamePreparationState,
        rolls: List<Pair<String, Int>>,
    ): GamePreparationState {
        var cur = prep
        for ((seatId, roll) in rolls) {
            cur = GamePreparationEngine.rollDie(cur, seatId, forcedRoll = roll).getOrThrow()
        }
        assertEquals(PreparationPhase.COLOR_DRAFT, cur.phaseEnum())
        return cur
    }

    @Test
    fun chosenColorsLockToTheirPickerAndNeverChangeAfterLaterPicks() {
        val seatList = sixCommanderSeats()
        var board = RiskEngine.createNewMatch(
            seats = seatList,
            mode = GameMode.PASS_AND_PLAY,
            random = Random(77),
        )
        val colorMapBefore = territoryColorsByPosition(board)
        val colorCountsBefore = colorTerritoryCounts(board)
        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seatList,
        )
        // Pick order: Raine #1, Commander #2, Nova #3, Field Marshal #4, Vance #5, Aria #6.
        prep = draftToColorDraft(
            prep,
            listOf("p5" to 6, "p1" to 5, "p4" to 4, "p6" to 3, "p2" to 2, "p3" to 1),
        )

        // Raine drafts Plum (own lobby color).
        prep = GamePreparationEngine.pickColor(prep, "p5", 4).getOrThrow()
        board = RiskEngine.applyPreparationUpdate(board, prep)
        assertEquals(4, board.playerById("p5")!!.colorIndex)

        // Commander drafts Jade — Vance's current lobby color. The two colors swap immediately,
        // and Jade's dealt territory set moves with the color to Commander, while Vance takes
        // Crimson's territory set. The colored territory regions stay exactly where they were.
        assertTrue(prep.isColorSelectableBy("p1", 1))
        prep = GamePreparationEngine.pickColor(prep, "p1", 1).getOrThrow()
        board = RiskEngine.applyPreparationUpdate(board, prep)
        assertEquals(1, board.playerById("p1")!!.colorIndex)
        assertEquals(0, board.playerById("p2")!!.colorIndex)
        assertEquals(2, board.playerById("p3")!!.colorIndex)
        assertEquals(3, board.playerById("p4")!!.colorIndex)
        assertEquals(4, board.playerById("p5")!!.colorIndex)
        assertEquals(5, board.playerById("p6")!!.colorIndex)
        assertEquals(6, board.players.map { it.colorIndex }.toSet().size)
        assertEquals(0, prep.seatById("p2")!!.initialColorIndex)
        // Footer/roster order already follows first player -> last player during the draft.
        assertEquals(
            prep.seatsInPickOrder().map { it.seatId }.reversed(),
            board.players.map { it.id },
        )
        assertEquals(colorMapBefore, territoryColorsByPosition(board))
        assertEquals(colorCountsBefore, colorTerritoryCounts(board))
        // Commander now owns exactly the territory set that was dealt to the Jade color.
        assertEquals(
            board.territories.values.filter { it.ownerId == "p1" }.map { it.territoryId }.toSet(),
            board.territories.values.filter { board.playerById(it.ownerId)!!.colorIndex == 1 }
                .map { it.territoryId }.toSet(),
        )

        val chosenBySeat = linkedMapOf("p5" to 4, "p1" to 1)
        val remainingPicks = listOf("p4" to 3, "p6" to 5, "p2" to 0, "p3" to 2)
        for ((seatId, colorIndex) in remainingPicks) {
            prep = GamePreparationEngine.pickColor(prep, seatId, colorIndex).getOrThrow()
            chosenBySeat[seatId] = colorIndex
            board = RiskEngine.applyPreparationUpdate(board, prep)
            for ((chosenSeat, chosenColor) in chosenBySeat) {
                assertEquals(
                    "Chosen color for $chosenSeat changed after ${seatId}'s pick",
                    chosenColor,
                    board.playerById(chosenSeat)!!.colorIndex,
                )
            }
            prep.seats.filter { it.chosenColorIndex == null }.forEach { waiting ->
                assertEquals(
                    "Waiting commander ${waiting.seatId} was recolored before their turn",
                    waiting.initialColorIndex,
                    board.playerById(waiting.seatId)!!.colorIndex,
                )
            }
            assertEquals(
                "Map color regions shifted after ${seatId}'s pick",
                colorMapBefore,
                territoryColorsByPosition(board),
            )
        }

        assertEquals(PreparationPhase.ORDER_REVEAL, prep.phaseEnum())
        assertEquals(chosenBySeat, prep.seats.associate { it.seatId to it.chosenColorIndex!! })
        assertEquals(6, board.players.map { it.colorIndex }.toSet().size)
        assertEquals(colorMapBefore, territoryColorsByPosition(board))

        // Order reveal previews the final turn order (reverse of pick order).
        assertEquals(listOf("p3", "p2", "p6", "p4", "p1", "p5"), board.players.map { it.id })
        assertEquals(listOf(2, 0, 5, 3, 1, 4), board.players.map { it.colorIndex })

        val finalSeats = GamePreparationEngine.buildFinalOrderedSeats(prep)
        val launched = RiskEngine.applyPreparedTurnOrder(board, finalSeats)
        assertEquals(RiskPhase.REINFORCE.name, launched.phase)
        assertEquals(listOf("p3", "p2", "p6", "p4", "p1", "p5"), launched.players.map { it.id })
        assertEquals(listOf(2, 0, 5, 3, 1, 4), launched.players.map { it.colorIndex })
        chosenBySeat.forEach { (seatId, color) ->
            assertEquals("Launched color for $seatId", color, launched.playerById(seatId)!!.colorIndex)
        }
        assertEquals(colorMapBefore, territoryColorsByPosition(launched))
    }

    @Test
    fun pickingBlueKeepsTheBlueMapRegionAndGivesPickerTheBlueTerritories() {
        // Lobby seat colors persisted from the previous draft: Guild Player is Jade, Marshal
        // Aria is Cobalt (blue), and General Vance is Crimson.
        val seats = listOf(
            LobbySeat("rp1", "Guild Player", 1, ready = true, host = true, avatarId = 0, isBot = false),
            LobbySeat("rp2", "General Vance", 0, ready = true, host = false, avatarId = 1, isBot = true),
            LobbySeat("rp3", "Marshal Aria", 2, ready = true, host = false, avatarId = 2, isBot = true),
            LobbySeat("rp4", "General Nova", 3, ready = true, host = false, avatarId = 3, isBot = true),
            LobbySeat("rp5", "Colonel Raine", 4, ready = true, host = false, avatarId = 4, isBot = true),
            LobbySeat("rp6", "Field Marshal", 5, ready = true, host = false, avatarId = 5, isBot = true),
        )
        var board = RiskEngine.createNewMatch(
            seats = seats,
            mode = GameMode.PASS_AND_PLAY,
            random = Random(31),
        )
        val colorMapBefore = territoryColorsByPosition(board)
        val blueTerritoriesBefore = board.territories.values
            .filter { board.playerById(it.ownerId)!!.colorIndex == 2 }
            .map { it.territoryId }
            .toSet()
        assertTrue(blueTerritoriesBefore.isNotEmpty())
        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
        // Pick order: General Nova #1, Guild Player #2, Marshal Aria #3, Colonel Raine #4,
        // General Vance #5, Field Marshal #6.
        prep = draftToColorDraft(
            prep,
            listOf("rp4" to 6, "rp1" to 5, "rp3" to 4, "rp5" to 3, "rp2" to 2, "rp6" to 1),
        )
        prep = GamePreparationEngine.pickColor(prep, "rp4", 3).getOrThrow()
        board = RiskEngine.applyPreparationUpdate(board, prep)

        // Guild Player picks Cobalt/blue. Marshal Aria swaps to Guild Player's old Jade color.
        prep = GamePreparationEngine.pickColor(prep, "rp1", 2).getOrThrow()
        board = RiskEngine.applyPreparationUpdate(board, prep)
        assertEquals(2, prep.seatById("rp1")!!.chosenColorIndex)
        assertEquals(2, board.playerById("rp1")!!.colorIndex)
        assertEquals(1, board.playerById("rp3")!!.colorIndex)
        // Blue did not turn green: the colored map regions stayed exactly where they were, and
        // Guild Player now owns the blue color's dealt territories.
        assertEquals(colorMapBefore, territoryColorsByPosition(board))
        assertEquals(
            blueTerritoriesBefore,
            board.territories.values.filter { it.ownerId == "rp1" }.map { it.territoryId }.toSet(),
        )

        // Finish the bot picks and launch: the colored territory distribution must still match.
        while (prep.phaseEnum() == PreparationPhase.COLOR_DRAFT) {
            val action = GamePreparationEngine.nextBotAction(prep)!!
            prep = GamePreparationEngine.applyAction(prep, action).getOrThrow()
            board = RiskEngine.applyPreparationUpdate(board, prep)
            assertEquals(colorMapBefore, territoryColorsByPosition(board))
        }
        assertEquals(PreparationPhase.ORDER_REVEAL, prep.phaseEnum())
        assertEquals(2, board.playerById("rp1")!!.colorIndex)
        assertEquals(1, board.playerById("rp3")!!.colorIndex)

        val launched = RiskEngine.applyPreparedTurnOrder(
            board,
            GamePreparationEngine.buildFinalOrderedSeats(prep),
        )
        assertEquals(2, launched.playerById("rp1")!!.colorIndex)
        assertEquals(colorMapBefore, territoryColorsByPosition(launched))
        assertEquals(
            blueTerritoriesBefore,
            launched.territories.values.filter { it.ownerId == "rp1" }.map { it.territoryId }.toSet(),
        )
    }

    @Test
    fun displacedWaitingSeatIsNotRecoloredUntilItsOwnPick() {
        val seats = listOf(
            LobbySeat("p1", "Alpha", 0, ready = true, host = true, avatarId = 0, isBot = false),
            LobbySeat("p2", "Bravo", 1, ready = true, host = false, avatarId = 1, isBot = false),
        )
        val board = RiskEngine.createNewMatch(
            seats = seats,
            mode = GameMode.PASS_AND_PLAY,
            random = Random(5),
        )
        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
        prep = GamePreparationEngine.rollDie(prep, "p1", forcedRoll = 6).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p2", forcedRoll = 2).getOrThrow()

        // Alpha takes Bravo's Jade. The colors swap immediately: Alpha is Jade and Bravo is Crimson
        // on the live board — no duplicate team colors and no delayed color flip.
        prep = GamePreparationEngine.pickColor(prep, "p1", 1).getOrThrow()
        val mid = RiskEngine.applyPreparationUpdate(board, prep)
        assertEquals(1, mid.playerById("p1")!!.colorIndex)
        assertEquals(0, mid.playerById("p2")!!.colorIndex)

        // Bravo confirms their current Crimson on their own turn; Alpha's Jade never changes.
        prep = GamePreparationEngine.pickColor(prep, "p2", 0).getOrThrow()
        val reveal = RiskEngine.applyPreparationUpdate(mid, prep)
        assertEquals(PreparationPhase.ORDER_REVEAL, prep.phaseEnum())
        assertEquals(listOf("p2", "p1"), reveal.players.map { it.id })
        assertEquals(listOf(0, 1), reveal.players.map { it.colorIndex })
        assertEquals(2, reveal.players.map { it.colorIndex }.toSet().size)

        val launched = RiskEngine.applyPreparedTurnOrder(
            reveal,
            GamePreparationEngine.buildFinalOrderedSeats(prep),
        )
        assertEquals(1, launched.playerById("p1")!!.colorIndex)
        assertEquals(0, launched.playerById("p2")!!.colorIndex)
    }

    @Test
    fun passAndPlaySelfSeatStaysOnHumanWhoPickedGreenInsteadOfNextHumansCrimson() {
        val seats = listOf(
            LobbySeat("p1", "Commander", 0, ready = true, host = true, avatarId = 0, isBot = false),
            LobbySeat("p2", "General Vance", 1, ready = true, host = false, avatarId = 1, isBot = false),
            LobbySeat("p3", "Marshal Aria", 2, ready = true, host = false, avatarId = 2, isBot = true),
        )
        var board = RiskEngine.createNewMatch(
            seats = seats,
            mode = GameMode.PASS_AND_PLAY,
            random = Random(19),
        )
        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
        // Pick order: General Vance #1, Commander #2, Marshal Aria #3.
        prep = draftToColorDraft(
            prep,
            listOf("p2" to 6, "p1" to 4, "p3" to 2),
        )
        assertEquals("p2", prep.passAndPlaySelfSeatId())

        // General Vance (human) locks Jade/green. The next picker is Commander (human), whose
        // current color is still Crimson: the self summary must remain on General Vance's Jade.
        prep = GamePreparationEngine.pickColor(prep, "p2", 1).getOrThrow()
        board = RiskEngine.applyPreparationUpdate(board, prep)
        assertEquals("p1", prep.activePickerSeatId)
        assertEquals("p2", prep.passAndPlaySelfSeatId())
        assertEquals(1, prep.seatById("p2")!!.chosenColorIndex)
        assertEquals(1, board.playerById("p2")!!.colorIndex)

        // Now Commander picks Crimson; only then does the self summary move to the new picker.
        prep = GamePreparationEngine.pickColor(prep, "p1", 0).getOrThrow()
        board = RiskEngine.applyPreparationUpdate(board, prep)
        assertEquals("p1", prep.passAndPlaySelfSeatId())
        assertEquals(0, board.playerById("p1")!!.colorIndex)
        assertEquals(1, board.playerById("p2")!!.colorIndex)
    }

    @Test
    fun takingWaitingHumansGreenSwapsTheirColorButKeepsYourPickedGreenVisible() {
        val seats = listOf(
            LobbySeat("p1", "Commander", 0, ready = true, host = true, avatarId = 0, isBot = false),
            LobbySeat("p2", "General Vance", 1, ready = true, host = false, avatarId = 1, isBot = false),
            LobbySeat("p3", "Marshal Aria", 2, ready = true, host = false, avatarId = 2, isBot = true),
        )
        var board = RiskEngine.createNewMatch(
            seats = seats,
            mode = GameMode.PASS_AND_PLAY,
            random = Random(21),
        )
        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
        // Pick order: Commander #1, General Vance #2, Marshal Aria #3.
        prep = draftToColorDraft(
            prep,
            listOf("p1" to 6, "p2" to 4, "p3" to 2),
        )

        prep = GamePreparationEngine.pickColor(prep, "p1", 1).getOrThrow()
        board = RiskEngine.applyPreparationUpdate(board, prep)
        val selfSeat = prep.passAndPlaySelfSeatId()
        assertEquals("p1", selfSeat)
        assertEquals(1, prep.seatById(selfSeat!!)!!.chosenColorIndex)
        assertEquals(1, board.playerById("p1")!!.colorIndex)
        // The displaced waiting human swapped to Crimson on the board, but the picker's HUD/self
        // identity stays on their locked Jade even though General Vance is now the active picker.
        assertEquals("p2", prep.activePickerSeatId)
        assertEquals(0, board.playerById("p2")!!.colorIndex)
        assertEquals(0, prep.seatById("p2")!!.initialColorIndex)
    }

    @Test
    fun botDisplacedByHumanUsesDeterministicFallbackAndLeavesOtherWaitingColorsAlone() {
        val seats = listOf(
            LobbySeat("p1", "Human", 0, ready = true, host = true, avatarId = 0, isBot = false),
            LobbySeat("p2", "Bot 1", 1, ready = true, host = false, avatarId = 1, isBot = true),
            LobbySeat("p3", "Bot 2", 2, ready = true, host = false, avatarId = 2, isBot = true),
        )
        var prep = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = GameMode.PASS_AND_PLAY.name,
            seats = seats,
        )
        prep = GamePreparationEngine.rollDie(prep, "p1", forcedRoll = 6).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p2", forcedRoll = 4).getOrThrow()
        prep = GamePreparationEngine.rollDie(prep, "p3", forcedRoll = 2).getOrThrow()

        // Human takes Bot 1's Jade. Bot 1 swaps immediately to Human's Crimson and keeps it on
        // its own turn; Bot 2's Cobalt is untouched.
        prep = GamePreparationEngine.pickColor(prep, "p1", 1).getOrThrow()
        assertEquals(0, prep.seatById("p2")!!.initialColorIndex)
        val bot1 = GamePreparationEngine.nextBotAction(prep, Random(12))!!
        assertEquals("p2", bot1.seatId)
        assertEquals(0, bot1.colorIndex)
        prep = GamePreparationEngine.applyAction(prep, bot1).getOrThrow()

        val bot2 = GamePreparationEngine.nextBotAction(prep, Random(12))!!
        assertEquals("p3", bot2.seatId)
        assertEquals(2, bot2.colorIndex)
        prep = GamePreparationEngine.applyAction(prep, bot2).getOrThrow()

        val finalSeats = GamePreparationEngine.buildFinalOrderedSeats(prep)
        assertEquals(1, finalSeats.first { it.id == "p1" }.colorIndex)
        assertEquals(0, finalSeats.first { it.id == "p2" }.colorIndex)
        assertEquals(2, finalSeats.first { it.id == "p3" }.colorIndex)
    }
}
