package com.markettwits.sportsouce.start.presentation.result.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.bottom_sheet.ClosableDragHandle
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.components.textField.revealFocusedField
import com.markettwits.core_ui.items.components.textField.SauceTextField
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult

@Composable
internal fun FindResultContent(
    protocol: List<MemberResult>,
    mine: Set<Int>,
    surname: String,
    onDismiss: () -> Unit,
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
    // Measure the editor at its natural height, even with a landscape keyboard.
    SauceLazyColumn(
        modifier = Modifier.fillMaxWidth().imePadding(),
        contentPadding = PaddingValues(bottom = SauceSpacing.large),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
    ) {
        item { ClosableDragHandle(dismiss = onDismiss, title = "Найти себя") }
        item {
            SauceTextField(
                "Фамилия или стартовый номер", query, { query = it },
                Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large).revealFocusedField(),
            )
        }
        if (results.isEmpty() && query.isNotBlank()) {
            item {
                Text(
                    "Нет совпадений. Проверьте фамилию или введите номер.",
                    modifier = Modifier.padding(horizontal = SauceSpacing.large),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SauceTheme.colors.textSecondary,
                )
            }
        }
        items(results) { row ->
            ResultCard(
                modifier = Modifier.padding(horizontal = SauceSpacing.large),
                result = row,
                highlight = if (row.id in mine) "Ваш результат" else null,
                onClickMemberResult = select,
            )
        }
    }
}
