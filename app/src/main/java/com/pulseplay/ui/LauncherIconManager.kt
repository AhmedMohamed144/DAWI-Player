package com.pulseplay.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.pulseplay.BuildConfig

fun setLauncherIcon(context: Context, selected: Int) {
    require(selected in 1..30) { "Launcher icon index must be between 1 and 30." }
    val manager = context.packageManager
    val componentNames = (1..30).map { index ->
        val suffix = "%02d".format(index)
        ComponentName(BuildConfig.APPLICATION_ID, "com.pulseplay.IconDawi$suffix")
    }
    manager.setComponentEnabledSetting(
        componentNames[selected - 1],
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        PackageManager.DONT_KILL_APP,
    )
    componentNames.forEachIndexed { index, component ->
        if (index != selected - 1) {
            manager.setComponentEnabledSetting(
                component,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
