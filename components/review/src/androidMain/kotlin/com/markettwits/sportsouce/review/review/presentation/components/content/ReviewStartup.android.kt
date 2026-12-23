package com.markettwits.sportsouce.review.review.presentation.components.content

import android.os.Build
import android.os.Trace
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import com.markettwits.core_ui.items.image.DefaultImages

@Composable
internal actual fun Modifier.reviewStartup(ready: Boolean, coverReady: Boolean): Modifier {
    LaunchedEffect(Unit) {
        if (!ready) DefaultImages.prepareStartPlaceholder()
    }

    // The main feed can be used before its remote images or secondary sections arrive.
    val contentReady = rememberUpdatedState(ready)
    ReportDrawnWhen { contentReady.value }

    if (Build.VERSION.SDK_INT < 29 || !Trace.isEnabled()) return this
    val markers = remember { ReviewDrawMarkers() }
    return drawWithContent {
        drawContent()
        if (ready && !markers.feed) {
            markers.feed = true
            Trace.beginSection("ReviewReady")
            Trace.endSection()
        }
        // The active banner has supplied its palette. This is separate from TTFD.
        if (coverReady && !markers.cover) {
            markers.cover = true
            Trace.beginSection("ReviewCoverTintReady")
            Trace.endSection()
        }
    }
}

private class ReviewDrawMarkers {
    var feed = false
    var cover = false
}
