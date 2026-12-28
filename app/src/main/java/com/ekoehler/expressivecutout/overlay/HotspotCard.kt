package com.ekoehler.expressivecutout.overlay

import com.ekoehler.expressivecutout.data.CutoutColor
import com.ekoehler.expressivecutout.swe.widgets.UnreadWidget

/**
 * Presentation options of the hotspot event card: the style of the connected-device count
 * ([badge], null while the count option is off), the user's Turn-off button colour
 * ([turnOffColor], null for the default tint), and the connected-device rows' fill
 * ([deviceContainerColor], null for the default surface) and text ([deviceTextColor], null for
 * ink readable on the fill).
 */
data class HotspotCard(
    val badge: UnreadWidget?,
    val turnOffColor: CutoutColor?,
    val deviceContainerColor: CutoutColor?,
    val deviceTextColor: CutoutColor?,
)
