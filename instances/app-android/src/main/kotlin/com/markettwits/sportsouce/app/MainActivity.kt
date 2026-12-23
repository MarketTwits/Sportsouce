package com.markettwits.sportsouce.app

import android.app.ActivityManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.arkivanov.decompose.defaultComponentContext
import com.markettwits.core.theme.SportSauceTheme
import com.markettwits.core.theme.component.ThemeComponentBase
import com.markettwits.sportsauce.deeplink.api.DeepLinkParser
import com.markettwits.sportsauce.deeplink.model.Deeplink
import com.markettwits.sportsouce.BuildConfig
import com.markettwits.sportsouce.root.LocalRetainFeedTab
import com.markettwits.sportsouce.root.RootComponentBase
import com.markettwits.sportsouce.root.RootContent
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.core.context.GlobalContext

class MainActivity : ComponentActivity() {

    private lateinit var rootComponent: RootComponentBase
    private lateinit var themeComponent: ThemeComponentBase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        installSplashScreen()
        val initialDeeplink = if (intent.data == null) null else runBlocking {
            parseDeeplinkOrNull(intent)
        }

        val defaultComponentContext = defaultComponentContext()
        rootComponent = RootComponentBase(defaultComponentContext)
        themeComponent = ThemeComponentBase(defaultComponentContext)

        val keepFeed = !getSystemService(ActivityManager::class.java).isLowRamDevice
        val rootModifier = when (BuildConfig.BUILD_TYPE) {
            "profile", "benchmark" -> Modifier.semantics { testTagsAsResourceId = true }
            else -> Modifier
        }
        setContent {
            SportSauceTheme(
                component = themeComponent
            ) { isDarkTheme ->
                val currentColorScheme = MaterialTheme.colorScheme
                SideEffect {
                    sportSauceSystemBarColors(
                        isDarkTheme = isDarkTheme,
                        colorScheme = currentColorScheme
                    )
                }
                CompositionLocalProvider(LocalRetainFeedTab provides keepFeed) {
                    RootContent(component = rootComponent, modifier = rootModifier)
                }
            }
        }

        initialDeeplink?.let { deeplink ->
            rootComponent.handleDeeplink(deeplink)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        lifecycleScope.launch {
            parseDeeplinkOrNull(intent)?.let { deeplink ->
                rootComponent.handleDeeplink(deeplink)
            }
        }
    }

    private suspend fun parseDeeplinkOrNull(intent: Intent): Deeplink.SportSauce? {
        return try {
            val deepLinkParser = GlobalContext.get().get<DeepLinkParser>()
            val deeplink = deepLinkParser.fromIntent(this, intent)
            deeplink as? Deeplink.SportSauce
        } catch (_: Exception) {
            null
        }
    }
}
