package com.markettwits.core_ui.items.components.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import com.markettwits.core_ui.items.components.buttons.SauceFloatingActionButton
import com.markettwits.core_ui.items.components.buttons.rememberSauceFloatingActionGlass
import com.markettwits.core_ui.items.components.buttons.sauceFloatingActionCenterY
import com.markettwits.core_ui.items.components.buttons.sauceFloatingActionTopPadding
import com.markettwits.core_ui.items.screens.SauceRefreshIndicator
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class)
class RefreshTopBarGlassTest {
    @Test
    fun anchoredIndicatorSharesButtonMaterialAndSettlesAtTheSameHeight() = runBlocking {
        for (blur in listOf(false, true)) {
            val state = PullToRefreshState()
            var refreshing by mutableStateOf(false)
            var coverBottom by mutableStateOf(200)
            var solid = Color.Unspecified
            ImageComposeScene(width = 300, height = 220) {
                SauceTheme {
                    solid = SauceTheme.colors.surfaceRaised
                    CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(blur) }) {
                        val backdrop = rememberHazeState()
                        val glass = rememberSauceFloatingActionGlass(backdrop) { coverBottom }
                        Box(Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxSize().hazeSource(backdrop).background(Color(0xFF1E65AC)))
                            SauceFloatingActionButton(
                                modifier = Modifier.offset(x = 12.dp, y = sauceFloatingActionTopPadding()),
                                glass = glass,
                                onClick = {},
                                content = {},
                            )
                            SauceRefreshIndicator(
                                state = state,
                                isRefreshing = refreshing,
                                modifier = Modifier.align(Alignment.TopCenter),
                                centerY = sauceFloatingActionCenterY(),
                                floatingGlass = { glass },
                            )
                        }
                    }
                }
            }.use { scene ->
                var time = System.nanoTime()
                fun render() = scene.render(time.also { time += 100_000_000L })
                fun settle() { repeat(6) { render().close() } }
                fun refresh(): SemanticsNode? {
                    fun find(node: SemanticsNode): SemanticsNode? =
                        node.takeIf {
                            "Обновление" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                        } ?: node.children.firstNotNullOfOrNull(::find)
                    return scene.semanticsOwners.firstNotNullOfOrNull { find(it.rootSemanticsNode) }
                }
                settle()
                assertNull(refresh())
                state.snapTo(.75f)
                settle()
                assertEquals(.75f, refresh()!!.config[SemanticsProperties.ProgressBarRangeInfo].current)
                refreshing = true
                state.snapTo(1f)
                settle()
                val position = refresh()!!.boundsInRoot
                assertEquals(34f, position.center.y, .01f)
                assertEquals(ProgressBarRangeInfo.Indeterminate, refresh()!!.config[SemanticsProperties.ProgressBarRangeInfo])
                val glassPixel = render().use { image ->
                    image.encodeToData()!!.use { data ->
                        val pixels = ImageIO.read(ByteArrayInputStream(data.bytes))
                        assertEquals(pixels.getRGB(36, 20), pixels.getRGB(150, 20))
                        pixels.getRGB(150, 20)
                    }
                }
                coverBottom = 0
                settle()
                assertEquals(position, refresh()!!.boundsInRoot)
                render().use { image ->
                    image.encodeToData()!!.use { data ->
                        val pixels = ImageIO.read(ByteArrayInputStream(data.bytes))
                        assertEquals(solid.toArgb(), pixels.getRGB(150, 20))
                        assertNotEquals(glassPixel, pixels.getRGB(150, 20))
                    }
                }
                refreshing = false
                state.snapTo(0f)
                settle()
                assertNull(refresh())
            }
        }
    }
}
