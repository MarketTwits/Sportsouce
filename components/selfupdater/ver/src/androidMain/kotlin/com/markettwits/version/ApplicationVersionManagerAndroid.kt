package com.markettwits.version

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat

class ApplicationVersionManagerAndroid(
    context: Context
) : ApplicationVersionManager {

    private val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0)
    }

    override fun currentDistribution(): ApplicationVersion =
        ApplicationVersion(
            versionName = packageInfo.versionName ?: "",
            versionBuildNumber = PackageInfoCompat.getLongVersionCode(packageInfo).toString(),
        )
}
