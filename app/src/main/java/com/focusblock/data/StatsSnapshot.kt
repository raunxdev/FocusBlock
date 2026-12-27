package com.focusblock.data

enum class StatsRange(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
}

data class StatsSnapshot(
    val hasUsageAccess: Boolean = false,
    val screenTimeToday: Long = 0L,
    val deltaPercent: Int? = null,
    val bars: List<UsageBar> = emptyList(),
    val blockedTime: Long = 0L,
)
