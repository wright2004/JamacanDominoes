package com.example.jamaicandominoes.ai

import com.example.jamaicandominoes.engine.BoardEnd
import com.example.jamaicandominoes.engine.DominoEngine
import com.example.jamaicandominoes.engine.LegalMove
import com.example.jamaicandominoes.engine.PlayerViewState
import com.example.jamaicandominoes.engine.Tile
import kotlin.math.roundToInt

enum class MoveQuality(val label: String) {
    BEST("Best Play"),
    GOOD("Good Play"),
    RISKY("Risky"),
    BLUNDER("Mistake"),
}

enum class StrategyTag(val label: String) {
    WINNING_DOMINO("Domino Win"),
    WIN_BACK_SETUP("Win Back Setup"),
    PROTECT_HARD_END("Protect Hard End"),
    FORCE_PASS("Force a Pass"),
    PROTECT_DOUBLE("Protect Double"),
    SUIT_CONTROL("Suit Control"),
    SHED_HEAVY_PIPS("Shed Heavy Pips"),
    LOCK_TO_WIN("Lock to Win"),
    LOCK_WARNING("Lock Danger"),
    PARTNER_SUPPORT("Partner Synergy"),
    KEEP_OPTIONS_OPEN("Keep Options Open"),
    DOUBLE_END_CONTROL("Double-End Control"),
    OPENING_POSE("Strong Pose"),
}

data class MoveEvaluation(
    val move: LegalMove,
    val score: Double,
    val quality: MoveQuality,
    val tag: StrategyTag,
    val reason: String,
    val resultingLeft: Int,
    val resultingRight: Int,
    val locksBoardImmediately: Boolean = false,
)

data class CoachingSnapshot(
    val bestMove: MoveEvaluation?,
    val rankedMoves: List<MoveEvaluation>,
    val belief: TableBelief,
    val removedCardNote: String?,
    val headlineTip: String,
)

data class RecordedHumanDecision(
    val moveNumber: Int,
    val chosenMove: LegalMove,
    val evaluation: MoveEvaluation,
    val bestEvaluation: MoveEvaluation,
)

data class TurningPoint(
    val moveNumber: Int,
    val playedMove: LegalMove,
    val playedQuality: MoveQuality,
    val playedReason: String,
    val recommendedMove: LegalMove,
    val recommendedTag: StrategyTag,
    val recommendedReason: String,
    val scoreDelta: Double,
)

data class RoundCoachingRecap(
    val totalDecisions: Int,
    val optimalDecisions: Int,
    val goodOrBetterDecisions: Int,
    val accuracyPercent: Int,
    val turningPoints: List<TurningPoint>,
)

object StrategyCoach {

    fun evaluatePosition(view: PlayerViewState): CoachingSnapshot {
        val belief = BeliefTracker.analyze(view)
        val legal = view.legalMovesForViewer

        val removedNote = view.publicRemovedTile?.let { removed ->
            if (removed == Tile.DOUBLE_BLANK) {
                "Double Blank [0|0] was removed — only 6 blank tiles are in play."
            } else {
                "$removed was removed from the deck before dealing."
            }
        }

        if (legal.isEmpty()) {
            val tip = when {
                view.viewerCanDraw -> "No tile matches ${view.board.leftEnd} or ${view.board.rightEnd} — draw from the Bank."
                view.viewerMustPass -> "No playable card and Bank is empty — you must Knock (Pass)."
                else -> "Watch which suits opponents knock on to track their missing numbers."
            }
            return CoachingSnapshot(
                bestMove = null,
                rankedMoves = emptyList(),
                belief = belief,
                removedCardNote = removedNote,
                headlineTip = tip,
            )
        }

        val rawEvaluations = legal.map { move ->
            scoreMove(view, belief, move)
        }.sortedByDescending { it.score }

        val bestScore = rawEvaluations.first().score
        val graded = rawEvaluations.mapIndexed { idx, eval ->
            val delta = bestScore - eval.score
            val quality = when {
                idx == 0 || delta <= 3.5 -> MoveQuality.BEST
                delta <= 16.0 -> MoveQuality.GOOD
                delta <= 36.0 -> MoveQuality.RISKY
                else -> MoveQuality.BLUNDER
            }
            eval.copy(quality = quality)
        }

        val best = graded.first()
        val headline = if (legal.size == 1) {
            "Only legal play: ${best.move.tile}. ${best.reason}"
        } else {
            "${best.tag.label}: Play ${formatMoveShort(best.move)}. ${best.reason}"
        }

        return CoachingSnapshot(
            bestMove = best,
            rankedMoves = graded,
            belief = belief,
            removedCardNote = removedNote,
            headlineTip = headline,
        )
    }

    fun buildRoundRecap(decisions: List<RecordedHumanDecision>): RoundCoachingRecap {
        if (decisions.isEmpty()) {
            return RoundCoachingRecap(
                totalDecisions = 0,
                optimalDecisions = 0,
                goodOrBetterDecisions = 0,
                accuracyPercent = 100,
                turningPoints = emptyList(),
            )
        }
        val optimal = decisions.count { it.evaluation.quality == MoveQuality.BEST }
        val goodOrBetter = decisions.count {
            it.evaluation.quality == MoveQuality.BEST || it.evaluation.quality == MoveQuality.GOOD
        }
        val accuracy = ((optimal * 1.0 + (goodOrBetter - optimal) * 0.65) / decisions.size * 100.0)
            .roundToInt()
            .coerceIn(0, 100)

        val turningPoints = decisions
            .filter { it.bestEvaluation.score - it.evaluation.score >= 12.0 }
            .sortedByDescending { it.bestEvaluation.score - it.evaluation.score }
            .take(3)
            .map { d ->
                TurningPoint(
                    moveNumber = d.moveNumber,
                    playedMove = d.chosenMove,
                    playedQuality = d.evaluation.quality,
                    playedReason = d.evaluation.reason,
                    recommendedMove = d.bestEvaluation.move,
                    recommendedTag = d.bestEvaluation.tag,
                    recommendedReason = d.bestEvaluation.reason,
                    scoreDelta = d.bestEvaluation.score - d.evaluation.score,
                )
            }

        return RoundCoachingRecap(
            totalDecisions = decisions.size,
            optimalDecisions = optimal,
            goodOrBetterDecisions = goodOrBetter,
            accuracyPercent = accuracy,
            turningPoints = turningPoints,
        )
    }

    private fun scoreMove(
        view: PlayerViewState,
        belief: TableBelief,
        move: LegalMove,
    ): MoveEvaluation {
        val tile = move.tile
        val remainingHand = view.viewerHand - tile

        val (newLeft, newRight, exposedEnd) = if (move.isPose || view.board.isEmpty) {
            Triple(tile.low, tile.high, tile.high)
        } else when (move.end!!) {
            BoardEnd.LEFT -> {
                val exposed = tile.otherEnd(view.board.leftEnd!!)
                Triple(exposed, view.board.rightEnd!!, exposed)
            }
            BoardEnd.RIGHT -> {
                val exposed = tile.otherEnd(view.board.rightEnd!!)
                Triple(view.board.leftEnd!!, exposed, exposed)
            }
        }

        // 1. Immediate Domino Win!
        if (remainingHand.isEmpty()) {
            return MoveEvaluation(
                move = move,
                score = 10_000.0,
                quality = MoveQuality.BEST,
                tag = StrategyTag.WINNING_DOMINO,
                reason = "Plays your final card to call DOMINO and win the round!",
                resultingLeft = newLeft,
                resultingRight = newRight,
            )
        }

        // 2. Opening Pose Strategy
        if (move.isPose || view.board.isEmpty) {
            return scoreOpeningPose(view, tile, remainingHand, newLeft, newRight)
        }

        var score = 0.0
        val reasons = mutableListOf<Pair<Double, Pair<StrategyTag, String>>>()

        val mySeat = view.viewerSeatId
        val nextSeat = DominoEngine.nextSeat(view.config, mySeat)
        val partnerSeat = view.config.partnerSeatFor(mySeat)
        val nextIsPartner = partnerSeat != null && nextSeat == partnerSeat
        val nextName = view.players[nextSeat].name
        val nextVoids = belief.definiteVoidsBySeat[nextSeat].orEmpty()

        // Remaining suit counts in viewer's hand
        val myLeftCount = remainingHand.count { it.matches(newLeft) }
        val myRightCount = if (newLeft == newRight) myLeftCount else remainingHand.count { it.matches(newRight) }
        val myExposedCount = remainingHand.count { it.matches(exposedEnd) }

        // Unseen cards matching the resulting open ends (held by opponents/partner/bank)
        val othersLeft = belief.suitUnseenByOthers[newLeft] ?: 0
        val othersRight = belief.suitUnseenByOthers[newRight] ?: 0
        val othersCanPlayOnResult = if (newLeft == newRight) othersLeft > 0 else (othersLeft + othersRight) > 0
        val selfCanPlayOnResult = myLeftCount > 0 || myRightCount > 0

        // 2.5. Two-Card Endgame "Win Back" Detection (e.g. going Two-1s with [1|1] in hand!)
        if (remainingHand.size == 1) {
            val lastTile = remainingHand.first()
            val others = view.players.filter { it.seatId != mySeat }
            val opponents = others.filter { it.teamId != view.config.teamIdForSeat(mySeat) }

            if (newLeft == newRight && lastTile.matches(newLeft)) {
                val targetSuit = newLeft
                val othersWithSuit = belief.suitUnseenByOthers[targetSuit] ?: 0
                val nonVoidOpponents = opponents.count { targetSuit !in belief.definiteVoidsBySeat[it.seatId].orEmpty() }
                val nonVoidOthers = others.count { targetSuit !in belief.definiteVoidsBySeat[it.seatId].orEmpty() }
                val maxCoversByOthers = minOf(othersWithSuit, nonVoidOthers)
                val maxCoversByOpponents = minOf(othersWithSuit, nonVoidOpponents)

                // Guaranteed win back if at most 1 other player can play targetSuit before our turn
                // (always true in 2-player, or whenever <=1 unseen tile of targetSuit / <=1 non-void player remains).
                val guaranteedWinBack = others.size == 1 || maxCoversByOthers <= 1 ||
                    (view.config.isPartners && maxCoversByOpponents <= 1)

                if (guaranteedWinBack) {
                    val bonus = 560.0 + if (lastTile.isDouble) 25.0 else 0.0
                    score += bonus
                    val winReason = when {
                        others.size == 1 ->
                            "Go two ${targetSuit}s to win back! Your opponent can cover at most one $targetSuit end, guaranteeing you win next turn with $lastTile (while cutting their playable options to ${targetSuit}s only)."
                        othersWithSuit <= 1 ->
                            "Go two ${targetSuit}s to win back! At most $othersWithSuit other $targetSuit remains unplayed, so one $targetSuit end is guaranteed to stay open for $lastTile!"
                        else ->
                            "Go two ${targetSuit}s to win back! Opponents can't cover both ${targetSuit} ends before your turn, locking in the win with $lastTile."
                    }
                    reasons += bonus to (StrategyTag.WIN_BACK_SETUP to winReason)
                } else {
                    val bonus = 195.0 + if (lastTile.isDouble) 25.0 else 0.0
                    score += bonus
                    reasons += bonus to (
                        StrategyTag.WIN_BACK_SETUP to
                            "Go two ${targetSuit}s to set up a win back with $lastTile! Opponents would need two ${targetSuit}s in a row to stop you."
                        )
                }
            } else if (newLeft != newRight && lastTile.matches(newLeft) && lastTile.matches(newRight)) {
                // Last tile is [newLeft|newRight] — matches BOTH distinct open ends!
                val guaranteedTwoWayWin = others.size == 1
                val bonus = if (guaranteedTwoWayWin) 500.0 else 155.0
                score += bonus
                val reason = if (guaranteedTwoWayWin) {
                    "Sets up a guaranteed win back with $lastTile — your opponent can only cover one of $newLeft or $newRight (though going two of one number restricts them even more if available)."
                } else {
                    "Sets up a two-way win back with $lastTile matching both open ends ($newLeft and $newRight)."
                }
                reasons += bonus to (StrategyTag.WIN_BACK_SETUP to reason)
            } else if (!lastTile.matches(newLeft) && !lastTile.matches(newRight)) {
                // Playing down to 1 card that can't even play on either open end!
                val penalty = -65.0
                score += penalty
                reasons += 65.0 to (
                    StrategyTag.KEEP_OPTIONS_OPEN to
                        "Leaves your final card $lastTile unable to play on either $newLeft or $newRight."
                    )
            }
        }

        // 3. Immediate Board Lock / Run-the-Board Analysis
        // Note: if all tiles of newLeft & newRight are exhausted (others == 0 and self == 0),
        // the board is mathematically dead-locked immediately even if leftover cards sit in the Bank!
        var locksImmediately = false
        if (!othersCanPlayOnResult) {
            if (!selfCanPlayOnResult) {
                locksImmediately = true
                val myRemainingPips = remainingHand.sumOf { it.pipSum }
                val opponents = view.players.filter {
                    it.seatId != mySeat && it.teamId != view.config.teamIdForSeat(mySeat)
                }
                val minOpponentTiles = opponents.minOfOrNull { it.tileCount } ?: 1
                val estLowestOppPips = minOpponentTiles * belief.averageUnseenTilePips * 0.85

                if (myRemainingPips + 2.0 < estLowestOppPips) {
                    val bonus = 135.0
                    score += bonus
                    reasons += bonus to (
                        StrategyTag.LOCK_TO_WIN to
                            "Locks the board immediately with all ${newLeft}s${if (newLeft != newRight) " & ${newRight}s" else ""} played — your low hand ($myRemainingPips pips) is strongly favored to win on count."
                        )
                } else {
                    val penalty = -125.0
                    score += penalty
                    reasons += kotlin.math.abs(penalty) to (
                        StrategyTag.LOCK_WARNING to
                            "Careful — this locks the board immediately while you still hold $myRemainingPips pips, risking a loss on count."
                        )
                }
            } else if (view.bankCount == 0) {
                // Only YOU have matching tiles left — free follow-up play!
                val bonus = 90.0
                score += bonus
                reasons += bonus to (
                    StrategyTag.FORCE_PASS to
                        "No other player has any ${newLeft}s${if (newLeft != newRight) " or ${newRight}s" else ""} left — you force passes around the table and keep control!"
                    )
            }
        }

        // 3.5. Hard End ("Private / Dead End") Protection
        // A "hard end" is an open end E that NO opponent can play on (either 0 unseen tiles of E remain,
        // or every opponent has already knocked on E) while YOU hold a tile matching E.
        // Rule of thumb: NEVER kill your own hard end to open a live suit when you can play the other end!
        val curLeft = view.board.leftEnd!!
        val curRight = view.board.rightEnd!!
        val opponentsList = view.players.filter {
            it.seatId != mySeat && it.teamId != view.config.teamIdForSeat(mySeat)
        }
        fun isHardEndForMe(endValue: Int): Boolean {
            if (view.viewerHand.none { it.matches(endValue) }) return false
            val noUnseen = (belief.suitUnseenByOthers[endValue] ?: 0) == 0
            val allOpponentsVoid = opponentsList.isNotEmpty() &&
                opponentsList.all { endValue in belief.definiteVoidsBySeat[it.seatId].orEmpty() }
            return noUnseen || allOpponentsVoid
        }

        if (curLeft != curRight) {
            val leftIsHard = isHardEndForMe(curLeft)
            val rightIsHard = isHardEndForMe(curRight)
            val playedEnd = move.end!!
            val playedOnHardEnd = (playedEnd == BoardEnd.LEFT && leftIsHard) ||
                (playedEnd == BoardEnd.RIGHT && rightIsHard)
            val keptHardEnd = when {
                leftIsHard && (newLeft == curLeft || newRight == curLeft) && remainingHand.any { it.matches(curLeft) } -> curLeft
                rightIsHard && (newLeft == curRight || newRight == curRight) && remainingHand.any { it.matches(curRight) } -> curRight
                else -> null
            }

            if (keptHardEnd != null && !playedOnHardEnd) {
                val hardHolders = remainingHand.filter { it.matches(keptHardEnd) }
                val bonus = 82.0
                score += bonus
                reasons += bonus to (
                    StrategyTag.PROTECT_HARD_END to
                        "Keep your hard $keptHardEnd end alive! Nobody else can play ${keptHardEnd}s — playing on the other end saves ${hardHolders.first()} as a guaranteed unkillable play while squeezing opponents onto ${exposedEnd}s."
                    )
            } else if (playedOnHardEnd && keptHardEnd == null) {
                val killedHard = if (playedEnd == BoardEnd.LEFT) curLeft else curRight
                val exposedIsLiveForOthers = (belief.suitUnseenByOthers[exposedEnd] ?: 0) > 0
                if (exposedIsLiveForOthers && !locksImmediately) {
                    val penalty = -90.0
                    score += penalty
                    reasons += 90.0 to (
                        StrategyTag.PROTECT_HARD_END to
                            "Don't kill your hard $killedHard end! Nobody else has any ${killedHard}s — playing $tile throws away your guaranteed play and opens up ${exposedEnd}s for opponents."
                        )
                }
            }
        }

        // 4. Forcing Next Opponent to Pass (Knock)
        if (!nextIsPartner) {
            if (newLeft in nextVoids && newRight in nextVoids) {
                val urgency = if (view.players[nextSeat].tileCount <= 2) 1.4 else 1.0
                val bonus = 64.0 * urgency
                score += bonus
                reasons += bonus to (
                    StrategyTag.FORCE_PASS to
                        "$nextName already knocked on both $newLeft and $newRight — this forces them to pass again!"
                    )
            } else if (exposedEnd in nextVoids) {
                val bonus = 24.0
                score += bonus
                reasons += bonus to (
                    StrategyTag.FORCE_PASS to
                        "$nextName previously passed on ${exposedEnd}s — putting $exposedEnd back out puts pressure on them."
                    )
            }
        }

        // 5. Urgent Threat Defense (any opponent down to 1–2 cards)
        val dangerousOpponent = view.players
            .filter { it.seatId != mySeat && it.teamId != view.config.teamIdForSeat(mySeat) && it.tileCount <= 2 }
            .minByOrNull { it.tileCount }
        if (dangerousOpponent != null) {
            val dangerVoids = belief.definiteVoidsBySeat[dangerousOpponent.seatId].orEmpty()
            if (newLeft in dangerVoids && newRight in dangerVoids) {
                val bonus = 42.0
                score += bonus
                reasons += bonus to (
                    StrategyTag.FORCE_PASS to
                        "${dangerousOpponent.name} is down to ${dangerousOpponent.tileCount} card(s) and is void of $newLeft & $newRight — great defensive stop!"
                    )
            }
        }

        // 6. Partner Synergy (2v2 Partners mode)
        if (partnerSeat != null) {
            val partnerName = view.players[partnerSeat].name
            val partnerVoids = belief.definiteVoidsBySeat[partnerSeat].orEmpty()
            if (newLeft in partnerVoids && newRight in partnerVoids) {
                val penalty = -46.0
                score += penalty
                reasons += 46.0 to (
                    StrategyTag.PARTNER_SUPPORT to
                        "Avoid blocking your partner — $partnerName already passed on both $newLeft and $newRight."
                    )
            } else if (exposedEnd in partnerVoids) {
                val penalty = -16.0
                score += penalty
                reasons += 16.0 to (
                    StrategyTag.PARTNER_SUPPORT to
                        "$partnerName knocked on ${exposedEnd}s earlier — prefer keeping a suit they can play."
                    )
            }

            // Keeping partner's pose suit alive
            val keptPartnerPose = belief.partnerPoseSuits.any { it == newLeft || it == newRight }
            if (keptPartnerPose && view.board.size <= 10) {
                val bonus = 14.0
                score += bonus
                reasons += bonus to (
                    StrategyTag.PARTNER_SUPPORT to
                        "Keeps your partner's opening suit alive on the board."
                    )
            }
        }

        // 7. Double Management (Protect heavy doubles from getting "killed")
        if (tile.isDouble) {
            val suit = tile.low
            val totalSuitUnplayed = belief.suitUnplayedTotal[suit] ?: 7
            val playedOfSuit = (if (view.publicRemovedTile?.matches(suit) == true) 6 else 7) - totalSuitUnplayed
            val hasBackup = remainingHand.any { it.matches(suit) }
            val vulnerabilityBonus = when {
                !hasBackup && playedOfSuit >= 3 -> 38.0 + tile.pipSum * 1.4
                !hasBackup -> 24.0 + tile.pipSum * 1.1
                playedOfSuit >= 4 -> 22.0 + tile.pipSum
                else -> 12.0 + tile.pipSum * 0.8
            }
            score += vulnerabilityBonus
            val killMsg = if (!hasBackup) {
                "Play $tile now — you have no backup ${suit}s, so holding it risks getting it killed."
            } else {
                "Shed $tile ($playedOfSuit ${suit}s already out) before the suit runs dry."
            }
            reasons += vulnerabilityBonus to (StrategyTag.PROTECT_DOUBLE to killMsg)
        } else {
            // Check if playing this tile covers a suit where we hold a vulnerable unplayed double!
            val coveredEnd = if (move.end == BoardEnd.LEFT) view.board.leftEnd!! else view.board.rightEnd!!
            val coveredStillOpen = (newLeft == coveredEnd || newRight == coveredEnd)
            val strandedDouble = remainingHand.firstOrNull { it.isDouble && it.low == coveredEnd }
            if (strandedDouble != null && !coveredStillOpen) {
                val penalty = -(20.0 + strandedDouble.pipSum)
                score += penalty
                reasons += kotlin.math.abs(penalty) to (
                    StrategyTag.PROTECT_DOUBLE to
                        "Covering ${coveredEnd}s leaves your $strandedDouble stranded in hand."
                    )
            }
        }

        // 8. Suit Control & Hand Flexibility
        if (myExposedCount >= 2) {
            val bonus = 13.0 + (myExposedCount * 4.0)
            score += bonus
            reasons += bonus to (
                StrategyTag.SUIT_CONTROL to
                    "You hold ${myExposedCount + 1} total ${exposedEnd}s — keeping $exposedEnd open lets you control the pace."
                )
        }

        if (newLeft == newRight) {
            val holdsMatchingDouble = remainingHand.any { it.isDouble && it.low == newLeft }
            if (myLeftCount >= 2) {
                val bonus = if (holdsMatchingDouble) 28.0 else 18.0
                score += bonus
                reasons += bonus to (
                    StrategyTag.DOUBLE_END_CONTROL to
                        "Making both ends $newLeft puts opponents in a squeeze while you hold $myLeftCount more ${newLeft}s${if (holdsMatchingDouble) " (including [${newLeft}|${newLeft}])" else ""}."
                    )
            } else if (myLeftCount == 1 && holdsMatchingDouble && remainingHand.size > 1) {
                val bonus = 24.0
                score += bonus
                reasons += bonus to (
                    StrategyTag.DOUBLE_END_CONTROL to
                        "Going two ${newLeft}s protects your [${newLeft}|${newLeft}] so you can safely play it next turn while squeezing opponents onto one suit."
                    )
            } else if (myLeftCount == 0) {
                val penalty = -22.0
                score += penalty
                reasons += 22.0 to (
                    StrategyTag.DOUBLE_END_CONTROL to
                        "Making both ends $newLeft leaves you with no ${newLeft}s in hand — easy to get forced into a pass."
                    )
            }
        } else {
            if (myLeftCount > 0 && myRightCount > 0) {
                val bonus = 14.0
                score += bonus
                reasons += bonus to (
                    StrategyTag.KEEP_OPTIONS_OPEN to
                        "Leaves you able to play on both open ends ($newLeft and $newRight) next turn."
                    )
            } else if (!selfCanPlayOnResult) {
                val penalty = -20.0
                score += penalty
                reasons += 20.0 to (
                    StrategyTag.KEEP_OPTIONS_OPEN to
                        "Leaves you without a match for $newLeft or $newRight on your next turn."
                    )
            }
        }

        // 9. Shed Heavy Pips (especially important early/mid-game for Jamaican count protection)
        val pipBonus = tile.pipSum * 1.45
        score += pipBonus
        if (tile.pipSum >= 9) {
            reasons += pipBonus to (
                StrategyTag.SHED_HEAVY_PIPS to
                    "Drops ${tile.pipSum} heavy pips early to stay safe if the game locks."
                )
        }

        // 10. Diversity in remaining hand (avoid becoming single-suit trapped)
        val distinctSuitsRemaining = remainingHand.flatMap { listOf(it.low, it.high) }.toSet().size
        score += distinctSuitsRemaining * 1.6

        val topReason = reasons.maxByOrNull { it.first }?.second
            ?: (StrategyTag.SHED_HEAVY_PIPS to "Solid balanced play leaving ends $newLeft and $newRight.")

        return MoveEvaluation(
            move = move,
            score = score,
            quality = MoveQuality.GOOD,
            tag = topReason.first,
            reason = topReason.second,
            resultingLeft = newLeft,
            resultingRight = newRight,
            locksBoardImmediately = locksImmediately,
        )
    }

    private fun scoreOpeningPose(
        view: PlayerViewState,
        tile: Tile,
        remainingHand: List<Tile>,
        newLeft: Int,
        newRight: Int,
    ): MoveEvaluation {
        var score = 0.0
        val lowSupport = remainingHand.count { it.matches(tile.low) }
        val highSupport = if (tile.isDouble) lowSupport else remainingHand.count { it.matches(tile.high) }

        val (tag, reason) = if (tile.isDouble) {
            score += 22.0 + tile.pipSum * 1.5 + lowSupport * 9.0
            if (lowSupport >= 2) {
                StrategyTag.OPENING_POSE to
                    "Posing $tile sheds a heavy double right away while you hold $lowSupport more ${tile.low}s to back it up."
            } else {
                StrategyTag.PROTECT_DOUBLE to
                    "Posing $tile safely clears a double on turn 1 so it can't be killed later."
            }
        } else {
            val strongSuit = if (highSupport >= lowSupport) tile.high else tile.low
            val strongCount = maxOf(lowSupport, highSupport)
            score += tile.pipSum * 1.3 + strongCount * 10.0 + minOf(lowSupport, highSupport) * 4.0
            if (strongCount >= 2) {
                StrategyTag.SUIT_CONTROL to
                    "Posing $tile establishes your strong suit (${strongCount + 1} total ${strongSuit}s) from the start."
            } else {
                StrategyTag.OPENING_POSE to
                    "Balanced pose shedding ${tile.pipSum} pips while keeping flexible ends ($newLeft and $newRight)."
            }
        }

        if (view.config.isPartners) {
            // In 2v2, posing your dominant suit signals your partner!
            score += maxOf(lowSupport, highSupport) * 3.0
        }

        return MoveEvaluation(
            move = LegalMove(tile, end = null),
            score = score,
            quality = MoveQuality.GOOD,
            tag = tag,
            reason = reason,
            resultingLeft = newLeft,
            resultingRight = newRight,
        )
    }

    fun formatMoveShort(move: LegalMove): String = when (move.end) {
        null -> "${move.tile} (Pose)"
        BoardEnd.LEFT -> "${move.tile} on Left"
        BoardEnd.RIGHT -> "${move.tile} on Right"
    }
}
