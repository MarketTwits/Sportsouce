package com.markettwits.sportsouce.club.common.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.markettwits.core_ui.items.theme.LocalDarkOrLightTheme
import com.markettwits.core_ui.items.theme.SauceColors
import com.markettwits.core_ui.items.theme.SauceStatusColors
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.club.cloud.models.subscription.SubscriptionColor
import com.markettwits.sportsouce.club.info.domain.models.Trainer
import com.markettwits.sportsouce.club.info.domain.models.Training

@Immutable
internal data class ClubAccentColors(val content: Color, val container: Color) {
    val selectionColors get() = SauceStatusColors(content, container)
}

/** Website plan colors; softer surfaces and brighter foregrounds keep the same meaning at night. */
internal fun SubscriptionColor.clubColors(dark: Boolean): ClubAccentColors = when (this) {
    SubscriptionColor.GREEN -> ClubAccentColors(Color(if (dark) 0xFF79DAB7 else 0xFF137A52), Color(if (dark) 0xFF173D34 else 0xFFE8F6EF))
    SubscriptionColor.BLUE -> ClubAccentColors(Color(if (dark) 0xFFA8BFFF else 0xFF3159DF), Color(if (dark) 0xFF24375A else 0xFFEDF3FE))
    SubscriptionColor.PURPLE -> ClubAccentColors(Color(if (dark) 0xFFCFB4FF else 0xFF7250B8), Color(if (dark) 0xFF352B4B else 0xFFF3EEFC))
    SubscriptionColor.ORANGE -> ClubAccentColors(Color(if (dark) 0xFFF4BA82 else 0xFFA65815), Color(if (dark) 0xFF44301F else 0xFFFFF1DF))
}

@Composable
internal fun SubscriptionColor.clubColors() = clubColors(LocalDarkOrLightTheme.current)

internal const val PhotoEdgeOpacity = .46f
internal const val PhotoLabelOpacity = .59f

/** Only the glass is tinted. Keep the label opaque, including on very bright snow photos. */
internal fun ClubAccentColors.photoTint(colors: SauceColors, trainer: Boolean, dark: Boolean): Color = when {
    trainer && dark -> colors.material.scrim.copy(alpha = .14f).compositeOver(container)
    trainer -> lerp(container, content, .10f)
    dark -> content
    else -> colors.material.scrim.copy(alpha = .33f).compositeOver(content)
}

/** Fallback for groups without tariffs and older responses without identifiers. */
internal enum class ClubSport(val accent: SubscriptionColor) {
    Strength(SubscriptionColor.ORANGE),
    Swimming(SubscriptionColor.PURPLE),
    Skiing(SubscriptionColor.BLUE),
    Running(SubscriptionColor.GREEN),
    Other(SubscriptionColor.BLUE),
}

internal fun clubSport(direction: String): ClubSport {
    val name = direction.lowercase()
    return when {
        "функц" in name || "силов" in name || "офп" in name -> ClubSport.Strength
        "плав" in name -> ClubSport.Swimming
        "лыж" in name -> ClubSport.Skiing
        "бег" in name -> ClubSport.Running
        else -> ClubSport.Other
    }
}

internal fun clubDirectionAccent(direction: String) = clubSport(direction).accent

internal val Training.clubAccent: SubscriptionColor get() = accent ?: discipline.accent
internal val Trainer.clubAccent: SubscriptionColor get() =
    accent ?: clubDirectionAccent(kindOfSports.firstOrNull().orEmpty())

/** Scope the direction to the actions it owns. The screen background and error colors stay in the app palette. */
internal fun SauceColors.withClubAccent(accent: SubscriptionColor, dark: Boolean): SauceColors {
    val tone = accent.clubColors(dark)
    return copy(material = material.copy(
        primary = tone.content,
        onPrimary = if (dark) background else onAction,
        primaryContainer = tone.container,
        onPrimaryContainer = tone.content,
        surfaceVariant = lerp(surface, tone.content, if (dark) .18f else .14f),
    ))
}

@Composable
internal fun ClubActionTheme(accent: SubscriptionColor?, content: @Composable () -> Unit) {
    if (accent == null) {
        content()
        return
    }
    val base = SauceTheme.colors
    val dark = LocalDarkOrLightTheme.current
    val colors = remember(base, accent, dark) { base.withClubAccent(accent, dark) }
    SauceTheme(colors = colors, darkTheme = dark, content = content)
}
