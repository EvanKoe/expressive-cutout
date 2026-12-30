package com.ekoehler.expressivecutout.overlay

import com.ekoehler.expressivecutout.core.SystemEventType
import com.ekoehler.expressivecutout.core.stateFamily

/**
 * One live activity held in the Samsung Now Bar horizontal carousel stack.
 *
 * [slotKey] uniquely identifies the logical source (e.g. `"tile:music"`, `"tile:timer"`,
 * `"notif:<key>"`) so in-place updates (track changes, timer ticks, re-posted notifications) refresh
 * the existing card rather than creating duplicates.
 */
internal data class SamsungStackEntry(
    val slotKey: String,
    val event: IslandEvent,
    val deadlineMs: Long? = null,
    val systemEventType: SystemEventType? = null,
)

/**
 * Immutable ordered stack driving the Samsung Now Bar carousel and its dynamic concentric side arcs.
 *
 * Strictly mirrors Samsung's original Galaxy S27 / One UI Now Bar behaviour:
 * - 0 or 1 active activities: neither side arc is shown.
 * - Multiple activities, active at leftmost (`activeIndex == 0`): right arc only.
 * - Multiple activities, active in the middle (`0 < activeIndex < lastIndex`): both left and right arcs.
 * - Multiple activities, active at rightmost (`activeIndex == lastIndex`): left arc only.
 */
internal data class SamsungStackState(
    val entries: List<SamsungStackEntry> = emptyList(),
    val activeIndex: Int = -1,
) {
    /** Entry currently focused in the carousel, or null when the stack is empty. */
    val activeEntry: SamsungStackEntry?
        get() = entries.getOrNull(activeIndex)

    /** True iff at least one sibling activity sits to the left of [activeEntry]. */
    val hasLeftArc: Boolean
        get() = entries.size > 1 && activeIndex > 0

    /** True iff at least one sibling activity sits to the right of [activeEntry]. */
    val hasRightArc: Boolean
        get() = entries.size > 1 && activeIndex in 0 until entries.lastIndex

    /**
     * Inserts [entry] at the trailing end if its [SamsungStackEntry.slotKey] is new, or updates
     * the existing entry in place while preserving its position in the stack.
     */
    fun upsert(
        entry: SamsungStackEntry,
        focusNew: Boolean = true,
        focusUpdated: Boolean = false,
    ): SamsungStackState {
        val existingIdx = entries.indexOfFirst { it.slotKey == entry.slotKey }
        return if (existingIdx >= 0) {
            val updated = entries.toMutableList().apply { set(existingIdx, entry) }
            val nextIndex = if (focusUpdated) existingIdx else activeIndex.coerceIn(0, updated.lastIndex)
            SamsungStackState(entries = updated, activeIndex = nextIndex)
        } else {
            val updated = entries + entry
            val nextIndex = if (focusNew || activeIndex !in entries.indices) {
                updated.lastIndex
            } else {
                activeIndex.coerceIn(0, updated.lastIndex)
            }
            SamsungStackState(entries = updated, activeIndex = nextIndex)
        }
    }

    /** Removes the entry with [slotKey] (if present), keeping [activeIndex] pointing at a valid sibling. */
    fun removeBySlot(slotKey: String): SamsungStackState {
        val idx = entries.indexOfFirst { it.slotKey == slotKey }
        if (idx < 0) {
            return this
        }
        val updated = entries.toMutableList().apply { removeAt(idx) }
        if (updated.isEmpty()) {
            return SamsungStackState()
        }
        val nextIndex = when {
            idx < activeIndex -> (activeIndex - 1).coerceIn(0, updated.lastIndex)
            else -> activeIndex.coerceAtMost(updated.lastIndex)
        }
        return SamsungStackState(entries = updated, activeIndex = nextIndex)
    }

    /**
     * Steps [activeIndex] by [delta] (`-1` to pull the left sibling in on a right swipe, `+1` to
     * pull the right sibling in on a left swipe), clamped to valid indices.
     */
    fun moveBy(delta: Int): SamsungStackState {
        if (entries.size <= 1 || delta == 0) {
            return this
        }
        val target = (activeIndex + delta).coerceIn(0, entries.lastIndex)
        return if (target == activeIndex) this else copy(activeIndex = target)
    }

    /** Updates the currently active entry in place, leaving order and focus unchanged. */
    fun replaceActive(transform: (SamsungStackEntry) -> SamsungStackEntry): SamsungStackState {
        if (activeIndex !in entries.indices) {
            return this
        }
        val updated = entries.toMutableList().apply { set(activeIndex, transform(this[activeIndex])) }
        return copy(entries = updated)
    }
}

/** Stable carousel slot key for an [IslandEvent] in [SamsungStackState]. */
internal fun samsungSlotKey(
    event: IslandEvent,
    systemEventType: SystemEventType? = null,
    isPersistent: Boolean = false,
): String = when {
    event.call != null -> SLOT_CALL
    event.navigation != null -> SLOT_NAVIGATION
    event.timer != null -> SLOT_TIMER
    event.media != null -> SLOT_MUSIC
    event.notificationKey != null -> "notif:${event.notificationKey}"
    isPersistent -> SLOT_PERSISTENT
    systemEventType != null -> "sys:${systemEventType.stateFamily}"
    else -> "event:${event.id}"
}

/** Canonical carousel slot keys for persistent live tiles and system status entries. */
internal const val SLOT_CALL = "tile:call"
internal const val SLOT_NAVIGATION = "tile:navigation"
internal const val SLOT_TIMER = "tile:timer"
internal const val SLOT_MUSIC = "tile:music"
internal const val SLOT_PERSISTENT = "sys:persistent"
internal const val SLOT_LOCK = "sys:lock"
