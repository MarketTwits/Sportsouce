package com.markettwits.sportsouce.auth.service.api

import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode

fun Throwable.requiresSignIn(): Boolean =
    this is AuthException || (this is ClientRequestException && response.status == HttpStatusCode.Unauthorized)
