package com.markettwits.core_ui.items.components.textField

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.byValue

fun digitsOnlyInput(maxDigits: Int): InputTransformation = InputTransformation.byValue { _, proposed ->
    proposed.filter(Char::isDigit).take(maxDigits)
}
