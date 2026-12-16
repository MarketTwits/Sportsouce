package com.markettwits.schedule.schedule.presentation.components.list.calendar_pager

import com.markettwits.core_ui.items.icons.SauceIcons

fun defaultStartCalendarPages(): List<PagerTopBar> =
    listOf(
        PagerTopBar(
            title = "Неделя",
            icon = SauceIcons.CalendarWeek
        ),
        PagerTopBar(
            title = "Месяц",
            icon = SauceIcons.CalendarMonth
        ),
        PagerTopBar(
            "Год",
            icon = SauceIcons.Calendar
        )
    )