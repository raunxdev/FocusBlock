package com.focusblock.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MATRIX_DIGITS: List<Array<IntArray>> = listOf(
    // 0
    arrayOf(
        intArrayOf(0, 1, 1, 1, 0),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(0, 1, 1, 1, 0),
    ),
    // 1
    arrayOf(
        intArrayOf(0, 0, 1, 0, 0),
        intArrayOf(0, 1, 1, 0, 0),
        intArrayOf(0, 0, 1, 0, 0),
        intArrayOf(0, 0, 1, 0, 0),
        intArrayOf(0, 0, 1, 0, 0),
        intArrayOf(0, 0, 1, 0, 0),
        intArrayOf(0, 1, 1, 1, 0),
    ),
    // 2
    arrayOf(
        intArrayOf(0, 1, 1, 1, 0),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(0, 0, 0, 0, 1),
        intArrayOf(0, 0, 0, 1, 0),
        intArrayOf(0, 0, 1, 0, 0),
        intArrayOf(0, 1, 0, 0, 0),
        intArrayOf(1, 1, 1, 1, 1),
    ),
    // 3
    arrayOf(
        intArrayOf(0, 1, 1, 1, 0),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(0, 0, 0, 0, 1),
        intArrayOf(0, 0, 1, 1, 0),
        intArrayOf(0, 0, 0, 0, 1),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(0, 1, 1, 1, 0),
    ),
    // 4
    arrayOf(
        intArrayOf(0, 0, 0, 1, 0),
        intArrayOf(0, 0, 1, 1, 0),
        intArrayOf(0, 1, 0, 1, 0),
        intArrayOf(1, 0, 0, 1, 0),
        intArrayOf(1, 1, 1, 1, 1),
        intArrayOf(0, 0, 0, 1, 0),
        intArrayOf(0, 0, 0, 1, 0),
    ),
    // 5
    arrayOf(
        intArrayOf(1, 1, 1, 1, 1),
        intArrayOf(1, 0, 0, 0, 0),
        intArrayOf(1, 1, 1, 1, 0),
        intArrayOf(0, 0, 0, 0, 1),
        intArrayOf(0, 0, 0, 0, 1),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(0, 1, 1, 1, 0),
    ),
    // 6
    arrayOf(
        intArrayOf(0, 1, 1, 1, 0),
        intArrayOf(1, 0, 0, 0, 0),
        intArrayOf(1, 0, 0, 0, 0),
        intArrayOf(1, 1, 1, 1, 0),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(0, 1, 1, 1, 0),
    ),
    // 7
    arrayOf(
        intArrayOf(1, 1, 1, 1, 1),
        intArrayOf(0, 0, 0, 0, 1),
        intArrayOf(0, 0, 0, 1, 0),
        intArrayOf(0, 0, 1, 0, 0),
        intArrayOf(0, 1, 0, 0, 0),
        intArrayOf(0, 1, 0, 0, 0),
        intArrayOf(0, 1, 0, 0, 0),
    ),
    // 8
    arrayOf(
        intArrayOf(0, 1, 1, 1, 0),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(0, 1, 1, 1, 0),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(0, 1, 1, 1, 0),
    ),
    // 9
    arrayOf(
        intArrayOf(0, 1, 1, 1, 0),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(1, 0, 0, 0, 1),
        intArrayOf(0, 1, 1, 1, 1),
        intArrayOf(0, 0, 0, 0, 1),
        intArrayOf(0, 0, 0, 0, 1),
        intArrayOf(0, 1, 1, 1, 0),
    ),
)

private val MATRIX_COLON_ON: Array<IntArray> = arrayOf(
    intArrayOf(0, 0, 0),
    intArrayOf(0, 0, 0),
    intArrayOf(0, 1, 0),
    intArrayOf(0, 0, 0),
    intArrayOf(0, 1, 0),
    intArrayOf(0, 0, 0),
    intArrayOf(0, 0, 0),
)

private val MATRIX_COLON_OFF: Array<IntArray> = Array(7) { IntArray(3) }

@Composable
fun DotMatrixCountdown(
    remainingMs: Long,
    modifier: Modifier = Modifier,
    dotSize: Dp = 4.5.dp,
    dotGap: Dp = 1.6.dp,
    charGap: Dp = 6.dp,
    onColor: Color = MaterialTheme.colorScheme.primary,
    offColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f),
) {
    val totalSec = (remainingMs.coerceAtLeast(0L) / 1000L)
    val totalHours = totalSec / 3600L
    val colonVisible = (totalSec % 2L) == 0L

    val (first, second, third, unitCaption) = if (totalHours >= 100L) {
        val days = (totalHours / 24L).toInt().coerceAtMost(99)
        val hours = (totalHours % 24L).toInt()
        val mins = ((totalSec % 3600L) / 60L).toInt()
        Quadruple(days, hours, mins, "DAYS  ·  HRS  ·  MIN")
    } else {
        val hours = totalHours.toInt()
        val mins = ((totalSec % 3600L) / 60L).toInt()
        val secs = (totalSec % 60L).toInt()
        Quadruple(hours, mins, secs, "HRS  ·  MIN  ·  SEC")
    }

    val colon = if (colonVisible) MATRIX_COLON_ON else MATRIX_COLON_OFF
    val matrices = listOf(
        MATRIX_DIGITS[(first / 10).coerceIn(0, 9)],
        MATRIX_DIGITS[(first % 10).coerceIn(0, 9)],
        colon,
        MATRIX_DIGITS[(second / 10).coerceIn(0, 9)],
        MATRIX_DIGITS[(second % 10).coerceIn(0, 9)],
        colon,
        MATRIX_DIGITS[(third / 10).coerceIn(0, 9)],
        MATRIX_DIGITS[(third % 10).coerceIn(0, 9)],
    )

    val totalCols = matrices.sumOf { it[0].size }
    val totalWidth = dotSize * totalCols + dotGap * (totalCols - matrices.size) + charGap * (matrices.size - 1)
    val totalHeight = dotSize * 7 + dotGap * 6

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(modifier = Modifier.size(width = totalWidth, height = totalHeight)) {
            val cellPx = dotSize.toPx()
            val gapPx = dotGap.toPx()
            val charGapPx = charGap.toPx()
            val radius = (cellPx / 2f) * 0.90f
            val glowRadius = radius * 2.1f

            var xOffset = 0f
            matrices.forEach { grid ->
                val cols = grid[0].size
                for (r in 0 until 7) {
                    for (c in 0 until cols) {
                        val cx = xOffset + c * (cellPx + gapPx) + cellPx / 2f
                        val cy = r * (cellPx + gapPx) + cellPx / 2f
                        val on = grid[r][c] > 0
                        if (on) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        onColor.copy(alpha = 0.35f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(cx, cy),
                                    radius = glowRadius,
                                ),
                                radius = glowRadius,
                                center = Offset(cx, cy),
                            )
                            drawCircle(
                                color = onColor,
                                radius = radius * 1.06f,
                                center = Offset(cx, cy),
                            )
                        } else {
                            drawCircle(
                                color = offColor,
                                radius = radius,
                                center = Offset(cx, cy),
                            )
                        }
                    }
                }
                xOffset += cols * (cellPx + gapPx) - gapPx + charGapPx
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = unitCaption,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.6.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        )
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)
