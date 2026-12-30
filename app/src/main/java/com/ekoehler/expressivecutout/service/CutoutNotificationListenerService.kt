package com.ekoehler.expressivecutout.service

import android.app.KeyguardManager
import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.ekoehler.expressivecutout.core.ActiveNavigationBus
import com.ekoehler.expressivecutout.core.CutoutSignal
import com.ekoehler.expressivecutout.core.IslandEventBus
import com.ekoehler.expressivecutout.core.MediaArt
import com.ekoehler.expressivecutout.core.MediaArtBus
import com.ekoehler.expressivecutout.core.MediaLike
import com.ekoehler.expressivecutout.core.OnCall
import com.ekoehler.expressivecutout.core.OnCallBus
import com.ekoehler.expressivecutout.core.RunningTimer
import com.ekoehler.expressivecutout.core.RunningTimerBus
import com.ekoehler.expressivecutout.data.BehaviourPreferences
import com.ekoehler.expressivecutout.data.BehaviourSettings
import com.ekoehler.expressivecutout.events.CallNotificationParser
import com.ekoehler.expressivecutout.events.NavigationNotificationParser
import com.ekoehler.expressivecutout.events.TimerNotificationParser
import com.ekoehler.expressivecutout.overlay.NotificationHeaderResolver
import com.ekoehler.expressivecutout.system.AppLocale
import com.ekoehler.expressivecutout.system.CallStateMonitor
import com.ekoehler.expressivecutout.overlay.loadImageBitmapOrNull


/**
 * Holds progress metadata extracted from a notification's extras.
 */
data class ProgressData(
    val max: Int = 0,
    val current: Int = 0,
    val isIndeterminate: Boolean = false,
    val title: String? = null,
) {
    /** True when this progress has reached its maximum and is not indeterminate. */
    val isComplete: Boolean
        get() = !isIndeterminate && max > 0 && current >= max
}

/**
 * Mirrors freshly posted notifications onto the island. It keeps only the posting package,
 * title and text (shown when the island is expanded) and filters out noise (its own posts,
 * group summaries, and ongoing/system-managed notifications — except when one carries a live
 * progress bar, which the progress tile is there to show).
 *
 * It also lets the overlay dismiss the real notification (not just the pill): the connected
 * instance is published statically so [dismiss] can cancel a notification by key on the user's
 * swipe, mirroring a swipe-away in the shade.
 *
 * When the user asked for the shade to be cleared automatically, a mirrored notification is *held*
 * out of the shade (snoozed) rather than cancelled — see [hold]. Cancelling outright loses the
 * notification for good if nobody happened to be looking at the island while the pill was up, so the
 * island decides its fate instead: [releaseHeld] hands it back the moment the pill fades, while
 * [discard] destroys it because the user acted on the pill. With the setting off, nothing here ever
 * touches the real notification.
 *
 * A held notification is out of the framework's active list, so it cannot be cancelled by key while
 * the hold lasts. Both endings therefore re-snooze it for [RETURN_DELAY_MS] to fetch it back, and act
 * on the re-post: letting it settle into the shade silently, or cancelling it then.
 */
class CutoutNotificationListenerService : NotificationListenerService() {

    /** Localises the strings this service builds for the island. See [AppLocale]. */
    override fun attachBaseContext(base: Context) = super.attachBaseContext(AppLocale.wrap(base))

    /**
     * Key of the call notification currently driving the phone tile, so we pop the island only once
     * per call and can clear the tile when that exact notification is removed. Main-thread only.
     */
    private var currentCallKey: String? = null

    /**
     * Key of the timer notification currently driving the timer tile, mirroring
     * [currentCallKey].
     */
    private var currentTimerKey: String? = null

    /**
     * Key of the ongoing navigation notification (e.g. Amap driving/walking/cycling) currently
     * driving [ActiveNavigationBus]. Mirrors [currentTimerKey].
     */
    private var currentNavigationKey: String? = null

    /**
     * Key of the media notification the current album cover was lifted from, so the cover is
     * dropped when that exact notification goes away. Mirrors [currentCallKey].
     */
    private var currentMediaArtKey: String? = null

    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

    private val behaviourPreferences by lazy { BehaviourPreferences(this) }

    private val alerter by lazy { NotificationAlerter(this) }

    private var behaviourJob: Job? = null

    /** Runs [clearCallIfEnded] for the length of a call; see [startCallWatchdog]. */
    private var callWatchdogJob: Job? = null

    /** The platform's call state, watched for the length of a call; see [watchForCallEnd]. */
    private val callStateMonitor by lazy { CallStateMonitor(this) }

    /**
     * Mirror of BehaviourSettings.dismissNotifications, cached because onNotificationPosted runs on
     * the main thread and must not wait on a DataStore read. Main-thread only, like the key fields.
     */
    private var dismissNotifications = BehaviourSettings.DEFAULT_DISMISS_NOTIFICATIONS

    /**
     * Mirror of BehaviourSettings.displayWhileDnd, cached alongside [dismissNotifications] and for
     * the same reason. Main-thread only, like the key fields.
     */
    private var displayWhileDnd = BehaviourSettings.DEFAULT_DISPLAY_WHILE_DND

    /**
     * Mirror of BehaviourSettings.alertOnNotification, cached alongside [dismissNotifications] and
     * for the same reason. Main-thread only, like the key fields.
     */
    private var alertOnNotification = BehaviourSettings.DEFAULT_ALERT_ON_NOTIFICATION

    /**
     * Mirror of BehaviourSettings.notificationCooldownSeconds in milliseconds, cached alongside
     * [dismissNotifications] and for the same reason. Zero means no cooldown. Main-thread only.
     */
    private var notificationCooldownMs = BehaviourSettings.DEFAULT_NOTIFICATION_COOLDOWN_SECONDS * 1_000L

    /**
     * Package names mapped to the elapsed-realtime until which that app gets no further pill, so a
     * burst from one app (a busy group chat) shows once and the rest go straight to the shade.
     * Main-thread only, like the maps below.
     */
    private val cooldownUntil = LinkedHashMap<String, Long>()

    /**
     * Keys currently held out of the shade because the island is showing them, mapped to the
     * elapsed-realtime at which the hold expires on its own. Timestamped rather than a bare set
     * because notification keys are recycled: an entry that outlived its window must not swallow
     * the pill of a genuinely new notification reusing the key. Insertion-ordered and capped at
     * [MAX_TRACKED_KEYS]. Main-thread only, like the key fields.
     */
    private val held = LinkedHashMap<String, Long>()

    /** Keys handed back to the shade, awaiting the re-post that puts them there. Mirrors [held]. */
    private val returning = LinkedHashMap<String, Long>()

    /**
     * Keys the user killed on the pill, awaiting the re-post that lets us cancel them. Mirrors
     * [held].
     */
    private val pendingCancel = LinkedHashMap<String, Long>()

    /**
     * Content fingerprints of notifications the island has finished with (swiped, acted on, or
     * timed out), mapped to the elapsed-realtime the suppression expires. A re-post carrying the
     * same fingerprint inside its window is the same notification coming back and is dropped rather
     * than re-popped; one with new content is a genuinely new notification and gets its pill, even
     * on a recycled key. Fingerprinted rather than keyed precisely because keys are recycled — a
     * bare key set would swallow the next notification to reuse it. Main-thread only, like the maps
     * above.
     */
    private val suppressed = LinkedHashMap<String, Long>()

    /**
     * Fingerprint each live key was last emitted under, so the key handed back on release/dismiss/
     * settle can be resolved to the content that should now be suppressed. Main-thread only.
     */
    private val shownFingerprint = LinkedHashMap<String, String>()

    /**
     * How many fetch-backs are in flight with notification effects muted. The hint behind that mute
     * is global and has no per-notification form, so it is raised once and dropped only when the
     * last of them has landed. Main-thread only, like the maps above.
     */
    private var mutedReturns = 0

    /**
     * Closes the mute window even if a fetch-back never lands, so a refused or lost re-post can't
     * leave the device silent.
     */
    private var unmuteJob: Job? = null

    /**
     * Publishes the listener and starts watching behaviour settings once the framework has bound
     * it, recovers the album cover of whatever is already playing, and picks up the platform's call
     * state when the optional grant for it is in place.
     */
    override fun onListenerConnected() {
        instance = this
        _bound.value = true
        observeBehaviour()
        seedMediaArt()
        seedActiveNavigation()
        publishUnreadCounts()
        // Registered up front, not when a call starts: a dialer's leftover call notification has to
        // be recognisable as stale on the very first post we see of it.
        traceCall("listener connected; call state registered=${callStateMonitor.start(::onCallStateIdle)}")
    }

    /**
     * Republishes the cover from the media notifications already on the panel. The framework only
     * delivers [onNotificationPosted] for what is posted after a bind, so on every rebind — an app
     * update, a service restart — a player that posted before it is never replayed. A player whose
     * session carries no bitmap of its own (Spotify publishes a CDN URI) would then show the note
     * glyph until it happened to post again, at the next track or play/pause.
     *
     * Oldest first, so the most recently posted media notification is the one left published.
     */
    private fun seedMediaArt() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        active.sortedBy { it.postTime }.forEach { it.publishMediaArt() }
    }

    /** Recovers an already-running navigation notification after a service bind or rebind. */
    private fun seedActiveNavigation() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val nav = active.sortedByDescending { it.postTime }
            .firstOrNull { NavigationNotificationParser.isNavigation(it, this) }
        if (nav != null) {
            handleNavigation(nav)
        } else {
            currentNavigationKey = null
            ActiveNavigationBus.update(null)
        }
    }

    /**
     * Clears the published state when the framework unbinds the listener, which is what
     * [MainActivity] watches to know a rebind is needed.
     */
    override fun onListenerDisconnected() {
        if (instance === this) {
            instance = null
        }
        _bound.value = false
        _unreadCounts.value = UnreadCounts()
        currentNavigationKey = null
        ActiveNavigationBus.update(null)
    }

    /**
     * Clears the published state and releases anything that would outlive the service, notably the
     * effects mute.
     */
    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        _bound.value = false
        _unreadCounts.value = UnreadCounts()
        currentNavigationKey = null
        ActiveNavigationBus.update(null)
        // Drop the effects mute by hand before the job that would have done it dies with the scope:
        // a fetch-back caught mid-flight by a teardown must not leave the device silent.
        if (mutedReturns > 0) {
            setEffectsMuted(false)
        }
        alerter.stop()
        stopCallWatchdog()
        callStateMonitor.stop()
        scope.cancel()
        super.onDestroy()
    }

    /**
     * Keep [dismissNotifications] and [displayWhileDnd] in step with the stored behaviour settings.
     * The collection outlives a disconnect (the framework re-uses the same instance on rebind, and a
     * cancelled scope could not be restarted), so it is only torn down in [onDestroy] and re-entry is
     * a no-op.
     */
    private fun observeBehaviour() {
        if (behaviourJob?.isActive == true) {
            return
        }
        behaviourJob = scope.launch {
            behaviourPreferences.settings
                .distinctUntilChanged()
                .collect { settings ->
                    dismissNotifications = settings.dismissNotifications
                    displayWhileDnd = settings.displayWhileDnd
                    alertOnNotification = settings.alertOnNotification
                    notificationCooldownMs = settings.notificationCooldownSeconds * 1_000L
                }
        }
    }

    /**
     * Whether Do Not Disturb should keep this notification off the island. Reads the effective
     * interruption filter rather than Settings.Global.zen_mode: that global only tracks the manual
     * toggle, so a filter in force through a schedule, an automatic rule or a Mode leaves it at zero
     * and the gate never closes. The filter is matched explicitly because
     * [INTERRUPTION_FILTER_UNKNOWN] sorts *below* [INTERRUPTION_FILTER_ALL] — "not yet known" must
     * not read as either "no DND" or "DND on".
     *
     * Calls and timers are deliberately handled before this check ever runs: they break through DND
     * by design, and an island that hid an incoming call would be worse than no island at all.
     */
    private fun suppressedByDnd(): Boolean {
        if (displayWhileDnd) {
            return false
        }
        return when (currentInterruptionFilter) {
            INTERRUPTION_FILTER_PRIORITY,
            INTERRUPTION_FILTER_ALARMS,
            INTERRUPTION_FILTER_NONE -> true
            else -> false
        }
    }

    /**
     * Whether the user could plausibly have been looking at the island when a notification landed.
     * A dark or locked screen never showed the pill, so those notifications are left in the shade
     * untouched rather than snoozed — there is nothing to have missed them *from*.
     */
    private fun isUserPresent(): Boolean {
        val power = getSystemService(PowerManager::class.java) ?: return false
        val keyguard = getSystemService(KeyguardManager::class.java) ?: return false
        return power.isInteractive && !keyguard.isKeyguardLocked
    }

    /**
     * Ring and buzz for a notification surfacing on the island, driven by the standalone
     * "Vibrate/rings on notification" setting rather than by the hold. The user turns this on when the
     * island is their notification alert — because they silenced the system's own (Shizuku "Silence
     * system alerts") or disabled heads-up — so it fires whether or not the notification is being held
     * back. With it off, nothing here alerts, and a notification keeps whatever alert the framework
     * already gave it.
     *
     * Whether Do Not Disturb (or a priority rule, or the app's own quieting) would have let this one
     * make a sound at all is the framework's verdict, taken off the ranking rather than guessed at
     * again here. The ranking is read on this thread — it is only valid on it — and only the playback
     * is handed off, since opening a ringtone touches the disk.
     */
    private fun alertFor(sbn: StatusBarNotification) {
        val ranking = Ranking()
        if (currentRanking?.getRanking(sbn.key, ranking) != true) {
            return
        }
        if (!ranking.matchesInterruptionFilter()) {
            return
        }
        val channel = ranking.channel
        val importance = ranking.importance
        scope.launch(Dispatchers.IO) { alerter.alert(channel, importance) }
    }

    /**
     * Pull [key] out of the shade while the island mirrors it, so a notification the user deals with
     * on the pill never reaches the panel at all. The hold lasts until the island says what became of
     * the pill ([releaseHeld] or [discard]); [MAX_HOLD_MS] is only a ceiling, so a notification we
     * never hear about again — the overlay was torn down, the listener died — still comes back on its
     * own rather than being lost. Tracked whenever the request reaches the framework, which is as much
     * as [snooze] can tell us; [verifyHold] is what proves the hold was actually taken.
     */
    private fun hold(key: String) {
        if (!snooze(key, MAX_HOLD_MS)) {
            return
        }
        returning.remove(key)
        pendingCancel.remove(key)
        held.track(key, SystemClock.elapsedRealtime() + MAX_HOLD_MS)
        verifyHold(key)
    }

    /**
     * Report whether the framework actually took the hold on [key]. snoozeNotification() returns void
     * and refuses silently, so the only proof is whether the notification has left the active list a
     * moment later.
     */
    private fun verifyHold(key: String) {
        if (!TRACE_HOLDS) {
            return
        }
        scope.launch {
            delay(HOLD_CHECK_DELAY_MS)
            val active = runCatching { getActiveNotifications(arrayOf(key)) }
                .onFailure { Log.w(TAG, "getActiveNotifications failed for $key", it) }
                .getOrNull() ?: return@launch
            if (active.isNotEmpty()) {
                Log.w(TAG, "Snooze refused: $key still active after ${HOLD_CHECK_DELAY_MS}ms")
            } else {
                Log.i(TAG, "Snooze held: $key")
            }
        }
    }

    /**
     * The pill mirroring [key] faded on its own, so the notification has had its turn on the island
     * and belongs in the panel now: cut the hold short and let the re-post through silently. Only
     * touches keys we hold — one the user already acted on, or that was never held, is not ours to
     * bring back. Kept tracked until the original ceiling rather than the short delay, so a re-post
     * the framework drags its feet over (or one that only arrives when the ceiling fires, because the
     * fetch-back was refused) is still recognised as ours and doesn't pop a second pill.
     */
    private fun releaseHeld(key: String) {
        val ceiling = held.remove(key) ?: return
        muteReturn()
        snooze(key, RETURN_DELAY_MS)
        returning.track(key, ceiling)
    }

    /**
     * The user acted on the pill mirroring [key] — swiped it away, tapped it, fired an action — so
     * the notification must never reach the panel. A held notification is out of the framework's
     * active list and cannot be cancelled by key, so it is fetched back first and cancelled the
     * moment it lands, before any of it is mirrored.
     *
     * A key we never held is cancelled outright when this was a swipe, exactly as swiping it away in
     * the shade would. A tap or an action ([onlyIfHeld]) leaves it to the app that owns it, exactly
     * as tapping it in the shade would.
     */
    private fun discard(key: String, onlyIfHeld: Boolean) {
        val ceiling = held.remove(key)
        if (ceiling == null) {
            if (onlyIfHeld) {
                return
            }
            cancel(key)
            return
        }
        returning.remove(key)
        muteReturn()
        snooze(key, RETURN_DELAY_MS)
        pendingCancel.track(key, ceiling)
    }

    /**
     * Silence notification sound and vibration while a fetch-back is in flight. The framework treats
     * the re-post of a snoozed notification as a brand-new post and alerts for it all over again —
     * its repost alarm asks for no mute — so a notification the user has already been shown on the
     * island would ring them a second time on its way to the panel, and one they threw away would
     * ring on its way to being cancelled. A listener cannot ask for a single notification to arrive
     * quietly, so the effects hint (the one lever it does have) is raised for the fraction of a
     * second the fetch-back takes.
     *
     * That hint is global, so a notification from another app landing inside the window is silenced
     * with it — the window normally closes the moment the re-post lands, and only falls back to
     * [unmuteJob] if it never does. Incoming calls are never affected: the framework exempts
     * ringtones from this hint by design.
     *
     * The fallback waits out the same grace [consume] allows, not a shorter one of its own: the
     * framework's snooze alarm routinely runs late (measured around 850ms against a [RETURN_DELAY_MS]
     * of 500), and a mute that expired before that grace did would leave a band where a re-post is
     * still recognised as ours — so it raises no second pill — yet arrives loud, which is precisely
     * the alert the hold exists to prevent.
     */
    private fun muteReturn() {
        mutedReturns++
        if (mutedReturns == 1) {
            setEffectsMuted(true)
        }
        unmuteJob?.cancel()
        unmuteJob = scope.launch {
            delay(RETURN_DELAY_MS + SNOOZE_GRACE_MS)
            mutedReturns = 0
            setEffectsMuted(false)
        }
    }

    /**
     * A fetch-back landed, so it no longer needs the shade kept quiet. Safe to unmute the moment we
     * hear about the re-post: the framework decides whether to alert while still holding the lock our
     * request has to take, so it can never slip in ahead of that decision.
     */
    private fun endMutedReturn() {
        if (mutedReturns == 0) {
            return
        }
        mutedReturns--
        if (mutedReturns > 0) {
            return
        }
        unmuteJob?.cancel()
        unmuteJob = null
        setEffectsMuted(false)
    }

    /**
     * Asks the framework to mute or unmute notification sound and vibration while the island
     * handles an alert itself. Guarded, since the hint is refused if the listener is no longer
     * connected.
     */
    private fun setEffectsMuted(muted: Boolean) {
        val hints = if (muted) HINT_HOST_DISABLE_NOTIFICATION_EFFECTS else 0
        runCatching { requestListenerHints(hints) }
            .onFailure { Log.w(TAG, "Failed to request listener hints", it) }
    }

    /**
     * Snooze [key] for [durationMs], reporting whether the request reached the framework. Not whether
     * the framework acted on it: snoozeNotification() returns nothing and refuses silently, so only
     * the notification's absence from the active list proves a hold was taken — see [verifyHold].
     */
    private fun snooze(key: String, durationMs: Long): Boolean =
        runCatching { snoozeNotification(key, durationMs) }
            .onFailure { Log.w(TAG, "Failed to snooze notification $key", it) }
            .isSuccess

    /** Cancel [key] from the system, exactly as swiping it away in the shade would. */
    private fun cancel(key: String) {
        runCatching { cancelNotification(key) }
            .onFailure { Log.w(TAG, "Failed to cancel notification $key", it) }
    }

    /**
     * Track [key] until [dueAt], dropping entries whose window has already passed so a recycled key
     * can never be mistaken for one still in flight, and capping growth at [MAX_TRACKED_KEYS].
     */
    private fun LinkedHashMap<String, Long>.track(key: String, dueAt: Long) {
        val now = SystemClock.elapsedRealtime()
        entries.removeAll { it.value + SNOOZE_GRACE_MS < now }
        put(key, dueAt)
        while (size > MAX_TRACKED_KEYS) remove(keys.first())
    }

    /**
     * Take [key] out of this map, reporting whether it was still within its window. Consumes the
     * entry either way: a key that turns up later than that is a fresh notification which happens to
     * reuse it, and deserves its pill.
     */
    private fun LinkedHashMap<String, Long>.consume(key: String): Boolean {
        val dueAt = remove(key) ?: return false
        return SystemClock.elapsedRealtime() <= dueAt + SNOOZE_GRACE_MS
    }

    /**
     * Content identity of a notification, stable across the re-posts that reuse its key. Built from
     * the visible text rather than the key so a genuinely new notification landing on a recycled key
     * is told apart from the same one coming back.
     */
    private fun fingerprint(packageName: String, title: String?, text: String?): String =
        "$packageName ${title.orEmpty()} ${text.orEmpty()}"

    /**
     * Whether [fingerprint] is still under suppression, pruning it in passing once its window has run
     * out so a later notification carrying the same text is not held back long after the loop it was
     * meant to break.
     */
    private fun LinkedHashMap<String, Long>.isSuppressed(fingerprint: String): Boolean {
        val until = this[fingerprint] ?: return false
        if (SystemClock.elapsedRealtime() > until) {
            remove(fingerprint)
            return false
        }
        return true
    }

    /** Remember the fingerprint [key] was emitted under, capped like [track] against runaway growth. */
    private fun rememberShown(key: String, fingerprint: String) {
        shownFingerprint[key] = fingerprint
        while (shownFingerprint.size > MAX_TRACKED_KEYS) shownFingerprint.remove(shownFingerprint.keys.first())
    }

    /**
     * Mark the content the island has just finished with, so re-posts of it are dropped for
     * [SUPPRESS_MS] rather than popping the pill again and flip-flopping with whatever replaced it.
     * Resolves the content from the key it was shown under, so it is a no-op for a key never shown as
     * an ordinary notification (a live tile, or one already settled). Prunes expired entries and caps
     * growth like [track].
     */
    private fun markSuppressed(key: String) {
        val fingerprint = shownFingerprint.remove(key) ?: return
        val now = SystemClock.elapsedRealtime()
        suppressed.entries.removeAll { it.value < now }
        suppressed[fingerprint] = now + SUPPRESS_MS
        while (suppressed.size > MAX_TRACKED_KEYS) suppressed.remove(suppressed.keys.first())
    }

    /**
     * Returns progress data from a notification (or null if no progress).
     *
     * The progress extras are written by [Notification.Builder] for every notification, whether or
     * not setProgress() was ever called, so their presence proves nothing. Only a positive max
     * (determinate) or the indeterminate flag marks a notification as actually carrying progress.
     */
    fun getProgressDataOrNull(sbn: StatusBarNotification): ProgressData? {
        val extras = sbn.notification?.extras ?: return null
        val max = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val current = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val isIndeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()

        if (!isIndeterminate && max <= 0) {
            return null
        }

        return ProgressData(
            max = max,
            current = current.coerceIn(0, max.coerceAtLeast(0)),
            isIndeterminate = isIndeterminate,
            title = title
        )
    }

    /**
     * The single entry point for every posted notification: decides whether it becomes a pill, a
     * dynamic tile, or nothing at all.
     */
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        onNotificationPosted(sbn, null)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        processPosted(sbn, rankingMap)
        publishUnreadCounts(rankingMap)
    }

    /** The posted-notification handling proper, split out so [onNotificationPosted] can recount after any early return. */
    private fun processPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        val notification = sbn ?: return

        if (CallNotificationParser.isCall(notification)) {
            handleCall(notification)
            return
        }

        if (TimerNotificationParser.isTimer(notification)) {
            handleTimer(notification)
            return
        }

        if (NavigationNotificationParser.isNavigation(notification, this)) {
            handleNavigation(notification)
            return
        }

        // Unlike the two branches above, this one doesn't return: album art has to reach the music
        // tile even for a notification that goes on to be filtered out and never becomes a pill.
        notification.publishMediaArt()

        // A held notification coming back. The user acted on its pill, so now that the framework has
        // handed it back — and it can be cancelled at all — kill it before any of it reaches the
        // panel. Checked ahead of every filter below: whatever the island would make of it now, this
        // one is already spoken for.
        if (pendingCancel.consume(notification.key)) {
            cancel(notification.key)
            endMutedReturn()
            return
        }

        // Likewise, but the pill merely ran out: the island already had its turn with this one, so
        // let it settle into the panel without popping a second pill.
        if (returning.consume(notification.key)) {
            endMutedReturn()
            return
        }

        if (!notification.shouldSurface()) {
            return
        }

        if (suppressedByDnd()) {
            return
        }

        val extras = notification.notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val progress = getProgressDataOrNull(sbn)
        val appName = NotificationHeaderResolver.resolveAppName(this, notification.packageName)
        val postTimeMs = NotificationHeaderResolver.resolvePostTimeMs(notification.postTime)

        // A notification the island already finished with, coming back on the same content: drop it
        // rather than re-popping to fight whatever replaced it. Progress notifications are exempt —
        // their text changes every step, so they never match a fingerprint, and a stalled one at a
        // fixed percent must not read as a re-pop and vanish.
        val fingerprint = fingerprint(notification.packageName, title, text)

        if (progress == null && suppressed.isSuppressed(fingerprint)) {
            return
        }

        // Returns before the hold on purpose, so a notification the cooldown skips stays in the shade
        val coolsDown = notificationCooldownMs > 0 && progress == null
        val now = SystemClock.elapsedRealtime()
        if (coolsDown && (cooldownUntil[notification.packageName] ?: 0L) > now) {
            return
        }

        val isSilent = isSilentNotification(notification, rankingMap)
        val islandEvent = CutoutSignal.Notification(
            packageName = notification.packageName,
            title = title,
            text = text,
            appName = appName,
            postTimeMs = postTimeMs,
            key = notification.key,
            contentIntent = notification.notification.contentIntent,
            actions = notification.notification.surfaceableActions(),
            largeIcon = notification.notification.getLargeIcon(),
            smallIcon = notification.notification.smallIcon,
            progressData = progress,
            isSilent = isSilent,
        )

        IslandEventBus.emit(islandEvent)
        rememberShown(notification.key, fingerprint)
        if (coolsDown) {
            cooldownUntil.track(notification.packageName, now + notificationCooldownMs)
        }

        // Ring/buzz for the surfacing notification when the user made the island their alert. Skips
        // progress notifications: they re-post on every step and would buzz the whole way through a
        // download. Independent of the hold below — the two settings no longer share a lever.
        if (alertOnNotification && progress == null) {
            alertFor(notification)
        }

        // Never hold a transfer still running: it re-posts on every step, so holding it would fight
        // the download for the shade and hide the very bar the user wants to watch. Its completion
        // notice carries no progress, so that one auto-dismisses normally.
        if (dismissNotifications && progress == null && isUserPresent()) {
            hold(notification.key)
        }
    }

    /**
     * Cleans up the state a notification left behind once it is gone, so a dismissed call or timer
     * doesn't strand its tile.
     */
    /**
     * Determines whether [sbn] represents a silent notification.
     */
    fun isSilentNotification(sbn: StatusBarNotification, rankingMap: RankingMap? = null): Boolean {
        val ranking = Ranking()
        val found = (rankingMap != null && rankingMap.getRanking(sbn.key, ranking)) ||
            (currentRanking != null && currentRanking.getRanking(sbn.key, ranking))
        if (found) {
            val importance = ranking.importance
            val isAmbient = ranking.isAmbient
            val priority = sbn.notification?.priority ?: Notification.PRIORITY_DEFAULT
            return NotificationClassifier.isSilent(
                importance = importance,
                isAmbient = isAmbient,
                priority = priority,
            )
        }
        val priority = sbn.notification?.priority ?: Notification.PRIORITY_DEFAULT
        return NotificationClassifier.isSilent(
            importance = null,
            isAmbient = false,
            priority = priority,
        )
    }

    /** One line of [TRACE_CALLS] output. */
    private fun traceCall(message: String) {
        if (TRACE_CALLS) {
            Log.i(TAG, "CALL $message")
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn != null && CallNotificationParser.isCall(sbn)) {
            traceCall("removed key=${sbn.key} pkg=${sbn.packageName}")
        }
        clearCallIfEnded()
        // Clears time cutout when timer finishes or reset
        if (sbn?.key != null && sbn.key == currentTimerKey) {
            currentTimerKey = null
            RunningTimerBus.update(null)
        }
        // Clears music cutout when music is paused/stopped
        if (sbn?.key != null && sbn.key == currentMediaArtKey) {
            currentMediaArtKey = null
            MediaArtBus.update(null)
        }
        if (sbn?.key != null && sbn.key == currentNavigationKey) {
            currentNavigationKey = null
            ActiveNavigationBus.update(null)
        }
        super.onNotificationRemoved(sbn)
        publishUnreadCounts(runCatching { currentRanking }.getOrNull())
    }

    /**
     * Recounts the notifications on the panel that the island would surface and publishes them to
     * [unreadCounts]. Only counts, never reads a title or body.
     */
    private fun publishUnreadCounts(rankingMap: RankingMap? = null) {
        val active = runCatching { activeNotifications }.getOrNull()
        if (active == null) {
            Log.w(TAG, "activeNotifications unavailable; keeping previous unread counts")
            return
        }
        val surfaced = active.filter { it.shouldSurface() }
        _unreadCounts.value = UnreadCounts(
            all = surfaced.size,
            nonSilent = surfaced.count { !isSilentNotification(it, rankingMap) },
        )
    }

    /**
     * Drive the phone tile from a call notification: keep [OnCallBus] fresh on every update (so the
     * caller and duration stay current), and pop the island only the first time a given call
     * appears — later re-posts refresh the state without re-popping, mirroring the media monitor.
     */
    private fun handleCall(sbn: StatusBarNotification) {
        val stale = isStaleCall(sbn)
        traceCall(
            "posted key=${sbn.key} pkg=${sbn.packageName} stale=$stale " +
                "idle=${callStateMonitor.isIdle} known=${CallStateMonitor.knowsAbout(this, sbn.packageName)}",
        )
        if (stale) {
            return
        }
        val call = CallNotificationParser.parse(sbn, this)
        val prevOngoing = OnCallBus.state.value?.ongoing

        OnCallBus.update(
            OnCall(
                callerLabel = call.callerLabel,
                callerNumber = call.callerNumber,
                photo = call.photo,
                startTimeMs = call.startTimeMs,
                ongoing = call.ongoing,
                packageName = sbn.packageName,
            ),
        )

        if (sbn.key != currentCallKey || prevOngoing != call.ongoing) {
            currentCallKey = sbn.key
            IslandEventBus.emit(
                CutoutSignal.Call(
                    packageName = sbn.packageName,
                    callerLabel = call.callerLabel,
                    key = sbn.key,
                    contentIntent = sbn.notification.contentIntent,
                    actions = call.actions,
                    ongoing = call.ongoing,
                ),
            )
        }
        watchForCallEnd()
    }

    /**
     * Whether a call notification belongs to a call that is already over. Google Dialer leaves its
     * ongoing-call notification posted after a hang-up — still marked as a connected call, with the
     * caller and the chronometer torn out of it — so taking the panel at its word pops a blank call
     * tile for a call that ended. Only answerable with the optional phone-state grant; without it
     * the panel is all there is, and a dialer that lies cannot be caught out.
     */
    private fun isStaleCall(sbn: StatusBarNotification): Boolean =
        callStateMonitor.isIdle && CallStateMonitor.knowsAbout(this, sbn.packageName)

    /**
     * Drop the phone tile once no call notification is left on the panel. Deliberately asks the
     * framework what is still posted rather than matching the removed key against [currentCallKey]:
     * a dialer that re-posts a call under a new key, or a removal that never reaches a listener the
     * framework is rebinding, would otherwise leave the tile up for a call that already ended, with
     * the cutout's own hang-up button the only way to be rid of it.
     *
     * A null [currentCallKey] means the live call came from somewhere other than the panel — the
     * in-app test call — and is left alone.
     */
    private fun clearCallIfEnded() {
        if (currentCallKey == null || OnCallBus.state.value == null) {
            return
        }
        val active = runCatching { activeNotifications }
            .onFailure { Log.w(TAG, "Call still on the panel is unknown; keeping the tile up", it) }
            .getOrNull() ?: return
        val live = active.filter { CallNotificationParser.isCall(it) && !isStaleCall(it) }
        traceCall("panel scan: ${live.size} live call notification(s) of ${active.size} posted")
        if (live.isNotEmpty()) {
            return
        }
        traceCall("panel scan -> clearing the tile")
        currentCallKey = null
        OnCallBus.update(null)
        stopCallWatchdog()
    }

    /**
     * Start watching for the end of the call now driving the tile. The platform's own call state is
     * the better signal — immediate, and right even when the dialer leaves its notification behind —
     * but it rests on an optional grant and covers the dialer's calls alone, so anything it cannot
     * speak for falls back to re-reading the panel. Idempotent: a call re-posts on every update.
     */
    private fun watchForCallEnd() {
        val telephonyKnows = CallStateMonitor.knowsAbout(this, OnCallBus.state.value?.packageName) &&
            callStateMonitor.start(::onCallStateIdle)
        traceCall("watching: telephony=$telephonyKnows poll=${!telephonyKnows}")
        if (telephonyKnows) {
            callWatchdogJob?.cancel()
            callWatchdogJob = null
        } else {
            startCallWatchdog()
        }
    }

    /**
     * The platform says no call is up any more. Trusted over the panel, which is the whole point of
     * the grant behind it: a dialer that leaves its notification posted after a hang-up is exactly
     * what [clearCallIfEnded] alone cannot see through.
     */
    private fun onCallStateIdle() {
        val pkg = OnCallBus.state.value?.packageName
        traceCall("telephony idle; live call pkg=$pkg known=${CallStateMonitor.knowsAbout(this, pkg)}")
        if (!CallStateMonitor.knowsAbout(this, pkg)) {
            return
        }
        traceCall("telephony idle -> clearing the tile")
        currentCallKey = null
        OnCallBus.update(null)
        stopCallWatchdog()
    }

    /**
     * Stops the panel poll. The call-state monitor deliberately stays registered: a dialer that
     * leaves its notification posted goes on posting updates after the call, and [isStaleCall] has
     * to be able to recognise them.
     */
    private fun stopCallWatchdog() {
        callWatchdogJob?.cancel()
        callWatchdogJob = null
    }

    /**
     * Re-check the panel on a slow beat for as long as a call drives the tile, so a hang-up the
     * framework never reports as a removal still closes the cutout. Idempotent, and it ends by
     * itself with the call it was started for.
     */
    private fun startCallWatchdog() {
        if (callWatchdogJob?.isActive == true) {
            return
        }
        callWatchdogJob = scope.launch {
            while (currentCallKey != null) {
                delay(CALL_WATCHDOG_INTERVAL_MS)
                clearCallIfEnded()
            }
        }
    }

    /**
     * Drive the timer tile from a timer notification (count-down or count-up): keep [RunningTimerBus] fresh on every
     * update (so the shown time re-syncs when the user adds a minute) and pop the island only the
     * first time a given timer appears — later re-posts refresh the time without re-popping.
     * A paused timer that is not the one on the tile is ignored, so a clock re-posting all its timers
     * cannot steal the tile from the running one.
     * Mirrors [handleCall].
     */
    private fun handleTimer(sbn: StatusBarNotification) {
        val timer = TimerNotificationParser.parse(sbn)
        
        if (!TimerNotificationParser.mayTakeTile(isPaused = timer.pausedRemainingMs != null, key = sbn.key, currentKey = currentTimerKey)) {
            return
        }
        
        RunningTimerBus.update(
            RunningTimer(
                endElapsedRealtimeMs = timer.endElapsedRealtimeMs,
                pausedRemainingMs = timer.pausedRemainingMs,
                label = timer.label,
                actions = timer.actions,
                countsUp = timer.countsUp,
            ),
        )
        if (sbn.key != currentTimerKey) {
            currentTimerKey = sbn.key
            IslandEventBus.emit(
                CutoutSignal.Timer(
                    packageName = sbn.packageName,
                    label = timer.label,
                    key = sbn.key,
                    contentIntent = sbn.notification.contentIntent,
                    actions = timer.actions,
                ),
            )
        }
    }

    /**
     * Drives the live navigation tile (Amap driving/walking/cycling & standard CATEGORY_NAVIGATION):
     * updates [ActiveNavigationBus] silently on every turn/distance tick, and emits
     * [CutoutSignal.Navigation] only when a navigation session first starts or switches key.
     */
    private fun handleNavigation(sbn: StatusBarNotification) {
        val parsed = NavigationNotificationParser.parse(sbn, this)
        val firstAppearance = sbn.key != currentNavigationKey || ActiveNavigationBus.state.value == null
        currentNavigationKey = sbn.key
        ActiveNavigationBus.update(parsed)
        if (firstAppearance) {
            IslandEventBus.emit(
                CutoutSignal.Navigation(
                    packageName = parsed.packageName,
                    title = parsed.title,
                    subtitle = parsed.subtitle,
                    compactCue = parsed.compactCue,
                    key = parsed.notificationKey,
                    contentIntent = parsed.contentIntent,
                    actions = parsed.actions,
                ),
            )
        }
    }

    /**
     * The action buttons worth mirroring: those with a label and a fireable intent. Reply-style
     * actions (those declaring a free-form [android.app.RemoteInput]) keep a [ReplyInput] so the
     * island can offer an inline text field.
     */
    private fun Notification.surfaceableActions(): List<CutoutSignal.Notification.Action> =
        actions.orEmpty().mapNotNull { action ->
            val title = action.title?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val intent = action.actionIntent ?: return@mapNotNull null
            CutoutSignal.Notification.Action(title, intent, action.toReplyInput())
        }

    /** Builds a [ReplyInput] if the action accepts free-form typed text, else null. */
    private fun Notification.Action.toReplyInput(): CutoutSignal.Notification.ReplyInput? {
        val inputs = remoteInputs?.toList().orEmpty()
        val freeForm = inputs.firstOrNull { it.allowFreeFormInput } ?: return null
        return CutoutSignal.Notification.ReplyInput(
            resultKey = freeForm.resultKey,
            remoteInputs = inputs,
            hint = freeForm.label?.toString(),
        )
    }

    /**
     * Publish this notification's large icon and like action as the current media state, if it is a
     * media notification carrying either. Detected by the media-session extra rather than the
     * template string, so it covers both the platform and the AndroidX MediaStyle. The icon is
     * usually a plain bitmap, so no package lookup is involved. The like action is found by
     * matching its title against [LIKE_TITLE] and [NOT_LIKE_TITLE] (and [LIKED_TITLE] for the liked state), which only know English,
     * French and German wording; players using other languages get no like button.
     */
    private fun StatusBarNotification.publishMediaArt() {
        if (notification.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) != true) {
            return
        }
        val art = notification.getLargeIcon()
            ?.loadImageBitmapOrNull(this@CutoutNotificationListenerService)
        val like = notification.actions.orEmpty().firstNotNullOfOrNull { action ->
            val label = action.title?.toString()?.takeIf { it.isNotBlank() } ?: return@firstNotNullOfOrNull null
            val intent = action.actionIntent ?: return@firstNotNullOfOrNull null
            if (!LIKE_TITLE.containsMatchIn(label) || NOT_LIKE_TITLE.containsMatchIn(label)) {
                return@firstNotNullOfOrNull null
            }
            MediaLike(
                label = label,
                liked = LIKED_TITLE.containsMatchIn(label),
                intent = intent,
            )
        }
        if (art == null && like == null) {
            return
        }
        currentMediaArtKey = key
        MediaArtBus.update(MediaArt(packageName = packageName, art = art, like = like))
    }

    /**
     * Whether a notification should reach the island at all: drops the app's own notifications,
     * group summaries, and the ongoing-but-unclearable ones that are plumbing rather than news.
     */
    private fun StatusBarNotification.shouldSurface(): Boolean {
        if (packageName == this@CutoutNotificationListenerService.packageName) {
            return false
        }

        val flags = notification.flags
        if (flags and Notification.FLAG_GROUP_SUMMARY != 0) {
            return false
        }

        // A transfer in flight (a Chrome download, an upload) is ongoing and unclearable by design,
        // which the general filter below drops. A live progress bar is precisely what the progress
        // tile exists to show, so carrying one overrides both tests — persistent foreground-service
        // notices without a bar (a VPN, a sync service) stay filtered out as before.

        if (getProgressDataOrNull(this) != null) {
            return true
        }

        val isOngoing = flags and Notification.FLAG_ONGOING_EVENT != 0
        return isClearable && !isOngoing
    }

    companion object {
        private const val TAG = "CutoutNotifListener"

        /**
         * How often [startCallWatchdog] re-checks the panel. Slow enough to cost nothing over a
         * call, quick enough that a missed hang-up never leaves the cutout up for long.
         */
        private const val CALL_WATCHDOG_INTERVAL_MS = 3_000L

        /**
         * Flip to trace every hold to logcat under [TAG]. Off in normal builds: the check behind it
         * costs a round trip to the framework per notification, and is only ever needed while
         * investigating the hold itself.
         */
        private const val TRACE_HOLDS = false

        /** Traces how a call is picked up and let go, for diagnosing a dialer that misreports one. */
        private const val TRACE_CALLS = true

        /**
         * How long after a hold the notification is checked for having actually left the active
         * list. Long enough for the framework to have processed the snooze, short enough to stay
         * inside the pill's own lifetime. Only used when [TRACE_HOLDS] is on.
         */
        private const val HOLD_CHECK_DELAY_MS = 400L

        /**
         * Ceiling on a hold, for the case where the island never reports back — the overlay was
         * torn down, the accessibility service died — so a notification is never kept from the
         * panel for longer than this no matter what. Well past any pill the user could plausibly
         * leave up, since the island normally ends the hold itself long before this fires.
         */
        private const val MAX_HOLD_MS = 60_000L

        /**
         * How long the fetch-back at the end of a hold takes. Short enough that the notification
         * lands as the pill fades rather than noticeably after it, long enough to be a delay the
         * framework's alarm can actually honour.
         */
        private const val RETURN_DELAY_MS = 500L

        /**
         * Slack allowed on a re-post arriving later than its window says it should. Also bounds how
         * long the effects mute may last, so the two can never disagree about whether a late
         * re-post is still ours — see [muteReturn].
         */
        private const val SNOOZE_GRACE_MS = 3_000L

        /**
         * Upper bound on [held], [returning] and [pendingCancel]. Far above the handful that can be
         * in flight at once; purely a guard against runaway growth.
         */
        private const val MAX_TRACKED_KEYS = 64

        /**
         * How long a notification's content stays suppressed after the island finishes with it, so
         * a re-post of the same notification doesn't pop again and flip-flop with what replaced it.
         * Long enough to outlast the burst of re-posts that drives the loop, short enough that a
         * genuinely fresh notification reusing the same text isn't held back noticeably.
         */
        private const val SUPPRESS_MS = 8_000L

        private val LIKE_TITLE = Regex(
            "like|save|favou?rite|library|heart|love|j'aime|favori|enregistrer|ajouter|gefällt|favorit|speichern|merken",
            RegexOption.IGNORE_CASE,
        )
        private val NOT_LIKE_TITLE = Regex("dislike|don't like|pas aimer|nicht gefällt", RegexOption.IGNORE_CASE)
        private val LIKED_TITLE = Regex(
            "remove|unlike|liked|saved|added|retirer|supprimer|enregistré|ajouté|entfernen|gespeichert|hinzugefügt",
            RegexOption.IGNORE_CASE,
        )

        /**
         * The currently connected listener, or null when unbound. Only touched on the main thread
         * (the framework's listener callbacks and the overlay both run there).
         */
        @Volatile
        private var instance: CutoutNotificationListenerService? = null

        private val _bound = MutableStateFlow(false)

        /**
         * True only while Android actually has this listener bound — i.e. while notifications and
         * media sessions are really flowing. Deliberately separate from
         * [com.ekoehler.expressivecutout.permissions.Permissions.isNotificationAccessGranted], which
         * reads the user's *consent* out of Settings.Secure: that stays "enabled" across a reinstall
         * or an app update while the binding is dead, so every dynamic tile (music, phone, timer) is
         * silently starved while the grant still reads green. Mirrors
         * [com.ekoehler.expressivecutout.service.CutoutAccessibilityService.bound].
         */
        val bound: StateFlow<Boolean> = _bound.asStateFlow()

        private val _unreadCounts = MutableStateFlow(UnreadCounts())

        /** How many notifications are on the panel; zeroed while the listener is unbound. */
        val unreadCounts: StateFlow<UnreadCounts> = _unreadCounts.asStateFlow()

        /**
         * Ask the framework to (re)bind this listener. Android often leaves the binding dead after
         * an app update while the grant survives, and there is nothing the app can do from inside a
         * service that never connected — so this is called from the UI on resume when the grant
         * reads green but [bound] is still false, healing the stale binding without making the user
         * toggle the permission off and on by hand. A no-op if the grant isn't actually held.
         */
        fun requestRebind(context: Context) {
            val component = ComponentName(context, CutoutNotificationListenerService::class.java)
            runCatching { requestRebind(component) }
                .onFailure { Log.w(TAG, "Failed to request listener rebind", it) }
        }

        /**
         * The user swiped the pill mirroring [key] away, so the notification it stands for is thrown
         * away too — it never reaches, or is cleared from, the notification panel. A no-op if the
         * listener isn't connected (nothing we can do without it).
         */
        fun dismiss(key: String) {
            instance?.run { markSuppressed(key); discard(key, onlyIfHeld = false) }
        }

        /**
         * The user acted on the pill mirroring [key] — tapped it, fired an action, sent a reply — so
         * a notification we were holding back has served its purpose and must not resurface. Only
         * touches keys we hold ourselves: one the app still owns is the app's to clear, exactly as
         * before the island got involved.
         */
        fun settle(key: String) {
            instance?.run { markSuppressed(key); discard(key, onlyIfHeld = true) }
        }

        /**
         * The pill mirroring [key] went away without the user acting on it — it timed out, or another
         * event took the island over. A notification held back for it is handed to the notification
         * panel now, landing as the pill fades. A no-op for a notification we never held.
         */
        fun release(key: String) {
            instance?.run { markSuppressed(key); releaseHeld(key) }
        }
    }
}

/** Notification totals on the panel: [all] of them, and [nonSilent] those that are not silent. */
data class UnreadCounts(val all: Int = 0, val nonSilent: Int = 0)
