package com.focusblock.data

import android.app.AppOpsManager
import android.content.Context
import android.os.Build
import android.os.Process
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class UsageBar(val label: String, val millis: Long, val highlight: Boolean = false)

/**
 * Screen-time numbers from Android's own usage stats. Needs the one-time
 * "Usage access" grant; without it everything reads as zero and the UI says so.
 */
object ScreenTime {

    private fun manager(context: Context) =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager

    fun hasAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun total(context: Context, start: Long, end: Long): Long = runCatching {
        manager(context).queryAndAggregateUsageStats(start, end)
            .values
            .sumOf { it.totalTimeInForeground }
    }.getOrDefault(0L)

    fun totalFor(context: Context, start: Long, end: Long, packages: Set<String>): Long {
        if (packages.isEmpty()) return 0L
        return runCatching {
            manager(context).queryAndAggregateUsageStats(start, end)
                .entries
                .filter { it.key in packages }
                .sumOf { it.value.totalTimeInForeground }
        }.getOrDefault(0L)
    }

    fun startOfToday(): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun startOfYesterday(): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = startOfToday()
        c.add(Calendar.DAY_OF_YEAR, -1)
        return c.timeInMillis
    }

    fun screenTimeToday(context: Context): Long =
        total(context, startOfToday(), System.currentTimeMillis())

    fun blockedAppTimeToday(context: Context, packages: Set<String>): Long =
        totalFor(context, startOfToday(), System.currentTimeMillis(), packages)

    /** Percentage change against yesterday, or null when yesterday was empty. */
    fun deltaPercent(context: Context): Int? =
        deltaPercent(
            today = total(context, startOfToday(), System.currentTimeMillis()),
            yesterday = total(context, startOfYesterday(), startOfToday()),
        )

    fun deltaPercent(today: Long, yesterday: Long): Int? {
        if (yesterday <= 0L) return null
        return (((today - yesterday).toDouble() / yesterday) * 100).toInt()
    }

    enum class Range { DAILY, WEEKLY, MONTHLY }

    fun bars(context: Context, range: Range): List<UsageBar> {
        val now = System.currentTimeMillis()
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val monthFormat = SimpleDateFormat("MMM", Locale.getDefault())

        return when (range) {
            Range.DAILY -> (6 downTo 0).map { offset ->
                val start = Calendar.getInstance().apply {
                    timeInMillis = startOfToday()
                    add(Calendar.DAY_OF_YEAR, -offset)
                }
                val end = (start.timeInMillis + 86_400_000L).coerceAtMost(now)
                UsageBar(
                    label = dayFormat.format(Date(start.timeInMillis)),
                    millis = total(context, start.timeInMillis, end),
                    highlight = offset == 0,
                )
            }

            Range.WEEKLY -> (6 downTo 0).map { offset ->
                val start = Calendar.getInstance().apply {
                    timeInMillis = startOfToday()
                    add(Calendar.DAY_OF_YEAR, -7 * (offset + 1))
                }
                val end = (start.timeInMillis + 7 * 86_400_000L).coerceAtMost(now)
                UsageBar(
                    label = SimpleDateFormat("d/M", Locale.getDefault()).format(Date(start.timeInMillis)),
                    millis = total(context, start.timeInMillis, end),
                    highlight = offset == 0,
                )
            }

            Range.MONTHLY -> (5 downTo 0).map { offset ->
                val start = Calendar.getInstance().apply {
                    timeInMillis = startOfToday()
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, -offset)
                }
                val end = (start.timeInMillis + 31 * 86_400_000L).coerceAtMost(now)
                UsageBar(
                    label = monthFormat.format(Date(start.timeInMillis)),
                    millis = total(context, start.timeInMillis, end),
                    highlight = offset == 0,
                )
            }
        }
    }
}
