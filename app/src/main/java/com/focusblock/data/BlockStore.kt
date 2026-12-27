package com.focusblock.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Context.prefs by preferencesDataStore(name = "focus_block")

data class BlockState(
    val blockedApps: Set<String> = emptySet(),
    val appBlockEnabled: Boolean = true,
    val siteFilterEnabled: Boolean = false,
    val adBlockEnabled: Boolean = true,
    val blockPopupsRedirects: Boolean = true,
    val blockStrictTrackers: Boolean = true,
    val blockAggressiveAdHosts: Boolean = false,
    val adultBlockEnabled: Boolean = true,
    val blockSocial: Boolean = false,
    val blockGaming: Boolean = false,
    val blockGambling: Boolean = false,
    val customDomains: Set<String> = emptySet(),
    val keywords: Set<String> = emptySet(),
    val pinHash: String? = null,
    val pinEnabled: Boolean = false,
    val pinLength: Int = 4,
    val fingerprintUnlock: Boolean = false,
    val pinForSettings: Boolean = true,
    val pinForProtection: Boolean = true,
    val pinForUnblock: Boolean = true,
    val pinForHistory: Boolean = false,
    val blockCount: Int = 0,
    val adsBlockedCount: Int = 0,
    val trackersBlockedCount: Int = 0,
    val blockCounts: Map<String, Int> = emptyMap(),
    val adBlockCounts: Map<String, Int> = emptyMap(),
    val dailyStats: Map<String, Pair<Int, Int>> = emptyMap(),
    val hourlyStats: Map<Int, Pair<Int, Int>> = emptyMap(),
    val recentHistory: List<String> = emptyList(),
    val restartProtection: Boolean = true,
    val themeMode: String = THEME_DARK,
    val accentTheme: String = "lime",
    val blockTitle: String = DEFAULT_BLOCK_TITLE,
    val blockMessage: String = DEFAULT_BLOCK_MESSAGE,
    val blockButtonText: String = DEFAULT_BLOCK_BUTTON,
    val randomQuotesEnabled: Boolean = true,
    val blockBackgroundPath: String? = null,
    val blockBackgroundDim: Float = DEFAULT_BLOCK_BG_DIM,
    val blockGoalEnabled: Boolean = false,
    val blockGoalText: String = "",
    val blockCardStyle: String = CARD_CHECKPOINT,
    val mindfulPauseEnabled: Boolean = false,
    val hapticPulseEnabled: Boolean = false,
    val quoteCategory: String = QUOTE_CAT_ALL,
    val customQuotes: List<String> = emptyList(),
    val blockMinimalMode: Boolean = false,
    val strictModeUntilMs: Long = 0L,
    val strictLockoutUntilMs: Long = 0L,
    val strictScheduleEnabled: Boolean = false,
    val strictScheduleStartMin: Int = 9 * 60,
    val strictScheduleEndMin: Int = 17 * 60,
    val strictSchedules: List<StrictScheduleItem> = emptyList(),
) {
    val anyCategoryOn: Boolean
        get() = adBlockEnabled || adultBlockEnabled || blockSocial || blockGaming || blockGambling

    val isPinActive: Boolean
        get() = pinHash != null && pinEnabled

    fun isStrictScheduleActiveNow(nowMs: Long = System.currentTimeMillis()): Boolean =
        strictSchedules.any { it.enabled && isWithinDailyWindow(nowMs, it.startMin, it.endMin, it.repeatDays) } ||
            (strictSchedules.isEmpty() && strictScheduleEnabled && isWithinDailyWindow(nowMs, strictScheduleStartMin, strictScheduleEndMin))

    fun isStrictModeActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        strictModeUntilMs > nowMs || isStrictScheduleActiveNow(nowMs)

    fun effectiveStrictEndMs(nowMs: Long = System.currentTimeMillis()): Long {
        val timerEnd = if (strictModeUntilMs > nowMs) strictModeUntilMs else 0L
        var schedEnd = 0L
        strictSchedules.forEach { item ->
            if (item.enabled && isWithinDailyWindow(nowMs, item.startMin, item.endMin, item.repeatDays)) {
                schedEnd = maxOf(schedEnd, nextScheduleEndMs(nowMs, item.endMin))
            }
        }
        if (strictSchedules.isEmpty() && strictScheduleEnabled && isWithinDailyWindow(nowMs, strictScheduleStartMin, strictScheduleEndMin)) {
            schedEnd = maxOf(schedEnd, nextScheduleEndMs(nowMs, strictScheduleEndMin))
        }
        return maxOf(timerEnd, schedEnd)
    }

    fun isStrictLockoutActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        isStrictModeActive(nowMs) && strictLockoutUntilMs > nowMs

    fun strictLockoutRemainingSeconds(nowMs: Long = System.currentTimeMillis()): Int =
        if (!isStrictLockoutActive(nowMs)) 0
        else (((strictLockoutUntilMs - nowMs) + 999L) / 1000L).toInt().coerceAtLeast(1)

    fun strictModeRemainingLabel(nowMs: Long = System.currentTimeMillis()): String {
        val endMs = effectiveStrictEndMs(nowMs)
        val diff = (endMs - nowMs).coerceAtLeast(0L)
        if (diff <= 0L) return ""
        val totalMinutes = ((diff + 59_999L) / 60_000L).toInt()
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val mins = totalMinutes % 60
        return when {
            days > 0 -> if (hours > 0) "${days}d ${hours}h left" else "${days}d left"
            hours > 0 -> if (mins > 0) "${hours}h ${mins}m left" else "${hours}h left"
            else -> "${mins.coerceAtLeast(1)}m left"
        }
    }

    fun toBlockScreenConfig(): BlockScreenConfig = BlockScreenConfig(
        title = blockTitle,
        message = blockMessage,
        buttonText = blockButtonText,
        randomQuotesEnabled = randomQuotesEnabled,
        backgroundPath = blockBackgroundPath,
        backgroundDim = blockBackgroundDim,
        goalEnabled = blockGoalEnabled,
        goalText = blockGoalText,
        cardStyle = blockCardStyle,
        mindfulPauseEnabled = mindfulPauseEnabled,
        hapticPulseEnabled = hapticPulseEnabled,
        quoteCategory = quoteCategory,
        customQuotes = customQuotes,
        minimalMode = blockMinimalMode,
    )

    companion object {
        const val THEME_DARK = "dark"
        const val THEME_LIGHT = "light"
        const val THEME_SYSTEM = "system"
        const val DEFAULT_BLOCK_TITLE = "Blocked"
        const val DEFAULT_BLOCK_MESSAGE =
            "A few minutes of distraction can cost hours of progress."
        const val DEFAULT_BLOCK_BUTTON = "Stay on track"
        const val DEFAULT_BLOCK_BG_DIM = 0.58f
        const val STRICT_LOCKOUT_DURATION_MS = 7L * 60_000L

        val ALL_DAYS: Set<Int> = setOf(
            Calendar.SUNDAY,
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY,
            Calendar.SATURDAY,
        )

        val WEEKDAYS: Set<Int> = setOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY,
        )

        val WEEKENDS: Set<Int> = setOf(Calendar.SATURDAY, Calendar.SUNDAY)

        val ORDERED_DAYS: List<Pair<Int, String>> = listOf(
            Calendar.MONDAY to "Mon",
            Calendar.TUESDAY to "Tue",
            Calendar.WEDNESDAY to "Wed",
            Calendar.THURSDAY to "Thu",
            Calendar.FRIDAY to "Fri",
            Calendar.SATURDAY to "Sat",
            Calendar.SUNDAY to "Sun",
        )

        fun formatRepeatDays(days: Set<Int>): String = when {
            days.size >= 7 || days.containsAll(ALL_DAYS) -> "Every day"
            days == WEEKDAYS -> "Weekdays"
            days == WEEKENDS -> "Weekends"
            days.isEmpty() -> "No days"
            else -> ORDERED_DAYS.filter { it.first in days }.joinToString(", ") { it.second }
        }

        fun isWithinDailyWindow(
            nowMs: Long,
            startMin: Int,
            endMin: Int,
            repeatDays: Set<Int> = ALL_DAYS,
        ): Boolean {
            if (startMin == endMin || repeatDays.isEmpty()) return false
            val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
            val currentMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val today = cal.get(Calendar.DAY_OF_WEEK)
            return if (startMin < endMin) {
                today in repeatDays && currentMin in startMin until endMin
            } else {
                val yesterday = if (today == Calendar.SUNDAY) Calendar.SATURDAY else today - 1
                (currentMin >= startMin && today in repeatDays) ||
                    (currentMin < endMin && yesterday in repeatDays)
            }
        }

        fun nextScheduleEndMs(nowMs: Long, endMin: Int): Long {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
            cal.set(Calendar.HOUR_OF_DAY, endMin / 60)
            cal.set(Calendar.MINUTE, endMin % 60)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (cal.timeInMillis <= nowMs) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return cal.timeInMillis
        }

        fun nextScheduleStartMs(
            nowMs: Long,
            startMin: Int,
            repeatDays: Set<Int> = ALL_DAYS,
        ): Long? {
            if (repeatDays.isEmpty()) return null
            val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
            cal.set(Calendar.HOUR_OF_DAY, startMin / 60)
            cal.set(Calendar.MINUTE, startMin % 60)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            for (dayOffset in 0..7) {
                if (cal.timeInMillis > nowMs && cal.get(Calendar.DAY_OF_WEEK) in repeatDays) {
                    return cal.timeInMillis
                }
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return null
        }

        fun formatShortCountdown(diffMs: Long): String {
            val totalMins = ((diffMs.coerceAtLeast(0L) + 59_999L) / 60_000L).toInt()
            if (totalMins <= 0) return "now"
            val days = totalMins / (24 * 60)
            val hours = (totalMins % (24 * 60)) / 60
            val mins = totalMins % 60
            return when {
                days > 0 -> if (hours > 0) "${days}d ${hours}h" else "${days}d"
                hours > 0 -> if (mins > 0) "${hours}h ${mins}m" else "${hours}h"
                else -> "${mins}m"
            }
        }

        fun formatMinutesOfDay(minutes: Int): String {
            val m = ((minutes % (24 * 60)) + (24 * 60)) % (24 * 60)
            val hour24 = m / 60
            val min = m % 60
            val amPm = if (hour24 < 12) "AM" else "PM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            return String.format(Locale.US, "%d:%02d %s", hour12, min, amPm)
        }

        const val CARD_CHECKPOINT = "checkpoint"
        const val CARD_TODAY_WINS = "today_wins"
        const val CARD_HIDDEN = "hidden"

        const val QUOTE_CAT_ALL = "All"
        const val QUOTE_CAT_DISCIPLINE = "Discipline"
        const val QUOTE_CAT_STUDY = "Study/Work"
        const val QUOTE_CAT_STOIC = "Stoic"
        const val QUOTE_CAT_CALM = "Calm"
        const val QUOTE_CAT_CUSTOM = "My Quotes"

        val QUOTE_CATEGORIES = listOf(
            QUOTE_CAT_ALL,
            QUOTE_CAT_DISCIPLINE,
            QUOTE_CAT_STUDY,
            QUOTE_CAT_STOIC,
            QUOTE_CAT_CALM,
            QUOTE_CAT_CUSTOM,
        )

        data class MotivationalQuote(
            val prefix: String,
            val highlight: String,
            val category: String,
        )

        val CATEGORIZED_QUOTES: List<MotivationalQuote> = listOf(
            MotivationalQuote("A few minutes of distraction can cost ", "hours of progress.", QUOTE_CAT_STUDY),
            MotivationalQuote("Every time you resist an urge, you build ", "stronger self-control.", QUOTE_CAT_DISCIPLINE),
            MotivationalQuote("Your future self will thank you for ", "staying focused today.", QUOTE_CAT_STUDY),
            MotivationalQuote("Short-term scrolling steals ", "long-term goals.", QUOTE_CAT_DISCIPLINE),
            MotivationalQuote("Discipline is choosing what you want most over ", "what you want now.", QUOTE_CAT_STOIC),
            MotivationalQuote("You didn't come this far to ", "lose focus now.", QUOTE_CAT_DISCIPLINE),
            MotivationalQuote("Protect your attention — it's your ", "most valuable asset.", QUOTE_CAT_STUDY),
            MotivationalQuote("One small pause here saves ", "an hour of regret.", QUOTE_CAT_CALM),
            MotivationalQuote("Stay present. What you're avoiding is ", "more important than this.", QUOTE_CAT_CALM),
            MotivationalQuote("The urge will pass in 60 seconds, but ", "your progress stays.", QUOTE_CAT_CALM),
            MotivationalQuote("Don't trade your best energy for ", "cheap dopamine.", QUOTE_CAT_DISCIPLINE),
            MotivationalQuote("Great work happens when you ", "refuse easy distractions.", QUOTE_CAT_STUDY),
            MotivationalQuote("Win this moment and you ", "win the day.", QUOTE_CAT_STOIC),
            MotivationalQuote("Silence the noise so you can ", "hear your own ambition.", QUOTE_CAT_STOIC),
            MotivationalQuote("Focus is a superpower — ", "guard it closely.", QUOTE_CAT_DISCIPLINE),
            MotivationalQuote("Control your mind, or ", "it will control you.", QUOTE_CAT_STOIC),
            MotivationalQuote("Breathe in calm, ", "let the urge fade.", QUOTE_CAT_CALM),
        )

        val MOTIVATIONAL_QUOTES: List<Pair<String, String>> =
            CATEGORIZED_QUOTES.map { it.prefix to it.highlight }

        fun quotesForSelection(category: String, customQuotes: List<String>): List<Pair<String, String>> {
            val userPairs = customQuotes.filter { it.isNotBlank() }.map { it.trim() to "" }
            if (category == QUOTE_CAT_CUSTOM) {
                return userPairs.ifEmpty { MOTIVATIONAL_QUOTES }
            }
            val filtered = if (category == QUOTE_CAT_ALL) {
                CATEGORIZED_QUOTES
            } else {
                CATEGORIZED_QUOTES.filter { it.category == category }.ifEmpty { CATEGORIZED_QUOTES }
            }.map { it.prefix to it.highlight }
            return if (category == QUOTE_CAT_ALL) filtered + userPairs else filtered
        }
    }
}

data class StrictScheduleItem(
    val id: String,
    val startMin: Int,
    val endMin: Int,
    val enabled: Boolean = true,
    val repeatDays: Set<Int> = BlockState.ALL_DAYS,
)

data class BlockScreenConfig(
    val title: String = BlockState.DEFAULT_BLOCK_TITLE,
    val message: String = BlockState.DEFAULT_BLOCK_MESSAGE,
    val buttonText: String = BlockState.DEFAULT_BLOCK_BUTTON,
    val randomQuotesEnabled: Boolean = true,
    val backgroundPath: String? = null,
    val backgroundDim: Float = BlockState.DEFAULT_BLOCK_BG_DIM,
    val goalEnabled: Boolean = false,
    val goalText: String = "",
    val cardStyle: String = BlockState.CARD_CHECKPOINT,
    val mindfulPauseEnabled: Boolean = false,
    val hapticPulseEnabled: Boolean = false,
    val quoteCategory: String = BlockState.QUOTE_CAT_ALL,
    val customQuotes: List<String> = emptyList(),
    val minimalMode: Boolean = false,
)

/**
 * All settings live in a private on-device DataStore file. Nothing is uploaded
 * anywhere: the app has no server and no analytics.
 */
class BlockStore private constructor(private val context: Context) {

    companion object {
        private val KEY_APPS = stringSetPreferencesKey("blocked_apps")
        private val KEY_APP_ENABLED = booleanPreferencesKey("app_block_enabled")
        private val KEY_SITE_FILTER = booleanPreferencesKey("site_filter_enabled")
        private val KEY_AD_BLOCK = booleanPreferencesKey("ad_block_enabled")
        private val KEY_BLOCK_POPUPS_REDIRECTS = booleanPreferencesKey("block_popups_redirects")
        private val KEY_BLOCK_STRICT_TRACKERS = booleanPreferencesKey("block_strict_trackers")
        private val KEY_BLOCK_AGGRESSIVE_AD_HOSTS = booleanPreferencesKey("block_aggressive_ad_hosts")
        private val KEY_ADULT = booleanPreferencesKey("adult_block_enabled")
        private val KEY_SOCIAL = booleanPreferencesKey("block_social")
        private val KEY_GAMING = booleanPreferencesKey("block_gaming")
        private val KEY_GAMBLING = booleanPreferencesKey("block_gambling")
        private val KEY_DOMAINS = stringSetPreferencesKey("custom_domains")
        private val KEY_KEYWORDS = stringSetPreferencesKey("keywords")
        private val KEY_PIN = stringPreferencesKey("pin")
        private val KEY_PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        private val KEY_PIN_LENGTH = intPreferencesKey("pin_length")
        private val KEY_FINGERPRINT_UNLOCK = booleanPreferencesKey("fingerprint_unlock")
        private val KEY_PIN_FOR_SETTINGS = booleanPreferencesKey("pin_for_settings")
        private val KEY_PIN_FOR_PROTECTION = booleanPreferencesKey("pin_for_protection")
        private val KEY_PIN_FOR_UNBLOCK = booleanPreferencesKey("pin_for_unblock")
        private val KEY_PIN_FOR_HISTORY = booleanPreferencesKey("pin_for_history")
        private val KEY_BLOCK_COUNT = intPreferencesKey("block_count")
        private val KEY_ADS_BLOCKED = intPreferencesKey("ads_blocked_count")
        private val KEY_TRACKERS_BLOCKED = intPreferencesKey("trackers_blocked_count")
        private val KEY_COUNTS = stringSetPreferencesKey("block_counts")
        private val KEY_AD_COUNTS = stringSetPreferencesKey("ad_block_counts")
        private val KEY_DAILY_STATS = stringSetPreferencesKey("daily_stats")
        private val KEY_HOURLY_STATS = stringSetPreferencesKey("hourly_stats")
        private val KEY_HISTORY = stringPreferencesKey("recent_history")
        private val KEY_RESTART = booleanPreferencesKey("restart_protection")
        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_ACCENT_THEME = stringPreferencesKey("accent_theme")
        private val KEY_BLOCK_TITLE = stringPreferencesKey("block_title")
        private val KEY_BLOCK_MESSAGE = stringPreferencesKey("block_message")
        private val KEY_BLOCK_BUTTON = stringPreferencesKey("block_button_text")
        private val KEY_RANDOM_QUOTES = booleanPreferencesKey("random_quotes_enabled")
        private val KEY_BLOCK_BG_PATH = stringPreferencesKey("block_background_path")
        private val KEY_BLOCK_BG_DIM = stringPreferencesKey("block_background_dim")
        private val KEY_BLOCK_GOAL_ENABLED = booleanPreferencesKey("block_goal_enabled")
        private val KEY_BLOCK_GOAL_TEXT = stringPreferencesKey("block_goal_text")
        private val KEY_BLOCK_CARD_STYLE = stringPreferencesKey("block_card_style")
        private val KEY_MINDFUL_PAUSE = booleanPreferencesKey("mindful_pause_enabled")
        private val KEY_HAPTIC_PULSE = booleanPreferencesKey("haptic_pulse_enabled")
        private val KEY_QUOTE_CATEGORY = stringPreferencesKey("quote_category")
        private val KEY_CUSTOM_QUOTES = stringPreferencesKey("custom_quotes")
        private val KEY_BLOCK_MINIMAL = booleanPreferencesKey("block_minimal_mode")
        private val KEY_STRICT_MODE_UNTIL = longPreferencesKey("strict_mode_until_ms")
        private val KEY_STRICT_LOCKOUT_UNTIL = longPreferencesKey("strict_lockout_until_ms")
        private val KEY_STRICT_SCHED_ENABLED = booleanPreferencesKey("strict_schedule_enabled")
        private val KEY_STRICT_SCHED_START = intPreferencesKey("strict_schedule_start_min")
        private val KEY_STRICT_SCHED_END = intPreferencesKey("strict_schedule_end_min")
        private val KEY_STRICT_SCHEDULES = stringPreferencesKey("strict_schedules_list")

        @Volatile
        private var instance: BlockStore? = null

        fun get(context: Context): BlockStore =
            instance ?: synchronized(this) {
                instance ?: BlockStore(context.applicationContext).also { instance = it }
            }

        /** Accepts "https://www.Example.com/some/path" and returns "example.com". */
        fun normalizeDomain(input: String): String? {
            var d = input.trim().lowercase()
            if (d.isEmpty()) return null
            d = d.removePrefix("http://").removePrefix("https://")
            d = d.substringBefore('/').substringBefore('?').substringBefore('#')
            d = d.substringBefore(':')
            d = d.removePrefix("www.")
            if (d.isEmpty() || d.contains(' ') || !d.contains('.')) return null
            if (d.startsWith('.') || d.endsWith('.')) return null
            return d
        }

        fun sha256(value: String): String =
            MessageDigest.getInstance("SHA-256")
                .digest(value.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
    }

    val state: Flow<BlockState> = context.prefs.data
        .catch { emit(emptyPreferences()) }
        .map { p ->
            BlockState(
                blockedApps = p[KEY_APPS] ?: emptySet(),
                appBlockEnabled = p[KEY_APP_ENABLED] ?: true,
                siteFilterEnabled = p[KEY_SITE_FILTER] ?: false,
                adBlockEnabled = p[KEY_AD_BLOCK] ?: true,
                blockPopupsRedirects = p[KEY_BLOCK_POPUPS_REDIRECTS] ?: true,
                blockStrictTrackers = p[KEY_BLOCK_STRICT_TRACKERS] ?: true,
                blockAggressiveAdHosts = p[KEY_BLOCK_AGGRESSIVE_AD_HOSTS] ?: false,
                adultBlockEnabled = p[KEY_ADULT] ?: true,
                blockSocial = p[KEY_SOCIAL] ?: false,
                blockGaming = p[KEY_GAMING] ?: false,
                blockGambling = p[KEY_GAMBLING] ?: false,
                customDomains = p[KEY_DOMAINS] ?: emptySet(),
                keywords = p[KEY_KEYWORDS] ?: emptySet(),
                pinHash = p[KEY_PIN],
                pinEnabled = p[KEY_PIN_ENABLED] ?: (p[KEY_PIN] != null),
                pinLength = p[KEY_PIN_LENGTH] ?: 4,
                fingerprintUnlock = p[KEY_FINGERPRINT_UNLOCK] ?: false,
                pinForSettings = p[KEY_PIN_FOR_SETTINGS] ?: true,
                pinForProtection = p[KEY_PIN_FOR_PROTECTION] ?: true,
                pinForUnblock = p[KEY_PIN_FOR_UNBLOCK] ?: true,
                pinForHistory = p[KEY_PIN_FOR_HISTORY] ?: false,
                blockCount = p[KEY_BLOCK_COUNT] ?: 0,
                adsBlockedCount = p[KEY_ADS_BLOCKED] ?: 0,
                trackersBlockedCount = p[KEY_TRACKERS_BLOCKED] ?: 0,
                blockCounts = parseCounts(p[KEY_COUNTS] ?: emptySet()),
                adBlockCounts = parseCounts(p[KEY_AD_COUNTS] ?: emptySet()),
                dailyStats = parseDailyStats(p[KEY_DAILY_STATS] ?: emptySet()),
                hourlyStats = parseHourlyStats(p[KEY_HOURLY_STATS] ?: emptySet()),
                recentHistory = (p[KEY_HISTORY] ?: "")
                    .split('\n')
                    .filter { it.isNotBlank() },
                restartProtection = p[KEY_RESTART] ?: true,
                themeMode = p[KEY_THEME] ?: BlockState.THEME_DARK,
                accentTheme = p[KEY_ACCENT_THEME] ?: "lime",
                blockTitle = p[KEY_BLOCK_TITLE]
                    ?.takeUnless { it == "Website Blocked" }
                    ?: BlockState.DEFAULT_BLOCK_TITLE,
                blockMessage = p[KEY_BLOCK_MESSAGE]
                    ?.takeUnless {
                        it == "You set this up on purpose. Change the list in Blocker if you really want it back."
                    }
                    ?: BlockState.DEFAULT_BLOCK_MESSAGE,
                blockButtonText = p[KEY_BLOCK_BUTTON]
                    ?.takeUnless { it == "Go to home screen" }
                    ?: BlockState.DEFAULT_BLOCK_BUTTON,
                randomQuotesEnabled = p[KEY_RANDOM_QUOTES] ?: true,
                blockBackgroundPath = p[KEY_BLOCK_BG_PATH],
                blockBackgroundDim = (p[KEY_BLOCK_BG_DIM]?.toFloatOrNull() ?: BlockState.DEFAULT_BLOCK_BG_DIM)
                    .coerceIn(0.15f, 0.85f),
                blockGoalEnabled = p[KEY_BLOCK_GOAL_ENABLED] ?: false,
                blockGoalText = p[KEY_BLOCK_GOAL_TEXT] ?: "",
                blockCardStyle = p[KEY_BLOCK_CARD_STYLE] ?: BlockState.CARD_CHECKPOINT,
                mindfulPauseEnabled = p[KEY_MINDFUL_PAUSE] ?: false,
                hapticPulseEnabled = p[KEY_HAPTIC_PULSE] ?: false,
                quoteCategory = p[KEY_QUOTE_CATEGORY] ?: BlockState.QUOTE_CAT_ALL,
                customQuotes = (p[KEY_CUSTOM_QUOTES] ?: "")
                    .split('\n')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() },
                blockMinimalMode = p[KEY_BLOCK_MINIMAL] ?: false,
                strictModeUntilMs = p[KEY_STRICT_MODE_UNTIL] ?: 0L,
                strictLockoutUntilMs = p[KEY_STRICT_LOCKOUT_UNTIL] ?: 0L,
                strictScheduleEnabled = p[KEY_STRICT_SCHED_ENABLED] ?: false,
                strictScheduleStartMin = p[KEY_STRICT_SCHED_START] ?: (9 * 60),
                strictScheduleEndMin = p[KEY_STRICT_SCHED_END] ?: (17 * 60),
                strictSchedules = loadStrictSchedules(p),
            )
        }

    private fun loadStrictSchedules(p: androidx.datastore.preferences.core.Preferences): List<StrictScheduleItem> {
        val raw = p[KEY_STRICT_SCHEDULES]
        if (raw != null) return parseStrictSchedules(raw)
        val legacyEnabled = p[KEY_STRICT_SCHED_ENABLED] ?: false
        val legacyStart = p[KEY_STRICT_SCHED_START]
        val legacyEnd = p[KEY_STRICT_SCHED_END]
        return if (legacyEnabled || legacyStart != null || legacyEnd != null) {
            listOf(
                StrictScheduleItem(
                    id = "default",
                    startMin = (legacyStart ?: (9 * 60)).coerceIn(0, 24 * 60 - 1),
                    endMin = (legacyEnd ?: (17 * 60)).coerceIn(0, 24 * 60 - 1),
                    enabled = legacyEnabled,
                ),
            )
        } else {
            emptyList()
        }
    }

    private fun parseStrictSchedules(raw: String): List<StrictScheduleItem> {
        if (raw.isBlank()) return emptyList()
        return raw.split(';').mapNotNull { entry ->
            val parts = entry.split(',')
            if (parts.size !in 4..5) null
            else {
                val id = parts[0].trim()
                val start = parts[1].toIntOrNull()?.coerceIn(0, 24 * 60 - 1) ?: return@mapNotNull null
                val end = parts[2].toIntOrNull()?.coerceIn(0, 24 * 60 - 1) ?: return@mapNotNull null
                val enabled = parts[3].toBooleanStrictOrNull() ?: true
                val days = if (parts.size == 5 && parts[4].isNotBlank()) {
                    parts[4].split('|').mapNotNull { it.toIntOrNull() }
                        .filter { it in Calendar.SUNDAY..Calendar.SATURDAY }
                        .toSet()
                        .ifEmpty { BlockState.ALL_DAYS }
                } else {
                    BlockState.ALL_DAYS
                }
                if (id.isEmpty()) null else StrictScheduleItem(id, start, end, enabled, days)
            }
        }
    }

    private fun serializeStrictSchedules(items: List<StrictScheduleItem>): String =
        items.joinToString(";") {
            "${it.id},${it.startMin},${it.endMin},${it.enabled},${it.repeatDays.sorted().joinToString("|")}"
        }

    private fun parseCounts(raw: Set<String>): Map<String, Int> =
        raw.mapNotNull { entry ->
            val split = entry.lastIndexOf('|')
            if (split <= 0) null
            else entry.substring(0, split) to (entry.substring(split + 1).toIntOrNull() ?: 0)
        }.toMap()

    private fun parseDailyStats(raw: Set<String>): Map<String, Pair<Int, Int>> =
        raw.mapNotNull { entry ->
            val parts = entry.split('|')
            if (parts.size != 3) null
            else {
                val attempts = parts[1].toIntOrNull() ?: 0
                val ads = parts[2].toIntOrNull() ?: 0
                parts[0] to (attempts to ads)
            }
        }.toMap()

    private fun parseHourlyStats(raw: Set<String>): Map<Int, Pair<Int, Int>> {
        val today = todayKey()
        return raw.mapNotNull { entry ->
            val parts = entry.split('|')
            if (parts.size != 4 || parts[0] != today) null
            else {
                val hour = parts[1].toIntOrNull() ?: return@mapNotNull null
                val attempts = parts[2].toIntOrNull() ?: 0
                val ads = parts[3].toIntOrNull() ?: 0
                hour to (attempts to ads)
            }
        }.toMap()
    }

    private fun updateHourlyBucket(
        raw: Set<String>,
        attemptsDelta: Int,
        adsDelta: Int,
    ): Set<String> {
        val today = todayKey()
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val prefix = "$today|$hour|"
        val todayEntries = raw.filter { it.startsWith("$today|") }.toSet()
        val existing = todayEntries.firstOrNull { it.startsWith(prefix) }
        val parts = existing?.split('|')
        val curAttempts = parts?.getOrNull(2)?.toIntOrNull() ?: 0
        val curAds = parts?.getOrNull(3)?.toIntOrNull() ?: 0
        val cleaned = if (existing != null) todayEntries - existing else todayEntries
        return cleaned + "$today|$hour|${curAttempts + attemptsDelta}|${curAds + adsDelta}"
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun updateDailyBucket(
        raw: Set<String>,
        attemptsDelta: Int,
        adsDelta: Int,
    ): Set<String> {
        val today = todayKey()
        val existing = raw.firstOrNull { it.startsWith("$today|") }
        val parts = existing?.split('|')
        val curAttempts = parts?.getOrNull(1)?.toIntOrNull() ?: 0
        val curAds = parts?.getOrNull(2)?.toIntOrNull() ?: 0
        val cleaned = if (existing != null) raw - existing else raw
        return cleaned + "$today|${curAttempts + attemptsDelta}|${curAds + adsDelta}"
    }

    suspend fun setAppBlocked(packageName: String, blocked: Boolean) {
        context.prefs.edit { p ->
            val current = p[KEY_APPS] ?: emptySet()
            p[KEY_APPS] = if (blocked) current + packageName else current - packageName
        }
    }

    suspend fun setAppBlockEnabled(enabled: Boolean) {
        context.prefs.edit { it[KEY_APP_ENABLED] = enabled }
    }

    suspend fun setSiteFilterEnabled(enabled: Boolean) {
        context.prefs.edit { it[KEY_SITE_FILTER] = enabled }
    }

    suspend fun setAdBlockEnabled(enabled: Boolean) {
        context.prefs.edit { it[KEY_AD_BLOCK] = enabled }
    }

    suspend fun setAdBlockOptions(
        popupsRedirects: Boolean? = null,
        strictTrackers: Boolean? = null,
        aggressiveAdHosts: Boolean? = null,
    ) {
        context.prefs.edit { p ->
            popupsRedirects?.let { p[KEY_BLOCK_POPUPS_REDIRECTS] = it }
            strictTrackers?.let { p[KEY_BLOCK_STRICT_TRACKERS] = it }
            aggressiveAdHosts?.let { p[KEY_BLOCK_AGGRESSIVE_AD_HOSTS] = it }
        }
    }

    suspend fun setAdultBlockEnabled(enabled: Boolean) {
        context.prefs.edit { it[KEY_ADULT] = enabled }
    }

    suspend fun setBlockSocial(enabled: Boolean) {
        context.prefs.edit { it[KEY_SOCIAL] = enabled }
    }

    suspend fun setBlockGaming(enabled: Boolean) {
        context.prefs.edit { it[KEY_GAMING] = enabled }
    }

    suspend fun setBlockGambling(enabled: Boolean) {
        context.prefs.edit { it[KEY_GAMBLING] = enabled }
    }

    suspend fun setRestartProtection(enabled: Boolean) {
        context.prefs.edit { it[KEY_RESTART] = enabled }
    }

    suspend fun enableStrictMode(durationMs: Long) {
        if (durationMs <= 0L) return
        val target = System.currentTimeMillis() + durationMs
        context.prefs.edit { p ->
            val current = p[KEY_STRICT_MODE_UNTIL] ?: 0L
            if (target > current) p[KEY_STRICT_MODE_UNTIL] = target
        }
    }

    suspend fun setStrictSchedule(enabled: Boolean, startMin: Int, endMin: Int) {
        context.prefs.edit { p ->
            p[KEY_STRICT_SCHED_ENABLED] = enabled
            p[KEY_STRICT_SCHED_START] = startMin.coerceIn(0, 24 * 60 - 1)
            p[KEY_STRICT_SCHED_END] = endMin.coerceIn(0, 24 * 60 - 1)
        }
    }

    suspend fun upsertStrictSchedule(item: StrictScheduleItem) {
        val normalized = item.copy(
            startMin = item.startMin.coerceIn(0, 24 * 60 - 1),
            endMin = item.endMin.coerceIn(0, 24 * 60 - 1),
        )
        context.prefs.edit { p ->
            val current = loadStrictSchedules(p).toMutableList()
            val idx = current.indexOfFirst { it.id == normalized.id }
            if (idx >= 0) current[idx] = normalized else current.add(normalized)
            p[KEY_STRICT_SCHEDULES] = serializeStrictSchedules(current)
            val firstEnabled = current.firstOrNull { it.enabled } ?: current.firstOrNull()
            p[KEY_STRICT_SCHED_ENABLED] = current.any { it.enabled }
            if (firstEnabled != null) {
                p[KEY_STRICT_SCHED_START] = firstEnabled.startMin
                p[KEY_STRICT_SCHED_END] = firstEnabled.endMin
            }
        }
    }

    suspend fun toggleStrictSchedule(id: String, enabled: Boolean) {
        context.prefs.edit { p ->
            val current = loadStrictSchedules(p).map {
                if (it.id == id) it.copy(enabled = enabled) else it
            }
            p[KEY_STRICT_SCHEDULES] = serializeStrictSchedules(current)
            p[KEY_STRICT_SCHED_ENABLED] = current.any { it.enabled }
        }
    }

    suspend fun deleteStrictSchedule(id: String) {
        context.prefs.edit { p ->
            val current = loadStrictSchedules(p).filterNot { it.id == id }
            p[KEY_STRICT_SCHEDULES] = serializeStrictSchedules(current)
            p[KEY_STRICT_SCHED_ENABLED] = current.any { it.enabled }
        }
    }

    suspend fun triggerStrictLockout(durationMs: Long = BlockState.STRICT_LOCKOUT_DURATION_MS) {
        val now = System.currentTimeMillis()
        val target = now + durationMs
        context.prefs.edit { p ->
            val strictUntil = p[KEY_STRICT_MODE_UNTIL] ?: 0L
            val timerEnd = if (strictUntil > now) strictUntil else 0L
            var schedEndMs = 0L
            loadStrictSchedules(p).forEach { item ->
                if (item.enabled && BlockState.isWithinDailyWindow(now, item.startMin, item.endMin, item.repeatDays)) {
                    schedEndMs = maxOf(schedEndMs, BlockState.nextScheduleEndMs(now, item.endMin))
                }
            }
            val effectiveEnd = maxOf(timerEnd, schedEndMs)
            if (effectiveEnd <= now) return@edit
            val currentLockout = p[KEY_STRICT_LOCKOUT_UNTIL] ?: 0L
            if (target > currentLockout) {
                p[KEY_STRICT_LOCKOUT_UNTIL] = target.coerceAtMost(effectiveEnd)
            }
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.prefs.edit { it[KEY_THEME] = mode }
    }

    suspend fun setAccentTheme(accent: String) {
        context.prefs.edit { it[KEY_ACCENT_THEME] = accent }
    }

    suspend fun setBlockScreen(config: BlockScreenConfig) {
        context.prefs.edit { p ->
            p[KEY_BLOCK_TITLE] = config.title.trim().ifEmpty { BlockState.DEFAULT_BLOCK_TITLE }
            p[KEY_BLOCK_MESSAGE] = config.message.trim().ifEmpty { BlockState.DEFAULT_BLOCK_MESSAGE }
            p[KEY_BLOCK_BUTTON] = config.buttonText.trim().ifEmpty { BlockState.DEFAULT_BLOCK_BUTTON }
            p[KEY_RANDOM_QUOTES] = config.randomQuotesEnabled
            if (config.backgroundPath.isNullOrBlank()) {
                p.remove(KEY_BLOCK_BG_PATH)
            } else {
                p[KEY_BLOCK_BG_PATH] = config.backgroundPath
            }
            p[KEY_BLOCK_BG_DIM] = config.backgroundDim.coerceIn(0.15f, 0.85f).toString()
            p[KEY_BLOCK_GOAL_ENABLED] = config.goalEnabled
            p[KEY_BLOCK_GOAL_TEXT] = config.goalText.trim()
            p[KEY_BLOCK_CARD_STYLE] = config.cardStyle
            p[KEY_MINDFUL_PAUSE] = config.mindfulPauseEnabled
            p[KEY_HAPTIC_PULSE] = config.hapticPulseEnabled
            p[KEY_QUOTE_CATEGORY] = config.quoteCategory
            p[KEY_CUSTOM_QUOTES] = config.customQuotes
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString("\n")
            p[KEY_BLOCK_MINIMAL] = config.minimalMode
        }
    }

    suspend fun addDomain(input: String): Boolean {
        val domain = normalizeDomain(input) ?: return false
        context.prefs.edit { p -> p[KEY_DOMAINS] = (p[KEY_DOMAINS] ?: emptySet()) + domain }
        return true
    }

    suspend fun removeDomain(domain: String) {
        context.prefs.edit { p -> p[KEY_DOMAINS] = (p[KEY_DOMAINS] ?: emptySet()) - domain }
    }

    suspend fun addKeyword(input: String): Boolean {
        val keyword = input.trim().lowercase()
        if (keyword.isEmpty()) return false
        context.prefs.edit { p -> p[KEY_KEYWORDS] = (p[KEY_KEYWORDS] ?: emptySet()) + keyword }
        return true
    }

    suspend fun removeKeyword(keyword: String) {
        context.prefs.edit { p -> p[KEY_KEYWORDS] = (p[KEY_KEYWORDS] ?: emptySet()) - keyword }
    }

    suspend fun recordBlock(packageName: String, historyLabel: String? = null) {
        context.prefs.edit { p ->
            p[KEY_BLOCK_COUNT] = (p[KEY_BLOCK_COUNT] ?: 0) + 1
            val current = p[KEY_COUNTS] ?: emptySet()
            val existing = current.firstOrNull { it.startsWith("$packageName|") }
            val count = existing?.substringAfter('|')?.toIntOrNull() ?: 0
            val cleaned = if (existing != null) current - existing else current
            p[KEY_COUNTS] = cleaned + "$packageName|${count + 1}"
            p[KEY_DAILY_STATS] = updateDailyBucket(
                p[KEY_DAILY_STATS] ?: emptySet(),
                attemptsDelta = 1,
                adsDelta = 0,
            )
            p[KEY_HOURLY_STATS] = updateHourlyBucket(
                p[KEY_HOURLY_STATS] ?: emptySet(),
                attemptsDelta = 1,
                adsDelta = 0,
            )

            val label = historyLabel ?: packageName
            val entry = "${System.currentTimeMillis()}|$label"
            val existingHistory = (p[KEY_HISTORY] ?: "")
                .split('\n')
                .filter { it.isNotBlank() }
            p[KEY_HISTORY] = (listOf(entry) + existingHistory).take(100).joinToString("\n")
        }
    }

    suspend fun addDnsBlocked(
        adsDelta: Int,
        trackersDelta: Int,
        perAppDeltas: Map<String, Int> = emptyMap(),
    ) {
        if (adsDelta <= 0 && trackersDelta <= 0 && perAppDeltas.isEmpty()) return
        context.prefs.edit { p ->
            if (adsDelta > 0) p[KEY_ADS_BLOCKED] = (p[KEY_ADS_BLOCKED] ?: 0) + adsDelta
            if (trackersDelta > 0) p[KEY_TRACKERS_BLOCKED] = (p[KEY_TRACKERS_BLOCKED] ?: 0) + trackersDelta
            if (perAppDeltas.isNotEmpty()) {
                val merged = parseCounts(p[KEY_AD_COUNTS] ?: emptySet()).toMutableMap()
                perAppDeltas.forEach { (pkg, delta) ->
                    if (delta > 0) merged[pkg] = (merged[pkg] ?: 0) + delta
                }
                p[KEY_AD_COUNTS] = merged.entries.map { "${it.key}|${it.value}" }.toSet()
            }
            p[KEY_DAILY_STATS] = updateDailyBucket(
                p[KEY_DAILY_STATS] ?: emptySet(),
                attemptsDelta = 0,
                adsDelta = adsDelta + trackersDelta,
            )
            p[KEY_HOURLY_STATS] = updateHourlyBucket(
                p[KEY_HOURLY_STATS] ?: emptySet(),
                attemptsDelta = 0,
                adsDelta = adsDelta + trackersDelta,
            )
        }
    }

    suspend fun clearHistory() {
        context.prefs.edit { it.remove(KEY_HISTORY) }
    }

    suspend fun resetStats() {
        context.prefs.edit { p ->
            p[KEY_BLOCK_COUNT] = 0
            p[KEY_ADS_BLOCKED] = 0
            p[KEY_TRACKERS_BLOCKED] = 0
            p[KEY_COUNTS] = emptySet()
            p[KEY_AD_COUNTS] = emptySet()
            p.remove(KEY_DAILY_STATS)
            p.remove(KEY_HOURLY_STATS)
            p.remove(KEY_HISTORY)
        }
    }

    suspend fun setPin(pin: String) {
        val salt = ByteArray(8).also { SecureRandom().nextBytes(it) }
            .joinToString("") { "%02x".format(it) }
        context.prefs.edit {
            it[KEY_PIN] = "$salt:${sha256(salt + pin)}"
            it[KEY_PIN_ENABLED] = true
            it[KEY_PIN_LENGTH] = if (pin.length >= 6) 6 else 4
        }
    }

    suspend fun setPinEnabled(enabled: Boolean) {
        context.prefs.edit { it[KEY_PIN_ENABLED] = enabled }
    }

    suspend fun setFingerprintUnlock(enabled: Boolean) {
        context.prefs.edit { it[KEY_FINGERPRINT_UNLOCK] = enabled }
    }

    suspend fun setPinUsage(
        forSettings: Boolean? = null,
        forProtection: Boolean? = null,
        forUnblock: Boolean? = null,
        forHistory: Boolean? = null,
    ) {
        context.prefs.edit { p ->
            forSettings?.let { p[KEY_PIN_FOR_SETTINGS] = it }
            forProtection?.let { p[KEY_PIN_FOR_PROTECTION] = it }
            forUnblock?.let { p[KEY_PIN_FOR_UNBLOCK] = it }
            forHistory?.let { p[KEY_PIN_FOR_HISTORY] = it }
        }
    }

    suspend fun clearPin() {
        context.prefs.edit {
            it.remove(KEY_PIN)
            it[KEY_PIN_ENABLED] = false
        }
    }

    /** Returns true when the PIN matches, or when no PIN is active. */
    suspend fun checkPin(pin: String): Boolean {
        val data = context.prefs.data.first()
        val enabled = data[KEY_PIN_ENABLED] ?: (data[KEY_PIN] != null)
        if (!enabled) return true
        val stored = data[KEY_PIN] ?: return true
        val parts = stored.split(":")
        if (parts.size != 2) return false
        val (salt, hash) = parts
        return sha256(salt + pin) == hash
    }
}
