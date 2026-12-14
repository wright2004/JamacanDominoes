package com.example.jamaicandominoes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jamaicandominoes.data.AppSettings
import com.example.jamaicandominoes.data.LifetimeStats
import com.example.jamaicandominoes.engine.AiDifficulty
import com.example.jamaicandominoes.engine.GameConfig
import com.example.jamaicandominoes.engine.GameMode
import com.example.jamaicandominoes.engine.RemovedCardMode
import com.example.jamaicandominoes.engine.TeamStyle
import com.example.jamaicandominoes.engine.Tile
import com.example.jamaicandominoes.theme.CharcoalCard
import com.example.jamaicandominoes.theme.CharcoalSurface
import com.example.jamaicandominoes.theme.CrimsonCaseDark
import com.example.jamaicandominoes.theme.CrimsonCaseMid
import com.example.jamaicandominoes.theme.JamaicanGold
import com.example.jamaicandominoes.theme.JamaicanGreen
import com.example.jamaicandominoes.theme.JamaicanGreenLight
import com.example.jamaicandominoes.theme.MahoganyDark
import com.example.jamaicandominoes.theme.MahoganyLight
import com.example.jamaicandominoes.theme.MahoganyMid
import com.example.jamaicandominoes.theme.MutedSandText
import com.example.jamaicandominoes.theme.WarmCreamText
import com.example.jamaicandominoes.ui.components.DominoOrientation
import com.example.jamaicandominoes.ui.components.DominoTileView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    settings: AppSettings,
    stats: LifetimeStats,
    hasSavedMatch: Boolean,
    onStartMatch: (GameConfig) -> Unit,
    onResumeMatch: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var setupMode by remember { mutableStateOf<GameMode?>(null) }
    var setupDefaultTraining by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MahoganyDark, CharcoalSurface, Color(0xFF120D0B)),
                )
            ),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Brand Hero Card
            item {
                HeroHeaderCard(
                    useColorPips = settings.useColorPips,
                    sixLoveWins = stats.sixLoveWins,
                    onOpenStats = onOpenStats,
                    onOpenSettings = onOpenSettings,
                    onOpenGuide = onOpenGuide,
                )
            }

            // Resume Saved Match Banner
            if (hasSavedMatch) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onResumeMatch),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = JamaicanGreen.copy(alpha = 0.25f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, JamaicanGreenLight.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = JamaicanGreenLight,
                                modifier = Modifier.size(30.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Resume Match in Progress",
                                    color = WarmCreamText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                                Text(
                                    text = "Pick up right where you left off",
                                    color = MutedSandText,
                                    fontSize = 12.sp,
                                )
                            }
                            Text(
                                text = "PLAY",
                                color = JamaicanGreenLight,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }

            // Dedicated Training Mode Launch Banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            setupDefaultTraining = true
                            setupMode = GameMode.FOUR_PLAYER_SEVEN
                        },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF1D4D30), Color(0xFF143521)),
                                ),
                                shape = RoundedCornerShape(18.dp),
                            )
                            .border(1.2.dp, JamaicanGold.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(JamaicanGold.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = JamaicanGold,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Training Mode · Strategy Coach",
                                color = JamaicanGold,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Live move hints, suit counter, pass tracker & post-hand coaching in any game mode",
                                color = WarmCreamText.copy(alpha = 0.9f),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "CHOOSE GAME TYPE",
                    color = MutedSandText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                )
            }

            // All 4 Requested Game Mode Cards
            item {
                GameModeCard(
                    title = "4 Players · 7 Cards Each",
                    badge = "CLASSIC · 28 TILES",
                    subtitle = "Choose Cut Throat (every player for themselves) or Partners (2v2) · First to 6 (Six-Love)",
                    accentColor = JamaicanGold,
                    tileA = 6 to 6,
                    tileB = 5 to 4,
                    useColorPips = settings.useColorPips,
                    onClick = {
                        setupDefaultTraining = false
                        setupMode = GameMode.FOUR_PLAYER_SEVEN
                    },
                )
            }

            item {
                GameModeCard(
                    title = "3 Players · 9 Cards Each",
                    badge = "1 CARD REMOVED · [0|0] DEFAULT",
                    subtitle = "Cut Throat · 27 cards dealt with Double Blank removed by default (or pick a blind/custom card)",
                    accentColor = CrimsonCaseMid,
                    tileA = 0 to 0,
                    tileB = 6 to 3,
                    useColorPips = settings.useColorPips,
                    onClick = {
                        setupDefaultTraining = false
                        setupMode = GameMode.THREE_PLAYER_NINE
                    },
                )
            }

            item {
                GameModeCard(
                    title = "2 Players · 14 Cards Each",
                    badge = "HEAD-TO-HEAD · 28 TILES",
                    subtitle = "Pure full-hand strategy & card counting — every domino is in play with zero Bank",
                    accentColor = Color(0xFF5DADE2),
                    tileA = 6 to 5,
                    tileB = 4 to 4,
                    useColorPips = settings.useColorPips,
                    onClick = {
                        setupDefaultTraining = false
                        setupMode = GameMode.TWO_PLAYER_FOURTEEN
                    },
                )
            }

            item {
                GameModeCard(
                    title = "2–4 Players · 5 Cards + Bank",
                    badge = "DRAW FROM THE BANK",
                    subtitle = "5 cards each — draw from the Bank down to 0 when you can't play (no untouchable cards)",
                    accentColor = JamaicanGreenLight,
                    tileA = 3 to 2,
                    tileB = 5 to 1,
                    useColorPips = settings.useColorPips,
                    onClick = {
                        setupDefaultTraining = false
                        setupMode = GameMode.BANK_DRAW_FIVE
                    },
                )
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // Match Setup Modal Sheet
    val activeSetupMode = setupMode
    if (activeSetupMode != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { setupMode = null },
            sheetState = sheetState,
            containerColor = CharcoalCard,
            contentColor = WarmCreamText,
        ) {
            MatchSetupSheetContent(
                initialMode = activeSetupMode,
                initialTrainingEnabled = setupDefaultTraining,
                settings = settings,
                onLaunch = { config ->
                    setupMode = null
                    onStartMatch(config)
                },
            )
        }
    }
}

@Composable
private fun HeroHeaderCard(
    useColorPips: Boolean,
    sixLoveWins: Int,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGuide: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(MahoganyLight, MahoganyMid, CrimsonCaseDark),
                )
            )
            .border(1.2.dp, JamaicanGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "JAMAICAN",
                        color = JamaicanGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.2.sp,
                    )
                    Text(
                        text = "DOMINOES",
                        color = WarmCreamText,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = "Six-Love · Lowest Count · 2-Pt Ties",
                        color = WarmCreamText.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                    )
                }

                // Authentic thick warm-ivory domino emblem matching user's photo!
                Box(
                    modifier = Modifier.padding(start = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DominoTileView(
                        firstValue = 5,
                        secondValue = 3,
                        orientation = DominoOrientation.VERTICAL,
                        shortSide = 30.dp,
                        useColorPips = useColorPips,
                        modifier = Modifier
                            .rotate(-14f)
                            .padding(end = 26.dp, top = 6.dp),
                    )
                    DominoTileView(
                        firstValue = 6,
                        secondValue = 6,
                        orientation = DominoOrientation.VERTICAL,
                        shortSide = 32.dp,
                        useColorPips = useColorPips,
                        modifier = Modifier
                            .rotate(10f)
                            .padding(start = 22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenStats)
                        .background(Color.Black.copy(alpha = 0.28f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Stats",
                        tint = JamaicanGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Six-Love: $sixLoveWins · Stats",
                        color = WarmCreamText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Row {
                    IconButton(onClick = onOpenGuide) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "Rules & Strategy Guide",
                            tint = WarmCreamText,
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = WarmCreamText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameModeCard(
    title: String,
    badge: String,
    subtitle: String,
    accentColor: Color,
    tileA: Pair<Int, Int>,
    tileB: Pair<Int, Int>,
    useColorPips: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CharcoalCard),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = badge,
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    color = WarmCreamText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = MutedSandText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DominoTileView(
                    firstValue = tileA.first,
                    secondValue = tileA.second,
                    shortSide = 22.dp,
                    useColorPips = useColorPips,
                )
                DominoTileView(
                    firstValue = tileB.first,
                    secondValue = tileB.second,
                    shortSide = 22.dp,
                    useColorPips = useColorPips,
                )
            }
        }
    }
}

@Composable
private fun MatchSetupSheetContent(
    initialMode: GameMode,
    initialTrainingEnabled: Boolean,
    settings: AppSettings,
    onLaunch: (GameConfig) -> Unit,
) {
    var selectedMode by remember { mutableStateOf(initialMode) }
    var bankPlayerCount by remember { mutableIntStateOf(4) }
    var teamStyle by remember { mutableStateOf(TeamStyle.CUT_THROAT) }
    var removedMode by remember { mutableStateOf(RemovedCardMode.DOUBLE_BLANK) }
    var difficulty by remember { mutableStateOf(settings.defaultAiDifficulty) }
    var targetPoints by remember { mutableIntStateOf(6) }
    var trainingEnabled by remember { mutableStateOf(initialTrainingEnabled) }

    val effectivePlayerCount = when (selectedMode) {
        GameMode.FOUR_PLAYER_SEVEN -> 4
        GameMode.THREE_PLAYER_NINE -> 3
        GameMode.TWO_PLAYER_FOURTEEN -> 2
        GameMode.BANK_DRAW_FIVE -> bankPlayerCount
    }
    val supportsPartners = effectivePlayerCount == 4 &&
        (selectedMode == GameMode.FOUR_PLAYER_SEVEN || selectedMode == GameMode.BANK_DRAW_FIVE)
    val effectiveTeamStyle = if (supportsPartners) teamStyle else TeamStyle.CUT_THROAT

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Match Setup",
            color = JamaicanGold,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
        )

        // Allow switching mode inside setup sheet (super handy when launched from Training Mode!)
        Text("Game Type", color = MutedSandText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                GameMode.FOUR_PLAYER_SEVEN to "4P · 7",
                GameMode.THREE_PLAYER_NINE to "3P · 9",
                GameMode.TWO_PLAYER_FOURTEEN to "2P · 14",
                GameMode.BANK_DRAW_FIVE to "5 + Bank",
            ).forEach { (mode, label) ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { selectedMode = mode },
                    label = { Text(label, fontSize = 12.sp) },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = JamaicanGold,
                        selectedLabelColor = CharcoalSurface,
                    ),
                )
            }
        }

        // Player count selector for 5-card Bank mode
        if (selectedMode == GameMode.BANK_DRAW_FIVE) {
            Text(
                "Players (5 cards each, rest in Bank)",
                color = MutedSandText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2 to "2P (18 Bank)", 3 to "3P (13 Bank)", 4 to "4P (8 Bank)").forEach { (cnt, label) ->
                    FilterChip(
                        selected = bankPlayerCount == cnt,
                        onClick = { bankPlayerCount = cnt },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = JamaicanGold,
                            selectedLabelColor = CharcoalSurface,
                        ),
                    )
                }
            }
        }

        // Cut Throat vs Partners choice for 4-player modes
        if (supportsPartners) {
            Text("4-Player Style", color = MutedSandText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = effectiveTeamStyle == TeamStyle.CUT_THROAT,
                    onClick = { teamStyle = TeamStyle.CUT_THROAT },
                    label = { Text("Cut Throat (Free-for-All)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = JamaicanGold,
                        selectedLabelColor = CharcoalSurface,
                    ),
                )
                FilterChip(
                    selected = effectiveTeamStyle == TeamStyle.PARTNERS_2V2,
                    onClick = { teamStyle = TeamStyle.PARTNERS_2V2 },
                    label = { Text("Partners (2v2)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = JamaicanGreenLight,
                        selectedLabelColor = CharcoalSurface,
                    ),
                )
            }
        }

        // Removed Card option for 3-Player 9-Card mode
        if (selectedMode == GameMode.THREE_PLAYER_NINE) {
            Text("Removed Card (27 dealt)", color = MutedSandText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = removedMode == RemovedCardMode.DOUBLE_BLANK,
                    onClick = { removedMode = RemovedCardMode.DOUBLE_BLANK },
                    label = { Text("Double Blank [0|0]") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = JamaicanGold,
                        selectedLabelColor = CharcoalSurface,
                    ),
                )
                FilterChip(
                    selected = removedMode == RemovedCardMode.RANDOM_BLIND,
                    onClick = { removedMode = RemovedCardMode.RANDOM_BLIND },
                    label = { Text("Random Blind Card") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = JamaicanGold,
                        selectedLabelColor = CharcoalSurface,
                    ),
                )
            }
        }

        // AI Difficulty
        Text("AI Skill Level", color = MutedSandText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiDifficulty.entries.forEach { diff ->
                FilterChip(
                    selected = difficulty == diff,
                    onClick = { difficulty = diff },
                    label = { Text(diff.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = JamaicanGold,
                        selectedLabelColor = CharcoalSurface,
                    ),
                )
            }
        }

        // Match Target
        Text("Match Target (Blocked ties = 2 pts next game)", color = MutedSandText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1 to "1 Game", 3 to "First to 3", 6 to "6 (Six-Love)", 10 to "First to 10").forEach { (pts, label) ->
                FilterChip(
                    selected = targetPoints == pts,
                    onClick = { targetPoints = pts },
                    label = { Text(label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = JamaicanGold,
                        selectedLabelColor = CharcoalSurface,
                    ),
                )
            }
        }

        // Training Mode Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF163D26).copy(alpha = 0.65f))
                .border(1.dp, JamaicanGreenLight.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Training Mode (Strategy Hints)",
                    color = WarmCreamText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
                Text(
                    text = "Live move coach, suit counter, pass badges & blunder guard",
                    color = MutedSandText,
                    fontSize = 11.sp,
                )
            }
            Switch(
                checked = trainingEnabled,
                onCheckedChange = { trainingEnabled = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = CharcoalSurface,
                    checkedTrackColor = JamaicanGreenLight,
                ),
            )
        }

        Button(
            onClick = {
                onLaunch(
                    GameConfig(
                        mode = selectedMode,
                        playerCount = effectivePlayerCount,
                        teamStyle = effectiveTeamStyle,
                        removedCardMode = removedMode,
                        specificRemovedTile = Tile.DOUBLE_BLANK,
                        targetPoints = targetPoints,
                        turnDirection = settings.defaultTurnDirection,
                        poseRule = settings.defaultPoseRule,
                        aiDifficulty = difficulty,
                        trainingModeEnabled = trainingEnabled,
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = JamaicanGold,
                contentColor = CharcoalSurface,
            ),
        ) {
            Text(
                text = if (trainingEnabled) "START TRAINING MATCH" else "DEAL THE CARDS",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                letterSpacing = 0.8.sp,
            )
        }
    }
}
