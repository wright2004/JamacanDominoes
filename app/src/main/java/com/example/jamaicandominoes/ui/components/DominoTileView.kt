package com.example.jamaicandominoes.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.jamaicandominoes.theme.DividerBlack
import com.example.jamaicandominoes.theme.IvoryBottom
import com.example.jamaicandominoes.theme.IvoryCenter
import com.example.jamaicandominoes.theme.IvoryTop
import com.example.jamaicandominoes.theme.IvoryWall
import com.example.jamaicandominoes.theme.IvoryWallShadow
import com.example.jamaicandominoes.theme.JamaicanGold
import com.example.jamaicandominoes.theme.JamaicanGreenLight
import com.example.jamaicandominoes.theme.pipColorForValue

enum class DominoOrientation {
    VERTICAL,
    HORIZONTAL,
}

/**
 * Custom Canvas domino renderer modeled after classic thick, glossy warm-ivory
 * Jamaican tournament dominoes:
 * - Chunky 3D rounded ivory block with visible lower side-wall extrusion
 * - Clean recessed solid jet-black center bar (inset from rim, NO brass spinner pin)
 * - Bold deeply recessed circular black pips with inner catchlight depth
 */
@Composable
fun DominoTileView(
    firstValue: Int,
    secondValue: Int,
    modifier: Modifier = Modifier,
    orientation: DominoOrientation = DominoOrientation.VERTICAL,
    shortSide: Dp = 44.dp,
    isFaceDown: Boolean = false,
    useColorPips: Boolean = false,
    isPlayable: Boolean = true,
    isSelected: Boolean = false,
    isHintHighlighted: Boolean = false,
    isDimmed: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val width = if (orientation == DominoOrientation.VERTICAL) shortSide else shortSide * 2f
    val height = if (orientation == DominoOrientation.VERTICAL) shortSide * 2f else shortSide

    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base },
    ) {
        drawIvoryDomino(
            topLeft = Offset.Zero,
            tileSize = size,
            firstValue = firstValue,
            secondValue = secondValue,
            isHorizontal = orientation == DominoOrientation.HORIZONTAL,
            isFaceDown = isFaceDown,
            useColorPips = useColorPips,
            highlightColor = when {
                isSelected -> JamaicanGold
                isHintHighlighted -> JamaicanGreenLight
                else -> null
            },
            dimmed = isDimmed || !isPlayable,
        )
    }
}

/**
 * Reusable DrawScope primitive so both standalone tiles (hand dock, modals)
 * and the zoomed/panned SnakeDominoBoard share identical high-craft rendering.
 */
fun DrawScope.drawIvoryDomino(
    topLeft: Offset,
    tileSize: Size,
    firstValue: Int,
    secondValue: Int,
    isHorizontal: Boolean,
    isFaceDown: Boolean = false,
    useColorPips: Boolean = false,
    highlightColor: Color? = null,
    dimmed: Boolean = false,
) {
    val shortSide = minOf(tileSize.width, tileSize.height)
    val corner = shortSide * 0.19f
    val wallDepth = (shortSide * 0.11f).coerceAtLeast(2f)
    val shadowOffsetY = wallDepth * 1.15f
    val shadowOffsetX = wallDepth * 0.35f

    val faceHeight = (tileSize.height - wallDepth).coerceAtLeast(4f)
    val faceSize = Size(tileSize.width, faceHeight)

    // 1. Ambient drop shadow on the table
    drawRoundRect(
        color = Color.Black.copy(alpha = if (dimmed) 0.22f else 0.36f),
        topLeft = Offset(topLeft.x + shadowOffsetX, topLeft.y + shadowOffsetY),
        size = Size(tileSize.width, faceHeight + wallDepth * 0.5f),
        cornerRadius = CornerRadius(corner, corner),
    )

    // 2. Optional selection / coach hint glow halo
    if (highlightColor != null) {
        val pad = (shortSide * 0.09f).coerceAtLeast(2.5f)
        drawRoundRect(
            color = highlightColor.copy(alpha = 0.34f),
            topLeft = Offset(topLeft.x - pad, topLeft.y - pad),
            size = Size(tileSize.width + pad * 2f, tileSize.height + pad * 2f),
            cornerRadius = CornerRadius(corner + pad, corner + pad),
        )
    }

    // 3. Thick 3D lower ivory wall (chunky tournament depth from photo)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(IvoryWall, IvoryWallShadow),
            startY = topLeft.y + faceHeight * 0.55f,
            endY = topLeft.y + tileSize.height,
        ),
        topLeft = Offset(topLeft.x, topLeft.y + wallDepth),
        size = faceSize,
        cornerRadius = CornerRadius(corner, corner),
    )

    // 4. Main glossy warm-ivory top face
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(IvoryTop, IvoryCenter, IvoryBottom),
            startY = topLeft.y,
            endY = topLeft.y + faceHeight,
        ),
        topLeft = topLeft,
        size = faceSize,
        cornerRadius = CornerRadius(corner, corner),
    )

    // 5. Soft glossy top-bevel highlight rim
    val bevelInset = (shortSide * 0.03f).coerceAtLeast(1f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.72f),
                Color.White.copy(alpha = 0.12f),
                Color(0xFF9E8D6E).copy(alpha = 0.28f),
            ),
            startY = topLeft.y,
            endY = topLeft.y + faceHeight,
        ),
        topLeft = Offset(topLeft.x + bevelInset, topLeft.y + bevelInset),
        size = Size(faceSize.width - bevelInset * 2f, faceSize.height - bevelInset * 2f),
        cornerRadius = CornerRadius((corner - bevelInset).coerceAtLeast(2f)),
        style = Stroke(width = (shortSide * 0.035f).coerceAtLeast(1f)),
    )

    if (!isFaceDown) {
        // 6. Clean recessed solid jet-black center divider bar (inset from rim, NO spinner pin)
        val dividerThickness = (shortSide * 0.068f).coerceAtLeast(1.6f)
        val rimMargin = shortSide * 0.105f

        if (isHorizontal) {
            val midX = topLeft.x + faceSize.width * 0.5f
            val yStart = topLeft.y + rimMargin
            val yEnd = topLeft.y + faceSize.height - rimMargin
            // Subtle white lower/right catchlight beside recessed groove
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(midX + dividerThickness * 0.55f, yStart),
                end = Offset(midX + dividerThickness * 0.55f, yEnd),
                strokeWidth = (dividerThickness * 0.35f).coerceAtLeast(0.8f),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = DividerBlack,
                start = Offset(midX, yStart),
                end = Offset(midX, yEnd),
                strokeWidth = dividerThickness,
                cap = StrokeCap.Butt,
            )

            // Draw left & right pip halves
            val halfWidth = faceSize.width * 0.5f
            drawPipHalf(
                origin = topLeft,
                halfSize = Size(halfWidth, faceSize.height),
                value = firstValue,
                isHorizontal = true,
                useColorPips = useColorPips,
            )
            drawPipHalf(
                origin = Offset(topLeft.x + halfWidth, topLeft.y),
                halfSize = Size(halfWidth, faceSize.height),
                value = secondValue,
                isHorizontal = true,
                useColorPips = useColorPips,
            )
        } else {
            val midY = topLeft.y + faceSize.height * 0.5f
            val xStart = topLeft.x + rimMargin
            val xEnd = topLeft.x + faceSize.width - rimMargin
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(xStart, midY + dividerThickness * 0.55f),
                end = Offset(xEnd, midY + dividerThickness * 0.55f),
                strokeWidth = (dividerThickness * 0.35f).coerceAtLeast(0.8f),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = DividerBlack,
                start = Offset(xStart, midY),
                end = Offset(xEnd, midY),
                strokeWidth = dividerThickness,
                cap = StrokeCap.Butt,
            )

            val halfHeight = faceSize.height * 0.5f
            drawPipHalf(
                origin = topLeft,
                halfSize = Size(faceSize.width, halfHeight),
                value = firstValue,
                isHorizontal = false,
                useColorPips = useColorPips,
            )
            drawPipHalf(
                origin = Offset(topLeft.x, topLeft.y + halfHeight),
                halfSize = Size(faceSize.width, halfHeight),
                value = secondValue,
                isHorizontal = false,
                useColorPips = useColorPips,
            )
        }
    }

    // 7. Highlight border stroke if selected / hint
    if (highlightColor != null) {
        drawRoundRect(
            color = highlightColor,
            topLeft = topLeft,
            size = faceSize,
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = (shortSide * 0.075f).coerceAtLeast(2.2f)),
        )
    }

    // 8. Soft dimming veil for unplayable tiles in hand
    if (dimmed) {
        drawRoundRect(
            color = Color(0xFF2B140C).copy(alpha = 0.38f),
            topLeft = topLeft,
            size = tileSize,
            cornerRadius = CornerRadius(corner, corner),
        )
    }
}

private fun DrawScope.drawPipHalf(
    origin: Offset,
    halfSize: Size,
    value: Int,
    isHorizontal: Boolean,
    useColorPips: Boolean,
) {
    if (value == 0) return

    val minDim = minOf(halfSize.width, halfSize.height)
    val pipRadius = minDim * 0.112f
    val pipColor = pipColorForValue(value, useColorPips)

    // Normalized coordinates in [0..1] inside the half-square
    val near = 0.24f
    val mid = 0.50f
    val far = 0.76f

    val coords: List<Pair<Float, Float>> = when (value) {
        1 -> listOf(mid to mid)
        2 -> listOf(near to near, far to far)
        3 -> listOf(near to near, mid to mid, far to far)
        4 -> listOf(near to near, far to near, near to far, far to far)
        5 -> listOf(near to near, far to near, mid to mid, near to far, far to far)
        6 -> if (isHorizontal) {
            // Classic two crisp rows of 3 along the horizontal tile axis (matching user's photo!)
            listOf(
                near to near, mid to near, far to near,
                near to far, mid to far, far to far,
            )
        } else {
            // Classic two crisp columns of 3 along the vertical tile axis
            listOf(
                near to near, near to mid, near to far,
                far to near, far to mid, far to far,
            )
        }
        else -> emptyList()
    }

    for ((nx, ny) in coords) {
        val cx = origin.x + halfSize.width * nx
        val cy = origin.y + halfSize.height * ny
        // Subtle lower-right bright rim to make the pip look recessed/drilled into glossy ivory
        drawCircle(
            color = Color.White.copy(alpha = 0.50f),
            radius = pipRadius * 1.04f,
            center = Offset(cx + pipRadius * 0.14f, cy + pipRadius * 0.18f),
        )
        // Main deep recessed black pip
        drawCircle(
            color = pipColor,
            radius = pipRadius,
            center = Offset(cx, cy),
        )
        // Tiny glossy inner dimple glint matching the photo's carved black acrylic dots
        drawCircle(
            color = Color.White.copy(alpha = 0.16f),
            radius = pipRadius * 0.34f,
            center = Offset(cx + pipRadius * 0.24f, cy + pipRadius * 0.24f),
        )
    }
}
