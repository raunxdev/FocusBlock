package com.focusblock

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusblock.data.BlockReason
import com.focusblock.data.BlockState
import com.focusblock.data.BlockStore
import com.focusblock.ui.theme.FocusBlockTheme
import com.focusblock.ui.theme.SystemBarAppearance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class BlockActivity : ComponentActivity() {

    companion object {
        const val EXTRA_PACKAGE = "com.focusblock.extra.BLOCKED_PACKAGE"
        const val EXTRA_BLOCKED_SITE = "com.focusblock.extra.BLOCKED_SITE"
        const val EXTRA_BLOCK_REASON = "com.focusblock.extra.BLOCK_REASON"

        @Volatile
        private var lastQuoteIndex: Int = -1
    }

    private var blockedSiteState by mutableStateOf(false)
    private var appLabelState by mutableStateOf<String?>(null)
    private var blockReasonState by mutableStateOf(BlockReason.APP)
    private var sessionSeedState by mutableIntStateOf(0)
    private var triggerIdState by mutableIntStateOf(0)
    private var openingEssentialApp = false
    private var isLockoutCurrentlyActive = false

    override fun onResume() {
        super.onResume()
        openingEssentialApp = false
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isLockoutCurrentlyActive && !openingEssentialApp) {
            val bringBack = Intent(this, BlockActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION,
                )
            }
            runCatching { startActivity(bringBack) }
        }
    }

    private fun applyIntent(intent: Intent?) {
        val blockedSite = intent?.getBooleanExtra(EXTRA_BLOCKED_SITE, false) ?: false
        val reason = intent?.getStringExtra(EXTRA_BLOCK_REASON)
            ?.let { runCatching { BlockReason.valueOf(it) }.getOrNull() }
            ?: if (blockedSite) BlockReason.CUSTOM_SITE else BlockReason.APP
        val appLabel = if (blockedSite) {
            null
        } else {
            intent?.getStringExtra(EXTRA_PACKAGE)?.let { pkg ->
                runCatching {
                    val info = packageManager.getApplicationInfo(pkg, 0)
                    packageManager.getApplicationLabel(info).toString()
                }.getOrNull()
            }
        }
        blockedSiteState = blockedSite
        appLabelState = appLabel
        blockReasonState = reason
        sessionSeedState = rememberRandomSeed()
        triggerIdState += 1
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        applyIntent(intent)

        setContent {
            val blockedSite = blockedSiteState
            val appLabel = appLabelState
            val blockReason = blockReasonState
            val sessionSeed = sessionSeedState
            val triggerId = triggerIdState

            val state by BlockStore.get(this).state.collectAsStateWithLifecycle(initialValue = BlockState())
            val darkTheme = when (state.themeMode) {
                BlockState.THEME_LIGHT -> false
                BlockState.THEME_SYSTEM -> isSystemInDarkTheme()
                else -> true
            }
            val quotes = remember(state.quoteCategory, state.customQuotes) {
                BlockState.quotesForSelection(state.quoteCategory, state.customQuotes)
            }
            val pickedQuote = remember(quotes, sessionSeed) {
                val idx = if (quotes.size > 1) {
                    var next = (sessionSeed and Int.MAX_VALUE) % quotes.size
                    if (next == lastQuoteIndex) next = (next + 1) % quotes.size
                    lastQuoteIndex = next
                    next
                } else 0
                quotes[idx]
            }
            val lastCheckpoint = formatLastCheckpoint(state.recentHistory)
            val todayAttempts = remember(state.dailyStats, state.hourlyStats) {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                state.dailyStats[today]?.first ?: state.hourlyStats.values.sumOf { it.first }
            }
            val haptic = LocalHapticFeedback.current
            LaunchedEffect(state.hapticPulseEnabled, triggerId) {
                if (state.hapticPulseEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
            var pauseRemaining by remember(state.mindfulPauseEnabled, triggerId) {
                mutableIntStateOf(if (state.mindfulPauseEnabled) 5 else 0)
            }
            LaunchedEffect(state.mindfulPauseEnabled, triggerId) {
                if (state.mindfulPauseEnabled) {
                    pauseRemaining = 5
                    while (pauseRemaining > 0) {
                        delay(1000L)
                        pauseRemaining -= 1
                    }
                } else {
                    pauseRemaining = 0
                }
            }

            var lockoutRemainingSeconds by remember(state.strictModeUntilMs, state.strictLockoutUntilMs, triggerId) {
                mutableIntStateOf(state.strictLockoutRemainingSeconds())
            }
            LaunchedEffect(state.strictModeUntilMs, state.strictLockoutUntilMs, triggerId) {
                while (true) {
                    val rem = state.strictLockoutRemainingSeconds()
                    lockoutRemainingSeconds = rem
                    isLockoutCurrentlyActive = rem > 0
                    if (rem <= 0) break
                    delay(1000L)
                }
            }
            val view = LocalView.current
            LaunchedEffect(lockoutRemainingSeconds > 0) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    if (lockoutRemainingSeconds > 0) {
                        view.post {
                            val w = view.width
                            val h = view.height
                            if (w > 0 && h > 0) {
                                view.systemGestureExclusionRects = listOf(Rect(0, 0, w, h))
                            }
                        }
                    } else {
                        view.systemGestureExclusionRects = emptyList()
                    }
                }
            }

            FocusBlockTheme(darkTheme = darkTheme) {
                SystemBarAppearance(darkTheme = darkTheme)
                BackHandler {
                    if (pauseRemaining == 0 && lockoutRemainingSeconds == 0) goHome()
                }
                BlockScreen(
                    appLabel = appLabel,
                    blockedSite = blockedSite,
                    blockReason = blockReason,
                    state = state,
                    quotePair = pickedQuote,
                    lastCheckpoint = lastCheckpoint,
                    todayAttempts = todayAttempts,
                    pauseRemaining = pauseRemaining,
                    lockoutRemainingSeconds = lockoutRemainingSeconds,
                    onOpenDialer = { openDialer() },
                    onOpenMessages = { openMessages() },
                    onGoHome = { goHome() },
                )
            }
        }
    }

    private fun openDialer() {
        openingEssentialApp = true
        runCatching {
            startActivity(
                Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    private fun openMessages() {
        openingEssentialApp = true
        val launched = runCatching {
            val smsApp = Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_APP_MESSAGING)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(smsApp)
        }.isSuccess
        if (!launched) {
            runCatching {
                startActivity(
                    Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    private fun rememberRandomSeed(): Int = Random.nextInt()

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(home) }
        finish()
    }
}

private fun formatLastCheckpoint(history: List<String>): String {
    val fmt = SimpleDateFormat("EEE, d MMM 'at' h:mm a", Locale.getDefault())
    val ts = history.getOrNull(1)?.substringBefore('|')?.toLongOrNull()
        ?: history.firstOrNull()?.substringBefore('|')?.toLongOrNull()
        ?: System.currentTimeMillis()
    return fmt.format(Date(ts))
}

private fun formatSavedMinutes(minutes: Int): String {
    if (minutes < 60) return "${minutes}m"
    val h = minutes / 60
    val m = minutes % 60
    return if (m == 0) "${h}h" else "${h}h ${m}m"
}

private fun formatLockoutCountdown(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val mins = s / 60
    val secs = s % 60
    return if (mins > 0) String.format(Locale.US, "%dm %02ds", mins, secs) else "${secs}s"
}

@Composable
private fun BlockScreen(
    appLabel: String?,
    blockedSite: Boolean,
    blockReason: BlockReason,
    state: BlockState,
    quotePair: Pair<String, String>,
    lastCheckpoint: String,
    todayAttempts: Int,
    pauseRemaining: Int,
    lockoutRemainingSeconds: Int,
    onOpenDialer: () -> Unit,
    onOpenMessages: () -> Unit,
    onGoHome: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val backgroundPath = state.blockBackgroundPath
    val bgBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = backgroundPath) {
        value = if (backgroundPath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(backgroundPath)
                    if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
                }.getOrNull()
            }
        }
    }

    val isAdultBlock = blockReason == BlockReason.ADULT
    val isLockoutBlock = blockReason == BlockReason.STRICT_LOCKOUT || lockoutRemainingSeconds > 0
    val accentColor = when (blockReason) {
        BlockReason.ADULT -> Color(0xFFEF4444)
        BlockReason.GAMBLING -> Color(0xFFEF4444)
        BlockReason.SOCIAL -> Color(0xFFA855F7)
        BlockReason.GAMING -> Color(0xFF3B82F6)
        else -> scheme.primary
    }
    val headlineText = when {
        isAdultBlock -> "Adult Content Blocked"
        isLockoutBlock -> "Phone Locked"
        else -> state.blockTitle.ifBlank { BlockState.DEFAULT_BLOCK_TITLE }
    }
    val subtitleText = when {
        isAdultBlock -> "Adult and NSFW content is restricted by your Blocker settings."
        isLockoutBlock -> "Strict Mode 7-minute cooldown is active. Calls & Messages stay available."
        blockReason == BlockReason.SOCIAL -> "Social media is restricted by your Blocker settings."
        blockReason == BlockReason.GAMING -> "Gaming is restricted by your Blocker settings."
        blockReason == BlockReason.GAMBLING -> "Betting and gambling content is restricted by your Blocker settings."
        blockedSite -> stringResource(R.string.block_site_subtitle)
        else -> stringResource(R.string.block_app_subtitle)
    }
    val targetLabel = when {
        isAdultBlock -> "18+ · Adult content"
        blockedSite -> stringResource(R.string.block_target_site)
        appLabel != null -> appLabel
        else -> stringResource(R.string.block_target_app)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background),
    ) {
        if (bgBitmap != null) {
            Image(
                bitmap = bgBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = state.blockBackgroundDim.coerceIn(0.15f, 0.85f))),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = headlineText,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                if (!state.blockMinimalMode) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isAdultBlock) accentColor.copy(alpha = 0.14f) else scheme.surface.copy(alpha = 0.90f))
                        .border(
                            1.dp,
                            if (isAdultBlock) accentColor.copy(alpha = 0.45f) else scheme.onSurface.copy(alpha = 0.14f),
                            RoundedCornerShape(50),
                        )
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (blockedSite) Icons.Filled.Language else Icons.Filled.Apps,
                        contentDescription = null,
                        tint = if (isAdultBlock) accentColor else scheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = targetLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (isAdultBlock) accentColor else scheme.onSurface,
                    )
                }

                if (state.blockGoalEnabled && state.blockGoalText.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(scheme.primary.copy(alpha = 0.14f))
                            .border(1.dp, scheme.primary.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.block_goal_prefix, state.blockGoalText),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onBackground,
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))

                val quoteText = remember(state.randomQuotesEnabled, quotePair, state.blockMessage, scheme.primary) {
                    if (state.randomQuotesEnabled) {
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = scheme.primary)) { append("“") }
                            append(quotePair.first)
                            if (quotePair.second.isNotEmpty()) {
                                withStyle(SpanStyle(color = scheme.primary)) {
                                    append(quotePair.second)
                                }
                            }
                            withStyle(SpanStyle(color = scheme.primary)) { append("”") }
                        }
                    } else {
                        val highlightPhrase = "hours of progress."
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = scheme.primary)) { append("“") }
                            if (state.blockMessage.endsWith(highlightPhrase)) {
                                append(state.blockMessage.removeSuffix(highlightPhrase))
                                withStyle(SpanStyle(color = scheme.primary)) {
                                    append(highlightPhrase)
                                }
                            } else {
                                append(state.blockMessage)
                            }
                            withStyle(SpanStyle(color = scheme.primary)) { append("”") }
                        }
                    }
                }

                Text(
                    text = quoteText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 26.sp,
                    color = scheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )

                if (!state.blockMinimalMode && state.blockCardStyle != BlockState.CARD_HIDDEN) {
                    Spacer(Modifier.height(30.dp))
                    val isTodayWins = state.blockCardStyle == BlockState.CARD_TODAY_WINS
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.surface.copy(alpha = 0.90f))
                            .border(1.dp, scheme.onSurface.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isTodayWins) Icons.Outlined.EmojiEvents else Icons.Outlined.EventAvailable,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(16.dp))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(44.dp)
                                .background(scheme.onSurface.copy(alpha = 0.14f)),
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (isTodayWins) {
                                Text(
                                    text = stringResource(R.string.block_card_todays_wins),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.block_card_todays_wins_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(2.dp))
                                val saved = formatSavedMinutes(todayAttempts * 5)
                                Text(
                                    text = if (todayAttempts > 0) {
                                        "$todayAttempts distractions · ~$saved saved"
                                    } else {
                                        "0 distractions so far · Keep going!"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.primary,
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.block_card_checkpoint),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.block_card_checkpoint_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = lastCheckpoint,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            val lockoutActive = lockoutRemainingSeconds > 0
            val buttonReady = pauseRemaining <= 0 && !lockoutActive
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (lockoutActive) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onOpenDialer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Call", color = scheme.onBackground, fontWeight = FontWeight.Medium)
                        }
                        OutlinedButton(
                            onClick = onOpenMessages,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Message,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Messages", color = scheme.onBackground, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                Button(
                    onClick = onGoHome,
                    enabled = buttonReady,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary,
                        disabledContainerColor = scheme.surface.copy(alpha = 0.90f),
                        disabledContentColor = scheme.onSurfaceVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    when {
                        lockoutActive -> {
                            Text(
                                text = "Phone locked · ${formatLockoutCountdown(lockoutRemainingSeconds)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        buttonReady -> {
                            Text(
                                text = state.blockButtonText.ifBlank { BlockState.DEFAULT_BLOCK_BUTTON },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        else -> {
                            Text(
                                text = stringResource(R.string.block_pause_countdown, pauseRemaining),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
