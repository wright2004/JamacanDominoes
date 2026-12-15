package com.example.jamaicandominoes.engine

import kotlin.random.Random

data class EngineStepResult(
    val state: AuthoritativeGameState,
    val events: List<GameEvent>,
)

object DominoEngine {

    private val defaultNames4 = listOf("You", "Devon", "Marcia", "Buju")
    private val defaultNames3 = listOf("You", "Devon", "Marcia")
    private val defaultNames2 = listOf("You", "Devon")

    fun defaultPlayerNames(config: GameConfig): List<String> = when (config.playerCount) {
        2 -> defaultNames2
        3 -> defaultNames3
        else -> if (config.isPartners) {
            listOf("You", "Devon", "Marcia (Partner)", "Buju")
        } else {
            defaultNames4
        }
    }

    fun createMatch(
        config: GameConfig,
        playerNames: List<String> = defaultPlayerNames(config),
        humanSeats: Set<Int> = setOf(0),
        seed: Long = System.currentTimeMillis(),
        matchId: String = "match-$seed",
    ): AuthoritativeGameState {
        require(playerNames.size == config.playerCount) {
            "Expected ${config.playerCount} player names, got ${playerNames.size}"
        }
        val initialScores = if (config.isPartners) {
            mapOf(0 to 0, 1 to 0)
        } else {
            (0 until config.playerCount).associateWith { 0 }
        }
        return dealRound(
            matchId = matchId,
            config = config,
            playerNames = playerNames,
            humanSeats = humanSeats,
            seed = seed,
            roundNumber = 1,
            roundStake = 1,
            scoresByCompetitor = initialScores,
            lastRoundWinnerSeatId = null,
            previousPoserSeatId = 0,
            startingEventSeq = 0,
        )
    }

    fun startNextRound(
        previousState: AuthoritativeGameState,
        seedOffset: Long = 7919L,
    ): AuthoritativeGameState {
        require(previousState.phase == RoundPhase.ROUND_OVER) {
            "Can only start next round when phase is ROUND_OVER, got ${previousState.phase}"
        }
        val result = previousState.lastRoundResult
        val nextStake = result?.nextRoundStake ?: 1
        val nextWinner = result?.winnerSeatId
        return dealRound(
            matchId = previousState.matchId,
            config = previousState.config,
            playerNames = previousState.players.map { it.name },
            humanSeats = previousState.players.filter { it.isHuman }.map { it.seatId }.toSet(),
            seed = previousState.seed + (previousState.roundNumber * seedOffset),
            roundNumber = previousState.roundNumber + 1,
            roundStake = nextStake,
            scoresByCompetitor = previousState.scoresByCompetitor,
            lastRoundWinnerSeatId = nextWinner,
            previousPoserSeatId = previousState.poserSeatId,
            startingEventSeq = previousState.eventSeq,
        )
    }

    private fun dealRound(
        matchId: String,
        config: GameConfig,
        playerNames: List<String>,
        humanSeats: Set<Int>,
        seed: Long,
        roundNumber: Int,
        roundStake: Int,
        scoresByCompetitor: Map<Int, Int>,
        lastRoundWinnerSeatId: Int?,
        previousPoserSeatId: Int,
        startingEventSeq: Int,
    ): AuthoritativeGameState {
        val rng = Random(seed)
        val deck = Tile.fullDoubleSixSet().toMutableList()

        var removedTile: Tile? = null
        var removedIsPublic = true

        if (config.mode == GameMode.THREE_PLAYER_NINE) {
            when (config.removedCardMode) {
                RemovedCardMode.DOUBLE_BLANK -> {
                    removedTile = Tile.DOUBLE_BLANK
                    removedIsPublic = true
                    deck.remove(Tile.DOUBLE_BLANK)
                }
                RemovedCardMode.SPECIFIC_TILE -> {
                    removedTile = config.specificRemovedTile
                    removedIsPublic = true
                    deck.remove(config.specificRemovedTile)
                }
                RemovedCardMode.RANDOM_BLIND -> {
                    deck.shuffle(rng)
                    removedTile = deck.removeAt(0)
                    removedIsPublic = false
                }
            }
        }

        deck.shuffle(rng)

        val cardsPerPlayer = config.mode.cardsPerPlayer
        val players = (0 until config.playerCount).map { seatId ->
            val start = seatId * cardsPerPlayer
            val hand = deck.subList(start, start + cardsPerPlayer).sortedDescending()
            PlayerSeatState(
                seatId = seatId,
                name = playerNames[seatId],
                isHuman = seatId in humanSeats,
                hand = hand,
                drewSinceLastPass = false,
            )
        }

        val dealtCount = config.playerCount * cardsPerPlayer
        val bank = if (dealtCount < deck.size) {
            deck.subList(dealtCount, deck.size).toList()
        } else {
            emptyList()
        }

        val (poserSeatId, requiredPoseTile) = determineOpeningPoser(
            config = config,
            roundNumber = roundNumber,
            players = players,
            lastRoundWinnerSeatId = lastRoundWinnerSeatId,
        )

        val seq = startingEventSeq + 1
        val startEvent = GameEvent.RoundStarted(
            seq = seq,
            roundNumber = roundNumber,
            roundStake = roundStake,
            poserSeatId = poserSeatId,
            requiredPoseTile = requiredPoseTile,
            publicRemovedTile = if (removedIsPublic) removedTile else null,
            bankCount = bank.size,
        )

        return AuthoritativeGameState(
            matchId = matchId,
            config = config,
            seed = seed,
            roundNumber = roundNumber,
            roundStake = roundStake,
            phase = RoundPhase.IN_PROGRESS,
            players = players,
            board = BoardChain(),
            bank = bank,
            removedTile = removedTile,
            removedTileIsPublic = removedIsPublic,
            activeSeatId = poserSeatId,
            poserSeatId = poserSeatId,
            requiredPoseTile = requiredPoseTile,
            consecutivePasses = 0,
            moveNumber = 0,
            passHistory = emptyList(),
            scoresByCompetitor = scoresByCompetitor,
            lastRoundWinnerSeatId = lastRoundWinnerSeatId,
            lastRoundResult = null,
            eventSeq = seq,
            eventLog = listOf(startEvent),
        )
    }

    private fun determineOpeningPoser(
        config: GameConfig,
        roundNumber: Int,
        players: List<PlayerSeatState>,
        lastRoundWinnerSeatId: Int?,
    ): Pair<Int, Tile?> {
        // Double-Six starts Game 1 AND any 2+ point game after a blocked-game tie (lastRoundWinnerSeatId == null).
        val forceHighPose = roundNumber == 1 ||
            lastRoundWinnerSeatId == null ||
            config.poseRule == PoseRule.ALWAYS_DOUBLE_SIX
        if (!forceHighPose) {
            return lastRoundWinnerSeatId to null
        }

        // First look for [6|6]
        players.firstOrNull { Tile.DOUBLE_SIX in it.hand }?.let { holder ->
            return holder.seatId to Tile.DOUBLE_SIX
        }

        // Fallback (e.g. [6|6] is in Bank or removed): highest double in any hand
        var bestSeat = 0
        var bestDouble: Tile? = null
        for (p in players) {
            val maxDouble = p.hand.filter { it.isDouble }.maxOrNull()
            if (maxDouble != null && (bestDouble == null || maxDouble > bestDouble)) {
                bestDouble = maxDouble
                bestSeat = p.seatId
            }
        }
        if (bestDouble != null) {
            return bestSeat to bestDouble
        }

        // Ultimate fallback (no doubles dealt in 5-card Bank): highest pip-sum tile
        var bestTile: Tile? = null
        for (p in players) {
            for (tile in p.hand) {
                if (
                    bestTile == null ||
                    tile.pipSum > bestTile.pipSum ||
                    (tile.pipSum == bestTile.pipSum && tile > bestTile)
                ) {
                    bestTile = tile
                    bestSeat = p.seatId
                }
            }
        }
        return bestSeat to bestTile!!
    }

    fun nextSeat(config: GameConfig, seatId: Int): Int = when (config.turnDirection) {
        TurnDirection.COUNTER_CLOCKWISE -> (seatId + 1) % config.playerCount
        TurnDirection.CLOCKWISE -> (seatId - 1 + config.playerCount) % config.playerCount
    }

    fun legalMoves(state: AuthoritativeGameState, seatId: Int): List<LegalMove> {
        if (state.phase != RoundPhase.IN_PROGRESS || state.activeSeatId != seatId) {
            return emptyList()
        }
        val hand = state.players[seatId].hand
        if (state.board.isEmpty) {
            val required = state.requiredPoseTile
            return if (required != null && required in hand) {
                listOf(LegalMove(required, end = null))
            } else {
                hand.map { LegalMove(it, end = null) }
            }
        }
        val left = state.board.leftEnd!!
        val right = state.board.rightEnd!!
        return buildList {
            for (tile in hand) {
                val matchesLeft = tile.matches(left)
                val matchesRight = tile.matches(right)
                if (left == right) {
                    if (matchesRight) add(LegalMove(tile, BoardEnd.RIGHT))
                } else {
                    if (matchesLeft) add(LegalMove(tile, BoardEnd.LEFT))
                    if (matchesRight) add(LegalMove(tile, BoardEnd.RIGHT))
                }
            }
        }
    }

    fun canDrawFromBank(state: AuthoritativeGameState, seatId: Int): Boolean {
        if (state.phase != RoundPhase.IN_PROGRESS || state.activeSeatId != seatId) return false
        if (state.board.isEmpty) return false
        return legalMoves(state, seatId).isEmpty() && state.bank.isNotEmpty()
    }

    fun mustPass(state: AuthoritativeGameState, seatId: Int): Boolean {
        if (state.phase != RoundPhase.IN_PROGRESS || state.activeSeatId != seatId) return false
        if (state.board.isEmpty) return false
        return legalMoves(state, seatId).isEmpty() && state.bank.isEmpty()
    }

    fun applyCommand(
        state: AuthoritativeGameState,
        command: GameCommand,
    ): EngineStepResult {
        require(state.phase == RoundPhase.IN_PROGRESS) { "Round is not in progress (${state.phase})" }
        require(command.seatId == state.activeSeatId) {
            "Not seat ${command.seatId}'s turn (active seat is ${state.activeSeatId})"
        }

        return when (command) {
            is GameCommand.PoseTile -> handlePose(state, command)
            is GameCommand.PlayTile -> handlePlay(state, command)
            is GameCommand.DrawFromBank -> handleDraw(state, command)
            is GameCommand.PassTurn -> handlePass(state, command)
        }
    }

    private fun handlePose(
        state: AuthoritativeGameState,
        command: GameCommand.PoseTile,
    ): EngineStepResult {
        require(state.board.isEmpty) { "Board is not empty; cannot PoseTile" }
        val player = state.players[command.seatId]
        require(command.tile in player.hand) { "Seat ${command.seatId} does not hold ${command.tile}" }
        state.requiredPoseTile?.let { required ->
            require(command.tile == required) { "Must pose $required, got ${command.tile}" }
        }

        val updatedHand = player.hand - command.tile
        val updatedPlayers = state.players.toMutableList().apply {
            this[command.seatId] = player.copy(hand = updatedHand)
        }
        val updatedBoard = state.board.placePose(command.tile, command.seatId, command.slam)
        val nextSeq = state.eventSeq + 1
        val poseEvent = GameEvent.TilePosed(
            seq = nextSeq,
            seatId = command.seatId,
            tile = command.tile,
            slam = command.slam,
        )

        val baseState = state.copy(
            players = updatedPlayers,
            board = updatedBoard,
            activeSeatId = nextSeat(state.config, command.seatId),
            consecutivePasses = 0,
            moveNumber = state.moveNumber + 1,
            eventSeq = nextSeq,
            eventLog = state.eventLog + poseEvent,
        )

        return when {
            updatedHand.isEmpty() -> finishWithDomino(baseState, command.seatId, listOf(poseEvent))
            isBoardDeadLocked(updatedBoard, if (state.removedTileIsPublic) state.removedTile else null) ->
                finishWithBlock(baseState, listOf(poseEvent))
            else -> EngineStepResult(baseState, listOf(poseEvent))
        }
    }

    private fun handlePlay(
        state: AuthoritativeGameState,
        command: GameCommand.PlayTile,
    ): EngineStepResult {
        require(!state.board.isEmpty) { "Board is empty; use PoseTile for opening play" }
        val player = state.players[command.seatId]
        require(command.tile in player.hand) { "Seat ${command.seatId} does not hold ${command.tile}" }

        val targetValue = when (command.end) {
            BoardEnd.LEFT -> state.board.leftEnd!!
            BoardEnd.RIGHT -> state.board.rightEnd!!
        }
        require(command.tile.matches(targetValue)) {
            "Tile ${command.tile} does not match ${command.end} end ($targetValue)"
        }

        val updatedHand = player.hand - command.tile
        val updatedPlayers = state.players.toMutableList().apply {
            this[command.seatId] = player.copy(hand = updatedHand)
        }
        val updatedBoard = state.board.placeOnEnd(
            tile = command.tile,
            end = command.end,
            seatId = command.seatId,
            slam = command.slam,
        )
        val nextSeq = state.eventSeq + 1
        val playEvent = GameEvent.TilePlayed(
            seq = nextSeq,
            seatId = command.seatId,
            tile = command.tile,
            end = command.end,
            slam = command.slam,
        )

        val baseState = state.copy(
            players = updatedPlayers,
            board = updatedBoard,
            activeSeatId = nextSeat(state.config, command.seatId),
            consecutivePasses = 0,
            moveNumber = state.moveNumber + 1,
            eventSeq = nextSeq,
            eventLog = state.eventLog + playEvent,
        )

        return when {
            updatedHand.isEmpty() -> finishWithDomino(baseState, command.seatId, listOf(playEvent))
            isBoardDeadLocked(updatedBoard, if (state.removedTileIsPublic) state.removedTile else null) ->
                finishWithBlock(baseState, listOf(playEvent))
            else -> EngineStepResult(baseState, listOf(playEvent))
        }
    }

    private fun handleDraw(
        state: AuthoritativeGameState,
        command: GameCommand.DrawFromBank,
    ): EngineStepResult {
        require(canDrawFromBank(state, command.seatId)) {
            "Seat ${command.seatId} cannot draw from Bank right now"
        }
        val drawnTile = state.bank.first()
        val remainingBank = state.bank.drop(1)
        val player = state.players[command.seatId]
        val updatedHand = (player.hand + drawnTile).sortedDescending()
        val updatedPlayers = state.players.toMutableList().apply {
            this[command.seatId] = player.copy(
                hand = updatedHand,
                drewSinceLastPass = true,
            )
        }

        val nextSeq = state.eventSeq + 1
        val drawEvent = GameEvent.BankDrawn(
            seq = nextSeq,
            seatId = command.seatId,
            remainingBankCount = remainingBank.size,
        )
        val updatedState = state.copy(
            players = updatedPlayers,
            bank = remainingBank,
            eventSeq = nextSeq,
            eventLog = state.eventLog + drawEvent,
        )
        return EngineStepResult(updatedState, listOf(drawEvent))
    }

    private fun handlePass(
        state: AuthoritativeGameState,
        command: GameCommand.PassTurn,
    ): EngineStepResult {
        require(mustPass(state, command.seatId)) {
            "Seat ${command.seatId} cannot pass (has legal move or Bank still has tiles)"
        }
        val left = state.board.leftEnd!!
        val right = state.board.rightEnd!!
        val passRecord = PassRecord(
            seatId = command.seatId,
            leftEnd = left,
            rightEnd = right,
            moveNumber = state.moveNumber,
        )
        val player = state.players[command.seatId]
        val updatedPlayers = state.players.toMutableList().apply {
            this[command.seatId] = player.copy(drewSinceLastPass = false)
        }
        val newConsecutivePasses = state.consecutivePasses + 1
        val nextSeq = state.eventSeq + 1
        val passEvent = GameEvent.TurnPassed(
            seq = nextSeq,
            seatId = command.seatId,
            leftEnd = left,
            rightEnd = right,
        )
        val baseState = state.copy(
            players = updatedPlayers,
            activeSeatId = nextSeat(state.config, command.seatId),
            consecutivePasses = newConsecutivePasses,
            moveNumber = state.moveNumber + 1,
            passHistory = state.passHistory + passRecord,
            eventSeq = nextSeq,
            eventLog = state.eventLog + passEvent,
        )

        val nextPlayerAlsoCannotPlay =
            state.bank.isEmpty() &&
                newConsecutivePasses >= state.config.playerCount - 1 &&
                legalMoves(baseState, baseState.activeSeatId).isEmpty()

        return if (
            (newConsecutivePasses >= state.config.playerCount && state.bank.isEmpty()) ||
            nextPlayerAlsoCannotPlay
        ) {
            finishWithBlock(baseState, listOf(passEvent))
        } else {
            EngineStepResult(baseState, listOf(passEvent))
        }
    }

    /**
     * Returns true when NO unplayed tile in the Double-Six set (excluding any publicly removed tile)
     * can match either open end of [board]. At that moment the game is mathematically locked,
     * even if leftover non-matching tiles remain in the Bank, so we end and count immediately.
     */
    fun isBoardDeadLocked(board: BoardChain, publicRemovedTile: Tile?): Boolean {
        val left = board.leftEnd ?: return false
        val right = board.rightEnd ?: return false
        val played = board.placedTiles.map { it.tile }.toSet()
        return Tile.fullDoubleSixSet().none { tile ->
            tile !in played &&
                tile != publicRemovedTile &&
                (tile.matches(left) || tile.matches(right))
        }
    }

    private fun finishWithDomino(
        state: AuthoritativeGameState,
        winnerSeatId: Int,
        priorEvents: List<GameEvent>,
    ): EngineStepResult {
        val winnerTeamId = state.config.teamIdForSeat(winnerSeatId)
        val points = state.roundStake
        val updatedScores = state.scoresByCompetitor.toMutableMap().apply {
            this[winnerTeamId] = (this[winnerTeamId] ?: 0) + points
        }
        val newWinnerScore = updatedScores[winnerTeamId] ?: 0
        val matchWon = newWinnerScore >= state.config.targetPoints
        val isSixLove = matchWon &&
            state.config.targetPoints >= 6 &&
            newWinnerScore >= 6 &&
            updatedScores.filterKeys { it != winnerTeamId }.values.all { it == 0 }

        val result = RoundResult(
            roundNumber = state.roundNumber,
            reason = RoundEndReason.DOMINO,
            winnerSeatId = winnerSeatId,
            winnerTeamId = winnerTeamId,
            pointsAwarded = points,
            nextRoundStake = 1,
            handPipCounts = state.players.associate { it.seatId to it.pipTotal },
            revealedHands = state.players.associate { it.seatId to it.hand },
            lowestPipValue = 0,
            hiddenRemovedTileRevealed = if (!state.removedTileIsPublic) state.removedTile else null,
            isSixLoveMatchWin = isSixLove,
        )

        val finishSeq = state.eventSeq + 1
        val finishEvent = GameEvent.RoundFinished(seq = finishSeq, result = result)
        val finalState = state.copy(
            phase = if (matchWon) RoundPhase.MATCH_OVER else RoundPhase.ROUND_OVER,
            scoresByCompetitor = updatedScores,
            lastRoundWinnerSeatId = winnerSeatId,
            lastRoundResult = result,
            eventSeq = finishSeq,
            eventLog = state.eventLog + finishEvent,
        )
        return EngineStepResult(finalState, priorEvents + finishEvent)
    }

    /**
     * Jamaican Blocked / Locked Game rule:
     * - Lowest INDIVIDUAL hand pip total wins (in both Cut Throat and Partners 2v2).
     * - Tie between competing players (or opposing teams in 2v2):
     *   0 points awarded, next round stake increases by +1 (so normal 1-pt game -> 2 points next game!).
     */
    private fun finishWithBlock(
        state: AuthoritativeGameState,
        priorEvents: List<GameEvent>,
    ): EngineStepResult {
        val pipCounts = state.players.associate { it.seatId to it.pipTotal }
        val minPips = pipCounts.values.min()
        val lowestSeats = state.players.filter { it.pipTotal == minPips }.map { it.seatId }
        val lowestTeams = lowestSeats.map { state.config.teamIdForSeat(it) }.distinct()

        val finishSeq = state.eventSeq + 1

        if (lowestTeams.size > 1) {
            // Blocked-game TIE -> 0 points now, next game worth +1 more point (2 points after first tie)
            val nextStake = state.roundStake + 1
            val result = RoundResult(
                roundNumber = state.roundNumber,
                reason = RoundEndReason.BLOCKED_TIE,
                winnerSeatId = null,
                winnerTeamId = null,
                pointsAwarded = 0,
                nextRoundStake = nextStake,
                handPipCounts = pipCounts,
                revealedHands = state.players.associate { it.seatId to it.hand },
                lowestPipValue = minPips,
                tiedSeatIds = lowestSeats,
                hiddenRemovedTileRevealed = if (!state.removedTileIsPublic) state.removedTile else null,
                isSixLoveMatchWin = false,
            )
            val finishEvent = GameEvent.RoundFinished(seq = finishSeq, result = result)
            val finalState = state.copy(
                phase = RoundPhase.ROUND_OVER,
                lastRoundWinnerSeatId = null,
                lastRoundResult = result,
                eventSeq = finishSeq,
                eventLog = state.eventLog + finishEvent,
            )
            return EngineStepResult(finalState, priorEvents + finishEvent)
        }

        // Single winning individual or winning team
        val winnerTeamId = lowestTeams.first()
        val winnerSeatId = lowestSeats.first()
        val points = state.roundStake
        val updatedScores = state.scoresByCompetitor.toMutableMap().apply {
            this[winnerTeamId] = (this[winnerTeamId] ?: 0) + points
        }
        val newWinnerScore = updatedScores[winnerTeamId] ?: 0
        val matchWon = newWinnerScore >= state.config.targetPoints
        val isSixLove = matchWon &&
            state.config.targetPoints >= 6 &&
            newWinnerScore >= 6 &&
            updatedScores.filterKeys { it != winnerTeamId }.values.all { it == 0 }

        val result = RoundResult(
            roundNumber = state.roundNumber,
            reason = RoundEndReason.BLOCKED_WIN,
            winnerSeatId = winnerSeatId,
            winnerTeamId = winnerTeamId,
            pointsAwarded = points,
            nextRoundStake = 1,
            handPipCounts = pipCounts,
            revealedHands = state.players.associate { it.seatId to it.hand },
            lowestPipValue = minPips,
            tiedSeatIds = if (lowestSeats.size > 1) lowestSeats else emptyList(),
            hiddenRemovedTileRevealed = if (!state.removedTileIsPublic) state.removedTile else null,
            isSixLoveMatchWin = isSixLove,
        )
        val finishEvent = GameEvent.RoundFinished(seq = finishSeq, result = result)
        val finalState = state.copy(
            phase = if (matchWon) RoundPhase.MATCH_OVER else RoundPhase.ROUND_OVER,
            scoresByCompetitor = updatedScores,
            lastRoundWinnerSeatId = winnerSeatId,
            lastRoundResult = result,
            eventSeq = finishSeq,
            eventLog = state.eventLog + finishEvent,
        )
        return EngineStepResult(finalState, priorEvents + finishEvent)
    }

    /**
     * Fog-of-war projection for [viewerSeatId].
     * Guarantees hidden opponent hands and Bank contents never leak unless the round ended
     * or local offline Training X-Ray Study Mode is explicitly enabled.
     */
    fun projectForViewer(
        state: AuthoritativeGameState,
        viewerSeatId: Int,
        revealAllForTrainingXRay: Boolean = false,
    ): PlayerViewState {
        val revealHands = state.phase != RoundPhase.IN_PROGRESS ||
            (revealAllForTrainingXRay && state.config.trainingModeEnabled)

        val summaries = state.players.map { seat ->
            val teamId = state.config.teamIdForSeat(seat.seatId)
            PublicPlayerSummary(
                seatId = seat.seatId,
                name = seat.name,
                isHuman = seat.isHuman,
                teamId = teamId,
                tileCount = seat.hand.size,
                score = state.scoresByCompetitor[teamId] ?: 0,
                drewSinceLastPass = seat.drewSinceLastPass,
                revealedHand = if (revealHands || seat.seatId == viewerSeatId) seat.hand else null,
            )
        }

        return PlayerViewState(
            matchId = state.matchId,
            viewerSeatId = viewerSeatId,
            config = state.config,
            roundNumber = state.roundNumber,
            roundStake = state.roundStake,
            phase = state.phase,
            viewerHand = state.players[viewerSeatId].hand,
            players = summaries,
            board = state.board,
            bankCount = state.bank.size,
            publicRemovedTile = if (state.removedTileIsPublic) state.removedTile else null,
            hasHiddenRemovedTile = state.removedTile != null && !state.removedTileIsPublic,
            activeSeatId = state.activeSeatId,
            poserSeatId = state.poserSeatId,
            requiredPoseTile = state.requiredPoseTile,
            legalMovesForViewer = legalMoves(state, viewerSeatId),
            viewerCanDraw = canDrawFromBank(state, viewerSeatId),
            viewerMustPass = mustPass(state, viewerSeatId),
            passHistory = state.passHistory,
            scoresByCompetitor = state.scoresByCompetitor,
            lastRoundResult = state.lastRoundResult,
            recentEvents = state.eventLog.takeLast(12),
            xRayBank = if (revealAllForTrainingXRay && state.config.trainingModeEnabled) state.bank else null,
        )
    }
}
