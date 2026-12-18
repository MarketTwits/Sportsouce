package com.markettwits.schedule.schedule.presentation.components.list.common.kind_of_sport_list_info

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.markettwits.sportsouce.starts.common.presentation.startSportIcon
import com.markettwits.core_ui.items.theme.SportSouceColor
import com.markettwits.starts_common.domain.StartsListItem

interface KindOfSportsInfoMapper {

    fun mapStarts(
        startsListItem: List<StartsListItem>,
        defaultColor: Color,
    ): List<KindOfSportsInfo>

    fun mapSelectedSport(
        startsList: List<StartsListItem>, sportId: Int
    ): List<StartsListItem>

    fun mapSportColor(sportId: Int, defaultColor: Color): Color
    fun mapSportIcon(sportId: Int, name: String = ""): ImageVector
}

object KindOfSportsInfoMapperBase : KindOfSportsInfoMapper {

    override fun mapStarts(
        startsListItem: List<StartsListItem>,
        defaultColor: Color,
    ): List<KindOfSportsInfo> {
        val kindOfSportsMap = startsListItem
            .flatMap { it.kindOfSports }
            .groupingBy { it.id }
            .eachCount()

        return kindOfSportsMap.map { (id, count) ->
            val name = startsListItem.asSequence().flatMap { it.kindOfSports.asSequence() }
                .first { it.id == id }.name
            KindOfSportsInfo(
                sportId = id,
                title = name,
                count = count,
                color = mapSportColor(id, defaultColor),
                icon = mapSportIcon(id, name)
            )
        }
    }

    override fun mapSelectedSport(
        startsList: List<StartsListItem>,
        sportId: Int
    ): List<StartsListItem> =
        startsList.filter { startsItem ->
            startsItem.kindOfSports.any { kindOfSport -> kindOfSport.id == sportId }
        }

    override fun mapSportColor(sportId: Int, defaultColor: Color): Color =
        sportColors[sportId] ?: defaultColor

    override fun mapSportIcon(sportId: Int, name: String): ImageVector = startSportIcon(sportId, name)

    private val sportColors = mapOf(
        16 to SportSouceColor.SportSouceRegistryOpenGreen,        // bike
        15 to SportSouceColor.SportSouceStartEndedPink,         // triathlon
        14 to SportSouceColor.SportSouceBlue,       // swimming
        9 to SportSouceColor.SportSouceRegistryCommingSoonYellow,       // run
        7 to SportSouceColor.SportSouceLightRed,      // race with obstacles
        2 to SportSouceColor.SportSouceLighBlue          // ski race
    )
}
