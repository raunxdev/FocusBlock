package com.focusblock.ui

import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.focusblock.ui.theme.LocalAccentPreset
import com.focusblock.ui.theme.LocalIsDarkTheme
import com.focusblock.ui.theme.greenGradientBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun ScreenTitle(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(start = 9.dp, end = 9.dp, top = 8.dp, bottom = 4.dp)) {
        Text(
            text = title,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 9.dp, end = 9.dp, top = 16.dp, bottom = 8.dp),
    )
}

@Composable
fun ModernSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val trackColor by animateColorAsState(
        targetValue = if (checked) scheme.primary else scheme.surfaceVariant,
        animationSpec = tween(220),
        label = "switchTrack",
    )
    val thumbColor by animateColorAsState(
        targetValue = Color(0xFFFAFAFA),
        animationSpec = tween(220),
        label = "switchThumb",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "switchOffset",
    )
    Box(
        modifier = modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}

private val BouncyEase = CubicBezierEasing(0.68f, -0.55f, 0.265f, 1.55f)

@Composable
fun PremiumToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val trackColor by animateColorAsState(
        targetValue = if (checked) scheme.primary else scheme.surfaceVariant,
        animationSpec = tween(420),
        label = "premiumTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 28.dp else 4.dp,
        animationSpec = tween(durationMillis = 480, easing = BouncyEase),
        label = "premiumOffset",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = tween(150),
        label = "premiumPress",
    )
    val dotSize by animateDpAsState(
        targetValue = if (checked) 8.dp else 6.dp,
        animationSpec = tween(420),
        label = "premiumDotSize",
    )
    val dotColor by animateColorAsState(
        targetValue = if (checked) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.45f),
        animationSpec = tween(420),
        label = "premiumDotColor",
    )

    val pingProgress = remember { Animatable(1f) }
    LaunchedEffect(checked) {
        if (checked) {
            pingProgress.snapTo(0f)
            pingProgress.animateTo(1f, animationSpec = tween(650))
        }
    }

    val darkTheme = LocalIsDarkTheme.current
    Box(
        modifier = modifier
            .size(width = 56.dp, height = 32.dp)
            .then(
                if (checked) Modifier.shadow(6.dp, RoundedCornerShape(50), ambientColor = scheme.primary, spotColor = scheme.primary)
                else Modifier
            )
            .clip(RoundedCornerShape(50))
            .then(
                if (checked) Modifier.background(greenGradientBrush(darkTheme))
                else Modifier.background(trackColor),
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Subtle inner top sheen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(50))
                .background(
                    if (checked) {
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                        )
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    },
                ),
        )

        // Thumb + inner shine + status dot + toggle ping
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                },
            contentAlignment = Alignment.Center,
        ) {
            if (pingProgress.value < 1f) {
                val p = pingProgress.value
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = 1f + p * 0.55f
                            scaleX = s
                            scaleY = s
                            alpha = (1f - p) * 0.35f
                        }
                        .clip(CircleShape)
                        .background(Color.White),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color(0xFFFAFAFA)),
                contentAlignment = Alignment.Center,
            ) {
                // Thumb inner shine
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White, Color(0xFFE2E6DF).copy(alpha = 0.45f)),
                            ),
                        ),
                )
                // Status indicator dot
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
        }
    }
}

@Composable
fun IconChip(
    icon: ImageVector,
    tint: Color,
    size: Dp = 38.dp,
    background: Color = tint.copy(alpha = 0.16f),
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(11.dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.56f),
        )
    }
}

@Composable
fun ValuePill(text: String, tint: Color = MaterialTheme.colorScheme.primary) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
        )
    }
}

@Composable
fun BadgeChip(text: String, tint: Color, size: Dp = 38.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(11.dp))
            .background(tint.copy(alpha = 0.20f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = tint,
        )
    }
}

@Composable
fun ToggleCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    leading: (@Composable () -> Unit)? = null,
) {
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
            )
            .shapeClickable(shape, role = Role.Switch) { onCheckedChange(!checked) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            GlassToggle(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
fun GlassToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val darkTheme = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val trackWidth = 58.dp
    val trackHeight = 32.dp
    val knobWidth = 33.dp
    val knobHeight = 26.dp
    val knobMargin = 3.dp
    val maxTravelPx = with(density) { (trackWidth - knobWidth - knobMargin * 2).toPx() }

    val knobX = remember { Animatable(if (checked) maxTravelPx else 0f) }
    var isDragging by remember { mutableStateOf(false) }
    var totalDrag by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(checked) {
        if (!isDragging) {
            knobX.animateTo(
                targetValue = if (checked) maxTravelPx else 0f,
                animationSpec = spring(stiffness = 750f, dampingRatio = 0.72f),
            )
        }
    }

    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            scheme.primary
        } else {
            if (darkTheme) Color(0xFF2D332D) else Color(0xFFE2E6DF)
        },
        animationSpec = tween(200),
        label = "glassTrack",
    )
    val knobScale by animateFloatAsState(
        targetValue = if (isDragging) 1.18f else 1f,
        animationSpec = tween(110),
        label = "glassScale",
    )

    Box(
        modifier = modifier
            .size(width = trackWidth, height = trackHeight)
            .pointerInput(checked, maxTravelPx) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        totalDrag = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount
                        scope.launch {
                            knobX.snapTo((knobX.value + dragAmount).coerceIn(0f, maxTravelPx))
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        val next = if (kotlin.math.abs(totalDrag) > 12f) {
                            totalDrag > 0f
                        } else {
                            knobX.value > maxTravelPx / 2f
                        }
                        if (next != checked) onCheckedChange(next)
                        scope.launch {
                            knobX.animateTo(
                                targetValue = if (next) maxTravelPx else 0f,
                                animationSpec = spring(stiffness = 750f, dampingRatio = 0.72f),
                            )
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        scope.launch {
                            knobX.animateTo(
                                targetValue = if (checked) maxTravelPx else 0f,
                                animationSpec = spring(stiffness = 750f, dampingRatio = 0.72f),
                            )
                        }
                    },
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Track
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(50))
                .then(
                    if (checked) Modifier.background(greenGradientBrush(darkTheme))
                    else Modifier.background(trackColor),
                ),
        ) {
            // Subtle inner glass top rim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x26FFFFFF), Color.Transparent),
                        ),
                    ),
            )
        }

        // Liquid glass pill knob
        Box(
            modifier = Modifier
                .padding(start = knobMargin)
                .offset { IntOffset(knobX.value.roundToInt(), 0) }
                .size(width = knobWidth, height = knobHeight)
                .graphicsLayer {
                    scaleX = knobScale
                    scaleY = knobScale
                }
                .shadow(if (isDragging) 8.dp else 3.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(
                    if (isDragging) Color.White.copy(alpha = 0.28f) else Color(0xFFFAFAFA),
                )
                .then(
                    if (isDragging) Modifier.border(0.8.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(50))
                    else Modifier
                ),
        ) {
            // Top curved highlight
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(knobHeight / 2)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                        ),
                    ),
            )
            // Bottom subtle depth
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(knobHeight / 3)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.06f)),
                        ),
                    ),
            )
        }
    }
}

@Composable
fun NavCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    valueTint: Color = MaterialTheme.colorScheme.primary,
    showChevron: Boolean = true,
    plainIcon: Boolean = false,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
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
            )
            .then(if (enabled) Modifier.shapeClickable(shape, onClick = onClick) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (plainIcon) 18.dp else 14.dp,
                    vertical = if (plainIcon) 16.dp else 13.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (plainIcon) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(16.dp))
            } else {
                IconChip(
                    icon = icon,
                    tint = MaterialTheme.colorScheme.onSurface,
                    background = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f),
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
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
            } else {
                if (value != null) {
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
    }
}

@Composable
fun StatTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    iconTint: Color? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        shape = shape,
        modifier = modifier.shadow(
            elevation = 8.dp,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.72f),
            spotColor = Color.Black.copy(alpha = 0.72f),
        ),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = if (accent) scheme.primary else scheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint ?: if (accent) scheme.primary else scheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
fun ChipRow(text: String, onRemove: () -> Unit) {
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Remove",
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
fun EmptyHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 4.dp),
    )
}

private val appIconCache = LruCache<String, ImageBitmap>(120)

@Composable
fun AppIcon(packageName: String, size: Dp = 40.dp) {
    val context = LocalContext.current
    val cached = remember(packageName) { appIconCache.get(packageName) }
    val image by produceState(initialValue = cached, key1 = packageName) {
        if (value != null) return@produceState
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager
                    .getApplicationIcon(packageName)
                    .toBitmap(96, 96)
                    .asImageBitmap()
            }.getOrNull()
        }
        if (decoded != null) {
            appIconCache.put(packageName, decoded)
            value = decoded
        }
    }
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(11.dp)),
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
    }
}

@Composable
fun AppCardRow(
    packageName: String,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val baseModifier = Modifier
        .fillMaxWidth()
        .shadow(
            elevation = 8.dp,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.72f),
            spotColor = Color.Black.copy(alpha = 0.72f),
        )
    val cardModifier = if (onClick != null) {
        baseModifier.shapeClickable(shape, onClick = onClick)
    } else {
        baseModifier
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = shape,
        modifier = cardModifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(packageName)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            trailing()
        }
    }
}

@Composable
fun RowSpacer(height: Dp = 10.dp) {
    Spacer(Modifier.height(height))
}

@Composable
fun InlineRow(verticalAlignment: Alignment.Vertical = Alignment.CenterVertically, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = verticalAlignment,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) { content() }
}

/**
 * Phone-optimized search bar inspired by Spectrum UI's BeamSearch:
 * quiet rounded surface when idle, and a traveling neon beam along the bottom edge while focused.
 */
@Composable
fun BeamSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "Search…",
    modifier: Modifier = Modifier,
    alwaysOn: Boolean = false,
    onSubmit: ((String) -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    BeamTextFieldContainer(
        modifier = modifier,
        alwaysOn = alwaysOn,
        leading = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = scheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
        },
        trailing = if (value.isNotEmpty()) {
            {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(scheme.onSurface.copy(alpha = 0.08f))
                        .clickable { onValueChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        } else null,
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        imeAction = ImeAction.Search,
        onImeAction = {
            focusManager.clearFocus()
            onSubmit?.invoke(value)
        },
    )
}

/**
 * Phone-optimized text input bar sharing the traveling bottom-edge beam style.
 */
@Composable
fun BeamInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    onSubmit: (() -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    BeamTextFieldContainer(
        modifier = modifier,
        alwaysOn = false,
        leading = null,
        trailing = trailing,
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        imeAction = ImeAction.Done,
        onImeAction = {
            focusManager.clearFocus()
            onSubmit?.invoke()
        },
    )
}

@Composable
private fun BeamTextFieldContainer(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    alwaysOn: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = scheme.onSurface.copy(alpha = if (focused) 0.14f else 0.08f),
        animationSpec = tween(180),
        label = "beamBorder",
    )
    val beamAlpha by animateFloatAsState(
        targetValue = if (alwaysOn || focused) 1f else 0f,
        animationSpec = tween(260),
        label = "beamAlpha",
    )
    val infinite = rememberInfiniteTransition(label = "beamTravel")
    val beamProgress by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "beamProgress",
    )

    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(shape)
            .background(scheme.background)
            .border(1.dp, borderColor, shape)
            .drawWithContent {
                drawContent()
                if (beamAlpha > 0.01f) {
                    val beamWidth = size.width * 0.48f
                    val centerX = beamProgress * size.width
                    val startX = centerX - beamWidth / 2f
                    val endX = centerX + beamWidth / 2f
                    val beamBrush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.25f to Color(0xFF80A900).copy(alpha = 0.85f * beamAlpha),
                            0.50f to Color.White.copy(alpha = 0.90f * beamAlpha),
                            0.75f to Color(0xFF009D7B).copy(alpha = 0.90f * beamAlpha),
                            1.0f to Color.Transparent,
                        ),
                        startX = startX,
                        endX = endX,
                    )
                    val glowBrush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.35f to Color(0xFF80A900).copy(alpha = 0.22f * beamAlpha),
                            0.65f to Color(0xFF009D7B).copy(alpha = 0.22f * beamAlpha),
                            1.0f to Color.Transparent,
                        ),
                        startX = startX,
                        endX = endX,
                    )
                    val glowH = 7.dp.toPx()
                    val lineH = 2.dp.toPx()
                    drawRect(
                        brush = glowBrush,
                        topLeft = Offset(0f, size.height - glowH),
                        size = Size(size.width, glowH),
                    )
                    drawRect(
                        brush = beamBrush,
                        topLeft = Offset(0f, size.height - lineH),
                        size = Size(size.width, lineH),
                    )
                }
            }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) leading()
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        color = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = scheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    cursorBrush = SolidColor(scheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = imeAction),
                    keyboardActions = KeyboardActions(
                        onSearch = { onImeAction() },
                        onDone = { onImeAction() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                )
            }
            if (trailing != null) trailing()
        }
    }
}

/**
 * Port of 21st.dev @smammar/anti-metal-button optimized for mobile touch:
 * metallic dark/light pill with a lime accent slab on the left featuring a
 * cascading dot-wave chevron animation that expands smoothly when pressed.
 */
@Composable
fun AntiMetalButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val darkTheme = LocalIsDarkTheme.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = tween(120),
        label = "antiMetalScale",
    )
    val slabExpand by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = tween(200),
        label = "antiMetalSlab",
    )
    val saveSweep = remember { Animatable(0f) }
    var isSweeping by remember { mutableStateOf(false) }

    val infinite = rememberInfiniteTransition(label = "antiMetalWave")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhase",
    )

    val outerBrush = if (darkTheme) {
        Brush.verticalGradient(listOf(Color(0xFF141614), Color(0xFF080908)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEDEDED)))
    }
    val borderColor = if (darkTheme) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f)
    val labelColor = if (darkTheme) Color.White else Color(0xFF0A0A0A)
    val accentBrush = Brush.verticalGradient(listOf(Color(0xFFD6F54A), Color(0xFFC5EA2C)))
    val dotColor = Color(0xFF0F0F0F)
    val shape = RoundedCornerShape(14.dp)
    val effectiveExpand = maxOf(slabExpand, saveSweep.value)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                alpha = if (enabled) 1f else 0.45f
            }
            .shadow(
                elevation = if (darkTheme) 6.dp else 4.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.35f),
            )
            .clip(shape)
            .background(outerBrush)
            .border(0.8.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled && !isSweeping,
                role = Role.Button,
                onClick = {
                    scope.launch {
                        isSweeping = true
                        try {
                            saveSweep.snapTo(0f)
                            saveSweep.animateTo(1f, animationSpec = tween(320))
                            saveSweep.animateTo(0f, animationSpec = tween(320))
                            onClick()
                        } finally {
                            isSweeping = false
                        }
                    }
                },
            ),
    ) {
        // Label centered across the full button
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = labelColor,
            )
        }

        // Left lime accent slab with cascading dot-wave chevrons
        BoxWithConstraintsFallback(
            slabExpand = effectiveExpand,
            accentBrush = accentBrush,
            dotColor = dotColor,
            wavePhase = wavePhase,
        )
    }
}

@Composable
private fun BoxWithConstraintsFallback(
    slabExpand: Float,
    accentBrush: Brush,
    dotColor: Color,
    wavePhase: Float,
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .clip(RoundedCornerShape(10.dp)),
    ) {
        val baseWidth = 38.dp.toPx().coerceAtMost(size.width)
        val slabWidth = baseWidth + (size.width - baseWidth) * slabExpand
        drawRoundRect(
            brush = accentBrush,
            topLeft = Offset.Zero,
            size = Size(slabWidth, size.height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        )
        // Subtle inner top highlight on the accent slab
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(4.dp.toPx(), 1.dp.toPx()),
            end = Offset((slabWidth - 4.dp.toPx()).coerceAtLeast(4.dp.toPx()), 1.dp.toPx()),
            strokeWidth = 1.dp.toPx(),
        )

        // Cascading double-chevron dot groups inside the slab
        val dots = listOf(
            Triple(2f, 2f, 0f),
            Triple(5f, 5f, 0.05f),
            Triple(8f, 8f, 0.10f),
            Triple(5f, 11f, 0.15f),
            Triple(2f, 14f, 0.20f),
            Triple(6f, 2f, 0.05f),
            Triple(9f, 5f, 0.10f),
            Triple(12f, 8f, 0.15f),
            Triple(9f, 11f, 0.20f),
            Triple(6f, 14f, 0.25f),
        )
        val chevronW = 14.dp.toPx()
        val chevronH = 16.dp.toPx()
        val originY = (size.height - chevronH) / 2f
        val startX = 12.dp.toPx()
        val stepX = chevronW + 10.dp.toPx()
        val groupCount = if (slabExpand > 0.15f) 5 else 1

        for (g in 0 until groupCount) {
            val gx = startX + g * stepX
            if (gx + chevronW > slabWidth - 4.dp.toPx()) break
            val baseDelay = g * 0.12f
            for ((cx, cy, d) in dots) {
                val p = ((wavePhase - (baseDelay + d)) % 1f + 1f) % 1f
                val pulse = when {
                    p < 0.35f -> p / 0.35f
                    p < 0.70f -> 1f - (p - 0.35f) / 0.35f
                    else -> 0f
                }
                val alpha = 0.28f + 0.72f * pulse
                val radius = (0.95f + 0.2f * pulse).dp.toPx()
                drawCircle(
                    color = dotColor.copy(alpha = alpha),
                    radius = radius,
                    center = Offset(gx + (cx / 14f) * chevronW, originY + (cy / 16f) * chevronH),
                )
            }
        }
    }
}

/**
 * Compact 50dp rounded-square paperclip button for CSV upload, matching the BeamInputBar height.
 */
@Composable
fun CsvPaperclipButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .size(50.dp)
            .clip(shape)
            .background(scheme.background)
            .border(1.dp, scheme.onSurface.copy(alpha = 0.08f), shape)
            .shapeClickable(shape, pressedScale = 0.94f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            val color = Color.White
            val w = size.width
            val h = size.height
            val path = androidx.compose.ui.graphics.Path().apply {
                // Vertical paperclip matching user's reference icon
                moveTo(w * 0.32f, h * 0.34f)
                lineTo(w * 0.32f, h * 0.68f)
                cubicTo(w * 0.32f, h * 0.90f, w * 0.72f, h * 0.90f, w * 0.72f, h * 0.68f)
                lineTo(w * 0.72f, h * 0.26f)
                cubicTo(w * 0.72f, h * 0.08f, w * 0.42f, h * 0.08f, w * 0.42f, h * 0.26f)
                lineTo(w * 0.42f, h * 0.64f)
                cubicTo(w * 0.42f, h * 0.76f, w * 0.58f, h * 0.76f, w * 0.58f, h * 0.64f)
                lineTo(w * 0.58f, h * 0.30f)
            }
            drawPath(path = path, color = color, style = stroke)
        }
    }
}

/**
 * Soft-surface text input inspired by 21st.dev Primitive Input (id 27356).
 * Subtle focus lift + animated green focus border, replacing boxy OutlinedTextField.
 */
@Composable
fun PrimitiveInputField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val scheme = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) scheme.primary else scheme.onSurface.copy(alpha = 0.09f),
        animationSpec = tween(180),
        label = "primInputBorder",
    )
    val elevation by animateDpAsState(
        targetValue = if (focused) 8.dp else 4.dp,
        animationSpec = tween(180),
        label = "primInputElev",
    )
    val shape = RoundedCornerShape(14.dp)

    Column(modifier = modifier) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (focused) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(scheme.surface)
                .border(
                    width = if (focused) 1.4.dp else 0.8.dp,
                    color = borderColor,
                    shape = shape,
                )
                .padding(horizontal = 16.dp, vertical = if (singleLine) 14.dp else 13.dp),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }
    }
}

/**
 * Minimal labeled slider with live tabular numeric readout inspired by 21st.dev Slider (id 34775).
 */
@Composable
fun ReadoutSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    readoutText: String,
    modifier: Modifier = Modifier,
    showTicks: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var dragging by remember { mutableStateOf(false) }
    val isDark = LocalIsDarkTheme.current
    val accent = LocalAccentPreset.current
    val thumbRadius by animateDpAsState(
        targetValue = if (dragging) 10.dp else 8.dp,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.72f),
        label = "sliderThumb",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val thumbPad = 12.dp
        val density = LocalDensity.current
        val thumbPadPx = with(density) { thumbPad.toPx() }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
                .pointerInput(valueRange, thumbPadPx) {
                    detectTapGestures { offset ->
                        val usable = (size.width - thumbPadPx * 2f).coerceAtLeast(1f)
                        val f = ((offset.x - thumbPadPx) / usable).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + f * span)
                    }
                }
                .pointerInput(valueRange, thumbPadPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val usable = (size.width - thumbPadPx * 2f).coerceAtLeast(1f)
                            val f = ((change.position.x - thumbPadPx) / usable).coerceIn(0f, 1f)
                            onValueChange(valueRange.start + f * span)
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp),
            ) {
                val trackH = 5.dp.toPx()
                val cy = size.height / 2f
                val startX = thumbPad.toPx()
                val endX = (size.width - startX).coerceAtLeast(startX)
                val activeW = startX + fraction * (endX - startX)
                // Inactive track
                drawLine(
                    color = scheme.onSurface.copy(alpha = 0.14f),
                    start = Offset(startX, cy),
                    end = Offset(endX, cy),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )
                // Active track
                val activeBrush = greenGradientBrush(
                    darkTheme = isDark,
                    accent = accent,
                )
                drawLine(
                    brush = activeBrush,
                    start = Offset(startX, cy),
                    end = Offset(activeW, cy),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )
                // Optional subtle step tick dots (Fishy RangeSlider style)
                if (showTicks) {
                    val tickCount = 6
                    for (t in 0..tickCount) {
                        val tx = startX + (t.toFloat() / tickCount) * (endX - startX)
                        drawCircle(
                            color = if (tx <= activeW) Color.Black.copy(alpha = 0.25f) else scheme.onSurface.copy(alpha = 0.22f),
                            radius = 1.5.dp.toPx(),
                            center = Offset(tx, cy),
                        )
                    }
                }
                // Thumb halo when dragging
                val r = thumbRadius.toPx()
                if (dragging) {
                    drawCircle(
                        color = scheme.primary.copy(alpha = 0.22f),
                        radius = r * 1.75f,
                        center = Offset(activeW, cy),
                    )
                }
                // Thumb fill + crisp ring
                drawCircle(
                    color = Color.White,
                    radius = r,
                    center = Offset(activeW, cy),
                )
                drawCircle(
                    color = scheme.primary,
                    radius = r,
                    center = Offset(activeW, cy),
                    style = Stroke(width = 2.5.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier.height(30.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = readoutText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFeatureSettings = "tnum",
                    lineHeight = 16.sp,
                ),
                fontWeight = FontWeight.SemiBold,
                color = scheme.primary,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                modifier = Modifier.width(42.dp),
            )
        }
    }
}

/**
 * Tactile 3D raised green button inspired by the Fishy "Load My Games" button:
 * bright lime-to-olive gradient face, crisp white bold text with subtle shadow,
 * solid darker bottom lip, and springy downward press motion.
 */
@Composable
fun Tactile3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 50.dp,
    cornerRadius: Dp = 11.dp,
    lipHeight: Dp = 4.dp,
    fontSize: androidx.compose.ui.unit.TextUnit = 15.sp,
    horizontalPadding: Dp = 18.dp,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && enabled) lipHeight - 0.5.dp else 0.dp,
        animationSpec = tween(durationMillis = 60),
        label = "tactile3dPress",
    )
    val accent = LocalAccentPreset.current
    val shape = RoundedCornerShape(cornerRadius)
    val lipColor = if (enabled) accent.lip else Color(0xFF2B2F2B)
    val faceBrush = if (enabled) {
        Brush.verticalGradient(
            colors = listOf(accent.light, accent.dark),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF464B46), Color(0xFF3A3F3A)),
        )
    }
    val topHighlight = if (enabled) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f)
    val contentColor = if (enabled) Color.White else Color.White.copy(alpha = 0.55f)

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(lipColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = lipHeight)
                .offset(y = pressOffset)
                .clip(shape)
                .background(faceBrush)
                .drawWithContent {
                    drawContent()
                    // Subtle glossy top bevel highlight
                    drawLine(
                        color = topHighlight,
                        start = Offset(cornerRadius.toPx() * 0.5f, 1.dp.toPx()),
                        end = Offset(size.width - cornerRadius.toPx() * 0.5f, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                .padding(horizontal = horizontalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = text,
                    style = TextStyle(
                        color = contentColor,
                        fontSize = fontSize,
                        fontWeight = FontWeight.ExtraBold,
                        shadow = if (enabled) {
                            Shadow(
                                color = Color(0x45000000),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 2.5f,
                            )
                        } else null,
                    ),
                    maxLines = 1,
                )
                if (trailingContent != null) {
                    Spacer(Modifier.width(8.dp))
                    trailingContent()
                }
            }
        }
    }
}

/**
 * Chunky beveled secondary button inspired by Fishy's `cc-btn-secondary`:
 * pairs naturally beside [Tactile3DButton] for Cancel / Reset actions.
 */
@Composable
fun TactileSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    cornerRadius: Dp = 11.dp,
    lipHeight: Dp = 3.dp,
    fontSize: androidx.compose.ui.unit.TextUnit = 14.sp,
    horizontalPadding: Dp = 16.dp,
) {
    val isDark = LocalIsDarkTheme.current
    val accent = LocalAccentPreset.current
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (pressed) lipHeight - 0.5.dp else 0.dp,
        animationSpec = tween(durationMillis = 60),
        label = "tactileSecondaryPress",
    )
    val shape = RoundedCornerShape(cornerRadius)
    val lipColor = if (isDark) Color(0xFF0A0D0A) else Color(0xFFCBD4C5)
    val faceColor = if (isDark) Color(0xFF232923) else Color(0xFFEEF3EA)
    val topHighlight = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.65f)

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(lipColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = lipHeight)
                .offset(y = pressOffset)
                .clip(shape)
                .background(faceColor)
                .drawWithContent {
                    drawContent()
                    drawLine(
                        color = topHighlight,
                        start = Offset(cornerRadius.toPx() * 0.5f, 1.dp.toPx()),
                        end = Offset(size.width - cornerRadius.toPx() * 0.5f, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                .padding(horizontal = horizontalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                color = scheme.onSurface,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

/**
 * Spring pop-in scale animation inspired by Fishy's `badge-pop` keyframe.
 * Re-triggers smoothly whenever [triggerKey] changes.
 */
@Composable
fun rememberBadgePopScale(triggerKey: Any?): Float {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(triggerKey) {
        scale.snapTo(0.72f)
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.52f, stiffness = 520f),
        )
    }
    return scale.value
}
