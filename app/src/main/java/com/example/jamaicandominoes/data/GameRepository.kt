package com.example.jamaicandominoes.data

import android.content.Context
import com.example.jamaicandominoes.engine.AiDifficulty
import com.example.jamaicandominoes.engine.AuthoritativeGameState
import com.example.jamaicandominoes.engine.PoseRule
import com.example.jamaicandominoes.engine.TurnDirection
import com.example.jamaicandominoes.ui.components.TableThemeStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class AppSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val tableTheme: TableThemeStyle = TableThemeStyle.MAHOGANY_WOOD,
    val useColorPips: Boolean = false, // Classic black pips from reference photo by default
    val defaultTurnDirection: TurnDirection = TurnDirection.COUNTER_CLOCKWISE,
    val defaultPoseRule: PoseRule = PoseRule.WINNER_POSES_ANY,
    val defaultAiDifficulty: AiDifficulty = AiDifficulty.YARD_REGULAR,
    val showSuitCounterInTraining: Boolean = true,
    val showOpponentVoidsInTraining: Boolean = true,
    val showHintGlowInTraining: Boolean = true,
    val blunderGuardInTraining: Boolean = true,
)

@Serializable
data class LifetimeStats(
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val sixLoveWins: Int = 0,
    val roundsWonByDomino: Int = 0,
    val roundsWonByBlock: Int = 0,
    val twoPointCarryoverWins: Int = 0,
    val trainingRoundsCompleted: Int = 0,
    val cumulativeTrainingAccuracy: Int = 0,
) {
    val averageTrainingAccuracy: Int
        get() = if (trainingRoundsCompleted == 0) 0 else cumulativeTrainingAccuracy / trainingRoundsCompleted
}

class GameRepository(context: Context) {
    private val prefs = context.getSharedPreferences("jamaican_dominoes_prefs", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _stats = MutableStateFlow(loadStats())
    val stats: StateFlow<LifetimeStats> = _stats.asStateFlow()

    private val _hasSavedMatch = MutableStateFlow(prefs.contains(KEY_SAVED_MATCH))
    val hasSavedMatch: StateFlow<Boolean> = _hasSavedMatch.asStateFlow()

    private fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs.edit().putString(KEY_SETTINGS, json.encodeToString(updated)).apply()
    }

    private fun loadStats(): LifetimeStats {
        val raw = prefs.getString(KEY_STATS, null) ?: return LifetimeStats()
        return runCatching { json.decodeFromString<LifetimeStats>(raw) }.getOrDefault(LifetimeStats())
    }

    fun updateStats(transform: (LifetimeStats) -> LifetimeStats) {
        val updated = transform(_stats.value)
        _stats.value = updated
        prefs.edit().putString(KEY_STATS, json.encodeToString(updated)).apply()
    }

    fun resetStats() {
        val fresh = LifetimeStats()
        _stats.value = fresh
        prefs.edit().putString(KEY_STATS, json.encodeToString(fresh)).apply()
    }

    fun saveActiveMatch(state: AuthoritativeGameState) {
        runCatching {
            val encoded = json.encodeToString(state)
            prefs.edit().putString(KEY_SAVED_MATCH, encoded).apply()
            _hasSavedMatch.value = true
        }
    }

    fun loadSavedMatch(): AuthoritativeGameState? {
        val raw = prefs.getString(KEY_SAVED_MATCH, null) ?: return null
        return runCatching { json.decodeFromString<AuthoritativeGameState>(raw) }.getOrNull()
    }

    fun clearSavedMatch() {
        prefs.edit().remove(KEY_SAVED_MATCH).apply()
        _hasSavedMatch.value = false
    }

    private companion object {
        const val KEY_SETTINGS = "app_settings_v1"
        const val KEY_STATS = "lifetime_stats_v1"
        const val KEY_SAVED_MATCH = "saved_match_v1"
    }
}
