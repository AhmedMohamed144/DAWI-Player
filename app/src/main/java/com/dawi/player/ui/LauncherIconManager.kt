package com.dawi.player.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import com.dawi.player.ui.theme.PulseTheme

object LauncherIconManager {
    const val ICON_COUNT = 10
    private const val TAG = "LauncherIconManager"
    private const val ALIAS_CLASS_PREFIX = "com.dawi.player.IconDawi"
    private val iconAssetsByTheme = listOf(11, 30, 1, 6, 3, 17, 9, 19, 20, 21)

    fun aliasClassName(index: Int): String {
        require(index in 1..ICON_COUNT) { "Launcher icon index must be between 1 and $ICON_COUNT." }
        return ALIAS_CLASS_PREFIX + index.toString().padStart(2, '0')
    }

    fun iconIndexForTheme(theme: PulseTheme): Int {
        val index = PulseTheme.selectable.indexOf(theme)
        return (if (index >= 0) index else 0) + 1
    }

    fun iconAssetIndexForTheme(theme: PulseTheme): Int =
        iconAssetsByTheme[iconIndexForTheme(theme) - 1]

    private fun resolveAliasClassNames(context: Context): Map<Int, String> {
        val resolved = mutableMapOf<Int, String>()
        try {
            val launcher = Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setPackage(context.packageName)
            val flags = PackageManager.GET_DISABLED_COMPONENTS or PackageManager.MATCH_DISABLED_COMPONENTS
            context.packageManager.queryIntentActivities(launcher, flags).forEach { info ->
                val name = info.activityInfo?.name ?: return@forEach
                val index = name.substringAfterLast(".IconDawi", "").toIntOrNull() ?: return@forEach
                if (index in 1..ICON_COUNT) resolved[index] = name
            }
        } catch (error: RuntimeException) {
            Log.w(TAG, "Could not enumerate launcher aliases; falling back to manifest names.", error)
        }
        return resolved
    }

    fun setLauncherIcon(context: Context, selected: Int) {
        require(selected in 1..ICON_COUNT) { "Launcher icon index must be between 1 and $ICON_COUNT." }
        val manager = context.packageManager
        val packageName = context.packageName
        val resolved = resolveAliasClassNames(context)
        fun componentFor(index: Int) = ComponentName(packageName, resolved[index] ?: aliasClassName(index))
        fun apply(index: Int, state: Int) {
            try {
                manager.setComponentEnabledSetting(componentFor(index), state, PackageManager.DONT_KILL_APP)
            } catch (error: IllegalArgumentException) {
                Log.w(TAG, "Launcher alias ${componentFor(index)} could not be toggled.", error)
            } catch (error: SecurityException) {
                Log.w(TAG, "Not allowed to toggle launcher alias ${componentFor(index)}.", error)
            }
        }
        apply(selected, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        for (index in 1..ICON_COUNT) {
            if (index != selected) apply(index, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
        }
    }
}

fun setLauncherIcon(context: Context, selected: Int) = LauncherIconManager.setLauncherIcon(context, selected)