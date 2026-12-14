package com.markettwits.core_ui.items.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.markettwits.core_ui.items.theme.SauceMotion

@Composable
fun imageRequestCrossfade(model: Any?, sampleColors: Boolean = false): ImageRequest {
    val context = LocalPlatformContext.current
    return remember(context, model, sampleColors) {
        ImageRequest.Builder(context)
            .data(model)
            .crossfade(SauceMotion.feedbackMillis)
            .apply { if (sampleColors) enableImageColorSampling() }
            .build()
    }
}
