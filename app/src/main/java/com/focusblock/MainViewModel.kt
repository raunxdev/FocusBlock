package com.focusblock

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focusblock.data.AppCategories
import com.focusblock.data.AppEntry
import com.focusblock.data.BlockScreenConfig
import com.focusblock.data.StrictScheduleItem
import com.focusblock.data.BlockState
import com.focusblock.data.BlockStore
import com.focusblock.data.InstalledApps
import com.focusblock.data.ScreenTime
import com.focusblock.data.StatsRange
import com.focusblock.data.StatsSnapshot
import com.focusblock.service.SiteFilterVpnService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val store = BlockStore.get(application)

    val state: StateFlow<BlockState> = store.state
        .stateIn(viewModelScope, SharingStarted.Eagerly, BlockState())

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _labels = MutableStateFlow<Map<String, String>>(emptyMap())
    val labels: StateFlow<Map<String, String>> = _labels.asStateFlow()

    private val _stats = MutableStateFlow(StatsSnapshot())
    val stats: StateFlow<StatsSnapshot> = _stats.asStateFlow()

    private var statsRange: StatsRange = StatsRange.DAILY

    init {
        refreshApps()
    }

    fun refreshApps() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val loaded = withContext(Dispatchers.IO) {
                InstalledApps.load(context) to InstalledApps.labels(context)
            }
            _apps.value = loaded.first
            _labels.value = loaded.second
        }
    }

    fun refreshStats(range: StatsRange = statsRange) {
        statsRange = range
        viewModelScope.launch {
            val context = getApplication<Application>()
            val snapshot = withContext(Dispatchers.IO) {
                if (!ScreenTime.hasAccess(context)) {
                    return@withContext StatsSnapshot(hasUsageAccess = false)
                }
                val current = store.state.first()
                val window = when (range) {
                    StatsRange.DAILY -> ScreenTime.Range.DAILY
                    StatsRange.WEEKLY -> ScreenTime.Range.WEEKLY
                    StatsRange.MONTHLY -> ScreenTime.Range.MONTHLY
                }
                val bars = ScreenTime.bars(context, window)
                val todayMillis = if (range == StatsRange.DAILY && bars.isNotEmpty()) {
                    bars.last().millis
                } else {
                    ScreenTime.screenTimeToday(context)
                }
                val delta = if (range == StatsRange.DAILY && bars.size >= 2) {
                    ScreenTime.deltaPercent(today = todayMillis, yesterday = bars[bars.size - 2].millis)
                } else {
                    ScreenTime.deltaPercent(context)
                }
                val effectiveApps = AppCategories.effectiveBlockedPackages(context, current)
                StatsSnapshot(
                    hasUsageAccess = true,
                    screenTimeToday = todayMillis,
                    deltaPercent = delta,
                    bars = bars,
                    blockedTime = ScreenTime.blockedAppTimeToday(context, effectiveApps),
                )
            }
            _stats.value = snapshot
        }
    }

    // ------------------------------------------------------------- blocking

    fun setAppBlocked(packageName: String, blocked: Boolean) {
        viewModelScope.launch { store.setAppBlocked(packageName, blocked) }
    }

    fun setAppBlockEnabled(enabled: Boolean) {
        viewModelScope.launch { store.setAppBlockEnabled(enabled) }
    }

    fun setAdultBlock(enabled: Boolean) {
        viewModelScope.launch { store.setAdultBlockEnabled(enabled) }
    }

    fun setAdBlockEnabled(enabled: Boolean) {
        viewModelScope.launch { store.setAdBlockEnabled(enabled) }
    }

    fun setAdBlockOptions(
        popupsRedirects: Boolean? = null,
        strictTrackers: Boolean? = null,
        aggressiveAdHosts: Boolean? = null,
    ) {
        viewModelScope.launch { store.setAdBlockOptions(popupsRedirects, strictTrackers, aggressiveAdHosts) }
    }

    fun setBlockSocial(enabled: Boolean) {
        viewModelScope.launch { store.setBlockSocial(enabled) }
    }

    fun setBlockGaming(enabled: Boolean) {
        viewModelScope.launch { store.setBlockGaming(enabled) }
    }

    fun setBlockGambling(enabled: Boolean) {
        viewModelScope.launch { store.setBlockGambling(enabled) }
    }

    fun setRestartProtection(enabled: Boolean) {
        viewModelScope.launch { store.setRestartProtection(enabled) }
    }

    fun enableStrictMode(durationMs: Long) {
        viewModelScope.launch { store.enableStrictMode(durationMs) }
    }

    fun setStrictSchedule(enabled: Boolean, startMin: Int, endMin: Int) {
        viewModelScope.launch { store.setStrictSchedule(enabled, startMin, endMin) }
    }

    fun upsertStrictSchedule(item: StrictScheduleItem) {
        viewModelScope.launch { store.upsertStrictSchedule(item) }
    }

    fun toggleStrictSchedule(id: String, enabled: Boolean) {
        viewModelScope.launch { store.toggleStrictSchedule(id, enabled) }
    }

    fun deleteStrictSchedule(id: String) {
        viewModelScope.launch { store.deleteStrictSchedule(id) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { store.setThemeMode(mode) }
    }

    fun setAccentTheme(accent: String) {
        viewModelScope.launch { store.setAccentTheme(accent) }
    }

    fun setBlockScreen(config: BlockScreenConfig) {
        viewModelScope.launch {
            store.setBlockScreen(config)
        }
    }

    // ----------------------------------------------------------------- web

    fun addDomain(input: String) {
        viewModelScope.launch { store.addDomain(input) }
    }

    fun removeDomain(domain: String) {
        viewModelScope.launch { store.removeDomain(domain) }
    }

    fun addKeyword(input: String) {
        viewModelScope.launch { store.addKeyword(input) }
    }

    fun removeKeyword(keyword: String) {
        viewModelScope.launch { store.removeKeyword(keyword) }
    }

    fun resetStats() {
        viewModelScope.launch {
            store.resetStats()
            refreshStats()
        }
    }

    fun clearHistory() {
        viewModelScope.launch { store.clearHistory() }
    }

    // ------------------------------------------------------------------ pin

    fun verifyPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(store.checkPin(pin)) }
    }

    fun setPin(pin: String) {
        viewModelScope.launch { store.setPin(pin) }
    }

    fun setPinEnabled(enabled: Boolean) {
        viewModelScope.launch { store.setPinEnabled(enabled) }
    }

    fun setFingerprintUnlock(enabled: Boolean) {
        viewModelScope.launch { store.setFingerprintUnlock(enabled) }
    }

    fun setPinUsage(
        forSettings: Boolean? = null,
        forProtection: Boolean? = null,
        forUnblock: Boolean? = null,
        forHistory: Boolean? = null,
    ) {
        viewModelScope.launch {
            store.setPinUsage(
                forSettings = forSettings,
                forProtection = forProtection,
                forUnblock = forUnblock,
                forHistory = forHistory,
            )
        }
    }

    fun clearPin() {
        viewModelScope.launch { store.clearPin() }
    }

    // ----------------------------------------------------------------- vpn

    fun startSiteFilter() {
        val context = getApplication<Application>()
        val intent = Intent(context, SiteFilterVpnService::class.java)
            .setAction(SiteFilterVpnService.ACTION_START)
        ContextCompat.startForegroundService(context, intent)
    }

    fun stopSiteFilter() {
        val context = getApplication<Application>()
        val intent = Intent(context, SiteFilterVpnService::class.java)
            .setAction(SiteFilterVpnService.ACTION_STOP)
            .putExtra(SiteFilterVpnService.EXTRA_PIN_VERIFIED, true)
        context.startService(intent)
    }
}
