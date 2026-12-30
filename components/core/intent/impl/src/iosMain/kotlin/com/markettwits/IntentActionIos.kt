package com.markettwits

import kotlinx.cinterop.*
import kotlinx.coroutines.*
import platform.Foundation.*
import platform.UIKit.UIApplication
import platform.UIKit.UIPasteboard
import kotlin.coroutines.resume

internal fun webUrl(value: String, httpsOnly: Boolean): NSURL? {
    val raw = value.trim()
    if (raw.any { it.isISOControl() || it == '\\' }) return null
    val candidate = NSURL.URLWithString(raw) ?: return null
    val scheme = candidate.scheme?.lowercase()
    return candidate.takeIf {
        (scheme == "https" || (!httpsOnly && scheme == "http")) &&
            !it.host.isNullOrBlank() && it.user == null && it.password == null &&
            (it.port?.longLongValue ?: 443L) in 1L..65535L
    }
}

class IntentActionIos : IntentAction {
    override fun openWebPage(url: String) {
        if (!tryOpenWebPage(url)) failed()
    }

    override fun tryOpenWebPage(url: String): Boolean {
        val link = webUrl(url, httpsOnly = false) ?: return false
        if (!UIApplication.sharedApplication.canOpenURL(link)) return false
        open(link)
        return true
    }

    override suspend fun openWebPageAwait(url: String): Boolean = withContext(Dispatchers.Main.immediate) {
        val link = webUrl(url, httpsOnly = true) ?: return@withContext false
        suspendCancellableCoroutine { continuation ->
            UIApplication.sharedApplication.openURL(link, emptyMap<Any?, Any>()) {
                if (continuation.isActive) continuation.resume(it)
            }
        }
    }

    private fun failed() {
        IosPresenter.current?.showError("Не удалось открыть ссылку")
    }

    private fun open(url: NSURL) {
        UIApplication.sharedApplication.openURL(url, emptyMap<Any?, Any>()) { accepted ->
            if (!accepted) failed()
        }
    }

    override fun openPhone(phone: String) {
        val number = phone.dialNumber() ?: return failed()
        val link = NSURL.URLWithString("tel:$number") ?: return failed()
        open(link)
    }

    override fun copyToSystemBuffer(text: String) { UIPasteboard.generalPasteboard.string = text }
    override fun sharePlainText(text: String) { IosPresenter.current?.shareText(text) }
    override fun shareImage(byteArray: ByteArray, filename: String) = sendImage(byteArray, filename, false)
    override fun saveImage(byteArray: ByteArray, filename: String) = sendImage(byteArray, filename, true)

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun sendImage(bytes: ByteArray, filename: String, save: Boolean) {
        if (bytes.isEmpty()) return failed()
        val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        IosPresenter.current?.shareImage(data, filename, save)
    }
}
