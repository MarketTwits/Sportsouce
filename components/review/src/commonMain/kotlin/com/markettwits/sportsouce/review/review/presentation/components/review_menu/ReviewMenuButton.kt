package com.markettwits.sportsouce.review.review.presentation.components.review_menu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.markettwits.core_ui.items.theme.LocalDarkOrLightTheme
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

private val ReviewMenuDarkSurface = Color(0xFF171A20)

@Composable
fun ReviewMenuButton(
    modifier: Modifier = Modifier,
    title: String,
    icon: ImageVector,
    accentColor: Color,
    backgroundColor: Color,
    shape: Shape = SauceShapes.field,
    onClick : () -> Unit,
) {
    val isDark = LocalDarkOrLightTheme.current
    val colors = SauceTheme.colors
    val (contentColor, containerColor) = when {
        colors.background == Color.Black -> {
            val content = lerp(accentColor, colors.textPrimary, 0.72f)
            val container = accentColor.copy(alpha = 0.13f).compositeOver(colors.surface)
            content to container
        }
        isDark -> lerp(accentColor, Color.White, 0.62f) to
            accentColor.copy(alpha = 0.26f).compositeOver(ReviewMenuDarkSurface)
        else -> accentColor to backgroundColor
    }

    Row(
        modifier = modifier
            .heightIn(min = 58.dp)
            .clip(shape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            color = contentColor,
            maxLines = 1,
            fontSize = 15.sp,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = MaterialTheme.typography.headlineSmall.fontWeight),
            modifier = Modifier.weight(1f)
        )
    }
}

/** Only the exposed corners of the two-column menu carry the large card radius. */
internal fun reviewMenuShape(index: Int, count: Int): RoundedCornerShape {
    val outer = SauceShapes.card.topStart
    val inner = androidx.compose.foundation.shape.CornerSize(SauceSpacing.extraSmall)
    val isLastInLeftColumn = index % 2 == 0 && index + 2 >= count
    val isLastInRightColumn = index % 2 == 1 && index + 2 >= count
    return RoundedCornerShape(
        topStart = if (index == 0) outer else inner,
        topEnd = if (index == 1 || count == 1) outer else inner,
        bottomStart = if (isLastInLeftColumn) outer else inner,
        bottomEnd = if (isLastInRightColumn || index == count - 1) outer else inner,
    )
}
