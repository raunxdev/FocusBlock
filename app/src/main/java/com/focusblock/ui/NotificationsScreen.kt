package com.focusblock.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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

private const val FIVE_DAYS_MS = 5L * 24 * 60 * 60 * 1000

private data class NotificationItem(
    val dayHeader: String,
    val timeLabel: String,
    val message: String,
)

/**
 * Stacked peek notification cards inspired by 21st.dev Notification Stack (id 39534).
 * Each day collapses into a sleek card stack that fans out smoothly when tapped.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotificationsScreen(
    state: BlockState,
    onBack: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onClear: () -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val unused = Triple(onBack, onOpenSystemSettings, onClear)
    val scheme = MaterialTheme.colorScheme
    val now = System.currentTimeMillis()
    val cutoff = now - FIVE_DAYS_MS
    val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    val dayFmt = SimpleDateFormat("MMM d", Locale.getDefault())

    val todayKey = dayKey(now)
    val yesterdayKey = dayKey(now - 24L * 60 * 60 * 1000)

    val items = state.recentHistory.mapNotNull { raw ->
        val sep = raw.indexOf('|')
        if (sep <= 0) return@mapNotNull null
        val ts = raw.substring(0, sep).toLongOrNull() ?: return@mapNotNull null
        if (ts < cutoff) return@mapNotNull null
        val label = raw.substring(sep + 1)
        val key = dayKey(ts)
        val header = when (key) {
            todayKey -> "Today"
            yesterdayKey -> "Yesterday"
            else -> dayFmt.format(Date(ts))
        }
        NotificationItem(
            dayHeader = header,
            timeLabel = timeFmt.format(Date(ts)),
            message = "Blocked $label",
        )
    }

    val grouped = items.groupBy { it.dayHeader }

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ScreenTitle(
                    title = "Notifications",
                    subtitle = "Past 5 days",
                )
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
                                imageVector = ModernIcons.Bell,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(32.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "All clear",
                                style = MaterialTheme.typography.titleSmall,
                                color = scheme.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "No notifications in the past 5 days.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                grouped.forEach { (day, dayItems) ->
                    item(key = day) {
                        NotificationDayStack(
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
private fun NotificationDayStack(
    dayLabel: String,
    entries: List<NotificationItem>,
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .clickable { if (entries.size > 1) expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = dayLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onBackground,
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(scheme.primary.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "${entries.size}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary,
                )
            }
            Spacer(Modifier.weight(1f))
            if (entries.size > 1) {
                Text(
                    text = if (expanded) "Collapse" else "Show all",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        if (!expanded && peekCount > 0) {
            Box(modifier = Modifier.fillMaxWidth()) {
                for (i in peekCount downTo 1) {
                    val shape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = (i * 10).dp)
                            .offset(y = (i * 8).dp)
                            .zIndex((peekCount - i).toFloat())
                            .height(64.dp)
                            .clip(shape)
                            .background(scheme.surface.copy(alpha = 0.82f - i * 0.22f)),
                    )
                }
                Box(modifier = Modifier.zIndex((peekCount + 1).toFloat())) {
                    NotificationStackCard(
                        entry = entries.first(),
                        onClick = { expanded = true },
                    )
                }
            }
            Spacer(Modifier.height((peekCount * 8).dp))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.forEach { entry ->
                    NotificationStackCard(
                        entry = entry,
                        onClick = if (entries.size > 1) ({ expanded = false }) else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationStackCard(
    entry: NotificationItem,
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
                    imageVector = ModernIcons.Bell,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.message,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = entry.timeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun dayKey(ts: Long): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = ts }
    return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
}
