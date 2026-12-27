package com.focusblock.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.focusblock.data.BlockState
import com.focusblock.data.StatsRange
import com.focusblock.ui.theme.LocalIsDarkTheme
import com.focusblock.ui.theme.LocalIsDarkTheme
import com.focusblock.ui.theme.greenGradientBrush
import com.focusblock.ui.theme.Palette
import com.focusblock.ui.theme.greenGradientBrush
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class DualBar(
    val label: String,
    val adsAndTrackers: Int,
    val attempts: Int,
    val highlight: Boolean,
)

@Composable
fun StatisticsScreen(
    state: BlockState,
    labels: Map<String, String>,
    range: StatsRange,
    onRangeChange: (StatsRange) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val mostBlocked = remember(state.blockCounts, state.adBlockCounts) {
        (state.blockCounts.keys + state.adBlockCounts.keys)
            .map { pkg ->
                val attempts = state.blockCounts[pkg] ?: 0
                val ads = state.adBlockCounts[pkg] ?: 0
                Triple(pkg, attempts, ads)
            }
            .filter { it.second > 0 || it.third > 0 }
            .sortedByDescending { it.second + it.third }
            .take(5)
    }

    val bars = remember(state.dailyStats, state.hourlyStats, state.recentHistory, range) {
        buildDualBars(state, range)
    }
    val totalAdsInRange = bars.sumOf { it.adsAndTrackers }
    val totalAttemptsInRange = bars.sumOf { it.attempts }
    val displayAttempts = totalAttemptsInRange
    val displayAds = totalAdsInRange

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { ScreenTitle(title = "Statistics") }

        item {
            RangeSelector(selected = range, onSelect = onRangeChange)
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 9.dp, end = 9.dp, top = 6.dp),
            ) {
                Text(
                    text = when (range) {
                        StatsRange.DAILY -> "Today's Activity"
                        StatsRange.WEEKLY -> "This Week"
                        StatsRange.MONTHLY -> "Monthly Activity"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                val totalBlocked = totalAdsInRange + totalAttemptsInRange
                val totalPop = rememberBadgePopScale(totalBlocked)
                Text(
                    text = "$totalBlocked blocked",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onBackground,
                    modifier = Modifier.graphicsLayer {
                        scaleX = totalPop
                        scaleY = totalPop
                    },
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot(color = scheme.primary, text = "Ads & trackers ($totalAdsInRange)")
                    LegendDot(color = Color(0xFF2563EB), text = "Attempts ($totalAttemptsInRange)")
                }
                Spacer(Modifier.height(14.dp))
                DualUsageChart(bars = bars)
            }
        }

        item {
            val totalRange = totalAdsInRange + totalAttemptsInRange
            val avgLabel = if (bars.isNotEmpty()) {
                val avg = totalRange.toFloat() / bars.size
                if (avg >= 10f) "${avg.toInt()}" else String.format("%.1f", avg)
            } else "0"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KpiMiniCard("TOTAL", totalRange.toString(), scheme.onSurface, Modifier.weight(1f))
                KpiMiniCard("ADS", totalAdsInRange.toString(), scheme.primary, Modifier.weight(1f))
                KpiMiniCard("ATTEMPTS", totalAttemptsInRange.toString(), Palette.Blue, Modifier.weight(1f))
                KpiMiniCard("AVG", avgLabel, scheme.onSurfaceVariant, Modifier.weight(1f))
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(
                    icon = ModernIcons.BlockedAttempts,
                    label = "Blocked attempts",
                    value = displayAttempts.toString(),
                    iconTint = Palette.Blue,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    icon = ModernIcons.Shield,
                    label = "Ads & trackers",
                    value = displayAds.toString(),
                    iconTint = scheme.primary,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item { SectionLabel("Blocked") }

        if (mostBlocked.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 9.dp)) {
                    EmptyHint("Nothing blocked yet. Attempts show up here once protection catches something.")
                }
            }
        }

        items(mostBlocked) { (pkg, attempts, ads) ->
            val subtitle = when {
                attempts > 0 && ads > 0 -> "$attempts blocked · $ads ads & trackers"
                ads > 0 -> "Ads & trackers blocked"
                else -> "Blocked app"
            }
            AppCardRow(
                packageName = pkg,
                title = labels[pkg] ?: pkg,
                subtitle = subtitle,
            ) {
                Text(
                    text = (attempts + ads).toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RangeSelector(selected: StatsRange, onSelect: (StatsRange) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val options = StatsRange.entries
    val selectedIdx = options.indexOf(selected).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(50),
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.45f),
            )
            .clip(RoundedCornerShape(50))
            .background(scheme.surface)
            .padding(4.dp),
    ) {
        val tabWidth = maxWidth / options.size
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * selectedIdx,
            animationSpec = spring(stiffness = 480f, dampingRatio = 0.78f),
            label = "tabSlide",
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .height(38.dp)
                .shadow(
                    elevation = 4.dp,
                    shape = RoundedCornerShape(50),
                    clip = false,
                    ambientColor = scheme.primary.copy(alpha = 0.35f),
                    spotColor = scheme.primary.copy(alpha = 0.35f),
                )
                .clip(RoundedCornerShape(50))
                .background(greenGradientBrush(darkTheme = LocalIsDarkTheme.current)),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { option ->
                val active = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(option) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) scheme.onPrimary else scheme.onSurfaceVariant,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun DualUsageChart(bars: List<DualBar>) {
    val scheme = MaterialTheme.colorScheme
    if (bars.isEmpty()) return

    var isTouching by remember(bars) { mutableStateOf(false) }
    var lastIndex by remember(bars) { mutableIntStateOf((bars.size - 1).coerceAtLeast(0)) }
    val safeIndex = lastIndex.coerceIn(0, bars.lastIndex)
    val selectedBar = bars[safeIndex]

    val chartReveal = remember(bars) { Animatable(0f) }
    LaunchedEffect(bars) {
        chartReveal.snapTo(0f)
        chartReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        )
    }

    val touchAlpha by animateFloatAsState(
        targetValue = if (isTouching) 1f else 0f,
        animationSpec = tween(durationMillis = if (isTouching) 160 else 220),
        label = "touchAlpha",
    )
    val touchSlideY by animateDpAsState(
        targetValue = if (isTouching) 0.dp else 8.dp,
        animationSpec = tween(durationMillis = if (isTouching) 180 else 220),
        label = "touchSlideY",
    )

    val attemptsColor = Color(0xFF2563EB)
    val adsColor = scheme.primary
    val maxVal = bars.maxOfOrNull { maxOf(it.adsAndTrackers, it.attempts) }?.coerceAtLeast(1) ?: 1

    val density = LocalDensity.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Dedicated Y-axis gutter (Fishy RatingChart style — never overlaps the curve)
            Column(
                modifier = Modifier
                    .width(28.dp)
                    .height(210.dp)
                    .padding(top = 14.dp, bottom = 10.dp, end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                val yMid = (maxVal / 2f).roundToInt()
                Text(
                    text = "$maxVal",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                )
                Text(
                    text = "$yMid",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                )
                Text(
                    text = "0",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                )
            }
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(210.dp)
                .pointerInput(bars) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        isTouching = true
                        fun updateIndex(x: Float) {
                            if (bars.size > 1) {
                                val pad = 12.dp.toPx()
                                val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                                val frac = ((x - pad) / usable).coerceIn(0f, 1f)
                                lastIndex = (frac * (bars.size - 1)).roundToInt()
                            }
                        }
                        updateIndex(down.position.x)
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.firstOrNull { it.pressed }
                            if (active != null) {
                                updateIndex(active.position.x)
                            } else {
                                break
                            }
                        }
                        isTouching = false
                    }
                },
        ) {
            val widthPx = with(density) { maxWidth.toPx() }
            val padPx = with(density) { 12.dp.toPx() }
            val usableW = (widthPx - padPx * 2f).coerceAtLeast(1f)
            val targetX = if (bars.size > 1) {
                padPx + (safeIndex.toFloat() / (bars.size - 1)) * usableW
            } else {
                widthPx / 2f
            }
            val selectedX by animateFloatAsState(
                targetValue = targetX,
                animationSpec = spring(stiffness = 700f, dampingRatio = 0.85f),
                label = "selectedX",
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val topPad = 18.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val baseY = topPad + chartH

                // Subtle horizontal gridlines
                val gridColor = scheme.onSurface.copy(alpha = 0.08f)
                for (i in 0..3) {
                    val y = topPad + (chartH / 3f) * i
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 0.7.dp.toPx(),
                    )
                }

                fun pointsFor(values: List<Int>): List<Offset> {
                    return values.mapIndexed { idx, v ->
                        val x = if (values.size > 1) {
                            padPx + (idx.toFloat() / (values.size - 1)) * usableW
                        } else {
                            size.width / 2f
                        }
                        val norm = (v.toFloat() / maxVal).coerceIn(0f, 1f)
                        val y = baseY - norm * chartH
                        Offset(x, y)
                    }
                }

                fun drawSplineSeries(pts: List<Offset>, color: Color) {
                    if (pts.size < 2) return
                    val linePath = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 0 until pts.lastIndex) {
                            val p0 = pts[i]
                            val p1 = pts[i + 1]
                            val cx = (p0.x + p1.x) / 2f
                            cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(pts.last().x, baseY)
                        lineTo(pts.first().x, baseY)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(color.copy(alpha = 0.36f), color.copy(alpha = 0.02f)),
                            startY = topPad,
                            endY = baseY,
                        ),
                    )
                    drawPath(
                        path = linePath,
                        color = color,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                val adsPts = pointsFor(bars.map { it.adsAndTrackers })
                val attemptsPts = pointsFor(bars.map { it.attempts })

                clipRect(right = size.width * chartReveal.value) {
                    drawSplineSeries(attemptsPts, attemptsColor)
                    drawSplineSeries(adsPts, adsColor)
                }

                // X-axis baseline & tick marks
                drawLine(
                    color = scheme.onSurface.copy(alpha = 0.14f),
                    start = Offset(0f, baseY),
                    end = Offset(size.width, baseY),
                    strokeWidth = 0.8.dp.toPx(),
                )
                adsPts.forEach { pt ->
                    drawLine(
                        color = scheme.onSurface.copy(alpha = 0.25f),
                        start = Offset(pt.x, baseY),
                        end = Offset(pt.x, baseY + 4.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                // Touch cursor line & ring dots (fade in on touch, fade out on release)
                if (touchAlpha > 0.01f) {
                    drawLine(
                        color = scheme.onSurface.copy(alpha = 0.22f * touchAlpha),
                        start = Offset(selectedX, topPad),
                        end = Offset(selectedX, baseY),
                        strokeWidth = 1.dp.toPx(),
                    )
                    listOf(
                        attemptsPts[safeIndex] to attemptsColor,
                        adsPts[safeIndex] to adsColor,
                    ).forEach { (pt, color) ->
                        drawCircle(
                            color = color.copy(alpha = touchAlpha),
                            radius = 5.5.dp.toPx(),
                            center = pt,
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = touchAlpha),
                            radius = 3.2.dp.toPx(),
                            center = pt,
                        )
                    }
                }
            }

            // Floating white tooltip card: fades up on touch, fades out on release
            if (touchAlpha > 0.01f) {
                val tooltipW = 148.dp
                val tooltipWPx = with(density) { tooltipW.toPx() }
                val gapPx = with(density) { 16.dp.toPx() }
                val targetTooltipX = if (selectedX > widthPx * 0.5f) {
                    selectedX - tooltipWPx - gapPx
                } else {
                    selectedX + gapPx
                }
                val clampedX = targetTooltipX.coerceIn(4f, (widthPx - tooltipWPx - 4f).coerceAtLeast(4f))

                Column(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                clampedX.roundToInt(),
                                with(density) { (8.dp + touchSlideY).roundToPx() },
                            )
                        }
                        .graphicsLayer { alpha = touchAlpha }
                        .width(tooltipW)
                        .shadow(8.dp, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = selectedBar.label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111411),
                    )
                    TooltipRow(color = attemptsColor, label = "Attempts", value = selectedBar.attempts)
                    TooltipRow(color = adsColor, label = "Ads", value = selectedBar.adsAndTrackers)
                }
            }
        }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp, end = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            bars.forEachIndexed { idx, bar ->
                val active = isTouching && idx == safeIndex
                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) scheme.onBackground else scheme.onSurfaceVariant,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun TooltipRow(color: Color, label: String, value: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                color = Color(0xFF4A4E4A),
            )
        }
        Text(
            text = value.toString(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF111411),
        )
    }
}

private fun buildDualBars(state: BlockState, range: StatsRange): List<DualBar> {
    val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val statsMap = state.dailyStats.toMutableMap()
    // Backfill any day missing from dailyStats using timestamped recentHistory entries.
    val historyByDay = mutableMapOf<String, Int>()
    state.recentHistory.forEach { raw ->
        val ts = raw.substringBefore('|').toLongOrNull() ?: return@forEach
        val key = keyFormat.format(Date(ts))
        historyByDay[key] = (historyByDay[key] ?: 0) + 1
    }
    historyByDay.forEach { (key, count) ->
        val cur = statsMap[key]
        if (cur == null) {
            statsMap[key] = count to 0
        } else if (cur.first == 0 && count > 0) {
            statsMap[key] = count to cur.second
        }
    }

    return when (range) {
        StatsRange.DAILY -> {
            val todayKey = keyFormat.format(Date())
            val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val slotCount = 6 // last 18 hours in 3-hour buckets
            val slotAttempts = IntArray(slotCount)
            val slotAds = IntArray(slotCount)
            val slotHours = (0 until slotCount).map { slot ->
                ((currentHour - (slotCount - 1 - slot) * 3) + 24) % 24
            }

            fun slotForTodayHour(hour: Int): Int? {
                val hoursAgo = currentHour - hour
                if (hoursAgo < 0 || hoursAgo >= 18) return null
                return (slotCount - 1 - (hoursAgo / 3)).coerceIn(0, slotCount - 1)
            }

            state.hourlyStats.forEach { (hour, counts) ->
                slotForTodayHour(hour)?.let { slot ->
                    slotAttempts[slot] += counts.first
                    slotAds[slot] += counts.second
                }
            }

            // Backfill today's timestamped attempts from recentHistory if hourlyStats doesn't have them yet
            if (slotAttempts.sum() == 0) {
                state.recentHistory.forEach { raw ->
                    val ts = raw.substringBefore('|').toLongOrNull() ?: return@forEach
                    if (keyFormat.format(Date(ts)) == todayKey) {
                        val h = Calendar.getInstance().apply { timeInMillis = ts }.get(Calendar.HOUR_OF_DAY)
                        slotForTodayHour(h)?.let { slot -> slotAttempts[slot] += 1 }
                    }
                }
            }

            // Reconcile any remaining today's dailyStats ads/attempts into the current slot
            val (todayAttempts, todayAds) = statsMap[todayKey] ?: (0 to 0)
            val missingA = (todayAttempts - slotAttempts.sum()).coerceAtLeast(0)
            val missingAd = (todayAds - slotAds.sum()).coerceAtLeast(0)
            slotAttempts[slotCount - 1] += missingA
            slotAds[slotCount - 1] += missingAd

            slotHours.mapIndexed { idx, hour ->
                DualBar(
                    label = String.format(Locale.US, "%02d:00", hour),
                    adsAndTrackers = slotAds[idx],
                    attempts = slotAttempts[idx],
                    highlight = idx == slotCount - 1,
                )
            }
        }

        StatsRange.WEEKLY -> {
            val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
            (6 downTo 0).map { offset ->
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
                val key = keyFormat.format(cal.time)
                val (attempts, ads) = statsMap[key] ?: (0 to 0)
                DualBar(
                    label = dayFormat.format(cal.time),
                    adsAndTrackers = ads,
                    attempts = attempts,
                    highlight = offset == 0,
                )
            }
        }

        StatsRange.MONTHLY -> {
            val monthFormat = SimpleDateFormat("MMM", Locale.getDefault())
            val monthPrefixFormat = SimpleDateFormat("yyyy-MM", Locale.US)
            (5 downTo 0).map { offset ->
                val cal = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, -offset)
                }
                val prefix = monthPrefixFormat.format(cal.time)
                var sumAttempts = 0
                var sumAds = 0
                statsMap.forEach { (k, v) ->
                    if (k.startsWith(prefix)) {
                        sumAttempts += v.first
                        sumAds += v.second
                    }
                }
                DualBar(
                    label = monthFormat.format(cal.time),
                    adsAndTrackers = sumAds,
                    attempts = sumAttempts,
                    highlight = offset == 0,
                )
            }
        }
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val pop = rememberBadgePopScale(value)
    Column(
        modifier = modifier
            .shadow(6.dp, shape, false, Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.55f))
            .clip(shape)
            .background(scheme.surface)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurfaceVariant,
            letterSpacing = 0.6.sp,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            maxLines = 1,
            modifier = Modifier.graphicsLayer {
                scaleX = pop
                scaleY = pop
            },
        )
    }
}
