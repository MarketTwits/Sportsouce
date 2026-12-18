import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.*
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.navigation.LocalNavigationViewport
import com.markettwits.core_ui.items.components.navigation.NavigationViewport
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceEffectsProvider
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.selfupdater.components.selft_update.component.SelfUpdateComponent
import com.markettwits.version.InstallSource
import com.markettwits.selfupdater.components.selft_update.components.appearance
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.selfupdater.components.selft_update.components.SelfUpdateContent
import com.markettwits.selfupdater.components.selft_update.screen.SelfUpdateScreen
import com.markettwits.selfupdater.components.selft_update.store.store.SelfUpdateStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class SelfUpdateScreenDesignTest {
    @Test
    fun distributionUsesTypedIcons() {
        assertTrue(InstallSource.entries.all { it.appearance().name.isNotBlank() })
        assertEquals(SauceIcons.GooglePlay, InstallSource.GooglePlay.appearance().icon)
        assertEquals(SauceIcons.GitHub, InstallSource.GitHub.appearance().icon)
        assertEquals(SauceIcons.Store, InstallSource.RuStore.appearance().icon)
        assertEquals(SauceIcons.World, InstallSource.Web.appearance().icon)
    }

    @Test
    fun onlyVersionIsShownWhenTheInstallerIsUnknown() {
        for (dark in listOf(false, true)) {
            ImageComposeScene(width = 390, height = 844, density = Density(1f, 1.5f)) {
                SauceTheme(darkTheme = dark) {
                    SelfUpdateContent("", "", false, false, false, false, false, null, "",
                        {}, {}, {}, {}, installedVersion = "2.1.0-dev (10425)")
                }
            }.use { scene ->
                repeat(4) { scene.render(System.nanoTime()).close() }
                val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                assertTrue(nodes.none { it.textContains("Источник установки") })
                val version = nodes.single { it.textContains("2.1.0-dev (10425)") }.boundsInRoot
                assertTrue(version.height > 0 && version.center.x in 194f..196f)
                assertTrue(version.bottom < nodes.single { it.textContains("Проверить ещё раз") }.boundsInRoot.top)
            }
        }
    }

    @Test
    fun installationDetailsStayAboveTheFocusableActionAndSeparateFromTheOffer() {
        for (colors in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            for (scale in listOf(1f, 1.8f)) {
                ImageComposeScene(width = 390, height = 900, density = Density(1f, scale)) {
                    SauceTheme(colors = colors, darkTheme = colors != LightSauceColors) {
                        SauceEffectsProvider(SauceEffects.Minimal) {
                            SelfUpdateContent("2.2.0.10426", "", false, false, false, true, false, null, "",
                                {}, {}, {}, {}, installedVersion = "2.1.0-dev (10425)", installSource = InstallSource.GooglePlay)
                        }
                    }
                }.use { scene ->
                    repeat(5) { scene.render(System.nanoTime()).close() }
                    val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                    val source = nodes.single { it.textContains("Google Play") }.boundsInRoot
                    val version = nodes.single { it.textContains("2.1.0-dev (10425)") }.boundsInRoot
                    val offer = nodes.single { it.textContains("Новая версия 2.2.0") }.boundsInRoot
                    var button = nodes.single { it.textContains("Обновить сейчас") }
                    while (!button.config.contains(SemanticsActions.RequestFocus)) button = checkNotNull(button.parent)
                    assertTrue(button.config[SemanticsActions.RequestFocus].action!!.invoke())
                    assertTrue(source.height > 0 && version.height > 0 && !source.overlaps(version),
                        "scale=$scale source=$source version=$version")
                    assertTrue(offer.bottom < source.top && version.bottom < button.boundsInRoot.top)
                    assertTrue(button.boundsInRoot.bottom <= 900f)
                }
            }
        }
    }

    @Test
    fun primaryActionKeepsItsPositionWhileTheRootDockLeavesAndReturns() {
        val viewport = NavigationViewport()
        var viewportCoordinates: LayoutCoordinates? = null
        var dockOverlap by mutableIntStateOf(104)
        var showUpdateScreen by mutableStateOf(false)
        val component = object : SelfUpdateComponent {
            override val state = MutableStateFlow(SelfUpdateStore.State(newAppInfo = null))
            override fun obtainEvent(intent: SelfUpdateStore.Intent) = Unit
        }

        ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            SauceTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize().onGloballyPositioned { viewportCoordinates = it }) {
                    CompositionLocalProvider(LocalNavigationViewport provides viewport) {
                        Box(Modifier.fillMaxSize().consumeWindowInsets(PaddingValues(bottom = dockOverlap.dp))) {
                            if (showUpdateScreen) SelfUpdateScreen(component)
                        }
                    }
                }
            }
        }.use { scene ->
            var frame = System.nanoTime()
            fun render() = repeat(4) {
                scene.render(frame).close()
                frame += 16_000_000L
            }
            fun updateDock(overlap: Int) {
                dockOverlap = overlap
                viewport.update(checkNotNull(viewportCoordinates), overlap)
            }
            fun retryButtonBottom(): Float = scene.semanticsOwners
                .flatMap { walk(it.unmergedRootSemanticsNode) }
                .single { it.textContains("Проверить ещё раз") }
                .boundsInRoot.bottom

            render()
            updateDock(104)
            showUpdateScreen = true
            render()
            val entering = retryButtonBottom()

            updateDock(0)
            render()
            assertEquals(entering, retryButtonBottom(), "The button must stay anchored as the dock finishes hiding")

            updateDock(104)
            render()
            assertEquals(entering, retryButtonBottom(), "The outgoing screen must keep its footer when the dock returns")
        }
    }

    @Test
    fun floatingBackButtonIsVisibleAndReturnsWithoutStartingUpdate() {
        var backs = 0
        var downloads = 0
        ImageComposeScene(width = 320, height = 640, density = Density(1f)) {
            SauceTheme {
                SelfUpdateContent("1.6.1", "Изменения", false, false, false, true, false, null, "", {}, { downloads++ }, {}, { backs++ })
            }
        }.use { scene ->
            repeat(3) { scene.render(System.nanoTime()).close() }
            val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
            var back = nodes.single { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().contains("Назад") }
            while (!back.config.contains(SemanticsActions.OnClick)) back = checkNotNull(back.parent)
            assertTrue(back.boundsInRoot.top >= 0)
            assertTrue(back.boundsInRoot.bottom < 96f)
            assertTrue(back.config[SemanticsActions.OnClick].action!!.invoke())
            assertEquals(1, backs)
            assertEquals(0, downloads)
        }
    }

    @Test
    fun primaryActionStaysVisibleWithLongNotesAndLargeFont() {
        for (scale in listOf(1f, 2f)) {
            ImageComposeScene(width = 320, height = 640, density = Density(1f, scale)) {
                SauceTheme {
                    SelfUpdateContent("1.6.1.10422", ("Исправления и улучшения.\n\n").repeat(30),
                        false, false, false, true, false, null, "", {}, {}, {}, {})
                }
            }.use { scene ->
                repeat(3) { scene.render(System.nanoTime()).close() }
                val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                var action = nodes.single { it.textContains("Обновить сейчас") }
                while (!action.config.contains(SemanticsActions.OnClick)) action = checkNotNull(action.parent)
                assertTrue(action.boundsInRoot.top >= 0)
                assertTrue(action.boundsInRoot.bottom <= 640f)
                assertTrue(action.size.height >= 48)
            }
        }
    }

    @Test
    fun reopenedScreenShowsLiveDesktopProgress() {
        ImageComposeScene(width = 320, height = 800, density = Density(1f)) {
            SauceTheme {
                SelfUpdateContent("", "", false, false, false, false, false, "Обновление загружается: 10%.", "", {}, {}, {}, {},
                    downloadActive = true, downloadPercent = 10, transferPercent = 50)
            }
        }.use { scene ->
            repeat(3) { scene.render(System.nanoTime()).close() }
            val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
            assertTrue(nodes.any { it.textContains("Обновление загружается: 50%.") })
            assertTrue(nodes.mapNotNull { it.config.getOrNull(SemanticsProperties.ProgressBarRangeInfo) }.any { it.current == 0.5f })
        }
    }

    @Test
    fun desktopTransferShowsDownloadProgressDuringCheck() {
        ImageComposeScene(width = 320, height = 800, density = Density(1f)) {
            SauceTheme {
                SelfUpdateContent("", "", true, false, false, false, false, null, "", {}, {}, {}, {}, transferPercent = 50)
            }
        }.use { scene ->
            repeat(3) { scene.render(System.nanoTime()).close() }
            val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
            assertTrue(nodes.any { it.textContains("Обновление загружается: 50%.") })
            assertTrue(nodes.mapNotNull { it.config.getOrNull(SemanticsProperties.ProgressBarRangeInfo) }.any { it.current == 0.5f })
        }
    }
    @Test
    fun downloadProgressUsesAccessibleIndicatorAndStopsAtReady() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            ImageComposeScene(width = 320, height = 800, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    SelfUpdateContent("", "", false, false, false, false, false, "Обновление загружается: 50%.", "", {}, {}, {}, {},
                        downloadActive = true, downloadPercent = 50)
                }
            }.use { scene ->
                repeat(3) { scene.render(System.nanoTime()).close() }
                val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                val progress = nodes.mapNotNull { it.config.getOrNull(SemanticsProperties.ProgressBarRangeInfo) }
                assertTrue(progress.any { it.current == 0.5f })
                assertTrue(nodes.any { it.textContains("Обновление загружается: 50%.") })
            }
        }
    }

    @Test
    fun pausedDownloadWithoutKnownSizeDoesNotAnimateAsActive() {
        ImageComposeScene(width = 320, height = 800, density = Density(1f)) {
            SauceTheme {
                SelfUpdateContent("", "", false, false, false, false, false, "Загрузка приостановлена.", "", {}, {}, {}, {},
                    downloadActive = true, downloadPercent = null, downloadPaused = true)
            }
        }.use { scene ->
            repeat(3) { scene.render(System.nanoTime()).close() }
            val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
            assertTrue(nodes.none { it.config.contains(SemanticsProperties.ProgressBarRangeInfo) })
            assertTrue(nodes.any { it.textContains("Загрузка приостановлена.") })
        }
    }
    @Test
    fun webAndDownloadActionsMatchCapabilities() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 2f)) for (web in listOf(false, true)) {
            var downloads = 0
            ImageComposeScene(width = 320, height = 900, density = Density(1f, scale)) {
                SauceTheme(darkTheme = dark) {
                    SelfUpdateContent("1.6.1", "", false, false, false, true, web, null, "", {}, { downloads++ }, {}, {})
                }
            }.use { scene ->
                repeat(3) { scene.render(System.nanoTime()).close() }
                val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                assertTrue(nodes.any { it.textContains("Новая версия 1.6.1") })
                assertEquals(!web, nodes.any { it.textContains("Обновить сейчас") })
                if (!web) {
                    var button = nodes.single { it.textContains("Обновить сейчас") }
                    while (!button.config.contains(SemanticsActions.OnClick)) button = checkNotNull(button.parent)
                    assertTrue(button.config[SemanticsActions.OnClick].action!!.invoke())
                    assertEquals(1, downloads)
                } else assertTrue(nodes.any { it.textContains("Чтобы открыть новую версию веб-приложения, обновите страницу вручную.") })
            }
        }
    }

    @Test
    fun errorStateAllowsRetry() {
        var checks = 0
        ImageComposeScene(width = 320, height = 800, density = Density(1f)) {
            SauceTheme {
                SelfUpdateContent("", "", false, false, false, false, false, "Не удалось проверить обновление.", "", {}, {}, { checks++ }, {})
            }
        }.use { scene ->
            repeat(3) { scene.render(System.nanoTime()).close() }
            val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
            var button = nodes.single { it.textContains("Проверить ещё раз") }
            while (!button.config.contains(SemanticsActions.OnClick)) button = checkNotNull(button.parent)
            assertTrue(button.config[SemanticsActions.OnClick].action!!.invoke())
            assertEquals(1, checks)
        }
    }

    private fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
    private fun SemanticsNode.textContains(value: String): Boolean =
        config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == value }
}
