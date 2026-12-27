package com.focusblock.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

data class AppEntry(
    val packageName: String,
    val label: String,
    val isGame: Boolean = false,
)

object InstalledApps {

    @Suppress("DEPRECATION")
    fun load(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, 0)

        return resolved.asSequence()
            .mapNotNull { it.activityInfo?.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .map { info ->
                AppEntry(
                    packageName = info.packageName,
                    label = pm.getApplicationLabel(info).toString(),
                    isGame = info.category == android.content.pm.ApplicationInfo.CATEGORY_GAME,
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    /** Labels for every installed package, used by the statistics list. */
    fun labels(context: Context): Map<String, String> = runCatching {
        val pm = context.packageManager
        pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .associate { it.packageName to pm.getApplicationLabel(it).toString() }
    }.getOrDefault(emptyMap())
}
