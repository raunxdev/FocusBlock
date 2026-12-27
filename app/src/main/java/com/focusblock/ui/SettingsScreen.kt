package com.focusblock.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusblock.BuildConfig
import com.focusblock.data.BlockState
import com.focusblock.ui.theme.AccentPreset
import com.focusblock.ui.theme.LocalAccentPreset
import com.focusblock.ui.theme.LocalIsDarkTheme
import com.focusblock.ui.theme.greenGradientBrush
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
    state: BlockState,
    accessibilityOn: Boolean,
    onOpenProtection: () -> Unit,
    onToggleDns: () -> Unit,
    onPinClick: () -> Unit,
    onRestartChange: (Boolean) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onAccentChange: (String) -> Unit,
    onNotificationsClick: () -> Unit,
    onDataClick: () -> Unit,
    onAboutClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val scrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }
    val fadeAlpha by animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "settingsTopFade",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { ScreenTitle(title = "Settings") }

                item { SectionLabel("Protection") }

                item {
                    SettingsGroup {
                        SettingsRow(
                            icon = ModernIcons.Shield,
                            title = "Accessibility status",
                            showChevron = true,
                            trailing = {
                                StatusGlowDot(active = accessibilityOn)
                            },
                            onClick = onOpenProtection,
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = ModernIcons.Dns,
                            title = "DNS filtering",
                            subtitle = "Local filter · turn off Private DNS",
                            showChevron = false,
                            onClick = onToggleDns,
                            trailing = {
                                PremiumToggle(
                                    checked = state.siteFilterEnabled,
                                    onCheckedChange = { onToggleDns() },
                                )
                            },
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = ModernIcons.Lock,
                            title = "PIN protection",
                            onClick = onPinClick,
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = ModernIcons.Restart,
                            title = "Restart protection",
                            subtitle = "Keep blocking after reboot",
                            showChevron = false,
                            onClick = { onRestartChange(!state.restartProtection) },
                            trailing = {
                                PremiumToggle(
                                    checked = state.restartProtection,
                                    onCheckedChange = onRestartChange,
                                )
                            },
                        )
                    }
                }

                item { SectionLabel("General") }

                item {
                    val darkTheme = LocalIsDarkTheme.current
                    SettingsGroup {
                        SettingsRow(
                            icon = if (darkTheme) ModernIcons.Appearance else ModernIcons.Sun,
                            title = "Appearance",
                            subtitle = if (darkTheme) "Dark mode" else "Light mode",
                            showChevron = false,
                            onClick = { onDarkThemeChange(!darkTheme) },
                            trailing = {
                                CinematicThemeToggle(
                                    darkTheme = darkTheme,
                                    onDarkThemeChange = onDarkThemeChange,
                                )
                            },
                        )
                        SettingsDivider()
                        AccentPickerRow(
                            selectedKey = state.accentTheme,
                            onSelect = onAccentChange,
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = ModernIcons.Bell,
                            title = "Notifications",
                            subtitle = "Filter status and alerts",
                            onClick = onNotificationsClick,
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = ModernIcons.Database,
                            title = "Data & privacy",
                            subtitle = "All data stays on your device",
                            onClick = onDataClick,
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = ModernIcons.Info,
                            title = "About Blocker",
                            subtitle = "v${BuildConfig.VERSION_NAME}",
                            onClick = onAboutClick,
                        )
                    }
                }
            }
        }

        // ChatGPT-style top fade scrim below the status bar when scrolled.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .align(Alignment.TopCenter)
                .graphicsLayer { alpha = fadeAlpha }
                .background(
                    Brush.verticalGradient(
                        0.0f to scheme.background,
                        0.55f to scheme.background.copy(alpha = 0.85f),
                        1.0f to Color.Transparent,
                    )
                ),
        )
    }
}

@Composable
private fun AccentPickerRow(
    selectedKey: String,
    onSelect: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val selected = AccentPreset.fromKey(selectedKey)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = "Accent color",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface,
            )
            Text(
                text = selected.label,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            AccentPreset.entries.forEach { preset ->
                val isSelected = preset.key == selected.key
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onSelect(preset.key) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(preset.base)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color.White else scheme.outline.copy(alpha = 0.5f),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CinematicThemeToggle(
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(120),
        label = "cinematicPress",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (darkTheme) 34.dp else 0.dp,
        animationSpec = spring(stiffness = 300f, dampingRatio = 0.56f),
        label = "cinematicOffset",
    )

    var burstId by remember { mutableIntStateOf(0) }
    val p0 = remember { Animatable(0f) }
    val p1 = remember { Animatable(0f) }
    val p2 = remember { Animatable(0f) }
    LaunchedEffect(burstId) {
        if (burstId > 0) {
            listOf(p0, p1, p2).forEachIndexed { i, anim ->
                launch {
                    anim.snapTo(0f)
                    delay(i * 90L)
                    anim.animateTo(1f, animationSpec = tween(durationMillis = if (darkTheme) 500 else 600 + i * 100))
                }
            }
        }
    }

    val trackBrush = if (darkTheme) {
        Brush.radialGradient(
            colors = listOf(Color(0xFF131813), Color(0xFF090C09), Color(0xFF030403)),
            center = Offset(18f, 10f),
            radius = 180f,
        )
    } else {
        Brush.radialGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFF1F5EE), Color(0xFFDCE5D6)),
            center = Offset(18f, 10f),
            radius = 180f,
        )
    }
    val trackBorder = if (darkTheme) Color(0xFF232C23) else Color(0xFFC5D4BC)
    val thumbBrush = if (darkTheme) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF202820), Color(0xFF141A14), Color(0xFF0B0E0B)),
            start = Offset.Zero,
            end = Offset(90f, 90f),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFFAFCF8), Color(0xFFF0F5EC)),
            start = Offset.Zero,
            end = Offset(90f, 90f),
        )
    }
    val thumbBorder = if (darkTheme) Color(0x59A8F04F) else Color(0xFF4C8A16).copy(alpha = 0.35f)

    Box(
        modifier = Modifier
            .width(76.dp)
            .height(42.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(if (darkTheme) 6.dp else 4.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(trackBrush)
            .border(1.5.dp, trackBorder, RoundedCornerShape(50))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                burstId++
                onDarkThemeChange(!darkTheme)
            }
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Inner groove / glossy highlight
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(
                        if (darkTheme) {
                            listOf(Color(0x1FA8F04F), Color.Transparent, Color(0x55000000))
                        } else {
                            listOf(Color(0xCCFFFFFF), Color.Transparent, Color(0x224C8A16))
                        },
                    ),
                ),
        )

        // Background Sun & Moon icons
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = ModernIcons.Sun,
                contentDescription = "Light mode",
                tint = if (darkTheme) Color(0xFF6B796B) else Color(0xFF4C8A16),
                modifier = Modifier.size(16.dp),
            )
            Icon(
                imageVector = ModernIcons.Appearance,
                contentDescription = "Dark mode",
                tint = if (darkTheme) Color(0xFFA8F04F) else Color(0xFF4E5C4E),
                modifier = Modifier.size(16.dp),
            )
        }

        // Circular Thumb with bouncy spring + 3-layer particle burst
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(34.dp)
                .shadow(if (darkTheme) 8.dp else 5.dp, CircleShape)
                .clip(CircleShape)
                .background(thumbBrush)
                .border(1.5.dp, thumbBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            // Glossy shine overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x33FFFFFF), Color.Transparent, Color(0x26000000)),
                        ),
                    ),
            )

            // 3-layer expanding particle bursts
            val particleColor = if (darkTheme) Color(0xFFA8F04F) else Color(0xFF6AB82A)
            listOf(p0, p1, p2).forEach { anim ->
                val v = anim.value
                if (v > 0f && v < 1f) {
                    val alpha = if (v < 0.35f) v / 0.35f else (1f - v) / 0.65f
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .graphicsLayer {
                                val s = v * (if (darkTheme) 4.2f else 5.0f)
                                scaleX = s
                                scaleY = s
                                this.alpha = alpha * 0.65f
                            }
                            .background(
                                Brush.radialGradient(
                                    listOf(particleColor, Color.Transparent),
                                ),
                                CircleShape,
                            ),
                    )
                }
            }

            Icon(
                imageVector = if (darkTheme) ModernIcons.Appearance else ModernIcons.Sun,
                contentDescription = null,
                tint = if (darkTheme) Color(0xFFA8F04F) else Color(0xFF4C8A16),
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.72f),
                spotColor = Color.Black.copy(alpha = 0.72f),
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 60.dp, end = 18.dp)
            .height(0.5.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)),
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    valueTint: Color = MaterialTheme.colorScheme.primary,
    showChevron: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shapeClickable(RoundedCornerShape(12.dp), onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(26.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            trailing()
            if (showChevron) Spacer(Modifier.width(4.dp))
        } else if (value != null) {
            ValuePill(text = value, tint = valueTint)
            if (showChevron) Spacer(Modifier.width(4.dp))
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun StatusGlowDot(active: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val dotColor = if (active) scheme.primary else scheme.error
    Box(
        modifier = Modifier.size(22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(dotColor.copy(alpha = 0.45f), Color.Transparent),
                    ),
                    CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .size(10.dp)
                .shadow(4.dp, CircleShape, ambientColor = dotColor, spotColor = dotColor)
                .clip(CircleShape)
                .background(dotColor),
        )
    }
}
