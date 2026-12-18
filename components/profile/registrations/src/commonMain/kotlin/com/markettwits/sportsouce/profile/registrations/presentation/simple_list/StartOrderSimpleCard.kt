package com.markettwits.sportsouce.profile.registrations.presentation.simple_list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.markettwits.core_ui.items.image.SauceCoverImage
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.Shapes
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderInfo


@Composable
fun StartOrderSimpleCard(
    modifier: Modifier = Modifier,
    start: StartOrderInfo,
    onItemClick: (StartOrderInfo) -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(10.dp)
            .clip(Shapes.medium)
            .clickable {
                onItemClick(start)
            }
    ) {
        Row {
            ImageCard(
                image = start.image,
            )
            ImageCardInfo(
                modifier = Modifier.padding(start = 10.dp),
                title = start.startTitle,
                dateStart = start.dateStartPreview,
                kindOfSport = start.payment.title
            )
        }
    }
}

@Composable
private fun ImageCard(
    modifier: Modifier = Modifier,
    image: String,
) {
    SauceCoverImage(image, modifier.size(width = 70.dp, height = 90.dp).clip(SauceShapes.field))
}

@Composable
private fun ImageCardInfo(
    modifier: Modifier = Modifier,
    title: String,
    dateStart : String,
    kindOfSport : String,
) {
    Column(
        modifier = Modifier
    ) {
        Text(
            modifier = modifier,
            text = title,
            color = MaterialTheme.colorScheme.tertiary,
            overflow = TextOverflow.Ellipsis,
            maxLines = 2,
            lineHeight = 16.sp,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = MaterialTheme.typography.headlineSmall.fontWeight),
            fontSize = 14.sp,
            textAlign = TextAlign.Start
        )
        Spacer(Modifier.height(4.dp))
        Text(
            modifier = modifier,
            text = dateStart,
            color = MaterialTheme.colorScheme.outline,
            overflow = TextOverflow.Ellipsis,
            maxLines = 2,
            lineHeight = 14.sp,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 12.sp,
            textAlign = TextAlign.Start
        )
        Spacer(Modifier.height(4.dp))
        Text(
            modifier = modifier,
            text = kindOfSport,
            color = MaterialTheme.colorScheme.outline,
            overflow = TextOverflow.Ellipsis,
            maxLines = 2,
            lineHeight = 14.sp,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 12.sp,
            textAlign = TextAlign.Start
        )
    }
}
