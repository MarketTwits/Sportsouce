package com.markettwits.sportsouce.club.info.presentation.components.features

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.sportsouce.club.common.presentation.ClubNotice
import com.markettwits.sportsouce.club.info.domain.models.ClubFeature
import com.markettwits.sportsouce.club.info.presentation.components.ClubInfoDescription
import com.markettwits.sportsouce.club.info.presentation.components.ClubInfoHeader
import com.markettwits.sportsouce.club.info.presentation.components.ClubInfoList

@Composable
internal fun ClubFeaturesContent(modifier: Modifier = Modifier, features: List<ClubFeature>) {
    ClubInfoList(
        items = features,
        itemId = { it.id },
        modifier = modifier,
        emptyContent = { ClubNotice("Возможности клуба", "Подробности появятся здесь позже.") },
    ) { feature, openPhoto ->
        ClubInfoHeader(feature.name, feature.imageUrl, openPhoto)
        ClubInfoDescription(feature.description)
    }
}
