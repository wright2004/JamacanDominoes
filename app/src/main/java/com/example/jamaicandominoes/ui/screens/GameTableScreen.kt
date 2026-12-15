package com.example.jamaicandominoes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jamaicandominoes.ai.CoachingSnapshot
import com.example.jamaicandominoes.ai.MoveQuality
import com.example.jamaicandominoes.ai.RoundCoachingRecap
import com.example.jamaicandominoes.ai.StrategyCoach
import com.example.jamaicandominoes.engine.BoardEnd
import com.example.jamaicandominoes.engine.GameMode
import com.example.jamaicandominoes.engine.PlayerViewState
import com.example.jamaicandominoes.engine.PublicPlayerSummary
import com.example.jamaicandominoes.engine.RoundEndReason
import com.example.jamaicandominoes.engine.RoundPhase
import com.example.jamaicandominoes.engine.Tile
import com.example.jamaicandominoes.theme.CharcoalCard
import com.example.jamaicandominoes.theme.CharcoalSurface
import com.example.jamaicandominoes.theme.CrimsonCaseBright
import com.example.jamaicandominoes.theme.CrimsonCaseDark
import com.example.jamaicandominoes.theme.JamaicanGold
import com.example.jamaicandominoes.theme.JamaicanGreen
import com.example.jamaicandominoes.theme.JamaicanGreenLight
import com.example.jamaicandominoes.theme.MahoganyDark
import com.example.jamaicandominoes.theme.MutedSandText
import com.example.jamaicandominoes.theme.QualityBest
import com.example.jamaicandominoes.theme.QualityBlunder
import com.example.jamaicandominoes.theme.QualityGood
import com.example.jamaicandominoes.theme.QualityRisky
import com.example.jamaicandominoes.theme.WarmCreamText
import com.example.jamaicandominoes.ui.GameUiState
import com.example.jamaicandominoes.ui.PassAlert
import com.example.jamaicandominoes.ui.components.DominoOrientation
import com.example.jamaicandominoes.ui.components.DominoTileView
import com.example.jamaicandominoes.ui.components.SnakeDominoBoard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameTableScreen(
    uiState: GameUiState,
    onTileTapped: (Tile) -> Unit,
    onBoardEndSelected: (BoardEnd) -> Unit,
    onDrawFromBank: () -> Unit,
    onPassTurn: () -> Unit,
    onToggleSlam: () -> Unit,
    onRequestHint: () -> Unit,
    onDismissCoachSheet: () -> Unit,
    onPlayRecommended: () -> Unit,
    onToggleTraining: () -> Unit,
    onToggleXRay: () -> Unit,
    onUndo: () -> Unit,
    onConfirmBlunder: () -> Unit,
    onDismissBlunder: () -> Unit,
    onDismissPassAlert: () -> Unit,
    onNextRound: () -> Unit,
    onPlayAgain: () -> Unit,
    onExitToHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = uiState.viewState
    if (view == null) {
        Box(
            modifier = modifier.fillMaxSize().background(CharcoalSurface),
            contentAlignment = Alignment.Center,
        ) {
            Text("No active game", color = WarmCreamText)
        }
        return
    }

    val settings = uiState.settings
    val coaching = uiState.coaching
    val trainingOn = view.config.trainingModeEnabled

    // Rotate seats relative to viewerSeatId (multiplayer-ready table seating!)
    val otherSeats = (1 until view.players.size).map { offset ->
        val seatIdx = (view.viewerSeatId + offset) % view.players.size
        view.players[seatIdx]
    }
    val viewerSummary = view.players[view.viewerSeatId]

    val playableTiles = view.legalMovesForViewer.map { it.tile }.toSet()
    val selectedTile = uiState.selectedTile
    val canPlayLeft = selectedTile != null && view.legalMovesForViewer.any { it.tile == selectedTile && it.end == BoardEnd.LEFT }
    val canPlayRight = selectedTile != null && view.legalMovesForViewer.any { it.tile == selectedTile && it.end == BoardEnd.RIGHT }

    val showHintGlow = trainingOn &&
        view.isViewersTurn &&
        (settings.showHintGlowInTraining || uiState.hintRequestedThisTurn)
    val recommendedMove = if (showHintGlow) coaching?.bestMove?.move else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CharcoalSurface)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // 1. Top Bar: Navigation, Mode/Round info, 2-Point Carryover badge, Training controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onExitToHome,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Home",
                        tint = WarmCreamText,
                    )
                }
                Column {
                    val styleLabel = if (view.config.isPartners) "2v2 Partners" else "Cut Throat"
                    Text(
                        text = "R${view.roundNumber} · $styleLabel · To ${view.config.targetPoints}",
                        color = WarmCreamText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = view.config.mode.displayName,
                        color = MutedSandText,
                        fontSize = 10.sp,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Prominent 2-Point (or 3-Point) Carryover Banner after a Blocked Tie!
                if (view.roundStake >= 2) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(JamaicanGold)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "${view.roundStake}-PT GAME!",
                            color = CharcoalSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }

                // Training Coach quick toggle
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (trainingOn) JamaicanGreen.copy(alpha = 0.35f) else CharcoalCard)
                        .border(
                            1.dp,
                            if (trainingOn) JamaicanGreenLight else Color.White.copy(alpha = 0.15f),
                            RoundedCornerShape(10.dp),
                        )
                        .clickable(onClick = onToggleTraining)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = "Toggle Training Coach",
                            tint = if (trainingOn) JamaicanGreenLight else MutedSandText,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (trainingOn) "Coach ON" else "Coach",
                            color = if (trainingOn) JamaicanGreenLight else MutedSandText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                if (trainingOn) {
                    IconButton(
                        onClick = onToggleXRay,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = if (uiState.xRayEnabled) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Toggle X-Ray Study Mode",
                            tint = if (uiState.xRayEnabled) JamaicanGold else MutedSandText,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        // 2. Opponents Row (with scores, card counts, pass/void badges, and optional X-Ray cards)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            otherSeats.forEach { seat ->
                val isPartner = view.config.isPartners && seat.teamId == viewerSummary.teamId
                val voids = if (trainingOn && settings.showOpponentVoidsInTraining) {
                    coaching?.belief?.definiteVoidsBySeat?.get(seat.seatId).orEmpty()
                } else {
                    emptySet()
                }
                OpponentHeaderCard(
                    seat = seat,
                    isActiveTurn = view.phase == RoundPhase.IN_PROGRESS && view.activeSeatId == seat.seatId,
                    isPassingAlert = uiState.activePassAlert?.seatId == seat.seatId,
                    isPartner = isPartner,
                    callout = uiState.seatCallouts[seat.seatId],
                    voidSuits = voids,
                    showXRay = uiState.xRayEnabled,
                    useColorPips = settings.useColorPips,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 3. Training Mode Suit Counter Strip (0..6 remaining unplayed tiles)
        if (trainingOn && settings.showSuitCounterInTraining && coaching != null) {
            SuitCounterStrip(
                suitRemaining = coaching.belief.suitUnplayedTotal,
                publicRemovedTile = view.publicRemovedTile,
            )
        }

        // 4. Center Auto-Wrapping Snake Domino Table + Bank / Removed Card overlays
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            SnakeDominoBoard(
                board = view.board,
                tableTheme = settings.tableTheme,
                useColorPips = settings.useColorPips,
                selectedTile = selectedTile,
                canPlayLeft = canPlayLeft,
                canPlayRight = canPlayRight,
                hintEnd = if (selectedTile != null && recommendedMove?.tile == selectedTile) {
                    recommendedMove.end
                } else {
                    null
                },
                slamTriggerCount = uiState.slamTriggerCount,
                onSelectEnd = onBoardEndSelected,
                modifier = Modifier.fillMaxSize(),
            )

            // Bank Stack Badge in 5-Card Draw Mode (tappable when player must draw!)
            if (view.config.mode == GameMode.BANK_DRAW_FIVE) {
                BankStackOverlay(
                    bankCount = view.bankCount,
                    canDrawNow = view.viewerCanDraw,
                    onDraw = onDrawFromBank,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                )
            }

            // Removed Card Indicator in 3-Player 9-Card Mode
            if (view.config.mode == GameMode.THREE_PLAYER_NINE) {
                val removedText = when {
                    view.publicRemovedTile != null -> "Removed: ${view.publicRemovedTile}"
                    view.hasHiddenRemovedTile -> "1 Blind Card Removed"
                    else -> ""
                }
                if (removedText.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.52f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = removedText,
                            color = WarmCreamText.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            // Prominent 3-Second Opponent Pass ("Knock / Pass!") Alert Banner
            val passAlert = uiState.activePassAlert
            if (passAlert != null) {
                OpponentPassAlertBanner(
                    alert = passAlert,
                    canTapToDismiss = view.isViewersTurn,
                    onTapDismiss = onDismissPassAlert,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                )
            }
        }

        // 5. Status & Live Coach Tip Banner
        val bannerText = if (trainingOn && view.isViewersTurn && coaching != null) {
            "Coach: ${coaching.headlineTip}"
        } else {
            uiState.statusBanner
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (trainingOn && view.isViewersTurn) Color(0xFF163D26).copy(alpha = 0.85f)
                    else CharcoalCard
                )
                .clickable(enabled = trainingOn && coaching != null) { onRequestHint() }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (trainingOn && view.isViewersTurn) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = JamaicanGold,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = bannerText,
                color = WarmCreamText,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (trainingOn && view.isViewersTurn && coaching != null) {
                Text(
                    text = "WHY?",
                    color = JamaicanGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }

        // 6. Action Row: Draw / Knock CTA, Slam Toggle, Coach Hint, Undo, Your Score
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Your Score Pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (view.isViewersTurn) MahoganyDark else CharcoalCard)
                    .border(
                        width = if (view.isViewersTurn) 1.5.dp else 1.dp,
                        color = if (view.isViewersTurn) JamaicanGold else Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                val label = if (view.config.isPartners) "Us" else "You"
                Text(
                    text = "$label: ${viewerSummary.score}/${view.config.targetPoints}",
                    color = if (view.isViewersTurn) JamaicanGold else WarmCreamText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            when {
                view.viewerCanDraw -> {
                    Button(
                        onClick = onDrawFromBank,
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JamaicanGold,
                            contentColor = CharcoalSurface,
                        ),
                    ) {
                        Text(
                            text = "DRAW FROM BANK (${view.bankCount})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                        )
                    }
                }
                view.viewerMustPass -> {
                    Button(
                        onClick = onPassTurn,
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonCaseBright,
                            contentColor = WarmCreamText,
                        ),
                    ) {
                        Text(
                            text = "KNOCK (PASS)",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                        )
                    }
                }
                else -> {
                    // Slam Arm Toggle
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                if (uiState.slamArmed) CrimsonCaseBright else CharcoalCard
                            )
                            .border(
                                1.2.dp,
                                if (uiState.slamArmed) JamaicanGold else Color.White.copy(alpha = 0.15f),
                                RoundedCornerShape(11.dp),
                            )
                            .clickable(onClick = onToggleSlam),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = if (uiState.slamArmed) JamaicanGold else MutedSandText,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (uiState.slamArmed) "SLAM ARMED!" else "Slam Card",
                                color = if (uiState.slamArmed) WarmCreamText else MutedSandText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    // Coach Hint Button
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (trainingOn) Color(0xFF1E5631) else CharcoalCard)
                            .border(
                                1.dp,
                                if (trainingOn) JamaicanGreenLight else Color.White.copy(alpha = 0.15f),
                                RoundedCornerShape(11.dp),
                            )
                            .clickable {
                                if (!trainingOn) onToggleTraining()
                                onRequestHint()
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = "Hint",
                                tint = JamaicanGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Hint",
                                color = WarmCreamText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    if (uiState.canUndo) {
                        IconButton(
                            onClick = onUndo,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(CharcoalCard),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo Turn",
                                tint = WarmCreamText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // 7. Player Hand Dock (1 row for <= 7 cards; 2 clean rows for 8..14 cards so ALL tiles stay big & visible!)
        PlayerHandDock(
            hand = view.viewerHand,
            playableTiles = if (view.isViewersTurn) playableTiles else emptySet(),
            selectedTile = selectedTile,
            hintTile = recommendedMove?.tile,
            isPlayersTurn = view.isViewersTurn,
            useColorPips = settings.useColorPips,
            onTileTapped = onTileTapped,
        )
    }

    // Coach Strategy Drawer Sheet
    if (uiState.showCoachSheet && coaching != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissCoachSheet,
            sheetState = sheetState,
            containerColor = CharcoalCard,
            contentColor = WarmCreamText,
        ) {
            CoachExplanationSheet(
                snapshot = coaching,
                isPlayersTurn = view.isViewersTurn,
                onPlayRecommended = onPlayRecommended,
                onClose = onDismissCoachSheet,
            )
        }
    }

    // Training Mode Blunder Guard Dialog
    val pendingBlunder = uiState.pendingBlunder
    if (pendingBlunder != null) {
        AlertDialog(
            onDismissRequest = onDismissBlunder,
            containerColor = CharcoalCard,
            titleContentColor = JamaicanGold,
            textContentColor = WarmCreamText,
            title = { Text("Coach Blunder Guard", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Your move ${StrategyCoach.formatMoveShort(pendingBlunder.chosenEval.move)} looks risky:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                    Text(
                        text = pendingBlunder.chosenEval.reason,
                        color = QualityRisky,
                        fontSize = 13.sp,
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                    Text(
                        text = "Coach Recommends: ${StrategyCoach.formatMoveShort(pendingBlunder.bestEval.move)} (${pendingBlunder.bestEval.tag.label})",
                        color = JamaicanGreenLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                    Text(
                        text = pendingBlunder.bestEval.reason,
                        fontSize = 13.sp,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onPlayRecommended,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JamaicanGreenLight,
                        contentColor = CharcoalSurface,
                    ),
                ) {
                    Text("Play Recommended", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onConfirmBlunder) {
                    Text("Play Mine Anyway", color = MutedSandText)
                }
            },
        )
    }

    // Round Over / Match Over / Six-Love Celebration Overlay
    val roundResult = view.lastRoundResult
    if (view.phase != RoundPhase.IN_PROGRESS && roundResult != null) {
        RoundEndOverlay(
            view = view,
            recap = uiState.roundRecap,
            useColorPips = settings.useColorPips,
            onNextRound = onNextRound,
            onPlayAgain = onPlayAgain,
            onExitToHome = onExitToHome,
        )
    }
}

@Composable
private fun OpponentPassAlertBanner(
    alert: PassAlert,
    canTapToDismiss: Boolean,
    onTapDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val missingText = if (alert.leftEnd == alert.rightEnd) {
        "No ${alert.leftEnd}s!"
    } else {
        "No ${alert.leftEnd}s or ${alert.rightEnd}s!"
    }
    val roleSuffix = if (alert.isPartner) " (Partner)" else ""

    Card(
        modifier = modifier
            .fillMaxWidth()
            .let { base -> if (canTapToDismiss) base.clickable(onClick = onTapDismiss) else base },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CrimsonCaseDark.copy(alpha = 0.96f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, JamaicanGold, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "KNOCK! KNOCK! · PASS",
                color = JamaicanGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.6.sp,
            )
            Text(
                text = "${alert.playerName.removeSuffix(" (Partner)")}$roleSuffix passed!",
                color = WarmCreamText,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.42f))
                        .border(1.dp, JamaicanGold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = missingText,
                        color = JamaicanGold,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
            Text(
                text = if (canTapToDismiss) "Your turn next · tap to dismiss" else "Pausing so you can note their missing numbers…",
                color = WarmCreamText.copy(alpha = 0.8f),
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun OpponentHeaderCard(
    seat: PublicPlayerSummary,
    isActiveTurn: Boolean,
    isPassingAlert: Boolean,
    isPartner: Boolean,
    callout: String?,
    voidSuits: Set<Int>,
    showXRay: Boolean,
    useColorPips: Boolean,
    modifier: Modifier = Modifier,
) {
    val borderColor = when {
        isPassingAlert -> CrimsonCaseBright
        isActiveTurn -> JamaicanGold
        isPartner -> JamaicanGreenLight.copy(alpha = 0.55f)
        else -> Color.White.copy(alpha = 0.12f)
    }
    val bgColor = when {
        isPassingAlert -> CrimsonCaseDark
        isActiveTurn -> MahoganyDark
        else -> CharcoalCard
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(if (isPassingAlert || isActiveTurn) 2.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = seat.name.removeSuffix(" (Partner)"),
                color = WarmCreamText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${seat.tileCount}c",
                color = JamaicanGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val subtitle = if (isPartner) "Partner · ${seat.score}pts" else "${seat.score} pts"
            Text(
                text = subtitle,
                color = if (isPartner) JamaicanGreenLight else MutedSandText,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (callout != null) {
                Text(
                    text = callout,
                    color = if (callout == "KNOCK!") QualityRisky else JamaicanGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }

        // Training Mode: Void suit badges tracked from knocks
        if (voidSuits.isNotEmpty()) {
            Text(
                text = "No: ${voidSuits.sorted().joinToString(" ")}",
                color = Color(0xFFFF8A80),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }

        // X-Ray Study Mode: mini revealed cards
        if (showXRay && !seat.revealedHand.isNullOrEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                seat.revealedHand.forEach { t ->
                    DominoTileView(
                        firstValue = t.low,
                        secondValue = t.high,
                        orientation = DominoOrientation.VERTICAL,
                        shortSide = 16.dp,
                        useColorPips = useColorPips,
                    )
                }
            }
        }
    }
}

@Composable
private fun SuitCounterStrip(
    suitRemaining: Map<Int, Int>,
    publicRemovedTile: Tile?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF142A1D))
            .border(1.dp, JamaicanGreenLight.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "LEFT:",
            color = JamaicanGreenLight,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        (0..6).forEach { suit ->
            val rem = suitRemaining[suit] ?: 0
            val suffix = if (publicRemovedTile == Tile.DOUBLE_BLANK && suit == 0) "*" else ""
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (rem == 0) Color.Black.copy(alpha = 0.35f)
                        else Color.White.copy(alpha = 0.08f)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "${suit}$suffix:$rem",
                    color = if (rem == 0) MutedSandText.copy(alpha = 0.45f) else WarmCreamText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun BankStackOverlay(
    bankCount: Int,
    canDrawNow: Boolean,
    onDraw: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (canDrawNow) JamaicanGold else Color.Black.copy(alpha = 0.56f)
            )
            .border(
                width = if (canDrawNow) 2.dp else 1.dp,
                color = if (canDrawNow) Color.White else WarmCreamText.copy(alpha = 0.25f),
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(enabled = canDrawNow, onClick = onDraw)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DominoTileView(
            firstValue = 0,
            secondValue = 0,
            orientation = DominoOrientation.VERTICAL,
            shortSide = 14.dp,
            isFaceDown = true,
        )
        Column {
            Text(
                text = "BANK",
                color = if (canDrawNow) CharcoalSurface else MutedSandText,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = "$bankCount",
                color = if (canDrawNow) CharcoalSurface else WarmCreamText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

@Composable
private fun PlayerHandDock(
    hand: List<Tile>,
    playableTiles: Set<Tile>,
    selectedTile: Tile?,
    hintTile: Tile?,
    isPlayersTurn: Boolean,
    useColorPips: Boolean,
    onTileTapped: (Tile) -> Unit,
) {
    val useTwoRows = hand.size > 7
    val shortSide = when {
        hand.size <= 6 -> 44.dp
        hand.size == 7 -> 42.dp
        hand.size <= 10 -> 38.dp
        else -> 35.dp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF2B1C16), Color(0xFF1B120E)),
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
            .padding(horizontal = 6.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (hand.isEmpty()) {
            Text("Hand Empty — DOMINO!", color = JamaicanGold, fontWeight = FontWeight.ExtraBold)
        } else if (useTwoRows) {
            val split = (hand.size + 1) / 2
            val topRow = hand.take(split)
            val bottomRow = hand.drop(split)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HandTileRow(
                    tiles = topRow,
                    playableTiles = playableTiles,
                    selectedTile = selectedTile,
                    hintTile = hintTile,
                    isPlayersTurn = isPlayersTurn,
                    shortSide = shortSide,
                    useColorPips = useColorPips,
                    onTileTapped = onTileTapped,
                )
                HandTileRow(
                    tiles = bottomRow,
                    playableTiles = playableTiles,
                    selectedTile = selectedTile,
                    hintTile = hintTile,
                    isPlayersTurn = isPlayersTurn,
                    shortSide = shortSide,
                    useColorPips = useColorPips,
                    onTileTapped = onTileTapped,
                )
            }
        } else {
            HandTileRow(
                tiles = hand,
                playableTiles = playableTiles,
                selectedTile = selectedTile,
                hintTile = hintTile,
                isPlayersTurn = isPlayersTurn,
                shortSide = shortSide,
                useColorPips = useColorPips,
                onTileTapped = onTileTapped,
            )
        }
    }
}

@Composable
private fun HandTileRow(
    tiles: List<Tile>,
    playableTiles: Set<Tile>,
    selectedTile: Tile?,
    hintTile: Tile?,
    isPlayersTurn: Boolean,
    shortSide: androidx.compose.ui.unit.Dp,
    useColorPips: Boolean,
    onTileTapped: (Tile) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tiles.forEach { tile ->
            val playable = isPlayersTurn && tile in playableTiles
            val selected = tile == selectedTile
            val hinted = tile == hintTile
            val liftDp = when {
                selected -> (-8).dp
                playable -> (-4).dp
                else -> 0.dp
            }
            DominoTileView(
                firstValue = tile.high,
                secondValue = tile.low,
                orientation = DominoOrientation.VERTICAL,
                shortSide = shortSide,
                useColorPips = useColorPips,
                isPlayable = if (isPlayersTurn) playable else true,
                isSelected = selected,
                isHintHighlighted = hinted,
                isDimmed = isPlayersTurn && !playable,
                onClick = if (playable) ({ onTileTapped(tile) }) else null,
                modifier = Modifier.offset(y = liftDp),
            )
        }
    }
}

@Composable
private fun CoachExplanationSheet(
    snapshot: CoachingSnapshot,
    isPlayersTurn: Boolean,
    onPlayRecommended: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Jamaican Dominoes Strategy Coach",
            color = JamaicanGold,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
        )

        snapshot.removedCardNote?.let { note ->
            Text(
                text = note,
                color = JamaicanGreenLight,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        if (snapshot.rankedMoves.isEmpty()) {
            Text(snapshot.headlineTip, color = WarmCreamText, fontSize = 14.sp)
        } else {
            snapshot.rankedMoves.take(6).forEachIndexed { idx, eval ->
                val qualityColor = when (eval.quality) {
                    MoveQuality.BEST -> QualityBest
                    MoveQuality.GOOD -> QualityGood
                    MoveQuality.RISKY -> QualityRisky
                    MoveQuality.BLUNDER -> QualityBlunder
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (idx == 0) Color(0xFF173824) else CharcoalSurface,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (idx == 0) 1.2.dp else 0.8.dp,
                                color = qualityColor.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(14.dp),
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = StrategyCoach.formatMoveShort(eval.move),
                                color = WarmCreamText,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                            )
                            Text(
                                text = "${eval.quality.label} · ${eval.tag.label}",
                                color = qualityColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                            )
                        }
                        Text(
                            text = eval.reason,
                            color = WarmCreamText.copy(alpha = 0.9f),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                }
            }

            if (isPlayersTurn && snapshot.bestMove != null) {
                Button(
                    onClick = onPlayRecommended,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JamaicanGreenLight,
                        contentColor = CharcoalSurface,
                    ),
                ) {
                    Text(
                        text = "PLAY ${StrategyCoach.formatMoveShort(snapshot.bestMove.move)}",
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Back to Table", color = WarmCreamText)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoundEndOverlay(
    view: PlayerViewState,
    recap: RoundCoachingRecap?,
    useColorPips: Boolean,
    onNextRound: () -> Unit,
    onPlayAgain: () -> Unit,
    onExitToHome: () -> Unit,
) {
    val result = view.lastRoundResult ?: return
    val isMatchOver = view.phase == RoundPhase.MATCH_OVER
    val winnerName = result.winnerSeatId?.let { view.players[it].name }

    val headline = when {
        result.isSixLoveMatchWin -> "SIX LOVE! 6–0 SHUTOUT!"
        result.reason == RoundEndReason.BLOCKED_TIE -> "LOCKED GAME TIED!"
        result.reason == RoundEndReason.BLOCKED_WIN -> "LOCKED GAME — COUNT WIN!"
        isMatchOver -> "MATCH COMPLETE!"
        else -> "DOMINO!"
    }

    val subline = when (result.reason) {
        RoundEndReason.DOMINO -> {
            val teamSuffix = if (view.config.isPartners) " (Team +${result.pointsAwarded})" else " (+${result.pointsAwarded} pt${if (result.pointsAwarded > 1) "s" else ""})"
            "$winnerName emptied their hand!$teamSuffix"
        }
        RoundEndReason.BLOCKED_WIN -> {
            "$winnerName had the lowest individual hand (${result.lowestPipValue} pips) · +${result.pointsAwarded} pt${if (result.pointsAwarded > 1) "s" else ""}"
        }
        RoundEndReason.BLOCKED_TIE -> {
            val tiedNames = result.tiedSeatIds.joinToString(" & ") { view.players[it].name }
            "$tiedNames tied at ${result.lowestPipValue} pips — 0 points awarded. Next game is worth ${result.nextRoundStake} POINTS!"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = CharcoalCard),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .border(
                        width = 1.6.dp,
                        color = if (result.isSixLoveMatchWin) JamaicanGold else JamaicanGold.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(22.dp),
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = headline,
                    color = if (result.reason == RoundEndReason.BLOCKED_TIE) QualityRisky else JamaicanGold,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    text = subline,
                    color = WarmCreamText,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                )

                // Blind card reveal (3P optional house rule)
                result.hiddenRemovedTileRevealed?.let { hidden ->
                    Text(
                        text = "Hidden removed card was: $hidden",
                        color = MutedSandText,
                        fontSize = 12.sp,
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                // Revealed Hands & Pip Count Breakdown
                Text(
                    text = "REMAINING HANDS & PIP COUNT",
                    color = MutedSandText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                )
                view.players.forEach { seat ->
                    val pips = result.handPipCounts[seat.seatId] ?: 0
                    val tiles = result.revealedHands[seat.seatId].orEmpty()
                    val isLowestWinner = seat.seatId == result.winnerSeatId
                    val isTiedLowest = seat.seatId in result.tiedSeatIds

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    isLowestWinner -> Color(0xFF173D25)
                                    isTiedLowest -> Color(0xFF3E2D12)
                                    else -> CharcoalSurface
                                }
                            )
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${seat.name} (${seat.score}/${view.config.targetPoints} pts)",
                                color = WarmCreamText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = if (tiles.isEmpty()) "DOMINO (0)" else "$pips pips",
                                color = when {
                                    isLowestWinner -> JamaicanGreenLight
                                    isTiedLowest -> JamaicanGold
                                    else -> MutedSandText
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                            )
                        }
                        if (tiles.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                tiles.forEach { t ->
                                    DominoTileView(
                                        firstValue = t.low,
                                        secondValue = t.high,
                                        orientation = DominoOrientation.HORIZONTAL,
                                        shortSide = 20.dp,
                                        useColorPips = useColorPips,
                                    )
                                }
                            }
                        }
                    }
                }

                // Training Mode Strategy Recap
                if (recap != null && recap.totalDecisions > 0) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                    Text(
                        text = "TRAINING COACH RECAP · ${recap.accuracyPercent}% ACCURACY",
                        color = JamaicanGreenLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = "${recap.optimalDecisions}/${recap.totalDecisions} optimal plays (${recap.goodOrBetterDecisions} solid or better)",
                        color = MutedSandText,
                        fontSize = 12.sp,
                    )
                    recap.turningPoints.forEach { tp ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CharcoalSurface)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "Turn ${tp.moveNumber}: Played ${StrategyCoach.formatMoveShort(tp.playedMove)} (${tp.playedQuality.label})",
                                color = QualityRisky,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Better: ${StrategyCoach.formatMoveShort(tp.recommendedMove)} — ${tp.recommendedReason}",
                                color = WarmCreamText,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onExitToHome,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Home", color = WarmCreamText)
                    }
                    Button(
                        onClick = if (isMatchOver) onPlayAgain else onNextRound,
                        modifier = Modifier.weight(1.5f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JamaicanGold,
                            contentColor = CharcoalSurface,
                        ),
                    ) {
                        val cta = when {
                            isMatchOver -> "PLAY AGAIN"
                            result.nextRoundStake >= 2 -> "DEAL ${result.nextRoundStake}-PT GAME"
                            else -> "NEXT ROUND"
                        }
                        Text(cta, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
