package com.markettwits.selfupdater.thirdparty.api

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat

fun Context.getPackageInfo(): PackageInfo = packageManager.installedPackage(packageName, 0)

internal fun PackageManager.installedPackage(name: String, flags: Int): PackageInfo =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getPackageInfo(name, PackageManager.PackageInfoFlags.of(flags.toLong()))
    } else {
        @Suppress("DEPRECATION")
        getPackageInfo(name, flags)
    }

fun PackageInfo.buildNumber(): Long = PackageInfoCompat.getLongVersionCode(this)
