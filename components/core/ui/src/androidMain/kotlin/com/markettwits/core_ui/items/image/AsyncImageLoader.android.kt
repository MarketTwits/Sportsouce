package com.markettwits.core_ui.items.image

import android.os.Build
import android.os.SystemClock
import android.os.Trace
import coil3.ImageLoader
import coil3.PlatformContext

private var transportLog: ((String) -> Unit)? = null
internal val imageTransport by lazy { ImageTransport(transportLog) }
private var metrics: ImageMetrics? = null
internal var imageConnectionProbe: ((ImageNetwork) -> Unit)? = null
    private set

fun enableBenchmarkImageMetrics(emit: (String) -> Unit) {
    fun log(event: String) = emit("$event at_us=${SystemClock.elapsedRealtimeNanos() / 1000}")
    transportLog = ::log
    imageConnectionProbe = { log("connection online=${it.online} generation=${it.generation}") }
    val observer = ImageMetrics(::log) { name, id, begin ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (begin) Trace.beginAsyncSection(name, id) else Trace.endAsyncSection(name, id)
        }
    }
    metrics = observer
    imageFrameFactory = observer::newSlot
}

actual fun PlatformContext.asyncImageLoader(): ImageLoader {
    lateinit var loader: ImageLoader
    loader = ImageLoader
        .Builder(this)
        .withManagedImageCache()
        .apply { metrics?.let { eventListener(it) } }
        .components {
            add(ImageVariantInterceptor(prioritizePreviews = true) { loader })
            val observer = metrics
            if (observer != null) add(observer)
            add(imageNetworkFetcher(wrap = { network ->
                val prioritized = imageTransport.prioritize(network)
                ResumableImageClient(observer?.observe(prioritized) ?: prioritized) { loader.diskCache }
            }, client = { imageTransport.primary }))
        }
        .build()
    return loader
}
