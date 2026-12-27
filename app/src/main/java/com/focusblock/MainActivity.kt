package com.focusblock

import android.Manifest
import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusblock.data.BlockState
import com.focusblock.data.StatsRange
import com.focusblock.service.AppBlockAccessibilityService
import com.focusblock.service.FocusBlockAdminReceiver
import com.focusblock.ui.AboutScreen
import com.focusblock.ui.AppsScreen
import com.focusblock.ui.BlockCategoriesScreen
import com.focusblock.ui.BlockKeywordsScreen
import com.focusblock.ui.BlockScreenEditor
import com.focusblock.ui.BlockWebsitesScreen
import com.focusblock.ui.HistoryScreen
import com.focusblock.ui.HomeScreen
import com.focusblock.ui.IconChip
import com.focusblock.ui.ModernIcons
import com.focusblock.ui.NotificationsScreen
import com.focusblock.ui.PinScreen
import com.focusblock.ui.SpecificBlockingScreen
import com.focusblock.ui.StrictScheduleScreen
import com.focusblock.ui.shapeClickable
import com.focusblock.ui.SettingsScreen
import com.focusblock.ui.StatisticsScreen
import com.focusblock.ui.VerifyPinDialog
import com.focusblock.ui.WebScreen
import com.focusblock.ui.theme.FocusBlockTheme
import com.focusblock.ui.theme.LocalIsDarkTheme
import com.focusblock.ui.theme.Palette
import com.focusblock.ui.theme.SystemBarAppearance
import com.focusblock.ui.theme.greenGradientBrush
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val darkTheme = when (state.themeMode) {
                BlockState.THEME_LIGHT -> false
                BlockState.THEME_SYSTEM -> isSystemInDarkTheme()
                else -> true
            }
            FocusBlockTheme(darkTheme = darkTheme) {
                SystemBarAppearance(darkTheme = darkTheme)
                AppRoot(viewModel)
            }
        }
    }
}

/**
 * Shorter replacement for Material's 80dp NavigationBar: same colours and items,
 * less vertical space, and the press feedback follows a rounded item shape.
 */
@Composable
private fun CompactBottomBar(
    current: Tab,
    subActive: Boolean,
    onSelect: (Tab) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(scheme.surface)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(scheme.onSurface.copy(alpha = 0.08f)),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { entry ->
                val selected = current == entry && !subActive
                val tint by animateColorAsState(
                    targetValue = if (selected) scheme.primary else scheme.onSurfaceVariant,
                    animationSpec = tween(200),
                    label = "tabTint",
                )
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val pressScale by animateFloatAsState(
                    targetValue = if (pressed) 0.86f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "tabPress",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                        ) { onSelect(entry) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (selected) entry.activeIcon else entry.icon,
                        contentDescription = entry.label,
                        tint = tint,
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            },
                    )
                }
            }
        }
    }
}

private enum class Tab(val label: String, val icon: ImageVector, val activeIcon: ImageVector) {
    Home("Home", ModernIcons.HomeOutline, ModernIcons.HomeFilled),
    Block("Block", ModernIcons.BlockOutline, ModernIcons.BlockFilled),
    Stats("Statistics", ModernIcons.StatsOutline, ModernIcons.StatsFilled),
    Settings("Settings", ModernIcons.SettingsOutline, ModernIcons.SettingsFilled),
}

private enum class SubScreen {
    Applications,
    Websites,
    SpecificBlocking,
    SpecificApps,
    SpecificWebsites,
    SpecificKeywords,
    BlockScreenCustom,
    StrictSchedule,
    History,
    Pin,
    Notifications,
    About,
}

private fun isAccessibilityEnabled(context: Context): Boolean {
    val expected = ComponentName(context, AppBlockAccessibilityService::class.java)
    val enabled = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ) ?: return false
    return enabled.split(':').any {
        it.equals(expected.flattenToString(), ignoreCase = true) ||
            it.equals(expected.flattenToShortString(), ignoreCase = true)
    }
}

@Composable
private fun AppRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val labels by viewModel.labels.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()

    var tab by remember { mutableStateOf(Tab.Home) }
    var sub by remember { mutableStateOf<SubScreen?>(null) }
    var range by remember { mutableStateOf(StatsRange.DAILY) }
    var accessibilityOn by remember { mutableStateOf(false) }
    var adminActive by remember { mutableStateOf(FocusBlockAdminReceiver.isActive(context)) }
    var pinAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pinError by remember { mutableStateOf<String?>(null) }
    var strictBlockedMessage by remember { mutableStateOf<String?>(null) }
    var strictConfirmEnable by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var strictModalOpen by remember { mutableStateOf(false) }
    var showAddBlock by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showData by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                AppBlockAccessibilityService.awaitingAccessibilityReturn = false
                accessibilityOn = isAccessibilityEnabled(context)
                adminActive = FocusBlockAdminReceiver.isActive(context)
                viewModel.refreshApps()
                viewModel.refreshStats(range)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val vpnLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) viewModel.startSiteFilter()
    }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        adminActive = FocusBlockAdminReceiver.isActive(context)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(tab, range) {
        if (tab == Tab.Stats) viewModel.refreshStats(range)
    }

    val guarded: (() -> Unit) -> Unit = { action ->
        if (!state.isPinActive) {
            action()
        } else {
            pinError = null
            pinAction = action
        }
    }
    val guardedWhen: (Boolean, () -> Unit) -> Unit = { required, action ->
        if (!state.isPinActive || !required) action()
        else {
            pinError = null
            pinAction = action
        }
    }
    val strictOrGuardedWhen: (Boolean, () -> Unit) -> Unit = { required, action ->
        if (state.isStrictModeActive()) {
            strictBlockedMessage =
                "Strict Mode is active (${state.strictModeRemainingLabel()}). Protection cannot be weakened until the timer ends."
        } else {
            guardedWhen(required, action)
        }
    }
    val strictOrGuarded: (() -> Unit) -> Unit = { action ->
        strictOrGuardedWhen(true, action)
    }
    val confirmEnableIfStrict: (String, () -> Unit) -> Unit = { label, action ->
        if (state.isStrictModeActive()) {
            strictConfirmEnable = label to action
        } else {
            action()
        }
    }

    val openAccessibility: () -> Unit = {
        AppBlockAccessibilityService.awaitingAccessibilityReturn = true
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    val toggleDnsRaw: (Boolean) -> Unit = { on ->
        if (on) {
            val prepare = VpnService.prepare(context)
            if (prepare != null) vpnLauncher.launch(prepare) else viewModel.startSiteFilter()
        } else {
            strictOrGuardedWhen(state.pinForProtection) { viewModel.stopSiteFilter() }
        }
    }
    val toggleDns: (Boolean) -> Unit = { on ->
        if (on) {
            toggleDnsRaw(true)
        } else {
            val strictNeedsDns = state.adultBlockEnabled || state.blockSocial || state.blockGaming ||
                state.blockGambling || state.customDomains.isNotEmpty() || state.keywords.isNotEmpty()
            if (strictNeedsDns) {
                strictOrGuardedWhen(state.pinForProtection) { viewModel.stopSiteFilter() }
            } else {
                guardedWhen(state.pinForProtection) { viewModel.stopSiteFilter() }
            }
        }
    }

    BackHandler(enabled = sub != null) {
        sub = null
    }

    val blurActive = strictModalOpen || strictConfirmEnable != null || strictBlockedMessage != null || showData || showAbout || showAddBlock
    Scaffold(
        modifier = if (blurActive) Modifier.blur(10.dp) else Modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            CompactBottomBar(
                current = tab,
                subActive = sub != null,
                onSelect = {
                    tab = it
                    sub = null
                },
            )
        },
    ) { padding ->
        val bg = MaterialTheme.colorScheme.background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                sub == SubScreen.Applications -> AppsScreen(
                    state = state,
                    apps = apps,
                    onBack = { sub = null },
                    onToggleApp = { pkg, blocked ->
                        if (blocked) confirmEnableIfStrict("Block app") { viewModel.setAppBlocked(pkg, true) }
                        else strictOrGuardedWhen(state.pinForUnblock) { viewModel.setAppBlocked(pkg, false) }
                    },
                )

                sub == SubScreen.Websites -> WebScreen(
                    state = state,
                    onBack = { sub = null },
                    onToggleFilter = toggleDns,
                    onToggleAdult = { on ->
                        if (on) {
                            confirmEnableIfStrict("Adult content") {
                                viewModel.setAdultBlock(true)
                                if (!state.siteFilterEnabled) toggleDnsRaw(true)
                            }
                        } else {
                            strictOrGuardedWhen(state.pinForProtection) { viewModel.setAdultBlock(false) }
                        }
                    },
                    onAddDomain = { input ->
                        confirmEnableIfStrict("Block website") {
                            viewModel.addDomain(input)
                            if (!state.siteFilterEnabled) toggleDnsRaw(true)
                        }
                    },
                    onRemoveDomain = { domain ->
                        strictOrGuardedWhen(state.pinForUnblock) { viewModel.removeDomain(domain) }
                    },
                    onAddKeyword = { input ->
                        confirmEnableIfStrict("Block keyword") {
                            viewModel.addKeyword(input)
                            if (!state.siteFilterEnabled) toggleDnsRaw(true)
                        }
                    },
                    onRemoveKeyword = { keyword ->
                        strictOrGuardedWhen(state.pinForUnblock) { viewModel.removeKeyword(keyword) }
                    },
                )

                sub == SubScreen.SpecificBlocking -> SpecificBlockingScreen(
                    state = state,
                    onOpenApps = { sub = SubScreen.SpecificApps },
                    onOpenWebsites = { sub = SubScreen.SpecificWebsites },
                    onOpenKeywords = { sub = SubScreen.SpecificKeywords },
                )

                sub == SubScreen.SpecificApps -> AppsScreen(
                    state = state,
                    apps = apps,
                    onBack = { sub = null },
                    onToggleApp = { pkg, blocked ->
                        if (blocked) confirmEnableIfStrict("Block app") { viewModel.setAppBlocked(pkg, true) }
                        else strictOrGuardedWhen(state.pinForUnblock) { viewModel.setAppBlocked(pkg, false) }
                    },
                )

                sub == SubScreen.SpecificWebsites -> BlockWebsitesScreen(
                    state = state,
                    onBack = { sub = null },
                    onAddDomain = { input ->
                        confirmEnableIfStrict("Block website") {
                            viewModel.addDomain(input)
                            if (!state.siteFilterEnabled) toggleDnsRaw(true)
                        }
                    },
                    onRemoveDomain = { domain ->
                        strictOrGuardedWhen(state.pinForUnblock) { viewModel.removeDomain(domain) }
                    },
                )

                sub == SubScreen.SpecificKeywords -> BlockKeywordsScreen(
                    state = state,
                    onBack = { sub = null },
                    onAddKeyword = { input ->
                        confirmEnableIfStrict("Block keyword") {
                            viewModel.addKeyword(input)
                            if (!state.siteFilterEnabled) toggleDnsRaw(true)
                        }
                    },
                    onRemoveKeyword = { keyword ->
                        strictOrGuardedWhen(state.pinForUnblock) { viewModel.removeKeyword(keyword) }
                    },
                )

                sub == SubScreen.BlockScreenCustom -> BlockScreenEditor(
                    state = state,
                    onBack = { sub = null },
                    onSave = { config -> viewModel.setBlockScreen(config) },
                )

                sub == SubScreen.StrictSchedule -> StrictScheduleScreen(
                    state = state,
                    onBack = { sub = null },
                    onToggleSchedule = { id, enabled ->
                        if (!enabled || state.isStrictModeActive()) {
                            strictOrGuardedWhen(false) {
                                viewModel.toggleStrictSchedule(id, false)
                            }
                        } else {
                            viewModel.toggleStrictSchedule(id, true)
                        }
                    },
                    onUpsertSchedule = { item ->
                        if (state.isStrictModeActive()) {
                            strictOrGuardedWhen(false) {
                                viewModel.upsertStrictSchedule(item)
                            }
                        } else {
                            viewModel.upsertStrictSchedule(item)
                        }
                    },
                    onDeleteSchedule = { id ->
                        if (state.isStrictModeActive()) {
                            strictOrGuardedWhen(false) {
                                viewModel.deleteStrictSchedule(id)
                            }
                        } else {
                            viewModel.deleteStrictSchedule(id)
                        }
                    },
                )

                sub == SubScreen.History -> HistoryScreen(
                    state = state,
                    onBack = { sub = null },
                    onClear = { guardedWhen(state.pinForHistory) { viewModel.clearHistory() } },
                )

                sub == SubScreen.Pin -> PinScreen(
                    state = state,
                    onTogglePin = { enabled ->
                        if (enabled) viewModel.setPinEnabled(true)
                        else guarded { viewModel.setPinEnabled(false) }
                    },
                    onSavePin = { pin -> viewModel.setPin(pin) },
                    onToggleFingerprint = { enabled ->
                        if (enabled) viewModel.setFingerprintUnlock(true)
                        else guarded { viewModel.setFingerprintUnlock(false) }
                    },
                    onTogglePinForSettings = { on ->
                        if (on) viewModel.setPinUsage(forSettings = true)
                        else guarded { viewModel.setPinUsage(forSettings = false) }
                    },
                    onTogglePinForProtection = { on ->
                        if (on) viewModel.setPinUsage(forProtection = true)
                        else guarded { viewModel.setPinUsage(forProtection = false) }
                    },
                    onTogglePinForUnblock = { on ->
                        if (on) viewModel.setPinUsage(forUnblock = true)
                        else guarded { viewModel.setPinUsage(forUnblock = false) }
                    },
                    onTogglePinForHistory = { on ->
                        if (on) viewModel.setPinUsage(forHistory = true)
                        else guarded { viewModel.setPinUsage(forHistory = false) }
                    },
                )

                sub == SubScreen.Notifications -> NotificationsScreen(
                    state = state,
                    onBack = { sub = null },
                    onOpenSystemSettings = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    onClear = { guardedWhen(state.pinForHistory) { viewModel.clearHistory() } },
                )

                sub == SubScreen.About -> AboutScreen()

                tab == Tab.Home -> HomeScreen(
                    state = state,
                    accessibilityOn = accessibilityOn,
                    onEnableProtection = {
                        if (!accessibilityOn) {
                            openAccessibility()
                        } else if (state.appBlockEnabled) {
                            strictOrGuardedWhen(state.pinForProtection) { viewModel.setAppBlockEnabled(false) }
                        } else {
                            viewModel.setAppBlockEnabled(true)
                            if (!state.siteFilterEnabled &&
                                (state.anyCategoryOn || state.customDomains.isNotEmpty() || state.keywords.isNotEmpty())
                            ) {
                                toggleDns(true)
                            }
                        }
                    },
                    onToggleDns = { toggleDns(!state.siteFilterEnabled) },
                    onOpenHistory = { guardedWhen(state.pinForHistory) { sub = SubScreen.History } },
                    onOpenNotifications = { sub = SubScreen.Notifications },
                )

                tab == Tab.Block -> BlockCategoriesScreen(
                    state = state,
                    accessibilityOn = accessibilityOn,
                    adminActive = adminActive,
                    onEnableDns = { toggleDns(true) },
                    onUninstallProtectionChange = { enable ->
                        if (enable) {
                            confirmEnableIfStrict("Uninstall protection") {
                                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, FocusBlockAdminReceiver.componentName(context))
                                    putExtra(
                                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                        "Prevents FocusBlock from being uninstalled while protection is active.",
                                    )
                                }
                                runCatching { deviceAdminLauncher.launch(intent) }
                            }
                        } else {
                            strictOrGuardedWhen(state.pinForProtection) {
                                runCatching {
                                    context.getSystemService(DevicePolicyManager::class.java)
                                        ?.removeActiveAdmin(FocusBlockAdminReceiver.componentName(context))
                                }
                                adminActive = FocusBlockAdminReceiver.isActive(context)
                            }
                        }
                    },
                    onEnableStrictMode = { durationMs ->
                        viewModel.enableStrictMode(durationMs)
                    },
                    onOpenStrictSchedule = {
                        if (!state.isStrictModeActive()) sub = SubScreen.StrictSchedule
                    },
                    onStrictModalChange = { strictModalOpen = it },
                    onToggleAdBlock = { on ->
                        if (on) {
                            viewModel.setAdBlockEnabled(true)
                            if (!state.siteFilterEnabled) toggleDnsRaw(true)
                        } else {
                            guardedWhen(state.pinForProtection) { viewModel.setAdBlockEnabled(false) }
                        }
                    },
                    onTogglePopupsRedirects = { on ->
                        if (on) viewModel.setAdBlockOptions(popupsRedirects = true)
                        else guardedWhen(state.pinForProtection) { viewModel.setAdBlockOptions(popupsRedirects = false) }
                    },
                    onToggleStrictTrackers = { on ->
                        if (on) viewModel.setAdBlockOptions(strictTrackers = true)
                        else guardedWhen(state.pinForProtection) { viewModel.setAdBlockOptions(strictTrackers = false) }
                    },
                    onToggleAggressiveAdHosts = { on ->
                        if (on) viewModel.setAdBlockOptions(aggressiveAdHosts = true)
                        else guardedWhen(state.pinForProtection) { viewModel.setAdBlockOptions(aggressiveAdHosts = false) }
                    },
                    onToggleAdult = { on ->
                        if (on) {
                            confirmEnableIfStrict("Adult content") {
                                viewModel.setAdultBlock(true)
                                if (!state.siteFilterEnabled) toggleDnsRaw(true)
                            }
                        } else {
                            strictOrGuardedWhen(state.pinForProtection) { viewModel.setAdultBlock(false) }
                        }
                    },
                    onToggleSocial = { on ->
                        if (on) {
                            confirmEnableIfStrict("Social media") {
                                viewModel.setBlockSocial(true)
                                if (!state.siteFilterEnabled) toggleDnsRaw(true)
                            }
                        } else {
                            strictOrGuardedWhen(state.pinForProtection) { viewModel.setBlockSocial(false) }
                        }
                    },
                    onToggleGaming = { on ->
                        if (on) {
                            confirmEnableIfStrict("Gaming") {
                                viewModel.setBlockGaming(true)
                                if (!state.siteFilterEnabled) toggleDnsRaw(true)
                            }
                        } else {
                            strictOrGuardedWhen(state.pinForProtection) { viewModel.setBlockGaming(false) }
                        }
                    },
                    onToggleGambling = { on ->
                        if (on) {
                            confirmEnableIfStrict("Gambling") {
                                viewModel.setBlockGambling(true)
                                if (!state.siteFilterEnabled) toggleDnsRaw(true)
                            }
                        } else {
                            strictOrGuardedWhen(state.pinForProtection) { viewModel.setBlockGambling(false) }
                        }
                    },
                    onOpenApps = { sub = SubScreen.SpecificApps },
                    onOpenWebsites = { sub = SubScreen.SpecificWebsites },
                    onOpenKeywords = { sub = SubScreen.SpecificKeywords },
                    onOpenBlockScreenCustom = { sub = SubScreen.BlockScreenCustom },
                )

                tab == Tab.Stats -> StatisticsScreen(
                    state = state,
                    labels = labels,
                    range = range,
                    onRangeChange = { range = it },
                )

                else -> SettingsScreen(
                    state = state,
                    accessibilityOn = accessibilityOn,
                    onOpenProtection = openAccessibility,
                    onToggleDns = { toggleDns(!state.siteFilterEnabled) },
                    onPinClick = {
                        guardedWhen(state.pinForSettings) { sub = SubScreen.Pin }
                    },
                    onRestartChange = { on ->
                        if (on) confirmEnableIfStrict("Restart protection") { viewModel.setRestartProtection(true) }
                        else strictOrGuardedWhen(state.pinForProtection) { viewModel.setRestartProtection(false) }
                    },
                    onDarkThemeChange = { dark ->
                        viewModel.setThemeMode(
                            if (dark) BlockState.THEME_DARK else BlockState.THEME_LIGHT
                        )
                    },
                    onNotificationsClick = { sub = SubScreen.Notifications },
                    onDataClick = { showData = true },
                    onAboutClick = { sub = SubScreen.About },
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(bg, bg.copy(alpha = 0.6f), Color.Transparent),
                        ),
                    ),
            )
        }
    }

    strictConfirmEnable?.let { (label, action) ->
        val scheme = MaterialTheme.colorScheme
        Dialog(onDismissRequest = { strictConfirmEnable = null }) {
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
                        text = "Turn on $label?",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Start,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Strict Mode is active (${state.strictModeRemainingLabel()}). Once turned on, \"$label\" cannot be turned off until your Strict Mode timer ends.",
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
                            onClick = { strictConfirmEnable = null },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Text("Cancel", color = scheme.onSurface)
                        }
                        Button(
                            onClick = {
                                strictConfirmEnable = null
                                action()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = scheme.primary,
                                contentColor = scheme.onPrimary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Text("Turn On", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    strictBlockedMessage?.let { msg ->
        val scheme = MaterialTheme.colorScheme
        Dialog(onDismissRequest = { strictBlockedMessage = null }) {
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
                        text = "Strict Mode Active",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Start,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { strictBlockedMessage = null },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                    ) {
                        Text("OK", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    pinAction?.let { action ->
        VerifyPinDialog(
            title = "Enter privacy password",
            digits = state.pinLength,
            error = pinError,
            fingerprintEnabled = state.fingerprintUnlock,
            onFingerprintSuccess = {
                pinAction = null
                pinError = null
                action()
            },
            onDismiss = {
                pinAction = null
                pinError = null
            },
            onConfirm = { pin ->
                viewModel.verifyPin(pin) { ok ->
                    if (ok) {
                        pinAction = null
                        pinError = null
                        action()
                    } else {
                        pinError = "Wrong PIN"
                    }
                }
            },
        )
    }

    if (showAddBlock) {
        AddBlockDialog(
            onDismiss = { showAddBlock = false },
            onPickApps = {
                showAddBlock = false
                sub = SubScreen.Applications
            },
            onPickWebsites = {
                showAddBlock = false
                sub = SubScreen.Websites
            },
        )
    }

    if (showAbout) {
        InfoDialog(
            title = "Blocker v1.0.0",
            message = "Free, offline and ad-free. No account, no subscription, no analytics and no server. " +
                "Blocklists and settings stay in this app's private storage.",
            confirm = "Close",
            onConfirm = { showAbout = false },
            onDismiss = { showAbout = false },
        )
    }

    if (showData) {
        DataPrivacyDialog(
            onDismiss = { showData = false },
        )
    }
}

@Composable
private fun AddBlockDialog(
    onDismiss: () -> Unit,
    onPickApps: () -> Unit,
    onPickWebsites: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val darkTheme = LocalIsDarkTheme.current
    Dialog(onDismissRequest = onDismiss) {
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
                    .padding(horizontal = 22.dp, vertical = 22.dp),
            ) {
                Text(
                    text = "Add a block",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                )
                Text(
                    text = "Choose what you want to keep out of reach.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(scheme.onSurface.copy(alpha = if (darkTheme) 0.05f else 0.035f))
                        .clickable(onClick = onPickApps)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconChip(Icons.Filled.Apps, Palette.Blue)
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text("Block an app", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Pick from installed apps",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(scheme.onSurface.copy(alpha = if (darkTheme) 0.05f else 0.035f))
                        .clickable(onClick = onPickWebsites)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconChip(Icons.Filled.Link, Palette.Teal)
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text("Block a website", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Add domains or keywords",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(scheme.onSurface.copy(alpha = if (darkTheme) 0.08f else 0.06f))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Cancel",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DataPrivacyDialog(
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val darkTheme = LocalIsDarkTheme.current
    val items = remember {
        listOf(
            Triple(
                ModernIcons.Shield,
                "On-device storage",
                "Blocklists, schedules, and settings stay locally on your phone and are never uploaded.",
            ),
            Triple(
                ModernIcons.Dns,
                "Private DNS filtering",
                "Allowed queries relay to 1.1.1.1 over VPN. Blocked requests stop on-device with zero logging.",
            ),
            Triple(
                ModernIcons.StatsOutline,
                "Local usage stats",
                "Screen time and block counts come directly from Android's on-device UsageStats API.",
            ),
        )
    }

    Dialog(onDismissRequest = onDismiss) {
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
                    .padding(horizontal = 22.dp, vertical = 22.dp),
            ) {
                Text(
                    text = "Data & privacy",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    textAlign = TextAlign.Start,
                )
                Text(
                    text = "Everything stays on your device. No accounts, no cloud sync, no tracking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.padding(top = 6.dp),
                )

                Spacer(Modifier.height(18.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items.forEachIndexed { idx, (icon, title, desc) ->
                        var visible by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            delay(idx * 45L)
                            visible = true
                        }
                        val alpha by animateFloatAsState(
                            targetValue = if (visible) 1f else 0f,
                            animationSpec = tween(220),
                            label = "privacyItemAlpha",
                        )
                        val offsetY by animateFloatAsState(
                            targetValue = if (visible) 0f else 12f,
                            animationSpec = tween(220),
                            label = "privacyItemOffset",
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    this.alpha = alpha
                                    translationY = offsetY
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .background(scheme.onSurface.copy(alpha = if (darkTheme) 0.05f else 0.035f))
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(scheme.onSurface.copy(alpha = if (darkTheme) 0.08f else 0.06f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "You can clear all data anytime from Android app settings.",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 14.dp),
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(greenGradientBrush(darkTheme = darkTheme))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Got it",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (darkTheme) Color(0xFF0A1405) else Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoDialog(
    title: String,
    message: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val darkTheme = LocalIsDarkTheme.current
    Dialog(onDismissRequest = onDismiss) {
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
                    .padding(horizontal = 22.dp, vertical = 22.dp),
            ) {
                Text(
                    text = title,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp, bottom = 18.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(greenGradientBrush(darkTheme = darkTheme))
                        .clickable(onClick = onConfirm),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = confirm,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (darkTheme) Color(0xFF0A1405) else Color.White,
                    )
                }
            }
        }
    }
}
