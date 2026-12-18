package com.markettwits.core_ui.items.image

import com.markettwits.core_ui.items.theme.useLightweightWebEffects
import coil3.size.Precision
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.markettwits.core_ui.items.theme.SauceMotion

@Composable
fun imageRequestCrossfade(
    model: Any?,
    sampleColors: Boolean = false,
    fade: Boolean = true,
    thumbnail: Boolean = false,
): ImageRequest {
    val context = LocalPlatformContext.current
    val lightweight = thumbnail && useLightweightWebEffects()
    return remember(context, model, sampleColors, fade, lightweight) {
        ImageRequest.Builder(context)
            .data(model)
            .crossfade(if (fade && !lightweight) SauceMotion.feedbackMillis else 0)
            // The browser proxy already buckets physical widths. Reuse a suitable decoded bitmap.
            .apply { if (lightweight) precision(Precision.INEXACT) }
            .apply { if (sampleColors) enableImageColorSampling() }
            .build()
    }
}
