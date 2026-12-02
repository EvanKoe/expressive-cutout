package com.ekoehler.expressivecutout.data

/**
 * Visual appearance preset for the collapsed cutout pill.
 *
 * - [STANDARD]: The app's customisable pill/notch appearance with circular badges and optional satellite bubble.
 * - [SAMSUNG_NOW_BAR]: 1:1 Samsung Galaxy S27 / One UI Now Bar look — pure black floating stadium pill
 *   with a translucent hairline rim, One UI Squircle icon badges (3rd-party app icons clipped edge-to-edge
 *   into the squircle), and concentric stacked-card side arcs that appear dynamically on the left and/or
 *   right according to the active live-activity stack position.
 */
enum class IslandStyle {
    STANDARD,
    SAMSUNG_NOW_BAR;

    companion object {
        /** Parses a persisted [IslandStyle] enum name, returning null if missing or unrecognised. */
        fun deserialize(raw: String?): IslandStyle? =
            raw?.let { name -> entries.firstOrNull { it.name == name } }
    }
}
