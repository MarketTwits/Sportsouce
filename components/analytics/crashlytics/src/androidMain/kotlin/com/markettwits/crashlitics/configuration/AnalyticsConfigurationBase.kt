package com.markettwits.crashlitics.configuration

import kotlin.reflect.KProperty

class AnalyticsConfigurationBase(private val enabled: Boolean) : AnalyticsConfigurationAbstract(enabled) {
    operator fun getValue(thisRef: Any?, property: KProperty<*>): AnalyticsConfigurationAbstract =
        AnalyticsConfigurationBase(enabled)
}
