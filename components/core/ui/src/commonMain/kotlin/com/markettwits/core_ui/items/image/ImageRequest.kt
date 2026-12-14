package com.markettwits.core_ui.items.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.markettwits.core_ui.items.theme.SauceMotion

@Composable
fun imageRequestCrossfade(model: Any?, sampleColors: Boolean = false, fade: Boolean = true): ImageRequest {
    val context = LocalPlatformContext.current
    return remember(context, model, sampleColors, fade) {
        ImageRequest.Builder(context)
            .data(model)
            .crossfade(if (fade) SauceMotion.feedbackMillis else 0)
            .apply { if (sampleColors) enableImageColorSampling() }
            .build()
    }
}
