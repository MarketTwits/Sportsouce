package com.markettwits.core_ui.items.seasonal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import com.markettwits.core_ui.items.components.toolbar.CollapsingToolbarScaffoldState
import com.markettwits.core_ui.items.components.toolbar.CollapsingToolbarState
import com.markettwits.core_ui.items.components.topbar.SauceSearchLink
import com.markettwits.core_ui.items.theme.*
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class SeasonalDecorationTest {
    @Test fun particlesFollowToolbarAndRespectReducedMotion() {
        val event = mutableStateOf<SeasonalEvent?>(null)
        val effects = mutableStateOf(SauceEffects.Full)
        val offset = mutableStateOf(0)
        fun snapshot(motion: Float = 1f): ByteArray {
            val scale = object : MotionDurationScale { override val scaleFactor = motion }
            return ImageComposeScene(360, 480, coroutineContext = Dispatchers.Unconfined + scale) {
                SauceTheme(colors = DarkSauceColors, darkTheme = true) {
                    SauceEffectsProvider(effects.value) {
                        CompositionLocalProvider(LocalSeasonalEvent provides event.value) {
                            Box(Modifier.fillMaxSize().background(DarkSauceColors.background)) {
                                SeasonalAtmosphere(CollapsingToolbarScaffoldState(CollapsingToolbarState(100), offset.value))
                            }
                        }
                    }
                }
            }.use { scene ->
                val now = System.nanoTime()
                scene.render(now).close()
                scene.render(now + 16_000_000L).use { it.encodeToData()!!.use { data -> data.bytes } }
            }
        }
        val empty = snapshot()
        for (holiday in SeasonalEvent.entries) {
            event.value = holiday
            effects.value = SauceEffects.Full
            val full = snapshot()
            assertFalse(full.contentEquals(empty))
            offset.value = -50
            assertFalse(full.contentEquals(snapshot()))
            offset.value = -100
            assertTrue(empty.contentEquals(snapshot()))
            offset.value = 0
            assertTrue(empty.contentEquals(snapshot(motion = 0f)))
            effects.value = SauceEffects.Moderate
            val reduced = snapshot()
            assertFalse(empty.contentEquals(reduced))
            assertFalse(full.contentEquals(reduced))
            effects.value = SauceEffects.Minimal
            assertTrue(empty.contentEquals(snapshot()))
        }
    }

    @Test fun refreshArtworkFadesAwayAndIsAbsentOutsideSeason() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            val event = mutableStateOf<SeasonalEvent?>(null)
            val reveal = mutableStateOf(1f)
            ImageComposeScene(80, 80, density = Density(2f, 2f)) {
                SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                    CompositionLocalProvider(LocalSeasonalEvent provides event.value) {
                        Box(Modifier.fillMaxSize().background(colors.background)) {
                            SeasonalRefreshDecoration(Modifier.matchParentSize()) { reveal.value }
                        }
                    }
                }
            }.use { scene ->
                fun frame() = scene.render(System.nanoTime()).use { it.encodeToData()!!.use { data -> data.bytes } }
                val plain = frame()
                for (holiday in SeasonalEvent.entries) {
                    reveal.value = 1f
                    event.value = holiday
                    val full = frame()
                    assertFalse(plain.contentEquals(full))
                    reveal.value = 0f
                    assertTrue(plain.contentEquals(frame()))
                }
            }
        }
    }

    @Test fun artworkLeavesSearchBoundsAndKeyboardActivationIntact() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            for (scale in listOf(1f, 2f)) {
                val event = mutableStateOf<SeasonalEvent?>(null)
                var clicks = 0
                ImageComposeScene(320, 220, density = Density(1f, scale)) {
                    SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                        SauceEffectsProvider(SauceEffects.Minimal) {
                            CompositionLocalProvider(LocalSeasonalEvent provides event.value) {
                                Column(Modifier.fillMaxSize().background(colors.background)) {
                                    SauceSearchLink("Поиск старта", { clicks++ }, Modifier.fillMaxWidth()) {
                                        SeasonalSearchDecoration(Modifier.weight(1f))
                                    }
                                    SeasonalProfileDecoration(Modifier.fillMaxWidth().height(SauceSizes.touchTarget * 2))
                                }
                            }
                        }
                    }
                }.use { scene ->
                    var time = System.nanoTime()
                    fun frame(): ByteArray {
                        repeat(3) { time += 200_000_000L; scene.render(time).close() }
                        return scene.render(++time).use { it.encodeToData()!!.use { data -> data.bytes } }
                    }
                    fun actions(node: SemanticsNode): List<SemanticsNode> =
                        listOf(node).filter { it.config.contains(SemanticsActions.OnClick) } + node.children.flatMap(::actions)
                    fun link() = scene.semanticsOwners.flatMap { actions(it.rootSemanticsNode) }.single()
                    val original = frame()
                    val bounds = link().boundsInRoot
                    val scenes = SeasonalEvent.entries.map {
                        event.value = it
                        val image = frame()
                        assertFalse(original.contentEquals(image))
                        if (scale == 1f) {
                            val theme = when (colors) {
                                LightSauceColors -> "light"
                                DarkSauceColors -> "dark"
                                else -> "black"
                            }
                            File("build/design-system/seasonal-$it-$theme.png").apply {
                                parentFile.mkdirs()
                                writeBytes(image)
                            }
                        }
                        assertTrue(image.contentEquals(frame()), "Minimal effects must stay still")
                        assertEquals(bounds, link().boundsInRoot)
                        image
                    }
                    assertFalse(scenes[0].contentEquals(scenes[1]))
                    event.value = null
                    assertTrue(original.contentEquals(frame()))
                    event.value = SeasonalEvent.NewYear
                    frame()
                    assertTrue(link().config[SemanticsActions.RequestFocus].action!!.invoke())
                    frame()
                    scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                    scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                    frame()
                    assertEquals(1, clicks)
                }
            }
        }
    }
}
