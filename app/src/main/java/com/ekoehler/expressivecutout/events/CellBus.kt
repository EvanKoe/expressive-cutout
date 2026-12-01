package com.ekoehler.expressivecutout.events

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The live mobile-network state, kept up to date by [SystemEventMonitor] and read by the overlay
 * so a Network tile can show the current signal. Like [WifiBus] it holds the *current* value, not
 * a one-off signal.
 */
object CellBus {

    private val _status = MutableStateFlow<CellStatus?>(null)
    val status: StateFlow<CellStatus?> = _status.asStateFlow()

    /** Publishes the latest mobile state, or null when there is no service or the monitor has stopped. */
    fun publish(status: CellStatus?) {
        _status.value = status
    }
}

/**
 * A mobile-network snapshot: [level] is the signal strength from 0 (weakest) to 4 (strongest) and
 * [label] the short network name ("5G", "4G", …), or null when the type is unknown or unreadable.
 */
data class CellStatus(val level: Int, val label: String?)
