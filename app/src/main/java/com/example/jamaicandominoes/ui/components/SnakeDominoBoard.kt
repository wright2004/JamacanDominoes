package com.example.jamaicandominoes.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jamaicandominoes.engine.BoardChain
import com.example.jamaicandominoes.engine.BoardEnd
import com.example.jamaicandominoes.engine.Tile
import com.example.jamaicandominoes.theme.CrimsonCaseDark
import com.example.jamaicandominoes.theme.CrimsonCaseMid
import com.example.jamaicandominoes.theme.JamaicanGold
import com.example.jamaicandominoes.theme.JamaicanGreenLight
import com.example.jamaicandominoes.theme.MahoganyDark
import com.example.jamaicandominoes.theme.MahoganyLight
import com.example.jamaicandominoes.theme.MahoganyMid
import com.example.jamaicandominoes.theme.WarmCreamText
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

enum class TableThemeStyle(val label: String) {
    MAHOGANY_WOOD("Veranda Wood"),
    CRIMSON_CASE("Crimson Case"),
}

private data class LayoutTile(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val firstVal: Int,
    val secondVal: Int,
    val isHorizontal: Boolean,
    val isNewest: Boolean,
    val wasSlammed: Boolean,
)

private data class ChainLayout(
    val tiles: List<LayoutTile>,
    val leftDropCenter: Offset,
    val rightDropCenter: Offset,
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
)

private const val GAP = 0.08f
private const val MAX_HALF_X = 4.9f

private fun computeSnakeLayout(board: BoardChain): ChainLayout? {
    if (board.isEmpty) return null
    val placed = board.placedTiles
    val poseIdx = board.poseIndex.coerceIn(0, placed.lastIndex)
    val pose = placed[poseIdx]

    val result = mutableListOf<LayoutTile>()

    // 1. Anchor pose tile at origin (0, 0)
    val poseIsDouble = pose.tile.isDouble
    val poseHalfW = if (poseIsDouble) 0.5f else 1.0f
    val poseHalfH = if (poseIsDouble) 1.0f else 0.5f
    result += LayoutTile(
        left = -poseHalfW,
        top = -poseHalfH,
        width = poseHalfW * 2f,
        height = poseHalfH * 2f,
        firstVal = pose.leftValue,
        secondVal = pose.rightValue,
        isHorizontal = !poseIsDouble,
        isNewest = placed.size == 1,
        wasSlammed = pose.wasSlammed,
    )

    // 2. Grow RIGHT arm (poseIdx + 1 .. lastIndex) rightward & downward
    var rDir = 1
    var rRowY = 0f
    var rCursorX = poseHalfW
    var rPrevDouble = poseIsDouble
    var rJustTurned = false

    for (i in (poseIdx + 1)..placed.lastIndex) {
        val p = placed[i]
        val isNewest = i == placed.lastIndex
        val shouldTurn = (rDir > 0 && rCursorX >= MAX_HALF_X) || (rDir < 0 && rCursorX <= -MAX_HALF_X)

        if (shouldTurn) {
            val cx = if (rDir > 0) rCursorX - 0.5f else rCursorX + 0.5f
            val topY = rRowY + (if (rPrevDouble) 1.0f else 0.5f) + GAP
            result += LayoutTile(
                left = cx - 0.5f,
                top = topY,
                width = 1.0f,
                height = 2.0f,
                firstVal = p.leftValue,
                secondVal = p.rightValue,
                isHorizontal = false,
                isNewest = isNewest,
                wasSlammed = p.wasSlammed,
            )
            rRowY = topY + 2.0f + GAP + 0.5f
            rDir = -rDir
            rCursorX = if (rDir < 0) cx + 0.5f else cx - 0.5f
            rPrevDouble = false
            rJustTurned = true
        } else if (p.tile.isDouble && !rJustTurned) {
            val leftX = if (rDir > 0) rCursorX + GAP else rCursorX - GAP - 1.0f
            result += LayoutTile(
                left = leftX,
                top = rRowY - 1.0f,
                width = 1.0f,
                height = 2.0f,
                firstVal = p.leftValue,
                secondVal = p.rightValue,
                isHorizontal = false,
                isNewest = isNewest,
                wasSlammed = p.wasSlammed,
            )
            rCursorX = if (rDir > 0) leftX + 1.0f else leftX
            rPrevDouble = true
            rJustTurned = false
        } else {
            val leftX = if (rDir > 0) rCursorX + GAP else rCursorX - GAP - 2.0f
            val firstVal = if (rDir > 0) p.leftValue else p.rightValue
            val secondVal = if (rDir > 0) p.rightValue else p.leftValue
            result += LayoutTile(
                left = leftX,
                top = rRowY - 0.5f,
                width = 2.0f,
                height = 1.0f,
                firstVal = firstVal,
                secondVal = secondVal,
                isHorizontal = true,
                isNewest = isNewest,
                wasSlammed = p.wasSlammed,
            )
            rCursorX = if (rDir > 0) leftX + 2.0f else leftX
            rPrevDouble = false
            rJustTurned = false
        }
    }

    val rightDropCenter = if ((rDir > 0 && rCursorX >= MAX_HALF_X) || (rDir < 0 && rCursorX <= -MAX_HALF_X)) {
        val cx = if (rDir > 0) rCursorX - 0.5f else rCursorX + 0.5f
        Offset(cx, rRowY + (if (rPrevDouble) 1.0f else 0.5f) + 0.9f)
    } else {
        Offset(rCursorX + rDir * 0.9f, rRowY)
    }

    // 3. Grow LEFT arm (poseIdx - 1 downTo 0) leftward & upward
    var lDir = -1
    var lRowY = 0f
    var lCursorX = -poseHalfW
    var lPrevDouble = poseIsDouble
    var lJustTurned = false

    for (i in (poseIdx - 1) downTo 0) {
        val p = placed[i]
        val isNewest = i == 0
        val shouldTurn = (lDir < 0 && lCursorX <= -MAX_HALF_X) || (lDir > 0 && lCursorX >= MAX_HALF_X)

        if (shouldTurn) {
            val cx = if (lDir < 0) lCursorX + 0.5f else lCursorX - 0.5f
            val bottomY = lRowY - (if (lPrevDouble) 1.0f else 0.5f) - GAP
            val topY = bottomY - 2.0f
            result += LayoutTile(
                left = cx - 0.5f,
                top = topY,
                width = 1.0f,
                height = 2.0f,
                firstVal = p.leftValue,
                secondVal = p.rightValue,
                isHorizontal = false,
                isNewest = isNewest,
                wasSlammed = p.wasSlammed,
            )
            lRowY = topY - GAP - 0.5f
            lDir = -lDir
            lCursorX = if (lDir > 0) cx - 0.5f else cx + 0.5f
            lPrevDouble = false
            lJustTurned = true
        } else if (p.tile.isDouble && !lJustTurned) {
            val leftX = if (lDir < 0) lCursorX - GAP - 1.0f else lCursorX + GAP
            result += LayoutTile(
                left = leftX,
                top = lRowY - 1.0f,
                width = 1.0f,
                height = 2.0f,
                firstVal = p.leftValue,
                secondVal = p.rightValue,
                isHorizontal = false,
                isNewest = isNewest,
                wasSlammed = p.wasSlammed,
            )
            lCursorX = if (lDir < 0) leftX else leftX + 1.0f
            lPrevDouble = true
            lJustTurned = false
        } else {
            val leftX = if (lDir < 0) lCursorX - GAP - 2.0f else lCursorX + GAP
            val firstVal = if (lDir < 0) p.leftValue else p.rightValue
            val secondVal = if (lDir < 0) p.rightValue else p.leftValue
            result += LayoutTile(
                left = leftX,
                top = lRowY - 0.5f,
                width = 2.0f,
                height = 1.0f,
                firstVal = firstVal,
                secondVal = secondVal,
                isHorizontal = true,
                isNewest = isNewest,
                wasSlammed = p.wasSlammed,
            )
            lCursorX = if (lDir < 0) leftX else leftX + 2.0f
            lPrevDouble = false
            lJustTurned = false
        }
    }

    val leftDropCenter = if ((lDir < 0 && lCursorX <= -MAX_HALF_X) || (lDir > 0 && lCursorX >= MAX_HALF_X)) {
        val cx = if (lDir < 0) lCursorX + 0.5f else lCursorX - 0.5f
        Offset(cx, lRowY - (if (lPrevDouble) 1.0f else 0.5f) - 0.9f)
    } else {
        Offset(lCursorX + lDir * 0.9f, lRowY)
    }

    var minX = min(leftDropCenter.x - 0.8f, rightDropCenter.x - 0.8f)
    var maxX = maxOf(leftDropCenter.x + 0.8f, rightDropCenter.x + 0.8f)
    var minY = min(leftDropCenter.y - 0.8f, rightDropCenter.y - 0.8f)
    var maxY = maxOf(leftDropCenter.y + 0.8f, rightDropCenter.y + 0.8f)

    for (t in result) {
        minX = min(minX, t.left)
        maxX = maxOf(maxX, t.left + t.width)
        minY = min(minY, t.top)
        maxY = maxOf(maxY, t.top + t.height)
    }

    return ChainLayout(
        tiles = result,
        leftDropCenter = leftDropCenter,
        rightDropCenter = rightDropCenter,
        minX = minX,
        maxX = maxX,
        minY = minY,
        maxY = maxY,
    )
}

@Composable
fun SnakeDominoBoard(
    board: BoardChain,
    tableTheme: TableThemeStyle,
    useColorPips: Boolean,
    selectedTile: Tile?,
    canPlayLeft: Boolean,
    canPlayRight: Boolean,
    hintEnd: BoardEnd?,
    slamTriggerCount: Int,
    onSelectEnd: (BoardEnd) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Brief table-shake animation when a domino is slammed!
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(slamTriggerCount) {
        if (slamTriggerCount > 0) {
            shakeOffset.snapTo(14f)
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioHighBouncy,
                    stiffness = Spring.StiffnessHigh,
                ),
            )
        }
    }

    val pulse = rememberInfiniteTransition(label = "endPulse")
    val pulseScale = pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseScale",
    ).value

    val tableBrush = when (tableTheme) {
        TableThemeStyle.MAHOGANY_WOOD -> Brush.radialGradient(
            colors = listOf(MahoganyLight, MahoganyMid, MahoganyDark),
        )
        TableThemeStyle.CRIMSON_CASE -> Brush.radialGradient(
            colors = listOf(CrimsonCaseMid, CrimsonCaseDark, Color(0xFF470810)),
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = shakeOffset.value
                translationX = shakeOffset.value * 0.35f
            }
            .clip(RoundedCornerShape(20.dp))
            .background(tableBrush)
            .border(
                width = 2.dp,
                color = if (tableTheme == TableThemeStyle.CRIMSON_CASE) {
                    JamaicanGold.copy(alpha = 0.45f)
                } else {
                    Color(0xFF8C5332).copy(alpha = 0.55f)
                },
                shape = RoundedCornerShape(20.dp),
            ),
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        // Subtle wood-grain / felt surface lines
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stripeColor = if (tableTheme == TableThemeStyle.CRIMSON_CASE) {
                Color.White.copy(alpha = 0.025f)
            } else {
                Color.Black.copy(alpha = 0.08f)
            }
            val step = size.height / 14f
            for (i in 1..13) {
                val y = step * i
                drawLine(
                    color = stripeColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2f,
                )
            }
        }

        val layout = remember(board) { computeSnakeLayout(board) }

        if (layout == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Tap a tile to Pose",
                    color = WarmCreamText.copy(alpha = 0.65f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        } else {
            val padPx = with(density) { 20.dp.toPx() }
            val contentW = (layout.maxX - layout.minX).coerceAtLeast(4.2f)
            val contentH = (layout.maxY - layout.minY).coerceAtLeast(3.2f)

            val maxUnitPx = with(density) { 36.dp.toPx() }
            val unitPx = min(
                (widthPx - padPx * 2f) / contentW,
                (heightPx - padPx * 2f) / contentH,
            ).coerceIn(with(density) { 14.dp.toPx() }, maxUnitPx)

            val centerWorldX = (layout.minX + layout.maxX) * 0.5f
            val centerWorldY = (layout.minY + layout.maxY) * 0.5f
            val originX = widthPx * 0.5f - centerWorldX * unitPx
            val originY = heightPx * 0.5f - centerWorldY * unitPx

            Canvas(modifier = Modifier.fillMaxSize()) {
                for (t in layout.tiles) {
                    val pxLeft = originX + t.left * unitPx
                    val pxTop = originY + t.top * unitPx
                    val pxW = t.width * unitPx
                    val pxH = t.height * unitPx

                    drawIvoryDomino(
                        topLeft = Offset(pxLeft, pxTop),
                        tileSize = Size(pxW, pxH),
                        firstValue = t.firstVal,
                        secondValue = t.secondVal,
                        isHorizontal = t.isHorizontal,
                        isFaceDown = false,
                        useColorPips = useColorPips,
                        highlightColor = if (t.isNewest && t.wasSlammed) {
                            JamaicanGold.copy(alpha = 0.7f)
                        } else {
                            null
                        },
                        dimmed = false,
                    )
                }
            }

            // Interactive pulsing end drop targets when a playable tile is selected
            val targetSizeDp = 42.dp
            val targetHalfPx = with(density) { (targetSizeDp / 2).toPx() }

            if (selectedTile != null && canPlayLeft) {
                val lx = originX + layout.leftDropCenter.x * unitPx - targetHalfPx
                val ly = originY + layout.leftDropCenter.y * unitPx - targetHalfPx
                val isHint = hintEnd == BoardEnd.LEFT
                DropEndTarget(
                    endValue = board.leftEnd ?: 0,
                    label = "L",
                    isHint = isHint,
                    scale = pulseScale,
                    onClick = { onSelectEnd(BoardEnd.LEFT) },
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = lx.roundToInt().coerceIn(8, (widthPx - targetHalfPx * 2 - 8).roundToInt().coerceAtLeast(8)),
                                y = ly.roundToInt().coerceIn(8, (heightPx - targetHalfPx * 2 - 8).roundToInt().coerceAtLeast(8)),
                            )
                        }
                        .size(targetSizeDp),
                )
            }

            if (selectedTile != null && canPlayRight) {
                val rx = originX + layout.rightDropCenter.x * unitPx - targetHalfPx
                val ry = originY + layout.rightDropCenter.y * unitPx - targetHalfPx
                val isHint = hintEnd == BoardEnd.RIGHT
                DropEndTarget(
                    endValue = board.rightEnd ?: 0,
                    label = "R",
                    isHint = isHint,
                    scale = pulseScale,
                    onClick = { onSelectEnd(BoardEnd.RIGHT) },
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = rx.roundToInt().coerceIn(8, (widthPx - targetHalfPx * 2 - 8).roundToInt().coerceAtLeast(8)),
                                y = ry.roundToInt().coerceIn(8, (heightPx - targetHalfPx * 2 - 8).roundToInt().coerceAtLeast(8)),
                            )
                        }
                        .size(targetSizeDp),
                )
            }

            // Open ends readout pill in top-left corner of board for effortless glanceability
            if (board.leftEnd != null && board.rightEnd != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Ends: ${board.leftEnd} · ${board.rightEnd}",
                        color = WarmCreamText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun DropEndTarget(
    endValue: Int,
    label: String,
    isHint: Boolean,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (isHint) JamaicanGreenLight else JamaicanGold
    Box(
        modifier = modifier
            .scale(scale)
            .clip(CircleShape)
            .background(bg)
            .border(2.5.dp, Color.White, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$label:$endValue",
            color = Color(0xFF141414),
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}
