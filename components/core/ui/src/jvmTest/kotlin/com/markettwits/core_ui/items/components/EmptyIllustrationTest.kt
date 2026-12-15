package com.markettwits.core_ui.items.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.use
import com.markettwits.core_ui.items.components.list.EmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.core_ui.items.theme.SauceTheme
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.Dispatchers

@OptIn(ExperimentalComposeUiApi::class)
class EmptyIllustrationTest {
    @Test
    fun disabledMotionShowsTheFinalPoseForEveryIllustration() {
        val noMotion = object : MotionDurationScale { override val scaleFactor = 0f }
        fun snapshot(scale: MotionDurationScale, time: Long) =
            ImageComposeScene(768, 128 * SauceEmptyIllustration.entries.chunked(4).size,
                coroutineContext = Dispatchers.Unconfined + scale) {
                SauceTheme(colors = LightSauceColors, darkTheme = false) { Gallery() }
            }.use { scene ->
                val now = System.nanoTime()
                scene.render(now).close()
                scene.render(now + 16_000_000L).close()
                scene.render(now + time).use { image ->
                    checkNotNull(image.encodeToData()).use { it.bytes }
                }
            }

        val normal = object : MotionDurationScale { override val scaleFactor = 1f }
        assertContentEquals(snapshot(normal, 2_000_000_000L), snapshot(noMotion, 32_000_000L))
    }

    @Test
    fun illustrationsPlayOnceAndSettleInAllThemes() {
        for ((name, colors) in listOf("light" to LightSauceColors, "dark" to DarkSauceColors, "black" to DeepBlackSauceColors)) {
            ImageComposeScene(768, 128 * SauceEmptyIllustration.entries.chunked(4).size) {
                SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                    Gallery()
                }
            }.use { scene ->
                val start = System.nanoTime()
                fun frame(ms: Long) = scene.render(start + ms * 1_000_000L).use { image ->
                    checkNotNull(image.encodeToData()).use { it.bytes }
                }
                frame(0)
                val first = frame(16)
                val middle = frame(320)
                val last = frame(2000)
                assertFalse(first.contentEquals(middle))
                assertFalse(middle.contentEquals(last))
                File("build/design-system/empty-$name-start.png").apply { parentFile.mkdirs(); writeBytes(first) }
                File("build/design-system/empty-$name-middle.png").writeBytes(middle)
                assertContentEquals(last, frame(3000))
                File("build/design-system/empty-$name.png").apply { parentFile.mkdirs(); writeBytes(last) }
            }
        }
    }

    @Composable
    private fun Gallery() {
        Column(Modifier.background(SauceTheme.colors.background)) {
            SauceEmptyIllustration.entries.chunked(4).forEach { illustrations ->
                Row {
                    illustrations.forEach { EmptyIllustration(it, compact = false) }
                }
            }
        }
    }
}
