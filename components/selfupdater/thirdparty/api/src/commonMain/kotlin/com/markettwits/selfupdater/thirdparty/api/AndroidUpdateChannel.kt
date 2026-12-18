package com.markettwits.selfupdater.thirdparty.api

import com.markettwits.version.InstallSource

enum class AndroidUpdateChannel { GooglePlay, GitHub }

/** Legacy builds default to Play; only an explicitly marked GitHub build can use sideload updates. */
fun selectAndroidUpdateChannel(buildChannel: String?, source: InstallSource?): AndroidUpdateChannel = when {
    source == InstallSource.GooglePlay -> AndroidUpdateChannel.GooglePlay
    buildChannel == "github" -> AndroidUpdateChannel.GitHub
    else -> AndroidUpdateChannel.GooglePlay
}
