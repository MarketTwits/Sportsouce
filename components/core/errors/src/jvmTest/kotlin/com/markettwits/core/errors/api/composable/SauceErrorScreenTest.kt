package com.markettwits.core.errors.api.composable

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.use
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlinx.serialization.SerializationException
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class SauceErrorScreenTest {
    @Test
    fun rendersAnErrorAndRetriesInsideAVerticallyScrollingParent() {
        val error = SerializationException("Invalid response").mapToSauceError()
        var failed by mutableStateOf(true)

        ImageComposeScene(width = 360, height = 640) {
            SauceTheme(darkTheme = false) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (failed) {
                        error.SauceErrorScreen(onClickRetry = { failed = false })
                    } else {
                        Text("Данные загружены")
                    }
                }
            }
        }.use { scene ->
            scene.renderFrames()
            assertNotNull(scene.findText("Не удалось обработать данные. Попробуйте позже."))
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
