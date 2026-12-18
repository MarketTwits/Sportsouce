package com.markettwits.sportsouce.starts.common.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.markettwits.core_ui.items.theme.SauceTheme


/**
 * @param 0 - Start close
 * @param 1 - The start has been postponed
 * @param 2 - Registration will start soon
 * @param 3 - Registration is open
 * @param 4 - Registration is closed, wait for the start
 * @param 5 - The start is taking place
 * @param 6 - Start ended
 */
@Composable
fun startStatusBackground(statusCode: Int): Color =
    when (statusCode) {
        1 -> SauceTheme.colors.danger.container
        2 -> SauceTheme.colors.warning.container
        3 -> SauceTheme.colors.success.container
        4 -> SauceTheme.colors.warning.container
        5 -> SauceTheme.colors.success.container
        6 -> SauceTheme.colors.neutral.container
        else -> SauceTheme.colors.brandContainer
    }