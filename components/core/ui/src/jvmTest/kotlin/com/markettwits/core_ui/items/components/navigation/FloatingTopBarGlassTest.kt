package com.markettwits.core_ui.items.components.navigation

import com.markettwits.core_ui.items.components.topbar.sauceToolbarActions
import androidx.compose.foundation.background
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.rememberScrollState
import com.markettwits.core_ui.items.components.topbar.LocalSauceTopBar
import com.markettwits.core_ui.items.components.topbar.SauceTopBarState
import com.markettwits.core_ui.items.components.buttons.SauceFloatingActionButton
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.toolbar.CollapsingToolbarScaffold
import com.markettwits.core_ui.items.components.toolbar.ScrollStrategy
import com.markettwits.core_ui.items.components.toolbar.rememberCollapsingToolbarScaffoldState
import com.markettwits.core_ui.items.components.topbar.SauceGlassIconButton
import com.markettwits.core_ui.items.components.topbar.SauceScaffold
import com.markettwits.core_ui.items.components.topbar.SauceSearchBar
import com.markettwits.core_ui.items.components.topbar.SauceSearchLink
import com.markettwits.core_ui.items.components.topbar.SauceTopBarBackdrop
import com.markettwits.core_ui.items.components.topbar.SauceTopBarFilterButton
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.theme.LightSauceColors
import androidx.compose.ui.unit.Density
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import com.markettwits.core_ui.items.components.topbar.sauceLiquidGlassSurface
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.sauceColors
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class FloatingTopBarGlassTest {
    @Test
    fun sharedBackdropKeepsToolbarActionsAvailableThroughoutReveal() {
        for (effects in SauceEffects.entries) for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            var clicks = 0
            ImageComposeScene(360, 540, density = Density(1f, 1.7f)) {
                SauceTheme(colors = palette, darkTheme = palette != LightSauceColors) {
                    SauceEffectsProvider(effects) {
                        CollapsingToolbarScaffold(
                            modifier = Modifier.fillMaxSize(),
                            state = rememberCollapsingToolbarScaffoldState(),
                            scrollStrategy = ScrollStrategy.EnterAlways,
                            toolbarFloatingGlass = true,
                            shareToolbarBackdrop = true,
                            toolbarBackdrop = { drawRect(Color.Gray) },
                            toolbar = {
                                Row {
                                    Box(
                                        Modifier.size(140.dp, 42.dp)
                                            .sauceLiquidGlassSurface(showSpecularHighlight = false)
                                            .semantics { contentDescription = "Поиск" }
                                    )
                                    Row(Modifier.sauceToolbarActions()) {
                                        SauceGlassIconButton({ clicks++ }, contentDescription = "Настройки") {}
                                        SauceGlassIconButton({ clicks += 10 }, contentDescription = "Уведомления") {}
                                    }
                                }
                            },
                        ) { Box(Modifier.fillMaxSize()) }
                    }
                }
            }.use { scene ->
                scene.render(time).close()
                val action = scene.action("Настройки")
                val bounds = action.boundsInRoot
                assertTrue(action.config[SemanticsActions.RequestFocus].action!!.invoke())
                assertTrue(action.config[SemanticsActions.OnClick].action!!.invoke())
                val search = scene.action("Поиск").boundsInRoot
                repeat(14) {
                    time += 16_000_000L
                    scene.render(time).close()
                    assertEquals(search, scene.action("Поиск").boundsInRoot)
                    assertEquals(bounds, scene.action("Настройки").boundsInRoot)
                }
                assertEquals(1, clicks)
                val notifications = scene.action("Уведомления")
                assertTrue(notifications.boundsInRoot.left >= bounds.right)
                assertTrue(notifications.config[SemanticsActions.RequestFocus].action!!.invoke())
                assertTrue(notifications.config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(11, clicks)
            }
        }
    }

    @Test
    fun toolbarRespondsToTheScrollBoundaryWithoutMovingItsControls() {
        for (effects in SauceEffects.entries) for (lazy in listOf(false, true)) {
            lateinit var host: SauceTopBarState
            ImageComposeScene(360, 540) {
                SauceTheme(colors = DeepBlackSauceColors, darkTheme = true) {
                    SauceEffectsProvider(effects) {
                        SauceScaffold(topBar = {
                            host = checkNotNull(LocalSauceTopBar.current)
                            Box(Modifier.fillMaxWidth().height(56.dp)) {
                                SauceGlassIconButton({}, contentDescription = "Назад") {}
                            }
                        }) { padding ->
                            val body = Modifier.fillMaxSize().padding(padding)
                            if (lazy) SauceLazyColumn(body) { items(25) { Box(Modifier.height(64.dp)) } }
                            else Column(body.sauceVerticalScroll(rememberScrollState())) { Spacer(Modifier.height(1600.dp)) }
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val anchor = scene.action("Назад").boundsInRoot
                assertEquals(0f, host.scrollReveal.value)
                fun scroll(amount: Float) {
                    assertTrue(scene.scrolls().single().config[SemanticsActions.ScrollBy].action!!.invoke(0f, amount))
                    scene.settle()
                }
                scroll(260f)
                assertEquals(effects != SauceEffects.Minimal, host.hasRecordedBackdrop)
                assertEquals(if (effects == SauceEffects.Minimal) 0f else 1f, host.scrollReveal.value)
                scroll(-260f)
                assertEquals(0f, host.scrollReveal.value)
                assertEquals(anchor, scene.action("Назад").boundsInRoot)
            }
        }
    }

    @Test
    fun floatingActionKeepsItsTouchTargetAndDoesNotActivateOnCancelledPress() {
        for (effects in SauceEffects.entries) {
            var clicks = 0
            ImageComposeScene(320, 200) {
                SauceTheme {
                    SauceEffectsProvider(effects) {
                        SauceFloatingActionButton(onClick = { clicks++ }) { Text("A") }
                    }
                }
            }.use { scene ->
                scene.settle()
                val action = scene.nodes().single { it.config.contains(SemanticsActions.OnClick) }
                assertTrue(action.config[SemanticsActions.RequestFocus].action!!.invoke())
                val target = action.boundsInRoot.center
                scene.sendPointerEvent(PointerEventType.Press, target)
                scene.settle()
                val outside = target.copy(x = 280f)
                scene.sendPointerEvent(PointerEventType.Move, outside)
                scene.sendPointerEvent(PointerEventType.Release, outside)
                scene.settle()
                assertEquals(0, clicks)
                scene.sendPointerEvent(PointerEventType.Press, target)
                scene.sendPointerEvent(PointerEventType.Release, target)
                assertEquals(1, clicks)
            }
        }
    }

    @Test
    fun cursorHandleUsesTheAccentEvenWhenMaterialPrimaryIsTheLegacySurface() {
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            var handle = Color.Unspecified
            ImageComposeScene(320, 100) {
                SauceTheme(colors = palette, darkTheme = palette != LightSauceColors,
                    materialColors = palette.material.copy(primary = palette.surface)) {
                    handle = LocalTextSelectionColors.current.handleColor
                    SauceSearchBar("Кросс", "Поиск", {}, {}, {})
                }
            }.use { scene ->
                scene.settle()
                assertEquals(palette.action, handle)
                val a = handle.luminance()
                val b = palette.surface.luminance()
                assertTrue((maxOf(a, b) + .05f) / (minOf(a, b) + .05f) >= 3f)
            }
        }
    }

    @Test
    fun darkSearchLinkHasNoCentralWhiteSpotAtRestOrAfterRelease() {
        for (palette in listOf(DarkSauceColors, DeepBlackSauceColors)) {
            var clicks = 0
            ImageComposeScene(390, 160) {
                SauceTheme(colors = palette, darkTheme = true) {
                    SauceScaffold(topBar = {
                        SauceSearchLink("Поиск", { clicks++ }, Modifier.fillMaxWidth())
                    }) {
                        SauceTopBarBackdrop(Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxSize().background(palette.background))
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val center = scene.nodes().first { it.config.contains(SemanticsActions.OnClick) }.boundsInRoot.center
                fun assertUniform() {
                    val image = scene.renderImage()
                    val x = center.x.toInt()
                    val y = center.y.toInt()
                    val delta = rgbDifference(image.getRGB(x, y), image.getRGB(x + 70, y))
                    assertTrue(delta <= 8, "Unexpected central highlight on an even background: $delta")
                }
                assertUniform()
                scene.sendPointerEvent(PointerEventType.Press, center)
                scene.sendPointerEvent(PointerEventType.Release, center)
                scene.settle()
                assertUniform()
                assertEquals(1, clicks)
            }
        }
    }

    @Test
    fun searchGlassResizesWithoutMovingBackAndFilterOrLosingFocus() {
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            for (reduced in listOf(false, true)) {
                var query by mutableStateOf("")
                ImageComposeScene(320, 220, density = Density(1f, 1.7f)) {
                    SauceTheme(colors = palette, darkTheme = palette != LightSauceColors) {
                        CompositionLocalProvider(
                            LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(reduceTransparency = reduced)
                        ) {
                            SauceScaffold(topBar = {
                                SauceSearchBar(query, "Поиск", { query = it }, {}, { query = "" }) {
                                    SauceTopBarFilterButton({})
                                }
                            }) {
                                SauceTopBarBackdrop(Modifier.fillMaxSize()) {
                                    Box(Modifier.fillMaxSize().background(palette.actionSoft))
                                }
                            }
                        }
                    }
                }.use { scene ->
                    scene.settle()
                    fun editor() = scene.nodes().single { it.config.contains(SemanticsProperties.EditableText) }
                    val anchors = listOf("Назад", "Фильтры")
                    val before = anchors.map { scene.action(it).boundsInRoot }
                    val width = editor().size.width
                    val point = editor().boundsInRoot.centerRight - androidx.compose.ui.geometry.Offset(14f, 0f)
                    val beforePress = scene.renderImage().getRGB(point.x.toInt(), point.y.toInt())
                    scene.sendPointerEvent(PointerEventType.Press, point)
                    scene.sendPointerEvent(PointerEventType.Release, point)
                    scene.settle()
                    val afterRelease = scene.renderImage().getRGB(point.x.toInt(), point.y.toInt())
                    assertTrue(rgbDifference(beforePress, afterRelease) <= 6, "Light remained in the focused field")
                    assertTrue(editor().config[SemanticsActions.RequestFocus].action!!.invoke())
                    query = "Трейл"
                    scene.settle()
                    assertTrue(editor().size.width < width)
                    assertEquals(before, anchors.map { scene.action(it).boundsInRoot })
                    val clear = scene.action("Очистить поиск")
                    assertTrue(clear.size.width >= 48)
                    assertTrue(clear.config[SemanticsActions.OnClick].action!!.invoke())
                    scene.settle()
                    assertEquals("", query)
                    assertEquals(width, editor().size.width)
                    assertTrue(editor().config[SemanticsProperties.Focused])
                }
            }
        }
    }

    @Test
    fun messageKeepsItsStatusColorUntilTheBackdropIsReady() {
        for (effects in SauceEffects.entries) {
            val palette = DeepBlackSauceColors
            val status = palette.danger.container
            ImageComposeScene(320, 100) {
                SauceTheme(colors = palette, darkTheme = true) {
                    SauceEffectsProvider(effects) {
                        SauceScaffold {
                            Box(Modifier.fillMaxSize().background(palette.textPrimary)) {
                                Box(Modifier.fillMaxWidth().height(48.dp)
                                    .sauceLiquidGlassSurface(shape = SauceShapes.card, surfaceColor = status))
                            }
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val fill = scene.renderImage().getRGB(160, 24)
                assertTrue(rgbDifference(fill, status.toArgb()) <= 3, "Missing status background in $effects")
            }
        }
    }

    @Test
    fun darkPillsStayCloseToTheCanvasAndRespondToCoverTintChanges() {
        for (palette in listOf(DarkSauceColors, DeepBlackSauceColors)) {
            var canvas by mutableStateOf(palette.background)
            ImageComposeScene(390, 180) {
                SauceTheme(colors = palette, darkTheme = true) {
                    CollapsingToolbarScaffold(
                        modifier = Modifier.fillMaxSize().background(canvas),
                        state = rememberCollapsingToolbarScaffoldState(),
                        scrollStrategy = ScrollStrategy.EnterAlways,
                        toolbarFloatingGlass = true,
                        toolbarGlassColor = canvas,
                        toolbarBackdrop = { drawRect(canvas) },
                        toolbar = {
                            Box(Modifier.padding(8.dp).fillMaxWidth().height(42.dp).sauceLiquidGlassSurface())
                        },
                    ) { Box(Modifier.fillMaxSize()) }
                }
            }.use { scene ->
                scene.settle()
                val plain = scene.renderImage().getRGB(190, 29)
                assertTrue(rgbDifference(plain, palette.background.toArgb()) < 23,
                    "Glass must keep the dark canvas tone, got ${plain.toUInt().toString(16)}")
                canvas = palette.actionSoft
                scene.settle()
                val tinted = scene.renderImage().getRGB(190, 29)
                assertTrue(rgbDifference(plain, tinted) > 30, "The pill must follow the screen tint")
            }
        }
    }

    @Test
    fun toolbarTextKeepsContrastOverAnOppositeColorBackdrop() {
        for (dark in listOf(false, true)) {
            for (blurEnabled in listOf(false, true)) {
                val backdrop = if (dark) Color.White else Color.Black
                val textLuminance = sauceColors(dark).textPrimary.luminance()
                ImageComposeScene(width = 390, height = 180) {
                    SauceTheme(darkTheme = dark) {
                        CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(blurEnabled) }) {
                            CollapsingToolbarScaffold(
                                modifier = Modifier.fillMaxSize(),
                                state = rememberCollapsingToolbarScaffoldState(),
                                scrollStrategy = ScrollStrategy.EnterAlways,
                                toolbarFloatingGlass = true,
                                toolbarGlassAlpha = 0f,
                                toolbarBackdrop = { drawRect(backdrop) },
                                toolbar = {
                                    Box(Modifier.padding(8.dp).fillMaxWidth().height(42.dp).sauceLiquidGlassSurface())
                                },
                            ) {
                                Box(Modifier.fillMaxSize())
                            }
                        }
                    }
                }.use { scene ->
                    scene.settle()
                    val image = scene.renderImage()
                    for (y in listOf(14, 29, 43)) {
                        val surfaceLuminance = Color(image.getRGB(190, y)).luminance()
                        val contrast = (maxOf(surfaceLuminance, textLuminance) + .05f) /
                            (minOf(surfaceLuminance, textLuminance) + .05f)
                        assertTrue(contrast >= 4.5f, "Contrast was $contrast in dark=$dark, blur=$blurEnabled at y=$y")
                    }
                }
            }
        }
    }

    @Test
    fun floatingControlsPickUpTheScaffoldGradientAtRest() {
        var accent by mutableStateOf(Color(0xFFFF7043))
        ImageComposeScene(width = 390, height = 700) {
            SauceTheme(darkTheme = false) {
                val background = SauceTheme.colors.background
                CollapsingToolbarScaffold(
                    modifier = Modifier.fillMaxSize(),
                    state = rememberCollapsingToolbarScaffoldState(),
                    scrollStrategy = ScrollStrategy.EnterAlways,
                    toolbarFloatingGlass = true,
                    toolbarGlassAlpha = 0f,
                    toolbarBackdrop = {
                        drawRect(Brush.verticalGradient(listOf(accent, background)))
                    },
                    toolbar = {
                        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f).height(42.dp).sauceLiquidGlassSurface())
                            SauceGlassIconButton(onClick = {}, contentDescription = "Настройки") {}
                        }
                    },
                ) {
                    Box(Modifier.fillMaxSize())
                }
            }
        }.use { scene ->
            scene.settle()
            val warm = scene.renderImage()
            accent = Color(0xFF427AFF)
            scene.settle()
            val cool = scene.renderImage()
            val settings = scene.action("Настройки").boundsInRoot.center
            for ((x, y) in listOf(160 to 30, settings.x.toInt() to settings.y.toInt())) {
                assertTrue(rgbDifference(warm.getRGB(x, y), cool.getRGB(x, y)) > 35)
            }
        }
    }

    @Test
    fun floatingLiquidGlassPillsAndButtonsSampleLiveScrollingContent() {
        for (dark in listOf(false, true)) {
            var color by mutableStateOf(Color(0xFFFF5030))
            var settingsClicks = 0
            var notificationClicks = 0
            ImageComposeScene(width = 390, height = 700) {
                SauceTheme(darkTheme = dark) {
                    CollapsingToolbarScaffold(
                        modifier = Modifier.fillMaxSize().background(SauceTheme.colors.background),
                        state = rememberCollapsingToolbarScaffoldState(),
                        scrollStrategy = ScrollStrategy.ExitUntilCollapsed,
                        toolbarFloatingGlass = true,
                        toolbar = {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 13.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .sauceLiquidGlassSurface(shape = SauceShapes.button),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text("Поиск старта", Modifier.padding(horizontal = 14.dp))
                                }
                                Spacer(Modifier.width(5.dp))
                                SauceGlassIconButton(
                                    onClick = { settingsClicks++ },
                                    contentDescription = "Настройки",
                                ) {
                                    Icon(SauceIcons.Settings, null, Modifier.size(20.dp))
                                }
                                SauceGlassIconButton(
                                    onClick = { notificationClicks++ },
                                    contentDescription = "Уведомления",
                                    badge = {
                                        Box(
                                            Modifier.align(Alignment.TopEnd).size(14.dp).background(Color.Red, CircleShape)
                                        )
                                    },
                                ) {
                                    Icon(SauceIcons.Notifications, null, Modifier.size(20.dp))
                                }
                            }
                        },
                    ) {
                        SauceLazyColumn(Modifier.fillMaxSize()) {
                            items(30) { index ->
                                Text(
                                    "Item $index",
                                    Modifier.fillMaxWidth().height(72.dp).background(color),
                                )
                            }
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val settingsNode = scene.action("Настройки")
                val notifNode = scene.action("Уведомления")
                assertTrue(settingsNode.size.width >= 48 && settingsNode.size.height >= 48)
                assertTrue(notifNode.size.width >= 48 && notifNode.size.height >= 48)
                val scroll = scene.scrolls().single()
                assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 240f))
                scene.settle()
                val pillSampleX = 180
                val pillSampleY = 28
                val buttonSampleX = settingsNode.boundsInRoot.left.toInt() + 10
                val buttonSampleY = settingsNode.boundsInRoot.center.y.toInt()
                val beforeImage = scene.renderImage()
                val pillBefore = beforeImage.getRGB(pillSampleX, pillSampleY)
                val buttonBefore = beforeImage.getRGB(buttonSampleX, buttonSampleY)

                color = Color(0xFF2070FF)
                scene.settle()
                val afterImage = scene.renderImage()
                val pillAfter = afterImage.getRGB(pillSampleX, pillSampleY)
                val buttonAfter = afterImage.getRGB(buttonSampleX, buttonSampleY)
                assertTrue(
                    rgbDifference(pillBefore, pillAfter) > 12,
                    "Search pill must sample live backdrop: dark=$dark before=$pillBefore after=$pillAfter",
                )
                assertTrue(
                    rgbDifference(buttonBefore, buttonAfter) > 12,
                    "Glass icon button must sample live backdrop: dark=$dark before=$buttonBefore after=$buttonAfter",
                )

                scene.sendPointerEvent(PointerEventType.Press, settingsNode.boundsInRoot.center)
                scene.sendPointerEvent(PointerEventType.Release, settingsNode.boundsInRoot.center)
                scene.sendPointerEvent(PointerEventType.Press, notifNode.boundsInRoot.center)
                scene.sendPointerEvent(PointerEventType.Release, notifNode.boundsInRoot.center)
                assertEquals(1, settingsClicks)
                assertEquals(1, notificationClicks)
            }
        }
    }

    @Test
    fun fallbackWithoutBlurPreservesGlassButtonGeometryAndClicks() {
        var clicks = 0
        ImageComposeScene(width = 320, height = 200) {
            SauceTheme(darkTheme = true) {
                CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                    SauceGlassIconButton(
                        onClick = { clicks++ },
                        contentDescription = "Настройки",
                    ) {
                        Icon(SauceIcons.Settings, null, Modifier.size(20.dp))
                    }
                }
            }
        }.use { scene ->
            scene.settle()
            val button = scene.action("Настройки")
            assertEquals(48, button.size.width)
            assertEquals(48, button.size.height)
            scene.sendPointerEvent(PointerEventType.Press, button.boundsInRoot.center)
            scene.sendPointerEvent(PointerEventType.Release, button.boundsInRoot.center)
            assertEquals(1, clicks)
        }
    }

    private fun rgbDifference(a: Int, b: Int) = listOf(0, 8, 16).sumOf { kotlin.math.abs(((a shr it) and 255) - ((b shr it) and 255)) }
    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() { repeat(20) { time += 100_000_000L; render(time).close() } }
    private fun ImageComposeScene.renderImage() = render(time.also { time += 100_000_000L }).use { image ->
        image.encodeToData()!!.use { ImageIO.read(ByteArrayInputStream(it.bytes)) }
    }
    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }
    private fun ImageComposeScene.scrolls() = nodes().filter { it.config.contains(SemanticsActions.ScrollBy) }
    private fun ImageComposeScene.action(label: String) = nodes().first {
        it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true
    }
}
