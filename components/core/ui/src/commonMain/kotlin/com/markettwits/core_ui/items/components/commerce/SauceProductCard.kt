package com.markettwits.core_ui.items.components.commerce

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun productLabelLines(): Int = if (LocalDensity.current.fontScale >= 1.3f) 3 else 2

@Composable
fun SauceProductCard(
    title: String,
    images: List<String>,
    current: String,
    previous: String?,
    discount: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: String? = null,
) {
    val photos = rememberProductPhotos(images)
    val colors = SauceTheme.colors
    OnBackgroundCard(modifier, shape = SauceShapes.field, onClick = onClick) {
        Column(Modifier.padding(SauceSpacing.small)) {
            val pager = if (photos.size > 1) rememberPagerState { photos.size } else null
            Box(Modifier.fillMaxWidth().aspectRatio(.9f).clip(SauceShapes.badge)) {
                if (pager == null) {
                    SauceProductImage(photos.firstOrNull(), Modifier.fillMaxSize(), thumbnail = true)
                } else {
                    HorizontalPager(pager, Modifier.fillMaxSize().semantics {
                        stateDescription = "Фото ${pager.currentPage + 1} из ${photos.size}"
                    }) { page ->
                        SauceProductImage(photos[page], Modifier.fillMaxSize(), thumbnail = true)
                    }
                }
                if (!previous.isNullOrBlank() && discount != null && discount > 0) {
                    Text(
                        "−$discount%", style = MaterialTheme.typography.labelMedium, color = colors.onActionSoft,
                        modifier = Modifier.padding(SauceSpacing.extraSmall)
                            .background(colors.actionSoft, SauceShapes.button)
                            .padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.extraSmall),
                    )
                }
            }
            // The indicator fits in the same inset as a single photo, keeping adjacent prices aligned.
            if (pager == null) Spacer(Modifier.height(SauceSpacing.medium)) else ProductPhotoIndicator(pager)
            // Reserve the last line for the SKU so a wrapped name cannot hide the size.
            val labelLines = productLabelLines()
            val titleLines = if (variant.isNullOrBlank()) labelLines else labelLines - 1
            val style = MaterialTheme.typography.bodyMedium
            // Separate paragraphs trim their line spacing. Keep the same minimum height in every card.
            val labelHeight = with(LocalDensity.current) { style.lineHeight.toDp() * labelLines }
            Column(Modifier.heightIn(min = labelHeight), verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                Text(title, style = style, color = colors.textPrimary,
                    maxLines = titleLines, overflow = TextOverflow.Ellipsis)
                if (!variant.isNullOrBlank()) {
                    Text(variant, style = style, color = colors.textSecondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(SauceSpacing.small))
            SaucePrice(current, previous)
        }
    }
}

@Composable
private fun ProductPhotoIndicator(pager: PagerState) {
    val colors = SauceTheme.colors
    Canvas(Modifier.fillMaxWidth().height(SauceSpacing.medium)) {
        val count = pager.pageCount
        if (count < 2) return@Canvas
        val visible = minOf(count, 7)
        val position = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, count - 1f)
        val first = (position.roundToInt() - visible / 2).coerceIn(0, count - visible)
        val direction = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
        val unit = SauceSpacing.extraSmall.toPx()
        val step = minOf(unit * 2.5f, size.width / visible)
        for (i in first until first + visible) {
            val offset = (i - first - (visible - 1) / 2f) * step * direction
            val active = (1f - abs(position - i)).coerceAtLeast(0f)
            val cut = i == first && first > 0 || i == first + visible - 1 && i < count - 1
            val height = if (cut) unit * .65f else unit
            val width = height + unit * active
            drawRoundRect(
                lerp(colors.border, colors.action, active),
                Offset(center.x + offset - width / 2, center.y - height / 2),
                Size(width, height), CornerRadius(height / 2),
            )
        }
    }
}
