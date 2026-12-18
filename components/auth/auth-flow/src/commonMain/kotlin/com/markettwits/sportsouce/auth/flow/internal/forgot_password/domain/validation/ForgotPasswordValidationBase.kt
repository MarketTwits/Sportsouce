package com.markettwits.sportsouce.auth.flow.internal.forgot_password.domain.validation

import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.ValidationUtils

internal class ForgotPasswordValidationBase : ForgotPasswordValidation {
    override suspend fun map(email: String): Result<String> = runCatching {
        require(ValidationUtils.validateEmail(email).isValid)
        email.trim()
    }
}
