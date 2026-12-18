package com.markettwits.sportsouce.root

import com.markettwits.core_ui.items.theme.LocalWebRendering
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.use
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.markettwits.core_ui.items.components.navigation.sauceStackAnimation
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class RootTabAnimationTest {
    @Test
    fun tabSwitchesFollowTabOrderAndKeepThePagesAdjacent() {
        val starts = Child.Created<RootComponent.Configuration, Color>(RootComponent.Configuration.Starts, Color.Green)
        val review = Child.Created<RootComponent.Configuration, Color>(RootComponent.Configuration.Review, Color.Red)
        val tabAnimation = rootTabAnimation<Color>(listOf(starts.configuration, review.configuration))

        for (web in listOf(false, true)) for (layoutDirection in LayoutDirection.entries) {
            val owner = object : BackHandlerOwner {
                override val backHandler = BackDispatcher()
            }
            var stack by mutableStateOf(ChildStack(starts))

            ImageComposeScene(width = 200, height = 160) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides layoutDirection,
                    LocalWebRendering provides web,
                ) {
                    SauceTheme {
                        Children(
                            stack = stack,
                            modifier = Modifier.fillMaxSize().clipToBounds(),
                            animation = sauceStackAnimation(owner, onBack = {}, fallbackAnimation = tabAnimation),
                        ) { child ->
                            Box(Modifier.fillMaxSize().background(child.instance))
                        }
                    }
                }
            }.use { scene ->
                var time = System.nanoTime()
                fun renderRow(): List<Color> {
                    val row = scene.render(time).use { frame ->
                        val pixels = frame.toComposeImageBitmap().toPixelMap()
                        (0 until 200).map { pixels[it, 80] }
                    }
                    time += 16_000_000L
                    return row
                }

                fun switchTo(next: Child.Created<RootComponent.Configuration, Color>, entersFromRight: Boolean) {
                    val previous = stack.active
                    stack = ChildStack(next, listOf(previous))
                    Snapshot.sendApplyNotifications()
                    val left = if (entersFromRight) previous.instance else next.instance
                    val right = if (entersFromRight) next.instance else previous.instance
                    var sawBothPages = false
                    var row = emptyList<Color>()
                    repeat(22) {
                        row = renderRow()
                        assertTrue(row.all { it == left || it == right }, "A gap appeared between the tabs")
                        if (row.first() != row.last()) {
                            assertEquals(left, row.first(), "Wrong direction in $layoutDirection")
                            assertTrue(row.dropWhile { it == left }.all { it == right })
                            sawBothPages = true
                        }
                    }
                    assertTrue(sawBothPages, "The pages did not slide side by side")
                    assertTrue(row.all { it == next.instance }, "The destination did not settle")
                }

                repeat(4) { renderRow() }
                switchTo(review, entersFromRight = layoutDirection == LayoutDirection.Ltr)
                switchTo(starts, entersFromRight = layoutDirection == LayoutDirection.Rtl)
            }
        }
    }
}
