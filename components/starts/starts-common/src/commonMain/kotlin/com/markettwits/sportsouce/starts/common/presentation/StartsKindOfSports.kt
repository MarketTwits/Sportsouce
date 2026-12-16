package com.markettwits.sportsouce.starts.common.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.starts.common.domain.StartsListItem


@Composable
fun startKindOfSportsColor(kindOfSports: StartsListItem.KindOfSport): Color {
    return when (kindOfSports.name.lowercase()) {
        "велоспорт" -> Color(0xFFBA1EE5)
        "триатлон" -> Color(0xFFD81B60)
        "плавание" -> Color(0xFF00ACC1)
        "бег" -> Color(0xFF43A047)
        "гонка с препятствиями" -> Color(0xFFF4511E)
        "лыжные гонки" -> SauceTheme.colors.action
        else -> Color.Gray
    }
}

fun startKindOfSportsIcon(kindOfSports: StartsListItem.KindOfSport): ImageVector =
    startSportIcon(kindOfSports.id, kindOfSports.name)

// Archive records may lack a current discipline ID. Keep the display name for that fallback.
fun startSportIcon(id: Int, name: String): ImageVector {
    val sportId = if (id in knownSports) id else legacySports[name.trim().lowercase()]
    return when (sportId) {
        2 -> SauceIcons.CrossCountrySkiing
        7 -> SauceIcons.ObstacleRace
        9 -> SauceIcons.Running
        14 -> SauceIcons.Swimming
        15 -> SauceIcons.Triathlon
        16 -> SauceIcons.Cycling
        17 -> SauceIcons.Strength
        18 -> SauceIcons.KidsGroup
        else -> SauceIcons.OtherSport
    }
}

private val legacySports = mapOf(
    "лыжные гонки" to 2,
    "гонка с препятствиями" to 7,
    "бег" to 9,
    "плавание" to 14,
    "триатлон" to 15,
    "велоспорт" to 16,
    "функциональный тренинг" to 17,
    "детская группа" to 18,
)
private val knownSports = legacySports.values.toSet()
