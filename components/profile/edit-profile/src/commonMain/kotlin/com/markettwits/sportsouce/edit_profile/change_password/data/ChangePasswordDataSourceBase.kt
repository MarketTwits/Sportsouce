package com.markettwits.sportsouce.edit_profile.change_password.data

import com.markettwits.sportsouce.auth.service.api.AuthDataSource
import com.markettwits.sportsouce.profile.cloud.SportSauceNetworkProfileApi
import com.markettwits.sportsouce.profile.cloud.model.update.ChangePasswordRequest

class ChangePasswordDataSourceBase(
    private val service: SportSauceNetworkProfileApi,
    private val auth: AuthDataSource,
) : ChangePasswordDataSource {

    override suspend fun changePassword(password: String, newPassword: String): Result<String> =
        auth.updatePassword(newPassword) { token ->
            service.changePassword(ChangePasswordRequest(password, newPassword), token).message
        }
}
