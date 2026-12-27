package com.focusblock.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DataSaverOff
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusblock.R
import com.focusblock.data.BlockState
import com.focusblock.ui.theme.LocalIsDarkTheme
import com.focusblock.ui.theme.greenGradientBrush
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
    state: BlockState,
    accessibilityOn: Boolean,
    onEnableProtection: () -> Unit,
    onToggleDns: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val active = accessibilityOn && state.appBlockEnabled

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 9.dp, end = 9.dp, top = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                var currentHour by remember {
                    mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
                }
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(60_000L)
                        currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    }
                }
                Text(
                    text = greetingLine(currentHour),
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onBackground,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = androidx.compose.ui.res.stringResource(R.string.home_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenNotifications,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ModernIcons.Bell,
                    contentDescription = "Notifications",
                    tint = scheme.onBackground,
                    modifier = Modifier.size(26.dp),
                )
                if (state.recentHistory.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 7.dp, end = 7.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(scheme.primary),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .padding(horizontal = 5.dp)
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 196.dp),
        ) {
            val glow by animateFloatAsState(
                targetValue = if (active) 1f else 0.25f,
                animationSpec = tween(durationMillis = 700),
                label = "mountainGlow",
            )
            // Independent mountain background + foreground layer.
            Box(modifier = Modifier.fillMaxSize()) {
                MountainBackground(
                    glowIntensity = glow,
                    topFraction = 0.62f,
                )
                MountainForeground(
                    glowIntensity = glow,
                    topFraction = 0.62f,
                )
            }
            // Independent protection ring positioned toward the subtitle.
            ProtectionRing(
                active = active,
                onClick = onEnableProtection,
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = (-54).dp),
            )
        }

        val todayKey = remember {
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        }
        val (todayAttempts, todayAds) = state.dailyStats[todayKey] ?: (0 to 0)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(
                icon = ModernIcons.BlockedAttempts,
                value = todayAttempts.toString(),
                label = "Blocked attempts",
                modifier = Modifier.weight(1f),
            )
            StatTile(
                icon = ModernIcons.Shield,
                value = todayAds.toString(),
                label = "Ads blocked",
                iconTint = scheme.primary,
                modifier = Modifier.weight(1f),
            )
        }

        NavCard(
            icon = ModernIcons.Dns,
            title = "DNS filtering",
            subtitle = "Blocks ads, trackers & sites",
            showChevron = false,
            plainIcon = true,
            trailing = {
                PremiumToggle(
                    checked = state.siteFilterEnabled,
                    onCheckedChange = { onToggleDns() },
                )
            },
            onClick = onToggleDns,
        )

        NavCard(
            icon = ModernIcons.History,
            title = "Blocked history",
            subtitle = latestHistorySubtitle(state),
            plainIcon = true,
            onClick = onOpenHistory,
        )
    }
}

@Composable
private fun ProtectionRing(
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale = animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "ringPress",
    )

    val transition = updateTransition(targetState = active, label = "protectionRing")
    val sweepEasing = CubicBezierEasing(0.40f, 0.0f, 0.20f, 1.0f)
    val sweepProgress = transition.animateFloat(
        transitionSpec = { tween(durationMillis = 750, easing = sweepEasing) },
        label = "sweepProgress",
    ) { if (it) 1f else 0f }
    val auraAlpha = transition.animateFloat(
        transitionSpec = { tween(durationMillis = 650, easing = sweepEasing) },
        label = "auraAlpha",
    ) { if (it) 1f else 0f }
    val iconTint = transition.animateColor(
        transitionSpec = { tween(durationMillis = 450) },
        label = "iconTint",
    ) { if (it) scheme.primary else scheme.onSurfaceVariant }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(1f)
                .graphicsLayer {
                    val s = pressScale.value
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Cached radial aura layer driven by the shared transition.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = auraAlpha.value }
                    .drawWithCache {
                        val stroke = 13.dp.toPx()
                        val radius = ((size.minDimension - stroke) / 2f - 8.dp.toPx()) * 0.66f
                        val auraRadius = radius * 1.38f
                        val auraCenter = Offset(size.width / 2f, size.height / 2f)
                        val brush = Brush.radialGradient(
                            colors = listOf(
                                scheme.primary.copy(alpha = 0.24f),
                                scheme.primary.copy(alpha = 0.06f),
                                Color.Transparent,
                            ),
                            center = auraCenter,
                            radius = auraRadius,
                        )
                        onDrawBehind {
                            drawCircle(brush = brush, radius = auraRadius, center = auraCenter)
                        }
                    },
            )

            val darkTheme = LocalIsDarkTheme.current
            val targetAmp = when {
                !active -> 0.16f
                pressed -> 1.05f
                else -> 0.42f
            }
            val amp by animateFloatAsState(
                targetValue = targetAmp,
                animationSpec = tween(durationMillis = 360),
                label = "glowRingAmp",
            )
            var timeSec by remember { mutableFloatStateOf(0f) }
            LaunchedEffect(active) {
                var startNanos = 0L
                val baseTime = timeSec
                while (true) {
                    withFrameNanos { nanos ->
                        if (startNanos == 0L) startNanos = nanos
                        val speed = if (active) 1f else 0.35f
                        timeSec = baseTime + ((nanos - startNanos) / 1_000_000_000f) * speed
                    }
                }
            }
            val ringPath = remember { Path() }

            Canvas(Modifier.fillMaxSize()) {
                val t = timeSec
                val baseRadius = (size.minDimension / 2f - 10.dp.toPx()) * 0.67f
                val cx = center.x
                val cy = center.y
                val steps = 160
                val blend = if (darkTheme) BlendMode.Plus else BlendMode.SrcOver

                val activeColors = if (darkTheme) {
                    listOf(
                        Color(0xFFA8F04F).copy(alpha = 0.92f),
                        Color(0xFF35D0BA).copy(alpha = 0.90f),
                        Color(0xFFFFFFFF).copy(alpha = 0.88f),
                        Color(0xFFA8F04F).copy(alpha = 0.92f),
                    )
                } else {
                    listOf(
                        Color(0xFF4C8A16).copy(alpha = 0.85f),
                        Color(0xFF0F7F6E).copy(alpha = 0.82f),
                        Color(0xFF8BE038).copy(alpha = 0.85f),
                        Color(0xFF4C8A16).copy(alpha = 0.85f),
                    )
                }
                val pausedColors = if (darkTheme) {
                    listOf(
                        Color(0xFF4A554A).copy(alpha = 0.55f),
                        Color(0xFF2B332B).copy(alpha = 0.45f),
                        Color(0xFF6B776B).copy(alpha = 0.50f),
                        Color(0xFF4A554A).copy(alpha = 0.55f),
                    )
                } else {
                    listOf(
                        Color(0xFFA8B3A4).copy(alpha = 0.65f),
                        Color(0xFFC9D2C5).copy(alpha = 0.55f),
                        Color(0xFF8B9787).copy(alpha = 0.60f),
                        Color(0xFFA8B3A4).copy(alpha = 0.65f),
                    )
                }
                val sweepColors = if (active) activeColors else pausedColors
                val glowColor = if (active) scheme.primary else scheme.onSurfaceVariant

                for (layer in 0 until 3) {
                    ringPath.reset()
                    for (i in 0..steps) {
                        val a = (i / steps.toFloat()) * (2f * PI.toFloat())
                        val w = sin(a * 3f + t * (0.9f + layer * 0.3f) + layer) * 0.5f +
                            sin(a * 5f - t * (1.3f + layer * 0.2f)) * 0.3f +
                            sin(a * 2f + t * 0.5f) * 0.4f
                        val r = baseRadius * (1f + w * 0.032f * amp * 2.2f) + layer * 2.5.dp.toPx()
                        val x = cx + cos(a) * r
                        val y = cy + sin(a) * r
                        if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
                    }
                    ringPath.close()

                    val rotationDeg = (t * 28f + layer * 57f) % 360f
                    val sweepBrush = Brush.sweepGradient(
                        colors = sweepColors,
                        center = center,
                    )

                    rotate(degrees = rotationDeg, pivot = center) {
                        // Soft outer glow under layer 0 (and subtle under layer 1)
                        if (layer < 2) {
                            val glowAlpha = if (active) (if (layer == 0) 0.24f else 0.12f) else 0.08f
                            val glowWidth = (if (layer == 0) 11.dp else 6.dp).toPx()
                            drawPath(
                                path = ringPath,
                                color = glowColor.copy(alpha = glowAlpha),
                                style = Stroke(width = glowWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                blendMode = blend,
                            )
                        }
                        drawPath(
                            path = ringPath,
                            brush = sweepBrush,
                            style = Stroke(
                                width = (if (layer == 0) 3.2.dp else 1.6.dp).toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                            blendMode = blend,
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (auraAlpha.value > 0.01f) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .graphicsLayer {
                                    scaleX = 1.55f
                                    scaleY = 1.55f
                                    alpha = auraAlpha.value * 0.65f
                                }
                                .background(
                                    Brush.radialGradient(
                                        listOf(scheme.primary.copy(alpha = 0.35f), Color.Transparent),
                                    ),
                                    CircleShape,
                                ),
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_leaf),
                        contentDescription = null,
                        tint = iconTint.value,
                        modifier = Modifier.size(44.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                transition.AnimatedContent(
                    transitionSpec = {
                        (fadeIn(tween(300)) + scaleIn(initialScale = 0.94f, animationSpec = tween(320)))
                            .togetherWith(fadeOut(tween(200)) + scaleOut(targetScale = 0.94f, animationSpec = tween(200)))
                    },
                ) { isOn ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isOn) "Protected" else "Paused",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onBackground,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isOn) "Enabled" else "Tap to enable",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Smooth rolling hill line across the full width, expressed as offsets from the
 * ring centre in units of its radius. [close] fills the silhouette down to the bottom.
 */
private fun greetingLine(hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String =
    when (hour) {
        in 5..11 -> "Good Morning"
        in 12..16 -> "Good Afternoon"
        in 17..20 -> "Good Evening"
        else -> "Good Night"
    }

private fun formatDataSaved(blockedRequests: Int): String {
    val kb = blockedRequests * 150L
    return when {
        kb < 1024L -> "$kb KB"
        kb < 1024L * 1024L -> String.format("%.1f MB", kb / 1024f)
        else -> String.format("%.2f GB", kb / (1024f * 1024f))
    }
}

private fun latestHistorySubtitle(state: BlockState): String {
    val latest = state.recentHistory.firstOrNull() ?: return "No recent blocks"
    val label = latest.substringAfter('|', "")
    return if (label.isBlank()) "View recent blocks" else "Last: $label"
}
