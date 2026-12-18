package com.markettwits.core_ui.items.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.markettwits.core_ui.items.components.selection.SaucePagerTabs
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core_ui.items.components.selection.SauceSegmentedTabs
import com.markettwits.core_ui.items.haptics.SauceHapticFeedbackProvider
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.screens.PullToRefreshThresholdFeedback
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class, InternalComposeUiApi::class)
class SauceHapticsTest {
    @Test
    fun draggingAcrossSeveralPagerLabelsOnlyConfirmsTheFinalTab() {
        val feedback = RecordingHaptics()
        val labels = listOf("Моя вкладка", "Главная", "Анонсы")
        ImageComposeScene(390, 180) {
            SauceTheme {
                CompositionLocalProvider(LocalHapticFeedback provides feedback) {
                    val pager = rememberPagerState(pageCount = { labels.size })
                    Column {
                        SaucePagerTabs(labels, pager)
                        HorizontalPager(pager) { Text(labels[it]) }
                    }
                }
            }
        }.use { scene ->
            scene.settle()
            fun tabs() = scene.nodes().filter { it.config.contains(SemanticsProperties.Selected) }
            val centers = tabs().map { it.boundsInRoot.center }
            assertEquals(3, centers.size)
            scene.sendPointerEvent(PointerEventType.Press, centers.first(), type = PointerType.Touch)
            for (center in centers.drop(1)) {
                scene.sendPointerEvent(PointerEventType.Move, center, type = PointerType.Touch)
                scene.settle()
                assertTrue(feedback.events.isEmpty())
            }
            scene.sendPointerEvent(PointerEventType.Release, centers.last(), type = PointerType.Touch)
            scene.settle()
            assertTrue(tabs().last().config.getOrNull(SemanticsProperties.Selected) == true)
            assertEquals(listOf(HapticFeedbackType.TextHandleMove), feedback.events)
        }
    }

    @Test
    fun keyboardTabSelectionEmitsOneLightFeedback() {
        for (dark in listOf(false, true)) {
            val feedback = RecordingHaptics()
            var selected by mutableIntStateOf(0)
            ImageComposeScene(390, 180, density = Density(1f, 2f)) {
                SauceTheme(darkTheme = dark) {
                    CompositionLocalProvider(
                        LocalHapticFeedback provides feedback,
                        LocalGlassAccessibilitySettings provides GlassAccessibilitySettings(reduceTransparency = true),
                    ) {
                        SauceSegmentedTabs(listOf("Все", "Отзывы"), selected, { selected = it })
                    }
                }
            }.use { scene ->
                scene.settle()
                val tab = scene.nodes().first { it.config.contains(SemanticsActions.RequestFocus) }
                assertTrue(tab.config[SemanticsActions.RequestFocus].action?.invoke() == true)
                scene.settle()
                scene.sendKeyEvent(KeyEvent(Key.DirectionRight, KeyEventType.KeyDown))
                scene.sendKeyEvent(KeyEvent(Key.DirectionRight, KeyEventType.KeyUp))
                scene.settle()
                assertEquals(1, selected)
                assertEquals(listOf(HapticFeedbackType.TextHandleMove), feedback.events)
            }
        }
    }

    @Test
    fun thresholdFeedbackOnlyRepeatsAfterPullingBackBelowTheThreshold() {
        val feedback = RecordingHaptics()
        val state = TestPullState()
        var refreshing by mutableStateOf(false)
        ImageComposeScene(320, 100) {
            CompositionLocalProvider(LocalHapticFeedback provides feedback) {
                PullToRefreshThresholdFeedback(state, refreshing)
            }
        }.use { scene ->
            scene.settle()
            state.distanceFraction = 0.9f
            scene.settle()
            assertTrue(feedback.events.isEmpty())
            state.distanceFraction = 1.1f
            scene.settle()
            state.distanceFraction = 1.3f
            scene.settle()
            assertEquals(1, feedback.events.size)

            refreshing = true
            scene.settle()
            state.distanceFraction = 0f
            scene.settle()
            state.isAnimating = true
            state.distanceFraction = 1f
            scene.settle()
            assertEquals(1, feedback.events.size)

            refreshing = false
            state.distanceFraction = 0f
            state.isAnimating = false
            scene.settle()
            state.distanceFraction = 1f
            scene.settle()
            assertEquals(List(2) { HapticFeedbackType.TextHandleMove }, feedback.events)
        }
    }

    @Test
    fun confirmationAndValidationUseDistinctFeedback() {
        val feedback = RecordingHaptics()
        lateinit var confirm: () -> Unit
        lateinit var error: () -> Unit
        ImageComposeScene(320, 100) {
            CompositionLocalProvider(LocalHapticFeedback provides feedback) {
                val haptics = rememberSauceHaptics()
                confirm = haptics::confirm
                error = haptics::error
            }
        }.use { scene ->
            scene.settle()
            confirm()
            error()
            assertEquals(listOf(HapticFeedbackType.Confirm, HapticFeedbackType.Reject), feedback.events)
        }
    }

    @Test
    fun appPreferenceDisablesBothSharedFeedbackAndDirectComposeFeedback() {
        val feedback = RecordingHaptics()
        var enabled by mutableStateOf(true)
        lateinit var trigger: () -> Unit
        ImageComposeScene(320, 100) {
            CompositionLocalProvider(LocalHapticFeedback provides feedback) {
                SauceHapticFeedbackProvider(enabled) {
                    val haptics = rememberSauceHaptics()
                    val composeFeedback = LocalHapticFeedback.current
                    trigger = {
                        haptics.selection()
                        haptics.confirm()
                        composeFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            }
        }.use { scene ->
            val expected = listOf(HapticFeedbackType.TextHandleMove, HapticFeedbackType.Confirm, HapticFeedbackType.LongPress)
            scene.settle()
            trigger()
            assertEquals(expected, feedback.events)
            enabled = false
            scene.settle()
            trigger()
            assertEquals(expected, feedback.events)
            enabled = true
            scene.settle()
            trigger()
            assertEquals(expected + expected, feedback.events)
        }
    }

    private class RecordingHaptics : HapticFeedback {
        val events = mutableListOf<HapticFeedbackType>()

        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            events += hapticFeedbackType
        }
    }

    private class TestPullState : PullToRefreshState {
        override var distanceFraction by mutableFloatStateOf(0f)
        override var isAnimating by mutableStateOf(false)
        override suspend fun animateToThreshold() = snapTo(1f)
        override suspend fun animateToHidden() = snapTo(0f)
        override suspend fun snapTo(targetValue: Float) { distanceFraction = targetValue }
    }

    private var time = System.nanoTime()

    private fun ImageComposeScene.settle() {
        repeat(10) {
            time += 50_000_000L
            render(time).close()
        }
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.rootSemanticsNode) }
    }
}
