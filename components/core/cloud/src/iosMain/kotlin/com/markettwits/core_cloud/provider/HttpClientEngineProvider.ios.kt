package com.markettwits.core_cloud.provider

import io.ktor.client.engine.*
import io.ktor.client.engine.darwin.Darwin

actual fun defaultHttpClientEngine(): HttpClientEngineFactory<*> = Darwin
