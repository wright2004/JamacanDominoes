package com.example.jamaicandominoes.ai

import com.example.jamaicandominoes.engine.GameEvent
import com.example.jamaicandominoes.engine.PlayerViewState
import com.example.jamaicandominoes.engine.Tile

data class TableBelief(
    val unseenTiles: Set<Tile>,
    /** Total tiles of each suit (0..6) not yet played on the board and not publicly removed. */
    val suitUnplayedTotal: Map<Int, Int>,
    /** Tiles of each suit held by other players or sitting in the Bank (excludes board, viewer hand, public removed). */
    val suitUnseenByOthers: Map<Int, Int>,
    /** Suits each seat is known to be void of (empty if they drew from the Bank since their pass). */
    val definiteVoidsBySeat: Map<Int, Set<Int>>,
    /** Suits a seat passed on earlier, even if they later drew from the Bank. */
    val historicalVoidsBySeat: Map<Int, Set<Int>>,
    /** Suits played by partner on opening pose (useful in 2v2 Partners). */
    val partnerPoseSuits: Set<Int>,
    /** Average pip sum of unseen tiles for lock-count estimation. */
    val averageUnseenTilePips: Double,
)

object BeliefTracker {

    fun analyze(view: PlayerViewState): TableBelief {
        val playedTiles = view.board.placedTiles.map { it.tile }.toSet()
        val viewerHandSet = view.viewerHand.toSet()
        val publicRemoved = view.publicRemovedTile

        val allTiles = Tile.fullDoubleSixSet()
        val inPlayUnplayed = allTiles.filter { tile ->
            tile !in playedTiles && tile != publicRemoved
        }
        val unseen = inPlayUnplayed.filter { it !in viewerHandSet }.toSet()

        val suitUnplayedTotal = (0..6).associateWith { suit ->
            inPlayUnplayed.count { it.matches(suit) }
        }
        val suitUnseenByOthers = (0..6).associateWith { suit ->
            unseen.count { it.matches(suit) }
        }

        val historicalBySeat = mutableMapOf<Int, MutableSet<Int>>()
        for (seat in view.players) {
            historicalBySeat[seat.seatId] = mutableSetOf()
        }
        for (record in view.passHistory) {
            historicalBySeat.getOrPut(record.seatId) { mutableSetOf() }.apply {
                add(record.leftEnd)
                add(record.rightEnd)
            }
        }

        // If a player drew from the Bank after passing, their voids become uncertain
        val definiteBySeat = view.players.associate { seat ->
            val hist = historicalBySeat[seat.seatId]?.toSet().orEmpty()
            seat.seatId to if (seat.drewSinceLastPass) emptySet() else hist
        }

        val partnerSeat = view.config.partnerSeatFor(view.viewerSeatId)
        val partnerPoseSuits = if (partnerSeat != null && view.board.poseIndex in view.board.placedTiles.indices) {
            val poseTile = view.board.placedTiles[view.board.poseIndex]
            if (poseTile.playedBySeat == partnerSeat) {
                setOf(poseTile.tile.low, poseTile.tile.high)
            } else {
                emptySet()
            }
        } else {
            emptySet()
        }

        val avgPips = if (unseen.isNotEmpty()) {
            unseen.sumOf { it.pipSum }.toDouble() / unseen.size
        } else {
            6.0
        }

        return TableBelief(
            unseenTiles = unseen,
            suitUnplayedTotal = suitUnplayedTotal,
            suitUnseenByOthers = suitUnseenByOthers,
            definiteVoidsBySeat = definiteBySeat,
            historicalVoidsBySeat = historicalBySeat.mapValues { it.value.toSet() },
            partnerPoseSuits = partnerPoseSuits,
            averageUnseenTilePips = avgPips,
        )
    }

    fun recentActionSummary(event: GameEvent, seatNames: Map<Int, String>): String = when (event) {
        is GameEvent.RoundStarted -> {
            val stakeText = if (event.roundStake > 1) " (${event.roundStake}-Point Game!)" else ""
            "Round ${event.roundNumber} started$stakeText"
        }
        is GameEvent.TilePosed -> {
            val slamText = if (event.slam) " slammed" else " posed"
            "${seatNames[event.seatId] ?: "Player"}$slamText ${event.tile}"
        }
        is GameEvent.TilePlayed -> {
            val slamText = if (event.slam) " SLAMMED" else " played"
            "${seatNames[event.seatId] ?: "Player"}$slamText ${event.tile}"
        }
        is GameEvent.BankDrawn -> {
            "${seatNames[event.seatId] ?: "Player"} drew from the Bank (${event.remainingBankCount} left)"
        }
        is GameEvent.TurnPassed -> {
            "${seatNames[event.seatId] ?: "Player"} knocked (Pass on ${event.leftEnd} / ${event.rightEnd})"
        }
        is GameEvent.RoundFinished -> {
            when (event.result.reason) {
                com.example.jamaicandominoes.engine.RoundEndReason.DOMINO ->
                    "${seatNames[event.result.winnerSeatId] ?: "Player"} called DOMINO!"
                com.example.jamaicandominoes.engine.RoundEndReason.BLOCKED_WIN ->
                    "Game locked! ${seatNames[event.result.winnerSeatId] ?: "Player"} won on count (${event.result.lowestPipValue} pips)"
                com.example.jamaicandominoes.engine.RoundEndReason.BLOCKED_TIE ->
                    "Locked game TIED at ${event.result.lowestPipValue} pips — next game worth ${event.result.nextRoundStake} points!"
            }
        }
    }
}
