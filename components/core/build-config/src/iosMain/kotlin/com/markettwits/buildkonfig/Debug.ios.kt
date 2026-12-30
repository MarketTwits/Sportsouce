package com.markettwits.buildkonfig

@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
actual val isDebugMode: Boolean get() = kotlin.native.Platform.isDebugBinary
