package com.markettwits.sportsouce.starts.common

import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.common.presentation.startKindOfSportsIcon
import com.markettwits.sportsouce.starts.common.presentation.startSportIcon
import kotlin.test.Test
import kotlin.test.assertSame

class SportIconsTest {
    @Test
    fun cardsAndScheduleAgreeForCurrentAndArchiveDisciplines() {
        val cases = listOf(
            Triple(2, "лыжные гонки", SauceIcons.CrossCountrySkiing),
            Triple(7, "гонка с препятствиями", SauceIcons.ObstacleRace),
            Triple(9, "бег", SauceIcons.Running),
            Triple(14, "плавание", SauceIcons.Swimming),
            Triple(15, "триатлон", SauceIcons.Triathlon),
            Triple(16, "велоспорт", SauceIcons.Cycling),
            Triple(17, "функциональный тренинг", SauceIcons.Strength),
            Triple(18, "детская группа", SauceIcons.KidsGroup),
        )
        for ((id, name, icon) in cases) {
            assertSame(icon, startKindOfSportsIcon(StartsListItem.KindOfSport(id, name)))
            assertSame(icon, startSportIcon(id, "переименовано"))
            assertSame(icon, startSportIcon(-1, " ${name.uppercase()} "))
        }
        assertSame(SauceIcons.Swimming, startSportIcon(14, "бег"))
        assertSame(SauceIcons.OtherSport, startSportIcon(1000, "новая дисциплина"))
    }
}
