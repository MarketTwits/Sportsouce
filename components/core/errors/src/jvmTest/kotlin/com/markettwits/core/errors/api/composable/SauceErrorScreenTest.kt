package com.markettwits.core.errors.api.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.theme.DarkSauceColors
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.LightSauceColors
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.SerializationException

@OptIn(ExperimentalComposeUiApi::class)
class SauceErrorScreenTest {
    @Test
    fun noticesKeepPublicMessagesAndHideInternalCauses() {
        val cause = IllegalStateException("internal")
        val notices = listOf(
            SauceError.JsonConverter(cause) to "Не удалось обработать данные",
            SauceError.Connection(cause) to "Проверьте подключение к интернету.",
            SauceError.NotFound(cause) to "Данные не найдены",
            SauceError.Empty(cause) to "Ничего не найдено",
            SauceError.WrongRequest(Exception("Проверьте выбранные даты")) to "Проверьте выбранные даты",
            SauceError.General(cause, "Сервис временно недоступен") to "Сервис временно недоступен",
        )
        var opened: String? = null
        val handler = object : UriHandler {
            override fun openUri(uri: String) { opened = uri }
        }
        for ((error, message) in notices) {
            ImageComposeScene(390, 844) {
                SauceTheme {
                    CompositionLocalProvider(LocalUriHandler provides handler) {
                        error.SauceErrorScreen(
                            modifier = Modifier.fillMaxSize().background(SauceTheme.colors.background),
                            onClickRetry = {},
                        )
                    }
                }
            }.use { scene ->
                val now = System.nanoTime()
                repeat(4) { scene.render(now + it * 100_000_000L).close() }
                assertNotNull(scene.findText(message))
                assertNull(scene.findText("internal"))
                assertEquals(1, scene.nodes().count { it.config.contains(SemanticsProperties.Heading) })
                scene.render(now + 2_000_000_000L).use { image ->
                    File("build/design-system/error-${error::class.simpleName}.png").apply {
                        parentFile.mkdirs()
                        writeBytes(checkNotNull(image.encodeToData()).use { it.bytes })
                    }
                }
                val support = assertNotNull(scene.findText("Сообщить об ошибке"))
                val action = generateSequence(support) { it.parent }.first { it.config.contains(SemanticsActions.OnClick) }
                assertTrue(action.config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals("https://t.me/sportsoyuznsk", opened)
                opened = null
            }
        }
    }

    @Test
    fun compactMessageDoesNotRepeatItsTitleOrOfferSupportByDefault() {
        ImageComposeScene(320, 480, density = Density(1f, 1.8f)) {
            SauceTheme(colors = DeepBlackSauceColors, darkTheme = true) {
                SauceErrorMessage(
                    title = "Не удалось открыть список",
                    description = "Не удалось открыть список.",
                    retryEnabled = false,
                    onClickRetry = {},
                )
            }
        }.use { scene ->
            scene.renderFrames()
            assertNotNull(scene.findText("Не удалось открыть список"))
            assertNull(scene.findText("Не удалось открыть список."))
            assertNull(scene.findText("Сообщить об ошибке"))
            val retry = assertNotNull(scene.findText("Повторить"))
            assertTrue(generateSequence(retry) { it.parent }.any { it.config.contains(SemanticsProperties.Disabled) })
        }
    }

    @Test
    fun errorActionsAreStackedAndCenteredEvenWhenBothFitInOneRow() {
        val error = SerializationException("Invalid response").mapToSauceError()
        for (palette in listOf(LightSauceColors, DarkSauceColors, DeepBlackSauceColors)) {
            for ((width, fontScale) in listOf(320 to 2f, 390 to 1f, 840 to 1f)) {
                ImageComposeScene(width, 980, density = Density(1f, fontScale)) {
                    SauceTheme(colors = palette, darkTheme = palette != LightSauceColors) {
                        CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                            error.SauceErrorScreen(onClickRetry = {})
                        }
                    }
                }.use { scene ->
                    scene.renderFrames()
                    fun button(label: String) = generateSequence(scene.findText(label)) { it.parent }
                        .first { it.config.contains(SemanticsActions.OnClick) }
                    val retry = button("Повторить")
                    val support = button("Сообщить об ошибке")
                    assertTrue(retry.boundsInRoot.bottom < support.boundsInRoot.top)
                    for (action in listOf(retry, support)) {
                        assertEquals(width / 2f, action.boundsInRoot.center.x, 1f)
                        assertTrue(action.boundsInRoot.height >= 48f)
                        assertTrue(action.config[SemanticsActions.RequestFocus].action!!.invoke())
                        scene.renderFrames()
                        val focused = scene.nodes().single { it.config.getOrNull(SemanticsProperties.Focused) == true }
                        assertEquals(action.id, focused.id)
                    }
                }
            }
        }
    }

    @Test
    fun rendersAnErrorAndRetriesInsideAVerticallyScrollingParent() {
        val error = SerializationException("Invalid response").mapToSauceError()
        var failed by mutableStateOf(true)

        ImageComposeScene(width = 360, height = 640) {
            SauceTheme(darkTheme = false) {
                Column(Modifier.sauceVerticalScroll(rememberScrollState())) {
                    if (failed) {
                        error.SauceErrorScreen(onClickRetry = { failed = false })
                    } else {
                        Text("Данные загружены")
                    }
                }
            }
        }.use { scene ->
            scene.renderFrames()
            assertNotNull(scene.findText("Не удалось обработать данные"))
            assertNotNull(scene.findText("Попробуйте повторить запрос позже."))
            val retry = assertNotNull(scene.findText("Повторить"))
            val click = generateSequence(retry) { it.parent }.firstNotNullOfOrNull {
                it.config.getOrNull(SemanticsActions.OnClick)?.action
            }
            assertTrue(assertNotNull(click).invoke())
            scene.renderFrames()
            assertNotNull(scene.findText("Данные загружены"))
        }
    }

    @Test
    fun theStandaloneErrorScreenCanScrollInAShortWindow() {
        val error = SerializationException("Invalid response").mapToSauceError()

        ImageComposeScene(width = 360, height = 150) {
            SauceTheme(darkTheme = false) {
                error.SauceErrorScreen(onClickRetry = {})
            }
        }.use { scene ->
            scene.renderFrames()
            assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsActions.ScrollBy) != null })
        }
    }

    private fun ImageComposeScene.renderFrames() {
        Snapshot.sendApplyNotifications()
        repeat(4) { render(System.nanoTime()).close() }
    }

    private fun ImageComposeScene.findText(text: String): SemanticsNode? = nodes().firstOrNull { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true
    }

    private fun ImageComposeScene.nodes(): Sequence<SemanticsNode> {
        fun SemanticsNode.withChildren(): Sequence<SemanticsNode> = sequence {
            yield(this@withChildren)
            children.forEach { yieldAll(it.withChildren()) }
        }
        return semanticsOwners.asSequence().flatMap { it.unmergedRootSemanticsNode.withChildren() }
    }
}
