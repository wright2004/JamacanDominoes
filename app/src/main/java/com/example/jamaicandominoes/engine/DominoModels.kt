package com.example.jamaicandominoes.engine

import kotlinx.serialization.Serializable

@Serializable
data class Tile(
    val low: Int,
    val high: Int,
) : Comparable<Tile> {
    init {
        require(low in 0..6 && high in 0..6) { "Domino pips must be in 0..6, got [$low|$high]" }
        require(low <= high) { "Tile must be normalized with low <= high, got [$low|$high]" }
    }

    val isDouble: Boolean get() = low == high
    val pipSum: Int get() = low + high

    fun matches(value: Int): Boolean = low == value || high == value

    fun otherEnd(matchedValue: Int): Int = when (matchedValue) {
        low -> high
        high -> low
        else -> error("Tile $this does not match $matchedValue")
    }

    val id: String get() = "$low-$high"

    override fun compareTo(other: Tile): Int =
        compareValuesBy(this, other, { it.high }, { it.low })

    override fun toString(): String = "[$low|$high]"

    companion object {
        val DOUBLE_SIX = Tile(6, 6)
        val DOUBLE_BLANK = Tile(0, 0)

        fun normalized(a: Int, b: Int): Tile = if (a <= b) Tile(a, b) else Tile(b, a)

        fun fullDoubleSixSet(): List<Tile> = buildList(28) {
            for (low in 0..6) {
                for (high in low..6) {
                    add(Tile(low, high))
                }
            }
        }
    }
}

@Serializable
enum class BoardEnd {
    LEFT,
    RIGHT,
}

@Serializable
data class PlacedTile(
    val tile: Tile,
    val leftValue: Int,
    val rightValue: Int,
    val playedBySeat: Int,
    val wasSlammed: Boolean = false,
)

@Serializable
data class BoardChain(
    val placedTiles: List<PlacedTile> = emptyList(),
    val poseIndex: Int = -1,
) {
    val isEmpty: Boolean get() = placedTiles.isEmpty()
    val size: Int get() = placedTiles.size
    val leftEnd: Int? get() = placedTiles.firstOrNull()?.leftValue
    val rightEnd: Int? get() = placedTiles.lastOrNull()?.rightValue

    fun placePose(tile: Tile, seatId: Int, slam: Boolean = false): BoardChain {
        require(isEmpty) { "Cannot pose on a non-empty board" }
        return BoardChain(
            placedTiles = listOf(
                PlacedTile(
                    tile = tile,
                    leftValue = tile.low,
                    rightValue = tile.high,
                    playedBySeat = seatId,
                    wasSlammed = slam,
                )
            ),
            poseIndex = 0,
        )
    }

    fun placeOnEnd(tile: Tile, end: BoardEnd, seatId: Int, slam: Boolean = false): BoardChain {
        require(!isEmpty) { "Cannot play on an end of an empty board; use placePose" }
        return when (end) {
            BoardEnd.LEFT -> {
                val target = leftEnd!!
                require(tile.matches(target)) { "Tile $tile does not match left end $target" }
                val exposed = tile.otherEnd(target)
                val placed = PlacedTile(
                    tile = tile,
                    leftValue = exposed,
                    rightValue = target,
                    playedBySeat = seatId,
                    wasSlammed = slam,
                )
                BoardChain(
                    placedTiles = listOf(placed) + placedTiles,
                    poseIndex = poseIndex + 1,
                )
            }
            BoardEnd.RIGHT -> {
                val target = rightEnd!!
                require(tile.matches(target)) { "Tile $tile does not match right end $target" }
                val exposed = tile.otherEnd(target)
                val placed = PlacedTile(
                    tile = tile,
                    leftValue = target,
                    rightValue = exposed,
                    playedBySeat = seatId,
                    wasSlammed = slam,
                )
                BoardChain(
                    placedTiles = placedTiles + placed,
                    poseIndex = poseIndex,
                )
            }
        }
    }
}

@Serializable
enum class GameMode(
    val displayName: String,
    val shortSubtitle: String,
    val cardsPerPlayer: Int,
) {
    FOUR_PLAYER_SEVEN(
        displayName = "4 Players · 7 Cards",
        shortSubtitle = "Classic Jamaican Cut Throat or Partners (2v2)",
        cardsPerPlayer = 7,
    ),
    THREE_PLAYER_NINE(
        displayName = "3 Players · 9 Cards",
        shortSubtitle = "Cut Throat · 1 card removed (Double Blank default)",
        cardsPerPlayer = 9,
    ),
    TWO_PLAYER_FOURTEEN(
        displayName = "2 Players · 14 Cards",
        shortSubtitle = "Full-hand head-to-head strategy duel",
        cardsPerPlayer = 14,
    ),
    BANK_DRAW_FIVE(
        displayName = "2–4 Players · 5 Cards + Bank",
        shortSubtitle = "Draw from the Bank down to 0 cards",
        cardsPerPlayer = 5,
    ),
}

@Serializable
enum class TeamStyle {
    CUT_THROAT,
    PARTNERS_2V2,
}

@Serializable
enum class RemovedCardMode {
    DOUBLE_BLANK,
    RANDOM_BLIND,
    SPECIFIC_TILE,
}

@Serializable
enum class TurnDirection {
    COUNTER_CLOCKWISE,
    CLOCKWISE,
}

@Serializable
enum class PoseRule {
    WINNER_POSES_ANY,
    ALWAYS_DOUBLE_SIX,
}

@Serializable
enum class AiDifficulty(val label: String, val description: String) {
    CASUAL("Casual", "Relaxed yard game, light counting"),
    YARD_REGULAR("Yard Regular", "Counts suits, protects doubles, targets passes"),
    DOMINO_MASTER("Domino Master", "Sharp card counting, lock traps & partner play"),
}

@Serializable
data class GameConfig(
    val mode: GameMode = GameMode.FOUR_PLAYER_SEVEN,
    val playerCount: Int = 4,
    val teamStyle: TeamStyle = TeamStyle.CUT_THROAT,
    val removedCardMode: RemovedCardMode = RemovedCardMode.DOUBLE_BLANK,
    val specificRemovedTile: Tile = Tile.DOUBLE_BLANK,
    val targetPoints: Int = 6,
    val turnDirection: TurnDirection = TurnDirection.COUNTER_CLOCKWISE,
    val poseRule: PoseRule = PoseRule.WINNER_POSES_ANY,
    val aiDifficulty: AiDifficulty = AiDifficulty.YARD_REGULAR,
    val trainingModeEnabled: Boolean = false,
) {
    init {
        when (mode) {
            GameMode.FOUR_PLAYER_SEVEN -> require(playerCount == 4) { "4P 7-card mode requires 4 players" }
            GameMode.THREE_PLAYER_NINE -> {
                require(playerCount == 3) { "3P 9-card mode requires 3 players" }
                require(teamStyle == TeamStyle.CUT_THROAT) { "3P mode is Cut Throat only" }
            }
            GameMode.TWO_PLAYER_FOURTEEN -> {
                require(playerCount == 2) { "2P 14-card mode requires 2 players" }
                require(teamStyle == TeamStyle.CUT_THROAT) { "2P mode is Cut Throat only" }
            }
            GameMode.BANK_DRAW_FIVE -> {
                require(playerCount in 2..4) { "Bank mode supports 2 to 4 players" }
                if (teamStyle == TeamStyle.PARTNERS_2V2) {
                    require(playerCount == 4) { "Partners (2v2) requires 4 players" }
                }
            }
        }
        require(targetPoints in 1..20) { "targetPoints must be in 1..20" }
    }

    val isPartners: Boolean get() = teamStyle == TeamStyle.PARTNERS_2V2 && playerCount == 4

    fun teamIdForSeat(seatId: Int): Int = if (isPartners) seatId % 2 else seatId

    fun partnerSeatFor(seatId: Int): Int? = if (isPartners) (seatId + 2) % 4 else null
}

@Serializable
data class LegalMove(
    val tile: Tile,
    val end: BoardEnd?, // null means opening pose on empty board
) {
    val isPose: Boolean get() = end == null
}

@Serializable
data class PassRecord(
    val seatId: Int,
    val leftEnd: Int,
    val rightEnd: Int,
    val moveNumber: Int,
)

@Serializable
data class PlayerSeatState(
    val seatId: Int,
    val name: String,
    val isHuman: Boolean,
    val hand: List<Tile>,
    val drewSinceLastPass: Boolean = false,
) {
    val pipTotal: Int get() = hand.sumOf { it.pipSum }
}

@Serializable
enum class RoundPhase {
    IN_PROGRESS,
    ROUND_OVER,
    MATCH_OVER,
}

@Serializable
enum class RoundEndReason {
    DOMINO,
    BLOCKED_WIN,
    BLOCKED_TIE,
}

@Serializable
data class RoundResult(
    val roundNumber: Int,
    val reason: RoundEndReason,
    val winnerSeatId: Int?, // null on tie
    val winnerTeamId: Int?, // null on tie
    val pointsAwarded: Int,
    val nextRoundStake: Int,
    val handPipCounts: Map<Int, Int>,
    val revealedHands: Map<Int, List<Tile>>,
    val lowestPipValue: Int?,
    val tiedSeatIds: List<Int> = emptyList(),
    val hiddenRemovedTileRevealed: Tile? = null,
    val isSixLoveMatchWin: Boolean = false,
)

@Serializable
sealed interface GameCommand {
    val seatId: Int

    @Serializable
    data class PoseTile(
        override val seatId: Int,
        val tile: Tile,
        val slam: Boolean = false,
    ) : GameCommand

    @Serializable
    data class PlayTile(
        override val seatId: Int,
        val tile: Tile,
        val end: BoardEnd,
        val slam: Boolean = false,
    ) : GameCommand

    @Serializable
    data class DrawFromBank(
        override val seatId: Int,
    ) : GameCommand

    @Serializable
    data class PassTurn(
        override val seatId: Int,
    ) : GameCommand
}

@Serializable
sealed interface GameEvent {
    val seq: Int

    @Serializable
    data class RoundStarted(
        override val seq: Int,
        val roundNumber: Int,
        val roundStake: Int,
        val poserSeatId: Int,
        val requiredPoseTile: Tile?,
        val publicRemovedTile: Tile?,
        val bankCount: Int,
    ) : GameEvent

    @Serializable
    data class TilePosed(
        override val seq: Int,
        val seatId: Int,
        val tile: Tile,
        val slam: Boolean,
    ) : GameEvent

    @Serializable
    data class TilePlayed(
        override val seq: Int,
        val seatId: Int,
        val tile: Tile,
        val end: BoardEnd,
        val slam: Boolean,
    ) : GameEvent

    @Serializable
    data class BankDrawn(
        override val seq: Int,
        val seatId: Int,
        val remainingBankCount: Int,
    ) : GameEvent

    @Serializable
    data class TurnPassed(
        override val seq: Int,
        val seatId: Int,
        val leftEnd: Int,
        val rightEnd: Int,
    ) : GameEvent

    @Serializable
    data class RoundFinished(
        override val seq: Int,
        val result: RoundResult,
    ) : GameEvent
}

/**
 * Authoritative engine state (contains hidden hands & bank).
 * Designed so a future multiplayer server/host holds this state and projects
 * fog-of-war [PlayerViewState] snapshots to every connected seat.
 */
@Serializable
data class AuthoritativeGameState(
    val matchId: String,
    val config: GameConfig,
    val seed: Long,
    val roundNumber: Int,
    val roundStake: Int, // 1 normally; 2+ after blocked-game tie(s)
    val phase: RoundPhase,
    val players: List<PlayerSeatState>,
    val board: BoardChain,
    val bank: List<Tile>,
    val removedTile: Tile?,
    val removedTileIsPublic: Boolean,
    val activeSeatId: Int,
    val poserSeatId: Int,
    val requiredPoseTile: Tile?,
    val consecutivePasses: Int,
    val moveNumber: Int,
    val passHistory: List<PassRecord>,
    val scoresByCompetitor: Map<Int, Int>, // teamId (0/1) in 2v2, or seatId in Cut Throat
    val lastRoundWinnerSeatId: Int?,
    val lastRoundResult: RoundResult?,
    val eventSeq: Int,
    val eventLog: List<GameEvent>,
) {
    val activePlayer: PlayerSeatState get() = players[activeSeatId]
}

@Serializable
data class PublicPlayerSummary(
    val seatId: Int,
    val name: String,
    val isHuman: Boolean,
    val teamId: Int,
    val tileCount: Int,
    val score: Int,
    val drewSinceLastPass: Boolean,
    val revealedHand: List<Tile>? = null, // non-null only at round end or X-Ray training mode
)

/**
 * Fog-of-war view projected for a single seat.
 * Both UI rendering and AI / Training Coach operate strictly on this state,
 * guaranteeing fair imperfect-information play and clean future multiplayer support.
 */
@Serializable
data class PlayerViewState(
    val matchId: String,
    val viewerSeatId: Int,
    val config: GameConfig,
    val roundNumber: Int,
    val roundStake: Int,
    val phase: RoundPhase,
    val viewerHand: List<Tile>,
    val players: List<PublicPlayerSummary>,
    val board: BoardChain,
    val bankCount: Int,
    val publicRemovedTile: Tile?,
    val hasHiddenRemovedTile: Boolean,
    val activeSeatId: Int,
    val poserSeatId: Int,
    val requiredPoseTile: Tile?,
    val legalMovesForViewer: List<LegalMove>,
    val viewerCanDraw: Boolean,
    val viewerMustPass: Boolean,
    val passHistory: List<PassRecord>,
    val scoresByCompetitor: Map<Int, Int>,
    val lastRoundResult: RoundResult?,
    val recentEvents: List<GameEvent>,
    val xRayBank: List<Tile>? = null, // only populated when local Training X-Ray mode is toggled on
) {
    val isViewersTurn: Boolean get() = phase == RoundPhase.IN_PROGRESS && activeSeatId == viewerSeatId
}

/**
 * Seat controller abstraction designed for future multiplayer.
 * v1 uses local human input and [DominoAiPlayer]; v2 can plug in a RemoteNetworkController.
 */
interface PlayerController {
    val seatId: Int
    suspend fun chooseCommand(view: PlayerViewState): GameCommand
}
