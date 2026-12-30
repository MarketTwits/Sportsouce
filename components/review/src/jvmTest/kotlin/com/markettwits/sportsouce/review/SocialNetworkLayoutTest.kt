package com.markettwits.sportsouce.review

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.review.review.presentation.components.social_network.SocialNetwork
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class SocialNetworkLayoutTest {
    @Test fun linksRemainCompleteAndClickableInOneOrTwoRows() {
        for ((width, scale) in listOf(414 to 1f, 414 to 1.4f, 320 to 2f)) {
            var clicked = ""
            ImageComposeScene(width, 360, density = Density(1f, scale)) {
                SauceTheme(darkTheme = false) {
                    SocialNetwork(onClickVk = { clicked = "ВКонтакте" }, onClickTelegram = { clicked = "Telegram" })
                }
            }.use { scene ->
                repeat(6) { scene.render(1_000_000_000L + it * 100_000_000L).close() }
                fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
                val nodes = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                val bounds = listOf("ВКонтакте", "Telegram").map { label ->
                    var node = nodes.single {
                        it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == label }
                    }
                    val layouts = mutableListOf<TextLayoutResult>()
                    assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                    assertFalse(layouts.single().isLineEllipsized(0))
                    while (!node.config.contains(SemanticsActions.OnClick)) node = node.parent!!
                    assertTrue(node.config[SemanticsActions.OnClick].action!!.invoke())
                    assertEquals(label, clicked)
                    node.boundsInRoot
                }
                if (width == 320) assertTrue(bounds[0].bottom < bounds[1].top)
                if (scale == 1f) assertTrue(bounds[0].right < bounds[1].left)
            }
        }
    }
}
