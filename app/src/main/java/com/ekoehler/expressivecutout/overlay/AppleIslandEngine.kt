package com.ekoehler.expressivecutout.overlay

/**
 * Activity categories defined in DYNAMIC_ISLAND_SPEC Section 4 & 6.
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

/** Lifecycle of a tracked activity, independent from UI presentation. */
enum class AppleActivityLifecycle {
    ACTIVE,
    PAUSED,
    ENDED,
    EXPIRED,
}

/** Presentation state derived deterministically from [AppleIslandState]. */
enum class AppleIslandPresentation {
    IDLE,
    COMPACT,
    MINIMAL,
    EXPANDED,
    TRANSIENT,
    HIDDEN,
}

/**
 * Centralised, configurable scheduling and timing parameters (DYNAMIC_ISLAND_SPEC Sections 6, 7 & 14).
 * These are design defaults for our Android implementation, not Apple internal constants.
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
 * Single live activity tracked by [AppleIslandStore].
 * [revision] increases monotonically per [id] so out-of-order stale updates are rejected.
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
    val isDisplayable: Boolean
        get() = lifecycle == AppleActivityLifecycle.ACTIVE || lifecycle == AppleActivityLifecycle.PAUSED
}

/** Short-lived status toast (charging plugged in, Wi-Fi connected, etc.) on the independent transient channel. */
data class AppleTransientAlert(
    val id: String,
    val dedupKey: String,
    val priority: Int = 0,
    val durationMs: Long = 1_800L,
    val createdAt: Long,
    val expiresAt: Long? = null,
    val event: IslandEvent,
)

/** Serial reducer inputs (DYNAMIC_ISLAND_SPEC Section 4). */
sealed interface AppleEngineEvent {
    data class Upsert(val activity: AppleActivityRecord, val nowMs: Long) : AppleEngineEvent
    data class End(val id: String, val revision: Long, val nowMs: Long) : AppleEngineEvent
    data class Transient(val alert: AppleTransientAlert, val nowMs: Long) : AppleEngineEvent
    data class Expand(val id: String, val nowMs: Long) : AppleEngineEvent
    data class Collapse(val nowMs: Long) : AppleEngineEvent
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
    val transient: AppleTransientAlert? = null,
) {
    val activeEvent: IslandEvent?
        get() = when (presentation) {
            AppleIslandPresentation.HIDDEN, AppleIslandPresentation.IDLE -> null
            AppleIslandPresentation.EXPANDED -> expanded?.event
            AppleIslandPresentation.TRANSIENT -> transient?.event
            AppleIslandPresentation.COMPACT, AppleIslandPresentation.MINIMAL -> primary?.event
        }
}

/**
 * Complete immutable state of the Apple Dynamic Island engine.
 * All transitions are pure via [AppleIslandReducer.reduce], making every rule deterministically testable.
 */
data class AppleIslandState(
    val config: AppleIslandConfig = AppleIslandConfig(),
    val hidden: Boolean = false,
    val activities: Map<String, AppleActivityRecord> = emptyMap(),
    /** Tombstones (`id -> lastRevision`) prevent late UPSERTs from resurrecting ended tasks (T09). */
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
    fun toViewModel(nowMs: Long = 0L): AppleIslandViewModel =
        AppleIslandScheduler.deriveViewModel(this, nowMs)
}

/**
 * Pure priority scheduler and presentation state machine (DYNAMIC_ISLAND_SPEC Sections 5 & 6).
 */
object AppleIslandScheduler {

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

    fun deriveViewModel(state: AppleIslandState, nowMs: Long): AppleIslandViewModel {
        if (state.hidden) {
            return AppleIslandViewModel(presentation = AppleIslandPresentation.HIDDEN)
        }
        val ordered = sortActivities(state.activities.values, state.config, nowMs)
        val primary = ordered.firstOrNull()
        val secondary = ordered.getOrNull(1)

        // Priority: HIDDEN > EXPANDED > TRANSIENT > MINIMAL/COMPACT > IDLE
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
 * Serial state reducer implementing all lifecycle, debounce, expanded-protection, and transient
 * burst/cooldown guarantees from DYNAMIC_ISLAND_SPEC.
 */
object AppleIslandReducer {

    private const val MAX_TOMBSTONES = 128

    fun reduce(state: AppleIslandState, event: AppleEngineEvent): AppleIslandState = when (event) {
        is AppleEngineEvent.Upsert -> handleUpsert(state, event.activity, event.nowMs)
        is AppleEngineEvent.End -> handleEnd(state, event.id, event.revision, event.nowMs)
        is AppleEngineEvent.Transient -> handleTransient(state, event.alert, event.nowMs)
        is AppleEngineEvent.Expand -> handleExpand(state, event.id, event.nowMs)
        is AppleEngineEvent.Collapse -> state.copy(expandedId = null)
        is AppleEngineEvent.Hide -> state.copy(hidden = true, expandedId = null)
        is AppleEngineEvent.Show -> advanceTransients(pruneExpired(state.copy(hidden = false), event.nowMs), event.nowMs)
        is AppleEngineEvent.Tick -> advanceTransients(pruneExpired(state, event.nowMs), event.nowMs)
        is AppleEngineEvent.Resync -> handleResync(state, event.activities, event.nowMs)
        is AppleEngineEvent.ClearSource -> handleClearSource(state, event.source, event.nowMs)
    }

    private fun handleUpsert(
        state: AppleIslandState,
        incoming: AppleActivityRecord,
        nowMs: Long,
    ): AppleIslandState {
        // Tombstone guard (T09): never resurrect an already ended activity ID.
        if (state.tombstones.containsKey(incoming.id)) return state
        val existing = state.activities[incoming.id]
        // Reject stale/duplicate revisions.
        if (existing != null && incoming.revision < existing.revision) return state

        if (!incoming.isDisplayable) {
            return handleEnd(state, incoming.id, incoming.revision, nowMs)
        }

        // Preserve original startedAt so frequent refreshes never destabilise same-priority ordering (T10).
        val merged = if (existing != null) {
            incoming.copy(startedAt = existing.startedAt)
        } else {
            incoming
        }

        val nextActivities = state.activities + (merged.id to merged)
        val prevOrdered = AppleIslandScheduler.sortActivities(state.activities.values, state.config, nowMs)
        val prevPrimary = prevOrdered.firstOrNull()

        // Urgent higher-priority arrival (e.g. incoming call) may interrupt an expanded card (Section 5).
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

    private fun handleEnd(
        state: AppleIslandState,
        id: String,
        revision: Long,
        nowMs: Long,
    ): AppleIslandState {
        val existing = state.activities[id]
        if (existing != null && revision < existing.revision) return state
        val nextActivities = state.activities - id
        val recordedRev = maxOf(revision, existing?.revision ?: 0L, state.tombstones[id] ?: 0L)
        val nextTombstones = (state.tombstones + (id to recordedRev)).let { map ->
            if (map.size > MAX_TOMBSTONES) map.entries.drop(map.size - MAX_TOMBSTONES).associate { it.key to it.value }
            else map
        }
        // T07: If the expanded target ends, collapse automatically and recompute base state.
        val nextExpandedId = if (state.expandedId == id) null else state.expandedId
        val next = state.copy(
            activities = nextActivities,
            tombstones = nextTombstones,
            expandedId = nextExpandedId,
            lastPrimaryId = if (state.lastPrimaryId == id) null else state.lastPrimaryId,
        )
        return advanceTransients(pruneExpired(next, nowMs), nowMs)
    }

    private fun handleTransient(
        state: AppleIslandState,
        alert: AppleTransientAlert,
        nowMs: Long,
    ): AppleIslandState {
        var s = advanceTransients(pruneExpired(state, nowMs), nowMs)
        if (alert.expiresAt != null && alert.expiresAt <= nowMs) return s

        // Deduplicate against currently active transient or queued transients.
        if (s.activeTransient?.dedupKey == alert.dedupKey) {
            val duration = alert.durationMs.coerceAtLeast(300L)
            return s.copy(
                activeTransient = alert,
                activeTransientEndMs = nowMs + duration,
            )
        }
        val dedupQueue = s.transientQueue.filterNot { it.dedupKey == alert.dedupKey }
        val updatedQueue = (dedupQueue + alert).takeLast(s.config.transientMaxQueue)
        s = s.copy(transientQueue = updatedQueue)
        return advanceTransients(s, nowMs)
    }

    private fun handleExpand(state: AppleIslandState, id: String, nowMs: Long): AppleIslandState {
        if (state.hidden) return state
        val s = pruneExpired(state, nowMs)
        val target = s.activities[id]?.takeIf { it.isDisplayable } ?: return s
        return s.copy(expandedId = target.id)
    }

    private fun handleResync(
        state: AppleIslandState,
        snapshot: List<AppleActivityRecord>,
        nowMs: Long,
    ): AppleIslandState {
        val nextActivities = snapshot
            .filter { it.isDisplayable && (it.expiresAt == null || it.expiresAt > nowMs) }
            .associateBy { it.id }
        val nextExpanded = state.expandedId?.takeIf { nextActivities.containsKey(it) }
        return advanceTransients(
            state.copy(
                activities = nextActivities,
                expandedId = nextExpanded,
            ),
            nowMs,
        )
    }

    private fun handleClearSource(
        state: AppleIslandState,
        source: String,
        nowMs: Long,
    ): AppleIslandState {
        val remaining = state.activities.filterValues { it.source != source }
        val nextExpanded = state.expandedId?.takeIf { remaining.containsKey(it) }
        return advanceTransients(
            state.copy(
                activities = remaining,
                expandedId = nextExpanded,
            ),
            nowMs,
        )
    }

    private fun pruneExpired(state: AppleIslandState, nowMs: Long): AppleIslandState {
        val validActivities = state.activities.filterValues {
            it.isDisplayable && (it.expiresAt == null || it.expiresAt > nowMs)
        }
        val nextExpanded = state.expandedId?.takeIf { validActivities.containsKey(it) }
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

    private fun advanceTransients(state: AppleIslandState, nowMs: Long): AppleIslandState {
        var s = state
        // Expire finished active transient.
        if (s.activeTransient != null && s.activeTransientEndMs <= nowMs) {
            val burstStart = s.transientBurstStartMs ?: nowMs
            val burstElapsed = nowMs - burstStart
            val hitBurstCap = burstElapsed >= s.config.transientMaxContinuousMs
            s = s.copy(
                activeTransient = null,
                activeTransientEndMs = 0L,
                transientBurstStartMs = if (hitBurstCap || s.transientQueue.isEmpty()) null else burstStart,
                transientCooldownUntilMs = if (hitBurstCap) nowMs + s.config.transientCooldownMs else s.transientCooldownUntilMs,
            )
        }

        // Do not start a new transient while hidden, expanded, already displaying one, or in burst cooldown.
        if (s.hidden || s.expandedId != null || s.activeTransient != null || s.transientQueue.isEmpty()) {
            return s
        }
        if (nowMs < s.transientCooldownUntilMs) {
            return s
        }

        // Pop highest-priority queued transient (FIFO within same priority).
        val nextAlert = s.transientQueue.maxByOrNull { it.priority } ?: return s
        val remaining = s.transientQueue.filterNot { it === nextAlert }
        val duration = if (nextAlert.durationMs > 0L) nextAlert.durationMs else s.config.transientDurationMs
        val burstStart = s.transientBurstStartMs ?: nowMs
        // Respect remaining burst allowance so a burst never exceeds transientMaxContinuousMs.
        val maxEnd = burstStart + s.config.transientMaxContinuousMs
        val endMs = minOf(nowMs + duration, maxEnd).coerceAtLeast(nowMs + 300L)

        return s.copy(
            activeTransient = nextAlert,
            activeTransientEndMs = endMs,
            transientQueue = remaining,
            transientBurstStartMs = burstStart,
        )
    }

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
        // Higher priority or urgent skips debounce; equal-priority switch within debounce keeps previous startedAt advantage.
        return if (!withinDebounce || nextPrio > prevPrio || nextPrimary.urgent) {
            state.copy(lastPrimaryId = nextPrimary.id, lastPrimarySwitchMs = nowMs)
        } else {
            state
        }
    }
}
