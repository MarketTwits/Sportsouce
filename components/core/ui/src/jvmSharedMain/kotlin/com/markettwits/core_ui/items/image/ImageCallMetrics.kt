package com.markettwits.core_ui.items.image

import okhttp3.Call
import okhttp3.Dispatcher
import okhttp3.EventListener
import okhttp3.Handshake
import okhttp3.Response
import java.net.InetAddress
import java.util.concurrent.atomic.AtomicInteger

// Only installed for opt-in benchmark sessions. No URL, headers or network addresses in logs.
internal class ImageCallMetrics(private val emit: (String) -> Unit) : EventListener() {
    private companion object { val sequence = AtomicInteger() }
    private val id = sequence.incrementAndGet()
    private var start = 0L
    private var queue = 0L
    private var dns = 0L
    private var tls = 0L
    private var sent = 0L

    private fun record(call: Call, phase: String, from: Long) {
        if (from == 0L) return
        val elapsed = (System.nanoTime() - from) / 1000
        val kind = when {
            call.request().method == "HEAD" -> "warmup"
            call.request().url.toString().startsWith(PREVIEW_PREFIX) -> "preview"
            else -> "image"
        }
        emit("$phase call=$id kind=$kind us=$elapsed")
    }

    override fun callStart(call: Call) { start = System.nanoTime() }
    override fun dispatcherQueueStart(call: Call, dispatcher: Dispatcher) { queue = System.nanoTime() }
    override fun dispatcherQueueEnd(call: Call, dispatcher: Dispatcher) = record(call, "queue", queue)
    override fun dnsStart(call: Call, domainName: String) { dns = System.nanoTime() }
    override fun dnsEnd(call: Call, domainName: String, inetAddressList: List<InetAddress>) = record(call, "dns", dns)
    override fun secureConnectStart(call: Call) { tls = System.nanoTime() }
    override fun secureConnectEnd(call: Call, handshake: Handshake?) = record(call, "tls", tls)
    override fun requestHeadersEnd(call: Call, request: okhttp3.Request) { sent = System.nanoTime() }
    override fun responseHeadersEnd(call: Call, response: Response) {
        record(call, "response_wait", sent)
        record(call, "ttfb", start)
    }
}
