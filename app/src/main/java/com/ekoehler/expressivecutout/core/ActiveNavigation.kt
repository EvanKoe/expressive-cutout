package com.ekoehler.expressivecutout.core

import android.app.PendingIntent
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Navigation travel mode inferred from the navigation app's live notification. */
enum class NavigationMode {
    DRIVING,
    WALKING,
    CYCLING,
    GENERIC,
}

/**
 * Live turn-by-turn navigation state for Amap driving, walking, and cycling on Samsung One UI
 * as well as standard Android `CATEGORY_NAVIGATION` apps.
 *
 * Mirrors [RunningTimerBus] and [OnCallBus]: [CutoutSignal.Navigation] announces when navigation
 * starts, while [ActiveNavigationBus] streams in-place distance and turn refreshes without
 * re-popping the pill or replaying arrival animations.
 */
object ActiveNavigationBus {

    private val _state = MutableStateFlow<ActiveNavigation?>(null)

    /** Latest active turn-by-turn navigation snapshot, or null when no route is running. */
    val state: StateFlow<ActiveNavigation?> = _state.asStateFlow()

    /** Publishes the current navigation snapshot or null when navigation ends. */
    fun update(state: ActiveNavigation?) {
        _state.value = state
    }
}

/** Snapshot of an active turn-by-turn navigation session. */
data class ActiveNavigation(
    val packageName: String,
    val notificationKey: String,
    /** Primary maneuver instruction line. */
    val title: String,
    /** Secondary route summary such as remaining distance and ETA. */
    val subtitle: String?,
    /** Concise trailing cue for the compact pill (e.g. distance or next turn). */
    val compactCue: String,
    /** Optional turn-arrow bitmap extracted from the notification's largeIcon or RemoteViews. */
    val turnIcon: ImageBitmap? = null,
    val mode: NavigationMode = NavigationMode.DRIVING,
    val contentIntent: PendingIntent? = null,
    val actions: List<CutoutSignal.Notification.Action> = emptyList(),
    val updatedElapsedMs: Long = 0L,
)
