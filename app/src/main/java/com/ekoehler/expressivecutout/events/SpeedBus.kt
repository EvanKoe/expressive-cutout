package com.ekoehler.expressivecutout.events

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * The combined upload + download speed and whether the device currently has a working
 * connection, published once a second while the overlay is running.
 *
 * [bytesPerSecond] is the sum of both directions on purpose: uploads are near zero during a
 * download and vice versa, so a single number reads as "total traffic" without the small pill
 * having to carry two values or a direction glyph.
 */
data class SpeedStatus(
    val bytesPerSecond: Long,
    val hasInternet: Boolean,
)

/**
 * Polls [TrafficStats] and publishes the delta since the last tick as [SpeedStatus], so the
 * resting pill's speed widget can draw live network speed. Started and stopped by
 * [com.ekoehler.expressivecutout.overlay.IslandOverlayController] alongside the other event
 * buses.
 *
 * The counters are read off the framework rather than through a socket, so polling costs
 * nothing beyond the coroutine wakeup and stays accurate with the system's own network
 * indicator.
 */
object SpeedBus {
    private val _status = MutableStateFlow<SpeedStatus?>(null)
    val status: StateFlow<SpeedStatus?> = _status

    private var job: Job? = null

    fun start(scope: CoroutineScope, context: Context) {
        if (job != null) return
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        var lastRx = TrafficStats.getTotalRxBytes()
        var lastTx = TrafficStats.getTotalTxBytes()
        var lastTime = System.currentTimeMillis()
        job = scope.launch(Dispatchers.Default) {
            while (true) {
                delay(TICK_MS)
                val now = System.currentTimeMillis()
                val rx = TrafficStats.getTotalRxBytes()
                val tx = TrafficStats.getTotalTxBytes()
                val elapsed = (now - lastTime) / 1000.0
                val bps = if (elapsed > 0.1) {
                    (((rx - lastRx) + (tx - lastTx)) / elapsed).toLong()
                } else {
                    0L
                }
                lastRx = rx
                lastTx = tx
                lastTime = now
                _status.value = SpeedStatus(
                    bytesPerSecond = bps.coerceAtLeast(0L),
                    hasInternet = checkInternet(cm),
                )
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        _status.value = null
    }

    /**
     * True when the active network is Wi-Fi or mobile data *and* it reports general internet
     * connectivity. Without the capability check a Wi-Fi network with no route out (a captive
     * portal, an unplugged router) would still light the widget up.
     */
    private fun checkInternet(cm: ConnectivityManager): Boolean {
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        val hasTransport = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        return hasTransport && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * One second matches what the system's own network indicator shows, so a user comparing the
     * two never sees one lag behind the other. Faster ticks would make the number unreadable
     * without telling them anything extra; slower ones would leave a burst of traffic invisible.
     */
    private const val TICK_MS = 1_000L
}