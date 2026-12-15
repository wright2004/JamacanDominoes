package com.example.jamaicandominoes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jamaicandominoes.data.AppSettings
import com.example.jamaicandominoes.data.LifetimeStats
import com.example.jamaicandominoes.engine.PoseRule
import com.example.jamaicandominoes.engine.TurnDirection
import com.example.jamaicandominoes.theme.CharcoalCard
import com.example.jamaicandominoes.theme.CharcoalSurface
import com.example.jamaicandominoes.theme.JamaicanGold
import com.example.jamaicandominoes.theme.JamaicanGreenLight
import com.example.jamaicandominoes.theme.MahoganyDark
import com.example.jamaicandominoes.theme.MutedSandText
import com.example.jamaicandominoes.theme.WarmCreamText
import com.example.jamaicandominoes.ui.components.TableThemeStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    stats: LifetimeStats,
    onResetStats: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = CharcoalSurface,
        topBar = {
            TopAppBar(
                title = { Text("Trophy Case & Stats", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MahoganyDark,
                    titleContentColor = WarmCreamText,
                    navigationIconContentColor = WarmCreamText,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MahoganyDark),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.2.dp, JamaicanGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "SIX-LOVE VICTORIES",
                            color = JamaicanGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.5.sp,
                        )
                        Text(
                            text = "${stats.sixLoveWins}",
                            color = WarmCreamText,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            text = "Matches won 6–0 (shutout)",
                            color = MutedSandText,
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatBox("Matches Won", "${stats.matchesWon} / ${stats.matchesPlayed}", Modifier.weight(1f))
                    StatBox("Training Accuracy", "${stats.averageTrainingAccuracy}%", Modifier.weight(1f))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatBox("Domino Wins", "${stats.roundsWonByDomino}", Modifier.weight(1f))
                    StatBox("Block Wins", "${stats.roundsWonByBlock}", Modifier.weight(1f))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatBox("2-Pt Carryover Wins", "${stats.twoPointCarryoverWins}", Modifier.weight(1f))
                    StatBox("Coached Rounds", "${stats.trainingRoundsCompleted}", Modifier.weight(1f))
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onResetStats,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Reset Lifetime Stats", color = MutedSandText)
                }
            }
        }
    }
}

@Composable
private fun StatBox(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CharcoalCard),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, color = MutedSandText, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, color = WarmCreamText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = CharcoalSurface,
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MahoganyDark,
                    titleContentColor = WarmCreamText,
                    navigationIconContentColor = WarmCreamText,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SettingsSectionHeader("Table & Domino Look")
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CharcoalCard),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Table Surface", color = WarmCreamText, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TableThemeStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = settings.tableTheme == style,
                                    onClick = { onUpdateSettings { it.copy(tableTheme = style) } },
                                    label = { Text(style.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = JamaicanGold,
                                        selectedLabelColor = CharcoalSurface,
                                    ),
                                )
                            }
                        }
                        SettingSwitchRow(
                            title = "Color-Coded Pips",
                            subtitle = "Off = Classic recessed jet-black pips (default)",
                            checked = settings.useColorPips,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(useColorPips = v) } },
                        )
                    }
                }
            }

            item {
                SettingsSectionHeader("Sound & Haptics")
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CharcoalCard),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingSwitchRow(
                            title = "Wooden Table Audio",
                            subtitle = "Clack, Slam, Knock, Bank draw & win chime",
                            checked = settings.soundEnabled,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(soundEnabled = v) } },
                        )
                        SettingSwitchRow(
                            title = "Tactile Haptics",
                            subtitle = "Heavy vibration thump on Slams & double-tap on Knocks",
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } },
                        )
                    }
                }
            }

            item {
                SettingsSectionHeader("Table Rules")
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CharcoalCard),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Turn Direction", color = WarmCreamText, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.defaultTurnDirection == TurnDirection.COUNTER_CLOCKWISE,
                                onClick = { onUpdateSettings { it.copy(defaultTurnDirection = TurnDirection.COUNTER_CLOCKWISE) } },
                                label = { Text("Counter-Clockwise (Jamaican)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JamaicanGold,
                                    selectedLabelColor = CharcoalSurface,
                                ),
                            )
                            FilterChip(
                                selected = settings.defaultTurnDirection == TurnDirection.CLOCKWISE,
                                onClick = { onUpdateSettings { it.copy(defaultTurnDirection = TurnDirection.CLOCKWISE) } },
                                label = { Text("Clockwise") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JamaicanGold,
                                    selectedLabelColor = CharcoalSurface,
                                ),
                            )
                        }

                        Text("Subsequent Round Pose", color = WarmCreamText, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.defaultPoseRule == PoseRule.WINNER_POSES_ANY,
                                onClick = { onUpdateSettings { it.copy(defaultPoseRule = PoseRule.WINNER_POSES_ANY) } },
                                label = { Text("Winner Poses Any") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JamaicanGold,
                                    selectedLabelColor = CharcoalSurface,
                                ),
                            )
                            FilterChip(
                                selected = settings.defaultPoseRule == PoseRule.ALWAYS_DOUBLE_SIX,
                                onClick = { onUpdateSettings { it.copy(defaultPoseRule = PoseRule.ALWAYS_DOUBLE_SIX) } },
                                label = { Text("Always [6|6]") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JamaicanGold,
                                    selectedLabelColor = CharcoalSurface,
                                ),
                            )
                        }
                    }
                }
            }

            item {
                SettingsSectionHeader("Training Mode Overlays")
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CharcoalCard),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingSwitchRow(
                            title = "Suit Counter Strip",
                            subtitle = "Show remaining unplayed tiles for suits 0–6",
                            checked = settings.showSuitCounterInTraining,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showSuitCounterInTraining = v) } },
                        )
                        SettingSwitchRow(
                            title = "Opponent Void Badges",
                            subtitle = "Show suits each player knocked (passed) on",
                            checked = settings.showOpponentVoidsInTraining,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showOpponentVoidsInTraining = v) } },
                        )
                        SettingSwitchRow(
                            title = "Always Highlight Best Tile",
                            subtitle = "Green coach glow on your top-ranked move",
                            checked = settings.showHintGlowInTraining,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showHintGlowInTraining = v) } },
                        )
                        SettingSwitchRow(
                            title = "Blunder Guard",
                            subtitle = "Warn before playing a major strategic mistake",
                            checked = settings.blunderGuardInTraining,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(blunderGuardInTraining = v) } },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        color = JamaicanGold,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = WarmCreamText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = MutedSandText, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CharcoalSurface,
                checkedTrackColor = JamaicanGreenLight,
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesGuideScreen(onBack: () -> Unit) {
    Scaffold(
        containerColor = CharcoalSurface,
        topBar = {
            TopAppBar(
                title = { Text("Jamaican Dominoes Guide", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MahoganyDark,
                    titleContentColor = WarmCreamText,
                    navigationIconContentColor = WarmCreamText,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GuideCard(
                    title = "Authentic Jamaican Rules",
                    bullets = listOf(
                        "Pose: Double-Six [6|6] opens Game 1 (if in the Bank, highest double poses). After Game 1, the previous round's winner poses any card.",
                        "Six-Love: Matches default to First to 6 points. Winning 6–0 (shutout) is a legendary Six-Love!",
                        "Blocked / Locked Game: When nobody can play and the Bank is empty, everyone counts pips. The single LOWEST INDIVIDUAL hand wins — even in 2v2 Partners.",
                        "2-Point Tie Carryover: If competing players (or opposing teams in 2v2) tie for lowest individual hand on a lock, 0 points are awarded and the NEXT game is worth 2 points and starts with Double-Six [6|6]!",
                        "Bank Draw (5-Card Mode): When unable to play, draw from the Bank down to 0 cards (no untouchable cards).",
                    ),
                )
            }
            item {
                GuideCard(
                    title = "Four Game Modes",
                    bullets = listOf(
                        "4 Players · 7 Cards: Classic full 28-tile table in Cut Throat or Partners (2v2).",
                        "3 Players · 9 Cards: Cut Throat with 1 card removed before dealing — defaults to removing the Double Blank [0|0] (leaving 6 blank tiles in play).",
                        "2 Players · 14 Cards: All 28 tiles dealt head-to-head for pure deduction.",
                        "2–4 Players · 5 Cards + Bank: Deal 5 each and draw from the remaining Bank tiles when stuck.",
                    ),
                )
            }
            item {
                GuideCard(
                    title = "Winning Strategy Tips (Training Mode)",
                    bullets = listOf(
                        "Count Suits: Every number 0–6 appears on 7 tiles (6 for blanks when [0|0] is removed). Once 6 are played, watch who holds the last one.",
                        "Punish Knocks: Remember which ends an opponent knocked (passed) on — putting that suit back out forces another pass.",
                        "Protect Heavy Doubles: Play [6|6] and [5|5] before their suit runs dry so they don't get killed in your hand.",
                        "Partner Play (2v2): Keep your partner's opening pose suit alive, and never leave both ends on numbers your partner knocked on.",
                        "Count Before Locking: Only lock the board when your remaining pip count is low enough to beat the table's lowest hand!",
                    ),
                )
            }
        }
    }
}

@Composable
private fun GuideCard(title: String, bullets: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CharcoalCard),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = JamaicanGold, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            bullets.forEach { b ->
                Text(
                    text = "• $b",
                    color = WarmCreamText.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }
        }
    }
}
