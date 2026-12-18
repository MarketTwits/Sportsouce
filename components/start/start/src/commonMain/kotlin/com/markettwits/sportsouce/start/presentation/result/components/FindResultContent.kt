package com.markettwits.sportsouce.start.presentation.result.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.components.textField.SauceTextField
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult

@Composable
internal fun FindResultContent(
    protocol: List<MemberResult>,
    mine: Set<Int>,
    surname: String,
    select: (MemberResult) -> Unit,
) {
    var query by remember { mutableStateOf(if (mine.isEmpty()) surname else "") }
    val results = remember(query, protocol, mine) {
        val value = query.trim()
        protocol.filter {
            if (value.isEmpty()) it.id in mine
            else it.name.contains(value, ignoreCase = true) || it.bodyNumber.equals(value.removePrefix("№").trim(), ignoreCase = true)
        }
    }
    Column(Modifier.fillMaxWidth().padding(SauceSpacing.large).imePadding(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
        SauceTextField("Фамилия или стартовый номер", query, { query = it }, Modifier.fillMaxWidth())
        if (results.isEmpty() && query.isNotBlank()) {
            Text("Нет совпадений. Проверьте фамилию или введите номер.", style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary)
        }
        if (results.isNotEmpty()) SauceLazyColumn(Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
            items(results) { row ->
                ResultCard(result = row, highlight = if (row.id in mine) "Ваш результат" else null, onClickMemberResult = select)
            }
        }
    }
}
