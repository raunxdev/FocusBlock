package com.focusblock.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.focusblock.data.BlockState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class HistoryItem(
    val dayHeader: String,
    val timeLabel: String,
    val label: String,
)

/**
 * Expandable activity list inspired by 21st.dev Notification List (id 22228).
 * Replaces flat HorizontalDivider rows with modern 16.dp shadowed cards that stack & fan out.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(
    state: BlockState,
    onBack: () -> Unit,
    onClear: () -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val backRef = onBack
    val scheme = MaterialTheme.colorScheme
    val now = System.currentTimeMillis()
    val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    val dayFmt = SimpleDateFormat("MMM d", Locale.getDefault())

    val todayKey = historyDayKey(now)
    val yesterdayKey = historyDayKey(now - 24L * 60 * 60 * 1000)

    val allEntries = state.recentHistory.mapNotNull { raw ->
        val sep = raw.indexOf('|')
        if (sep <= 0) null
        else {
            val ts = raw.substring(0, sep).toLongOrNull() ?: return@mapNotNull null
            val label = raw.substring(sep + 1)
            val header = when (historyDayKey(ts)) {
                todayKey -> "Today"
                yesterdayKey -> "Yesterday"
                else -> dayFmt.format(Date(ts))
            }
            HistoryItem(
                dayHeader = header,
                timeLabel = timeFmt.format(Date(ts)),
                label = label,
            )
        }
    }

    var showFilterSheet by remember { mutableStateOf(false) }
    var filterOnlyToday by remember { mutableStateOf(false) }
    var filterOnlySites by remember { mutableStateOf(false) }
    var filterOnlyApps by remember { mutableStateOf(false) }

    val entries = allEntries.filter { item ->
        val isSite = item.label.contains('.') && !item.label.contains(' ')
        val todayMatch = !filterOnlyToday || item.dayHeader == "Today"
        val typeMatch = when {
            filterOnlySites && !filterOnlyApps -> isSite
            filterOnlyApps && !filterOnlySites -> !isSite
            else -> true
        }
        todayMatch && typeMatch
    }

    val grouped = entries.groupBy { it.dayHeader }

    var showClearConfirm by remember { mutableStateOf(false) }

    if (showClearConfirm) {
        Dialog(onDismissRequest = { showClearConfirm = false }) {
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
                        .padding(20.dp),
                ) {
                    Text(
                        text = "Clear all history?",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = "This removes all logged blocked attempts from your device. Your block rules stay untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 18.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TactileSecondaryButton(
                            text = "Cancel",
                            onClick = { showClearConfirm = false },
                            modifier = Modifier.weight(1f),
                            height = 46.dp,
                        )
                        Tactile3DButton(
                            text = "Clear all",
                            onClick = {
                                showClearConfirm = false
                                showFilterSheet = false
                                onClear()
                            },
                            modifier = Modifier.weight(1f),
                            height = 46.dp,
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        var draftToday by remember { mutableStateOf(filterOnlyToday) }
        var draftSites by remember { mutableStateOf(filterOnlySites) }
        var draftApps by remember { mutableStateOf(filterOnlyApps) }
        Dialog(onDismissRequest = { showFilterSheet = false }) {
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
                        .padding(20.dp),
                ) {
                    Text(
                        text = "Filter history",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    )
                    Spacer(Modifier.height(14.dp))
                    HistoryFilterCheckRow("Today only", draftToday) { draftToday = it }
                    HistoryFilterCheckRow("Websites & domains", draftSites) { draftSites = it }
                    HistoryFilterCheckRow("Apps & keywords", draftApps) { draftApps = it }
                    if (allEntries.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(scheme.error.copy(alpha = 0.10f))
                                .clickable { showClearConfirm = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Clear history",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.error,
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TactileSecondaryButton(
                            text = "Reset filters",
                            onClick = {
                                draftToday = false
                                draftSites = false
                                draftApps = false
                            },
                            modifier = Modifier.weight(1f),
                            height = 46.dp,
                        )
                        Tactile3DButton(
                            text = "Apply",
                            onClick = {
                                filterOnlyToday = draftToday
                                filterOnlySites = draftSites
                                filterOnlyApps = draftApps
                                showFilterSheet = false
                            },
                            modifier = Modifier.weight(1f),
                            height = 46.dp,
                        )
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        ScreenTitle(title = "Blocked history")
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(scheme.surface)
                            .clickable { showFilterSheet = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Filter",
                                tint = scheme.onSurface,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Filter",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                            )
                        }
                    }
                }
            }

            if (grouped.isEmpty()) {
                item {
                    val shape = RoundedCornerShape(16.dp)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = scheme.surface),
                        shape = shape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(8.dp, shape, false, Color.Black.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.72f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = ModernIcons.BlockedAttempts,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(32.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "No history yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = scheme.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Blocked apps and websites will appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                grouped.forEach { (day, dayItems) ->
                    item(key = day) {
                        HistoryDayList(
                            dayLabel = day,
                            entries = dayItems,
                            initiallyExpanded = day == "Today",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryDayList(
    dayLabel: String,
    entries: List<HistoryItem>,
    initiallyExpanded: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember(dayLabel) { mutableStateOf(initiallyExpanded) }
    val peekCount = (entries.size - 1).coerceIn(0, 2)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = 420f, dampingRatio = 0.82f)),
    ) {
        if (!expanded && peekCount > 0) {
            Box(modifier = Modifier.fillMaxWidth()) {
                for (i in peekCount downTo 1) {
                    val shape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = (i * 10).dp)
                            .offset(y = (i * 7).dp)
                            .zIndex((peekCount - i).toFloat())
                            .height(64.dp)
                            .clip(shape)
                            .background(scheme.surface.copy(alpha = 0.82f - i * 0.22f)),
                    )
                }
                Box(modifier = Modifier.zIndex((peekCount + 1).toFloat())) {
                    HistoryCard(
                        entry = entries.first(),
                        badgeCount = entries.size,
                        subtitleOverride = "$dayLabel · ${entries.first().timeLabel}",
                        onClick = { expanded = true },
                    )
                }
            }
            Spacer(Modifier.height((peekCount * 7).dp))
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .clickable { if (entries.size > 1) expanded = false },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = dayLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onBackground,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${entries.size}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(scheme.primary.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
                Spacer(Modifier.weight(1f))
                if (entries.size > 1) {
                    Text(
                        text = "Collapse",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.forEach { entry ->
                    HistoryCard(
                        entry = entry,
                        badgeCount = null,
                        subtitleOverride = null,
                        onClick = if (entries.size > 1) ({ expanded = false }) else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(
    entry: HistoryItem,
    badgeCount: Int?,
    subtitleOverride: String?,
    onClick: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.72f),
                spotColor = Color.Black.copy(alpha = 0.72f),
            )
            .then(if (onClick != null) Modifier.shapeClickable(shape, onClick = onClick) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(scheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ModernIcons.BlockedAttempts,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitleOverride ?: entry.timeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            if (badgeCount != null && badgeCount > 1) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(scheme.onSurface.copy(alpha = 0.08f))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "$badgeCount",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun historyDayKey(ts: Long): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = ts }
    return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
}

@Composable
private fun HistoryFilterCheckRow(
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onToggle(!checked) }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurface,
        )
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (checked) scheme.primary else Color.Transparent)
                .border(
                    width = 1.5.dp,
                    color = if (checked) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(5.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
