package com.example.jamaicandominoes.ai

import com.example.jamaicandominoes.engine.AiDifficulty
import com.example.jamaicandominoes.engine.GameCommand
import com.example.jamaicandominoes.engine.PlayerController
import com.example.jamaicandominoes.engine.PlayerViewState
import kotlin.random.Random

/**
 * Fair imperfect-information AI opponent implementing [PlayerController].
 * Consumes strictly [PlayerViewState] (never inspects hidden hands).
 */
class DominoAiPlayer(
    override val seatId: Int,
    private val difficulty: AiDifficulty,
    private val random: Random = Random.Default,
) : PlayerController {

    override suspend fun chooseCommand(view: PlayerViewState): GameCommand {
        require(view.viewerSeatId == seatId) {
            "AI seat $seatId received view for seat ${view.viewerSeatId}"
        }

        if (view.viewerCanDraw) {
            return GameCommand.DrawFromBank(seatId)
        }
        if (view.viewerMustPass || view.legalMovesForViewer.isEmpty()) {
            return GameCommand.PassTurn(seatId)
        }

        val snapshot = StrategyCoach.evaluatePosition(view)
        val ranked = snapshot.rankedMoves

        val chosenEval = when (difficulty) {
            AiDifficulty.CASUAL -> pickCasual(ranked)
            AiDifficulty.YARD_REGULAR -> pickYardRegular(ranked)
            AiDifficulty.DOMINO_MASTER -> pickMaster(view, snapshot)
        }

        val move = chosenEval.move
        val shouldSlam = shouldAiSlam(view, chosenEval)

        return if (move.isPose || view.board.isEmpty) {
            GameCommand.PoseTile(seatId = seatId, tile = move.tile, slam = shouldSlam)
        } else {
            GameCommand.PlayTile(
                seatId = seatId,
                tile = move.tile,
                end = move.end!!,
                slam = shouldSlam,
            )
        }
    }

    private fun pickCasual(ranked: List<MoveEvaluation>): MoveEvaluation {
        if (ranked.size == 1) return ranked.first()
        // Always take an immediate Domino win
        if (ranked.first().tag == StrategyTag.WINNING_DOMINO) return ranked.first()
        // Casual players mostly shed pips or make decent plays with noticeable human-like noise
        val noisy = ranked.map { eval ->
            eval to (eval.move.tile.pipSum * 2.5 + eval.score * 0.35 + random.nextDouble(-25.0, 25.0))
        }
        return noisy.maxBy { it.second }.first
    }

    private fun pickYardRegular(ranked: List<MoveEvaluation>): MoveEvaluation {
        if (ranked.size == 1) return ranked.first()
        val bestScore = ranked.first().score
        val nearBest = ranked.filter { bestScore - it.score <= 4.0 }
        return nearBest[random.nextInt(nearBest.size)]
    }

    private fun pickMaster(
        view: PlayerViewState,
        snapshot: CoachingSnapshot,
    ): MoveEvaluation {
        val ranked = snapshot.rankedMoves
        if (ranked.size == 1) return ranked.first()
        if (ranked.first().tag == StrategyTag.WINNING_DOMINO) return ranked.first()

        val belief = snapshot.belief
        val myTeam = view.config.teamIdForSeat(seatId)
        val opponentMinTiles = view.players
            .filter { it.teamId != myTeam }
            .minOfOrNull { it.tileCount } ?: 7

        // Refine top candidates with sharper endgame & scarcity lookahead
        return ranked.take(6).maxBy { eval ->
            var refined = eval.score
            val remainingHand = view.viewerHand - eval.move.tile

            // Scarcity pressure: if an end has very few unseen tiles left and we hold the rest, push it
            val leftUnseen = belief.suitUnseenByOthers[eval.resultingLeft] ?: 0
            val rightUnseen = belief.suitUnseenByOthers[eval.resultingRight] ?: 0
            if (leftUnseen == 0 && remainingHand.any { it.matches(eval.resultingLeft) }) {
                refined += 18.0
            }
            if (rightUnseen == 0 && remainingHand.any { it.matches(eval.resultingRight) }) {
                refined += 18.0
            }

            // Late-game pip preservation when opponents are close to winning
            if (opponentMinTiles <= 2) {
                refined += eval.move.tile.pipSum * 2.2
            }

            // Extra aggression during a 2-point carryover game!
            if (view.roundStake >= 2 && eval.tag == StrategyTag.FORCE_PASS) {
                refined += 10.0
            }
            refined
        }
    }

    private fun shouldAiSlam(view: PlayerViewState, eval: MoveEvaluation): Boolean {
        return when {
            eval.tag == StrategyTag.WINNING_DOMINO -> true
            eval.tag == StrategyTag.LOCK_TO_WIN -> true
            eval.tag == StrategyTag.FORCE_PASS && eval.score >= 55.0 -> random.nextFloat() < 0.7f
            eval.move.tile.isDouble && eval.move.tile.low >= 5 -> random.nextFloat() < 0.65f
            view.roundStake >= 2 && eval.move.tile.pipSum >= 10 -> random.nextFloat() < 0.45f
            else -> false
        }
    }
}
