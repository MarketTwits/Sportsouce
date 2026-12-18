package com.markettwits.sportsouce.settings.api.api.params

import kotlinx.serialization.Serializable

@Serializable
enum class ImageCacheSize(megabytes: Int) {
    Mb64(64),
    Mb128(128),
    Mb256(256),
    Mb512(512),
    Gb1(1024);

    val bytes: Long = megabytes * 1024L * 1024
}
