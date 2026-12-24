package com.markettwits.core_ui.items.image

import android.content.Context
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Only the cold feed uses this. No activity references, full-size downloads or permanent work. */
class FeedImageWarmup(context: Context) {
    private val app = context.applicationContext
    private val scope = CoroutineScope(Dispatchers.IO)

    fun connect() {
        scope.launch {
            if (imageNetwork(app).value.online) imageTransport.connect()
        }
    }

    fun preview(source: String) {
        scope.launch {
            val url = albumImageUrl(source, AlbumImageSize.Preview)
            if (url == source || !url.startsWith(PREVIEW_PREFIX) || !imageNetwork(app).value.online) return@launch
            val loader = SingletonImageLoader.get(app)
            val request = ImageRequest.Builder(app).data(url).size(AlbumImageSize.Preview.pixels)
                .diskCacheKey(url).memoryCacheKey(url).build()
            // The same disk key lets a mounted card join this transfer through Coil.
            withTimeoutOrNull(5000) { loader.execute(request) }
        }
    }
}
