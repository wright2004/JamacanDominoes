package com.example.jamaicandominoes

import com.example.jamaicandominoes.ai.BeliefTracker
import com.example.jamaicandominoes.ai.DominoAiPlayer
import com.example.jamaicandominoes.ai.MoveQuality
import com.example.jamaicandominoes.ai.StrategyCoach
import com.example.jamaicandominoes.ai.StrategyTag
import com.example.jamaicandominoes.engine.AiDifficulty
import com.example.jamaicandominoes.engine.AuthoritativeGameState
import com.example.jamaicandominoes.engine.BoardChain
import com.example.jamaicandominoes.engine.BoardEnd
import com.example.jamaicandominoes.engine.DominoEngine
import com.example.jamaicandominoes.engine.GameCommand
import com.example.jamaicandominoes.engine.GameConfig
import com.example.jamaicandominoes.engine.GameMode
import com.example.jamaicandominoes.engine.PlayerSeatState
import com.example.jamaicandominoes.engine.RemovedCardMode
import com.example.jamaicandominoes.engine.RoundEndReason
import com.example.jamaicandominoes.engine.RoundPhase
import com.example.jamaicandominoes.engine.TeamStyle
import com.example.jamaicandominoes.engine.Tile
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DominoEngineAndCoachTest {

    @Test
    fun `4 player 7 cards deals all 28 unique tiles with 0 bank`() {
        val state = DominoEngine.createMatch(
            config = GameConfig(
                mode = GameMode.FOUR_PLAYER_SEVEN,
                playerCount = 4,
                teamStyle = TeamStyle.PARTNERS_2V2,
            ),
            seed = 42L,
        )
        assertEquals(4, state.players.size)
        assertTrue(state.players.all { it.hand.size == 7 })
        assertTrue(state.bank.isEmpty())
        assertNull(state.removedTile)
        val allTiles = state.players.flatMap { it.hand }
        assertEquals(28, allTiles.toSet().size)
        assertEquals(Tile.DOUBLE_SIX, state.requiredPoseTile)
        assertTrue(Tile.DOUBLE_SIX in state.players[state.poserSeatId].hand)
    }

    @Test
    fun `3 player 9 cards removes Double Blank by default and deals 27 tiles`() {
        val state = DominoEngine.createMatch(
            config = GameConfig(
                mode = GameMode.THREE_PLAYER_NINE,
                playerCount = 3,
                teamStyle = TeamStyle.CUT_THROAT,
                removedCardMode = RemovedCardMode.DOUBLE_BLANK,
            ),
            seed = 100L,
        )
        assertEquals(3, state.players.size)
        assertTrue(state.players.all { it.hand.size == 9 })
        assertTrue(state.bank.isEmpty())
        assertEquals(Tile.DOUBLE_BLANK, state.removedTile)
        assertTrue(state.removedTileIsPublic)
        val allDealt = state.players.flatMap { it.hand }.toSet()
        assertEquals(27, allDealt.size)
        assertFalse(Tile.DOUBLE_BLANK in allDealt)

        // BeliefTracker reflects only 6 blanks in play!
        val view = DominoEngine.projectForViewer(state, viewerSeatId = 0)
        val belief = BeliefTracker.analyze(view)
        assertEquals(6, belief.suitUnplayedTotal[0])
        assertEquals(7, belief.suitUnplayedTotal[6])
    }

    @Test
    fun `2 player 14 cards deals all 28 tiles with 0 bank`() {
        val state = DominoEngine.createMatch(
            config = GameConfig(
                mode = GameMode.TWO_PLAYER_FOURTEEN,
                playerCount = 2,
                teamStyle = TeamStyle.CUT_THROAT,
            ),
            seed = 77L,
        )
        assertEquals(2, state.players.size)
        assertEquals(14, state.players[0].hand.size)
        assertEquals(14, state.players[1].hand.size)
        assertTrue(state.bank.isEmpty())
        assertEquals(28, (state.players[0].hand + state.players[1].hand).toSet().size)
    }

    @Test
    fun `5 card bank mode deals 5 each and draws down to 0 cards with no untouchables`() {
        for (pCount in 2..4) {
            val state = DominoEngine.createMatch(
                config = GameConfig(
                    mode = GameMode.BANK_DRAW_FIVE,
                    playerCount = pCount,
                    teamStyle = TeamStyle.CUT_THROAT,
                ),
                seed = 500L + pCount,
            )
            assertEquals(pCount, state.players.size)
            assertTrue(state.players.all { it.hand.size == 5 })
            assertEquals(28 - pCount * 5, state.bank.size)
        }

        // Verify a player with no matching tiles can draw the VERY LAST tile (bank -> 0)
        val board = BoardChain().placePose(Tile(6, 6), seatId = 0)
        val forcedBankState = AuthoritativeGameState(
            matchId = "bank-zero",
            config = GameConfig(mode = GameMode.BANK_DRAW_FIVE, playerCount = 2),
            seed = 1L,
            roundNumber = 1,
            roundStake = 1,
            phase = RoundPhase.IN_PROGRESS,
            players = listOf(
                PlayerSeatState(0, "You", true, listOf(Tile(0, 1))),
                PlayerSeatState(1, "Devon", false, listOf(Tile(2, 3))),
            ),
            board = board,
            bank = listOf(Tile(4, 5)), // Only 1 card left in Bank — MUST be drawable!
            removedTile = null,
            removedTileIsPublic = true,
            activeSeatId = 0,
            poserSeatId = 0,
            requiredPoseTile = null,
            consecutivePasses = 0,
            moveNumber = 1,
            passHistory = emptyList(),
            scoresByCompetitor = mapOf(0 to 0, 1 to 0),
            lastRoundWinnerSeatId = null,
            lastRoundResult = null,
            eventSeq = 1,
            eventLog = emptyList(),
        )
        assertTrue(DominoEngine.canDrawFromBank(forcedBankState, 0))
        val afterDraw = DominoEngine.applyCommand(forcedBankState, GameCommand.DrawFromBank(0)).state
        assertEquals(0, afterDraw.bank.size)
        assertEquals(2, afterDraw.players[0].hand.size)
        assertTrue(DominoEngine.mustPass(afterDraw, 0))
    }

    @Test
    fun `blocked game in 2v2 Partners awards win to lowest individual hand`() {
        // Team 0 (seats 0 & 2): seat 0 has 2 pips ([0|2]), seat 2 has 12 pips ([6|6]) -> combined 14
        // Team 1 (seats 1 & 3): seat 1 has 5 pips ([2|3]), seat 3 has 5 pips ([1|4]) -> combined 10
        // Lowest INDIVIDUAL hand is seat 0 (2 pips), so Team 0 MUST win under Jamaican rules!
        val board = BoardChain().placePose(Tile(5, 5), seatId = 0)
        val lockedState = AuthoritativeGameState(
            matchId = "block-2v2",
            config = GameConfig(
                mode = GameMode.FOUR_PLAYER_SEVEN,
                playerCount = 4,
                teamStyle = TeamStyle.PARTNERS_2V2,
            ),
            seed = 1L,
            roundNumber = 1,
            roundStake = 1,
            phase = RoundPhase.IN_PROGRESS,
            players = listOf(
                PlayerSeatState(0, "You", true, listOf(Tile(0, 2))),
                PlayerSeatState(1, "Devon", false, listOf(Tile(2, 3))),
                PlayerSeatState(2, "Marcia", false, listOf(Tile(6, 6))),
                PlayerSeatState(3, "Buju", false, listOf(Tile(1, 4))),
            ),
            board = board,
            bank = emptyList(),
            removedTile = null,
            removedTileIsPublic = true,
            activeSeatId = 3,
            poserSeatId = 0,
            requiredPoseTile = null,
            consecutivePasses = 3, // Seats 0,1,2 already passed; seat 3 pass locks the board
            moveNumber = 10,
            passHistory = emptyList(),
            scoresByCompetitor = mapOf(0 to 0, 1 to 0),
            lastRoundWinnerSeatId = null,
            lastRoundResult = null,
            eventSeq = 10,
            eventLog = emptyList(),
        )

        val res = DominoEngine.applyCommand(lockedState, GameCommand.PassTurn(3)).state
        assertEquals(RoundPhase.ROUND_OVER, res.phase)
        assertEquals(RoundEndReason.BLOCKED_WIN, res.lastRoundResult?.reason)
        assertEquals(0, res.lastRoundResult?.winnerSeatId)
        assertEquals(0, res.lastRoundResult?.winnerTeamId)
        assertEquals(1, res.scoresByCompetitor[0])
        assertEquals(0, res.scoresByCompetitor[1])
    }

    @Test
    fun `blocked game tie awards 0 points and makes next game worth 2 points`() {
        val board = BoardChain().placePose(Tile(5, 5), seatId = 0)
        val tieState = AuthoritativeGameState(
            matchId = "block-tie",
            config = GameConfig(
                mode = GameMode.FOUR_PLAYER_SEVEN,
                playerCount = 4,
                teamStyle = TeamStyle.PARTNERS_2V2,
            ),
            seed = 9L,
            roundNumber = 1,
            roundStake = 1,
            phase = RoundPhase.IN_PROGRESS,
            players = listOf(
                PlayerSeatState(0, "You", true, listOf(Tile(1, 3))),       // 4 pips (Team 0)
                PlayerSeatState(1, "Devon", false, listOf(Tile(2, 2))),    // 4 pips (Team 1) -> TIE!
                PlayerSeatState(2, "Marcia", false, listOf(Tile(4, 4))),   // 8 pips
                PlayerSeatState(3, "Buju", false, listOf(Tile(3, 6))),     // 9 pips
            ),
            board = board,
            bank = emptyList(),
            removedTile = null,
            removedTileIsPublic = true,
            activeSeatId = 3,
            poserSeatId = 0,
            requiredPoseTile = null,
            consecutivePasses = 3,
            moveNumber = 10,
            passHistory = emptyList(),
            scoresByCompetitor = mapOf(0 to 0, 1 to 0),
            lastRoundWinnerSeatId = null,
            lastRoundResult = null,
            eventSeq = 10,
            eventLog = emptyList(),
        )

        val afterTie = DominoEngine.applyCommand(tieState, GameCommand.PassTurn(3)).state
        assertEquals(RoundPhase.ROUND_OVER, afterTie.phase)
        assertEquals(RoundEndReason.BLOCKED_TIE, afterTie.lastRoundResult?.reason)
        assertEquals(0, afterTie.lastRoundResult?.pointsAwarded)
        assertEquals(2, afterTie.lastRoundResult?.nextRoundStake)
        assertEquals(0, afterTie.scoresByCompetitor[0])
        assertEquals(0, afterTie.scoresByCompetitor[1])

        // Start Round 2 -> stake MUST be 2 points AND MUST start with Double-Six [6|6]!
        val round2 = DominoEngine.startNextRound(afterTie)
        assertEquals(2, round2.roundNumber)
        assertEquals(2, round2.roundStake)
        assertEquals(Tile.DOUBLE_SIX, round2.requiredPoseTile)
        assertTrue(Tile.DOUBLE_SIX in round2.players[round2.poserSeatId].hand)
        assertEquals(round2.poserSeatId, round2.activeSeatId)
    }

    @Test
    fun `fog of war projection hides opponent hands and bank during active play`() {
        val state = DominoEngine.createMatch(
            config = GameConfig(
                mode = GameMode.BANK_DRAW_FIVE,
                playerCount = 3,
                trainingModeEnabled = true,
            ),
            seed = 123L,
        )
        val view0 = DominoEngine.projectForViewer(state, viewerSeatId = 0, revealAllForTrainingXRay = false)
        assertNotNull(view0.players[0].revealedHand)
        assertNull(view0.players[1].revealedHand)
        assertNull(view0.players[2].revealedHand)
        assertNull(view0.xRayBank)

        // Serialization round-trip (multiplayer-ready state & events)
        val json = Json { encodeDefaults = true }
        val encoded = json.encodeToString(state)
        val decoded = json.decodeFromString<AuthoritativeGameState>(encoded)
        assertEquals(state, decoded)
    }

    @Test
    fun `strategy coach detects immediate domino win and force-pass play`() {
        val board = BoardChain().placePose(Tile(4, 6), seatId = 1)
        val state = AuthoritativeGameState(
            matchId = "coach-test",
            config = GameConfig(
                mode = GameMode.TWO_PLAYER_FOURTEEN,
                playerCount = 2,
                trainingModeEnabled = true,
            ),
            seed = 1L,
            roundNumber = 1,
            roundStake = 1,
            phase = RoundPhase.IN_PROGRESS,
            players = listOf(
                PlayerSeatState(0, "You", true, listOf(Tile(4, 6))), // Last card!
                PlayerSeatState(1, "Devon", false, listOf(Tile(0, 1), Tile(2, 3))),
            ),
            board = board,
            bank = emptyList(),
            removedTile = null,
            removedTileIsPublic = true,
            activeSeatId = 0,
            poserSeatId = 1,
            requiredPoseTile = null,
            consecutivePasses = 0,
            moveNumber = 1,
            passHistory = emptyList(),
            scoresByCompetitor = mapOf(0 to 0, 1 to 0),
            lastRoundWinnerSeatId = null,
            lastRoundResult = null,
            eventSeq = 1,
            eventLog = emptyList(),
        )
        val view = DominoEngine.projectForViewer(state, 0)
        val coaching = StrategyCoach.evaluatePosition(view)
        val best = coaching.bestMove
        assertNotNull(best)
        assertEquals(StrategyTag.WINNING_DOMINO, best!!.tag)
        assertEquals(MoveQuality.BEST, best.quality)
    }

    @Test
    fun `strategy coach recommends going two 1s to win back with double 1`() {
        // Board ends are 1 (left) and 4 (right). Player holds [1|4] and [1|1].
        // Playing [1|4] on RIGHT makes both ends 1 ("two 1s"), guaranteeing a win back with [1|1]!
        val board = BoardChain()
            .placePose(Tile(1, 6), seatId = 1)
            .placeOnEnd(Tile(4, 6), BoardEnd.RIGHT, seatId = 0)
        val state = AuthoritativeGameState(
            matchId = "two-ones-win-back",
            config = GameConfig(
                mode = GameMode.BANK_DRAW_FIVE,
                playerCount = 2,
                trainingModeEnabled = true,
            ),
            seed = 1L,
            roundNumber = 1,
            roundStake = 1,
            phase = RoundPhase.IN_PROGRESS,
            players = listOf(
                PlayerSeatState(0, "You", true, listOf(Tile(1, 4), Tile(1, 1))),
                PlayerSeatState(1, "Devon", false, listOf(Tile(1, 5), Tile(3, 4))),
            ),
            board = board,
            bank = emptyList(),
            removedTile = null,
            removedTileIsPublic = true,
            activeSeatId = 0,
            poserSeatId = 1,
            requiredPoseTile = null,
            consecutivePasses = 0,
            moveNumber = 8,
            passHistory = emptyList(),
            scoresByCompetitor = mapOf(0 to 0, 1 to 0),
            lastRoundWinnerSeatId = null,
            lastRoundResult = null,
            eventSeq = 8,
            eventLog = emptyList(),
        )
        val view = DominoEngine.projectForViewer(state, 0)
        val coaching = StrategyCoach.evaluatePosition(view)
        val best = coaching.bestMove
        assertNotNull(best)
        assertEquals(Tile(1, 4), best!!.move.tile)
        assertEquals(BoardEnd.RIGHT, best.move.end)
        assertEquals(1, best.resultingLeft)
        assertEquals(1, best.resultingRight)
        assertEquals(StrategyTag.WIN_BACK_SETUP, best.tag)
        assertTrue(best.reason.contains("two 1s", ignoreCase = true))
        assertTrue(best.reason.contains("[1|1]"))
    }

    @Test
    fun `playing the blocking tile immediately locks the game and counts without requiring a pass`() {
        // Put 6 of the 7 zero-tiles on the board so ends are 0 (left) and 5 (right),
        // and player 0 plays [0|5] on RIGHT to make both ends 0 (all 7 zeros now played!).
        val board = BoardChain()
            .placePose(Tile(0, 0), seatId = 0)
            .placeOnEnd(Tile(0, 1), BoardEnd.RIGHT, seatId = 1)
            .placeOnEnd(Tile(1, 2), BoardEnd.RIGHT, seatId = 0)
            .placeOnEnd(Tile(0, 2), BoardEnd.RIGHT, seatId = 1)
            .placeOnEnd(Tile(0, 3), BoardEnd.RIGHT, seatId = 0)
            .placeOnEnd(Tile(3, 4), BoardEnd.RIGHT, seatId = 1)
            .placeOnEnd(Tile(0, 4), BoardEnd.RIGHT, seatId = 0)
            .placeOnEnd(Tile(0, 6), BoardEnd.LEFT, seatId = 1)
            .placeOnEnd(Tile(5, 6), BoardEnd.LEFT, seatId = 0)
        // Board ends are now LEFT = 5, RIGHT = 0 (6 of 7 zeros played; only [0|5] left!)

        val preBlockState = AuthoritativeGameState(
            matchId = "instant-block",
            config = GameConfig(
                mode = GameMode.BANK_DRAW_FIVE,
                playerCount = 2,
                teamStyle = TeamStyle.CUT_THROAT,
            ),
            seed = 1L,
            roundNumber = 1,
            roundStake = 1,
            phase = RoundPhase.IN_PROGRESS,
            players = listOf(
                PlayerSeatState(0, "You", true, listOf(Tile(0, 5), Tile(1, 1))),   // plays [0|5], left with 2 pips
                PlayerSeatState(1, "Devon", false, listOf(Tile(4, 6), Tile(5, 5))), // left with 20 pips
            ),
            board = board,
            bank = listOf(Tile(2, 3), Tile(2, 4)), // Even with non-matching cards in Bank, all 7 zeros are dead!
            removedTile = null,
            removedTileIsPublic = true,
            activeSeatId = 0,
            poserSeatId = 0,
            requiredPoseTile = null,
            consecutivePasses = 0,
            moveNumber = 9,
            passHistory = emptyList(),
            scoresByCompetitor = mapOf(0 to 0, 1 to 0),
            lastRoundWinnerSeatId = null,
            lastRoundResult = null,
            eventSeq = 9,
            eventLog = emptyList(),
        )

        val afterBlock = DominoEngine.applyCommand(
            preBlockState,
            GameCommand.PlayTile(seatId = 0, tile = Tile(0, 5), end = BoardEnd.LEFT, slam = true),
        ).state

        assertEquals(RoundPhase.ROUND_OVER, afterBlock.phase)
        assertEquals(RoundEndReason.BLOCKED_WIN, afterBlock.lastRoundResult?.reason)
        assertEquals(0, afterBlock.lastRoundResult?.winnerSeatId)
        assertEquals(2, afterBlock.lastRoundResult?.lowestPipValue)
        assertEquals(1, afterBlock.scoresByCompetitor[0])
    }

    @Test
    fun `strategy coach protects hard end instead of killing it for heavy pips`() {
        // Reproduces user's exact 4P Cut Throat screenshot:
        // Ends are 1 (LEFT) and 4 (RIGHT). Six of the seven 1-tiles are on the board,
        // and You hold the 7th and final 1-tile ([1|6]) plus [3|5] and [0|4].
        // All 3 opponents have zero 1s! Coach MUST recommend playing [0|4] on RIGHT (4 end)
        // to protect the hard 1 end — NOT playing [1|6] on LEFT!
        val exactBoard = BoardChain()
            .placePose(Tile(1, 1), seatId = 0)                // 1 - 1
            .placeOnEnd(Tile(1, 5), BoardEnd.RIGHT, seatId = 1) // 1 - 5
            .placeOnEnd(Tile(5, 5), BoardEnd.RIGHT, seatId = 2) // 1 - 5
            .placeOnEnd(Tile(2, 5), BoardEnd.RIGHT, seatId = 3) // 1 - 2
            .placeOnEnd(Tile(1, 2), BoardEnd.RIGHT, seatId = 0) // 1 - 1
            .placeOnEnd(Tile(0, 1), BoardEnd.RIGHT, seatId = 1) // 1 - 0
            .placeOnEnd(Tile(0, 6), BoardEnd.RIGHT, seatId = 2) // 1 - 6
            .placeOnEnd(Tile(6, 6), BoardEnd.RIGHT, seatId = 3) // 1 - 6
            .placeOnEnd(Tile(4, 6), BoardEnd.RIGHT, seatId = 0) // 1 - 4
            .placeOnEnd(Tile(1, 3), BoardEnd.LEFT, seatId = 1)  // 3 - 4
            .placeOnEnd(Tile(3, 4), BoardEnd.LEFT, seatId = 2)  // 4 - 4
            .placeOnEnd(Tile(1, 4), BoardEnd.LEFT, seatId = 3)  // 1 - 4  (6 of 7 ones played!)
        // Check: [1|1], [1|5], [1|2], [0|1], [1|3], [1|4] are ALL on the board (6 ones!).
        // Only [1|6] remains unplayed and You hold it!

        val state = AuthoritativeGameState(
            matchId = "hard-end-test",
            config = GameConfig(
                mode = GameMode.FOUR_PLAYER_SEVEN,
                playerCount = 4,
                teamStyle = TeamStyle.CUT_THROAT,
                trainingModeEnabled = true,
            ),
            seed = 1L,
            roundNumber = 4,
            roundStake = 1,
            phase = RoundPhase.IN_PROGRESS,
            players = listOf(
                PlayerSeatState(0, "You", true, listOf(Tile(1, 6), Tile(3, 5), Tile(0, 4))),
                PlayerSeatState(1, "Devon", false, listOf(Tile(0, 0), Tile(2, 2), Tile(3, 3), Tile(4, 4))),
                PlayerSeatState(2, "Marcia", false, listOf(Tile(0, 2), Tile(0, 3), Tile(2, 4), Tile(2, 6), Tile(3, 6))),
                PlayerSeatState(3, "Buju", false, listOf(Tile(0, 5), Tile(4, 5), Tile(5, 6), Tile(2, 3))),
            ),
            board = exactBoard,
            bank = emptyList(),
            removedTile = null,
            removedTileIsPublic = true,
            activeSeatId = 0,
            poserSeatId = 0,
            requiredPoseTile = null,
            consecutivePasses = 0,
            moveNumber = 12,
            passHistory = emptyList(),
            scoresByCompetitor = mapOf(0 to 2, 1 to 1, 2 to 0, 3 to 0),
            lastRoundWinnerSeatId = null,
            lastRoundResult = null,
            eventSeq = 12,
            eventLog = emptyList(),
        )

        val view = DominoEngine.projectForViewer(state, 0)
        val coaching = StrategyCoach.evaluatePosition(view)
        val best = coaching.bestMove
        assertNotNull(best)
        assertEquals(Tile(0, 4), best!!.move.tile)
        assertEquals(BoardEnd.RIGHT, best.move.end)
        assertEquals(StrategyTag.PROTECT_HARD_END, best.tag)

        val killHardMove = coaching.rankedMoves.first { it.move.tile == Tile(1, 6) }
        assertEquals(MoveQuality.BLUNDER, killHardMove.quality)
    }

    @Test
    fun `full AI simulation completes cleanly across all 4 game modes`() = runTest {
        val configs = listOf(
            GameConfig(mode = GameMode.FOUR_PLAYER_SEVEN, playerCount = 4, teamStyle = TeamStyle.CUT_THROAT, targetPoints = 1),
            GameConfig(mode = GameMode.FOUR_PLAYER_SEVEN, playerCount = 4, teamStyle = TeamStyle.PARTNERS_2V2, targetPoints = 1),
            GameConfig(mode = GameMode.THREE_PLAYER_NINE, playerCount = 3, teamStyle = TeamStyle.CUT_THROAT, targetPoints = 1),
            GameConfig(mode = GameMode.TWO_PLAYER_FOURTEEN, playerCount = 2, teamStyle = TeamStyle.CUT_THROAT, targetPoints = 1),
            GameConfig(mode = GameMode.BANK_DRAW_FIVE, playerCount = 2, teamStyle = TeamStyle.CUT_THROAT, targetPoints = 1),
            GameConfig(mode = GameMode.BANK_DRAW_FIVE, playerCount = 3, teamStyle = TeamStyle.CUT_THROAT, targetPoints = 1),
            GameConfig(mode = GameMode.BANK_DRAW_FIVE, playerCount = 4, teamStyle = TeamStyle.PARTNERS_2V2, targetPoints = 1),
        )

        for ((idx, cfg) in configs.withIndex()) {
            var state = DominoEngine.createMatch(
                config = cfg,
                humanSeats = emptySet(),
                seed = 1000L + idx,
            )
            val ais = (0 until cfg.playerCount).associateWith { seat ->
                DominoAiPlayer(seatId = seat, difficulty = AiDifficulty.DOMINO_MASTER)
            }
            var safetySteps = 0
            while (state.phase != RoundPhase.MATCH_OVER && safetySteps < 200) {
                if (state.phase == RoundPhase.ROUND_OVER) {
                    // Could happen on a blocked-game tie (0 points awarded, next round worth 2 points)
                    state = DominoEngine.startNextRound(state)
                    continue
                }
                val active = state.activeSeatId
                val view = DominoEngine.projectForViewer(state, active)
                val cmd = ais.getValue(active).chooseCommand(view)
                state = DominoEngine.applyCommand(state, cmd).state
                safetySteps++
            }
            assertEquals("Mode ${cfg.mode} (${cfg.playerCount}P ${cfg.teamStyle}) failed to finish", RoundPhase.MATCH_OVER, state.phase)
        }
    }
}
