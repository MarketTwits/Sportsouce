package com.markettwits.buildkonfig

import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.appendPathSegments

data class SportsauceEnvironment(
    val name: String,
    val apiBaseUrl: String,
    val websiteBaseUrl: String,
    val guestProfileUrl: String,
) {
    val isDev: Boolean get() = name == "dev"
    val websiteHost: String get() = Url(websiteBaseUrl).host.lowercase()
    val shopHost: String get() = "shop.$websiteHost"

    fun websiteUrl(path: String): String = "${websiteBaseUrl.trimEnd('/')}/${path.trimStart('/')}"

    fun shopProductUrl(id: String): String = URLBuilder(websiteBaseUrl).apply {
        host = shopHost
        appendPathSegments("product", id, encodeSlash = true)
    }.buildString()

    companion object {
        val Prod = SportsauceEnvironment(
            "prod", BuildKonfig.PROD_API_URL, BuildKonfig.PROD_WEBSITE_URL, BuildKonfig.PROD_GUEST_PROFILE_URL,
        )
        val Dev = SportsauceEnvironment(
            "dev", BuildKonfig.DEV_API_URL, BuildKonfig.DEV_WEBSITE_URL, BuildKonfig.DEV_GUEST_PROFILE_URL,
        )

        fun named(name: String): SportsauceEnvironment = when (name) {
            "prod" -> Prod
            "dev" -> Dev
            else -> error("Unknown Sportsauce environment: $name")
        }
    }
}

/** Selected by the application before constructing any feature components. */
object SportsauceRuntime {
    private var selected: SportsauceEnvironment? = null

    val environment: SportsauceEnvironment get() = selected ?: SportsauceEnvironment.Prod

    fun initialize(environment: SportsauceEnvironment) {
        check(selected == null || selected == environment) { "Sportsauce environment is already configured" }
        selected = environment
    }
}
