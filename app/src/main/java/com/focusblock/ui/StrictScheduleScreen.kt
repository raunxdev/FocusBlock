package com.focusblock.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusblock.data.BlockState
import com.focusblock.data.StrictScheduleItem
import com.focusblock.ui.theme.LocalIsDarkTheme
import com.focusblock.ui.theme.greenGradientBrush
import java.util.UUID

@Composable
fun StrictScheduleScreen(
    state: BlockState,
    onBack: () -> Unit,
    onToggleSchedule: (id: String, enabled: Boolean) -> Unit,
    onUpsertSchedule: (StrictScheduleItem) -> Unit,
    onDeleteSchedule: (id: String) -> Unit,
) {
    var editingItem by remember { mutableStateOf<StrictScheduleItem?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }

    if (isCreatingNew || editingItem != null) {
        val target = editingItem ?: StrictScheduleItem(
            id = UUID.randomUUID().toString().take(8),
            startMin = 22 * 60,
            endMin = 6 * 60,
            enabled = true,
        )
        SetScheduleEditor(
            initial = target,
            isNew = isCreatingNew,
            onDismiss = {
                editingItem = null
                isCreatingNew = false
            },
            onConfirm = { saved ->
                onUpsertSchedule(saved)
                editingItem = null
                isCreatingNew = false
            },
            onDelete = if (!isCreatingNew && editingItem != null) {
                {
                    onDeleteSchedule(target.id)
                    editingItem = null
                }
            } else null,
        )
    } else {
        ScheduleListView(
            schedules = state.strictSchedules,
            onBack = onBack,
            onToggle = onToggleSchedule,
            onSelect = { item ->
                editingItem = item
                isCreatingNew = false
            },
            onAddNew = {
                editingItem = null
                isCreatingNew = true
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScheduleListView(
    schedules: List<StrictScheduleItem>,
    onBack: () -> Unit,
    onToggle: (id: String, enabled: Boolean) -> Unit,
    onSelect: (StrictScheduleItem) -> Unit,
    onAddNew: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val nowMs = System.currentTimeMillis()

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onBack),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = scheme.onBackground,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Strict schedule",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onBackground,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Auto-lock Strict Mode during your scheduled hours.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }

                if (schedules.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = scheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .clickable(onClick = onAddNew),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(34.dp),
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "No schedules yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Tap + below to add a daily Strict Mode timer",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(schedules, key = { it.id }) { item ->
                        val isActiveNow = item.enabled &&
                            BlockState.isWithinDailyWindow(nowMs, item.startMin, item.endMin, item.repeatDays)
                        ScheduleAlarmCard(
                            item = item,
                            activeNow = isActiveNow,
                            onClick = { onSelect(item) },
                            onToggle = { checked -> onToggle(item.id, checked) },
                        )
                    }
                    item {
                        Text(
                            text = "Tap + below to add another focus window",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.78f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        )
                    }
                }
            }
        }

        val fabAccent = com.focusblock.ui.theme.LocalAccentPreset.current
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
                .size(58.dp)
                .clip(CircleShape)
                .background(fabAccent.lip)
                .shapeClickable(CircleShape, pressedScale = 0.94f, onClick = onAddNew),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 4.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(fabAccent.light, fabAccent.dark))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add schedule",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
private fun ScheduleAlarmCard(
    item: StrictScheduleItem,
    activeNow: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val mainColor = if (item.enabled) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.85f)
    val periodColor = if (item.enabled) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.70f)
    val (startTime, startAmPm) = splitTimePeriod(item.startMin)
    val (endTime, endAmPm) = splitTimePeriod(item.endMin)

    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = mainColor)) {
                            append(startTime)
                        }
                        withStyle(SpanStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = periodColor)) {
                            append(" $startAmPm")
                        }
                        withStyle(SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.Normal, color = periodColor)) {
                            append("  –  ")
                        }
                        withStyle(SpanStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = mainColor)) {
                            append(endTime)
                        }
                        withStyle(SpanStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = periodColor)) {
                            append(" $endAmPm")
                        }
                    },
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (activeNow) {
                        "Active now · ${formatDurationSpan(item.startMin, item.endMin)}"
                    } else {
                        "${BlockState.formatRepeatDays(item.repeatDays)} · ${formatDurationSpan(item.startMin, item.endMin)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (activeNow) scheme.primary else scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            GlassToggle(
                checked = item.enabled,
                onCheckedChange = onToggle,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun SetScheduleEditor(
    initial: StrictScheduleItem,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (StrictScheduleItem) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    var startMin by remember(initial.id) { mutableIntStateOf(initial.startMin) }
    var endMin by remember(initial.id) { mutableIntStateOf(initial.endMin) }
    var repeatDays by remember(initial.id) { mutableStateOf(initial.repeatDays.ifEmpty { BlockState.ALL_DAYS }) }
    var editingStart by remember { mutableStateOf(true) }

    val sameTime = startMin == endMin

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel",
                            tint = scheme.onBackground,
                        )
                    }
                    Text(
                        text = if (isNew) "Add schedule" else "Edit schedule",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onBackground,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp),
                    )
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete schedule",
                                tint = scheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (!sameTime) {
                                onConfirm(
                                    initial.copy(
                                        startMin = startMin,
                                        endMin = endMin,
                                        enabled = if (isNew) true else initial.enabled,
                                        repeatDays = repeatDays,
                                    ),
                                )
                            }
                        },
                        enabled = !sameTime,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Save schedule",
                            tint = if (!sameTime) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.4f),
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ScheduleTabCard(
                        label = "Start time",
                        time = BlockState.formatMinutesOfDay(startMin),
                        selected = editingStart,
                        modifier = Modifier.weight(1f),
                        onClick = { editingStart = true },
                    )
                    ScheduleTabCard(
                        label = "End time",
                        time = BlockState.formatMinutesOfDay(endMin),
                        selected = !editingStart,
                        modifier = Modifier.weight(1f),
                        onClick = { editingStart = false },
                    )
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = scheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp, bottom = 10.dp, start = 12.dp, end = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        key(editingStart) {
                            val activeMin = if (editingStart) startMin else endMin
                            val pickerState = rememberTimePickerState(
                                initialHour = activeMin / 60,
                                initialMinute = activeMin % 60,
                                is24Hour = false,
                            )
                            LaunchedEffect(pickerState.hour, pickerState.minute) {
                                val picked = pickerState.hour * 60 + pickerState.minute
                                if (editingStart) {
                                    startMin = picked
                                } else {
                                    endMin = picked
                                }
                            }
                            TimePicker(
                                state = pickerState,
                                colors = TimePickerDefaults.colors(
                                    clockDialColor = scheme.background.copy(alpha = 0.7f),
                                    clockDialSelectedContentColor = scheme.onPrimary,
                                    clockDialUnselectedContentColor = scheme.onSurface,
                                    selectorColor = scheme.primary,
                                    containerColor = scheme.surface,
                                    periodSelectorBorderColor = Color.Transparent,
                                    periodSelectorSelectedContainerColor = Color.Transparent,
                                    periodSelectorUnselectedContainerColor = Color.Transparent,
                                    periodSelectorSelectedContentColor = scheme.primary,
                                    periodSelectorUnselectedContentColor = scheme.onSurfaceVariant,
                                    timeSelectorSelectedContainerColor = Color.Transparent,
                                    timeSelectorUnselectedContainerColor = Color.Transparent,
                                    timeSelectorSelectedContentColor = scheme.primary,
                                    timeSelectorUnselectedContentColor = scheme.onSurface,
                                ),
                            )
                        }
                    }
                }
            }

            item {
                RepeatDaysCard(
                    selectedDays = repeatDays,
                    onToggleDay = { day ->
                        if (day in repeatDays) {
                            if (repeatDays.size > 1) repeatDays = repeatDays - day
                        } else {
                            repeatDays = repeatDays + day
                        }
                    },
                )
            }

            if (sameTime) {
                item {
                    Text(
                        text = "Start and end times must be different.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun RepeatDaysCard(
    selectedDays: Set<Int>,
    onToggleDay: (Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Repeat,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Repeat",
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = BlockState.formatRepeatDays(selectedDays),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val isDark = LocalIsDarkTheme.current
                val dayBrush = greenGradientBrush(darkTheme = isDark)
                BlockState.ORDERED_DAYS.forEach { (dayConst, label) ->
                    val selected = dayConst in selectedDays
                    val fg by animateColorAsState(
                        targetValue = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                        animationSpec = tween(160),
                        label = "dayFg",
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .then(
                                if (selected) Modifier.background(dayBrush)
                                else Modifier.background(Color.Transparent),
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) Color.Transparent else scheme.onSurface.copy(alpha = 0.14f),
                                shape = CircleShape,
                            )
                            .clickable { onToggleDay(dayConst) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label.take(1),
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = fg,
                        )
                    }
                }
            }
        }
    }
}

private fun splitTimePeriod(minutesOfDay: Int): Pair<String, String> {
    val norm = ((minutesOfDay % (24 * 60)) + (24 * 60)) % (24 * 60)
    val hour24 = norm / 60
    val min = norm % 60
    val period = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return "%d:%02d".format(hour12, min) to period
}

@Composable
private fun ScheduleTabCard(
    label: String,
    time: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val borderColor by animateColorAsState(
        targetValue = if (selected) scheme.primary else scheme.onSurface.copy(alpha = 0.14f),
        animationSpec = tween(180),
        label = "schedTabBorder",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) scheme.primary.copy(alpha = 0.12f) else scheme.surface,
        animationSpec = tween(180),
        label = "schedTabBg",
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) scheme.primary else scheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = time,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) scheme.primary else scheme.onSurface,
        )
    }
}

private fun formatDurationSpan(startMin: Int, endMin: Int): String {
    val diff = ((endMin - startMin) + 24 * 60) % (24 * 60)
    if (diff == 0) return "0m"
    val h = diff / 60
    val m = diff % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}
