package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.core_ui.items.icons.SauceIcons

@Composable
internal fun StartInsurancePanel(
    modifier: Modifier = Modifier,
    onClickUrl: (String) -> Unit,
) {
    StartServiceCard(
        modifier = modifier,
        title = "Спортивная страховка",
        description = "Полис для соревнований и сборов. От 1 дня до 1 года.",
        action = "Оформить страховку",
        icon = SauceIcons.ShieldCheck,
        onClick = { onClickUrl(SportsauceRuntime.environment.websiteUrl("insurance")) },
    )
}
