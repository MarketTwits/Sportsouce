package com.markettwits.core_ui.items.components.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.graphics.Color
import java.io.ByteArrayInputStream
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.topbar.*
import com.markettwits.core_ui.items.components.toolbar.*
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlin.test.*
import java.io.File
import javax.imageio.ImageIO
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings

@OptIn(ExperimentalComposeUiApi::class)
class TopBarGlassTest {
    @Test
    fun toolbarAndPinnedSectionMatchTheCanvasAtRestAndAfterAColorChange() {
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            for (reduced in listOf(false, true)) {
                var canvas by mutableStateOf(palette.background)
                var host: SauceTopBarState? = null
                ImageComposeScene(390, 320, density = Density(1f, 1.8f)) {
                    SauceTheme(colors = palette, darkTheme = palette != LightSauceColors) {
                        CompositionLocalProvider(
                            LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(reduceTransparency = reduced)
                        ) {
                            SauceScaffold(containerColor = canvas, topBar = {
                                host = LocalSauceTopBar.current
                                TopBarBase(title = "Новости", isStatusBarHandle = false, goBack = {})
                            }) { padding ->
                                Column(Modifier.fillMaxSize().padding(padding)) {
                                    SauceTopBarSection { Spacer(Modifier.fillMaxWidth().height(48.dp)) }
                                    SauceLazyColumn(Modifier.fillMaxSize()) { items(20) { Spacer(Modifier.height(60.dp).fillMaxWidth()) } }
                                }
                            }
                        }
                    }
                }.use { scene ->
                    scene.settle()
                    val original = assertNotNull(host)
                    val back = scene.nodes().single { it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Назад") == true }
                    assertTrue(back.config[SemanticsActions.RequestFocus].action!!.invoke())
                    for (color in listOf(palette.background, palette.actionSoft)) {
                        canvas = color
                        scene.settle()
                        assertSame(original, host)
                        assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.Focused) == true })
                        val image = scene.renderImage()
                        val body = image.getRGB(375, 260)
                        assertEquals(color.toArgb(), body)
                        for (y in 0..120) {
                            assertTrue(rgbDifference(body, image.getRGB(375, y)) <= 3,
                                "Unexpected toolbar stripe at y=$y on $color, reduced=$reduced")
                        }
                    }
                }
            }
        }
    }

    @Test
    fun allScrollPrimitivesRevealRealContentThroughGlassAcrossAncestorClips() {
        for (dark in listOf(false, true)) for (kind in 0..3) {
            ImageComposeScene(width = 390, height = 700) {
                SauceTheme(darkTheme = dark) {
                    SauceScaffold(topBar = { TopBarBase(title = "Панель", isStatusBarHandle = false, goBack = {}) }) { padding ->
                        Box(Modifier.fillMaxSize().padding(padding).clipToBounds()) {
                            when (kind) {
                                0 -> Column(Modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState())) {
                                    repeat(40) { RowItem(it) }
                                }
                                1 -> SauceLazyColumn(Modifier.fillMaxSize()) { items(40) { RowItem(it) } }
                                2 -> SauceLazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize()) { items(40) { RowItem(it) } }
                                3 -> SauceLazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(2), Modifier.fillMaxSize()) { items(40) { RowItem(it) } }
                            }
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val toolbar = scene.text("Панель").boundsInRoot
                val first = scene.text("Item 0").boundsInRoot
                assertTrue(first.top >= 56f, "Initial content must clear the toolbar: $first")
                val before = scene.renderImage().getRGB(370, 28)
                val scroll = scene.scrolls().single()
                // Ancestor clipping still bounds touch/semantics; glass samples the retained underlay.
                assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 220f))
                scene.settle()
                val scrolledImage = scene.renderImage()
                val after = scrolledImage.getRGB(370, 28)
                assertTrue(rgbDifference(before, after) > 15, "Glass must sample scrolling content even with ancestor clipping: kind=$kind dark=$dark before=$before after=$after")
                val destination = File("build/reports/topbar-glass/${if (dark) "dark" else "light"}-$kind.png")
                destination.parentFile.mkdirs(); ImageIO.write(scrolledImage, "png", destination)
                val edgeDifference = rgbDifference(scrolledImage.getRGB(370, 55), scrolledImage.getRGB(370, 56))
                assertTrue(edgeDifference < 35, "The fade must cross the body clip without a seam: kind=$kind dark=$dark difference=$edgeDifference")
                assertEquals(toolbar, scene.text("Панель").boundsInRoot)
                assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 10000f))
                scene.settle()
                assertTrue(scene.text("Item 39").boundsInRoot.bottom <= 700f)
            }
        }
    }

    @Test
    fun subtitleSharesTheGlassAndKeepsTheScrollViewportFlushWithTheToolbar() {
        for (dark in listOf(false, true)) {
            ImageComposeScene(width = 390, height = 400) {
                SauceTheme(darkTheme = dark) {
                    SauceScaffold(topBar = {
                        TopBarBase(
                            title = "ДУТ",
                            isStatusBarHandle = false,
                            subtitle = { Text("Шаг 1 из 2", style = androidx.compose.material3.MaterialTheme.typography.labelMedium) },
                            goBack = {},
                        )
                    }) { padding ->
                        Box(Modifier.fillMaxSize().padding(padding)) {
                            Column(Modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState())) {
                                repeat(20) { RowItem(it) }
                            }
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val subtitle = scene.text("Шаг 1 из 2").boundsInRoot
                assertTrue(scene.text("ДУТ").boundsInRoot.bottom <= subtitle.top)
                assertTrue(subtitle.bottom <= 56f)
                assertEquals(56f, scene.text("Item 0").boundsInRoot.top, 1f)
                val before = scene.renderImage().getRGB(370, 36)
                assertTrue(scene.scrolls().single().config[SemanticsActions.ScrollBy].action!!.invoke(0f, 160f))
                scene.settle()
                assertEquals(subtitle, scene.text("Шаг 1 из 2").boundsInRoot)
                assertTrue(rgbDifference(before, scene.renderImage().getRGB(370, 36)) > 15)
            }
        }
    }

    @Test
    fun collapsingToolbarUsesSameBackdropAndPreservesItsScrollState() {
        for (strategy in listOf(ScrollStrategy.EnterAlways, ScrollStrategy.EnterAlwaysCollapsed, ScrollStrategy.ExitUntilCollapsed)) {
            var color by mutableStateOf(Color(0xFFFF5030))
            ImageComposeScene(width = 390, height = 700) {
                SauceTheme {
                    CollapsingToolbarScaffold(Modifier.fillMaxSize(), rememberCollapsingToolbarScaffoldState(), strategy,
                        toolbar = { Text("Collapsed", Modifier.fillMaxWidth().height(64.dp)) }) {
                        Column(Modifier.fillMaxSize().clipToBounds().sauceVerticalScroll(rememberScrollState())) {
                            repeat(30) { Text("Item $it", Modifier.fillMaxWidth().height(60.dp).background(color)) }
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val scroll = scene.scrolls().single()
                assertTrue(scroll.boundsInRoot.top >= 0f)
                assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 200f))
                scene.settle()
                val a = scene.renderImage().getRGB(370, 28)
                val position = scroll.config[SemanticsProperties.VerticalScrollAxisRange].value()
                color = Color(0xFF3080FF); scene.settle()
                val b = scene.renderImage().getRGB(370, 28)
                assertTrue(rgbDifference(a, b) > 15, "Collapsing toolbar must sample its body: $strategy")
                assertEquals(position, scene.scrolls().single().config[SemanticsProperties.VerticalScrollAxisRange].value())
            }
        }
    }

    @Test
    fun pinnedFiltersAndFootersKeepTheirPixelsWhileContentFeedsGlass() {
        ImageComposeScene(width = 390, height = 700) {
            SauceTheme {
                SauceScaffold(topBar = { TopBarBase(title = "Панель", isStatusBarHandle = false, goBack = {}) }) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding)) {
                        Text("PINNED", Modifier.fillMaxWidth().height(48.dp).background(Color.Blue))
                        SauceLazyColumn(Modifier.weight(1f)) { items(40) { RowItem(it) } }
                        Text("FOOTER", Modifier.fillMaxWidth().height(48.dp).background(Color.Blue))
                    }
                }
            }
        }.use { scene ->
            scene.settle()
            val pinned = scene.text("PINNED").boundsInRoot
            val footer = scene.text("FOOTER").boundsInRoot
            val before = scene.renderImage().getRGB(370, 28)
            assertTrue(scene.scrolls().single().config[SemanticsActions.ScrollBy].action!!.invoke(0f, 300f))
            scene.settle()
            val image = scene.renderImage()
            assertEquals(Color.Blue.toArgb(), image.getRGB(370, 80), "Expanded content must not draw over filters")
            assertEquals(Color.Blue.toArgb(), image.getRGB(370, 680), "Footer must retain its own surface")
            assertTrue(rgbDifference(before, image.getRGB(370, 28)) > 15)
            assertEquals(pinned, scene.text("PINNED").boundsInRoot)
            assertEquals(footer, scene.text("FOOTER").boundsInRoot)
        }
    }

    @Test
    fun toolbarMaterialFadesIntoContentWithReducedTransparency() {
        for (dark in listOf(false, true)) for (reduced in listOf(false, true)) {
            val backdrop = if (dark) Color.White else Color.Black
            ImageComposeScene(width = 390, height = 220) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(
                        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(
                            reduceTransparency = reduced,
                            reducedTransparencyFallbackColor = SauceTheme.colors.surface,
                        ),
                    ) {
                        SauceScaffold(topBar = { TopBarBase(title = "Панель", isStatusBarHandle = false, goBack = {}) }) {
                            SauceTopBarBackdrop(Modifier.fillMaxSize().background(backdrop)) {}
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val image = scene.renderImage()
                val difference = listOf(28, 44, 53, 61, 65, 66).map { y ->
                    rgbDifference(image.getRGB(370, y), backdrop.toArgb())
                }
                assertTrue(difference.first() > 350, "The title area must remain protected: $difference")
                assertTrue(difference.zipWithNext().all { (above, below) -> above > below },
                    "The material must progressively reveal the content: dark=$dark reduced=$reduced $difference")
                assertTrue(difference[difference.lastIndex - 1] < 30, "The lower edge must merge with the content: $difference")
                assertEquals(0, difference.last())
            }
        }
    }

    @Test
    fun fineDetailsBlurAndReducedTransparencyKeepsToolbarGeometryAndInteractions() {
        for (dark in listOf(false, true)) {
            var reduced by mutableStateOf(false)
            var backCount = 0
            ImageComposeScene(width = 390, height = 220) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(
                        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(
                            reduceTransparency = reduced,
                            reducedTransparencyFallbackColor = SauceTheme.colors.surface,
                        ),
                    ) {
                        SauceScaffold(topBar = { TopBarBase(title = "Панель", isStatusBarHandle = false, goBack = { backCount++ }) }) {
                            SauceTopBarBackdrop(Modifier.fillMaxSize()) {
                                Canvas(Modifier.fillMaxSize()) {
                                    repeat(195) { i -> drawRect(if (i % 2 == 0) Color.Black else Color.White,
                                        topLeft = Offset(i * 2f, 0f), size = Size(2f, size.height)) }
                                }
                            }
                        }
                    }
                }
            }.use { scene ->
                scene.settle()
                val toolbar = scene.text("Панель").boundsInRoot
                val image = scene.renderImage()
                val values = (340..355).map { image.getRGB(it, 28) and 255 }
                val bodyValues = (340..355).map { image.getRGB(it, 160) and 255 }
                assertTrue(values.max() - values.min() < (bodyValues.max() - bodyValues.min()) / 10,
                    "Glass must mute at least 90% of the contrast of fine detail: $values")
                val fineDetailContrast = listOf(38, 48, 56, 70).map { y ->
                    val samples = (340..355).map { image.getRGB(it, y) and 255 }
                    samples.max() - samples.min()
                }
                assertTrue(fineDetailContrast.zipWithNext().all { (above, below) -> above < below },
                    "Fine detail should return in stages below the toolbar: dark=$dark $fineDetailContrast")
                assertTrue(rgbDifference(image.getRGB(340, 160), image.getRGB(342, 160)) > 700,
                    "Body must stay sharp")
                reduced = true; scene.settle()
                assertEquals(toolbar, scene.text("Панель").boundsInRoot)
                val back = scene.nodes().single { it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Назад") == true }
                scene.sendPointerEvent(PointerEventType.Press, back.boundsInRoot.center)
                scene.sendPointerEvent(PointerEventType.Release, back.boundsInRoot.center)
                assertEquals(1, backCount)
            }
        }
    }

    @Composable private fun RowItem(index: Int) {
        Text("Item $index", Modifier.fillMaxWidth().height(60.dp).background(Color(0xFFFF5030)))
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
    private fun ImageComposeScene.text(text: String) = nodes().single { it.config.getOrNull(SemanticsProperties.Text)?.any { s -> s.text == text } == true }
}
