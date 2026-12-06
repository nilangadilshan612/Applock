package com.example.applock

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable

data class AppItem(
    val appName: String,
    val packageName: String,
    val icon: Drawable,
    var isLocked: Boolean
)

object InstalledAppsHelper {

    fun getUserLaunchableApps(context: Context, lockedPackages: Set<String>): List<AppItem> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
        val apps = mutableListOf<AppItem>()

        for (info in resolveInfos) {
            val pkgName = info.activityInfo.packageName
            if (pkgName == context.packageName) continue // තමන්ගේ App Lock එක list එකට දාන්නේ නැහැ

            val name = info.loadLabel(pm).toString()
            val icon = info.loadIcon(pm)
            apps.add(
                AppItem(
                    appName = name,
                    packageName = pkgName,
                    icon = icon,
                    isLocked = lockedPackages.contains(pkgName)
                )
            )
        }

        return apps.sortedBy { it.appName.lowercase() }
    }
}
