package com.markettwits.core_ui.items.image

import coil3.PlatformContext
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

private val connectivity = mutableStateOf(ImageNetwork())
private var registered = false

private fun publish(state: ImageNetwork) {
    if (state == connectivity.value) return
    imageConnectionProbe?.invoke(state)
    connectivity.value = state
}

@Synchronized
internal actual fun imageNetwork(context: PlatformContext): State<ImageNetwork> {
    if (!registered) {
        registered = true
        val manager = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        // Process lifetime, one callback for all windows. Never retain an Activity.
        try {
            manager.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                private var active: Network? = null

                override fun onAvailable(network: Network) {
                    if (network == active) return
                    active = network
                    publish(connectivity.value.copy(online = false))
                }

                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    if (network != active) return
                    val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                    val initialRate = initialImageRate(caps.linkDownstreamBandwidthKbps)
                    val previous = connectivity.value
                    if (previous.online != online) {
                        // Registration also reports the current connection. It is not a handover.
                        publish(ImageNetwork(
                            online = online,
                            generation = previous.generation + if (online) 1 else 0,
                            handover = online && previous.generation > 0,
                            metered = metered,
                            initialRate = initialRate,
                        ))
                    } else if (previous.metered != metered || previous.initialRate != initialRate) {
                        publish(previous.copy(metered = metered, initialRate = initialRate))
                    }
                }

                override fun onLost(network: Network) {
                    if (network == active) {
                        active = null
                        publish(connectivity.value.copy(online = false))
                    }
                }
            })
            if (manager.activeNetwork == null) publish(ImageNetwork(online = false))
        } catch (_: SecurityException) {
            // Hosts without ACCESS_NETWORK_STATE still have bounded retries.
        }
    }
    return connectivity
}
