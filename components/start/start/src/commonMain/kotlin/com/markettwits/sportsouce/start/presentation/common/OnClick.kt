package com.markettwits.sportsouce.start.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.markettwits.core_ui.items.theme.SauceTheme

typealias OnClick = () -> Unit

/**
 * @param 0 - Start close
 * @param 1 - The start has been postponed
 * @param 2 - Registration will start soon
 * @param 3 - Registration is open
 * @param 4 - Registration is closed, wait for the start
 * @param 6 - Start ended
 */
@Composable
fun startStatusBackground(statusCode: Int): Color =
    when (statusCode) {
        1 -> SauceTheme.colors.danger.container
        2 -> SauceTheme.colors.warning.container
        3 -> SauceTheme.colors.success.container
        5 -> SauceTheme.colors.success.container
        4 -> SauceTheme.colors.warning.container
        6 -> SauceTheme.colors.neutral.container
        else -> SauceTheme.colors.brandContainer
    }