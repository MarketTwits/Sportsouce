package com.markettwits.core_ui.items.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import kotlin.concurrent.Volatile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.getDrawableResourceBytes
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.painterResource
import sportsouce.components.core.ui.generated.resources.Res
import sportsouce.components.core.ui.generated.resources.default_start_image
import sportsouce.components.core.ui.generated.resources.ic_launcher_black_foreground
import sportsouce.components.core.ui.generated.resources.ic_launcher_light_foreground

object DefaultImages {

    // One unqualified JPEG shared by all covers. The Android overview starts this
    // while waiting for data. A cold or failed preload never blocks another request.
    @Volatile
    private var preparedRunner: ImageBitmap? = null

    suspend fun prepareStartPlaceholder() {
        if (preparedRunner != null) return
        try {
            preparedRunner = withContext(Dispatchers.Default) {
                val environment = getSystemResourceEnvironment()
                getDrawableResourceBytes(environment, Res.drawable.default_start_image).decodeToImageBitmap()
            }
        } catch (_: Exception) {
            // Cancellation must propagate. Otherwise imageResource remains the fallback.
            currentCoroutineContext().ensureActive()
        }
    }

    @Composable
    fun EmptyImageStart(): Painter {
        val bitmap = remember { preparedRunner } ?: imageResource(Res.drawable.default_start_image)
        return remember(bitmap) { BitmapPainter(bitmap) }
    }

    @Composable
    fun SportSauceDarkLogo(): Painter = painterResource(Res.drawable.ic_launcher_black_foreground)

    @Composable
    fun SportSauceLightLogo(): Painter = painterResource(Res.drawable.ic_launcher_light_foreground)

}