package com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.use_case

import com.markettwits.sportsouce.auth.service.api.RegistrationOutcome
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.model.SignUpStatement

internal interface SignUpUseCase {
    suspend fun retryProfile(): Result<Unit>
    suspend fun registry(signUpStatement: SignUpStatement): Result<RegistrationOutcome>
}
