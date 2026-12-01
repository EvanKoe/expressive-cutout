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
 * Live turn-by-turn navigation state (optimised for Amap / 高德地图 driving, walking and cycling
 * on Samsung One UI, plus standard Android CATEGORY_NAVIGATION apps).
 *
 * Mirrors [RunningTimerBus] and [OnCallBus]: [CutoutSignal.Navigation] announces when navigation
 * starts, while [ActiveNavigationBus] streams in-place distance/turn refreshes without re-popping
 * the pill or replaying arrival animations.
 */
object ActiveNavigationBus {

    private val _state = MutableStateFlow<ActiveNavigation?>(null)
    val state: StateFlow<ActiveNavigation?> = _state.asStateFlow()

    fun update(state: ActiveNavigation?) {
        _state.value = state
    }
}

/** Snapshot of an active turn-by-turn navigation session. */
data class ActiveNavigation(
    val packageName: String,
    val notificationKey: String,
    /** Primary instruction line (e.g. "前方200米左转" / "进入中山北路"). */
    val title: String,
    /** Secondary route info (e.g. "剩余6.2公里 · 15分钟 · 预计14:20到达"). */
    val subtitle: String?,
    /** Concise trailing cue for the compact pill (e.g. "200米", "1.2公里", "剩15分"). */
    val compactCue: String,
    /** Optional turn-arrow bitmap extracted from the notification's largeIcon or RemoteViews. */
    val turnIcon: ImageBitmap? = null,
    val mode: NavigationMode = NavigationMode.DRIVING,
    val contentIntent: PendingIntent? = null,
    val actions: List<CutoutSignal.Notification.Action> = emptyList(),
    val updatedElapsedMs: Long = 0L,
)
