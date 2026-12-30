package com.markettwits

import kotlinx.cinterop.*
import platform.Foundation.*
import platform.posix.memcpy

/** Bound by the active scene. UIKit owns the controllers and their delegates. */
interface IosActions {
    fun publish(files: List<String>, save: Boolean, done: (Boolean) -> Unit)
    fun shareText(text: String)
    fun shareImage(bytes: NSData, name: String, save: Boolean)
    fun pick(allowPdf: Boolean, maxBytes: Int, avatar: Boolean,
             complete: (data: NSData?, name: String, mime: String, error: String?) -> Unit)
    fun calendar(name: String, contents: String, failed: () -> Unit)
    fun receipt(html: String): platform.UIKit.UIView
    fun showError(message: String)
}

object IosPresenter {
    var current: IosActions? = null
}

@OptIn(ExperimentalForeignApi::class)
fun NSData.selectedBytes(limit: Int): ByteArray {
    require(limit > 0 && length in 1uL..limit.toULong())
    return ByteArray(length.toInt()).also { result ->
        result.usePinned { memcpy(it.addressOf(0), bytes, length) }
    }
}

fun selectedFileTime(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()
