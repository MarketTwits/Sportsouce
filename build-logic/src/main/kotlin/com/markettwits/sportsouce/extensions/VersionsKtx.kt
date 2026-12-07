package com.markettwits.sportsouce.extensions

import org.gradle.api.Project

const val SPORTSAUCE_DEV_VERSION_SUFFIX = "-dev"

val Project.PROJECT_VERSION_NAME: String
    get() = libs.versions.versionName.get()

val Project.PROJECT_VERSION_CODE: Int
    get() = libs.versions.versionCode.get().toInt()
