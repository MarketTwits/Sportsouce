package com.markettwits.core.errors.api.composable

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.core.errors.api.throwable.reportMappedError
import com.markettwits.core.errors.api.throwable.toSauceError

@Composable
fun Throwable.rememberSauceError(): SauceError {
    if (this is SauceError) return this
    val error = remember(this) { toSauceError() }
    LaunchedEffect(this) { reportMappedError(error) }
    return error
}
