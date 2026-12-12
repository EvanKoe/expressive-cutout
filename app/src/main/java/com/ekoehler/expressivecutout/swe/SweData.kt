package com.ekoehler.expressivecutout.swe

import com.ekoehler.expressivecutout.events.BatteryStatus
import com.ekoehler.expressivecutout.events.CellStatus
import com.ekoehler.expressivecutout.events.WifiStatus
import com.ekoehler.expressivecutout.service.UnreadCounts

/**
 * The live values every resting-pill widget reads from. A new data source (weather, ...) is added
 * here once, not to each widget. [battery], [wifi] and [cell] are null while no reading is available.
 */
data class SweData(
    val counts: UnreadCounts,
    val battery: BatteryStatus?,
    val wifi: WifiStatus?,
    val cell: CellStatus?,
        /**
     * Combined upload + download speed in bytes per second, as last reported by
     * [com.ekoehler.expressivecutout.events.SpeedBus]. Zero when no reading has arrived yet,
     * which a widget can tell apart from "connected but idle" by checking [hasInternet].
     */
    val totalBps: Long = 0L,
    /**
     * Whether the device currently has a working connection. Drives
     * [com.ekoehler.expressivecutout.swe.widgets.SpeedWidget.isVisible]: with no connection the
     * speed has nothing to report, so the widget takes no room on the pill.
     */
    val hasInternet: Boolean = false,
)
