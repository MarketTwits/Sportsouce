package com.markettwits.sportsouce.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.*
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.cloud.model.start.fields.File as StartFile
import com.markettwits.sportsouce.start.cloud.model.start.fields.Organizer
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.presentation.start.components.StartStatus
import com.markettwits.sportsouce.starts.common.presentation.startStatusMessage
import java.io.File
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class StartStatusLayoutTest {
    @Test fun fullStatusKeepsWordsIntactAndIconsGroupedAtTheRightEdge() {
        val sports = listOf(StartItem.KindOfSport(1, "Бег"), StartItem.KindOfSport(2, "Лыжи"))
        val organizer = Organizer(1, "", true, StartFile("file:///missing-status-logo.png", 1, "logo.png", ""),
            "Клуб", null, emptyList(), 309)
        for (dark in listOf(false, true)) for (width in listOf(280, 320, 390, 414)) for (scale in listOf(1f, 2f)) {
            for (code in 1..6) {
                ImageComposeScene(width = width, height = 360, density = Density(1f, scale)) {
                    SauceTheme(darkTheme = dark) {
                        Box(Modifier.fillMaxSize().background(SauceTheme.colors.background)) {
                            StartStatus(organizers = listOf(organizer), kindOfSports = sports,
                                startStatus = StartItem.StartStatus(code, startStatusMessage(code)))
                        }
                    }
                }.use { scene ->
                    scene.settle()
                    val icons = sports.map { sport -> scene.nodes().single {
                        it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(sport.name) == true
                    }.boundsInRoot }
                    assertEquals(icons[0].center.y, icons[1].center.y, .5f, "Sports stay on the same line")
                    assertEquals(width - 16f - 40f - 8f - 20f, icons[1].center.x, .5f,
                        "The organizer retains its 40 dp slot at the right edge")
                    assertEquals(48f, icons[1].center.x - icons[0].center.x, .5f)
                    icons.forEach { assertEquals(24f, it.width, .5f) }
                    val text = scene.nodes().single { it.config.getOrNull(SemanticsProperties.Text)?.any {
                        value -> value.text == startStatusMessage(code)
                    } == true }
                    val layouts = mutableListOf<TextLayoutResult>()
                    assertTrue(text.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                    val layout = layouts.single()
                    val label = startStatusMessage(code)
                    assertFalse(layout.hasVisualOverflow, "$width dp at $scale — $label")
                    assertEquals(label.length, layout.getLineEnd(layout.lineCount - 1, visibleEnd = true))
                    for (line in 1 until layout.lineCount) {
                        assertTrue(label[layout.getLineStart(line) - 1].isWhitespace(), "Split word in $label at $width dp")
                    }
                    val inline = text.boundsInRoot.right < icons[0].left
                    assertTrue(inline || text.boundsInRoot.bottom < icons[0].top, "Status must not cover the sports")
                    if (code == 5 && scale == 1f && width >= 320) {
                        assertTrue(inline)
                        assertEquals(1, layout.lineCount)
                        val groupCenter = (text.positionInRoot.x - 11f + text.positionInRoot.x + text.size.width) / 2f
                        val statusWidth = width - 32f - 3 * 40f - 3 * 8f
                        assertEquals(16f + statusWidth / 2f, groupCenter, 1f, "The dot and text remain centered together")
                    }
                    if (code == 4 && width == 320) scene.save("start-status-wrap-${if (dark) "dark" else "light"}-${(scale * 100).toInt()}")
                }
            }
        }
    }
    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() { repeat(10) { time += 100_000_000L; render(time).close() } }
    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }
    private fun ImageComposeScene.save(name: String) {
        time += 100_000_000L
        render(time).use { img -> img.encodeToData()!!.use { data -> File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(data.bytes) } } }
    }
}
