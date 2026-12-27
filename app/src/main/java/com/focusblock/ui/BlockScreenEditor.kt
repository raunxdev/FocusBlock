package com.focusblock.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.zIndex
import com.focusblock.ui.theme.LocalIsDarkTheme
import com.focusblock.ui.theme.greenGradientBrush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusblock.data.BlockScreenConfig
import com.focusblock.data.BlockState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun BlockScreenEditor(
    state: BlockState,
    onBack: () -> Unit,
    onSave: (BlockScreenConfig) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val deviceRatio = (config.screenWidthDp.toFloat() / config.screenHeightDp.toFloat().coerceAtLeast(1f))
        .coerceIn(0.40f, 0.65f)

    var title by remember(state.blockTitle) { mutableStateOf(state.blockTitle) }
    var message by remember(state.blockMessage) { mutableStateOf(state.blockMessage) }
    var buttonText by remember(state.blockButtonText) { mutableStateOf(state.blockButtonText) }
    var randomQuotes by remember(state.randomQuotesEnabled) { mutableStateOf(state.randomQuotesEnabled) }
    var bgPath by remember(state.blockBackgroundPath) { mutableStateOf(state.blockBackgroundPath) }
    var bgDim by remember(state.blockBackgroundDim) { mutableFloatStateOf(state.blockBackgroundDim) }
    var goalEnabled by remember(state.blockGoalEnabled) { mutableStateOf(state.blockGoalEnabled) }
    var goalText by remember(state.blockGoalText) { mutableStateOf(state.blockGoalText) }
    var cardStyle by remember(state.blockCardStyle) { mutableStateOf(state.blockCardStyle) }
    var mindfulPause by remember(state.mindfulPauseEnabled) { mutableStateOf(state.mindfulPauseEnabled) }
    var hapticPulse by remember(state.hapticPulseEnabled) { mutableStateOf(state.hapticPulseEnabled) }
    var quoteCategory by remember(state.quoteCategory) { mutableStateOf(state.quoteCategory) }
    var customQuotes by remember(state.customQuotes) { mutableStateOf(state.customQuotes) }
    var newQuoteInput by remember { mutableStateOf("") }
    var minimalMode by remember(state.blockMinimalMode) { mutableStateOf(state.blockMinimalMode) }

    val previewQuote = remember(quoteCategory, customQuotes) {
        BlockState.quotesForSelection(quoteCategory, customQuotes).first()
    }
    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = bgPath) {
        value = if (bgPath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(bgPath!!)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
                }.getOrNull()
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val dest = File(context.filesDir, "block_bg.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                bgPath = dest.absolutePath
            }
        }
    }

    val hasUnsavedChanges =
        title != state.blockTitle ||
            message != state.blockMessage ||
            buttonText != state.blockButtonText ||
            randomQuotes != state.randomQuotesEnabled ||
            bgPath != state.blockBackgroundPath ||
            kotlin.math.abs(bgDim - state.blockBackgroundDim) > 0.005f ||
            goalEnabled != state.blockGoalEnabled ||
            goalText != state.blockGoalText ||
            cardStyle != state.blockCardStyle ||
            mindfulPause != state.mindfulPauseEnabled ||
            hapticPulse != state.hapticPulseEnabled ||
            quoteCategory != state.quoteCategory ||
            customQuotes != state.customQuotes ||
            minimalMode != state.blockMinimalMode

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (hasUnsavedChanges) 92.dp else 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            item {
                Text(
                    text = "Block screen",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onBackground,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                )
            }

            item { EditorSectionLabel("Preview") }

            item {
                // Realistic Android phone mockup frame inspired by 21st.dev Iphone Mockup (id 6474)
                val isDark = LocalIsDarkTheme.current
                val bezelColor = if (isDark) Color(0xFF1A1E1A) else Color(0xFF232623)
                val bezelStroke = if (isDark) scheme.onSurface.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.25f)
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .aspectRatio(deviceRatio)
                            .clip(RoundedCornerShape(30.dp))
                            .background(bezelColor)
                            .border(1.5.dp, bezelStroke, RoundedCornerShape(30.dp))
                            .padding(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(24.dp))
                                .background(scheme.background),
                        ) {
                            if (previewBitmap != null) {
                                Image(
                                    bitmap = previewBitmap!!,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(Color.Black.copy(alpha = bgDim.coerceIn(0.15f, 0.85f))),
                                )
                            }

                            // Top camera punch-hole dot
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 8.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.85f))
                                    .border(0.6.dp, scheme.onSurface.copy(alpha = 0.18f), CircleShape),
                            )

                            // Bottom gesture bar
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 7.dp)
                                    .width(52.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(scheme.onBackground.copy(alpha = 0.35f)),
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Spacer(Modifier.height(6.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(animationSpec = tween(220)),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = title.ifBlank { BlockState.DEFAULT_BLOCK_TITLE },
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onBackground,
                                    textAlign = TextAlign.Center,
                                )
                                AnimatedVisibility(
                                    visible = !minimalMode,
                                    enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                                    exit = fadeOut(tween(180)) + shrinkVertically(tween(180)),
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = "This site is restricted by your Blocker settings.",
                                            fontSize = 9.sp,
                                            lineHeight = 12.sp,
                                            color = scheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(scheme.surface.copy(alpha = 0.90f))
                                        .border(1.dp, scheme.onSurface.copy(alpha = 0.14f), RoundedCornerShape(50))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Language,
                                        contentDescription = null,
                                        tint = scheme.onSurface,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = "reddit.com",
                                        fontSize = 10.sp,
                                        color = scheme.onSurface,
                                    )
                                }
                                AnimatedVisibility(
                                    visible = goalEnabled && goalText.isNotBlank(),
                                    enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                                    exit = fadeOut(tween(180)) + shrinkVertically(tween(180)),
                                ) {
                                    Column {
                                        Spacer(Modifier.height(7.dp))
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(scheme.primary.copy(alpha = 0.14f))
                                                .border(1.dp, scheme.primary.copy(alpha = 0.35f), RoundedCornerShape(50))
                                                .padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Flag,
                                                contentDescription = null,
                                                tint = scheme.primary,
                                                modifier = Modifier.size(10.dp),
                                            )
                                            Text(
                                                text = "Goal: $goalText",
                                                fontSize = 8.5.sp,
                                                color = scheme.onBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                val quoteText = if (randomQuotes) {
                                    buildAnnotatedString {
                                        withStyle(SpanStyle(color = scheme.primary)) { append("“") }
                                        append(previewQuote.first)
                                        if (previewQuote.second.isNotEmpty()) {
                                            withStyle(SpanStyle(color = scheme.primary)) {
                                                append(previewQuote.second)
                                            }
                                        }
                                        withStyle(SpanStyle(color = scheme.primary)) { append("”") }
                                    }
                                } else {
                                    val msg = message.ifBlank { BlockState.DEFAULT_BLOCK_MESSAGE }
                                    val highlightPhrase = "hours of progress."
                                    buildAnnotatedString {
                                        withStyle(SpanStyle(color = scheme.primary)) { append("“") }
                                        if (msg.endsWith(highlightPhrase)) {
                                            append(msg.removeSuffix(highlightPhrase))
                                            withStyle(SpanStyle(color = scheme.primary)) {
                                                append(highlightPhrase)
                                            }
                                        } else {
                                            append(msg)
                                        }
                                        withStyle(SpanStyle(color = scheme.primary)) { append("”") }
                                    }
                                }
                                Text(
                                    text = quoteText,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onBackground,
                                    textAlign = TextAlign.Center,
                                )
                                AnimatedVisibility(
                                    visible = !minimalMode && cardStyle != BlockState.CARD_HIDDEN,
                                    enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                                    exit = fadeOut(tween(180)) + shrinkVertically(tween(180)),
                                ) {
                                    Column {
                                        Spacer(Modifier.height(14.dp))
                                        val isTodayWins = cardStyle == BlockState.CARD_TODAY_WINS
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(scheme.surface.copy(alpha = 0.90f))
                                                .border(1.dp, scheme.onSurface.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                                .padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = if (isTodayWins) Icons.Outlined.EmojiEvents else Icons.Outlined.EventAvailable,
                                                contentDescription = null,
                                                tint = scheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .height(26.dp)
                                                    .background(scheme.onSurface.copy(alpha = 0.14f)),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isTodayWins) "Today's Wins" else "Last Checkpoint",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = scheme.onSurface,
                                                )
                                                Text(
                                                    text = if (isTodayWins) "You stayed focused and blocked" else "You successfully blocked your urge on",
                                                    fontSize = 7.5.sp,
                                                    lineHeight = 10.sp,
                                                    color = scheme.onSurfaceVariant,
                                                )
                                                Text(
                                                    text = if (isTodayWins) "6 distractions · ~30m saved" else "Sat, 29 Nov at 11:00 PM",
                                                    fontSize = 8.sp,
                                                    color = scheme.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val previewBtnBg by animateColorAsState(
                                targetValue = if (mindfulPause) scheme.surface.copy(alpha = 0.92f) else scheme.primary,
                                animationSpec = tween(220),
                                label = "previewBtnBg",
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .background(previewBtnBg)
                                    .padding(vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (mindfulPause) {
                                    Text(
                                        text = "Take a breath… 5s",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurfaceVariant,
                                    )
                                } else {
                                    Text(
                                        text = buttonText.ifBlank { BlockState.DEFAULT_BLOCK_BUTTON },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = scheme.onPrimary,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            item { EditorSectionLabel("Customise") }

            // 1. Headline (first on screen)
            item {
                PrimitiveInputField(
                    value = title,
                    onValueChange = { title = it.take(32) },
                    label = "Headline",
                    placeholder = "Blocked",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // 2. Focus goal (below target chip, above quote)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    EditorToggleTile(
                        title = "Show focus goal",
                        subtitle = "Pin your personal reason on the block screen",
                        checked = goalEnabled,
                        onCheckedChange = { goalEnabled = it },
                    )
                    AnimatedVisibility(
                        visible = goalEnabled,
                        enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(180)) + shrinkVertically(tween(180)),
                    ) {
                        PrimitiveInputField(
                            value = goalText,
                            onValueChange = { goalText = it.take(80) },
                            label = "Your focus goal",
                            placeholder = "e.g. Finish exam prep by Friday",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // 3. Motivational quotes (middle of screen)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    EditorToggleTile(
                        title = "Random motivational quotes",
                        subtitle = if (randomQuotes) "Rotates a new focus quote each block" else "Uses your custom message below",
                        checked = randomQuotes,
                        onCheckedChange = { randomQuotes = it },
                    )

                    AnimatedVisibility(
                        visible = randomQuotes,
                        enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(180)) + shrinkVertically(tween(180)),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Quote category",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant,
                            )
                            // Single-row horizontal filter chips inspired by 21st.dev Chip Filter (id 44978)
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(BlockState.QUOTE_CATEGORIES) { cat ->
                                    val selected = quoteCategory == cat
                                    val isDark = LocalIsDarkTheme.current
                                    val chipText by animateColorAsState(
                                        targetValue = if (selected) scheme.onPrimary else scheme.onSurface,
                                        animationSpec = tween(180),
                                        label = "quoteCatText",
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .then(
                                                if (selected) Modifier.background(greenGradientBrush(darkTheme = isDark))
                                                else Modifier.background(scheme.surface),
                                            )
                                            .clickable { quoteCategory = cat }
                                            .padding(horizontal = 15.dp, vertical = 9.dp),
                                    ) {
                                        Text(
                                            text = cat,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = chipText,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PrimitiveInputField(
                                    value = newQuoteInput,
                                    onValueChange = { newQuoteInput = it.take(140) },
                                    label = "Add your own quote",
                                    placeholder = "Write a short reminder...",
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                val addShape = RoundedCornerShape(14.dp)
                                Box(
                                    modifier = Modifier
                                        .padding(top = 20.dp)
                                        .size(48.dp)
                                        .clip(addShape)
                                        .background(greenGradientBrush(darkTheme = LocalIsDarkTheme.current))
                                        .shapeClickable(addShape, pressedScale = 0.94f) {
                                            val q = newQuoteInput.trim()
                                            if (q.isNotEmpty() && q !in customQuotes) {
                                                customQuotes = customQuotes + q
                                                newQuoteInput = ""
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add custom quote",
                                        tint = scheme.onPrimary,
                                    )
                                }
                            }
                            AnimatedVisibility(
                                visible = customQuotes.isNotEmpty(),
                                enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                                exit = fadeOut(tween(180)) + shrinkVertically(tween(180)),
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    customQuotes.forEach { q ->
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(scheme.surface)
                                                .border(1.dp, scheme.onSurface.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                                .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = q,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = scheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Remove quote",
                                                tint = scheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { customQuotes = customQuotes - q },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !randomQuotes,
                        enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(180)) + shrinkVertically(tween(180)),
                    ) {
                        PrimitiveInputField(
                            value = message,
                            onValueChange = { message = it.take(160) },
                            label = "Custom message",
                            placeholder = "Enter a motivational message...",
                            singleLine = false,
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // 4. Info card (below quote on screen)
            item {
                AnimatedVisibility(
                    visible = !minimalMode,
                    enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(180)) + shrinkVertically(tween(180)),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Info card",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                        )
                        val options = listOf(
                            BlockState.CARD_CHECKPOINT to "Checkpoint",
                            BlockState.CARD_TODAY_WINS to "Today's Wins",
                            BlockState.CARD_HIDDEN to "Hidden",
                        )
                        val selectedIdx = options.indexOfFirst { it.first == cardStyle }.coerceAtLeast(0)
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(scheme.surface)
                                .padding(4.dp),
                        ) {
                            val tabWidth = maxWidth / options.size
                            val indicatorOffset by animateDpAsState(
                                targetValue = tabWidth * selectedIdx,
                                animationSpec = spring(stiffness = 480f, dampingRatio = 0.78f),
                                label = "cardStyleSlide",
                            )
                            Box(
                                modifier = Modifier
                                    .offset(x = indicatorOffset)
                                    .width(tabWidth)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(greenGradientBrush(darkTheme = LocalIsDarkTheme.current)),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                options.forEach { (key, label) ->
                                    val selected = cardStyle == key
                                    val segText by animateColorAsState(
                                        targetValue = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                                        animationSpec = tween(180),
                                        label = "cardStyleText",
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(50))
                                            .clickable { cardStyle = key },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = segText,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Action button (bottom of screen)
            item {
                PrimitiveInputField(
                    value = buttonText,
                    onValueChange = { buttonText = it.take(28) },
                    label = "Button text",
                    placeholder = "Stay on track",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                EditorToggleTile(
                    title = "Mindful pause (5s)",
                    subtitle = "5-second breathing countdown before leaving",
                    checked = mindfulPause,
                    onCheckedChange = { mindfulPause = it },
                )
            }

            // 6. Visuals & Feedback
            item {
                EditorToggleTile(
                    title = "Minimal mode",
                    subtitle = "Hide subtitle and info card for pure focus",
                    checked = minimalMode,
                    onCheckedChange = { minimalMode = it },
                )
            }

            item {
                EditorToggleTile(
                    title = "Haptic pulse",
                    subtitle = "Gentle vibration when a block triggers",
                    checked = hapticPulse,
                    onCheckedChange = { hapticPulse = it },
                )
            }

            item {
                // Dashed image upload dropzone inspired by 21st.dev File Dropzone (id 19201)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val dropShape = RoundedCornerShape(16.dp)
                    if (previewBitmap == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(dropShape)
                                .background(scheme.surface)
                                .shapeClickable(dropShape, pressedScale = 0.98f) {
                                    imagePicker.launch(arrayOf("image/*"))
                                },
                        ) {
                            val dashColor = scheme.onSurface.copy(alpha = 0.16f)
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val stroke = Stroke(
                                    width = 1.2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f),
                                )
                                drawRoundRect(
                                    color = dashColor,
                                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                    style = stroke,
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(scheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Image,
                                        contentDescription = null,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Add background image",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = scheme.onSurface,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Tap to pick a photo from your device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(dropShape)
                                .background(scheme.surface)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                bitmap = previewBitmap!!,
                                contentDescription = "Selected background",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Background image",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    text = "Dim: ${(bgDim * 100).toInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(scheme.background)
                                    .clickable { imagePicker.launch(arrayOf("image/*")) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = "Change",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurface,
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(scheme.error.copy(alpha = 0.12f))
                                    .clickable {
                                        runCatching { File(context.filesDir, "block_bg.jpg").delete() }
                                        bgPath = null
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Remove background image",
                                    tint = scheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    ) {
                        Text(
                            text = if (bgPath != null) "Background dim" else "Background dim (applies with image)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (bgPath != null) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.55f),
                        )
                        ReadoutSlider(
                            value = bgDim,
                            onValueChange = { bgDim = it },
                            valueRange = 0.15f..0.85f,
                            readoutText = "${(bgDim * 100).toInt()}%",
                        )
                    }
                }
            }

            // Subtle reset-to-defaults link at bottom of scroll list
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TextButton(
                        onClick = {
                            title = BlockState.DEFAULT_BLOCK_TITLE
                            message = BlockState.DEFAULT_BLOCK_MESSAGE
                            buttonText = BlockState.DEFAULT_BLOCK_BUTTON
                            randomQuotes = true
                            runCatching { File(context.filesDir, "block_bg.jpg").delete() }
                            bgPath = null
                            bgDim = BlockState.DEFAULT_BLOCK_BG_DIM
                            goalEnabled = false
                            goalText = ""
                            cardStyle = BlockState.CARD_CHECKPOINT
                            mindfulPause = false
                            hapticPulse = false
                            quoteCategory = BlockState.QUOTE_CAT_ALL
                            customQuotes = emptyList()
                            minimalMode = false
                            onSave(BlockScreenConfig())
                        },
                    ) {
                        Text(
                            text = "Reset to defaults",
                            color = scheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }

        // Floating unsaved changes action bar inspired by 21st.dev Unsaved changes (id 9576)
        AnimatedVisibility(
            visible = hasUnsavedChanges,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .zIndex(10f),
        ) {
            val barShape = RoundedCornerShape(50)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(barShape)
                    .background(scheme.surface)
                    .border(1.dp, scheme.onSurface.copy(alpha = 0.14f), barShape)
                    .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Unsaved changes",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(scheme.onSurface.copy(alpha = 0.08f))
                        .clickable {
                            title = state.blockTitle
                            message = state.blockMessage
                            buttonText = state.blockButtonText
                            randomQuotes = state.randomQuotesEnabled
                            bgPath = state.blockBackgroundPath
                            bgDim = state.blockBackgroundDim
                            goalEnabled = state.blockGoalEnabled
                            goalText = state.blockGoalText
                            cardStyle = state.blockCardStyle
                            mindfulPause = state.mindfulPauseEnabled
                            hapticPulse = state.hapticPulseEnabled
                            quoteCategory = state.quoteCategory
                            customQuotes = state.customQuotes
                            minimalMode = state.blockMinimalMode
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface,
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(greenGradientBrush(darkTheme = LocalIsDarkTheme.current))
                        .clickable {
                            onSave(
                                BlockScreenConfig(
                                    title = title,
                                    message = message,
                                    buttonText = buttonText,
                                    randomQuotesEnabled = randomQuotes,
                                    backgroundPath = bgPath,
                                    backgroundDim = bgDim,
                                    goalEnabled = goalEnabled,
                                    goalText = goalText,
                                    cardStyle = cardStyle,
                                    mindfulPauseEnabled = mindfulPause,
                                    hapticPulseEnabled = hapticPulse,
                                    quoteCategory = quoteCategory,
                                    customQuotes = customQuotes,
                                    minimalMode = minimalMode,
                                ),
                            )
                            onBack()
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
    )
}

@Composable
private fun EditorToggleTile(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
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
            .shapeClickable(shape) { onCheckedChange(!checked) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            GlassToggle(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}
