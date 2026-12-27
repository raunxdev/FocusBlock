package com.focusblock.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.WebAsset
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.focusblock.data.BlockState
import com.focusblock.ui.theme.LocalIsDarkTheme
import com.focusblock.ui.theme.Palette
import com.focusblock.ui.theme.greenGradientBrush
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BlockCategoriesScreen(
    state: BlockState,
    accessibilityOn: Boolean,
    adminActive: Boolean,
    onEnableDns: () -> Unit,
    onUninstallProtectionChange: (Boolean) -> Unit,
    onEnableStrictMode: (Long) -> Unit,
    onOpenStrictSchedule: () -> Unit,
    onStrictModalChange: (Boolean) -> Unit = {},
    onToggleAdBlock: (Boolean) -> Unit,
    onTogglePopupsRedirects: (Boolean) -> Unit,
    onToggleStrictTrackers: (Boolean) -> Unit,
    onToggleAggressiveAdHosts: (Boolean) -> Unit,
    onToggleAdult: (Boolean) -> Unit,
    onToggleSocial: (Boolean) -> Unit,
    onToggleGaming: (Boolean) -> Unit,
    onToggleGambling: (Boolean) -> Unit,
    onOpenApps: () -> Unit,
    onOpenWebsites: () -> Unit,
    onOpenKeywords: () -> Unit,
    onOpenBlockScreenCustom: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(
        state.strictModeUntilMs,
        state.strictScheduleEnabled,
        state.strictScheduleStartMin,
        state.strictScheduleEndMin,
        state.strictSchedules,
    ) {
        while (true) {
            val now = System.currentTimeMillis()
            nowMs = now
            val active = state.isStrictModeActive(now)
            val hasSched = state.strictSchedules.any { it.enabled } || state.strictScheduleEnabled
            if (!active && !hasSched) break
            delay(if (active) 1_000L else 30_000L)
        }
    }
    val strictActive = state.isStrictModeActive(nowMs)
    val scheduleActiveNow = state.isStrictScheduleActiveNow(nowMs)
    var showStrictDialog by remember { mutableStateOf(false) }
    LaunchedEffect(showStrictDialog) {
        onStrictModalChange(showStrictDialog)
    }
    val appCount = state.blockedApps.size
    val siteCount = state.customDomains.size
    val keywordCount = state.keywords.size
    val needsDns = !state.siteFilterEnabled &&
        (state.anyCategoryOn || state.customDomains.isNotEmpty() || state.keywords.isNotEmpty())

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenTitle(
                    title = "Blocking",
                    subtitle = "Choose what to block and stay distraction-free.",
                )
            }

            if (needsDns) {
                item {
                    PopCardBox {
                        NavCard(
                            icon = ModernIcons.Dns,
                            title = "DNS filtering is off",
                            subtitle = "Tap to enable so ads, adult & blocked sites are filtered",
                            value = "Off",
                            valueTint = scheme.error,
                            plainIcon = true,
                            onClick = onEnableDns,
                        )
                    }
                }
            }

            item { SectionLabel("Protection") }

            item {
                val remainingMs = (state.effectiveStrictEndMs(nowMs) - nowMs).coerceAtLeast(0L)
                Column(modifier = Modifier.fillMaxWidth()) {
                    PopCardBox(modifier = Modifier.zIndex(3f)) {
                        NavCard(
                            icon = ModernIcons.Lock,
                            title = "Strict mode",
                            subtitle = if (strictActive) {
                                "Active · ${state.strictModeRemainingLabel(nowMs)}"
                            } else {
                                "Lock blocking for a set duration"
                            },
                            value = null,
                            valueTint = if (strictActive) scheme.primary else scheme.onSurfaceVariant,
                            showChevron = !strictActive,
                            plainIcon = true,
                            enabled = !strictActive,
                            trailing = if (strictActive) {
                                { StatusGlowDot(active = true) }
                            } else {
                                null
                            },
                            onClick = { if (!strictActive) showStrictDialog = true },
                        )
                    }
                    if (strictActive && remainingMs > 0L) {
                        val timerShape = RoundedCornerShape(
                            topStart = 0.dp,
                            topEnd = 0.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                                .offset(y = (-2).dp)
                                .zIndex(2f)
                                .clip(timerShape)
                                .background(scheme.surface.copy(alpha = 0.84f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .align(Alignment.TopCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                scheme.background.copy(alpha = 0.72f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    ),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 18.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                DotMatrixCountdown(remainingMs = remainingMs)
                            }
                        }
                    }
                }
            }

            item {
                val enabledList = state.strictSchedules.filter { it.enabled }
                val hasEnabled = enabledList.isNotEmpty() || (state.strictSchedules.isEmpty() && state.strictScheduleEnabled)
                val manualStrictActive = state.strictModeUntilMs > nowMs
                val sortedEnabled = enabledList.sortedByDescending {
                    BlockState.isWithinDailyWindow(nowMs, it.startMin, it.endMin, it.repeatDays)
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    PopCardBox(modifier = Modifier.zIndex(3f)) {
                        NavCard(
                            icon = Icons.Outlined.Schedule,
                            title = "Strict schedule",
                            subtitle = when {
                                scheduleActiveNow -> "Strict Mode locked by schedule"
                                manualStrictActive -> "Locked while Strict Mode is active"
                                enabledList.size > 1 -> "${enabledList.size} schedules armed"
                                hasEnabled -> "Daily timer armed"
                                state.strictSchedules.isNotEmpty() -> "${state.strictSchedules.size} saved · all paused"
                                else -> "Auto-lock Strict Mode on a schedule"
                            },
                            value = when {
                                scheduleActiveNow -> null
                                manualStrictActive -> "Locked"
                                hasEnabled -> null
                                else -> "Off"
                            },
                            valueTint = if (manualStrictActive) scheme.primary else scheme.onSurfaceVariant,
                            showChevron = !strictActive,
                            plainIcon = true,
                            enabled = !strictActive,
                            trailing = when {
                                scheduleActiveNow -> {
                                    { StatusGlowDot(active = true) }
                                }
                                hasEnabled && !manualStrictActive -> {
                                    {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            StatusGlowDot(active = true)
                                            if (!strictActive) {
                                                Spacer(Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = Icons.Filled.ChevronRight,
                                                    contentDescription = null,
                                                    tint = scheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                                else -> null
                            },
                            onClick = { if (!strictActive) onOpenStrictSchedule() },
                        )
                    }

                    if (sortedEnabled.isNotEmpty()) {
                        val stackShape = RoundedCornerShape(16.dp)
                        val cardBg = lerp(scheme.surface, scheme.background, 0.42f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                                .offset(y = (-8).dp)
                                .zIndex(2f)
                                .clip(stackShape)
                                .background(cardBg)
                                .clickable(enabled = !strictActive) {
                                    if (!strictActive) onOpenStrictSchedule()
                                },
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .align(Alignment.TopCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                scheme.background.copy(alpha = 0.85f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    ),
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                sortedEnabled.forEach { sched ->
                                    val isRunning = BlockState.isWithinDailyWindow(nowMs, sched.startMin, sched.endMin, sched.repeatDays)
                                    val rangeText = "${BlockState.formatMinutesOfDay(sched.startMin)} – ${BlockState.formatMinutesOfDay(sched.endMin)}"
                                    val nextStartMs = if (!isRunning) {
                                        BlockState.nextScheduleStartMs(nowMs, sched.startMin, sched.repeatDays)
                                    } else null
                                    val statusLabel = when {
                                        isRunning -> "Active"
                                        nextStartMs != null -> "In ${BlockState.formatShortCountdown(nextStartMs - nowMs)}"
                                        else -> BlockState.formatRepeatDays(sched.repeatDays)
                                    }
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isRunning) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.55f)),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = rangeText,
                                                fontSize = 12.sp,
                                                fontWeight = if (isRunning) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (isRunning) scheme.onSurface else scheme.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                val isDark = LocalIsDarkTheme.current
                                                val gradStart = if (isDark) Color(0xFFB8F53E) else Color(0xFF84CC16)
                                                val gradEnd = if (isDark) Color(0xFF10B981) else Color(0xFF059669)
                                                val dayCount = BlockState.ORDERED_DAYS.size.coerceAtLeast(2)
                                                BlockState.ORDERED_DAYS.forEachIndexed { dayIdx, (dayConst, _) ->
                                                    val dayOn = dayConst in sched.repeatDays
                                                    val t = dayIdx.toFloat() / (dayCount - 1).toFloat()
                                                    val dotColor = lerp(gradStart, gradEnd, t)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (dayOn) {
                                                                    if (isRunning) dotColor else dotColor.copy(alpha = 0.80f)
                                                                } else {
                                                                    scheme.onSurface.copy(alpha = 0.14f)
                                                                },
                                                            ),
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.weight(1f))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(
                                                        if (isRunning) scheme.primary.copy(alpha = 0.14f)
                                                        else scheme.onSurface.copy(alpha = 0.06f),
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = statusLabel,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isRunning) scheme.primary else scheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        val isDark = LocalIsDarkTheme.current
                                        val barBrush = greenGradientBrush(darkTheme = isDark)
                                        val barAlpha = if (isRunning) 1f else 0.72f
                                        val trackColor = scheme.onSurface.copy(alpha = 0.08f)
                                        Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(2.5.dp),
                                        ) {
                                            val total = 24f * 60f
                                            val radius = CornerRadius(size.height / 2f, size.height / 2f)
                                            drawRoundRect(color = trackColor, cornerRadius = radius)
                                            if (sched.startMin != sched.endMin) {
                                                if (sched.startMin < sched.endMin) {
                                                    val left = (sched.startMin / total) * size.width
                                                    val width = ((sched.endMin - sched.startMin) / total) * size.width
                                                    drawRoundRect(
                                                        brush = barBrush,
                                                        alpha = barAlpha,
                                                        topLeft = Offset(left, 0f),
                                                        size = Size(width, size.height),
                                                        cornerRadius = radius,
                                                    )
                                                } else {
                                                    val left1 = (sched.startMin / total) * size.width
                                                    drawRoundRect(
                                                        brush = barBrush,
                                                        alpha = barAlpha,
                                                        topLeft = Offset(left1, 0f),
                                                        size = Size(size.width - left1, size.height),
                                                        cornerRadius = radius,
                                                    )
                                                    val width2 = (sched.endMin / total) * size.width
                                                    drawRoundRect(
                                                        brush = barBrush,
                                                        alpha = barAlpha,
                                                        topLeft = Offset(0f, 0f),
                                                        size = Size(width2, size.height),
                                                        cornerRadius = radius,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                PopCardBox {
                    ToggleCard(
                        icon = ModernIcons.Shield,
                        tint = scheme.onSurfaceVariant,
                        title = "Uninstall protection",
                        subtitle = if (adminActive) "Active · Device Admin enabled" else "Prevent app removal via Device Admin",
                        checked = adminActive,
                        onCheckedChange = onUninstallProtectionChange,
                    )
                }
            }

            item { SectionLabel("Ad block") }

            item {
                PopCardBox {
                    ToggleCard(
                        icon = ModernIcons.AdBlock,
                        tint = scheme.onSurfaceVariant,
                        title = "Ads & Trackers",
                        subtitle = "Blocks in-app ad networks, popups & analytics",
                        checked = state.adBlockEnabled,
                        onCheckedChange = onToggleAdBlock,
                    )
                }
            }

            item {
                AnimatedVisibility(
                    visible = state.adBlockEnabled,
                    enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(160)) + shrinkVertically(tween(160)),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PopCardBox {
                            ToggleCard(
                                icon = Icons.Outlined.WebAsset,
                                tint = scheme.onSurfaceVariant,
                                title = "Popups & redirects",
                                subtitle = "Blocks tap redirects, pop-unders & click-hijackers",
                                checked = state.blockPopupsRedirects,
                                onCheckedChange = onTogglePopupsRedirects,
                            )
                        }
                        PopCardBox {
                            ToggleCard(
                                icon = Icons.Outlined.Adjust,
                                tint = scheme.onSurfaceVariant,
                                title = "Strict trackers & telemetry",
                                subtitle = "Blocks in-app analytics & behavioral tracking",
                                checked = state.blockStrictTrackers,
                                onCheckedChange = onToggleStrictTrackers,
                            )
                        }
                        PopCardBox {
                            ToggleCard(
                                icon = Icons.Outlined.FilterAlt,
                                tint = scheme.onSurfaceVariant,
                                title = "Aggressive host filter",
                                subtitle = "Blocks ad/click/pop subdomains (ads.*, trk.*, pop.*)",
                                checked = state.blockAggressiveAdHosts,
                                onCheckedChange = onToggleAggressiveAdHosts,
                            )
                        }
                    }
                }
            }

            item { SectionLabel("Detox") }

            item {
                PopCardBox {
                    ToggleCard(
                        icon = ModernIcons.Shield,
                        tint = scheme.onSurfaceVariant,
                        title = "Adult content",
                        subtitle = "Blocks porn, NSFW and related sites",
                        checked = state.adultBlockEnabled,
                        onCheckedChange = onToggleAdult,
                        leading = {
                            Box(
                                modifier = Modifier.size(26.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "18+",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        },
                    )
                }
            }

            item {
                PopCardBox {
                    ToggleCard(
                        icon = ModernIcons.DetoxSocial,
                        tint = scheme.onSurfaceVariant,
                        title = "Social media",
                        subtitle = "Instagram, X, Facebook and more",
                        checked = state.blockSocial,
                        onCheckedChange = onToggleSocial,
                    )
                }
            }

            item {
                PopCardBox {
                    ToggleCard(
                        icon = ModernIcons.DetoxGaming,
                        tint = scheme.onSurfaceVariant,
                        title = "Gaming",
                        subtitle = "Game apps and gaming websites",
                        checked = state.blockGaming,
                        onCheckedChange = onToggleGaming,
                    )
                }
            }

            item {
                PopCardBox {
                    ToggleCard(
                        icon = ModernIcons.DetoxGambling,
                        tint = scheme.onSurfaceVariant,
                        title = "Gambling",
                        subtitle = "Betting, casino and lottery sites",
                        checked = state.blockGambling,
                        onCheckedChange = onToggleGambling,
                    )
                }
            }

            item { SectionLabel("Customise") }

            item {
                PopCardBox {
                    NavCard(
                        icon = Icons.Filled.Apps,
                        title = "Block apps",
                        subtitle = "$appCount ${if (appCount == 1) "app" else "apps"} blocked",
                        plainIcon = true,
                        onClick = onOpenApps,
                    )
                }
            }

            item {
                PopCardBox {
                    NavCard(
                        icon = Icons.Filled.Language,
                        title = "Block websites",
                        subtitle = "$siteCount ${if (siteCount == 1) "website" else "websites"} blocked",
                        plainIcon = true,
                        onClick = onOpenWebsites,
                    )
                }
            }

            item {
                PopCardBox {
                    NavCard(
                        icon = Icons.Filled.Tag,
                        title = "Block keywords",
                        subtitle = "$keywordCount ${if (keywordCount == 1) "keyword" else "keywords"} blocked",
                        plainIcon = true,
                        onClick = onOpenKeywords,
                    )
                }
            }

            item { SectionLabel("Personalise") }

            item {
                PopCardBox {
                    NavCard(
                        icon = ModernIcons.Appearance,
                        title = "Block screen",
                        subtitle = "Customise title, message & button",
                        plainIcon = true,
                        onClick = onOpenBlockScreenCustom,
                    )
                }
            }
        }
    }

    if (showStrictDialog) {
        StrictModeDialog(
            strictActive = strictActive,
            accessibilityOn = accessibilityOn,
            adminActive = adminActive,
            remainingLabel = state.strictModeRemainingLabel(nowMs),
            onDismiss = { showStrictDialog = false },
            onConfirmDuration = onEnableStrictMode,
        )
    }
}

@Composable
private fun PopCardBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        content()
    }
}

@Composable
private fun StrictModeDialog(
    strictActive: Boolean,
    accessibilityOn: Boolean,
    adminActive: Boolean,
    remainingLabel: String,
    onDismiss: () -> Unit,
    onConfirmDuration: (Long) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val durations = remember {
        listOf(
            "30 minutes" to 30L * 60_000L,
            "1 hour" to 60L * 60_000L,
            "4 hours" to 4L * 60L * 60_000L,
            "12 hours" to 12L * 60L * 60_000L,
            "24 hours" to 24L * 60L * 60_000L,
            "3 days" to 3L * 24L * 60L * 60_000L,
            "7 days" to 7L * 24L * 60L * 60_000L,
        )
    }
    var pendingConfirm by remember { mutableStateOf<Pair<String, Long>?>(null) }

    if (pendingConfirm == null) {
        Dialog(onDismissRequest = onDismiss) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = scheme.surface,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, scheme.onSurface.copy(alpha = 0.12f), RoundedCornerShape(22.dp)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 10.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Text(
                            text = if (strictActive) "Extend Strict Mode" else "Choose Strict Duration",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            textAlign = TextAlign.Start,
                        )
                        if (strictActive && remainingLabel.isNotBlank()) {
                            Text(
                                text = "Currently active · $remainingLabel",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = scheme.primary,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        Text(
                            text = "Once active, Detox settings and Device Admin cannot be disabled early, and Detox blocks trigger a 7-min phone lockout.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        if (!accessibilityOn || !adminActive) {
                            val missing = buildList {
                                if (!accessibilityOn) add("Accessibility")
                                if (!adminActive) add("Uninstall protection")
                            }.joinToString(" & ")
                            Text(
                                text = "Tip: Enable $missing first for full Strict Mode enforcement.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFF59E0B),
                                textAlign = TextAlign.Start,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 12.dp),
                    ) {
                        durations.forEachIndexed { idx, pair ->
                            var visible by remember { mutableStateOf(false) }
                            LaunchedEffect(Unit) {
                                delay(idx * 25L)
                                visible = true
                            }
                            val alpha by animateFloatAsState(
                                targetValue = if (visible) 1f else 0f,
                                animationSpec = tween(160),
                                label = "strictItemAlpha",
                            )
                            val offsetY by animateFloatAsState(
                                targetValue = if (visible) 0f else 14f,
                                animationSpec = tween(160),
                                label = "strictItemY",
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        this.alpha = alpha
                                        translationY = offsetY
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { pendingConfirm = pair }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(scheme.primary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (strictActive) Icons.Outlined.Lock else Icons.Outlined.Schedule,
                                            contentDescription = null,
                                            tint = scheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Text(
                                        text = pair.first,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = scheme.onSurface,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        val (label, ms) = pendingConfirm!!
        Dialog(onDismissRequest = { pendingConfirm = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = scheme.surface,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, scheme.onSurface.copy(alpha = 0.12f), RoundedCornerShape(22.dp)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = if (strictActive) "Extend Strict Mode?" else "Enable Strict Mode?",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Start,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (strictActive) {
                            "Extend Strict Mode to $label? Blocking, Device Admin, and the 7-minute post-block lockout will remain locked until the timer ends."
                        } else {
                            "Lock protection for $label? Blocking, DNS filtering, and Device Admin cannot be turned off until the timer ends, and any block will lock your phone for 7 minutes (Calls & Messages stay available)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { pendingConfirm = null },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Text("Cancel", color = scheme.onSurface)
                        }
                        val confirmShape = RoundedCornerShape(14.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(confirmShape)
                                .background(greenGradientBrush(darkTheme = LocalIsDarkTheme.current))
                                .shapeClickable(confirmShape, pressedScale = 0.97f) {
                                    onConfirmDuration(ms)
                                    pendingConfirm = null
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (strictActive) "Extend" else "Lock Now",
                                color = scheme.onPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
