package com.ekoehler.expressivecutout.overlay

import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Region
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.telecom.TelecomManager
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.ekoehler.expressivecutout.R
import com.ekoehler.expressivecutout.core.ActiveNavigationBus
import com.ekoehler.expressivecutout.core.CenterShortcutExecutor
import com.ekoehler.expressivecutout.core.CutoutMetrics
import com.ekoehler.expressivecutout.core.CutoutSignal
import com.ekoehler.expressivecutout.core.CutoutKind
import com.ekoehler.expressivecutout.core.CutoutWidthBus
import com.ekoehler.expressivecutout.core.DynamicTile
import com.ekoehler.expressivecutout.core.IslandEventBus
import com.ekoehler.expressivecutout.core.IslandPreviewBus
import com.ekoehler.expressivecutout.core.PermissionDotPreviewBus
import com.ekoehler.expressivecutout.core.ForegroundAppBus
import com.ekoehler.expressivecutout.core.NowPlayingBus
import com.ekoehler.expressivecutout.core.OnCallBus
import com.ekoehler.expressivecutout.core.RunningTimerBus
import com.ekoehler.expressivecutout.core.SystemEventType
import com.ekoehler.expressivecutout.core.stateFamily
import com.ekoehler.expressivecutout.data.AppPreferences
import com.ekoehler.expressivecutout.data.AppearancePreferences
import com.ekoehler.expressivecutout.data.AppearanceSettings
import com.ekoehler.expressivecutout.data.BehaviourMode
import com.ekoehler.expressivecutout.data.BehaviourPreferences
import com.ekoehler.expressivecutout.data.BehaviourSettings
import com.ekoehler.expressivecutout.data.CenterShortcut
import com.ekoehler.expressivecutout.data.EmptyClickAction
import com.ekoehler.expressivecutout.data.GlobalAction
import com.ekoehler.expressivecutout.data.HorizontalCutoutMode
import com.ekoehler.expressivecutout.data.SatellitePosition
import com.ekoehler.expressivecutout.data.StatusDotSide
import com.ekoehler.expressivecutout.data.CutoutColor
import com.ekoehler.expressivecutout.data.DynamicRole
import com.ekoehler.expressivecutout.data.EmptyPillInfoPreferences
import com.ekoehler.expressivecutout.data.EmptyPillInfoSettings
import com.ekoehler.expressivecutout.data.asEmptyInfoCutout
import com.ekoehler.expressivecutout.data.emptyInfoSideRoomDp
import com.ekoehler.expressivecutout.data.asHiddenEmptyCutout
import com.ekoehler.expressivecutout.events.BatteryBus
import com.ekoehler.expressivecutout.events.CellBus
import com.ekoehler.expressivecutout.events.NavigationNotificationParser
import com.ekoehler.expressivecutout.events.WifiBus
import com.ekoehler.expressivecutout.data.DynamicTilePreferences
import com.ekoehler.expressivecutout.data.EventPreferences
import com.ekoehler.expressivecutout.data.IconPreferences
import com.ekoehler.expressivecutout.data.IconSource
import com.ekoehler.expressivecutout.data.IslandDimensions
import com.ekoehler.expressivecutout.data.IslandLayout
import com.ekoehler.expressivecutout.data.IslandStyle
import com.ekoehler.expressivecutout.data.bottomEarDp
import com.ekoehler.expressivecutout.data.notchOverhangDp
import com.ekoehler.expressivecutout.data.LayoutPreferences
import com.ekoehler.expressivecutout.data.asCallCutout
import com.ekoehler.expressivecutout.data.asSplitCallCutout
import com.ekoehler.expressivecutout.data.asTinyCutout
import com.ekoehler.expressivecutout.data.MusicTilePreferences
import com.ekoehler.expressivecutout.data.MusicTileSettings
import com.ekoehler.expressivecutout.data.PermissionDotColors
import com.ekoehler.expressivecutout.data.PermissionDotPosition
import com.ekoehler.expressivecutout.data.PermissionDotPreferences
import com.ekoehler.expressivecutout.data.PhoneTilePreferences
import com.ekoehler.expressivecutout.data.PhoneTileSettings
import com.ekoehler.expressivecutout.data.TimerTilePreferences
import com.ekoehler.expressivecutout.data.TimerTileSettings
import com.ekoehler.expressivecutout.service.CutoutNotificationListenerService
import com.ekoehler.expressivecutout.swe.SweData
import com.ekoehler.expressivecutout.system.HotspotClients
import com.ekoehler.expressivecutout.system.LocalizedOverlayContent
import com.ekoehler.expressivecutout.system.LocalizedStrings
import com.ekoehler.expressivecutout.system.ShizukuState
import com.ekoehler.expressivecutout.system.ShizukuStatus
import android.widget.Toast
import kotlinx.coroutines.withContext
import com.ekoehler.expressivecutout.system.PermissionUsageMonitor
import com.ekoehler.expressivecutout.ui.theme.ExpressiveCutoutTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.lang.reflect.Proxy
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Owns the single overlay window and drives it from the [IslandEventBus]. Created and
 * destroyed by the accessibility service, whose context is required to add a
 * TYPE_ACCESSIBILITY_OVERLAY window without the SYSTEM_ALERT_WINDOW permission.
 *
 * The window is a fixed, full-width band (its height only changes when the layout config
 * changes). The island's size, position and corners are animated inside it by Compose, so
 * expand/collapse never resizes the window per frame — that was the source of the jank. The
 * window is made non-touchable while nothing is showing so it doesn't block the screen.
 *
 * So the fixed window doesn't swallow touches around the island (e.g. the notification-shade
 * pull), a touchable region tracking just the pill's rectangle is installed on the window (see
 * [installTouchableRegion]); everything outside it falls through to the app behind. Crucially this
 * only marks which pixels are touchable — it never resizes the window — so the animation stays
 * smooth. It relies on a semi-private API and degrades gracefully (window stays fully touchable)
 * where that isn't available.
 */
class IslandOverlayController(private val context: Context) {

    private val strings = LocalizedStrings(context)

    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private val windowManager = requireNotNull(context.getSystemService<WindowManager>())
    private val keyguardManager = context.getSystemService<KeyguardManager>()
    private val lifecycleOwner = OverlayLifecycleOwner()
    private val resolver = IconResolver(context)
    private val iconPreferences = IconPreferences(context)
    private val layoutPreferences = LayoutPreferences(context)
    private val behaviourPreferences = BehaviourPreferences(context)
    private val appearancePreferences = AppearancePreferences(context)
    private val eventPreferences = EventPreferences(context)
    private val dynamicTilePreferences = DynamicTilePreferences(context)
    private val musicTilePreferences = MusicTilePreferences(context)
    private val phoneTilePreferences = PhoneTilePreferences(context)
    private val timerTilePreferences = TimerTilePreferences(context)
    private val emptyPillInfoPreferences = EmptyPillInfoPreferences(context)
    private val appPreferences = AppPreferences(context)
    private val permissionDotPreferences = PermissionDotPreferences(context)
    private val density = context.resources.displayMetrics.density

    /**
     * Full display width, used by the island to size itself as a percentage of the screen. Read
     * from the *current* window metrics so it follows the device between portrait and landscape —
     * recomputed on rotation by [onOrientationChanged]. (maximumWindowMetrics would stay pinned to
     * the natural orientation, leaving the landscape pill and its touchable-region carve-out
     * mis-sized.) The px value is read live by the touchable region; the dp value is a flow so the
     * pill re-sizes on rotation without recreating the ComposeView.
     */
    private var displayWidthPx: Int = computeDisplayWidthPx()
    private val displayWidthDp = MutableStateFlow((displayWidthPx / density).toInt())

    /**
     * The screen width in dp *without* the truncation of [displayWidthDp]. A full-width island sized
     * from the truncated value falls up to a pixel short of the screen edge.
     */
    private val displayWidthExactDp = MutableStateFlow(displayWidthPx / density)

    /**
     * The camera cutout's right edge in dp, measured from the screen's horizontal centre, or null
     * on a device that reports no cutout. The music tile's tiny "Mini player" pill hangs off it;
     * everything else is centred and ignores this. Re-measured on rotation, since the hole moves to
     * a side edge in landscape.
     */
    private val cameraRightEdgeDp = MutableStateFlow(measureCameraRightEdgeDp())

    /**
     * The camera cutout's left edge in dp, measured from the screen's horizontal centre (negative to
     * its left), or null on a device that reports no cutout. The status dot is parked beside it.
     * Re-measured on rotation like [cameraRightEdgeDp].
     */
    private val cameraLeftEdgeDp = MutableStateFlow(measureCameraLeftEdgeDp())

    /**
     * The orientation the live window geometry was built for, so [onOrientationChanged] only reacts
     * to an actual portrait <-> landscape flip. Also the single source of truth for the current
     * orientation, ready for orientation-specific layout settings later.
     */
    private var currentOrientation: Int = context.resources.configuration.orientation
    private val orientationState = MutableStateFlow(currentOrientation)

    /**
     * The live display rotation (Surface.ROTATION_*). Tracked separately from [currentOrientation]
     * because a 90° <-> 270° flip keeps the orientation LANDSCAPE yet moves the camera to the
     * opposite edge, so stick-to-camera must react to it too. The flow drives the pill's rotated
     * rendering so it re-orients on that flip without recreating the ComposeView.
     */
    private var currentRotation: Int = currentDisplayRotation()
    private val rotationState = MutableStateFlow(currentRotation)

    /**
     * Set while a rotation cross-fade is applying the new geometry with the island hidden, so the
     * pill snaps to its new shape/placement instead of sliding there — the movement stays invisible
     * and only the fade is seen.
     */
    private val rotationSnapState = MutableStateFlow(false)

    private val displayHeightPx: Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.maximumWindowMetrics.bounds.height()
        } else {
            @Suppress("DEPRECATION")
            context.resources.displayMetrics.heightPixels
        }
    private val displayHeightDp: Int = (displayHeightPx / density).toInt()

    private val currentEvent = MutableStateFlow<IslandEvent?>(null)

    /**
     * The event parked in the satellite bubble beside the pill, or null when the island is whole.
     * Holds whatever [currentEvent] displaced, so a pinned live tile stays visible instead of
     * vanishing until [livePillToReturnTo] brings it back. Capacity is exactly one.
     */
    private val satelliteEvent = MutableStateFlow<IslandEvent?>(null)
    private var satelliteDismissJob: Job? = null
    private var satelliteSystemEventType: SystemEventType? = null

    /**
     * Ordered multi-activity carousel stack used when [IslandStyle.SAMSUNG_NOW_BAR] is active.
     * Drives the concentric left/right side arcs and horizontal swipe switching between live activities.
     */
    private val samsungStack = MutableStateFlow(SamsungStackState())
    private val samsungExpiryJobs = mutableMapOf<String, Job>()
    private val isSamsungStyle: Boolean
        get() = appearanceState.value.islandStyle == IslandStyle.SAMSUNG_NOW_BAR

    /**
     * Apple Dynamic Island engine state, strictly mutually exclusive with legacy behaviour: active
     * iff [BehaviourSettings.behaviourMode] == [BehaviourMode.APPLE_DYNAMIC_ISLAND].
     */
    private val isAppleMode: Boolean
        get() = behaviourState.value.behaviourMode == BehaviourMode.APPLE_DYNAMIC_ISLAND
    private var appleState = AppleIslandState()
    private var appleTickJob: Job? = null
    private var appleRevisionCounter: Long = 0L
    private var appleSessionCounter: Long = 0L
    private val appleActiveIds = mutableMapOf<String, String>()
    private var appleCarouselOffset: Int = 0

    /**
     * Keys of live activities explicitly dismissed by the user in Apple mode so periodic bus ticks
     * do not resurrect a dismissed tile until its underlying track, timer, call, or route changes.
     */
    private var appleDismissedMusicKey: String? = null
    private var appleDismissedCallKey: String? = null
    private var appleDismissedTimerKey: String? = null
    private var appleDismissedNavigationKey: String? = null
    private val appleDismissedProgressKeys = mutableSetOf<String>()

    /** Live navigation state (Amap driving/walking/cycling & standard CATEGORY_NAVIGATION). */
    private var navigationActive = false
    private var lastNavigationEvent: IslandEvent? = null
    private var navigationAppHidden = false

    /**
     * When the pill's / bubble's auto-dismiss is due, or null while that slot is pinned (a live
     * tile). Carried across a demotion so a notification pushed into the bubble expires on its
     * original schedule rather than getting a fresh lease.
     */
    private var currentDeadlineMs: Long? = null
    private var satelliteDeadlineMs: Long? = null

    /**
     * Set while the pill is showing an event tapped out of the bubble. The two slots are swapped
     * for the duration so the expanded cutout acts on a real [currentEvent], and swapped back when
     * it collapses — the bubble is hidden while expanded, so the user never sees them move.
     */
    private var restoreSlotsOnCollapse = false
    private val layoutState = MutableStateFlow(IslandLayout.DEFAULT)
    private val forcedExpanded = MutableStateFlow<Boolean?>(null)
    private val behaviourState = MutableStateFlow(BehaviourSettings())
    private val appearanceState = MutableStateFlow(AppearanceSettings())

    /**
     * Whether the permission dots are switched on, and which end of the pill they sit on. *What* to
     * draw comes from [PermissionUsageMonitor] instead; the enabled flag is mirrored separately so
     * the island can keep the (empty) dot row mounted and let each dot animate itself.
     */
    private val permissionDotEnabledState = MutableStateFlow(false)
    private val permissionDotPositionState = MutableStateFlow(PermissionDotPosition.RIGHT)
    private val permissionDotColorsState = MutableStateFlow(PermissionDotColors())
    private val permissionDotVerticalState = MutableStateFlow(false)
    private var customIcons: Map<SystemEventType, IconSource> = emptyMap()
    private var eventEnabled: Map<SystemEventType, Boolean> = emptyMap()
    private var eventDurations: Map<SystemEventType, Int> = emptyMap()
    private var eventPersistent: Map<SystemEventType, Boolean> = emptyMap()
    private var eventAnimatedIcons: Map<SystemEventType, Boolean> = emptyMap()
    private var eventAnimatedIconLoops: Map<SystemEventType, Boolean> = emptyMap()
    private var eventColors: Map<SystemEventType, CutoutColor> = emptyMap()

    /** Hotspot card options (count style, Turn-off colour) handed to every resolved event. */
    private var hotspotCard: HotspotCard? = null
    /**
     * The system event currently on the pill, so its auto-dismiss uses that event's own duration
     * override (null while a notification or live tile is showing → the global normal duration).
     */
    private var currentSystemEventType: SystemEventType? = null

    /**
     * The notification key the pill last mirrored, so the listener can be told the moment that pill
     * goes away and a notification it was holding back is due in the panel. See
     * [observeMirroredKey].
     */
    private var mirroredKey: String? = null
    private var eventDynamicColor: Boolean = false
    private var eventDynamicColorRole: DynamicRole = DynamicRole.PRIMARY
    private var eventDynamicColorOpacity: Float = 1f
    private var tileEnabled: Map<DynamicTile, Boolean> = emptyMap()
    /** Packages the user muted on the Apps screen: nothing they post reaches the cutout. */
    private var disabledApps: Set<String> = emptySet()
    /** Packages allowed on the cutout but never allowed to expand it on their own. */
    private var normalOnlyApps: Set<String> = emptySet()
    private var musicSettings: MusicTileSettings = MusicTileSettings()
    private var phoneSettings: PhoneTileSettings = PhoneTileSettings()
    private var timerSettings: TimerTileSettings = TimerTileSettings()

    /** The resting pill's clock / unread / battery settings; read by the composition and the touch region alike. */
    private val emptyInfoState = MutableStateFlow(EmptyPillInfoSettings())
    private var previewPinned = false
    private var previewExpanded = false
    private var expanded = false
    /**
     * True while a media session is actively playing; keeps the music cutout pinned up (no
     * auto-dismiss) for as long as playback lasts.
     */
    private var musicPlaying = false
    /**
     * The last resolved music event, so the pill can return after a notification/system event that
     * briefly took over the cutout while playback carried on.
     */
    private var lastMusicEvent: IslandEvent? = null
    /**
     * The package of the app currently in the foreground, from the accessibility service. Drives
     * the "Visible in player app" option: when off, the music cutout hides while this matches the
     * player.
     */
    private var foregroundPackage: String? = null
    /**
     * True while the music cutout is being held hidden because the playing app is in the foreground
     * and "Visible in player app" is off, so it can be brought back when the user leaves that app.
     */
    private var playerAppHidden = false
    /**
     * True while the phone cutout is being held hidden because the phone app is full screen in the
     * foreground, so it can be brought back when the user leaves the phone app.
     */
    private var phoneAppHidden = false
    /**
     * True while a phone call is present; keeps the call cutout pinned up (no auto-dismiss) for the
     * whole call, and — like [lastMusicEvent] — lets the pill return after an interruption.
     */
    private var callActive = false
    private var lastCallEvent: IslandEvent? = null
    /**
     * True while a countdown timer is running; keeps the timer cutout pinned up (no auto-dismiss)
     * for the whole countdown, and — like [lastCallEvent] — lets the pill return after an
     * interruption.
     */
    private var timerActive = false
    private var lastTimerEvent: IslandEvent? = null
    // True while the device is locked (screen off or keyguard active); keeps the locked cutout pinned
    // up (no auto-dismiss) until the screen is unlocked.
    private var isDeviceLocked = false
    private var lastLockEvent: IslandEvent? = null

    /**
     * The one system event kept up for as long as its state lasts (its "Persistent event" switch is
     * on), and its type. Like [lastLockEvent] it is what the pill returns to after an interruption;
     * both are cleared when a same-family signal ends it or the user dismisses it.
     */
    private var persistentEvent: IslandEvent? = null
    private var persistentType: SystemEventType? = null

    /** A neutral sample shown while the settings screen pins the island open. */
    private val previewEvent by lazy {
        IslandEvent(
            id = -1L,
            icon = IslandIcon.Vector(Icons.Rounded.Tune),
            label = strings.get(R.string.preview_label),
            detail = strings.get(R.string.preview_detail),
            appName = strings.get(R.string.app_name),
            postTimeMs = System.currentTimeMillis(),
            accent = Color(0xFF60A5FA),
            appColor = Color(0xFF60A5FA),
        )
    }

    private var composeView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var dismissJob: Job? = null
    private var windowResizeJob: Job? = null
    private var cutoutWidthJob: Job? = null
    private val collapseTrigger = MutableStateFlow(0L)

    /**
     * The installed OnComputeInternalInsetsListener (a reflection Proxy), kept so it can be
     * removed.
     */
    private var insetsListener: Any? = null

    /**
     * True while the window has been torn down because "hide on lockscreen" or "hide in landscape"
     * is active. Guards signal handling and drives whether the window currently exists.
     */
    private var overlayHidden = false
    private var savedEventBeforeHide: IslandEvent? = null

    /**
     * Re-evaluate lock visibility whenever the screen or lock state changes. All are protected
     * system broadcasts.
     */
    private val lockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = applyLockVisibility()
    }

    /**
     * Brings the island up: the fake lifecycle, the overlay window, the lock receiver, and one
     * collector per preference group. Mirrored by [stop].
     */
    fun start() {
        lifecycleOwner.onCreate()
        addOverlay()
        registerLockReceiver()
        observeIconPreferences()
        observeLayout()
        observeBehaviour()
        observeAppearance()
        observeEventPreferences()
        observeEventDurations()
        observeEventPersistent()
        observeEventAnimatedIcons()
        observeEventColors()
        observeHotspotCard()
        HotspotClients.start(scope)
        observeEventDynamicColor()
        observeEventDynamicColorRole()
        observeEventDynamicColorOpacity()
        observeTilePreferences()
        observeAppPreferences()
        observePermissionDotSettings()
        observeMusicSettings()
        observePhoneSettings()
        observeTimerSettings()
        observeEmptyPillInfo()
        observeNowPlaying()
        observeForegroundApp()
        observeOnCall()
        observeRunningTimer()
        observeActiveNavigation()
        observePreviewPin()
        observeSignals()
        observeVisibility()
        observeMirroredKey()
    }

    /**
     * Takes the island down and undoes everything [start] set up, releasing anything the rest of
     * the system would otherwise keep holding on the island's behalf.
     */
    fun stop() {
        satelliteDismissJob?.cancel()
        appleTickJob?.cancel()
        clearSamsungStack()
        // The island is going away with a pill still up, so nothing is left to mirror the
        // notification it was standing in for — hand it back to the panel before the collector that
        // would normally notice dies with the scope.
        mirroredKey?.let { CutoutNotificationListenerService.release(it) }
        dismissJob?.cancel()
        windowResizeJob?.cancel()
        // Nothing is left to widen the cutout, so hand the status bar back rather than leaving it
        // blank for as long as the service stays off.
        cutoutWidthJob?.cancel()
        CutoutWidthBus.update(kind = null, grownForDots = false, grownForStatusDot = false)
        runCatching { context.unregisterReceiver(lockReceiver) }
        removeOverlay()
        lifecycleOwner.onDestroy()
        HotspotClients.stop()
        scope.cancel()
    }

    /**
     * Watches for the screen locking and unlocking, which the "hide on lockscreen" setting acts on.
     */
    private fun registerLockReceiver() {
        ContextCompat.registerReceiver(
            context,
            lockReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            },
            ContextCompat.RECEIVER_EXPORTED,
        )
    }

    /**
     * Enforce "hide on lockscreen" and "hide in landscape" by fully adding or removing the overlay window.
     * Tearing the window down — rather than just hiding it — means nothing is composed or drawn while
     * locked or in landscape, and gesture areas stay completely unblocked.
     */
    private fun applyLockVisibility() {
        val isKeyguardLocked = keyguardManager?.isKeyguardLocked == true
        val isDeviceLockedActual = keyguardManager?.isDeviceLocked == true
        isDeviceLocked = isDeviceLockedActual
        val shouldHideLock = behaviourState.value.hideOnLockscreen && isKeyguardLocked
        val isLandscapeHidden = behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.HIDDEN ||
            behaviourState.value.hideInLandscape
        val shouldHideLandscape = isLandscapeHidden &&
            currentOrientation == Configuration.ORIENTATION_LANDSCAPE
        val shouldHide = shouldHideLock || shouldHideLandscape

        when {
            shouldHide && !overlayHidden -> {
                overlayHidden = true
                dismissJob?.cancel()
                appleTickJob?.cancel()
                windowResizeJob?.cancel()
                if (isAppleMode) {
                    appleState = appleState.copy(hidden = true, expandedId = null)
                }
                if (currentEvent.value != null) {
                    savedEventBeforeHide = currentEvent.value
                }
                currentEvent.value = null
                removeOverlay()
            }

            !shouldHide && overlayHidden -> {
                overlayHidden = false
                addOverlay()
                syncWindowSize()
                restoreActiveState()
            }

            !shouldHide && !overlayHidden && isDeviceLockedActual && currentEvent.value == null -> {
                showLockedEvent()
            }

            !shouldHide && !overlayHidden && !isDeviceLockedActual && currentEvent.value?.id == lastLockEvent?.id && lastLockEvent != null -> {
                lastLockEvent = null
                IslandEventBus.emit(CutoutSignal.System(SystemEventType.DEVICE_UNLOCKED))
            }
        }
    }

    private fun showLockedEvent() {
        if (!behaviourState.value.cutoutEnabled || eventEnabled[SystemEventType.DEVICE_LOCKED] == false) {
            return
        }
        val lockedSignal = CutoutSignal.System(SystemEventType.DEVICE_LOCKED)
        val resolved = resolver.resolve(
            signal = lockedSignal,
            customIcons = customIcons,
            musicSettings = musicSettings,
            phoneSettings = phoneSettings,
            timerSettings = timerSettings,
            dynamicEventColor = eventDynamicColor,
            dynamicEventColorRole = eventDynamicColorRole,
            dynamicEventColorOpacity = eventDynamicColorOpacity,
            animatedIconEnabled = eventAnimatedIcons,
            animatedIconLoop = eventAnimatedIconLoops,
            eventColorOverrides = eventColors,
            hotspot = hotspotCard,
            appearance = appearanceState.value,
        ).copy(initiallyExpanded = false, normalOnly = false)
        isDeviceLocked = true
        lastLockEvent = resolved
        currentEvent.value = resolved
        dismissJob?.cancel()
        syncWindowSize()
    }

    /**
     * Puts back whatever should be on screen after the island was hidden, in priority order: a
     * pinned preview, then a call, then music, then a timer, then whatever pill was interrupted.
     * Only the last of those is given a fresh dismiss timer, since the live tiles stay until their
     * state ends.
     */
    private fun restoreActiveState() {
        when {
            previewPinned -> {
                dismissJob?.cancel()
                forcedExpanded.value = previewExpanded
                expanded = previewExpanded
                currentEvent.value = previewEvent
                setTouchable(false)
            }
            callActive && lastCallEvent != null -> {
                dismissJob?.cancel()
                expanded = false
                currentEvent.value = lastCallEvent
            }
            navigationActive && !navigationAppHidden && behaviourState.value.amapNavigationEnabled && lastNavigationEvent != null -> {
                dismissJob?.cancel()
                expanded = false
                currentEvent.value = lastNavigationEvent
            }
            musicPlaying && lastMusicEvent != null && !playerAppHidden -> {
                dismissJob?.cancel()
                currentEvent.value = lastMusicEvent
            }
            timerActive && lastTimerEvent != null -> {
                dismissJob?.cancel()
                currentEvent.value = lastTimerEvent
            }
            isDeviceLocked && lastLockEvent != null -> {
                dismissJob?.cancel()
                expanded = false
                currentEvent.value = lastLockEvent
            }
            persistentEvent != null -> {
                dismissJob?.cancel()
                expanded = false
                currentSystemEventType = persistentType
                currentEvent.value = persistentEvent
            }
            isDeviceLocked -> {
                showLockedEvent()
            }
            savedEventBeforeHide != null -> {
                dismissJob?.cancel()
                expanded = savedEventBeforeHide?.initiallyExpanded ?: false
                currentEvent.value = savedEventBeforeHide
                savedEventBeforeHide = null
                syncWindowSize()
                scheduleDismiss()
            }
        }
        if (isAppleMode && !previewPinned) {
            enterAppleBehaviourMode()
            return
        }
        if (isSamsungStyle && !previewPinned) {
            seedSamsungStack()
            syncWindowSize()
        }
    }

    /** The current window width in px, following the device's live orientation. */
    private fun computeDisplayWidthPx(): Int {
        val (width, height) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            @Suppress("DEPRECATION")
            val metrics = context.resources.displayMetrics
            metrics.widthPixels to metrics.heightPixels
        }
        // In landscape mode, size relative to portrait width so the pill remains reasonably sized
        // and leaves ample space on either side of the top edge for the notification shade pull.
        return if (currentOrientation == Configuration.ORIENTATION_LANDSCAPE) {
            minOf(width, height)
        } else {
            width
        }
    }

    /**
     * React to a device rotation. The pill sizes itself as a percentage of the screen width, so on a
     * portrait <-> landscape flip both the pill and the window that hugs it ([syncWindowSize]) must be
     * recomputed for the new width — otherwise the landscape window is sized for portrait and the band
     * ends up covering the shade-pull area. Recompute the width, let the pill re-size via [displayWidthDp],
     * and re-hug the window; the window is updated in place, never torn down (re-adding it leaves the
     * overlay fully touchable).
     *
     * Gated on an actual portrait <-> landscape flip via [currentOrientation]; other configuration
     * changes (font scale, night mode, …) are ignored. This is the hook for orientation-specific layout
     * settings later — [currentOrientation] is the single place the live orientation is tracked.
     */
    fun onOrientationChanged(orientation: Int) {
        val rotation = currentDisplayRotation()
        if (orientation == currentOrientation && rotation == currentRotation) {
            return
        }
        // The split is portrait-only, so a bubble must not survive the rotation: landscape gives it no
        // reserved width and no touchable region, which would leave it drawn but dead.
        if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
            clearSatellite()
        }
        val view = composeView
        // With nothing on screen there is nothing to cross-fade — apply the new geometry at once.
        if (view == null || overlayHidden) {
            applyRotation(orientation, rotation)
            return
        }
        // Stuck to the camera the island is pinned to one spot per orientation and is meant to simply
        // be there, so the cross-fade below is the whole of what reads as it travelling: the fade-out
        // leaves it sitting at its portrait placement on an already-landscape screen. Swap outright
        // instead, holding the snap over the frame that adopts the new geometry so nothing springs.
        if (behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA) {
            rotationSnapState.value = true
            applyRotation(orientation, rotation)
            view.post { rotationSnapState.value = false }
            return
        }
        // Cross-fade across the rotation: fade the island out at its old placement, snap to the new
        // geometry while it is invisible (so it never slides from the top band to the side edge),
        // then fade it back in.
        view.animate().cancel()
        view.animate()
            .alpha(0f)
            .setDuration(ROTATION_FADE_MS)
            .withEndAction {
                rotationSnapState.value = true
                applyRotation(orientation, rotation)
                val revealed = composeView
                if (revealed == null || overlayHidden) {
                    rotationSnapState.value = false
                    return@withEndAction
                }
                revealed.animate()
                    .alpha(1f)
                    .setDuration(ROTATION_FADE_MS)
                    .withEndAction { rotationSnapState.value = false }
                    .start()
            }
            .start()
    }

    /** Adopt a new orientation/rotation: resize to the live width and re-place the window. */
    private fun applyRotation(orientation: Int, rotation: Int) {
        currentOrientation = orientation
        currentRotation = rotation
        orientationState.value = orientation
        rotationState.value = rotation
        displayWidthPx = computeDisplayWidthPx()
        displayWidthDp.value = (displayWidthPx / density).toInt()
        displayWidthExactDp.value = displayWidthPx / density
        cameraRightEdgeDp.value = measureCameraRightEdgeDp()
        cameraLeftEdgeDp.value = measureCameraLeftEdgeDp()
        applyLockVisibility()
        if (overlayHidden) {
            return
        }
        // Resize straight to the final geometry in one step (not the usual grow-then-shrink), while the
        // island is still invisible mid cross-fade. The delayed shrink would otherwise fire after the
        // fade-in and visibly slide the pill back to its place.
        windowResizeJob?.cancel()
        resizeWindow(
            windowWidthPx(layoutState.value),
            windowHeightPx(layoutState.value, expanded),
        )
    }

    /**
     * Creates the Compose-hosting overlay window and attaches it to the window manager. This is the
     * one place the island touches the framework's view system.
     */
    private fun addOverlay() {
        val view = ComposeView(context).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_OUTSIDE || event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                    onOutsideTouch()
                }
                false
            }
            setContent {
                val collapse by collapseTrigger.collectAsStateWithLifecycle()
                val event by currentEvent.collectAsStateWithLifecycle()
                val satellite by satelliteEvent.collectAsStateWithLifecycle()
                val stack by samsungStack.collectAsStateWithLifecycle()
                val layout by layoutState.collectAsStateWithLifecycle()
                val forced by forcedExpanded.collectAsStateWithLifecycle()
                val behaviour by behaviourState.collectAsStateWithLifecycle()
                val appearance by appearanceState.collectAsStateWithLifecycle()
                val widthDp by displayWidthDp.collectAsStateWithLifecycle()
                val exactWidthDp by displayWidthExactDp.collectAsStateWithLifecycle()
                val cameraRightDp by cameraRightEdgeDp.collectAsStateWithLifecycle()
                val emptyInfo by emptyInfoState.collectAsStateWithLifecycle()
                val unreadCounts by CutoutNotificationListenerService.unreadCounts.collectAsStateWithLifecycle()
                val hotspot by HotspotClients.state.collectAsStateWithLifecycle()
                val shizukuStatus by ShizukuState.status.collectAsStateWithLifecycle()
                val battery by BatteryBus.status.collectAsStateWithLifecycle()
                val wifi by WifiBus.status.collectAsStateWithLifecycle()
                val cell by CellBus.status.collectAsStateWithLifecycle()
                val cameraLeftDp by cameraLeftEdgeDp.collectAsStateWithLifecycle()
                val orientation by orientationState.collectAsStateWithLifecycle()
                val rotation by rotationState.collectAsStateWithLifecycle()
                val snapGeometry by rotationSnapState.collectAsStateWithLifecycle()
                val permissionUsage by PermissionUsageMonitor.usage.collectAsStateWithLifecycle()
                val permissionDotsEnabled by permissionDotEnabledState.collectAsStateWithLifecycle()
                val permissionDotPosition by permissionDotPositionState.collectAsStateWithLifecycle()
                val permissionDotColors by permissionDotColorsState.collectAsStateWithLifecycle()
                val permissionDotVertical by permissionDotVerticalState.collectAsStateWithLifecycle()
                // The dot settings screen shows every enabled dot here, switch on or not.
                val permissionDotPreview by PermissionDotPreviewBus.active.collectAsStateWithLifecycle()
                val isNoExpandLandscape = orientation == Configuration.ORIENTATION_LANDSCAPE &&
                    (behaviour.horizontalCutoutMode == HorizontalCutoutMode.NORMAL_ONLY ||
                     behaviour.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA)
                val effectiveForced = if (isNoExpandLandscape) false else forced
                val isStickToCamera = orientation == Configuration.ORIENTATION_LANDSCAPE &&
                    behaviour.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA
                val rot270 = rotation == Surface.ROTATION_270

                LocalizedOverlayContent {
                    ExpressiveCutoutTheme {
                        DynamicIsland(
                            event = event,
                            collapsed = layout.collapsed,
                            expanded = layout.expanded,
                            displayWidthDp = widthDp,
                            displayWidthExactDp = exactWidthDp,
                            cameraRightEdgeDp = cameraRightDp,
                            cameraLeftEdgeDp = cameraLeftDp,
                            forcedExpanded = effectiveForced,
                            collapseTrigger = collapse,
                            isStickToCamera = isStickToCamera,
                            isRotation270 = rot270,
                            snapGeometry = snapGeometry,
                            offsetYDp = layout.collapsed.offsetYDp,
                            animationStyle = behaviour.animationStyle,
                            animationSpeed = behaviour.animationSpeed,
                            animationBounce = behaviour.animationBounce,
                            animationDurationMs = behaviour.animationDurationMs,
                            autoCollapse = behaviour.expandedAutoCollapse,
                            autoCollapseMs = behaviour.expandedCollapseSeconds * 1_000L,
                            appearance = appearance,
                            showActions = behaviour.showActionButtons,
                            normalTap = behaviour.normalTap,
                            normalSwipeUp = behaviour.normalSwipeUp,
                            expandedTap = behaviour.expandedTap,
                            expandedSwipeUp = behaviour.expandedSwipeUp,
                            expandedSwipeDown = behaviour.expandedSwipeDown,
                            normalSwipeLeft = behaviour.normalSwipeLeft,
                            normalSwipeRight = behaviour.normalSwipeRight,
                            expandedSwipeLeft = behaviour.expandedSwipeLeft,
                            expandedSwipeRight = behaviour.expandedSwipeRight,
                            showsWhenEmpty = behaviour.emptyPillActive,
                            showEmptyCutout = behaviour.showEmptyCutout,
                            hiddenEmptyWidthPercent = behaviour.hiddenEmptyWidthPercent,
                            emptyInfo = emptyInfo,
                            unreadCounts = unreadCounts,
                            hotspot = hotspot,
                            canTurnOffHotspot = shizukuStatus == ShizukuStatus.READY,
                            onTurnOffHotspot = ::onTurnOffHotspot,
                            battery = battery,
                            wifi = wifi,
                            cell = cell,
                            emptyOpensCenter = behaviour.showsWhenEmptyClickAction == EmptyClickAction.OPEN_CENTER,
                            centerShortcuts = behaviour.centerShortcuts,
                            centerShowLabels = behaviour.centerShowLabels,
                            centerFillContainers = behaviour.centerFillContainers,
                            centerThemedIcons = behaviour.centerThemedIcons,
                            actionButtonAnimation = behaviour.actionButtonAnimation,
                            vibrateOnTap = behaviour.vibrateOnTap,
                            hapticsOnPop = behaviour.hapticsOnPop,
                            statusDotEnabled = behaviour.showStatusDot,
                            statusDotSide = behaviour.statusDotSide,
                            permissionDotsEnabled = permissionDotsEnabled || permissionDotPreview,
                            permissionUsage = permissionUsage,
                            permissionDotPosition = permissionDotPosition,
                            permissionDotColors = permissionDotColors,
                            permissionDotsVertical = permissionDotVertical,
                            satellite = satellite,
                            satellitePosition = behaviour.satellitePosition,
                            onSatelliteClick = ::onSatellitePromote,
                            samsungHasLeftArc = !previewPinned && appearance.islandStyle == IslandStyle.SAMSUNG_NOW_BAR && stack.hasLeftArc,
                            samsungHasRightArc = !previewPinned && appearance.islandStyle == IslandStyle.SAMSUNG_NOW_BAR && stack.hasRightArc,
                            onSamsungCycle = ::onSamsungStackStep,
                            appleBehaviourMode = behaviour.behaviourMode == BehaviourMode.APPLE_DYNAMIC_ISLAND,
                            appleLongPressMs = behaviour.appleLongPressMs,
                            onEmptyClick = ::onEmptyClick,
                            onCenterShortcut = ::onCenterShortcut,
                            onExpandedChange = ::onExpandedChanged,
                            onActivate = ::onActivate,
                            onOpenCall = ::onOpenCall,
                            onAction = ::onAction,
                            onReply = ::onReply,
                            onReplyActiveChange = ::onReplyActive,
                            onDismiss = ::onDismiss,
                            onPinToggle = ::onPinToggle,
                        )
                    }
                }
            }
        }
        val params = buildLayoutParams()
        windowManager.addView(view, params)
        composeView = view
        layoutParams = params
        installTouchableRegion(view)
        syncTouchable()
    }

    /**
     * Detaches the overlay window immediately, rather than posting the removal, so a teardown can't
     * leave a view behind on a service that is already going away.
     */
    private fun removeOverlay() {
        composeView?.let { windowManager.removeViewImmediate(it) }
        composeView = null
        insetsListener = null
    }

    /** Mirrors the user's per-event icon overrides into [customIcons]. */
    private fun observeIconPreferences() = scope.launch {
        iconPreferences.customIcons.collect { customIcons = it }
    }

    /**
     * Mirrors the behaviour settings, applying lock visibility as they arrive so a toggle takes
     * effect at once rather than at the next lock.
     */
    private fun observeBehaviour() = scope.launch {
        behaviourPreferences.settings.collect { next ->
            val previousMode = behaviourState.value.behaviourMode
            behaviourState.value = next
            appleState = appleState.copy(
                config = appleState.config.copy(
                    longPressExpandMs = next.appleLongPressMs.toLong(),
                    primaryDebounceMs = next.applePrimaryDebounceMs.toLong(),
                ),
            )
            if (previousMode != next.behaviourMode) {
                if (next.behaviourMode == BehaviourMode.APPLE_DYNAMIC_ISLAND) {
                    enterAppleBehaviourMode()
                } else {
                    exitAppleBehaviourMode()
                }
            }
            applyNavigationAppVisibility()
            // Toggling "hide on lockscreen" (or first load while already locked) must take effect now.
            applyLockVisibility()
        }
    }

    /**
     * Mirrors the appearance settings, re-syncing the window because the action-button height feeds
     * the expanded window's size.
     */
    private fun observeAppearance() = scope.launch {
        appearancePreferences.settings.collect { next ->
            val previousStyle = appearanceState.value.islandStyle
            appearanceState.value = next
            if (previousStyle != next.islandStyle) {
                if (isAppleMode) {
                    if (!previewPinned && !overlayHidden) {
                        applyAppleViewModel(collapse = false)
                    }
                } else if (next.islandStyle == IslandStyle.SAMSUNG_NOW_BAR) {
                    seedSamsungStack()
                    clearSatellite()
                } else {
                    clearSamsungStack()
                }
            }
            // The action-button height feeds the expanded window's extra room; keep them in step.
            syncWindowSize()
        }
    }

    /** Mirrors the per-event enabled switches into [eventEnabled]. */
    private fun observeEventPreferences() = scope.launch {
        eventPreferences.enabled.collect { eventEnabled = it }
    }

    /** Mirrors the per-event duration overrides into [eventDurations]. */
    private fun observeEventDurations() = scope.launch {
        eventPreferences.durations.collect { eventDurations = it }
    }

    /**
     * Mirrors the per-event "Persistent event" switches into [eventPersistent], and lets go of the
     * recorded persistent event at once if its own switch was just turned off.
     */
    private fun observeEventPersistent() = scope.launch {
        eventPreferences.persistent.collect {
            eventPersistent = it
            releasePersistentIfSwitchedOff()
        }
    }

    /**
     * Whether [type] is kept up while its state lasts. [SystemEventType.DEVICE_LOCKED] is excluded:
     * it is always pinned through [isDeviceLocked] instead.
     */
    private fun isPersistentType(type: SystemEventType): Boolean =
        type != SystemEventType.DEVICE_LOCKED && eventPersistent[type] == true

    /**
     * Hands the recorded persistent event back to a normal dismiss timer, wherever it sits, once its
     * switch is off — so the change takes effect while the event is still shown.
     */
    private fun releasePersistentIfSwitchedOff() {
        val type = persistentType ?: return
        val event = persistentEvent ?: return
        if (isPersistentType(type)) {
            return
        }
        persistentEvent = null
        persistentType = null
        if (currentEvent.value?.id == event.id) {
            scheduleDismiss()
        }
        satelliteEvent.value?.takeIf { it.id == event.id }
            ?.let { parkInSatellite(it, systemEventDeadline(type), type) }
    }

    /**
     * Ends the persistent event of [type]'s state family, if one is up. Called before the enabled
     * filter so a switched-off counterpart event still ends it. When the incoming event will take
     * over the very slot it sits in ([incomingTakesOver]) the swap is left to
     * [replaceSystemEventIfNeeded]; otherwise it is taken off the island here.
     */
    private fun endPersistentEvent(type: SystemEventType, incomingTakesOver: Boolean) {
        val ended = persistentEvent ?: return
        if (persistentType?.stateFamily != type.stateFamily) {
            return
        }
        persistentEvent = null
        persistentType = null
        if (savedEventBeforeHide?.id == ended.id) {
            savedEventBeforeHide = null
        }
        if (isSamsungStyle) {
            removeSamsungSlot(SLOT_PERSISTENT)
            return
        }
        val inPill = currentEvent.value?.id == ended.id
        val inBubble = !inPill && satelliteEvent.value?.id == ended.id
        val slotType = if (inPill) currentSystemEventType else satelliteSystemEventType
        if (incomingTakesOver && slotType?.stateFamily == type.stateFamily) {
            return
        }
        if (inPill) dismissIsland() else if (inBubble) clearSatellite()
    }

    /**
     * Mirrors the animated-icon switches and their loop flags, which are stored apart but always
     * read together.
     */
    private fun observeEventAnimatedIcons() {
        scope.launch { eventPreferences.animatedIcons.collect { eventAnimatedIcons = it } }
        scope.launch { eventPreferences.animatedIconLoops.collect { eventAnimatedIconLoops = it } }
    }

    /** Stops the hotspot through Shizuku, off the main thread because it is a blocking binder call. */
    private fun onTurnOffHotspot() {
        scope.launch(Dispatchers.IO) {
            if (!HotspotClients.stopHotspot()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, strings.get(R.string.hotspot_turn_off_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /** Mirrors the hotspot count, Turn-off and connected-device colour options into [hotspotCard] and tells [HotspotClients] whether to poll. */
    private fun observeHotspotCard() = scope.launch {
        combine(
            eventPreferences.hotspotCountEnabled,
            eventPreferences.hotspotCountStyle,
            eventPreferences.hotspotTurnOffColor,
            eventPreferences.hotspotDeviceContainerColor,
            eventPreferences.hotspotDeviceTextColor,
        ) { enabled, style, color, deviceContainer, deviceText ->
            HotspotClients.setEnabled(enabled)
            HotspotCard(style.takeIf { enabled }, color, deviceContainer, deviceText)
        }.collect { hotspotCard = it }
    }

    /** Mirrors the per-event colour overrides into [eventColors]. */
    private fun observeEventColors() = scope.launch {
        eventPreferences.colors.collect { eventColors = it }
    }

    /** Mirrors whether events take their colour from Material You into [eventDynamicColor]. */
    private fun observeEventDynamicColor() = scope.launch {
        eventPreferences.dynamicColor.collect { eventDynamicColor = it }
    }

    /** Mirrors which Material You role events use into [eventDynamicColorRole]. */
    private fun observeEventDynamicColorRole() = scope.launch {
        eventPreferences.dynamicColorRole.collect { eventDynamicColorRole = it }
    }

    /** Mirrors the Material You colour opacity into [eventDynamicColorOpacity]. */
    private fun observeEventDynamicColorOpacity() = scope.launch {
        eventPreferences.dynamicColorOpacity.collect { eventDynamicColorOpacity = it }
    }

    /** Mirrors which dynamic tiles are enabled into [tileEnabled]. */
    private fun observeTilePreferences() = scope.launch {
        dynamicTilePreferences.enabled.collect { tileEnabled = it }
    }

    /**
     * Mirrors both per-app sets: the apps the island is off for, and the ones limited to the
     * collapsed cutout.
     */
    private fun observeAppPreferences() {
        scope.launch { appPreferences.disabledPackages.collect { disabledApps = it } }
        scope.launch { appPreferences.normalOnlyPackages.collect { normalOnlyApps = it } }
    }

    /** Mirrors the permission-dot switch, its placement and each dot's colour into their states. */
    private fun observePermissionDotSettings() {
        scope.launch { permissionDotPreferences.enabled.collect { permissionDotEnabledState.value = it } }
        scope.launch { permissionDotPreferences.position.collect { permissionDotPositionState.value = it } }
        scope.launch { permissionDotPreferences.colors.collect { permissionDotColorsState.value = it } }
        scope.launch { permissionDotPreferences.vertical.collect { permissionDotVerticalState.value = it } }
        // A dot lighting up or going out changes how wide the pill is drawn, so the window has to
        // follow — the geometry flows above do the same by way of their own observers.
        scope.launch {
            PermissionUsageMonitor.usage
                .map { it.count }
                .distinctUntilChanged()
                .collect { syncWindowSize() }
        }
    }

    /**
     * Mirrors the music tile settings, re-applying player-app visibility so that toggle takes
     * effect mid-playback.
     */
    private fun observeMusicSettings() = scope.launch {
        musicTilePreferences.settings.collect {
            musicSettings = it
            refreshMusicEvent()
            // Toggling "Visible in player app" should take effect immediately, even mid-playback.
            applyPlayerAppVisibility()
        }
    }

    /**
     * Re-resolves the live music event so display settings changed in the settings screen are
     * visible without waiting for the next track or restarting the overlay service.
     */
    private fun refreshMusicEvent() {
        val nowPlaying = NowPlayingBus.state.value ?: return
        val previous = lastMusicEvent ?: return
        val signal = CutoutSignal.Music(
            packageName = nowPlaying.packageName,
            title = nowPlaying.title,
            artist = nowPlaying.artist,
            contentIntent = previous.contentIntent,
        )
        val refreshed = resolver.resolve(
            signal = signal,
            customIcons = customIcons,
            musicSettings = musicSettings,
            phoneSettings = phoneSettings,
            timerSettings = timerSettings,
            dynamicEventColor = eventDynamicColor,
            dynamicEventColorRole = eventDynamicColorRole,
            dynamicEventColorOpacity = eventDynamicColorOpacity,
            animatedIconEnabled = eventAnimatedIcons,
            animatedIconLoop = eventAnimatedIconLoops,
            eventColorOverrides = eventColors,
            hotspot = hotspotCard,
            appearance = appearanceState.value,
        ).copy(
            initiallyExpanded = previous.initiallyExpanded,
            normalOnly = previous.normalOnly,
        )
        lastMusicEvent = refreshed
        if (isAppleMode && musicPlaying && !playerAppHidden && !isAppleMusicDismissed(refreshed)) {
            upsertAppleLive(SLOT_MUSIC, AppleActivityKind.MEDIA, AppleActivityLifecycle.ACTIVE, refreshed)
        } else if (isSamsungStyle && musicPlaying && !playerAppHidden) {
            upsertSamsungEntry(
                SamsungStackEntry(slotKey = SLOT_MUSIC, event = refreshed, deadlineMs = null),
                focusNew = false,
                focusUpdated = false,
            )
        }
        if (currentEvent.value?.media != null) {
            currentEvent.value = refreshed
            syncWindowSize()
        }
    }

    /** Mirrors the phone tile settings into [phoneSettings]. */
    private fun observePhoneSettings() = scope.launch {
        phoneTilePreferences.settings.collect { phoneSettings = it }
    }

    /** Mirrors the timer tile settings into [timerSettings]. */
    private fun observeTimerSettings() = scope.launch {
        timerTilePreferences.settings.collect { timerSettings = it }
    }

    /**
     * Mirrors the resting pill's info settings into [emptyInfoState], and keeps the window and touch
     * region in step with the unread count and battery / Wi-Fi presence, which all change the pill's width.
     */
    private fun observeEmptyPillInfo() {
        scope.launch {
            emptyPillInfoPreferences.settings.collect {
                emptyInfoState.value = it
                syncWindowSize()
            }
        }
        scope.launch {
            combine(
                CutoutNotificationListenerService.unreadCounts,
                BatteryBus.status.map { it != null },
                WifiBus.status.map { it != null },
                CellBus.status.map { it != null },
            ) { it.toList() }
                .distinctUntilChanged()
                .collect { syncWindowSize() }
        }
    }

    /**
     * The resting pill's cutout: the collapsed one widened to hold the clock, unread count and battery
     * on either side of the camera, or the invisible tap area when the cutout is hidden. Mirrors
     * [DynamicIsland] so the touchable region matches the drawing.
     */
    private fun emptyPillCutout(collapsed: IslandDimensions): IslandDimensions {
        val behaviour = behaviourState.value
        if (!behaviour.showEmptyCutout) {
            return collapsed.asHiddenEmptyCutout(behaviour.hiddenEmptyWidthPercent)
        }
        val info = emptyInfoState.value
        val sweData = SweData(
            CutoutNotificationListenerService.unreadCounts.value,
            BatteryBus.status.value,
            WifiBus.status.value,
            CellBus.status.value,
        )
        val dotsEnabled = permissionDotEnabledState.value || PermissionDotPreviewBus.active.value
        val dotRoomDp = if (dotsEnabled) {
            emptyPillDotRoomDp(PermissionUsageMonitor.usage.value, collapsed.heightDp, permissionDotVerticalState.value)
        } else {
            0f
        }
        val onLeft = permissionDotPositionState.value == PermissionDotPosition.LEFT
        val dotsLeftDp = if (onLeft) dotRoomDp else 0f
        val dotsRightDp = if (onLeft) 0f else dotRoomDp
        val (left, right) = emptyPillSideWidthsDp(
            info,
            collapsed.heightDp,
            density,
            sweData,
            dotsLeftDp,
            dotsRightDp,
            emptyInfoSideRoomDp(displayWidthDp.value, cameraRightEdgeDp.value),
        )
        return collapsed.asEmptyInfoCutout(
            displayWidthDp.value, left, right, cameraRightEdgeDp.value,
            centerIfFits = !emptyPillHasItems(info, sweData),
        )
    }

    /**
     * Follow live playback so the music cutout stays up for exactly as long as music plays. While
     * something is playing we hold the (already-shown) music pill open indefinitely; when it pauses
     * or the session ends we hand it back to the normal auto-dismiss timer so it fades out.
     */
    private fun observeNowPlaying() = scope.launch {
        NowPlayingBus.state.collect { now ->
            musicPlaying = now?.isPlaying == true
            pruneSatellite()
            // Once the session ends there's nothing to return to.
            if (now == null) {
                lastMusicEvent = null
                appleDismissedMusicKey = null
                if (isAppleMode) {
                    endAppleSlot(SLOT_MUSIC)
                }
            } else if (isAppleMode && lastMusicEvent != null && !shouldHideForPlayerApp()) {
                if (currentMusicDismissKey() != appleDismissedMusicKey) {
                    appleDismissedMusicKey = null
                }
                if (!isAppleMusicDismissed()) {
                    val lifecycle = if (musicPlaying) AppleActivityLifecycle.ACTIVE else AppleActivityLifecycle.PAUSED
                    upsertAppleLive(SLOT_MUSIC, AppleActivityKind.MEDIA, lifecycle, lastMusicEvent!!)
                }
            }
            if (!isAppleMode && isSamsungStyle && !musicPlaying) {
                removeSamsungSlot(SLOT_MUSIC)
            }
            // Playback starting/stopping (or switching apps) can change whether the player is the
            // foreground app, so re-evaluate the "Visible in player app" hide.
            applyPlayerAppVisibility()
            if (isAppleMode) {
                return@collect
            }
            // Only steer the music pill; leave notifications/system events to their own timers.
            if (previewPinned || currentEvent.value?.media == null) {
                return@collect
            }
            if (musicPlaying) {
                dismissJob?.cancel()
            } else {
                scheduleDismiss()
            }
        }
    }

    private fun observeForegroundApp() = scope.launch {
        ForegroundAppBus.packageName.collect { pkg ->
            foregroundPackage = pkg
            applyPlayerAppVisibility()
            applyPhoneAppVisibility()
            applyNavigationAppVisibility()
        }
    }

    /** True when the app handling the live call is the one in the foreground. */
    private fun phoneAppInForeground(): Boolean {
        val phonePkg = OnCallBus.state.value?.packageName ?: return false
        if (phonePkg == context.packageName) {
            return false
        }
        return foregroundPackage != null && foregroundPackage == phonePkg
    }

    /**
     * The phone cutout should be held hidden right now: a call is active and the phone app is
     * full screen in the foreground.
     */
    private fun shouldHideForPhoneApp(): Boolean =
        callActive && phoneAppInForeground()

    /**
     * Clear the call cutout while the phone app is in the foreground full screen; when the user
     * leaves that app while a call is still running, bring the call cutout back.
     */
    private fun applyPhoneAppVisibility() {
        if (previewPinned || overlayHidden) {
            return
        }
        if (shouldHideForPhoneApp()) {
            if (phoneAppHidden) {
                return
            }
            phoneAppHidden = true
            if (isAppleMode) {
                endAppleSlot(SLOT_CALL)
                return
            }
            if (isSamsungStyle) {
                removeSamsungSlot(SLOT_CALL)
                return
            }
            if (currentEvent.value?.call != null) {
                dismissJob?.cancel()
                forcedExpanded.value = null
                expanded = false
                currentEvent.value = null
                syncWindowSize()
            }
        } else {
            if (!phoneAppHidden) {
                return
            }
            phoneAppHidden = false
            if (isAppleMode && callActive && lastCallEvent != null && appleDismissedCallKey == null) {
                upsertAppleLive(SLOT_CALL, AppleActivityKind.CALL, AppleActivityLifecycle.ACTIVE, lastCallEvent!!.copy(initiallyExpanded = false))
                return
            }
            if (isSamsungStyle && callActive && lastCallEvent != null) {
                val pill = lastCallEvent!!.copy(initiallyExpanded = false)
                upsertSamsungEntry(
                    SamsungStackEntry(slotKey = SLOT_CALL, event = pill, deadlineMs = null),
                    focusNew = currentEvent.value == null,
                )
                if (currentEvent.value == null) {
                    syncActiveFromSamsungStack(collapse = true)
                }
                return
            }
            if (currentEvent.value == null) {
                callPillToReturnTo()?.let { pill ->
                    forcedExpanded.value = null
                    expanded = false
                    currentEvent.value = pill
                    syncWindowSize()
                }
            }
        }
    }

    /** True when the app currently playing music is the one in the foreground. */
    private fun musicPlayerInForeground(): Boolean {
        val player = NowPlayingBus.state.value?.packageName ?: return false
        return foregroundPackage != null && foregroundPackage == player
    }

    /**
     * The music cutout should be held hidden right now: "Visible in player app" is off, music is
     * playing, and the playing app is the one on screen.
     */
    private fun shouldHideForPlayerApp(): Boolean =
        !musicSettings.visibleInPlayerApp && musicPlaying && musicPlayerInForeground()

    /**
     * Enforce "Visible in player app": while the playing app is in the foreground and the option is
     * off, clear the music cutout (only the music pill — notifications and other events are left
     * alone); when the user leaves that app, bring the music pill back if playback is still live and
     * nothing else has taken the cutout. Idempotent via [playerAppHidden].
     */
    private fun applyPlayerAppVisibility() {
        if (previewPinned || overlayHidden) {
            return
        }
        if (shouldHideForPlayerApp()) {
            if (playerAppHidden) {
                return
            }
            playerAppHidden = true
            if (isAppleMode) {
                endAppleSlot(SLOT_MUSIC)
                return
            }
            if (isSamsungStyle) {
                removeSamsungSlot(SLOT_MUSIC)
                return
            }
            if (currentEvent.value?.media != null) {
                dismissJob?.cancel()
                forcedExpanded.value = null
                expanded = false
                currentEvent.value = null
                syncWindowSize()
            }
        } else {
            if (!playerAppHidden) {
                return
            }
            playerAppHidden = false
            if (isAppleMode && musicPlaying && lastMusicEvent != null && !isAppleMusicDismissed()) {
                upsertAppleLive(SLOT_MUSIC, AppleActivityKind.MEDIA, AppleActivityLifecycle.ACTIVE, lastMusicEvent!!.copy(initiallyExpanded = false))
                return
            }
            if (isSamsungStyle && musicPlaying && lastMusicEvent != null) {
                val pill = lastMusicEvent!!.copy(initiallyExpanded = false)
                upsertSamsungEntry(
                    SamsungStackEntry(slotKey = SLOT_MUSIC, event = pill, deadlineMs = null),
                    focusNew = currentEvent.value == null,
                )
                if (currentEvent.value == null) {
                    syncActiveFromSamsungStack(collapse = true)
                }
                return
            }
            if (currentEvent.value == null) {
                musicPillToReturnTo()?.let { pill ->
                    forcedExpanded.value = null
                    expanded = false
                    currentEvent.value = pill
                    syncWindowSize()
                }
            }
        }
    }

    /** The music cutout should stay pinned up (no auto-dismiss) while music is playing. */
    private fun isPinnedMusic(): Boolean = musicPlaying && currentEvent.value?.media != null

    /**
     * Follow the live call so the phone cutout stays up for exactly as long as the call lasts. The
     * call is "active" while the dialer's notification exists ([OnCallBus] non-null); when it ends we
     * hand the pill back to the normal auto-dismiss timer so it fades out. Mirrors [observeNowPlaying].
     */
    private fun observeOnCall() = scope.launch {
        OnCallBus.state.collect { call ->
            callActive = call != null
            pruneSatellite()
            if (call == null) {
                lastCallEvent = null
                phoneAppHidden = false
                appleDismissedCallKey = null
                if (isAppleMode) {
                    endAppleSlot(SLOT_CALL)
                } else if (isSamsungStyle) {
                    removeSamsungSlot(SLOT_CALL)
                }
            }
            applyPhoneAppVisibility()
            Log.i(TAG, "CALL bus=${if (call == null) "cleared" else "live"} pillIsCall=${currentEvent.value?.call != null}")
            if (isAppleMode) {
                return@collect
            }
            // Only steer the call pill; leave notifications/system events to their own timers.
            if (previewPinned || currentEvent.value?.call == null) {
                return@collect
            }
            // A call that has ended takes its pill with it. Handing it to the auto-dismiss timer
            // instead would leave a dead call on the cutout for the whole normal duration.
            if (callActive) {
                dismissJob?.cancel()
            } else {
                dismissIsland()
            }
        }
    }

    /** The phone cutout should stay pinned up (no auto-dismiss) while a call is in progress. */
    private fun isPinnedCall(): Boolean = callActive && currentEvent.value?.call != null

    /**
     * Follow the live timer (counts down or up) so the timer cutout stays up for exactly as long as the timer runs.
     * The timer is "active" while the clock app's timer notification exists ([RunningTimerBus]
     * non-null); when it is reset or finishes we dismiss it at once.
     * Mirrors [observeOnCall].
     */
    private fun observeRunningTimer() = scope.launch {
        RunningTimerBus.state.collect { timer ->
            timerActive = timer != null
            pruneSatellite()
            if (timer == null) {
                lastTimerEvent = null
                appleDismissedTimerKey = null
                if (isAppleMode) {
                    endAppleSlot(SLOT_TIMER)
                } else if (isSamsungStyle) {
                    removeSamsungSlot(SLOT_TIMER)
                }
            }
            if (timer != null && lastTimerEvent != null) {
                val updatedTimer = lastTimerEvent!!.copy(
                    actions = resolver.timerActions(timer.actions),
                    label = timer.label?.takeIf { it.isNotBlank() }
                        ?: strings.get(DynamicTile.TIMER.labelRes),
                )
                lastTimerEvent = updatedTimer
                if (isAppleMode) {
                    if (appleDismissedTimerKey == null) {
                        upsertAppleLive(SLOT_TIMER, AppleActivityKind.TIMER, AppleActivityLifecycle.ACTIVE, updatedTimer)
                    }
                } else if (isSamsungStyle) {
                    upsertSamsungEntry(
                        SamsungStackEntry(slotKey = SLOT_TIMER, event = updatedTimer, deadlineMs = null),
                        focusNew = false,
                        focusUpdated = false,
                    )
                }
            }
            if (isAppleMode) {
                return@collect
            }
            // Only steer the timer pill; leave notifications/system events to their own timers.
            if (previewPinned || currentEvent.value?.timer == null) {
                return@collect
            }
            // The clock re-posts (updating this bus) whenever the timer's state changes, so refresh the
            // shown pill's buttons and label in place — that's how Pause / Add 1 min flip to Resume /
            // Reset when paused. Done here rather than by re-emitting the signal so the pill's expanded
            // state and dismiss timing are left untouched.
            if (timer != null) {
                currentEvent.value = currentEvent.value?.copy(
                    actions = resolver.timerActions(timer.actions),
                    label = timer.label?.takeIf { it.isNotBlank() }
                        ?: strings.get(DynamicTile.TIMER.labelRes),
                )
                lastTimerEvent = currentEvent.value
            }
            // A timer that has ended takes its pill with it. Handing it to the auto-dismiss timer
            // instead would leave a dead timer tile on the cutout for the whole normal duration.
            if (timerActive) {
                dismissJob?.cancel()
            } else {
                dismissIsland()
            }
        }
    }

    /** The timer cutout should stay pinned up (no auto-dismiss) while a timer is running. */
    private fun isPinnedTimer(): Boolean = timerActive && currentEvent.value?.timer != null

    /**
     * Observes live turn-by-turn navigation from [ActiveNavigationBus] (Amap driving/walking/cycling
     * & standard CATEGORY_NAVIGATION): keeps expanded text/actions fresh silently in place, hides
     * when the navigation app is open in the foreground, and cleans up the instant navigation ends.
     */
    private fun observeActiveNavigation() = scope.launch {
        ActiveNavigationBus.state.collect { nav ->
            navigationActive = nav != null && behaviourState.value.amapNavigationEnabled
            if (nav == null || !behaviourState.value.amapNavigationEnabled) {
                lastNavigationEvent = null
                navigationAppHidden = false
                appleDismissedNavigationKey = null
                if (isAppleMode) {
                    endAppleSlot(SLOT_NAVIGATION)
                } else if (isSamsungStyle) {
                    removeSamsungSlot(SLOT_NAVIGATION)
                } else if (currentEvent.value?.navigation != null) {
                    dismissIsland()
                }
                return@collect
            }
            val existing = lastNavigationEvent
            val refreshed = if (existing != null && existing.packageName == nav.packageName) {
                existing.copy(
                    label = nav.title,
                    detail = nav.subtitle,
                    trailingText = nav.compactCue,
                    contentIntent = nav.contentIntent ?: existing.contentIntent,
                    actions = nav.actions.map { action ->
                        IslandAction(
                            label = action.title,
                            intent = action.intent,
                            destructive = NavigationNotificationParser.isStopAction(action.title, context),
                        )
                    },
                )
            } else {
                resolver.resolve(
                    signal = CutoutSignal.Navigation(
                        packageName = nav.packageName,
                        title = nav.title,
                        subtitle = nav.subtitle,
                        compactCue = nav.compactCue,
                        key = nav.notificationKey,
                        contentIntent = nav.contentIntent,
                        actions = nav.actions,
                    ),
                    customIcons = customIcons,
                    musicSettings = musicSettings,
                    phoneSettings = phoneSettings,
                    timerSettings = timerSettings,
                    dynamicEventColor = eventDynamicColor,
                    dynamicEventColorRole = eventDynamicColorRole,
                    dynamicEventColorOpacity = eventDynamicColorOpacity,
                    animatedIconEnabled = eventAnimatedIcons,
                    animatedIconLoop = eventAnimatedIconLoops,
                    eventColorOverrides = eventColors,
                    hotspot = hotspotCard,
                    appearance = appearanceState.value,
                )
            }
            lastNavigationEvent = refreshed
            if (shouldHideForNavigationApp()) {
                navigationAppHidden = true
                if (isAppleMode) {
                    endAppleSlot(SLOT_NAVIGATION)
                } else if (isSamsungStyle) {
                    removeSamsungSlot(SLOT_NAVIGATION)
                } else if (currentEvent.value?.navigation != null) {
                    dismissJob?.cancel()
                    forcedExpanded.value = null
                    expanded = false
                    currentEvent.value = null
                    syncWindowSize()
                }
                return@collect
            }
            navigationAppHidden = false
            if (isAppleMode) {
                if (appleDismissedNavigationKey != nav.notificationKey) {
                    appleDismissedNavigationKey = null
                    upsertAppleLive(SLOT_NAVIGATION, AppleActivityKind.NAVIGATION, AppleActivityLifecycle.ACTIVE, refreshed)
                }
            } else if (isSamsungStyle) {
                upsertSamsungEntry(
                    SamsungStackEntry(slotKey = SLOT_NAVIGATION, event = refreshed, deadlineMs = null),
                    focusNew = existing == null,
                    focusUpdated = false,
                )
                if (currentEvent.value?.navigation != null) {
                    currentEvent.value = refreshed
                    syncWindowSize()
                } else if (currentEvent.value == null) {
                    syncActiveFromSamsungStack(collapse = true)
                }
            } else if (currentEvent.value?.navigation != null) {
                currentEvent.value = refreshed
                syncWindowSize()
            }
        }
    }

    /** True when the navigation app currently driving [ActiveNavigationBus] is in the foreground. */
    private fun navigationAppInForeground(): Boolean {
        val navPkg = ActiveNavigationBus.state.value?.packageName ?: return false
        return foregroundPackage != null && foregroundPackage == navPkg
    }

    /** True when foreground avoidance should hide the navigation pill while the nav app is open. */
    private fun shouldHideForNavigationApp(): Boolean =
        behaviourState.value.hideNavigationInForeground && navigationActive && navigationAppInForeground()

    /**
     * Apple-style foreground avoidance for Amap / navigation apps: hides the navigation pill while
     * the user is actively viewing the navigation app, and immediately surfaces it onto the island
     * the moment they switch to another app or home screen.
     */
    private fun applyNavigationAppVisibility() {
        if (previewPinned || overlayHidden) {
            return
        }
        if (!behaviourState.value.amapNavigationEnabled) {
            if (isAppleMode) {
                endAppleSlot(SLOT_NAVIGATION)
            } else if (isSamsungStyle) {
                removeSamsungSlot(SLOT_NAVIGATION)
            } else if (currentEvent.value?.navigation != null) {
                dismissIsland()
            }
            return
        }
        if (shouldHideForNavigationApp()) {
            if (navigationAppHidden) {
                return
            }
            navigationAppHidden = true
            if (isAppleMode) {
                endAppleSlot(SLOT_NAVIGATION)
                return
            }
            if (isSamsungStyle) {
                removeSamsungSlot(SLOT_NAVIGATION)
                return
            }
            if (currentEvent.value?.navigation != null) {
                dismissJob?.cancel()
                forcedExpanded.value = null
                expanded = false
                currentEvent.value = null
                syncWindowSize()
            }
        } else {
            if (!navigationAppHidden) {
                return
            }
            navigationAppHidden = false
            val navEvent = lastNavigationEvent?.copy(initiallyExpanded = false) ?: return
            if (!navigationActive) {
                return
            }
            if (isAppleMode) {
                if (appleDismissedNavigationKey == null) {
                    upsertAppleLive(SLOT_NAVIGATION, AppleActivityKind.NAVIGATION, AppleActivityLifecycle.ACTIVE, navEvent)
                }
                return
            }
            if (isSamsungStyle) {
                upsertSamsungEntry(
                    SamsungStackEntry(slotKey = SLOT_NAVIGATION, event = navEvent, deadlineMs = null),
                    focusNew = true,
                )
                syncActiveFromSamsungStack(collapse = true)
                return
            }
            if (currentEvent.value == null) {
                forcedExpanded.value = null
                expanded = false
                currentEvent.value = navEvent
                syncWindowSize()
            }
        }
    }

    /** The navigation cutout stays pinned up while turn-by-turn navigation is active in the background. */
    private fun isPinnedNavigation(): Boolean = navigationActive && currentEvent.value?.navigation != null

    /** The lock cutout should stay pinned up (no auto-dismiss) while the device is locked. */
    private fun isPinnedLock(): Boolean = isDeviceLocked && currentEvent.value?.id == lastLockEvent?.id

    /** The persistent system event is the one on the pill, so it gets no dismiss timer. */
    private fun isPinnedPersistent(): Boolean =
        persistentEvent != null && currentEvent.value?.id == persistentEvent?.id

    /**
     * Any live tile (music, a call, active navigation, a running timer, lock status, or a persistent
     * system event) is currently pinned up.
     */
    private fun isPinnedLiveTile(): Boolean =
        isPinnedMusic() || isPinnedCall() || isPinnedNavigation() || isPinnedTimer() || isPinnedLock() || isPinnedPersistent()

    /**
     * Mirrors the island geometry, re-sizing the window as it changes so a slider drag in settings
     * is visible live.
     */
    private fun observeLayout() = scope.launch {
        layoutPreferences.layout.collect { layout ->
            layoutState.value = layout.rendered()
            syncWindowSize()
        }
    }

    /**
     * Only intercept touches while the island is actually on screen — plus while the resting empty
     * cutout is showing, so tapping it still gives the "boop" scale feedback. The touchable region
     * ([pillTouchRect]) keeps that to the pill's own rectangle, so the shade pull beside it is
     * unaffected; the pill's own footprint does stop passing touches through.
     * While a preview is pinned (in settings), touches are disabled so settings controls remain interactive.
     */
    private fun observeVisibility() = scope.launch {
        combine(currentEvent, behaviourState, satelliteEvent, ::Triple).collect {
            publishCutoutWidth()
            syncTouchable()
        }
    }

    /**
     * Hand a mirrored notification back to the panel as soon as its pill leaves the island, however
     * it leaves: the auto-dismiss timer ran out, an expanded pill shrank away, another event took the
     * island over, the overlay was torn down for the lockscreen. Watching the shown event rather than
     * hooking each of those paths is what keeps the two in step — nothing can make the pill vanish
     * without passing through here.
     *
     * The user-driven endings (a swipe, a tap, an action) reach the listener first and by their own
     * route, having already told it to throw the notification away instead; this then finds nothing
     * left to release.
     */
    private fun observeMirroredKey() = scope.launch {
        currentEvent.collect { event ->
            val key = event?.notificationKey
            val previous = mirroredKey
            if (previous != null && previous != key) {
                CutoutNotificationListenerService.release(previous)
            }
            mirroredKey = key
        }
    }

    /**
     * Resize the window to hug the current island state (collapsed vs expanded) in *both* width and
     * height, so the empty band around the pill stops swallowing touches — most importantly the
     * notification-shade pull, which happens beside the pill. Hugging the width (not spanning the whole
     * screen) is what keeps the shade reachable in landscape: the wide areas either side of the pill are
     * then outside the window entirely and fall through, rather than relying on the touchable-region
     * carve-out — which the framework does not honour for this overlay in landscape.
     *
     * The pill itself is still animated inside Compose — this only changes the window at the two rest
     * states, never per frame, so the expand/collapse animation stays smooth.
     *
     * Width is held at the widest state (never varied on expand/collapse): the window is centred, so
     * resizing its width mid-animation would re-centre it a frame out of step with the pill and make the
     * pill appear to slide sideways. Height is safe to vary because the window is top-anchored (it grows
     * downward), and is grown immediately on expand but shrunk only after the collapse animation finishes,
     * so the window always has room for the pill and never clips it mid-animation.
     */
    private fun syncWindowSize() {
        requestWindowSize(
            windowWidthPx(layoutState.value),
            windowHeightPx(layoutState.value, expanded),
        )
        publishCutoutWidth()
    }

    /**
     * Reports to [CutoutWidthBus] which [CutoutKind] the island is drawing right now, so the
     * "Automatically hide status bar icons" settings can follow the pill.
     *
     * Also reports whether the pill is grown on its trailing edge to seat the permission dots, which
     * the system icons sit behind, and whether it is grown on its leading edge to seat the status
     * dot, which the notification icons sit behind: the pill only widens by a few dp there, so each
     * is published on its own rather than as the whole cutout being wider.
     *
     * Timed like [requestWindowSize] and for the same reason: growing leads so the icons are gone
     * before the pill covers them, while narrowing waits out the collapse animation so they don't
     * reappear under a pill that is still shrinking. A kind ranking above the published one (or any
     * kind after the island was down) lands at once; a lower one or null waits for the delay. The
     * flags use the OR of old and new, so one that just came on lands at once and one that just went
     * off waits.
     */
    private fun publishCutoutWidth() {
        val kind = currentCutoutKind()
        val statusDotGrown = statusDotGrowthDp(expanded = false) > 0
        val statusDotOnRight = behaviourState.value.statusDotSide == StatusDotSide.RIGHT
        // A dot on the right grows the pill over the system-icon end, which the dots flag already covers
        val grownForDots = permissionDotWidthBonusDp(expanded = false) > 0 || (statusDotGrown && statusDotOnRight)
        val grownForStatusDot = statusDotGrown && !statusDotOnRight
        val published = CutoutWidthBus.kind.value
        val grows = kind != null && (published == null || kind.ordinal > published.ordinal)
        cutoutWidthJob?.cancel()
        CutoutWidthBus.update(
            kind = if (grows) kind else published,
            grownForDots = grownForDots || CutoutWidthBus.grownForDots.value,
            grownForStatusDot = grownForStatusDot || CutoutWidthBus.grownForStatusDot.value,
        )
        if (kind == CutoutWidthBus.kind.value && grownForDots == CutoutWidthBus.grownForDots.value &&
            grownForStatusDot == CutoutWidthBus.grownForStatusDot.value
        ) {
            return
        }
        cutoutWidthJob = scope.launch {
            delay(WINDOW_SHRINK_DELAY_MS)
            CutoutWidthBus.update(kind, grownForDots, grownForStatusDot)
        }
    }

    /**
     * The [CutoutKind] being drawn, or null while the island is down. The satellite bubble counts
     * as [CutoutKind.WIDE] because the pair spans more of the bar than the pill alone.
     */
    private fun currentCutoutKind(): CutoutKind? {
        val shown = currentEvent.value != null || satelliteEvent.value != null ||
            behaviourState.value.emptyPillActive
        return when {
            !shown -> null
            expanded -> CutoutKind.EXPANDED
            isTinyTile() -> CutoutKind.MINI
            currentEvent.value?.call != null || satelliteSplitDp() > 0 -> CutoutKind.WIDE
            else -> CutoutKind.NORMAL
        }
    }

    /**
     * Resizes the window to fit, growing at once but shrinking only after [WINDOW_SHRINK_DELAY_MS].
     * The window has to be big enough before the island animates into it, so the grow leads and the
     * shrink waits for the animation to finish.
     */
    private fun requestWindowSize(targetWidthPx: Int, targetHeightPx: Int) {
        val params = layoutParams ?: return
        windowResizeJob?.cancel()
        val currentWidth = params.width
        val currentHeight = params.height
        // MATCH_PARENT is -1; treat it as "already large enough" so the first sizing shrinks straight to fit.
        val grownWidth = if (currentWidth < 0) targetWidthPx else maxOf(targetWidthPx, currentWidth)
        val grownHeight = maxOf(targetHeightPx, currentHeight)
        resizeWindow(grownWidth, grownHeight)
        val shrinks = (currentWidth >= 0 && targetWidthPx < currentWidth) || targetHeightPx < currentHeight
        if (shrinks) {
            windowResizeJob = scope.launch {
                delay(WINDOW_SHRINK_DELAY_MS)
                resizeWindow(targetWidthPx, targetHeightPx)
            }
        }
    }

    /**
     * Applies a window size, gravity and offset in one pass, skipping the call entirely when
     * nothing changed so an unchanged layout costs no framework work.
     */
    private fun resizeWindow(targetWidthPx: Int, targetHeightPx: Int) {
        val view = composeView ?: return
        val params = layoutParams ?: return
        val targetGravity = computeWindowGravity()
        val targetY = computeWindowOffsetY()
        if (params.width != targetWidthPx || params.height != targetHeightPx ||
            params.gravity != targetGravity || params.y != targetY
        ) {
            params.width = targetWidthPx
            params.height = targetHeightPx
            params.gravity = targetGravity
            params.y = targetY
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    /**
     * Re-applies the touch flag from the current state. A newly added window needs it because it
     * starts non-touchable.
     */
    private fun syncTouchable() {
        setTouchable(
            !previewPinned && (currentEvent.value != null || satelliteEvent.value != null ||
                behaviourState.value.emptyPillActive),
        )
    }

    /**
     * Lets touches through or catches them, so the island only steals input while there is
     * something on screen to press.
     */
    private fun setTouchable(touchable: Boolean) {
        val view = composeView ?: return
        val params = layoutParams ?: return
        val flag = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        val newFlags = if (touchable) params.flags and flag.inv() else params.flags or flag
        if (newFlags != params.flags) {
            params.flags = newFlags
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    /**
     * Restrict the (fixed) window's touchable area to the pill's rectangle, so touches anywhere
     * else fall through to whatever is behind — the app, and the status bar / notification shade.
     * This is done with [ViewTreeObserver]'s hidden OnComputeInternalInsetsListener: it only marks
     * which pixels are touchable and is re-evaluated on the view's normal traversals, so the pill
     * can animate freely without the window ever being resized. Reflection + a Proxy are needed
     * because the listener type is not public; if any part is unavailable we simply skip it and the
     * window stays fully touchable (the pre-existing behaviour), never crashing.
     */
    private fun installTouchableRegion(view: View) {
        runCatching {
            val listenerClass =
                Class.forName("android.view.ViewTreeObserver\$OnComputeInternalInsetsListener")
            val infoClass = Class.forName("android.view.ViewTreeObserver\$InternalInsetsInfo")
            val setTouchableInsets = infoClass.getMethod("setTouchableInsets", Int::class.javaPrimitiveType)
            val touchableRegionField = infoClass.getField("touchableRegion")
            val touchableInsetsRegion = infoClass.getField("TOUCHABLE_INSETS_REGION").getInt(null)
            val addListener =
                ViewTreeObserver::class.java.getMethod("addOnComputeInternalInsetsListener", listenerClass)

            val proxy = Proxy.newProxyInstance(listenerClass.classLoader, arrayOf(listenerClass)) { self, method, args ->
                when (method.name) {
                    "onComputeInternalInsets" -> {
                        val info = args?.getOrNull(0)
                        if (info != null) {
                            setTouchableInsets.invoke(info, touchableInsetsRegion)
                            val region = touchableRegionField.get(info) as Region
                            region.setEmpty()
                            for (rect in touchRects(view.width, view.height)) {
                                region.op(rect, Region.Op.UNION)
                            }
                        }
                        null
                    }
                    "equals" -> self === args?.getOrNull(0)
                    "hashCode" -> System.identityHashCode(self)
                    "toString" -> "IslandTouchableRegionListener"
                    else -> null
                }
            }
            addListener.invoke(view.viewTreeObserver, proxy)
            insetsListener = proxy
        }.onFailure { Log.w(TAG, "Touchable region unavailable; overlay stays fully touchable", it) }
    }

    /**
     * Every rectangle that should accept touches: the pill, plus the satellite bubble when one is up.
     * A union rather than one bounding box, so the gap between them keeps falling through to the app
     * underneath instead of swallowing a shade pull.
     */
    private fun touchRects(viewWidth: Int, viewHeight: Int): List<Rect> {
        val pill = pillTouchRect(viewWidth, viewHeight)
        val satellite = satelliteTouchRect(viewWidth, viewHeight)
        val callCapsule = callCapsuleTouchRect(viewWidth, viewHeight)
        return listOfNotNull(pill, satellite, callCapsule)
    }

    /**
     * The detached hang-up capsule's rectangle, or null unless a connected call is drawn split.
     * Mirrors the offsets [DynamicIsland] places it at — the pill's centre, out past half the pill's
     * width plus the gap — so what is tappable is exactly what is drawn.
     */
    private fun callCapsuleTouchRect(viewWidth: Int, viewHeight: Int): Rect? {
        if (!isSplitCall()) {
            return null
        }
        val dims = effectiveDims(layoutState.value, expanded = false)
        val gapPx = (callSplitGapDp(dims.isNotch) * density).toInt()
        val capsuleWidthPx = (callSplitHangUpWidthDp(dims.heightDp) * density).toInt()
        val pillWidthPx = displayWidthPx * dims.widthPercent / 100 + notchOverhangPx(dims)
        val margin = (TOUCH_MARGIN_DP * density).toInt()
        val pillCenterX = viewWidth / 2 + (dims.offsetXDp * density).toInt()
        val capsuleCenterX = pillCenterX + pillWidthPx / 2 + gapPx + capsuleWidthPx / 2
        val topPx = (dims.offsetYDp * density).toInt()
        val bottomPx = topPx + (dims.heightDp * density).toInt()
        return Rect(
            (capsuleCenterX - capsuleWidthPx / 2 - margin).coerceAtLeast(0),
            (topPx - margin).coerceAtLeast(0),
            (capsuleCenterX + capsuleWidthPx / 2 + margin).coerceAtMost(viewWidth),
            (bottomPx + margin).coerceAtMost(if (viewHeight > 0) viewHeight else bottomPx + margin),
        )
    }

    /**
     * The satellite bubble's rectangle in the window's own coordinates, or null when no bubble is up.
     * Mirrors the offsets [DynamicIsland] places it at - the pill's centre, out past half the pill's
     * width plus the gap - so what is tappable is exactly what is drawn.
     */
    private fun satelliteTouchRect(viewWidth: Int, viewHeight: Int): Rect? {
        if (satelliteEvent.value == null) {
            return null
        }
        if (expanded) {
            return null
        }
        val isStickToCamera = orientationState.value == Configuration.ORIENTATION_LANDSCAPE &&
            behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA
        if (isStickToCamera) {
            return null
        }
        val collapsed = layoutState.value.collapsed
        val dims = effectiveDims(layoutState.value, expanded = false)
        val diameterPx = (collapsed.heightDp * density).toInt()
        val gapPx = (SATELLITE_GAP_DP * density).toInt()
        val dotBonusPx = (permissionDotWidthBonusDp(false) * density).toInt()
        val growthPx = (statusDotGrowthDp(false) * density).toInt()
        val splitPx = (satelliteSplitDp() * density).toInt()
        val pillWidthPx = displayWidthPx * dims.widthPercent / 100 + dotBonusPx + growthPx - splitPx +
            notchOverhangPx(dims)
        val margin = (TOUCH_MARGIN_DP * density).toInt()
        val growthShiftPx = if (behaviourState.value.statusDotSide == StatusDotSide.RIGHT) growthPx / 2 else -growthPx / 2
        val centerX = viewWidth / 2 + (dims.offsetXDp * density).toInt() + dotBonusPx / 2 +
            growthShiftPx + satelliteShiftPx(splitPx)
        val step = pillWidthPx / 2 + gapPx + diameterPx / 2
        val satelliteCenterX = if (behaviourState.value.satellitePosition == SatellitePosition.LEFT) {
            centerX - step
        } else {
            centerX + step
        }
        val topPx = (collapsed.offsetYDp * density).toInt()
        val bottomPx = topPx + diameterPx
        return Rect(
            (satelliteCenterX - diameterPx / 2 - margin).coerceAtLeast(0),
            (topPx - margin).coerceAtLeast(0),
            (satelliteCenterX + diameterPx / 2 + margin).coerceAtMost(viewWidth),
            (bottomPx + margin).coerceAtMost(if (viewHeight > 0) viewHeight else bottomPx + margin),
        )
    }

    /**
     * The pill's rectangle in the (full-width) window's own coordinates: centred, shifted by the
     * state's offset, tall enough to include the expanded action chips, and grown by a small margin
     * so the rounded edges, drop shadow and tap "boop" scale all stay comfortably tappable.
     */
    private fun pillTouchRect(viewWidth: Int, viewHeight: Int): Rect {
        val isStickToCamera = orientationState.value == Configuration.ORIENTATION_LANDSCAPE &&
            behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA
        if (isStickToCamera) {
            return Rect(0, 0, viewWidth, viewHeight)
        }
        val dims = effectiveDims(layoutState.value, expanded)
        val bonusDp = currentHeightBonusDp(expanded)
        val dotBonusPx = (permissionDotWidthBonusDp(expanded) * density).toInt()
        val growthPx = (statusDotGrowthDp(expanded) * density).toInt()
        val splitPx = (satelliteSplitDp() * density).toInt()
        val pillWidthPx = displayWidthPx * dims.widthPercent / 100 + dotBonusPx + growthPx - splitPx +
            notchOverhangPx(dims)
        val margin = (TOUCH_MARGIN_DP * density).toInt()
        val samsungArcPadPx = if (samsungShowsSideArcs(expanded)) {
            (samsungSideArcOverhangDp(dims.heightDp) * density).toInt()
        } else {
            0
        }
        // The pill grows to the right for the dots and to whichever side the status dot is on, so its
        // centre moves with it; a bubble beside it pushes the centre the other way by half of the
        // width it gave up.
        val growthShiftPx = if (behaviourState.value.statusDotSide == StatusDotSide.RIGHT) growthPx / 2 else -growthPx / 2
        val centerX = viewWidth / 2 + (dims.offsetXDp * density).toInt() + dotBonusPx / 2 +
            growthShiftPx + satelliteShiftPx(splitPx)
        val topPx = (dims.offsetYDp * density).toInt()
        val bottomPx = ((dims.offsetYDp + dims.heightDp + dims.bottomEarDp + bonusDp) * density).toInt()
        return Rect(
            (centerX - pillWidthPx / 2 - samsungArcPadPx - margin).coerceAtLeast(0),
            (topPx - margin).coerceAtLeast(0),
            (centerX + pillWidthPx / 2 + samsungArcPadPx + margin).coerceAtMost(viewWidth),
            (bottomPx + margin).coerceAtMost(if (viewHeight > 0) viewHeight else bottomPx + margin),
        )
    }

    /** Tall enough for whichever state extends lowest — used for the initial, safe window size. */
    private fun windowHeightPx(layout: IslandLayout): Int {
        val isStickToCamera = orientationState.value == Configuration.ORIENTATION_LANDSCAPE &&
            behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA
        if (isStickToCamera) {
            // Stuck to the camera the island runs down the screen, so its ears grow this axis.
            val islandLengthDp = displayWidthDp.value * (layout.collapsed.widthPercent / 100f) +
                layout.collapsed.notchOverhangDp * 2
            return ((islandLengthDp + TOUCH_MARGIN_DP * 2) * density).toInt()
        }
        val collapsed = layout.collapsed
        val expanded = layout.expanded
        val lowestDp = maxOf(
            collapsed.offsetYDp + collapsed.heightDp,
            expanded.offsetYDp + expanded.heightDp + expanded.bottomEarDp + PULL_STRETCH_MAX_DP,
        )
        return ((lowestDp + WINDOW_MARGIN_DP) * density).toInt()
    }

    /**
     * Height needed to contain just one state's pill, plus room for action chips and for the swipe
     * down stretch when expanded.
     */
    private fun windowHeightPx(layout: IslandLayout, expanded: Boolean): Int {
        val isStickToCamera = orientationState.value == Configuration.ORIENTATION_LANDSCAPE &&
            behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA
        val dims = effectiveDims(layout, expanded)
        if (isStickToCamera) {
            val islandLengthDp = displayWidthDp.value * (dims.widthPercent / 100f) +
                dims.notchOverhangDp * 2
            return ((islandLengthDp + TOUCH_MARGIN_DP * 2) * density).toInt()
        }
        val bonus = currentHeightBonusDp(expanded)
        val pullHeadroom = if (expanded) PULL_STRETCH_MAX_DP else 0
        return ((dims.offsetYDp + dims.heightDp + dims.bottomEarDp + bonus + pullHeadroom + WINDOW_MARGIN_DP) * density).toInt()
    }

    /** Wide enough for whichever state is widest — used for the initial, safe window size. */
    private fun windowWidthPx(layout: IslandLayout): Int =
        maxOf(windowWidthPx(layout, expanded = false), windowWidthPx(layout, expanded = true))

    /**
     * Width needed to contain just one state's pill, centred, with room for its horizontal offset and a
     * margin on each side (for the rounded edges, shadow and tap "boop" scale). Capped at the display
     * width so a very wide pill falls back to a full-width band. Keeping this to the pill (rather than the
     * whole screen) is what lets the notification shade be pulled from beside the pill in landscape.
     */
    private fun windowWidthPx(layout: IslandLayout, expanded: Boolean): Int {
        val isStickToCamera = orientationState.value == Configuration.ORIENTATION_LANDSCAPE &&
            behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA
        val dims = effectiveDims(layout, expanded)
        if (isStickToCamera) {
            val totalDp = dims.offsetYDp + dims.heightDp + TOUCH_MARGIN_DP * 2
            return (totalDp * density).toInt()
        }
        // The window is centred on the screen, so a pill pushed off-centre (the tiny "Mini player"
        // parked beside the camera) needs twice its offset of extra width or it is clipped.
        val samsungArcOverhang = if (samsungShowsSideArcs(expanded)) {
            samsungSideArcOverhangDp(dims.heightDp) * 2f
        } else {
            0f
        }
        val islandWidthDp = displayWidthDp.value * (dims.widthPercent / 100f) +
            permissionDotWidthBonusDp(expanded) + statusDotGrowthDp(expanded) * 2 + abs(dims.offsetXDp) * 2 +
            dims.notchOverhangDp * 2 + samsungArcOverhang
        // Never wider than the screen: a window that overhangs it gets re-placed by the system on every
        // resize, which slid the whole island sideways for a moment after a width change.
        return ((islandWidthDp + WINDOW_MARGIN_DP * 2) * density).toInt().coerceAtMost(displayWidthPx)
    }

    /**
     * The ears a notch hangs off each side, in pixels — the amount every touch rectangle has to grow
     * by so what is tappable still matches what [DynamicIsland] draws.
     */
    private fun notchOverhangPx(dims: IslandDimensions): Int =
        (dims.notchOverhangDp * 2 * density).toInt()

    /**
     * How much wider the collapsed pill is drawn to fit the permission dots on its trailing edge, so
     * the window and the touchable region cover the grown pill rather than clipping it. Mirrors the
     * conditions [DynamicIsland] draws the dots under.
     */
    private fun permissionDotWidthBonusDp(expanded: Boolean): Int {
        if (expanded) {
            return 0
        }
        if (!permissionDotEnabledState.value && !PermissionDotPreviewBus.active.value) {
            return 0
        }
        if (permissionDotPositionState.value != PermissionDotPosition.RIGHT) {
            return 0
        }
        val event = currentEvent.value
        if (event?.call != null) {
            return 0
        }
        // Only grown for a tile that writes on the trailing edge; elsewhere the dots fit as they are.
        if (event == null) {
            return 0
        }
        val statusDotOnRight = event.statusDotColor != null && behaviourState.value.showStatusDot &&
            behaviourState.value.statusDotSide == StatusDotSide.RIGHT && !isTinyTile(event)
        if (!event.hasCollapsedTrailingContent() && !statusDotOnRight) {
            return 0
        }
        return permissionDotTrailingInsetDp(
            PermissionUsageMonitor.usage.value,
            layoutState.value.collapsed.heightDp,
            permissionDotVerticalState.value,
        )
    }

    /**
     * How much wider the collapsed pill is drawn on its leading edge to keep the status dot clear of
     * the camera hole, so the window and the touchable region cover the grown pill. Mirrors the
     * conditions and geometry [DynamicIsland] grows it under.
     */
    private fun statusDotGrowthDp(expanded: Boolean): Int {
        if (expanded) {
            return 0
        }
        val event = currentEvent.value ?: return 0
        if (event.statusDotColor == null || !behaviourState.value.showStatusDot) {
            return 0
        }
        if (event.call != null || isTinyTile(event)) {
            return 0
        }
        val isStickToCamera = orientationState.value == Configuration.ORIENTATION_LANDSCAPE &&
            behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA
        if (isStickToCamera) {
            return 0
        }
        val collapsed = layoutState.value.collapsed
        val splitDp = satelliteSplitDp()
        val shiftDp = when {
            splitDp == 0 -> 0f
            behaviourState.value.satellitePosition == SatellitePosition.LEFT -> splitDp / 2f
            else -> -splitDp / 2f
        }
        val pillWidthDp = displayWidthExactDp.value * collapsed.widthPercent / 100f - splitDp
        val pillLeftDp = collapsed.offsetXDp + shiftDp - pillWidthDp / 2f
        val onRight = behaviourState.value.statusDotSide == StatusDotSide.RIGHT
        val sideDotsDp = when {
            onRight && permissionDotsOnRight() -> permissionDotTrailingInsetDp(
                PermissionUsageMonitor.usage.value,
                collapsed.heightDp,
                permissionDotVerticalState.value,
            )
            !onRight && permissionDotsOnLeft() -> permissionDotLeadingInsetDp(
                PermissionUsageMonitor.usage.value,
                collapsed.heightDp,
                permissionDotVerticalState.value,
            )
            else -> 0
        }
        // The growth maths only knows the leading edge, so the right side is fed mirrored coordinates,
        // from the drawn edge the permission dots have already pushed out
        return if (onRight) {
            statusDotLeadingGrowthDp(
                -(pillLeftDp + pillWidthDp + sideDotsDp),
                cameraRightEdgeDp.value?.let { -it },
                collapsed.heightDp,
                sideDotsDp,
                onRight = true,
            )
        } else {
            statusDotLeadingGrowthDp(pillLeftDp, cameraLeftEdgeDp.value, collapsed.heightDp, sideDotsDp)
        }
    }

    /** Whether the permission dots are showing, as [DynamicIsland] draws them, on the pill's right. */
    private fun permissionDotsOnRight(): Boolean =
        (permissionDotEnabledState.value || PermissionDotPreviewBus.active.value) &&
            permissionDotPositionState.value == PermissionDotPosition.RIGHT

    /** Whether the permission dots are showing, as [DynamicIsland] draws them, on the pill's left. */
    private fun permissionDotsOnLeft(): Boolean =
        (permissionDotEnabledState.value || PermissionDotPreviewBus.active.value) &&
            permissionDotPositionState.value == PermissionDotPosition.LEFT

    /**
     * How much width the collapsed pill gives up to the bubble beside it — the bubble's diameter (the
     * pill's own height, so it reads as a circle of the same scale) plus the gap. The pair keeps the
     * normal cutout's total width rather than growing past it, so the overlay window never has to
     * change size for a split: nothing to re-centre, and the pill can't slide off the camera.
     *
     * Mirrors what [DynamicIsland] draws, so the touchable region tracks the shrunken pill.
     */
    private fun satelliteSplitDp(): Int {
        if (satelliteEvent.value == null) {
            return 0
        }
        if (expanded) {
            return 0
        }
        if (currentEvent.value?.call != null) {
            return 0
        }
        // The tiny cutout has no width to give away.
        if (isTinyTile()) {
            return 0
        }
        if (isLandscapeSplitSuppressed()) {
            return 0
        }
        return layoutState.value.collapsed.heightDp + SATELLITE_GAP_DP
    }

    /** Which way the pill's centre steps to make room: away from the side the bubble takes. */
    private fun satelliteShiftPx(splitPx: Int): Int =
        if (behaviourState.value.satellitePosition == SatellitePosition.LEFT) splitPx / 2 else -splitPx / 2

    /** The split is portrait-only for now: landscape has its own camera-anchored geometry. */
    private fun isLandscapeSplitSuppressed(): Boolean =
        orientationState.value == Configuration.ORIENTATION_LANDSCAPE

    /**
     * Whether the pill is wide enough to give a bubble's worth of width away and still be a pill.
     * Derived from the real geometry rather than a hard-coded width percentage, so a user on a narrow
     * cutout loses the bubble exactly when the split would start to look degenerate. Two floors: what
     * it gives up (or the remainder stops reaching across the camera hole) and twice its own height
     * (or the "pill" collapses towards a circle of its own).
     */
    private fun satelliteFitsWidth(): Boolean {
        val collapsed = layoutState.value.collapsed
        val splitDp = collapsed.heightDp + SATELLITE_GAP_DP
        val pillDp = displayWidthDp.value * (collapsed.widthPercent / 100f) - splitDp
        return pillDp >= splitDp && pillDp >= collapsed.heightDp * 2
    }

    /**
     * Whether [displaced] may be parked in the bubble as [incoming] takes the pill. Every
     * suppression lives here so the rule set is in one place: a call owns the whole cutout and must
     * never be demoted, and the same notification must never occupy both slots.
     */
    private fun satelliteAllowed(displaced: IslandEvent, incoming: IslandEvent): Boolean {
        if (isSamsungStyle) {
            return false
        }
        if (!behaviourState.value.splitIslandEnabled) {
            return false
        }
        // A notch is one shape cut out of the screen edge; a second bubble floating beside it reads
        // as a stray dot rather than as part of it, so the setting is locked off in the UI too.
        if (layoutState.value.collapsed.isNotch) {
            return false
        }
        if (isLandscapeSplitSuppressed()) {
            return false
        }
        if (displaced.call != null || incoming.call != null) {
            return false
        }
        if (isTinyTile(displaced) || isTinyTile(incoming)) {
            return false
        }
        if (isTwoRowCall()) {
            return false
        }
        val key = displaced.notificationKey
        if (key != null && key == incoming.notificationKey) {
            return false
        }
        if (displaced.id == incoming.id) {
            return false
        }
        if (!satelliteFitsWidth()) {
            return false
        }
        return true
    }

    /**
     * Whether both events are the same live tile. A tile is a singleton — one media session, one
     * timer, one call — so a signal for one that is already up restates it rather than
     * arriving as a second event to park beside itself. Compared on which tile field is set rather
     * than on ids or notification keys: every resolve mints a fresh id, and the music and timer tiles
     * deliberately carry no notification key, so neither of those catches a repeat.
     */
    private fun isSameTile(a: IslandEvent, b: IslandEvent): Boolean =
        (a.media != null && b.media != null) ||
            (a.timer != null && b.timer != null) ||
            (a.call != null && b.call != null) ||
            (a.navigation != null && b.navigation != null)

    /**
     * Parks [displaced] in the bubble as [incoming] takes the pill, leaves the bubble untouched when
     * the two are the same tile, and clears it when the hand-off isn't allowed for any other reason.
     * A pinned live tile arrives with a null [deadlineMs] and so persists for as long as its bus says
     * it is live; a transient keeps the deadline it already had.
     */
    private fun demoteToSatellite(displaced: IslandEvent?, incoming: IslandEvent, deadlineMs: Long?) {
        // The same live tile restating itself (metadata arriving late, a track change, a timer
        // re-post) just replaces the pill: one tile must never hold both slots at once. The bubble is
        // left as it is rather than cleared — whatever is parked there is an unrelated event, and this
        // hand-off doesn't concern it.
        if (displaced != null && isSameTile(displaced, incoming)) {
            return
        }
        // A live tile owns the bubble for as long as it is live, so a pinned notification being
        // displaced does not evict it: the old one is dropped instead.
        if (displaced != null && displaced.pinned && isLiveTileEvent(satelliteEvent.value)) {
            return
        }
        if (displaced == null || !satelliteAllowed(displaced, incoming)) {
            clearSatellite()
            return
        }
        parkInSatellite(displaced, deadlineMs, currentSystemEventType)
        syncWindowSize()
    }

    /**
     * Puts [event] in the bubble with [deadlineMs] as its own expiry, arming the job that empties the
     * bubble when it comes due. A null deadline is a pinned live tile: no timer, it leaves when its
     * bus says so.
     */
    private fun parkInSatellite(
        event: IslandEvent,
        deadlineMs: Long?,
        systemEventType: SystemEventType? = null,
    ) {
        satelliteDismissJob?.cancel()
        satelliteEvent.value = event
        satelliteSystemEventType = systemEventType
        satelliteDeadlineMs = deadlineMs
        if (deadlineMs != null) {
            satelliteDismissJob = scope.launch {
                val remaining = deadlineMs - System.currentTimeMillis()
                if (remaining > 0) {
                    delay(remaining)
                }
                if (satelliteEvent.value?.id == event.id) {
                    clearSatellite()
                }
            }
        }
    }

    /** Arms the pill's auto-dismiss for an already-known [deadlineMs], or pins it when that is null. */
    private fun armPillDismiss(deadlineMs: Long?) {
        dismissJob?.cancel()
        currentDeadlineMs = deadlineMs
        if (deadlineMs == null) {
            return
        }
        dismissJob = scope.launch {
            val remaining = deadlineMs - System.currentTimeMillis()
            if (remaining > 0) {
                delay(remaining)
            }
            dismissIsland()
        }
    }

    /** Empties the bubble and stops whatever was going to empty it. */
    private fun clearSatellite() {
        satelliteDismissJob?.cancel()
        satelliteDismissJob = null
        satelliteDeadlineMs = null
        satelliteSystemEventType = null
        if (satelliteEvent.value != null) {
            satelliteEvent.value = null
            syncWindowSize()
        }
    }

    /**
     * Drops a parked live tile from the bubble once its own bus stops reporting it live - the bubble
     * has no timer of its own in that case, so without this the tile would sit there for good.
     */
    private fun pruneSatellite() {
        val bubble = satelliteEvent.value ?: return
        val stale = when {
            bubble.media != null -> !musicPlaying
            bubble.call != null -> !callActive
            bubble.timer != null -> !timerActive
            else -> false
        }
        if (stale) {
            clearSatellite()
        }
    }

    /**
     * Moves whatever is in the bubble into the pill, always collapsed, and reports whether it did.
     *
     * The pill being replaced may have been expanded — the user swiping an open notification away is
     * the common case — and the promoted event must not inherit that. It is a normal cutout: a
     * notification or a dynamic tile, either way collapsed. Left to the new event's id alone the
     * composable can carry the open state over, so the collapse is asked for explicitly.
     *
     * A transient carries its own remaining time across rather than getting a fresh lease, and one
     * whose time already ran out while it sat in the bubble is dropped instead of being promoted for
     * a frame. A live tile has no deadline and stays pinned.
     */
    private fun promoteSatelliteCollapsed(): Boolean {
        restoreSlotsOnCollapse = false
        val bubble = satelliteEvent.value ?: return false
        val deadline = satelliteDeadlineMs
        val bubbleSystemEventType = satelliteSystemEventType
        val expired = deadline != null && deadline <= System.currentTimeMillis()
        clearSatellite()
        if (expired) {
            return false
        }
        forcedExpanded.value = null
        expanded = false
        currentSystemEventType = bubbleSystemEventType
        currentEvent.value = bubble.copy(initiallyExpanded = false)
        currentDeadlineMs = deadline
        collapseTrigger.value = System.currentTimeMillis()
        if (deadline != null) {
            dismissJob = scope.launch {
                val remaining = deadline - System.currentTimeMillis()
                if (remaining > 0) {
                    delay(remaining)
                }
                dismissIsland()
            }
        }
        syncWindowSize()
        return true
    }

    /**
     * Opens the bubble's event on tap, since the tap is a request to read the thing rather than to
     * reorder the island.
     *
     * The two slots are swapped for the duration rather than the tapped event merely being drawn
     * expanded, so every action, reply and dismiss inside the expanded cutout acts on a real
     * [currentEvent] and there is no second notion of "which event is open". The bubble is hidden
     * while expanded, so the swap is never seen, and [restoreSlots] puts both back on collapse —
     * from the user's side neither one ever moved, and neither is lost.
     *
     * In Apple mode the engine owns both slots, so it is asked to expand the bubble's activity instead.
     */
    private fun onSatellitePromote() {
        val bubble = satelliteEvent.value ?: return
        // An app the user set to "Normal only" has no expanded state to open, so a tap opens the app
        // instead, exactly as it would on the pill, and the island is left alone.
        if (bubble.normalOnly) {
            bubble.contentIntent?.let { sendPendingIntent(it) }
            return
        }
        if (isAppleMode) {
            appleState.activities.values.firstOrNull { it.event.id == bubble.id }
                ?.let { dispatchApple(AppleEngineEvent.Expand(it.id, SystemClock.elapsedRealtime())) }
            return
        }
        val bubbleDeadline = satelliteDeadlineMs
        val bubbleSystemEventType = satelliteSystemEventType
        val pill = currentEvent.value
        val pillDeadline = currentDeadlineMs
        val pillSystemEventType = currentSystemEventType
        satelliteDismissJob?.cancel()
        satelliteEvent.value = null
        satelliteSystemEventType = null
        satelliteDeadlineMs = null
        forcedExpanded.value = null
        currentSystemEventType = null
        expanded = true
        currentEvent.value = bubble.copy(initiallyExpanded = true)
        armPillDismiss(bubbleDeadline)
        if (pill != null && satelliteAllowed(pill, bubble)) {
            parkInSatellite(pill.copy(initiallyExpanded = false), pillDeadline, pillSystemEventType)
            restoreSlotsOnCollapse = true
        }
        currentSystemEventType = bubbleSystemEventType
        syncWindowSize()
    }

    /** True while Samsung Now Bar concentric side arcs are visible (multi-activity stack or single-activity decorative mode). */
    private fun samsungShowsSideArcs(expanded: Boolean): Boolean {
        if (!isSamsungStyle || expanded) {
            return false
        }
        val hasRealSiblingArc = !previewPinned && (samsungStack.value.hasLeftArc || samsungStack.value.hasRightArc)
        val hasDecorativeArc = appearanceState.value.samsungAlwaysShowSideArcs && currentEvent.value != null
        return hasRealSiblingArc || hasDecorativeArc
    }

    /** Cancels all per-slot Samsung carousel timers and empties the stack. */
    private fun clearSamsungStack() {
        samsungExpiryJobs.values.forEach { it.cancel() }
        samsungExpiryJobs.clear()
        samsungStack.value = SamsungStackState()
    }

    /**
     * Populates [samsungStack] from whichever live activities are already active when the user
     * switches into [IslandStyle.SAMSUNG_NOW_BAR] or resumes from lock/landscape hide.
     */
    private fun seedSamsungStack() {
        clearSamsungStack()
        if (previewPinned) {
            return
        }
        var state = SamsungStackState()
        val liveTiles = buildList {
            if (callActive && !phoneAppHidden) {
                lastCallEvent?.let { add(SLOT_CALL to it) }
            }
            if (navigationActive && !navigationAppHidden && behaviourState.value.amapNavigationEnabled) {
                lastNavigationEvent?.let { add(SLOT_NAVIGATION to it) }
            }
            if (timerActive) {
                lastTimerEvent?.let { add(SLOT_TIMER to it) }
            }
            if (musicPlaying && !playerAppHidden) {
                lastMusicEvent?.let { add(SLOT_MUSIC to it) }
            }
            persistentEvent?.let { add(SLOT_PERSISTENT to it) }
        }
        for ((slot, ev) in liveTiles) {
            state = state.upsert(SamsungStackEntry(slotKey = slot, event = ev, deadlineMs = null), focusNew = true)
        }
        satelliteEvent.value?.let { sat ->
            val key = samsungSlotKey(sat, satelliteSystemEventType, isPersistent = sat.id == persistentEvent?.id)
            state = state.upsert(
                SamsungStackEntry(key, sat, satelliteDeadlineMs, satelliteSystemEventType),
                focusNew = false,
            )
            scheduleSamsungExpiry(key, satelliteDeadlineMs)
        }
        currentEvent.value?.let { cur ->
            val key = samsungSlotKey(cur, currentSystemEventType, isPersistent = cur.id == persistentEvent?.id)
            state = state.upsert(
                SamsungStackEntry(key, cur, currentDeadlineMs, currentSystemEventType),
                focusNew = true,
                focusUpdated = true,
            )
            scheduleSamsungExpiry(key, currentDeadlineMs)
        }
        samsungStack.value = state
    }

    /** Upserts [entry] into [samsungStack] and maintains its independent expiry timer (if transient). */
    private fun upsertSamsungEntry(
        entry: SamsungStackEntry,
        focusNew: Boolean = true,
        focusUpdated: Boolean = false,
    ) {
        samsungStack.value = samsungStack.value.upsert(entry, focusNew = focusNew, focusUpdated = focusUpdated)
        scheduleSamsungExpiry(entry.slotKey, entry.deadlineMs)
    }

    /** Arms or cancels the per-slot auto-expiry timer for [slotKey] inside [samsungStack]. */
    private fun scheduleSamsungExpiry(slotKey: String, deadlineMs: Long?) {
        samsungExpiryJobs.remove(slotKey)?.cancel()
        if (deadlineMs == null) {
            return
        }
        samsungExpiryJobs[slotKey] = scope.launch {
            val remaining = deadlineMs - System.currentTimeMillis()
            if (remaining > 0) {
                delay(remaining)
            }
            samsungExpiryJobs.remove(slotKey)
            removeSamsungSlot(slotKey)
        }
    }

    /** Removes [slotKey] from [samsungStack] and promotes an adjacent sibling if the active card left. */
    private fun removeSamsungSlot(slotKey: String) {
        samsungExpiryJobs.remove(slotKey)?.cancel()
        val before = samsungStack.value
        val after = before.removeBySlot(slotKey)
        if (after == before) {
            return
        }
        val activeChanged = before.activeEntry?.slotKey != after.activeEntry?.slotKey
        samsungStack.value = after
        if (!previewPinned && !overlayHidden && isSamsungStyle) {
            if (activeChanged) {
                syncActiveFromSamsungStack(collapse = true)
            } else {
                syncWindowSize()
            }
        }
    }

    /** Mirrors [samsungStack]'s currently focused entry onto [currentEvent]. */
    private fun syncActiveFromSamsungStack(collapse: Boolean = false) {
        val active = samsungStack.value.activeEntry
        dismissJob?.cancel()
        if (active == null) {
            currentSystemEventType = null
            currentDeadlineMs = null
            forcedExpanded.value = null
            expanded = false
            currentEvent.value = null
            syncWindowSize()
            return
        }
        currentSystemEventType = active.systemEventType
        currentDeadlineMs = active.deadlineMs
        if (collapse) {
            forcedExpanded.value = null
            expanded = false
            collapseTrigger.value = System.currentTimeMillis()
        }
        currentEvent.value = if (collapse) active.event.copy(initiallyExpanded = false) else active.event
        syncWindowSize()
    }

    /** Switches horizontally to the previous (`-1`) or next (`+1`) live activity in the Samsung stack. */
    private fun onSamsungStackStep(delta: Int) {
        if (!isSamsungStyle || previewPinned) {
            return
        }
        if (isAppleMode) {
            val vm = appleState.toViewModel(SystemClock.elapsedRealtime())
            if (vm.orderedActivities.size <= 1) {
                return
            }
            val target = (appleCarouselOffset + delta).coerceIn(0, vm.orderedActivities.lastIndex)
            if (target == appleCarouselOffset) {
                return
            }
            appleCarouselOffset = target
            applyAppleViewModel(collapse = true)
            return
        }
        val next = samsungStack.value.moveBy(delta)
        if (next == samsungStack.value) {
            return
        }
        samsungStack.value = next
        syncActiveFromSamsungStack(collapse = true)
    }

    /**
     * Activates the Apple Dynamic Island behaviour engine and turns off Legacy scheduling/timers.
     * Resyncs from all currently live platform sources (Call, Amap Navigation, Timer, Music).
     */
    private fun enterAppleBehaviourMode() {
        dismissJob?.cancel()
        clearSatellite()
        clearSamsungStack()
        appleTickJob?.cancel()
        appleActiveIds.clear()
        clearAppleDismissedKeys()
        appleCarouselOffset = 0
        val now = SystemClock.elapsedRealtime()
        val liveSnapshot = buildList {
            if (callActive && !phoneAppHidden && lastCallEvent != null) {
                val id = mintAppleId(SLOT_CALL)
                add(
                    AppleActivityRecord(
                        id = id,
                        source = lastCallEvent!!.packageName ?: SLOT_CALL,
                        kind = AppleActivityKind.CALL,
                        lifecycle = AppleActivityLifecycle.ACTIVE,
                        title = lastCallEvent!!.label,
                        startedAt = now,
                        updatedAt = now,
                        revision = ++appleRevisionCounter,
                        urgent = true,
                        event = lastCallEvent!!.copy(initiallyExpanded = false),
                    ),
                )
            }
            if (navigationActive && !navigationAppHidden && behaviourState.value.amapNavigationEnabled && lastNavigationEvent != null) {
                val id = mintAppleId(SLOT_NAVIGATION)
                add(
                    AppleActivityRecord(
                        id = id,
                        source = lastNavigationEvent!!.packageName ?: SLOT_NAVIGATION,
                        kind = AppleActivityKind.NAVIGATION,
                        lifecycle = AppleActivityLifecycle.ACTIVE,
                        title = lastNavigationEvent!!.label,
                        subtitle = lastNavigationEvent!!.detail,
                        startedAt = now + 1L,
                        updatedAt = now + 1L,
                        revision = ++appleRevisionCounter,
                        event = lastNavigationEvent!!.copy(initiallyExpanded = false),
                    ),
                )
            }
            if (timerActive && lastTimerEvent != null) {
                val id = mintAppleId(SLOT_TIMER)
                add(
                    AppleActivityRecord(
                        id = id,
                        source = lastTimerEvent!!.packageName ?: SLOT_TIMER,
                        kind = AppleActivityKind.TIMER,
                        lifecycle = AppleActivityLifecycle.ACTIVE,
                        title = lastTimerEvent!!.label,
                        startedAt = now + 2L,
                        updatedAt = now + 2L,
                        revision = ++appleRevisionCounter,
                        event = lastTimerEvent!!.copy(initiallyExpanded = false),
                    ),
                )
            }
            if (lastMusicEvent != null && !playerAppHidden && (musicPlaying || NowPlayingBus.state.value != null)) {
                val id = mintAppleId(SLOT_MUSIC)
                add(
                    AppleActivityRecord(
                        id = id,
                        source = lastMusicEvent!!.packageName ?: SLOT_MUSIC,
                        kind = AppleActivityKind.MEDIA,
                        lifecycle = if (musicPlaying) AppleActivityLifecycle.ACTIVE else AppleActivityLifecycle.PAUSED,
                        title = lastMusicEvent!!.label,
                        subtitle = lastMusicEvent!!.detail,
                        startedAt = now + 3L,
                        updatedAt = now + 3L,
                        revision = ++appleRevisionCounter,
                        event = lastMusicEvent!!.copy(initiallyExpanded = false),
                    ),
                )
            }
        }
        appleState = AppleIslandState(
            config = AppleIslandConfig(
                longPressExpandMs = behaviourState.value.appleLongPressMs.toLong(),
                primaryDebounceMs = behaviourState.value.applePrimaryDebounceMs.toLong(),
            ),
            hidden = overlayHidden,
        )
        dispatchApple(AppleEngineEvent.Resync(liveSnapshot, now))
    }

    /** Turns off the Apple Dynamic Island engine cleanly and restores Legacy behaviour. */
    private fun exitAppleBehaviourMode() {
        appleTickJob?.cancel()
        appleTickJob = null
        appleActiveIds.clear()
        clearAppleDismissedKeys()
        appleCarouselOffset = 0
        appleState = AppleIslandState()
        clearSatellite()
        if (isSamsungStyle && !previewPinned) {
            seedSamsungStack()
            syncActiveFromSamsungStack(collapse = true)
        } else if (!previewPinned) {
            restoreActiveState()
            syncWindowSize()
        }
    }

    /** Clears all user-dismissed Apple mode live-activity keys. */
    private fun clearAppleDismissedKeys() {
        appleDismissedMusicKey = null
        appleDismissedCallKey = null
        appleDismissedTimerKey = null
        appleDismissedNavigationKey = null
        appleDismissedProgressKeys.clear()
    }

    /** Builds a stable identity key for the current music track so a dismissed track stays dismissed until changed. */
    private fun currentMusicDismissKey(event: IslandEvent? = lastMusicEvent): String? {
        val nowPlaying = NowPlayingBus.state.value
        if (nowPlaying != null) {
            return "${nowPlaying.packageName}|${nowPlaying.title}|${nowPlaying.artist.orEmpty()}"
        }
        return event?.let { "${it.packageName.orEmpty()}|${it.label}|${it.detail.orEmpty()}" }
    }

    /** Returns true when the current music track was explicitly dismissed by the user in Apple mode. */
    private fun isAppleMusicDismissed(event: IslandEvent? = lastMusicEvent): Boolean =
        appleDismissedMusicKey != null && currentMusicDismissKey(event) == appleDismissedMusicKey

    /** Remembers which live activity the user explicitly dismissed so periodic bus refreshes do not resurrect it. */
    private fun recordAppleDismissedActivity(vm: AppleIslandViewModel, targetId: String?) {
        if (targetId == null) {
            return
        }
        val record = vm.expanded?.takeIf { it.id == targetId }
            ?: vm.orderedActivities.firstOrNull { it.id == targetId }
            ?: return
        when (record.kind) {
            AppleActivityKind.MEDIA -> appleDismissedMusicKey = currentMusicDismissKey(record.event)
            AppleActivityKind.CALL -> appleDismissedCallKey = OnCallBus.state.value?.let { "${it.packageName}|${it.callerLabel}" } ?: SLOT_CALL
            AppleActivityKind.TIMER -> appleDismissedTimerKey = "${record.event.packageName.orEmpty()}|${RunningTimerBus.state.value?.label ?: record.event.label}"
            AppleActivityKind.NAVIGATION -> appleDismissedNavigationKey = ActiveNavigationBus.state.value?.notificationKey ?: SLOT_NAVIGATION
            AppleActivityKind.PROGRESS -> {
                appleActiveIds.entries.firstOrNull { it.value == targetId }?.key?.let(appleDismissedProgressKeys::add)
            }
            else -> Unit
        }
    }

    /** Allocates a unique monotonic session ID for [slotKey] inside [AppleIslandReducer]. */
    private fun mintAppleId(slotKey: String): String {
        val id = "$slotKey#${++appleSessionCounter}"
        appleActiveIds[slotKey] = id
        return id
    }

    /** Upserts a live activity for [slotKey] into [AppleIslandReducer]. */
    private fun upsertAppleLive(
        slotKey: String,
        kind: AppleActivityKind,
        lifecycle: AppleActivityLifecycle,
        event: IslandEvent,
        urgent: Boolean = false,
        expiresAt: Long? = null,
    ) {
        val now = SystemClock.elapsedRealtime()
        val id = appleActiveIds[slotKey] ?: mintAppleId(slotKey)
        val record = AppleActivityRecord(
            id = id,
            source = event.packageName ?: slotKey,
            kind = kind,
            lifecycle = lifecycle,
            title = event.label,
            subtitle = event.detail,
            startedAt = now,
            updatedAt = now,
            revision = ++appleRevisionCounter,
            expiresAt = expiresAt,
            urgent = urgent,
            event = event.copy(initiallyExpanded = false),
        )
        dispatchApple(AppleEngineEvent.Upsert(record, now))
    }

    /** Ends the active Apple engine session currently bound to [slotKey], if any. */
    private fun endAppleSlot(slotKey: String) {
        val id = appleActiveIds.remove(slotKey) ?: return
        val now = SystemClock.elapsedRealtime()
        dispatchApple(AppleEngineEvent.End(id = id, revision = ++appleRevisionCounter, nowMs = now))
    }

    /** Runs [engineEvent] through [AppleIslandReducer], projects the result onto the overlay, and arms the next tick. */
    private fun dispatchApple(engineEvent: AppleEngineEvent, collapseOnChange: Boolean = false) {
        val prevPresentation = appleState.toViewModel(SystemClock.elapsedRealtime()).presentation
        appleState = AppleIslandReducer.reduce(appleState, engineEvent)
        val now = SystemClock.elapsedRealtime()
        val nextVm = appleState.toViewModel(now)
        if (nextVm.orderedActivities.isEmpty()) {
            appleCarouselOffset = 0
        } else {
            appleCarouselOffset = appleCarouselOffset.coerceIn(0, nextVm.orderedActivities.lastIndex)
        }
        if (!previewPinned && !overlayHidden && isAppleMode) {
            val collapse = collapseOnChange ||
                (prevPresentation == AppleIslandPresentation.EXPANDED && nextVm.presentation != AppleIslandPresentation.EXPANDED)
            applyAppleViewModel(collapse = collapse)
        }
        scheduleAppleNextTick(now)
    }

    /** Schedules a single wake-up tick for the earliest pending transient expiry, cooldown end, or activity timeout. */
    private fun scheduleAppleNextTick(nowMs: Long) {
        appleTickJob?.cancel()
        appleTickJob = null
        if (!isAppleMode) {
            return
        }
        val transientExpanded = appleState.activeTransient != null &&
            appleState.expandedId == appleState.activeTransient?.id
        val wakePoints = buildList {
            if (!transientExpanded && appleState.activeTransient != null && appleState.activeTransientEndMs > nowMs) {
                add(appleState.activeTransientEndMs)
            }
            if (appleState.transientCooldownUntilMs > nowMs && appleState.transientQueue.isNotEmpty()) {
                add(appleState.transientCooldownUntilMs)
            }
            appleState.activities.values.mapNotNull { it.expiresAt }.filter { it > nowMs }.forEach(::add)
        }
        val nextWake = wakePoints.minOrNull() ?: return
        val delayMs = (nextWake - nowMs).coerceAtLeast(16L)
        appleTickJob = scope.launch {
            delay(delayMs)
            dispatchApple(AppleEngineEvent.Tick(SystemClock.elapsedRealtime()))
        }
    }

    /** Projects [appleState] onto the overlay UI without altering the user's chosen Appearance. */
    private fun applyAppleViewModel(collapse: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        val vm = appleState.toViewModel(now)
        dismissJob?.cancel()
        when (vm.presentation) {
            AppleIslandPresentation.HIDDEN, AppleIslandPresentation.IDLE -> {
                clearSatellite()
                samsungStack.value = SamsungStackState()
                forcedExpanded.value = null
                expanded = false
                if (collapse) {
                    collapseTrigger.value = System.currentTimeMillis()
                }
                currentEvent.value = null
                syncWindowSize()
            }
            AppleIslandPresentation.EXPANDED -> {
                clearSatellite()
                val target = vm.expanded?.event ?: vm.expandedTransient?.event
                forcedExpanded.value = null
                expanded = true
                // The composable's open state restarts with each event id, so it has to start open here
                currentEvent.value = target?.copy(initiallyExpanded = true)
                syncWindowSize()
            }
            AppleIslandPresentation.TRANSIENT -> {
                clearSatellite()
                samsungStack.value = SamsungStackState()
                forcedExpanded.value = null
                expanded = false
                if (collapse) {
                    collapseTrigger.value = System.currentTimeMillis()
                }
                currentEvent.value = vm.transient?.event?.copy(initiallyExpanded = false)
                syncWindowSize()
            }
            AppleIslandPresentation.COMPACT, AppleIslandPresentation.MINIMAL -> {
                val ordered = vm.orderedActivities
                val focusedIdx = appleCarouselOffset.coerceIn(0, (ordered.size - 1).coerceAtLeast(0))
                val shown = ordered.getOrNull(focusedIdx)?.event ?: vm.primary?.event
                if (isSamsungStyle) {
                    clearSatellite()
                    samsungStack.value = SamsungStackState(
                        entries = ordered.map { rec ->
                            SamsungStackEntry(slotKey = rec.id, event = rec.event, deadlineMs = null)
                        },
                        activeIndex = focusedIdx,
                    )
                } else {
                    samsungStack.value = SamsungStackState()
                    val sec = vm.secondary?.event
                    if (vm.presentation == AppleIslandPresentation.MINIMAL && sec != null && shown != null &&
                        satelliteFitsWidth() && !layoutState.value.collapsed.isNotch && !isLandscapeSplitSuppressed() &&
                        shown.call == null && sec.call == null
                    ) {
                        parkInSatellite(sec, deadlineMs = null)
                    } else {
                        clearSatellite()
                    }
                }
                forcedExpanded.value = null
                expanded = false
                if (collapse) {
                    collapseTrigger.value = System.currentTimeMillis()
                }
                currentEvent.value = shown?.copy(initiallyExpanded = false)
                syncWindowSize()
            }
        }
    }

    /** Routes a resolved [CutoutSignal] strictly through [AppleIslandReducer] when Apple mode is active. */
    private fun handleAppleSignal(signal: CutoutSignal, resolvedEvent: IslandEvent) {
        val now = SystemClock.elapsedRealtime()
        when (signal) {
            is CutoutSignal.Call -> {
                callActive = true
                lastCallEvent = resolvedEvent
                val callKey = "${signal.packageName}|${resolvedEvent.label}"
                if (appleDismissedCallKey != callKey) {
                    appleDismissedCallKey = null
                }
                if (shouldHideForPhoneApp() || appleDismissedCallKey != null) {
                    phoneAppHidden = shouldHideForPhoneApp()
                    endAppleSlot(SLOT_CALL)
                } else {
                    phoneAppHidden = false
                    appleCarouselOffset = 0
                    upsertAppleLive(
                        slotKey = SLOT_CALL,
                        kind = AppleActivityKind.CALL,
                        lifecycle = AppleActivityLifecycle.ACTIVE,
                        event = resolvedEvent,
                        urgent = true,
                    )
                }
            }
            is CutoutSignal.Navigation -> {
                if (!behaviourState.value.amapNavigationEnabled) {
                    return
                }
                navigationActive = true
                lastNavigationEvent = resolvedEvent
                if (signal.key != null && appleDismissedNavigationKey != signal.key) {
                    appleDismissedNavigationKey = null
                }
                if (shouldHideForNavigationApp() || appleDismissedNavigationKey != null) {
                    navigationAppHidden = shouldHideForNavigationApp()
                    endAppleSlot(SLOT_NAVIGATION)
                } else {
                    navigationAppHidden = false
                    appleCarouselOffset = 0
                    upsertAppleLive(
                        slotKey = SLOT_NAVIGATION,
                        kind = AppleActivityKind.NAVIGATION,
                        lifecycle = AppleActivityLifecycle.ACTIVE,
                        event = resolvedEvent,
                    )
                }
            }
            is CutoutSignal.Timer -> {
                timerActive = true
                lastTimerEvent = resolvedEvent
                val timerKey = "${signal.packageName}|${resolvedEvent.label}"
                if (appleDismissedTimerKey != timerKey) {
                    appleDismissedTimerKey = null
                }
                if (appleDismissedTimerKey != null) {
                    return
                }
                upsertAppleLive(
                    slotKey = SLOT_TIMER,
                    kind = AppleActivityKind.TIMER,
                    lifecycle = AppleActivityLifecycle.ACTIVE,
                    event = resolvedEvent,
                )
            }
            is CutoutSignal.Music -> {
                musicPlaying = true
                lastMusicEvent = resolvedEvent
                if (currentMusicDismissKey(resolvedEvent) != appleDismissedMusicKey) {
                    appleDismissedMusicKey = null
                }
                if (shouldHideForPlayerApp() || isAppleMusicDismissed(resolvedEvent)) {
                    playerAppHidden = shouldHideForPlayerApp()
                    endAppleSlot(SLOT_MUSIC)
                } else {
                    playerAppHidden = false
                    upsertAppleLive(
                        slotKey = SLOT_MUSIC,
                        kind = AppleActivityKind.MEDIA,
                        lifecycle = AppleActivityLifecycle.ACTIVE,
                        event = resolvedEvent,
                    )
                }
            }
            is CutoutSignal.Notification -> {
                if (signal.progressData != null) {
                    val slot = "prog:${signal.key ?: signal.packageName}"
                    if (signal.progressData.isComplete) {
                        appleDismissedProgressKeys.remove(slot)
                        endAppleSlot(slot)
                        dispatchApple(
                            AppleEngineEvent.Transient(
                                alert = AppleTransientAlert(
                                    id = "done:${resolvedEvent.id}",
                                    dedupKey = slot,
                                    priority = 20,
                                    durationMs = appleState.config.transientDurationMs,
                                    createdAt = now,
                                    event = resolvedEvent,
                                ),
                                nowMs = now,
                            ),
                        )
                    } else if (slot !in appleDismissedProgressKeys) {
                        upsertAppleLive(
                            slotKey = slot,
                            kind = AppleActivityKind.PROGRESS,
                            lifecycle = AppleActivityLifecycle.ACTIVE,
                            event = resolvedEvent,
                            expiresAt = now + 60_000L,
                        )
                    }
                } else {
                    val dedup = signal.key ?: "${signal.packageName}:${signal.title.orEmpty()}"
                    val notificationDurationMs = (behaviourState.value.normalDurationSeconds * 1_000L)
                        .coerceAtLeast(appleState.config.transientDurationMs)
                    dispatchApple(
                        AppleEngineEvent.Transient(
                            alert = AppleTransientAlert(
                                id = "notif:${resolvedEvent.id}",
                                dedupKey = dedup,
                                priority = 10,
                                durationMs = notificationDurationMs,
                                createdAt = now,
                                event = resolvedEvent,
                            ),
                            nowMs = now,
                        ),
                    )
                }
            }
            is CutoutSignal.System -> {
                if (signal.type == SystemEventType.DEVICE_LOCKED) {
                    isDeviceLocked = true
                    lastLockEvent = resolvedEvent
                } else if (signal.type == SystemEventType.DEVICE_UNLOCKED) {
                    isDeviceLocked = false
                    lastLockEvent = null
                }
                dispatchApple(
                    AppleEngineEvent.Transient(
                        alert = AppleTransientAlert(
                            id = "sys:${resolvedEvent.id}",
                            dedupKey = "sys:${signal.type.stateFamily}",
                            priority = 15,
                            durationMs = appleState.config.transientDurationMs,
                            createdAt = now,
                            event = resolvedEvent,
                        ),
                        nowMs = now,
                    ),
                )
            }
            is CutoutSignal.SystemEnded -> Unit
        }
    }

    /**
     * Undoes the swap [onSatellitePromote] made: the event that was expanded goes back to the bubble,
     * the one it displaced back to the pill, each keeping the deadline it still had.
     */
    private fun restoreSlots() {
        val opened = currentEvent.value
        val parked = satelliteEvent.value
        if (opened == null || parked == null) {
            return
        }
        val openedDeadline = currentDeadlineMs
        val parkedDeadline = satelliteDeadlineMs
        val openedSystemEventType = currentSystemEventType
        val parkedSystemEventType = satelliteSystemEventType
        satelliteDismissJob?.cancel()
        satelliteEvent.value = null
        satelliteSystemEventType = null
        satelliteDeadlineMs = null
        forcedExpanded.value = null
        expanded = false
        currentSystemEventType = parkedSystemEventType
        currentEvent.value = parked.copy(initiallyExpanded = false)
        armPillDismiss(parkedDeadline)
        parkInSatellite(opened.copy(initiallyExpanded = false), openedDeadline, openedSystemEventType)
        collapseTrigger.value = System.currentTimeMillis()
        syncWindowSize()
    }

    /**
     * The dimensions the island is actually drawn at right now: the expanded state when expanded, the
     * bigger call cutout when the shown event is a phone call (it has no expanded state), otherwise
     * the normal collapsed pill. Keeps the window height and touchable region in step with what
     * [DynamicIsland] renders.
     */
    private fun effectiveDims(layout: IslandLayout, expanded: Boolean): IslandDimensions {
        val event = currentEvent.value
        return when {
            // The expanded music tile ignores the configured expanded height and sizes itself from
            // its own content, so the window has to follow it rather than the layout.
            expanded && event?.media != null ->
                layout.expanded.copy(heightDp = mediaExpandedBaseHeightDp(layout.expanded.topMarginDp))
            expanded -> layout.expanded
            // "Mini player" / "Mini call" shrink the normal cutout to the tiny pill, so the window
            // and the touchable region have to shrink with it.
            isTinyTile() -> layout.collapsed.asTinyCutout(displayWidthDp.value, cameraRightEdgeDp.value)
            event?.call != null -> {
                val incoming = OnCallBus.state.value?.ongoing == false
                if (isTwoRowCall()) {
                    // The two-row incoming layout starts from the expanded cutout (grown by the button
                    // row via currentHeightBonusDp).
                    layout.expanded
                } else if (isSplitCall()) {
                    // The split connected call keeps the normal pill's height and corners, sized and
                    // placed around the camera hole; its hang-up button lives in a capsule beside it.
                    layout.collapsed.asSplitCallCutout(
                        displayWidthDp = displayWidthDp.value,
                        contentWidthDp = callSplitContentWidthDp(
                            heightDp = layout.collapsed.heightDp,
                            density = density,
                            longClock = callClockCarriesHours(OnCallBus.state.value?.startTimeMs),
                        ),
                        cameraRightEdgeDp = cameraRightEdgeDp.value,
                    )
                } else {
                    // Match the pill's name-driven width so the trailing call button(s) stay tappable:
                    // one for a connected call's hang-up, two for a one-line incoming's decline + answer.
                    val trailingButtons = when {
                        !(event.call.showActions && event.actions.isNotEmpty()) -> 0
                        incoming -> 2
                        else -> 1
                    }
                    layout.collapsed.asCallCutout(
                        callCutoutWidthPercent(event.label, trailingButtons, incoming, displayWidthDp.value, density),
                    )
                }
            }
            currentEvent.value == null && !expanded && behaviourState.value.emptyPillActive &&
                !isStickToCameraLandscape() ->
                emptyPillCutout(layout.collapsed)
            else -> layout.collapsed
        }
    }

    /** Whether the display is landscape with the horizontal mode set to stick the island beside the camera. */
    private fun isStickToCameraLandscape(): Boolean =
        orientationState.value == Configuration.ORIENTATION_LANDSCAPE &&
            behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA

    /**
     * Whether the shown call is drawn split — a narrow pill plus the detached hang-up capsule.
     * Mirrors [usesSplitCallCutout] so the touchable region matches what the island renders.
     */
    private fun isSplitCall(): Boolean = usesSplitCallCutout(
        event = currentEvent.value,
        callOngoing = OnCallBus.state.value?.ongoing == true,
        expanded = expanded,
        tiny = isTinyTile(),
    )

    /**
     * The extra height the currently-drawn state claims below its base dimensions: the expanded island's
     * action row when expanded, or the incoming two-row call layout's button row. Mirrors the height
     * bonus [DynamicIsland] applies, so the window and touchable region stay as tall as what it renders.
     */
    private fun currentHeightBonusDp(expanded: Boolean): Int {
        val event = currentEvent.value
        val topMarginExtra = maxOf(0, layoutState.value.expanded.topMarginDp - IslandDimensions.DEFAULT_TOP_MARGIN_DP)
        return when {
            // The expanded connected call stacks its own two button rows under the caller row.
            expanded && event?.call != null ->
                callExpandedExtraDp(event.call.showActions && event.actions.isNotEmpty())
            // The empty pill's expanded "center" (no event) claims room for its shortcut row.
            expanded && event == null &&
                behaviourState.value.showsWhenEmptyClickAction == EmptyClickAction.OPEN_CENTER ->
                CENTER_SHORTCUTS_EXTRA_DP
            expanded -> {
                val maxCutoutDp = (displayHeightDp * 70 / 100)
                if (appearanceState.value.showFullNotificationText) {
                    maxOf(expandedActionsBonusDp(), maxCutoutDp - layoutState.value.expanded.heightDp)
                } else {
                    expandedActionsBonusDp()
                }
            }
            isTwoRowCall() -> callIncomingExtraDp()
            else -> 0
        }
    }

    /**
     * Whether an event draws the tiny cutout right now — the music "Mini player" or a connected
     * call's "Mini call". Defaults to the shown event; mirrors what [DynamicIsland] renders.
     */
    private fun isTinyTile(event: IslandEvent? = currentEvent.value): Boolean =
        event?.usesTinyCutout(callOngoing = OnCallBus.state.value?.ongoing == true) == true

    /** Whether the shown event is an incoming call rendered in the taller two-row layout. */
    private fun isTwoRowCall(): Boolean {
        val event = currentEvent.value ?: return false
        val call = event.call ?: return false
        val incoming = OnCallBus.state.value?.ongoing == false
        return incoming && call.incomingExpandedLayout && call.showActions && event.actions.isNotEmpty()
    }

    /**
     * The extra height the expanded island claims for its bottom rows, mirroring the composable: the
     * control row, plus the music progress bar when that's shown as a third row of its own.
     */
    private fun expandedActionsBonusDp(): Int {
        val event = currentEvent.value
        val hasActions = behaviourState.value.showActionButtons && event?.actions?.isNotEmpty() == true
        val hasMediaControls = event?.media?.showControls == true
        val hasCallActions = event?.call?.showActions == true && event.actions.isNotEmpty()
        val hasTimerActions = event?.timer?.showActions == true && event.actions.isNotEmpty()
        val controlsExtra =
            if (hasActions || hasMediaControls || hasCallActions || hasTimerActions) {
                expandedActionsExtraDp(appearanceState.value.actionButtonHeightDp)
            } else {
                0
            }
        val progressExtra = if (event?.media?.showProgress == true) expandedMediaProgressExtraDp() else 0
        return controlsExtra + progressExtra
    }

    /** While pinned (settings open), keep a persistent preview matching the tab being edited. */
    private fun observePreviewPin() = scope.launch {
        combine(IslandPreviewBus.active, IslandPreviewBus.expandedPreview, ::Pair)
            .collect { (pinned, expandedTab) ->
                previewPinned = pinned
                previewExpanded = expandedTab
                val isNoExpandLandscape = currentOrientation == Configuration.ORIENTATION_LANDSCAPE &&
                    (behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.NORMAL_ONLY ||
                     behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA)
                val targetExpanded = if (isNoExpandLandscape) false else expandedTab
                if (pinned) {
                    dismissJob?.cancel()
                    forcedExpanded.value = targetExpanded
                    expanded = targetExpanded
                    currentEvent.value = previewEvent
                } else {
                    forcedExpanded.value = if (isNoExpandLandscape) false else null
                    expanded = false
                    if (isAppleMode) {
                        applyAppleViewModel(collapse = true)
                    } else if (isSamsungStyle && samsungStack.value.activeEntry != null) {
                        syncActiveFromSamsungStack(collapse = true)
                    } else {
                        currentEvent.value = null
                    }
                }
                syncTouchable()
                syncWindowSize()
            }
    }

    /**
     * Replaces an existing same-family system event in its current slot without demoting it.
     */
    private fun replaceSystemEventIfNeeded(
        type: SystemEventType,
        event: IslandEvent,
    ): Boolean {
        val transition = replaceSystemEventInSlots(
            slots = SystemEventSlots(
                primary = currentEvent.value,
                primaryType = currentSystemEventType,
                satellite = satelliteEvent.value,
                satelliteType = satelliteSystemEventType,
            ),
            incomingType = type,
            incoming = event,
        )
        if (!transition.handled) {
            return false
        }

        currentEvent.value = transition.slots.primary
        currentSystemEventType = transition.slots.primaryType
        satelliteDismissJob?.cancel()
        satelliteEvent.value = transition.slots.satellite
        satelliteSystemEventType = transition.slots.satelliteType
        satelliteDeadlineMs = if (transition.slots.satelliteType == type) {
            systemEventDeadline(type)
        } else {
            satelliteDeadlineMs
        }
        if (satelliteEvent.value != null && satelliteDeadlineMs != null) {
            val deadline = satelliteDeadlineMs ?: return true
            satelliteDismissJob = scope.launch {
                val remaining = deadline - System.currentTimeMillis()
                if (remaining > 0) {
                    delay(remaining)
                }
                if (satelliteEvent.value?.id == transition.slots.satellite?.id) {
                    clearSatellite()
                }
            }
        }
        scheduleDismiss()
        syncWindowSize()
        return true
    }

    /**
     * Calculates the expiry time for a transient system event, or null for a persistent one, which
     * has no timer and leaves when its state ends.
     */
    private fun systemEventDeadline(type: SystemEventType): Long? {
        if (isPersistentType(type)) {
            return null
        }
        return System.currentTimeMillis() +
            (eventDurations[type] ?: behaviourState.value.normalDurationSeconds) * 1_000L
    }

    /**
     * The single consumer of [IslandEventBus]: turns each signal into a pill or a live tile,
     * honouring the per-event and per-tile switches the user set.
     */
    private fun observeSignals() = scope.launch {
        IslandEventBus.signals.collect { signal ->
            // An end signal only ever ends a persistent event; it has nothing of its own to show
            if (signal is CutoutSignal.SystemEnded) {
                endPersistentEvent(signal.type, incomingTakesOver = false)
                return@collect
            }
            // Must precede the enabled filter below: a switched-off counterpart still ends the state
            if (signal is CutoutSignal.System) {
                endPersistentEvent(
                    signal.type,
                    incomingTakesOver = eventEnabled[signal.type] != false &&
                        behaviourState.value.cutoutEnabled && !overlayHidden,
                )
            }
            // Skip system events the user disabled for the pill.
            if (signal is CutoutSignal.System && eventEnabled[signal.type] == false) {
                return@collect
            }
            // Skip now-playing media when the music tile is turned off.
            if (signal is CutoutSignal.Music && tileEnabled[DynamicTile.MUSIC] == false) {
                return@collect
            }
            // Skip the current call when the phone tile is turned off.
            if (signal is CutoutSignal.Call && tileEnabled[DynamicTile.PHONE] == false) {
                return@collect
            }
            // Skip the running timer when the timer tile is turned off.
            if (signal is CutoutSignal.Timer && tileEnabled[DynamicTile.TIMER] == false) {
                return@collect
            }
            if (signal is CutoutSignal.Navigation && !behaviourState.value.amapNavigationEnabled) {
                return@collect
            }
            // Skip anything posted by an app the user muted on the Apps screen.
            if (signal.sourcePackage() in disabledApps) {
                return@collect
            }
            // Skip silent notifications when configured to ignore them.
            if (signal is CutoutSignal.Notification && behaviourState.value.ignoreSilentNotifications && signal.isSilent) {
                return@collect
            }

            val isNoExpandLandscape = currentOrientation == Configuration.ORIENTATION_LANDSCAPE &&
                (behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.NORMAL_ONLY ||
                 behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA)

            val rawAutoExpand = when (signal) {
                is CutoutSignal.Notification -> behaviourState.value.notificationsAutoExpand
                is CutoutSignal.Music -> musicSettings.expandOnPlay
                // The phone tile has no expanded state — it is shown as one bigger normal cutout.
                is CutoutSignal.Call -> false
                is CutoutSignal.Timer -> false
                is CutoutSignal.Navigation -> false
                is CutoutSignal.System -> false
                is CutoutSignal.SystemEnded -> false
            }
            // "Normal only": this app's pill has no expanded state at all. Suppressing auto-expand
            // here keeps the window from ever being sized for it; the flag carried on the event is
            // what stops a tap toggling it open (and opens the app instead) — see [IslandEvent.normalOnly].
            val normalOnly = signal.sourcePackage() in normalOnlyApps
            val autoExpand = if (isNoExpandLandscape || normalOnly) false else rawAutoExpand

            val resolvedEvent = resolver.resolve(
                signal = signal,
                customIcons = customIcons,
                musicSettings = musicSettings,
                phoneSettings = phoneSettings,
                timerSettings = timerSettings,
                dynamicEventColor = eventDynamicColor,
                dynamicEventColorRole = eventDynamicColorRole,
                dynamicEventColorOpacity = eventDynamicColorOpacity,
                animatedIconEnabled = eventAnimatedIcons,
                animatedIconLoop = eventAnimatedIconLoops,
                eventColorOverrides = eventColors,
                hotspot = hotspotCard,
                appearance = appearanceState.value,
            ).copy(
                initiallyExpanded = autoExpand,
                normalOnly = normalOnly,
                pinned = when (signal) {
                    is CutoutSignal.Notification -> behaviourState.value.pinNotificationsMode.pinsNotifications
                    is CutoutSignal.System -> behaviourState.value.pinNotificationsMode.pinsSystemEvents
                    else -> false
                },
            )

            if (overlayHidden) {
                if (behaviourState.value.cutoutEnabled) {
                    savedEventBeforeHide = resolvedEvent
                    when (signal) {
                        is CutoutSignal.Music -> {
                            musicPlaying = true
                            lastMusicEvent = resolvedEvent
                        }
                        is CutoutSignal.Call -> {
                            callActive = true
                            lastCallEvent = resolvedEvent
                        }
                        is CutoutSignal.Timer -> {
                            timerActive = true
                            lastTimerEvent = resolvedEvent
                        }
                        is CutoutSignal.System -> {
                            if (signal.type == SystemEventType.DEVICE_LOCKED) {
                                isDeviceLocked = true
                                lastLockEvent = resolvedEvent
                            } else if (signal.type == SystemEventType.DEVICE_UNLOCKED) {
                                isDeviceLocked = false
                                lastLockEvent = null
                            }
                            if (isPersistentType(signal.type)) {
                                persistentEvent = resolvedEvent
                                persistentType = signal.type
                            }
                        }
                        else -> {}
                    }
                }
                return@collect
            }

            if (!behaviourState.value.cutoutEnabled) {
                return@collect
            }

            if (isAppleMode) {
                handleAppleSignal(signal, resolvedEvent)
                return@collect
            }

            val previousPersistentId = persistentEvent?.id
            if (signal is CutoutSignal.System && isPersistentType(signal.type)) {
                persistentEvent = resolvedEvent
                persistentType = signal.type
            }

            if (isSamsungStyle) {
                val systemType = (signal as? CutoutSignal.System)?.type
                val isPersistent = systemType != null && isPersistentType(systemType)
                if (signal is CutoutSignal.Music) {
                    musicPlaying = true
                    lastMusicEvent = resolvedEvent
                    if (shouldHideForPlayerApp()) {
                        playerAppHidden = true
                        removeSamsungSlot(SLOT_MUSIC)
                        return@collect
                    }
                }
                if (signal is CutoutSignal.Call) {
                    callActive = true
                    lastCallEvent = resolvedEvent
                    if (shouldHideForPhoneApp()) {
                        phoneAppHidden = true
                        removeSamsungSlot(SLOT_CALL)
                        return@collect
                    }
                }
                if (signal is CutoutSignal.Timer) {
                    timerActive = true
                    lastTimerEvent = resolvedEvent
                }
                if (signal is CutoutSignal.Navigation) {
                    navigationActive = true
                    lastNavigationEvent = resolvedEvent
                    if (shouldHideForNavigationApp()) {
                        navigationAppHidden = true
                        removeSamsungSlot(SLOT_NAVIGATION)
                        return@collect
                    }
                }
                if (signal is CutoutSignal.System) {
                    if (signal.type == SystemEventType.DEVICE_LOCKED) {
                        isDeviceLocked = true
                        lastLockEvent = resolvedEvent
                    } else if (signal.type == SystemEventType.DEVICE_UNLOCKED) {
                        isDeviceLocked = false
                        lastLockEvent = null
                        removeSamsungSlot(SLOT_LOCK)
                    }
                }
                val slotKey = if (systemType == SystemEventType.DEVICE_LOCKED) {
                    SLOT_LOCK
                } else {
                    samsungSlotKey(resolvedEvent, systemType, isPersistent)
                }
                val existingEntry = samsungStack.value.entries.firstOrNull { it.slotKey == slotKey }
                val finalEvent = if (signal is CutoutSignal.Notification && existingEntry != null) {
                    resolvedEvent.copy(
                        id = existingEntry.event.id,
                        pinned = existingEntry.event.pinned || resolvedEvent.pinned,
                    )
                } else {
                    resolvedEvent
                }
                val deadlineMs = when {
                    signal is CutoutSignal.Music || signal is CutoutSignal.Call || signal is CutoutSignal.Timer || signal is CutoutSignal.Navigation -> null
                    systemType == SystemEventType.DEVICE_LOCKED || isPersistent || finalEvent.pinned -> null
                    systemType != null -> systemEventDeadline(systemType)
                    else -> System.currentTimeMillis() + behaviourState.value.normalDurationSeconds * 1_000L
                }
                val focusUpdated = signal is CutoutSignal.Notification || signal is CutoutSignal.System
                upsertSamsungEntry(
                    SamsungStackEntry(
                        slotKey = slotKey,
                        event = finalEvent,
                        deadlineMs = deadlineMs,
                        systemEventType = systemType,
                    ),
                    focusNew = true,
                    focusUpdated = focusUpdated,
                )
                val active = samsungStack.value.activeEntry
                if (active != null && active.slotKey == slotKey) {
                    forcedExpanded.value = if (isNoExpandLandscape) false else null
                    if (currentEvent.value?.id != active.event.id) {
                        expanded = autoExpand
                    }
                    currentSystemEventType = active.systemEventType
                    currentDeadlineMs = active.deadlineMs
                    dismissJob?.cancel()
                    currentEvent.value = active.event
                }
                syncWindowSize()
                return@collect
            }

            if (signal is CutoutSignal.System &&
                replaceSystemEventIfNeeded(signal.type, resolvedEvent)
            ) {
                return@collect
            }

            val existing = currentEvent.value
            if (signal is CutoutSignal.Notification && signal.key != null &&
                existing != null && existing.notificationKey == signal.key
            ) {
                currentEvent.value = resolvedEvent.copy(id = existing.id, pinned = existing.pinned || resolvedEvent.pinned)
                syncWindowSize()
                scheduleDismiss()
                return@collect
            }

            // Park whatever the pill is losing in the bubble, carrying its own deadline over, so a
            // pinned live tile stays visible rather than disappearing until livePillToReturnTo
            // brings it back. Cleared straight after: scheduleDismiss re-arms it below for a
            // transient, and the pinned branches leave it null.
            restoreSlotsOnCollapse = false
            demoteToSatellite(existing, resolvedEvent, currentDeadlineMs)
            currentDeadlineMs = null
            // Only the latest persistent event is kept, so an older one parked in the bubble would
            // never be ended by its own signal
            if (previousPersistentId != null && previousPersistentId != persistentEvent?.id &&
                satelliteEvent.value?.id == previousPersistentId
            ) {
                clearSatellite()
            }
            // Remember the system event (if any) so its auto-dismiss honours its per-event duration.
            currentSystemEventType = (signal as? CutoutSignal.System)?.type
            forcedExpanded.value = if (isNoExpandLandscape) false else null
            expanded = autoExpand
            currentEvent.value = resolvedEvent
            syncWindowSize()
            // A music/call/timer signal is only emitted while that tile is live, so pin it up rather than
            // starting the auto-dismiss timer — it stays for as long as playback / the call / the timer lasts.
            when (signal) {
                is CutoutSignal.Music -> {
                    musicPlaying = true
                    lastMusicEvent = resolvedEvent
                    dismissJob?.cancel()
                }

                is CutoutSignal.Call -> {
                    callActive = true
                    lastCallEvent = resolvedEvent
                    dismissJob?.cancel()
                }

                is CutoutSignal.Timer -> {
                    timerActive = true
                    lastTimerEvent = resolvedEvent
                    dismissJob?.cancel()
                }

                is CutoutSignal.Navigation -> {
                    navigationActive = true
                    lastNavigationEvent = resolvedEvent
                    dismissJob?.cancel()
                    if (shouldHideForNavigationApp()) {
                        navigationAppHidden = true
                        forcedExpanded.value = null
                        expanded = false
                        currentEvent.value = null
                        syncWindowSize()
                    }
                }

                is CutoutSignal.System -> {
                    if (signal.type == SystemEventType.DEVICE_LOCKED) {
                        isDeviceLocked = true
                        lastLockEvent = resolvedEvent
                        dismissJob?.cancel()
                    } else if (signal.type == SystemEventType.DEVICE_UNLOCKED) {
                        isDeviceLocked = false
                        lastLockEvent = null
                        scheduleDismiss()
                    } else {
                        scheduleDismiss()
                    }
                }

                else -> scheduleDismiss()
            }
            // Playback is now tracked (musicPlaying / lastMusicEvent), so if "Visible in player app"
            // is off and the playing app is on screen, hide the music cutout we just showed. It
            // returns via musicPillToReturnTo() once the user leaves that app.
            if (signal is CutoutSignal.Music && shouldHideForPlayerApp()) {
                playerAppHidden = true
                dismissJob?.cancel()
                forcedExpanded.value = null
                expanded = false
                currentEvent.value = null
                syncWindowSize()
            }
            if (signal is CutoutSignal.Call && shouldHideForPhoneApp()) {
                phoneAppHidden = true
                forcedExpanded.value = null
                expanded = false
                currentEvent.value = null
                syncWindowSize()
            }
        }
    }

    /** Pause auto-dismiss while expanded; on collapse either hide or return to the normal cutout. */
    private fun onExpandedChanged(isExpanded: Boolean) {
        val isNoExpandLandscape = currentOrientation == Configuration.ORIENTATION_LANDSCAPE &&
            (behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.NORMAL_ONLY ||
             behaviourState.value.horizontalCutoutMode == HorizontalCutoutMode.STICK_TO_CAMERA)
        val targetExpanded = if (isNoExpandLandscape) false else isExpanded
        // The resting empty pill's "center" has no event to dismiss — just keep the window and
        // touchable region sized to whatever it's showing (collapsed pill vs. expanded grid).
        if (currentEvent.value == null) {
            expanded = targetExpanded
            // Sync the flashlight state when the center opens so a torch shortcut shows lit/unlit.
            if (targetExpanded) {
                CenterShortcutExecutor.syncTorchState(context)
            }
            syncWindowSize()
            return
        }
        val wasExpanded = expanded
        expanded = targetExpanded
        // An event tapped out of the bubble borrowed the pill for as long as it was open; give it back.
        if (!targetExpanded && restoreSlotsOnCollapse) {
            restoreSlotsOnCollapse = false
            if (behaviourState.value.expandedDisappearOnShrink) {
                // The user asked for an expanded cutout to vanish on shrink rather than settle back,
                // so hand the island to what it displaced instead of returning it to the bubble.
                dismissJob?.cancel()
                promoteSatelliteCollapsed()
            } else {
                restoreSlots()
            }
            return
        }
        syncWindowSize()
        if (isAppleMode && !previewPinned) {
            val now = SystemClock.elapsedRealtime()
            val vm = appleState.toViewModel(now)
            if (targetExpanded) {
                val activeId = when (vm.presentation) {
                    AppleIslandPresentation.TRANSIENT -> vm.transient?.id
                    AppleIslandPresentation.EXPANDED -> vm.expanded?.id ?: vm.expandedTransient?.id
                    else -> vm.orderedActivities.getOrNull(appleCarouselOffset)?.id ?: vm.primary?.id
                }
                if (activeId != null) {
                    dispatchApple(AppleEngineEvent.Expand(activeId, now))
                }
            } else if (appleState.expandedId != null) {
                dispatchApple(AppleEngineEvent.Collapse(now))
            }
            return
        }
        if (isSamsungStyle && !previewPinned) {
            val active = samsungStack.value.activeEntry
            when {
                targetExpanded -> {
                    dismissJob?.cancel()
                    active?.let { samsungExpiryJobs.remove(it.slotKey)?.cancel() }
                }
                isPinnedLiveTile() || currentEvent.value?.pinned == true -> {
                    dismissJob?.cancel()
                }
                wasExpanded && behaviourState.value.expandedDisappearOnShrink -> {
                    dismissJob?.cancel()
                    if (active != null) {
                        removeSamsungSlot(active.slotKey)
                    } else {
                        currentEvent.value = null
                    }
                }
                active != null -> {
                    val deadline = active.systemEventType?.let { systemEventDeadline(it) }
                        ?: (System.currentTimeMillis() + behaviourState.value.normalDurationSeconds * 1_000L)
                    samsungStack.value = samsungStack.value.replaceActive { it.copy(deadlineMs = deadline) }
                    scheduleSamsungExpiry(active.slotKey, deadline)
                }
            }
            return
        }
        when {
            targetExpanded -> dismissJob?.cancel()
            previewPinned -> Unit
            // While music plays or a call is live, keep the collapsed pill up instead of dismissing.
            isPinnedLiveTile() -> dismissJob?.cancel()
            // Shrinking back from expanded and configured to vanish rather than stay.
            wasExpanded && behaviourState.value.expandedDisappearOnShrink && currentEvent.value?.pinned != true -> {
                dismissJob?.cancel()
                currentEvent.value = null
            }

            else -> scheduleDismiss()
        }
    }

    /**
     * Fire the current notification's tap action and dismiss the island, mirroring what tapping
     * the real notification does. A live tile is the exception: tapping it opens its app (the
     * dialer's in-call screen, the player) but leaves the pill up, since the call/playback is still
     * running and there'd otherwise be no way to bring the tile back. It stays until the call ends
     * or the user swipes it away.
     */
    /**
     * A tap on the resting (empty) pill. Its behaviour is the user's "On click" choice: [OPEN_APP]
     * launches the chosen app; [OPEN_NOTIFICATIONS] pulls down the notification shade; [NONE] and
     * [OPEN_CENTER] (handled by the pill itself) do nothing beyond the press animation the pill
     * already plays.
     */
    private fun onEmptyClick() {
        val behaviour = behaviourState.value
        when (behaviour.showsWhenEmptyClickAction) {
            EmptyClickAction.OPEN_APP -> {
                val packageName = behaviour.showsWhenEmptyClickPackage ?: return
                val launch = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                } ?: return
                runCatching { context.startActivity(launch) }
            }
            EmptyClickAction.OPEN_NOTIFICATIONS ->
                CenterShortcutExecutor.execute(CenterShortcut.Global(GlobalAction.NOTIFICATIONS), context)
            EmptyClickAction.NONE, EmptyClickAction.OPEN_CENTER -> Unit
        }
    }

    /**
     * Run a shortcut tapped in the expanded center. The composable has already begun collapsing the
     * center as it calls this; for actions that capture or cover the screen (screenshot, power menu)
     * we give that collapse a beat to finish so the overlay isn't in the shot / behind the dialog.
     */
    private fun onCenterShortcut(shortcut: CenterShortcut) {
        val settleFirst = shortcut is CenterShortcut.Global &&
            (shortcut.action == GlobalAction.SCREENSHOT || shortcut.action == GlobalAction.POWER_DIALOG)
        if (settleFirst) {
            scope.launch {
                delay(CENTER_ACTION_SETTLE_MS)
                CenterShortcutExecutor.execute(shortcut, context)
            }
        } else {
            CenterShortcutExecutor.execute(shortcut, context)
        }
    }

    /**
     * Tap on the pill: open what it points at. Reading the event before [dismissIsland] clears it,
     * since settling the notification needs its key.
     */
    private fun onActivate() {
        val event = currentEvent.value
        val intent = event?.contentIntent
        val action = event?.actionIntentAction
        if (isPinnedLiveTile() && !isPinnedPersistent()) {
            dismissJob?.cancel()
            if (isAppleMode && expanded) {
                dispatchApple(AppleEngineEvent.Collapse(SystemClock.elapsedRealtime()), collapseOnChange = true)
            }
            if (intent != null) {
                sendPendingIntent(intent)
            } else {
                event?.packageName
                    ?.let { context.packageManager.getLaunchIntentForPackage(it) }
                    ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    ?.let { launch ->
                        runCatching { context.startActivity(launch) }
                            .onFailure { Log.w(TAG, "Failed to launch live tile app", it) }
                    }
            }
            return
        }
        event?.notificationKey?.let { CutoutNotificationListenerService.settle(it) }
        dismissIsland()
        if (intent != null) {
            sendPendingIntent(intent)
        } else if (action != null) {
            runCatching {
                val launchIntent = Intent(action).apply {
                    event.actionIntentUri?.let { data = Uri.parse(it) }
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(launchIntent)
            }.onFailure { Log.w(TAG, "Failed to launch settings action", it) }
        }
    }

    /**
     * The expanded call card's "Open" button: hand the live call back to the dialer's own in-call
     * screen, leaving the pill up (the call is still running). Telecom is asked first because it
     * raises the in-call screen itself — the call notification's content intent would be an activity
     * start from our overlay, which Android 14+ can silently drop, and the in-app test call carries
     * no content intent at all. That intent is the fallback, then simply launching the app that owns
     * the call.
     */
    private fun onOpenCall() {
        dismissJob?.cancel()
        val packageName = OnCallBus.state.value?.packageName
        if (packageName != null && packageName != context.packageName) {
            val telecom = context.getSystemService<TelecomManager>()
            if (telecom != null) {
                runCatching { telecom.showInCallScreen(false) }
                    .onSuccess { return }
                    .onFailure { Log.w(TAG, "Failed to show the in-call screen", it) }
            }
        }
        val intent = currentEvent.value?.contentIntent
        if (intent != null) {
            sendPendingIntent(intent)
            return
        }
        val launch = packageName
            ?.let { context.packageManager.getLaunchIntentForPackage(it) }
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            ?: return
        runCatching { context.startActivity(launch) }
            .onFailure { Log.w(TAG, "Failed to open the calling app", it) }
    }

    /**
     * Swipe-to-dismiss: hide the island and, when it mirrors a real notification, clear that
     * notification from the system too (like swiping it away in the shade).
     */
    private fun onDismiss() {
        currentEvent.value?.notificationKey?.let { CutoutNotificationListenerService.dismiss(it) }
        dismissIsland()
    }

    /**
     * Pin or unpin the shown notification. Goes through [scheduleDismiss] either way: it cancels the
     * running timer first, so a pin leaves none and an unpin restarts the normal one.
     */
    private fun onPinToggle() {
        val event = currentEvent.value ?: return
        val toggled = event.copy(pinned = !event.pinned)
        currentEvent.value = toggled
        if (isSamsungStyle) {
            val active = samsungStack.value.activeEntry
            if (active != null) {
                val nextDeadline = if (toggled.pinned) {
                    null
                } else if (isLiveTileEvent(toggled)) {
                    null
                } else {
                    System.currentTimeMillis() + behaviourState.value.normalDurationSeconds * 1_000L
                }
                samsungStack.value = samsungStack.value.replaceActive {
                    it.copy(event = toggled, deadlineMs = nextDeadline)
                }
                scheduleSamsungExpiry(active.slotKey, nextDeadline)
            }
            return
        }
        scheduleDismiss()
    }

    /** Fire one of the notification's action buttons, then dismiss the island. */
    private fun onAction(action: IslandAction) {
        // Timer actions act on the clock's own countdown notification. A destructive one (Reset / Stop)
        // ends the timer, so dismiss the pill right away for instant feedback — like a call's hang-up —
        // rather than letting it linger until the removed notification trips the auto-dismiss timer.
        // The others (Pause / Resume / Add 1 min) only change a running timer, so keep the pill up.
        if (currentEvent.value?.timer != null || currentEvent.value?.navigation != null) {
            if (action.destructive) {
                dismissIsland()
            }
            action.intent?.let(::sendPendingIntent)
            return
        }
        currentEvent.value?.notificationKey?.let { CutoutNotificationListenerService.settle(it) }
        dismissIsland()
        action.intent?.let(::sendPendingIntent)
    }

    /**
     * Send a typed reply through the action's intent by packing the text into the [RemoteInput]s
     * the action declared, then dismiss the island (the message is on its way).
     */
    private fun onReply(action: IslandAction, text: String) {
        val reply = action.reply ?: return
        val intent = action.intent ?: return
        currentEvent.value?.notificationKey?.let { CutoutNotificationListenerService.settle(it) }
        dismissIsland()
        val fillIn = Intent()
        val results = Bundle().apply { putCharSequence(reply.resultKey, text) }
        RemoteInput.addResultsToIntent(reply.remoteInputs.toTypedArray(), fillIn, results)
        sendPendingIntent(intent, fillIn)
    }

    /**
     * A reply field opened or closed. The overlay window is normally non-focusable so it never
     * steals input; while typing we clear that flag so the soft keyboard can reach the field, and
     * pause auto-dismiss so the island can't vanish mid-message.
     */
    private fun onReplyActive(active: Boolean) {
        if (active) {
            dismissJob?.cancel()
        }
        setFocusable(active)
    }

    /**
     * When the user clicks or taps outside of the expanded island, minimize it in a shrink animation.
     */
    private fun onOutsideTouch() {
        if (shouldCollapseOnOutsideTouch(expanded, previewPinned)) {
            collapseTrigger.value = System.currentTimeMillis()
        }
    }

    /**
     * Takes or releases window focus. Only held while a reply field is open, since a focusable
     * overlay would otherwise swallow the keyboard from the app underneath.
     */
    private fun setFocusable(focusable: Boolean) {
        val view = composeView ?: return
        val params = layoutParams ?: return
        val flag = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        val newFlags = if (focusable) params.flags and flag.inv() else params.flags or flag
        if (newFlags != params.flags) {
            params.flags = newFlags
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    /**
     * Cancel any pending auto-dismiss and hide the island immediately. If the event being hidden was
     * a notification/system event that had briefly taken over from live music, return to the music
     * pill — but only after a short beat, so it eases back in rather than snapping in the instant the
     * interruption clears (which read as laggy). Re-checks playback after the delay in case it ended.
     */
    private fun dismissIsland() {
        dismissJob?.cancel()
        // A persistent pill that leaves the island was dismissed (or ended): it must not come back
        if (isPinnedPersistent()) {
            persistentEvent = null
            persistentType = null
        }
        restoreSlotsOnCollapse = false
        forcedExpanded.value = null
        expanded = false
        if (isAppleMode) {
            val now = SystemClock.elapsedRealtime()
            val vm = appleState.toViewModel(now)
            val targetId = when (vm.presentation) {
                AppleIslandPresentation.TRANSIENT -> vm.transient?.id
                AppleIslandPresentation.EXPANDED -> vm.expanded?.id ?: vm.expandedTransient?.id
                else -> vm.orderedActivities.getOrNull(appleCarouselOffset)?.id ?: vm.primary?.id
            }
            recordAppleDismissedActivity(vm, targetId)
            if (targetId != null) {
                appleActiveIds.entries.removeAll { it.value == targetId }
            }
            dispatchApple(
                AppleEngineEvent.Dismiss(nowMs = now, targetId = targetId),
                collapseOnChange = true,
            )
            return
        }
        if (isSamsungStyle) {
            val activeKey = samsungStack.value.activeEntry?.slotKey
            if (activeKey != null) {
                removeSamsungSlot(activeKey)
                return
            }
        }
        // Whatever is parked in the bubble is already visible, so slide it into the pill rather than
        // clearing the island and waiting out the usual return delay, which would read as a stutter.
        if (promoteSatelliteCollapsed()) {
            return
        }
        val returnToLive = livePillToReturnTo() != null
        currentEvent.value = null
        syncWindowSize()
        if (returnToLive) {
            dismissJob = scope.launch {
                delay(MUSIC_RETURN_DELAY_MS)
                livePillToReturnTo()?.let { pill ->
                    forcedExpanded.value = null
                    expanded = false
                    currentEvent.value = pill
                    syncWindowSize()
                }
            }
        }
    }

    /**
     * The collapsed live-tile pill to fall back to when an interrupting event is hidden, or null to
     * clear the island. A live call takes precedence over music, which takes precedence over lock state.
     * Each returns its pill only when the hidden event wasn't a live pill itself, that tile is still live,
     * and the tile is enabled.
     */
    private fun livePillToReturnTo(): IslandEvent? =
        callPillToReturnTo() ?: navigationPillToReturnTo() ?: musicPillToReturnTo() ?: timerPillToReturnTo()
            ?: lockPillToReturnTo() ?: persistentPillToReturnTo()

    /** True while a live pill occupies either slot (so we never "return" on top of one). */
    private fun showingLiveTile(): Boolean =
        isLiveTileEvent(currentEvent.value) || isLiveTileEvent(satelliteEvent.value)

    /** Whether [event] is one of the live tiles, in whichever slot it happens to sit. */
    private fun isLiveTileEvent(event: IslandEvent?): Boolean = event?.let {
        it.media != null || it.call != null || it.navigation != null || it.timer != null ||
            (isDeviceLocked && it.id == lastLockEvent?.id) ||
            it.id == persistentEvent?.id
    } == true

    /**
     * The app a signal came from, or null for a device-level event (which belongs to no app and is
     * governed by the Events screen instead).
     */
    private fun CutoutSignal.sourcePackage(): String? = when (this) {
        is CutoutSignal.Notification -> packageName
        is CutoutSignal.Music -> packageName
        is CutoutSignal.Call -> packageName
        is CutoutSignal.Timer -> packageName
        is CutoutSignal.Navigation -> packageName
        is CutoutSignal.System -> null
        is CutoutSignal.SystemEnded -> null
    }

    /** Returns the collapsed navigation pill to restore after an interruption, or null when hidden or inactive. */
    private fun navigationPillToReturnTo(): IslandEvent? {
        if (showingLiveTile()) {
            return null
        }
        if (!navigationActive || !behaviourState.value.amapNavigationEnabled) {
            return null
        }
        if (shouldHideForNavigationApp()) {
            return null
        }
        return lastNavigationEvent?.copy(initiallyExpanded = false)
    }

    /**
     * The music pill to fall back to once a transient pill is done, or null when music shouldn't be
     * showing.
     */
    private fun musicPillToReturnTo(): IslandEvent? {
        if (showingLiveTile()) {
            return null
        }
        if (!musicPlaying) {
            return null
        }
        if (tileEnabled[DynamicTile.MUSIC] == false) {
            return null
        }
        // Stay hidden while the playing app is in the foreground and "Visible in player app" is off.
        if (shouldHideForPlayerApp()) {
            return null
        }
        return lastMusicEvent?.copy(initiallyExpanded = false)
    }

    /**
     * The call pill to fall back to once a transient pill is done, or null when no call should be
     * showing.
     */
    private fun callPillToReturnTo(): IslandEvent? {
        if (showingLiveTile()) {
            return null
        }
        if (!callActive) {
            return null
        }
        if (tileEnabled[DynamicTile.PHONE] == false) {
            return null
        }
        // The dialer stays on the call bus even when muted, so don't bring its pill back.
        if (OnCallBus.state.value?.packageName in disabledApps) {
            return null
        }
        if (shouldHideForPhoneApp()) {
            return null
        }
        return lastCallEvent?.copy(initiallyExpanded = false)
    }

    /**
     * The timer pill to fall back to once a transient pill is done, or null when no timer should be
     * showing.
     */
    private fun timerPillToReturnTo(): IslandEvent? {
        if (showingLiveTile()) {
            return null
        }
        if (!timerActive) {
            return null
        }
        if (tileEnabled[DynamicTile.TIMER] == false) {
            return null
        }
        return lastTimerEvent?.copy(initiallyExpanded = false)
    }

    private fun lockPillToReturnTo(): IslandEvent? {
        if (showingLiveTile()) {
            return null
        }
        if (!isDeviceLocked) {
            return null
        }
        if (eventEnabled[SystemEventType.DEVICE_LOCKED] == false) {
            return null
        }
        if (!behaviourState.value.cutoutEnabled) {
            return null
        }
        return lastLockEvent?.copy(initiallyExpanded = false)
    }

    /**
     * The persistent system event's pill to fall back to once an interrupting pill is done, or null
     * when none is up, it is already on screen, or its event has since been switched off.
     */
    private fun persistentPillToReturnTo(): IslandEvent? {
        if (showingLiveTile()) {
            return null
        }
        val type = persistentType ?: return null
        if (eventEnabled[type] == false) {
            return null
        }
        if (!behaviourState.value.cutoutEnabled) {
            return null
        }
        return persistentEvent?.copy(initiallyExpanded = false)
    }

    /**
     * Fired from an accessibility overlay (not a foreground activity), so on Android 14+ we must
     * explicitly opt the pending intent into starting an activity from the background, or the
     * launch is silently dropped.
     */
    private fun sendPendingIntent(intent: PendingIntent, fillIn: Intent? = null) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                    )
                    .toBundle()
                intent.send(context, 0, fillIn, null, null, null, options)
            } else {
                intent.send(context, 0, fillIn)
            }
        }.onFailure { Log.w(TAG, "Failed to send pending intent", it) }
    }

    /**
     * Arms the timer that dismisses the current pill, preferring a per-event duration override over
     * the global one. A live tile is never given a timer: it stays until its state ends.
     */
    private fun scheduleDismiss() {
        dismissJob?.cancel()
        currentDeadlineMs = null
        // Never time out a live cutout while it's active — it stays until playback / the call stops.
        if (isPinnedLiveTile() || currentEvent.value?.pinned == true) {
            return
        }
        // A system event with its own duration override wins; everything else uses the global normal.
        val seconds = currentSystemEventType?.let { eventDurations[it] }
            ?: behaviourState.value.normalDurationSeconds
        currentDeadlineMs = System.currentTimeMillis() + seconds * 1_000L
        dismissJob = scope.launch {
            delay(seconds * 1_000L)
            // Return to the pinned preview if settings is still open.
            if (previewPinned) {
                expanded = previewExpanded
                forcedExpanded.value = previewExpanded
                currentEvent.value = previewEvent
                syncWindowSize()
                return@launch
            }
            // Whatever is parked in the bubble is already on screen, so promote that copy rather
            // than letting livePillToReturnTo resolve a second one.
            if (promoteSatelliteCollapsed()) {
                return@launch
            }
            val livePill = livePillToReturnTo()
            when {
                // A live tile outlived an interrupting event — fall back to its pill, collapsed.
                livePill != null -> {
                    expanded = false
                    forcedExpanded.value = null
                    currentEvent.value = livePill
                }
                else -> {
                    expanded = false
                    forcedExpanded.value = null
                    currentEvent.value = null
                }
            }
            syncWindowSize()
        }
    }

    /**
     * Where the island sits in its window. Centred at the top everywhere except landscape with
     * stick-to-camera on, where it follows the physical camera instead.
     */
    private fun computeWindowGravity(): Int {
        if (currentOrientation != Configuration.ORIENTATION_LANDSCAPE) {
            return Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
        return when (behaviourState.value.horizontalCutoutMode) {
            HorizontalCutoutMode.STICK_TO_CAMERA -> getLandscapeCameraGravity()
            else -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
    }

    /** The display's current rotation, read through the window manager rather than the context. */
    private fun currentDisplayRotation(): Int {
        // Read from the WindowManager's display, not context.display: the accessibility service's
        // context is not a visual/display context, so context.display throws on API R+.
        @Suppress("DEPRECATION")
        return windowManager.defaultDisplay?.rotation ?: Surface.ROTATION_0
    }

    /** The current display size in px in the live orientation (width, height). */
    private fun currentScreenSizePx(): Pair<Int, Int> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            @Suppress("DEPRECATION")
            val metrics = context.resources.displayMetrics
            metrics.widthPixels to metrics.heightPixels
        }

    /**
     * Which edge the (rotated) landscape pill hugs. Derived from the camera cutout's real position
     * (left/right half of the landscape screen) so it tracks the actual hole, falling back to the
     * display rotation when the cutout can't be measured.
     */
    /**
     * The camera cutout's right edge relative to the screen's horizontal centre, in dp. Null when
     * the device reports no cutout, which leaves [asTinyCutout] to assume a centred hole.
     */
    private fun measureCameraRightEdgeDp(): Float? {
        val bounds = CutoutMetrics.displayCutoutBoundsPx(context) ?: return null
        val (widthPx, _) = currentScreenSizePx()
        return (bounds.right - widthPx / 2f) / density
    }

    /** The camera cutout's left edge relative to the screen's horizontal centre, in dp. Null without a cutout. */
    private fun measureCameraLeftEdgeDp(): Float? {
        val bounds = CutoutMetrics.displayCutoutBoundsPx(context) ?: return null
        val (widthPx, _) = currentScreenSizePx()
        return (bounds.left - widthPx / 2f) / density
    }

    private fun getLandscapeCameraGravity(): Int {
        // Measured off the display, never off [composeView]: in this very mode the window is a narrow
        // band already hugging one edge, so its own insets would report the hole relative to wherever
        // the island was last put rather than to the screen.
        val center = CutoutMetrics.displayCutoutBoundsPx(context)
        if (center != null) {
            val (widthPx, _) = currentScreenSizePx()
            return if (center.centerX() < widthPx / 2f) {
                Gravity.LEFT or Gravity.CENTER_VERTICAL
            } else {
                Gravity.RIGHT or Gravity.CENTER_VERTICAL
            }
        }
        return when (currentRotation) {
            Surface.ROTATION_270 -> Gravity.RIGHT or Gravity.CENTER_VERTICAL
            else -> Gravity.LEFT or Gravity.CENTER_VERTICAL
        }
    }

    /**
     * The window's vertical offset from its gravity anchor. For landscape stick-to-camera the window
     * hugs a side edge and is centred vertically, so shift it by the cutout's distance from the
     * screen's vertical centre — that plants the pill's midline directly over the physical camera.
     * Zero in every other case (portrait, or non-stick modes, position via gravity alone).
     *
     * Read from the display rather than from [composeView]'s insets: the window this offset places is
     * only as tall as the pill, so an insets-relative centre is measured against the window's own top
     * and comes out near zero, which then drags the window up by half the screen.
     */
    private fun computeWindowOffsetY(): Int {
        if (currentOrientation != Configuration.ORIENTATION_LANDSCAPE) {
            return 0
        }
        if (behaviourState.value.horizontalCutoutMode != HorizontalCutoutMode.STICK_TO_CAMERA) {
            return 0
        }
        val bounds = CutoutMetrics.displayCutoutBoundsPx(context) ?: return 0
        val (_, heightPx) = currentScreenSizePx()
        return (bounds.centerY() - heightPx / 2f).roundToInt()
    }

    /** How far the island has to be rotated to sit level with the physical camera in landscape. */
    private fun getLandscapeCameraRotation(): Float {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        }
        return when (display?.rotation) {
            Surface.ROTATION_90 -> 90f
            Surface.ROTATION_270 -> -90f
            else -> 0f
        }
    }

    /**
     * Builds the overlay window's parameters. Uses `TYPE_ACCESSIBILITY_OVERLAY` rather than
     * `SYSTEM_ALERT_WINDOW`, which is what lets the island draw with no draw-over-apps permission
     * at all.
     */
    private fun buildLayoutParams(): WindowManager.LayoutParams {
        @Suppress("DEPRECATION")
        val overlayType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        // A fixed band centred at the top, sized to hug the pill (see syncWindowSize) rather than span the
        // whole screen — so the areas either side stay free for the notification-shade pull, in landscape
        // too. Starts non-touchable (nothing showing) and becomes touchable only while the island is
        // visible (so tap-to-expand works). WATCH_OUTSIDE_TOUCH delivers ACTION_OUTSIDE when the user taps
        // outside the expanded island to trigger the shrink animation.
        return WindowManager.LayoutParams(
            windowWidthPx(IslandLayout.DEFAULT),
            windowHeightPx(IslandLayout.DEFAULT),
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = computeWindowGravity()
            y = computeWindowOffsetY()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }
    }

    internal companion object {
        fun shouldCollapseOnOutsideTouch(isExpanded: Boolean, previewPinned: Boolean): Boolean =
            isExpanded && !previewPinned
        const val TAG = "IslandOverlay"
        const val WINDOW_MARGIN_DP = 24

        /** Half-length of the rotation cross-fade: island fades out, snaps, then fades back in. */
        const val ROTATION_FADE_MS = 150L

        /**
         * Slack around the pill's touchable rectangle so its rounded edges, shadow and tap "boop"
         * scale stay tappable — kept small so the shade-pull area beside the pill stays free.
         */
        const val TOUCH_MARGIN_DP = 12


        /**
         * Hold the (larger) expanded window size until the pill has finished its ~220ms collapse
         * animation, then shrink — so the collapse never clips and the freed area becomes tappable.
         */
        const val WINDOW_SHRINK_DELAY_MS = 300L

        /**
         * Beat between a dismissed interruption fading out and the music pill easing back in, so
         * the hand-off doesn't feel like an instant, janky swap.
         */
        const val MUSIC_RETURN_DELAY_MS = 350L

        /**
         * Let the center's collapse begin before a screen-capturing / screen-covering shortcut
         * fires, so the overlay isn't caught in the screenshot or left behind the power dialog.
         */
        const val CENTER_ACTION_SETTLE_MS = 260L
    }
}
