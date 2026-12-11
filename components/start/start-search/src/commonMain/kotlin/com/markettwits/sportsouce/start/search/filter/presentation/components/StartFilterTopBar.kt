package com.markettwits.sportsouce.start.search.filter.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.markettwits.core_ui.items.components.buttons.sauceClickable
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
fun StartFilterTopBar(modifier: Modifier = Modifier, title: String, goBack: () -> Unit) {
    Box(
        modifier
            .padding(start = 5.dp, end = 8.dp)
            .padding(vertical = 10.dp)
            .fillMaxWidth()
    ) {
        Icon(
            modifier = modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .sauceClickable {
                    goBack()
                },
            imageVector = Icons.Default.ArrowBackIosNew,
            contentDescription = "back",
            tint = SauceTheme.colors.action,
        )
        Text(
            modifier = modifier
                .align(Alignment.Center)
                .padding(start = 30.dp),
            text = title,
            color = SauceTheme.colors.action,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = MaterialTheme.typography.headlineSmall.fontWeight),
            fontSize = 18.sp
        )
    }
}
