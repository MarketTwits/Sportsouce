package com.markettwits.sportsouce.auth.flow.api

import android.app.Application
import com.vk.id.VKID

object VkSignIn {
    internal var sdk: VKID? = null
        private set

    fun initialize(application: Application) {
        VKID.init(application)
        sdk = VKID.instance
    }
}
