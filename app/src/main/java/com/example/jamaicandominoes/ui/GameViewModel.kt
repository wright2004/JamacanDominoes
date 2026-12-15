package com.example.jamaicandominoes.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.jamaicandominoes.ai.BeliefTracker
import com.example.jamaicandominoes.ai.CoachingSnapshot
import com.example.jamaicandominoes.ai.DominoAiPlayer
import com.example.jamaicandominoes.ai.MoveEvaluation
import com.example.jamaicandominoes.ai.MoveQuality
import com.example.jamaicandominoes.ai.RecordedHumanDecision
import com.example.jamaicandominoes.ai.RoundCoachingRecap
import com.example.jamaicandominoes.ai.StrategyCoach
import com.example.jamaicandominoes.data.AppSettings
import com.example.jamaicandominoes.data.GameRepository
import com.example.jamaicandominoes.data.LifetimeStats
import com.example.jamaicandominoes.data.SoundAndHapticsManager
import com.example.jamaicandominoes.engine.AuthoritativeGameState
import com.example.jamaicandominoes.engine.BoardEnd
import com.example.jamaicandominoes.engine.DominoEngine
import com.example.jamaicandominoes.engine.GameCommand
import com.example.jamaicandominoes.engine.GameConfig
import com.example.jamaicandominoes.engine.GameEvent
import com.example.jamaicandominoes.engine.LegalMove
import com.example.jamaicandominoes.engine.PlayerController
import com.example.jamaicandominoes.engine.PlayerViewState
import com.example.jamaicandominoes.engine.RoundEndReason
import com.example.jamaicandominoes.engine.RoundPhase
import com.example.jamaicandominoes.engine.Tile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingBlunderWarning(
    val chosenEval: MoveEvaluation,
    val bestEval: MoveEvaluation,
    val slam: Boolean,
)

data class PassAlert(
    val seatId: Int,
    val playerName: String,
    val leftEnd: Int,
    val rightEnd: Int,
    val isPartner: Boolean,
)

data class GameUiState(
    val viewState: PlayerViewState? = null,
    val coaching: CoachingSnapshot? = null,
    val selectedTile: Tile? = null,
    val slamArmed: Boolean = false,
    val slamTriggerCount: Int = 0,
    val xRayEnabled: Boolean = false,
    val hintRequestedThisTurn: Boolean = false,
    val showCoachSheet: Boolean = false,
    val pendingBlunder: PendingBlunderWarning? = null,
    val activePassAlert: PassAlert? = null,
    val statusBanner: String = "",
    val seatCallouts: Map<Int, String> = emptyMap(),
    val canUndo: Boolean = false,
    val roundRecap: RoundCoachingRecap? = null,
    val settings: AppSettings = AppSettings(),
    val stats: LifetimeStats = LifetimeStats(),
    val hasSavedMatch: Boolean = false,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameRepository(application)
    private val soundHaptics = SoundAndHapticsManager(application)

    private val localViewerSeatId = 0
    private var authoritativeState: AuthoritativeGameState? = null
    private var aiControllers: Map<Int, PlayerController> = emptyMap()
    private var aiTurnJob: Job? = null
    private var passAlertJob: Job? = null

    private val undoStack = ArrayDeque<AuthoritativeGameState>()
    private val roundDecisions = mutableListOf<RecordedHumanDecision>()

    private val _uiState = MutableStateFlow(
        GameUiState(
            settings = repository.settings.value,
            stats = repository.stats.value,
            hasSavedMatch = repository.hasSavedMatch.value,
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.settings.collect { s ->
                _uiState.update { it.copy(settings = s) }
            }
        }
        viewModelScope.launch {
            repository.stats.collect { st ->
                _uiState.update { it.copy(stats = st) }
            }
        }
        viewModelScope.launch {
            repository.hasSavedMatch.collect { has ->
                _uiState.update { it.copy(hasSavedMatch = has) }
            }
        }
    }

    fun startNewMatch(config: GameConfig) {
        aiTurnJob?.cancel()
        passAlertJob?.cancel()
        undoStack.clear()
        roundDecisions.clear()

        val state = DominoEngine.createMatch(config = config)
        authoritativeState = state
        rebuildAiControllers(state)
        repository.saveActiveMatch(state)

        publishState(
            state = state,
            banner = buildRoundStartBanner(state),
            resetSelection = true,
            xRayOverride = false,
            recapOverride = null,
        )
        scheduleAiTurnIfNeeded()
    }

    fun resumeSavedMatch(): Boolean {
        val saved = repository.loadSavedMatch() ?: return false
        aiTurnJob?.cancel()
        passAlertJob?.cancel()
        undoStack.clear()
        roundDecisions.clear()

        authoritativeState = saved
        rebuildAiControllers(saved)
        publishState(
            state = saved,
            banner = "Resumed Round ${saved.roundNumber}",
            resetSelection = true,
            xRayOverride = false,
            recapOverride = null,
        )
        scheduleAiTurnIfNeeded()
        return true
    }

    fun startNextRound() {
        val current = authoritativeState ?: return
        if (current.phase != RoundPhase.ROUND_OVER) return

        aiTurnJob?.cancel()
        passAlertJob?.cancel()
        undoStack.clear()
        roundDecisions.clear()

        val next = DominoEngine.startNextRound(current)
        authoritativeState = next
        repository.saveActiveMatch(next)

        publishState(
            state = next,
            banner = buildRoundStartBanner(next),
            resetSelection = true,
            recapOverride = null,
        )
        scheduleAiTurnIfNeeded()
    }

    fun onTileTapped(tile: Tile) {
        val state = authoritativeState ?: return
        val view = _uiState.value.viewState ?: return
        if (!view.isViewersTurn) return

        val movesForTile = view.legalMovesForViewer.filter { it.tile == tile }
        if (movesForTile.isEmpty()) return

        if (movesForTile.size == 1) {
            val onlyMove = movesForTile.first()
            attemptHumanMove(onlyMove, slam = _uiState.value.slamArmed)
        } else {
            // Fits both distinct ends: select tile so user taps L or R end target
            if (_uiState.value.selectedTile == tile) {
                // Tapping again cancels selection
                _uiState.update { it.copy(selectedTile = null) }
            } else {
                _uiState.update {
                    it.copy(
                        selectedTile = tile,
                        statusBanner = "Tap Left (${view.board.leftEnd}) or Right (${view.board.rightEnd}) end to place $tile",
                    )
                }
            }
        }
    }

    fun onBoardEndSelected(end: BoardEnd) {
        val selected = _uiState.value.selectedTile ?: return
        val view = _uiState.value.viewState ?: return
        if (!view.isViewersTurn) return

        val matchingMove = view.legalMovesForViewer.firstOrNull { it.tile == selected && it.end == end }
            ?: return
        attemptHumanMove(matchingMove, slam = _uiState.value.slamArmed)
    }

    fun onDrawFromBank() {
        val state = authoritativeState ?: return
        val view = _uiState.value.viewState ?: return
        if (!view.isViewersTurn || !view.viewerCanDraw) return

        if (state.config.trainingModeEnabled) {
            undoStack.addLast(state)
        }
        executeCommand(GameCommand.DrawFromBank(localViewerSeatId))
    }

    fun onPassTurn() {
        val state = authoritativeState ?: return
        val view = _uiState.value.viewState ?: return
        if (!view.isViewersTurn || !view.viewerMustPass) return

        if (state.config.trainingModeEnabled) {
            undoStack.addLast(state)
        }
        executeCommand(GameCommand.PassTurn(localViewerSeatId))
    }

    fun toggleSlamArmed() {
        _uiState.update { it.copy(slamArmed = !it.slamArmed) }
    }

    fun toggleTrainingModeInMatch() {
        val current = authoritativeState ?: return
        val toggled = current.copy(
            config = current.config.copy(trainingModeEnabled = !current.config.trainingModeEnabled)
        )
        authoritativeState = toggled
        repository.saveActiveMatch(toggled)
        publishState(
            state = toggled,
            banner = if (toggled.config.trainingModeEnabled) "Training Coach enabled" else "Training Coach paused",
            xRayOverride = if (!toggled.config.trainingModeEnabled) false else _uiState.value.xRayEnabled,
        )
    }

    fun toggleXRayStudyMode() {
        val current = authoritativeState ?: return
        if (!current.config.trainingModeEnabled) return
        val newXRay = !_uiState.value.xRayEnabled
        publishState(
            state = current,
            banner = if (newXRay) "X-Ray Study Mode ON (all hands visible)" else "X-Ray Study Mode OFF",
            xRayOverride = newXRay,
        )
    }

    fun requestHint() {
        _uiState.update {
            it.copy(
                hintRequestedThisTurn = true,
                showCoachSheet = true,
            )
        }
    }

    fun dismissCoachSheet() {
        _uiState.update { it.copy(showCoachSheet = false) }
    }

    fun playRecommendedMoveFromCoach() {
        val best = _uiState.value.coaching?.bestMove ?: return
        _uiState.update { it.copy(showCoachSheet = false, pendingBlunder = null) }
        commitHumanMove(best.move, slam = _uiState.value.slamArmed, skipBlunderGuard = true)
    }

    fun confirmBlunderMoveAnyway() {
        val pending = _uiState.value.pendingBlunder ?: return
        _uiState.update { it.copy(pendingBlunder = null) }
        commitHumanMove(pending.chosenEval.move, slam = pending.slam, skipBlunderGuard = true)
    }

    fun dismissBlunderWarning() {
        _uiState.update { it.copy(pendingBlunder = null) }
    }

    fun dismissPassAlertIfHumansTurn() {
        val view = _uiState.value.viewState ?: return
        if (view.isViewersTurn && _uiState.value.activePassAlert != null) {
            passAlertJob?.cancel()
            _uiState.update { it.copy(activePassAlert = null) }
        }
    }

    fun undoLastHumanTurn() {
        val current = authoritativeState ?: return
        if (!current.config.trainingModeEnabled || undoStack.isEmpty()) return

        aiTurnJob?.cancel()
        passAlertJob?.cancel()
        val restored = undoStack.removeLast()
        if (roundDecisions.isNotEmpty() && roundDecisions.last().moveNumber >= restored.moveNumber) {
            roundDecisions.removeAt(roundDecisions.lastIndex)
        }
        authoritativeState = restored
        repository.saveActiveMatch(restored)
        publishState(
            state = restored,
            banner = "Undid last turn — try a different play!",
            resetSelection = true,
            recapOverride = null,
        )
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        repository.updateSettings(transform)
    }

    fun resetStats() {
        repository.resetStats()
    }

    fun leaveMatchKeepSaved() {
        aiTurnJob?.cancel()
        passAlertJob?.cancel()
    }

    private fun attemptHumanMove(move: LegalMove, slam: Boolean) {
        commitHumanMove(move, slam = slam, skipBlunderGuard = false)
    }

    private fun commitHumanMove(
        move: LegalMove,
        slam: Boolean,
        skipBlunderGuard: Boolean,
    ) {
        val state = authoritativeState ?: return
        val coaching = _uiState.value.coaching

        if (state.config.trainingModeEnabled && coaching != null && coaching.rankedMoves.size > 1) {
            val chosenEval = coaching.rankedMoves.firstOrNull { it.move == move }
            val bestEval = coaching.bestMove
            if (
                !skipBlunderGuard &&
                _uiState.value.settings.blunderGuardInTraining &&
                chosenEval != null &&
                bestEval != null &&
                chosenEval.quality == MoveQuality.BLUNDER
            ) {
                _uiState.update {
                    it.copy(
                        pendingBlunder = PendingBlunderWarning(
                            chosenEval = chosenEval,
                            bestEval = bestEval,
                            slam = slam,
                        )
                    )
                }
                return
            }

            if (chosenEval != null && bestEval != null) {
                roundDecisions += RecordedHumanDecision(
                    moveNumber = state.moveNumber,
                    chosenMove = move,
                    evaluation = chosenEval,
                    bestEvaluation = bestEval,
                )
            }
        }

        if (state.config.trainingModeEnabled) {
            undoStack.addLast(state)
        }

        val command = if (move.isPose || state.board.isEmpty) {
            GameCommand.PoseTile(seatId = localViewerSeatId, tile = move.tile, slam = slam)
        } else {
            GameCommand.PlayTile(
                seatId = localViewerSeatId,
                tile = move.tile,
                end = move.end!!,
                slam = slam,
            )
        }
        executeCommand(command)
    }

    private fun executeCommand(command: GameCommand) {
        val current = authoritativeState ?: return
        val step = DominoEngine.applyCommand(current, command)
        val nextState = step.state
        authoritativeState = nextState

        val settings = _uiState.value.settings
        var slamIncrement = 0
        val callouts = mutableMapOf<Int, String>()
        val seatNames = nextState.players.associate { it.seatId to it.name }
        var lastBanner = _uiState.value.statusBanner
        var opponentPassAlert: PassAlert? = null

        for (event in step.events) {
            lastBanner = BeliefTracker.recentActionSummary(event, seatNames)
            when (event) {
                is GameEvent.TilePosed -> {
                    if (event.slam) {
                        slamIncrement++
                        callouts[event.seatId] = "SLAM!"
                        soundHaptics.playTableSlam(settings.soundEnabled, settings.hapticsEnabled)
                    } else {
                        callouts[event.seatId] = "POSE"
                        soundHaptics.playTileClack(settings.soundEnabled, settings.hapticsEnabled)
                    }
                }
                is GameEvent.TilePlayed -> {
                    if (event.slam) {
                        slamIncrement++
                        callouts[event.seatId] = "SLAM!"
                        soundHaptics.playTableSlam(settings.soundEnabled, settings.hapticsEnabled)
                    } else {
                        soundHaptics.playTileClack(settings.soundEnabled, settings.hapticsEnabled)
                    }
                }
                is GameEvent.BankDrawn -> {
                    callouts[event.seatId] = "DREW"
                    soundHaptics.playBankDraw(settings.soundEnabled, settings.hapticsEnabled)
                }
                is GameEvent.TurnPassed -> {
                    callouts[event.seatId] = "PASS!"
                    soundHaptics.playKnockPass(settings.soundEnabled, settings.hapticsEnabled)
                    if (event.seatId != localViewerSeatId && nextState.phase == RoundPhase.IN_PROGRESS) {
                        val isPartner = nextState.config.isPartners &&
                            nextState.config.teamIdForSeat(event.seatId) == nextState.config.teamIdForSeat(localViewerSeatId)
                        opponentPassAlert = PassAlert(
                            seatId = event.seatId,
                            playerName = seatNames[event.seatId] ?: "Player",
                            leftEnd = event.leftEnd,
                            rightEnd = event.rightEnd,
                            isPartner = isPartner,
                        )
                    }
                }
                is GameEvent.RoundFinished -> {
                    soundHaptics.playWinFanfare(settings.soundEnabled, settings.hapticsEnabled)
                    recordStatsOnRoundFinished(nextState)
                }
                is GameEvent.RoundStarted -> Unit
            }
        }

        val recap = if (nextState.phase != RoundPhase.IN_PROGRESS && nextState.config.trainingModeEnabled) {
            StrategyCoach.buildRoundRecap(roundDecisions)
        } else {
            null
        }

        if (nextState.phase == RoundPhase.MATCH_OVER) {
            repository.clearSavedMatch()
        } else {
            repository.saveActiveMatch(nextState)
        }

        passAlertJob?.cancel()
        publishState(
            state = nextState,
            banner = lastBanner,
            resetSelection = true,
            slamDelta = slamIncrement,
            callouts = callouts,
            passAlertOverride = opponentPassAlert,
            recapOverride = recap,
        )

        if (opponentPassAlert != null) {
            // Pause for at least 3 seconds whenever another player passes so the user can clearly
            // hear the knock and note which numbers that player does not have!
            passAlertJob = viewModelScope.launch {
                delay(OPPONENT_PASS_PAUSE_MS)
                _uiState.update { it.copy(activePassAlert = null) }
                scheduleAiTurnIfNeeded()
            }
        } else {
            scheduleAiTurnIfNeeded()
        }
    }

    private fun scheduleAiTurnIfNeeded() {
        val state = authoritativeState ?: return
        if (state.phase != RoundPhase.IN_PROGRESS) return
        val active = state.activePlayer
        if (active.isHuman) return

        aiTurnJob?.cancel()
        aiTurnJob = viewModelScope.launch {
            val delayMs = if (DominoEngine.canDrawFromBank(state, active.seatId)) 420L else 640L
            delay(delayMs)
            val latest = authoritativeState ?: return@launch
            if (latest.phase != RoundPhase.IN_PROGRESS || latest.activeSeatId != active.seatId) return@launch

            val controller = aiControllers[active.seatId] ?: return@launch
            val aiView = DominoEngine.projectForViewer(latest, active.seatId, revealAllForTrainingXRay = false)
            val command = controller.chooseCommand(aiView)
            executeCommand(command)
        }
    }

    private fun rebuildAiControllers(state: AuthoritativeGameState) {
        aiControllers = state.players
            .filter { !it.isHuman }
            .associate { seat ->
                seat.seatId to DominoAiPlayer(
                    seatId = seat.seatId,
                    difficulty = state.config.aiDifficulty,
                )
            }
    }

    private fun publishState(
        state: AuthoritativeGameState,
        banner: String,
        resetSelection: Boolean = false,
        slamDelta: Int = 0,
        callouts: Map<Int, String> = emptyMap(),
        xRayOverride: Boolean? = null,
        passAlertOverride: PassAlert? = null,
        recapOverride: RoundCoachingRecap? = _uiState.value.roundRecap,
    ) {
        val effectiveXRay = xRayOverride ?: _uiState.value.xRayEnabled
        val view = DominoEngine.projectForViewer(
            state = state,
            viewerSeatId = localViewerSeatId,
            revealAllForTrainingXRay = effectiveXRay,
        )
        val coaching = if (state.config.trainingModeEnabled && state.phase == RoundPhase.IN_PROGRESS) {
            StrategyCoach.evaluatePosition(view)
        } else {
            null
        }

        _uiState.update { current ->
            current.copy(
                viewState = view,
                coaching = coaching,
                selectedTile = if (resetSelection) null else current.selectedTile,
                slamArmed = if (resetSelection) false else current.slamArmed,
                slamTriggerCount = current.slamTriggerCount + slamDelta,
                xRayEnabled = effectiveXRay,
                hintRequestedThisTurn = if (resetSelection) false else current.hintRequestedThisTurn,
                showCoachSheet = if (resetSelection) false else current.showCoachSheet,
                activePassAlert = passAlertOverride,
                statusBanner = banner,
                seatCallouts = callouts,
                canUndo = state.config.trainingModeEnabled && undoStack.isNotEmpty() && state.phase == RoundPhase.IN_PROGRESS,
                roundRecap = recapOverride,
            )
        }
    }

    private fun recordStatsOnRoundFinished(state: AuthoritativeGameState) {
        val result = state.lastRoundResult ?: return
        val humanTeam = state.config.teamIdForSeat(localViewerSeatId)
        val humanWonRound = result.winnerTeamId == humanTeam
        val matchFinished = state.phase == RoundPhase.MATCH_OVER
        val trainingRecap = if (state.config.trainingModeEnabled && roundDecisions.isNotEmpty()) {
            StrategyCoach.buildRoundRecap(roundDecisions)
        } else {
            null
        }

        repository.updateStats { s ->
            s.copy(
                matchesPlayed = s.matchesPlayed + if (matchFinished) 1 else 0,
                matchesWon = s.matchesWon + if (matchFinished && humanWonRound) 1 else 0,
                sixLoveWins = s.sixLoveWins + if (matchFinished && humanWonRound && result.isSixLoveMatchWin) 1 else 0,
                roundsWonByDomino = s.roundsWonByDomino + if (humanWonRound && result.reason == RoundEndReason.DOMINO) 1 else 0,
                roundsWonByBlock = s.roundsWonByBlock + if (humanWonRound && result.reason == RoundEndReason.BLOCKED_WIN) 1 else 0,
                twoPointCarryoverWins = s.twoPointCarryoverWins + if (humanWonRound && result.pointsAwarded >= 2) 1 else 0,
                trainingRoundsCompleted = s.trainingRoundsCompleted + if (trainingRecap != null) 1 else 0,
                cumulativeTrainingAccuracy = s.cumulativeTrainingAccuracy + (trainingRecap?.accuracyPercent ?: 0),
            )
        }
    }

    private fun buildRoundStartBanner(state: AuthoritativeGameState): String {
        val poser = state.players[state.poserSeatId].name
        val stakePrefix = if (state.roundStake >= 2) "${state.roundStake}-POINT GAME! " else ""
        val tileHint = state.requiredPoseTile?.let { " with $it" } ?: ""
        return "${stakePrefix}Round ${state.roundNumber} · $poser to pose$tileHint"
    }

    private companion object {
        const val OPPONENT_PASS_PAUSE_MS = 3200L
    }
}
