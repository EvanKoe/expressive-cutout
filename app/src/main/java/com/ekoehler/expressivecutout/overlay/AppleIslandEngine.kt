package com.ekoehler.expressivecutout.overlay

/**
 * Live activity categories ordered by scheduling priority in the Apple Dynamic Island engine.
 */
enum class AppleActivityKind {
    CALL,
    NAVIGATION,
    RECORDING,
    TIMER,
    MEDIA,
    PROGRESS,
    CHARGING,
    CUSTOM,
}

/** Lifecycle of a tracked live activity, kept independent from UI presentation state. */
enum class AppleActivityLifecycle {
    ACTIVE,
    PAUSED,
    ENDED,
    EXPIRED,
}

/** Deterministic UI presentation derived from [AppleIslandState]. */
enum class AppleIslandPresentation {
    IDLE,
    COMPACT,
    MINIMAL,
    EXPANDED,
    TRANSIENT,
    HIDDEN,
}

/**
 * Configurable scheduling priorities and timing thresholds for [AppleIslandReducer] and
 * [AppleIslandScheduler].
 */
data class AppleIslandConfig(
    val callPriority: Int = 100,
    val navigationPriority: Int = 90,
    val recordingPriority: Int = 80,
    val timerPriority: Int = 70,
    val mediaPlayingPriority: Int = 60,
    val progressPriority: Int = 50,
    val mediaPausedPriority: Int = 30,
    val customPriority: Int = 20,
    val transientDurationMs: Long = 1_800L,
    val transientMaxQueue: Int = 3,
    val transientMaxContinuousMs: Long = 4_000L,
    val transientCooldownMs: Long = 1_000L,
    val primaryDebounceMs: Long = 500L,
    val longPressExpandMs: Long = 400L,
) {
    /** Returns the scheduling weight for [kind] in the given [lifecycle]. */
    fun priorityOf(kind: AppleActivityKind, lifecycle: AppleActivityLifecycle): Int = when (kind) {
        AppleActivityKind.CALL -> callPriority
        AppleActivityKind.NAVIGATION -> navigationPriority
        AppleActivityKind.RECORDING -> recordingPriority
        AppleActivityKind.TIMER -> timerPriority
        AppleActivityKind.MEDIA ->
            if (lifecycle == AppleActivityLifecycle.PAUSED) mediaPausedPriority else mediaPlayingPriority
        AppleActivityKind.PROGRESS -> progressPriority
        AppleActivityKind.CHARGING -> customPriority
        AppleActivityKind.CUSTOM -> customPriority
    }
}

/**
 * Single live activity tracked in [AppleIslandState]. [revision] increases monotonically per [id]
 * so out-of-order updates are rejected.
 */
data class AppleActivityRecord(
    val id: String,
    val source: String,
    val kind: AppleActivityKind,
    val lifecycle: AppleActivityLifecycle = AppleActivityLifecycle.ACTIVE,
    val title: String,
    val subtitle: String? = null,
    val progress: Float? = null,
    val startedAt: Long,
    val updatedAt: Long,
    val revision: Long,
    val expiresAt: Long? = null,
    val urgent: Boolean = false,
    val event: IslandEvent,
) {
    /** True while this activity should still participate in island scheduling. */
    val isDisplayable: Boolean
        get() = lifecycle == AppleActivityLifecycle.ACTIVE || lifecycle == AppleActivityLifecycle.PAUSED
}

/**
 * Short-lived notification or status alert displayed on the independent transient channel.
 * May be expanded by the user, in which case expiry pauses until collapsed or dismissed.
 */
data class AppleTransientAlert(
    val id: String,
    val dedupKey: String,
    val priority: Int = 0,
    val durationMs: Long = 1_800L,
    val createdAt: Long,
    val expiresAt: Long? = null,
    val event: IslandEvent,
)

/**
 * Serial inputs processed by [AppleIslandReducer.reduce]: live activity lifecycle updates,
 * transient alerts, user expand/collapse/dismiss gestures, visibility toggles, and periodic ticks.
 */
sealed interface AppleEngineEvent {
    data class Upsert(val activity: AppleActivityRecord, val nowMs: Long) : AppleEngineEvent
    data class End(val id: String, val revision: Long, val nowMs: Long) : AppleEngineEvent
    data class Transient(val alert: AppleTransientAlert, val nowMs: Long) : AppleEngineEvent
    data class Expand(val id: String, val nowMs: Long) : AppleEngineEvent
    data class Collapse(val nowMs: Long) : AppleEngineEvent
    data class Dismiss(val nowMs: Long, val targetId: String? = null) : AppleEngineEvent
    data class Hide(val nowMs: Long) : AppleEngineEvent
    data class Show(val nowMs: Long) : AppleEngineEvent
    data class Tick(val nowMs: Long) : AppleEngineEvent
    data class Resync(val activities: List<AppleActivityRecord>, val nowMs: Long) : AppleEngineEvent
    data class ClearSource(val source: String, val nowMs: Long) : AppleEngineEvent
}

/** Renderer-facing projection derived purely from [AppleIslandState]. */
data class AppleIslandViewModel(
    val presentation: AppleIslandPresentation,
    val orderedActivities: List<AppleActivityRecord> = emptyList(),
    val primary: AppleActivityRecord? = null,
    val secondary: AppleActivityRecord? = null,
    val expanded: AppleActivityRecord? = null,
    val expandedTransient: AppleTransientAlert? = null,
    val transient: AppleTransientAlert? = null,
) {
    /** Event currently occupying the main island surface, or null when idle or hidden. */
    val activeEvent: IslandEvent?
        get() = when (presentation) {
            AppleIslandPresentation.HIDDEN, AppleIslandPresentation.IDLE -> null
            AppleIslandPresentation.EXPANDED -> expanded?.event ?: expandedTransient?.event
            AppleIslandPresentation.TRANSIENT -> transient?.event
            AppleIslandPresentation.COMPACT, AppleIslandPresentation.MINIMAL -> primary?.event
        }
}

/**
 * Complete immutable state of the Apple Dynamic Island engine. All transitions go through
 * [AppleIslandReducer.reduce], keeping scheduling and dismissal rules deterministically testable.
 */
data class AppleIslandState(
    val config: AppleIslandConfig = AppleIslandConfig(),
    val hidden: Boolean = false,
    val activities: Map<String, AppleActivityRecord> = emptyMap(),
    /** Ended activity IDs mapped to their last revision so late updates never resurrect them. */
    val tombstones: Map<String, Long> = emptyMap(),
    val expandedId: String? = null,
    val activeTransient: AppleTransientAlert? = null,
    val activeTransientEndMs: Long = 0L,
    val transientQueue: List<AppleTransientAlert> = emptyList(),
    val transientBurstStartMs: Long? = null,
    val transientCooldownUntilMs: Long = 0L,
    val lastPrimaryId: String? = null,
    val lastPrimarySwitchMs: Long = 0L,
) {
    /** Projects this state into an [AppleIslandViewModel] evaluated at [nowMs]. */
    fun toViewModel(nowMs: Long = 0L): AppleIslandViewModel =
        AppleIslandScheduler.deriveViewModel(this, nowMs)
}

/**
 * Pure priority scheduler and presentation selector for [AppleIslandState].
 */
object AppleIslandScheduler {

    /**
     * Returns displayable, non-expired [activities] sorted by descending priority, then earliest
     * start time and stable ID tie-breaker.
     */
    fun sortActivities(
        activities: Collection<AppleActivityRecord>,
        config: AppleIslandConfig,
        nowMs: Long,
    ): List<AppleActivityRecord> = activities
        .asSequence()
        .filter { it.isDisplayable }
        .filter { it.expiresAt == null || it.expiresAt > nowMs }
        .sortedWith(
            compareByDescending<AppleActivityRecord> { config.priorityOf(it.kind, it.lifecycle) }
                .thenBy { it.startedAt }
                .thenBy { it.id },
        )
        .toList()

    /**
     * Derives the active [AppleIslandViewModel] at [nowMs] using precedence
     * `HIDDEN > EXPANDED > TRANSIENT > MINIMAL/COMPACT > IDLE`.
     */
    fun deriveViewModel(state: AppleIslandState, nowMs: Long): AppleIslandViewModel {
        if (state.hidden) {
            return AppleIslandViewModel(presentation = AppleIslandPresentation.HIDDEN)
        }
        val ordered = sortActivities(state.activities.values, state.config, nowMs)
        val primary = ordered.firstOrNull()
        val secondary = ordered.getOrNull(1)

        val expandedTransient = state.expandedId
            ?.takeIf { state.activeTransient?.id == it }
            ?.let { state.activeTransient }
        if (expandedTransient != null) {
            return AppleIslandViewModel(
                presentation = AppleIslandPresentation.EXPANDED,
                orderedActivities = ordered,
                primary = primary,
                secondary = secondary,
                expandedTransient = expandedTransient,
                transient = expandedTransient,
            )
        }

        val expanded = state.expandedId?.let { id -> ordered.firstOrNull { it.id == id } }
        if (expanded != null) {
            return AppleIslandViewModel(
                presentation = AppleIslandPresentation.EXPANDED,
                orderedActivities = ordered,
                primary = primary,
                secondary = secondary,
                expanded = expanded,
            )
        }

        val transient = state.activeTransient?.takeIf { state.activeTransientEndMs > nowMs }
        if (transient != null) {
            return AppleIslandViewModel(
                presentation = AppleIslandPresentation.TRANSIENT,
                orderedActivities = ordered,
                primary = primary,
                secondary = secondary,
                transient = transient,
            )
        }

        val presentation = when {
            ordered.isEmpty() -> AppleIslandPresentation.IDLE
            ordered.size >= 2 -> AppleIslandPresentation.MINIMAL
            else -> AppleIslandPresentation.COMPACT
        }
        return AppleIslandViewModel(
            presentation = presentation,
            orderedActivities = ordered,
            primary = primary,
            secondary = secondary,
        )
    }
}

/**
 * Pure serial reducer implementing lifecycle guards, transient expansion and preemption, explicit
 * dismissal, primary-switch debounce, and burst cooldown.
 */
object AppleIslandReducer {

    /** Caps retained tombstones so long-running sessions do not grow unbounded. */
    private const val MAX_TOMBSTONES = 128

    /** Minimum time a popped transient stays visible even when near the end of a burst cap. */
    private const val MIN_TRANSIENT_DURATION_MS = 300L

    /** Applies [event] to [state] and returns the next immutable [AppleIslandState]. */
    fun reduce(state: AppleIslandState, event: AppleEngineEvent): AppleIslandState = when (event) {
        is AppleEngineEvent.Upsert -> handleUpsert(state, event.activity, event.nowMs)
        is AppleEngineEvent.End -> handleEnd(state, event.id, event.revision, event.nowMs)
        is AppleEngineEvent.Transient -> handleTransient(state, event.alert, event.nowMs)
        is AppleEngineEvent.Expand -> handleExpand(state, event.id, event.nowMs)
        is AppleEngineEvent.Collapse -> handleCollapse(state, event.nowMs)
        is AppleEngineEvent.Dismiss -> handleDismiss(state, event.targetId, event.nowMs)
        is AppleEngineEvent.Hide -> state.copy(hidden = true, expandedId = null)
        is AppleEngineEvent.Show -> advanceTransients(pruneExpired(state.copy(hidden = false), event.nowMs), event.nowMs)
        is AppleEngineEvent.Tick -> advanceTransients(pruneExpired(state, event.nowMs), event.nowMs)
        is AppleEngineEvent.Resync -> handleResync(state, event.activities, event.nowMs)
        is AppleEngineEvent.ClearSource -> handleClearSource(state, event.source, event.nowMs)
    }

    /** Inserts or updates [incoming] while preserving start time and enforcing revision/tombstone guards. */
    private fun handleUpsert(
        state: AppleIslandState,
        incoming: AppleActivityRecord,
        nowMs: Long,
    ): AppleIslandState {
        if (state.tombstones.containsKey(incoming.id)) {
            return state
        }
        val existing = state.activities[incoming.id]
        if (existing != null && incoming.revision < existing.revision) {
            return state
        }

        if (!incoming.isDisplayable) {
            return handleEnd(state, incoming.id, incoming.revision, nowMs)
        }

        // Preserve original startedAt so frequent progress refreshes never reorder equal-priority tasks.
        val merged = if (existing != null) {
            incoming.copy(startedAt = existing.startedAt)
        } else {
            incoming
        }

        val nextActivities = state.activities + (merged.id to merged)
        val prevOrdered = AppleIslandScheduler.sortActivities(state.activities.values, state.config, nowMs)
        val prevPrimary = prevOrdered.firstOrNull()

        val nextExpandedId = if (state.expandedId != null && merged.urgent && merged.id != state.expandedId) {
            val expandedActivity = nextActivities[state.expandedId]
            val incomingPrio = state.config.priorityOf(merged.kind, merged.lifecycle)
            val expandedPrio = expandedActivity?.let { state.config.priorityOf(it.kind, it.lifecycle) } ?: Int.MIN_VALUE
            if (incomingPrio > expandedPrio) null else state.expandedId
        } else {
            state.expandedId
        }

        var next = state.copy(
            activities = nextActivities,
            expandedId = nextExpandedId,
        )
        next = applyPrimaryTracking(next, prevPrimary, nowMs)
        return pruneExpired(next, nowMs)
    }

    /** Removes [id], records its tombstone, collapses if it was expanded, and advances pending alerts. */
    private fun handleEnd(
        state: AppleIslandState,
        id: String,
        revision: Long,
        nowMs: Long,
    ): AppleIslandState {
        val existing = state.activities[id]
        if (existing != null && revision < existing.revision) {
            return state
        }
        val nextActivities = state.activities - id
        val recordedRev = maxOf(revision, existing?.revision ?: 0L, state.tombstones[id] ?: 0L)
        val nextTombstones = (state.tombstones + (id to recordedRev)).let { map ->
            if (map.size > MAX_TOMBSTONES) map.entries.drop(map.size - MAX_TOMBSTONES).associate { it.key to it.value }
            else map
        }
        val nextExpandedId = if (state.expandedId == id) null else state.expandedId
        val next = state.copy(
            activities = nextActivities,
            tombstones = nextTombstones,
            expandedId = nextExpandedId,
            lastPrimaryId = if (state.lastPrimaryId == id) null else state.lastPrimaryId,
        )
        return advanceTransients(pruneExpired(next, nowMs), nowMs)
    }

    /**
     * Enqueues or updates [alert] on the transient channel. If another card is currently expanded,
     * collapses it so newly arriving notifications are never blocked behind an expanded island.
     */
    private fun handleTransient(
        state: AppleIslandState,
        alert: AppleTransientAlert,
        nowMs: Long,
    ): AppleIslandState {
        var s = advanceTransients(pruneExpired(state, nowMs), nowMs)
        if (alert.expiresAt != null && alert.expiresAt <= nowMs) {
            return s
        }

        if (s.activeTransient?.dedupKey == alert.dedupKey) {
            val duration = alert.durationMs.coerceAtLeast(MIN_TRANSIENT_DURATION_MS)
            val updatedExpandedId = if (s.expandedId == s.activeTransient.id) alert.id else s.expandedId
            return s.copy(
                activeTransient = alert,
                activeTransientEndMs = nowMs + duration,
                expandedId = updatedExpandedId,
            )
        }

        if (s.expandedId != null) {
            // An expanded card must yield to incoming notifications instead of locking them out.
            s = s.copy(
                expandedId = null,
                activeTransient = null,
                activeTransientEndMs = 0L,
                transientBurstStartMs = null,
                transientCooldownUntilMs = 0L,
            )
        }

        val dedupQueue = s.transientQueue.filterNot { it.dedupKey == alert.dedupKey }
        val updatedQueue = (dedupQueue + alert).takeLast(s.config.transientMaxQueue)
        s = s.copy(transientQueue = updatedQueue)
        return advanceTransients(s, nowMs)
    }

    /** Expands either the currently visible transient alert or a displayable live activity by [id]. */
    private fun handleExpand(state: AppleIslandState, id: String, nowMs: Long): AppleIslandState {
        if (state.hidden) {
            return state
        }
        val s = pruneExpired(state, nowMs)
        val activeTransient = s.activeTransient
        if (activeTransient != null && activeTransient.id == id &&
            (s.activeTransientEndMs > nowMs || s.expandedId == id)
        ) {
            return s.copy(expandedId = id)
        }
        val target = s.activities[id]?.takeIf { it.isDisplayable } ?: return s
        return s.copy(expandedId = target.id)
    }

    /**
     * Collapses the currently expanded card. Collapsing a live activity preserves it in the pill;
     * collapsing an expanded transient clears that transient so queued alerts or music can surface.
     */
    private fun handleCollapse(state: AppleIslandState, nowMs: Long): AppleIslandState {
        val expandedId = state.expandedId ?: return state
        val collapsed = if (state.activeTransient?.id == expandedId) {
            state.copy(
                expandedId = null,
                activeTransient = null,
                activeTransientEndMs = 0L,
            )
        } else {
            state.copy(expandedId = null)
        }
        return advanceTransients(pruneExpired(collapsed, nowMs), nowMs)
    }

    /**
     * Explicitly dismisses whatever is currently shown — whether an expanded card, an active
     * transient alert, or a compact/minimal live activity.
     */
    private fun handleDismiss(
        state: AppleIslandState,
        targetId: String?,
        nowMs: Long,
    ): AppleIslandState {
        val s = pruneExpired(state, nowMs)
        val activeTransient = s.activeTransient
        val transientExpanded = activeTransient != null && s.expandedId == activeTransient.id
        val transientVisible = activeTransient != null && s.expandedId == null && s.activeTransientEndMs > nowMs
        if (transientExpanded || transientVisible) {
            val cleared = s.copy(
                expandedId = if (transientExpanded) null else s.expandedId,
                activeTransient = null,
                activeTransientEndMs = 0L,
                transientBurstStartMs = null,
            )
            return advanceTransients(cleared, nowMs)
        }

        val expandedActivityId = s.expandedId?.takeIf { s.activities.containsKey(it) }
        val resolvedId = expandedActivityId
            ?: targetId?.takeIf { s.activities.containsKey(it) }
            ?: AppleIslandScheduler.sortActivities(s.activities.values, s.config, nowMs).firstOrNull()?.id
            ?: return s

        val nextRevision = (s.activities[resolvedId]?.revision ?: 0L) + 1L
        return handleEnd(s, resolvedId, nextRevision, nowMs)
    }

    /** Replaces the live activity map with [snapshot], dropping stale tasks not present in it. */
    private fun handleResync(
        state: AppleIslandState,
        snapshot: List<AppleActivityRecord>,
        nowMs: Long,
    ): AppleIslandState {
        val nextActivities = snapshot
            .filter { it.isDisplayable && (it.expiresAt == null || it.expiresAt > nowMs) }
            .associateBy { it.id }
        val nextExpanded = state.expandedId?.takeIf {
            nextActivities.containsKey(it) || state.activeTransient?.id == it
        }
        return advanceTransients(
            state.copy(
                activities = nextActivities,
                expandedId = nextExpanded,
            ),
            nowMs,
        )
    }

    /** Drops all live activities owned by [source]. */
    private fun handleClearSource(
        state: AppleIslandState,
        source: String,
        nowMs: Long,
    ): AppleIslandState {
        val remaining = state.activities.filterValues { it.source != source }
        val nextExpanded = state.expandedId?.takeIf {
            remaining.containsKey(it) || state.activeTransient?.id == it
        }
        return advanceTransients(
            state.copy(
                activities = remaining,
                expandedId = nextExpanded,
            ),
            nowMs,
        )
    }

    /** Prunes expired live activities and queued transients while preserving expanded transients. */
    private fun pruneExpired(state: AppleIslandState, nowMs: Long): AppleIslandState {
        val validActivities = state.activities.filterValues {
            it.isDisplayable && (it.expiresAt == null || it.expiresAt > nowMs)
        }
        val nextExpanded = state.expandedId?.takeIf {
            validActivities.containsKey(it) || state.activeTransient?.id == it
        }
        val validQueue = state.transientQueue.filter { it.expiresAt == null || it.expiresAt > nowMs }
        return if (validActivities.size == state.activities.size &&
            nextExpanded == state.expandedId &&
            validQueue.size == state.transientQueue.size
        ) {
            state
        } else {
            state.copy(
                activities = validActivities,
                expandedId = nextExpanded,
                transientQueue = validQueue,
            )
        }
    }

    /**
     * Retires an expired transient alert (unless currently expanded) and pops the next queued
     * alert when not hidden, expanded, or in burst cooldown.
     */
    private fun advanceTransients(state: AppleIslandState, nowMs: Long): AppleIslandState {
        var s = state
        val isActiveTransientExpanded = s.activeTransient != null && s.expandedId == s.activeTransient.id
        if (!isActiveTransientExpanded && s.activeTransient != null && s.activeTransientEndMs <= nowMs) {
            val burstStart = s.transientBurstStartMs ?: nowMs
            val burstElapsed = nowMs - burstStart
            val hitBurstCap = s.transientQueue.isNotEmpty() && burstElapsed >= s.config.transientMaxContinuousMs
            s = s.copy(
                activeTransient = null,
                activeTransientEndMs = 0L,
                transientBurstStartMs = if (hitBurstCap || s.transientQueue.isEmpty()) null else burstStart,
                transientCooldownUntilMs = if (hitBurstCap) nowMs + s.config.transientCooldownMs else s.transientCooldownUntilMs,
            )
        }

        if (s.hidden || s.expandedId != null || s.activeTransient != null || s.transientQueue.isEmpty()) {
            return s
        }
        if (nowMs < s.transientCooldownUntilMs) {
            return s
        }

        val nextAlert = s.transientQueue.maxByOrNull { it.priority } ?: return s
        val remaining = s.transientQueue.filterNot { it === nextAlert }
        val duration = if (nextAlert.durationMs > 0L) nextAlert.durationMs else s.config.transientDurationMs
        val burstStart = s.transientBurstStartMs ?: nowMs
        // First alert in an idle channel keeps its full configured duration; subsequent queued alerts respect the burst cap.
        val endMs = if (s.transientBurstStartMs == null) {
            nowMs + duration.coerceAtLeast(MIN_TRANSIENT_DURATION_MS)
        } else {
            val maxEnd = burstStart + s.config.transientMaxContinuousMs
            minOf(nowMs + duration, maxEnd).coerceAtLeast(nowMs + MIN_TRANSIENT_DURATION_MS)
        }

        return s.copy(
            activeTransient = nextAlert,
            activeTransientEndMs = endMs,
            transientQueue = remaining,
            transientBurstStartMs = burstStart,
        )
    }

    /** Updates primary-activity debounce timestamps after live activity changes. */
    private fun applyPrimaryTracking(
        state: AppleIslandState,
        prevPrimary: AppleActivityRecord?,
        nowMs: Long,
    ): AppleIslandState {
        val nextOrdered = AppleIslandScheduler.sortActivities(state.activities.values, state.config, nowMs)
        val nextPrimary = nextOrdered.firstOrNull() ?: return state.copy(lastPrimaryId = null)
        if (prevPrimary == null || prevPrimary.id == nextPrimary.id) {
            return state.copy(
                lastPrimaryId = nextPrimary.id,
                lastPrimarySwitchMs = if (prevPrimary == null) nowMs else state.lastPrimarySwitchMs,
            )
        }
        val prevPrio = state.config.priorityOf(prevPrimary.kind, prevPrimary.lifecycle)
        val nextPrio = state.config.priorityOf(nextPrimary.kind, nextPrimary.lifecycle)
        val withinDebounce = (nowMs - state.lastPrimarySwitchMs) < state.config.primaryDebounceMs
        return if (!withinDebounce || nextPrio > prevPrio || nextPrimary.urgent) {
            state.copy(lastPrimaryId = nextPrimary.id, lastPrimarySwitchMs = nowMs)
        } else {
            state
        }
    }
}
