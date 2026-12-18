package com.markettwits.sportsouce.start.support

import androidx.compose.foundation.Image
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.use
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.ExperimentalResourceApi
import sportsouce.components.start.start_support.generated.resources.Res
import kotlin.test.Test
import kotlin.test.assertFalse

@OptIn(ExperimentalComposeUiApi::class, ExperimentalResourceApi::class)
class WalletAnimationTest {
    @Test
    fun bundledWalletRendersDifferentFramesWithLiteRenderer() = runBlocking {
        val json = Res.readBytes("files/wallet_animation.json").decodeToString()
        ImageComposeScene(128, 128, coroutineContext = Dispatchers.Unconfined) {}.use { scene ->
            // Parsing shape paths requires the desktop graphics backend initialized by the scene.
            val composition = LottieCompositionSpec.JsonString(json).load()
            val progress = mutableFloatStateOf(0f)
            scene.setContent {
                Image(
                    painter = rememberLottiePainter(composition, progress = { progress.floatValue }),
                    contentDescription = null,
                )
            }
            fun frame(time: Long) = scene.render(time).use { image ->
                checkNotNull(image.encodeToData()).use { it.bytes }
            }
            scene.render(0).close()
            val first = frame(1)
            progress.floatValue = 0.5f
            assertFalse(first.contentEquals(frame(500_000_000)))
        }
    }
}
