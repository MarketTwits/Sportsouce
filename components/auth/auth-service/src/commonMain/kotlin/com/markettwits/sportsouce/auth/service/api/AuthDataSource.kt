package com.markettwits.sportsouce.auth.service.api

import com.markettwits.sportsouce.auth.cloud.model.change.ChangeProfileInfoRequest
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.User
import com.markettwits.sportsouce.auth.cloud.model.sign_up.SignUpRequest
import kotlinx.coroutines.flow.Flow

enum class RegistrationOutcome { Authenticated, SignInRequired, ProfilePending }

interface AuthDataSource {

    /**
     * Registers a new user with the provided sign-up statement.
     *
     * @param signUpStatement the sign-up statement containing user details
     * @return a Result object indicating the success or failure of the
     *     registration process
     */
    suspend fun register(signUpRequest: SignUpRequest): Result<RegistrationOutcome>

    /**
     * Attempts to log in a user with the provided email and password.
     *
     * @param password the password of the user
     * @param email the email of the user
     * @return a SignInUiState object representing the UI state after the login
     *     attempt
     */
    suspend fun logIn(emailOrPhone: String, password: String): Result<User>

    /** Persist the new password only if the server accepts it and the original session still owns the store. */
    suspend fun updatePassword(password: String, submit: suspend (token: String) -> String): Result<String>

    /**
     * Updates the authentication token.
     *
     * @return the updated authentication token
     */
    suspend fun updateToken(): Result<String>

    /**
     * Observes changes in the authenticated user's data.
     *
     * @return a Flow of Result objects containing the user data
     */
    suspend fun observeUser(): Flow<User>

    /**
     * Retrieves the authenticated user's data.
     *
     * @return a Result object containing the user data
     */
    suspend fun user(): Result<User>

    /**
     * Return current shared user
     *
     * @return a Result object containing the user data
     */
    suspend fun sharedUser() : Result<SharedUser>

    /**
     * Retrieves the authenticated user's ID data.
     *
     * @return a Result object containing the user id
     */
    suspend fun userID() : Result<Int>

    /** Reads the current account ID from stored credentials without a network request. */
    suspend fun cachedUserId(): Result<Int>

    /**
     * Updates the profile information of the authenticated user.
     *
     * @param request the request containing the updated profile information
     * @return a Result object indicating the success or failure of the update
     *     operation
     */
    suspend fun updateUser(request: ChangeProfileInfoRequest): Result<Unit>

    /**
     * Retrieves the authenticated user's data.
     *
     * @return the authenticated user's data
     */
    suspend fun auth(): Result<User>

    /** Clears all locally stored user data. */
    suspend fun clear()
}
