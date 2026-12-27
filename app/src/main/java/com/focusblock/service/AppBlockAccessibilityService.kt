package com.focusblock.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Telephony
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import com.focusblock.BlockActivity
import com.focusblock.MainActivity
import com.focusblock.data.AppCategories
import com.focusblock.data.BlockReason
import com.focusblock.data.BlockState
import com.focusblock.data.BlockStore
import com.focusblock.data.FilterRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Watches which app comes to the foreground and shows the block screen for the
 * user's own list plus any switched-on category (adult, social, gaming, gambling).
 * It deliberately cannot read window content.
 */
class AppBlockAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var blockedApps: Set<String> = emptySet()

    @Volatile
    private var webRules: FilterRules = FilterRules.NONE

    @Volatile
    private var enabled: Boolean = false

    @Volatile
    private var latestState: BlockState? = null

    @Volatile
    private var strictModeUntilMs: Long = 0L

    @Volatile
    private var strictLockoutUntilMs: Long = 0L

    @Volatile
    private var essentialPackages: Set<String> = ESSENTIAL_FALLBACK_PACKAGES

    private var launcherPackage: String? = null
    private var lastPackage: String? = null
    private var lastTime: Long = 0L
    private var lastBrowserScanTime: Long = 0L
    private var lastSiteBlockTime: Long = 0L
    private var lastSettingsGuardTime: Long = 0L
    private val cachedUrlBarIds = HashMap<String, String>()

    @Volatile
    private var cachedAdminActive: Boolean = false
    private var lastAdminCheckMs: Long = 0L

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val state = latestState ?: return
            if (!state.appBlockEnabled && !state.blockGaming && !state.blockSocial) return
            scope.launch(Dispatchers.IO) {
                blockedApps = AppCategories.effectiveBlockedPackages(this@AppBlockAccessibilityService, state)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (awaitingAccessibilityReturn) {
            awaitingAccessibilityReturn = false
            runCatching {
                startActivity(
                    Intent(this, MainActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                        )
                    },
                )
            }
        }
        launcherPackage = resolveLauncherPackage()
        essentialPackages = resolveEssentialPackages()
        cachedAdminActive = FocusBlockAdminReceiver.isActive(this)
        lastAdminCheckMs = System.currentTimeMillis()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        scope.launch {
            BlockStore.get(this@AppBlockAccessibilityService).state.collect { state ->
                latestState = state
                enabled = state.appBlockEnabled
                strictModeUntilMs = state.strictModeUntilMs
                strictLockoutUntilMs = state.strictLockoutUntilMs
                val (apps, rules) = withContext(Dispatchers.IO) {
                    val appsList = AppCategories.effectiveBlockedPackages(this@AppBlockAccessibilityService, state)
                    val hasWebRules = state.anyCategoryOn ||
                        state.customDomains.isNotEmpty() ||
                        state.keywords.isNotEmpty()
                    val filter = FilterRules.forState(
                        context = this@AppBlockAccessibilityService,
                        state = state,
                        enabled = state.appBlockEnabled && hasWebRules,
                    )
                    appsList to filter
                }
                blockedApps = apps
                webRules = rules
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val e = event ?: return
        if (!enabled) return
        val pkg = e.packageName?.toString() ?: return
        if (pkg == packageName) return

        val now = System.currentTimeMillis()
        val strictActive = latestState?.isStrictModeActive(now) ?: (now < strictModeUntilMs)
        val lockoutActive = strictActive && now < strictLockoutUntilMs
        if (pkg == "com.android.systemui" || pkg == "android") {
            if (lockoutActive && e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                val cls = e.className?.toString()?.lowercase().orEmpty()
                val text = e.text?.joinToString(" ")?.lowercase().orEmpty()
                if (cls.contains("recents") || text.contains("recents") || text.contains("recent apps") || text.contains("clear all")) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    launchBlockScreen(
                        pkg = pkg,
                        blockedSite = false,
                        reason = BlockReason.STRICT_LOCKOUT,
                        triggerLockout = false,
                        recordStats = false,
                        noAnimation = true,
                    )
                }
            }
            return
        }

        if (pkg == launcherPackage && !lockoutActive) return
        if (pkg in SETTINGS_PACKAGES) {
            if (now - lastAdminCheckMs >= 3_000L) {
                lastAdminCheckMs = now
                cachedAdminActive = FocusBlockAdminReceiver.isActive(this)
            }
        }
        val uninstallProtected = cachedAdminActive
        if ((strictActive || uninstallProtected) &&
            pkg in SETTINGS_PACKAGES &&
            (e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                e.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
        ) {
            if (now - lastSettingsGuardTime >= 250) {
                lastSettingsGuardTime = now
                val root = rootInActiveWindow
                if (root != null && containsSelfProtectionText(root, strictActive, depth = 0, visited = intArrayOf(0))) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    launchBlockScreen(pkg = packageName, blockedSite = false, triggerLockout = false)
                    return
                }
            }
        }

        if (lockoutActive &&
            pkg !in SYSTEM_NAVIGATION_PACKAGES &&
            (pkg !in essentialPackages || pkg in (latestState?.blockedApps ?: emptySet())) &&
            (e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                e.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
        ) {
            val debounceMs = if (pkg == launcherPackage) 50L else 250L
            if (pkg == lastPackage && now - lastTime < debounceMs) return
            lastPackage = pkg
            lastTime = now
            launchBlockScreen(
                pkg = pkg,
                blockedSite = false,
                reason = BlockReason.STRICT_LOCKOUT,
                triggerLockout = false,
                recordStats = false,
                noAnimation = true,
            )
            return
        }

        if (e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && pkg in blockedApps) {
            if (pkg == lastPackage && now - lastTime < 800) return
            lastPackage = pkg
            lastTime = now
            val state = latestState
            val reason = if (state != null) {
                AppCategories.classifyPackage(this, state, pkg)
            } else {
                BlockReason.APP
            }
            launchBlockScreen(pkg = pkg, blockedSite = false, reason = reason)
            return
        }

        if (pkg in BROWSER_PACKAGES && webRules.enabled &&
            (e.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
                e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)
        ) {
            if (now - lastBrowserScanTime < 250 || now - lastSiteBlockTime < 1000) return
            lastBrowserScanTime = now

            val root = rootInActiveWindow ?: return
            val siteReason = classifyBlockedBrowserContent(root, pkg)
            if (siteReason != BlockReason.NONE) {
                lastSiteBlockTime = now
                performGlobalAction(GLOBAL_ACTION_BACK)
                launchBlockScreen(pkg = pkg, blockedSite = true, reason = siteReason)
            } else if (latestState?.let { it.adBlockEnabled && it.blockPopupsRedirects } == true &&
                isPopupRedirectBrowserUrl(root, pkg)
            ) {
                lastSiteBlockTime = now
                performGlobalAction(GLOBAL_ACTION_BACK)
                scope.launch {
                    BlockStore.get(this@AppBlockAccessibilityService).addDnsBlocked(
                        adsDelta = 1,
                        trackersDelta = 0,
                        perAppDeltas = mapOf(pkg to 1),
                    )
                }
            }
        }
    }

    private fun launchBlockScreen(
        pkg: String,
        blockedSite: Boolean,
        reason: BlockReason = if (blockedSite) BlockReason.CUSTOM_SITE else BlockReason.APP,
        triggerLockout: Boolean = true,
        recordStats: Boolean = true,
        noAnimation: Boolean = false,
    ) {
        val nowMs = System.currentTimeMillis()
        val strictActive = latestState?.isStrictModeActive(nowMs) ?: (nowMs < strictModeUntilMs)
        val triggersLockout = reason != BlockReason.STRICT_LOCKOUT && reason != BlockReason.NONE
        if (triggerLockout && strictActive && triggersLockout) {
            val endMs = latestState?.effectiveStrictEndMs(nowMs) ?: strictModeUntilMs
            val nextLockout = (nowMs + BlockState.STRICT_LOCKOUT_DURATION_MS).coerceAtMost(endMs)
            if (nextLockout > strictLockoutUntilMs) {
                strictLockoutUntilMs = nextLockout
            }
        }
        scope.launch {
            val store = BlockStore.get(this@AppBlockAccessibilityService)
            if (recordStats) {
                val label = when {
                    reason == BlockReason.ADULT -> "Adult content blocked"
                    blockedSite && reason == BlockReason.SOCIAL -> "Social media site blocked"
                    blockedSite && reason == BlockReason.GAMBLING -> "Gambling site blocked"
                    blockedSite && reason == BlockReason.GAMING -> "Gaming site blocked"
                    blockedSite -> "Restricted website or search"
                    else -> runCatching {
                        val info = packageManager.getApplicationInfo(pkg, 0)
                        packageManager.getApplicationLabel(info).toString()
                    }.getOrDefault(pkg)
                }
                store.recordBlock(pkg, label)
            }
            if (triggerLockout && strictActive && triggersLockout) {
                store.triggerStrictLockout()
            }
        }
        val intent = Intent(this, BlockActivity::class.java)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    (if (noAnimation) Intent.FLAG_ACTIVITY_NO_ANIMATION else 0),
            )
            .putExtra(BlockActivity.EXTRA_PACKAGE, pkg)
            .putExtra(BlockActivity.EXTRA_BLOCKED_SITE, blockedSite)
            .putExtra(BlockActivity.EXTRA_BLOCK_REASON, reason.name)
        runCatching { startActivity(intent) }
    }

    private fun classifyBlockedBrowserContent(root: AccessibilityNodeInfo, pkg: String): BlockReason {
        val cachedId = cachedUrlBarIds[pkg]
        if (cachedId != null) {
            val nodes = root.findAccessibilityNodeInfosByViewId(cachedId)
            if (nodes.isNotEmpty()) {
                for (node in nodes) {
                    val text = node.text?.toString()
                    if (!text.isNullOrBlank()) {
                        val reason = webRules.classifyUrlOrQuery(text)
                        if (reason != BlockReason.NONE) return reason
                    }
                }
                return BlockReason.NONE
            }
        }
        for (id in URL_BAR_IDS) {
            val fullId = "$pkg:id/$id"
            val nodes = root.findAccessibilityNodeInfosByViewId(fullId)
            if (nodes.isNotEmpty()) {
                cachedUrlBarIds[pkg] = fullId
            }
            for (node in nodes) {
                val text = node.text?.toString()
                if (!text.isNullOrBlank()) {
                    val reason = webRules.classifyUrlOrQuery(text)
                    if (reason != BlockReason.NONE) return reason
                }
            }
        }
        return scanEditableNodes(root, depth = 0, visited = intArrayOf(0))
    }

    private fun isPopupRedirectBrowserUrl(root: AccessibilityNodeInfo, pkg: String): Boolean {
        val ids = cachedUrlBarIds[pkg]?.let { listOf(it) } ?: URL_BAR_IDS.map { "$pkg:id/$it" }
        for (fullId in ids) {
            val nodes = root.findAccessibilityNodeInfosByViewId(fullId)
            for (node in nodes) {
                val raw = node.text?.toString()?.trim()?.lowercase() ?: continue
                val host = BlockStore.normalizeDomain(raw) ?: continue
                var candidate = host
                while (true) {
                    if (candidate in FilterRules.POPUP_REDIRECT_DOMAINS) return true
                    val dot = candidate.indexOf('.')
                    if (dot < 0) break
                    candidate = candidate.substring(dot + 1)
                }
            }
        }
        return false
    }

    private fun scanEditableNodes(node: AccessibilityNodeInfo?, depth: Int, visited: IntArray): BlockReason {
        if (node == null || depth > 8 || visited[0] >= 60) return BlockReason.NONE
        visited[0]++
        val cls = node.className?.toString().orEmpty()
        if (node.isEditable || cls.endsWith("EditText")) {
            val text = node.text?.toString()
            if (!text.isNullOrBlank()) {
                val reason = webRules.classifyUrlOrQuery(text)
                if (reason != BlockReason.NONE) return reason
            }
        }
        for (i in 0 until node.childCount) {
            val childReason = scanEditableNodes(node.getChild(i), depth + 1, visited)
            if (childReason != BlockReason.NONE) return childReason
        }
        return BlockReason.NONE
    }

    private fun containsSelfProtectionText(
        node: AccessibilityNodeInfo?,
        strictActive: Boolean,
        depth: Int,
        visited: IntArray,
        flags: BooleanArray = BooleanArray(2),
    ): Boolean {
        if (node == null || depth > 8 || visited[0] >= 75) return false
        visited[0]++
        val text = node.text?.toString()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        val combined = "$text $desc"
        if (combined.contains("focusblock")) flags[0] = true
        if (combined.contains("uninstall") ||
            combined.contains("deactivate") ||
            combined.contains("device admin") ||
            (strictActive && (combined.contains("force stop") || combined.contains("accessibility")))
        ) {
            flags[1] = true
        }
        if (strictActive && (
                combined.contains("device admin") ||
                    combined.contains("device administrators") ||
                    combined.contains("date & time") ||
                    combined.contains("date and time") ||
                    combined.contains("set time automatically")
                )
        ) {
            return true
        }
        if (flags[0] && flags[1]) return true
        for (i in 0 until node.childCount) {
            if (containsSelfProtectionText(node.getChild(i), strictActive, depth + 1, visited, flags)) {
                return true
            }
        }
        return false
    }

    companion object {
        @Volatile
        var awaitingAccessibilityReturn: Boolean = false

        private val SETTINGS_PACKAGES = setOf(
            "com.android.settings",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.bbk.launcher2",
        )

        private val SYSTEM_NAVIGATION_PACKAGES = setOf(
            "com.android.systemui",
            "android",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.vivo.upslide",
            "com.vivo.daemonService",
        )

        private val ESSENTIAL_FALLBACK_PACKAGES = setOf(
            "com.android.dialer",
            "com.google.android.dialer",
            "com.vivo.dialer",
            "com.samsung.android.dialer",
            "com.android.phone",
            "com.android.incallui",
            "com.samsung.android.incallui",
            "com.android.server.telecom",
            "com.android.contacts",
            "com.google.android.contacts",
            "com.vivo.contacts",
            "com.google.android.apps.messaging",
            "com.android.mms",
            "com.vivo.mms",
            "com.samsung.android.messaging",
            "com.android.emergency",
        )

        private val URL_BAR_IDS = listOf(
            "url_bar",
            "location_bar_edit_text",
            "mozac_browser_toolbar_url_view",
            "url",
            "search_box_text",
            "omnibox_text",
        )

        private val BROWSER_PACKAGES = setOf(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.chrome.canary",
            "com.brave.browser",
            "com.microsoft.emmx",
            "com.sec.android.app.sbrowser",
            "org.mozilla.firefox",
            "org.mozilla.fenix",
            "com.opera.browser",
            "com.opera.mini.native",
            "com.duckduckgo.mobile.android",
            "com.kiwibrowser.browser",
            "com.vivaldi.browser",
            "com.UCMobile.intl",
            "com.vivo.browser",
        )
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        runCatching { unregisterReceiver(packageReceiver) }
        scope.cancel()
        super.onDestroy()
    }

    private fun resolveEssentialPackages(): Set<String> {
        val out = ESSENTIAL_FALLBACK_PACKAGES.toMutableSet()
        out.addAll(SYSTEM_NAVIGATION_PACKAGES)
        runCatching {
            val imm = getSystemService(InputMethodManager::class.java)
            imm?.enabledInputMethodList?.forEach { out.add(it.packageName) }
        }
        runCatching {
            val tm = getSystemService(TelecomManager::class.java)
            tm?.defaultDialerPackage?.let { out.add(it) }
        }
        runCatching {
            Telephony.Sms.getDefaultSmsPackage(this)?.let { out.add(it) }
        }
        runCatching {
            packageManager.resolveActivity(Intent(Intent.ACTION_DIAL), PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName?.let { out.add(it) }
        }
        runCatching {
            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
            packageManager.resolveActivity(smsIntent, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName?.let { out.add(it) }
        }
        return out
    }

    private fun resolveLauncherPackage(): String? {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo
            ?.packageName
    }
}
