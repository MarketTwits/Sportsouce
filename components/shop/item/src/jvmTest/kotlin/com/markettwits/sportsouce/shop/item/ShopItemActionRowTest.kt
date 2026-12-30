package com.markettwits.sportsouce.shop.item

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.use
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.shop.item.presentation.components.ShopItemActionRow
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalComposeUiApi::class)
class ShopItemActionRowTest {
    @Test fun onlyVisibleControlsReceiveTapsWhenOptionsScrollBehindTheToolbar() {
        val actions = mutableListOf<String>()
        ImageComposeScene(414, 300) {
            SauceTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().clickable { actions.add("option") })
                    ShopItemActionRow(
                        modifier = Modifier.fillMaxWidth(),
                        glass = null,
                        onClickGoBack = { actions.add("back") },
                        onClickShare = { actions.add("share") },
                    )
                }
            }
        }.use { scene ->
            var now = System.nanoTime()
            fun settle() { repeat(6) { now += 20_000_000L; scene.render(now).close() } }
            fun tap(x: Float, y: Float) {
                scene.sendPointerEvent(PointerEventType.Press, Offset(x, y))
                scene.sendPointerEvent(PointerEventType.Release, Offset(x, y))
                settle()
            }
            settle()
            tap(97f, 34f)
            tap(34f, 34f)
            tap(380f, 34f)
            tap(97f, 145f)
            assertEquals(listOf("back", "share", "option"), actions)
        }
    }
}
