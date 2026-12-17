package com.markettwits.core_ui.items.components.textField

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.text.input.KeyboardCapitalization

object PersonFieldHints {
    const val Name = "Иван"
    const val Surname = "Иванов"
    const val Patronymic = "Иванович"
    const val Email = "name@example.ru"
    const val Phone = "+7 (900) 123-45-67"
    const val Birthday = "ДД.ММ.ГГГГ"
    const val Sex = "Выберите пол"
    const val City = "Выберите город"
    const val Team = "Выберите команду"
}

/** Only user edits pass through here. Keep the rest of the name and any existing model data intact. */
object PersonNameInput : InputTransformation {
    override val keyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.Words,
        autoCorrectEnabled = false,
    )

    override fun TextFieldBuffer.transformInput() {
        val first = asCharSequence().indexOfFirst { !it.isWhitespace() }
        if (first < 0) return
        val letter = asCharSequence()[first]
        if (letter.isLowerCase()) replace(first, first + 1, letter.uppercaseChar().toString())
    }
}
