package com.markettwits.sportsouce.club

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.markettwits.sportsouce.club.common.presentation.PhotoEdgeOpacity
import com.markettwits.sportsouce.club.common.presentation.PhotoLabelOpacity
import com.markettwits.sportsouce.club.common.presentation.photoTint
import com.markettwits.core_ui.items.theme.DeepBlackSauceColors
import com.markettwits.core_ui.items.theme.sauceColors
import com.markettwits.sportsouce.club.common.presentation.withClubAccent
import com.markettwits.sportsouce.club.cloud.models.subscription.SubscriptionColor
import com.markettwits.sportsouce.club.common.presentation.clubColors
import com.markettwits.sportsouce.club.common.presentation.clubDirectionAccent
import kotlin.test.*

class ClubAccentTest {
    @Test fun allWebsiteAccentsKeepReadableTextInBothThemes() {
        for (dark in listOf(false, true)) {
            val colors = SubscriptionColor.entries.map { it.clubColors(dark) }
            assertEquals(4, colors.map { it.content }.distinct().size)
            for (palette in colors) {
                for (background in listOf(palette.container, sauceColors(dark).surface, sauceColors(dark).background)) {
                    val a = palette.content.luminance(); val b = background.luminance()
                    val ratio = (maxOf(a, b) + .05f) / (minOf(a, b) + .05f)
                    assertTrue(ratio >= 4.5f, "Accent text contrast is $ratio in dark=$dark")
                }
            }
        }
    }

    @Test fun accentKeepsActionLabelsLegibleAndLeavesNeutralAndErrorSurfacesAlone() {
        for (base in listOf(sauceColors(false), sauceColors(true), DeepBlackSauceColors)) {
            for (accent in SubscriptionColor.entries) {
                val themed = base.withClubAccent(accent, base != sauceColors(false))
                val a = themed.action.luminance()
                val b = themed.onAction.luminance()
                assertTrue((maxOf(a, b) + .05f) / (minOf(a, b) + .05f) >= 4.5f)
                assertEquals(base.surface, themed.surface)
                assertEquals(base.background, themed.background)
                assertEquals(base.danger, themed.danger)
            }
        }
    }

    @Test fun photoCaptionsRemainLegibleOnBlackAndWhiteCovers() {
        for (colors in listOf(sauceColors(false), sauceColors(true), DeepBlackSauceColors)) {
            val dark = colors != sauceColors(false)
            for (accent in SubscriptionColor.entries) for (trainer in listOf(true, false)) {
                val tint = accent.clubColors(dark).photoTint(colors, trainer, dark)
                val label = if (trainer) colors.textPrimary else if (dark) colors.background else colors.onAction
                for (photo in listOf(Color.Black, Color.White)) {
                    val edge = tint.copy(alpha = PhotoEdgeOpacity).compositeOver(photo)
                    val band = tint.copy(alpha = PhotoLabelOpacity).compositeOver(edge)
                    val a = band.luminance()
                    val b = label.luminance()
                    val ratio = (maxOf(a, b) + .05f) / (minOf(a, b) + .05f)
                    assertTrue(ratio >= 4.5f, "$accent trainer=$trainer dark=$dark photo=$photo contrast=$ratio")
                    assertNotEquals(edge, band)
                    assertNotEquals(tint, band)
                }
            }
        }
    }

    @Test fun scheduleAndWorkoutColorsMatchTheWebsiteSubscriptionDirections() {
        assertEquals(SubscriptionColor.GREEN, clubDirectionAccent("Беговые тренировки"))
        assertEquals(SubscriptionColor.BLUE, clubDirectionAccent("Лыжные тренировки"))
        assertEquals(SubscriptionColor.PURPLE, clubDirectionAccent("Тренировка по плаванию"))
        assertEquals(SubscriptionColor.ORANGE, clubDirectionAccent("Функциональный тренинг"))
        assertEquals(SubscriptionColor.BLUE, clubDirectionAccent("Новое направление"))
    }
}
