package com.markettwits.sportsouce.bottom_bar.components

import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.sportsouce.bottom_bar.model.BottomBarConfiguration
import com.markettwits.sportsouce.bottom_bar.model.BottomNavigationItem

internal fun defaultMenuItems(): List<BottomNavigationItem> {
    return listOf(
        BottomNavigationItem(
            title = "Старты",
            selectedIcon = SauceIcons.FlagFilled,
            unselectedIcon = SauceIcons.Flag,
            bottomBarConfiguration = BottomBarConfiguration.Home,
            hasNews = false,
        ),
        BottomNavigationItem(
            title = "Обзор",
            selectedIcon = SauceIcons.TimelineFilled,
            unselectedIcon = SauceIcons.Timeline,
            hasNews = false,
            bottomBarConfiguration = BottomBarConfiguration.Review,
        ),
        BottomNavigationItem(
            title = "Слоты",
            selectedIcon = SauceIcons.TicketFilled,
            unselectedIcon = SauceIcons.Ticket,
            bottomBarConfiguration = BottomBarConfiguration.MyStarts,
            hasNews = false,
        ),
        BottomNavigationItem(
            title = "Профиль",
            selectedIcon = SauceIcons.ProfileFilled,
            unselectedIcon = SauceIcons.Profile,
            hasNews = false,
            bottomBarConfiguration = BottomBarConfiguration.Profile,
        ),
    )
}
