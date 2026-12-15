package com.example.jamaicandominoes

import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.jamaicandominoes.ui.GameViewModel
import com.example.jamaicandominoes.ui.screens.GameTableScreen
import com.example.jamaicandominoes.ui.screens.HomeScreen
import com.example.jamaicandominoes.ui.screens.RulesGuideScreen
import com.example.jamaicandominoes.ui.screens.SettingsScreen
import com.example.jamaicandominoes.ui.screens.StatsScreen

@Composable
fun MainNavigation(
    viewModel: GameViewModel = viewModel(),
) {
    val backStack = rememberNavBackStack(HomeKey)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NavDisplay(
        backStack = backStack,
        onBack = {
            if (backStack.lastOrNull() == GameTableKey) {
                viewModel.leaveMatchKeepSaved()
            }
            if (backStack.size > 1) {
                backStack.removeLastOrNull()
            }
        },
        entryProvider = entryProvider {
            entry<HomeKey> {
                HomeScreen(
                    settings = uiState.settings,
                    stats = uiState.stats,
                    hasSavedMatch = uiState.hasSavedMatch,
                    onStartMatch = { config ->
                        viewModel.startNewMatch(config)
                        backStack.add(GameTableKey)
                    },
                    onResumeMatch = {
                        if (viewModel.resumeSavedMatch()) {
                            backStack.add(GameTableKey)
                        }
                    },
                    onOpenStats = { backStack.add(StatsKey) },
                    onOpenSettings = { backStack.add(SettingsKey) },
                    onOpenGuide = { backStack.add(GuideKey) },
                    modifier = Modifier.safeDrawingPadding(),
                )
            }

            entry<GameTableKey> {
                GameTableScreen(
                    uiState = uiState,
                    onTileTapped = viewModel::onTileTapped,
                    onBoardEndSelected = viewModel::onBoardEndSelected,
                    onDrawFromBank = viewModel::onDrawFromBank,
                    onPassTurn = viewModel::onPassTurn,
                    onToggleSlam = viewModel::toggleSlamArmed,
                    onRequestHint = viewModel::requestHint,
                    onDismissCoachSheet = viewModel::dismissCoachSheet,
                    onPlayRecommended = viewModel::playRecommendedMoveFromCoach,
                    onToggleTraining = viewModel::toggleTrainingModeInMatch,
                    onToggleXRay = viewModel::toggleXRayStudyMode,
                    onUndo = viewModel::undoLastHumanTurn,
                    onConfirmBlunder = viewModel::confirmBlunderMoveAnyway,
                    onDismissBlunder = viewModel::dismissBlunderWarning,
                    onDismissPassAlert = viewModel::dismissPassAlertIfHumansTurn,
                    onNextRound = viewModel::startNextRound,
                    onPlayAgain = {
                        val cfg = uiState.viewState?.config
                        if (cfg != null) viewModel.startNewMatch(cfg)
                    },
                    onExitToHome = {
                        viewModel.leaveMatchKeepSaved()
                        backStack.removeLastOrNull()
                    },
                    modifier = Modifier.safeDrawingPadding(),
                )
            }

            entry<StatsKey> {
                StatsScreen(
                    stats = uiState.stats,
                    onResetStats = viewModel::resetStats,
                    onBack = { backStack.removeLastOrNull() },
                )
            }

            entry<SettingsKey> {
                SettingsScreen(
                    settings = uiState.settings,
                    onUpdateSettings = viewModel::updateSettings,
                    onBack = { backStack.removeLastOrNull() },
                )
            }

            entry<GuideKey> {
                RulesGuideScreen(
                    onBack = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}
