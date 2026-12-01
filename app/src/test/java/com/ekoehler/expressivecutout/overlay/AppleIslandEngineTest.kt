package com.ekoehler.expressivecutout.overlay

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Acceptance test suite verifying DYNAMIC_ISLAND_SPEC Section 11 (T01–T10, T12, T15, T18).
 */
class AppleIslandEngineTest {

    private fun event(id: Long, title: String) = IslandEvent(
        id = id,
        icon = IslandIcon.Vector(Icons.Rounded.Notifications),
        label = title,
        accent = Color(0xFF38BDF8),
    )

    private fun record(
        id: String,
        kind: AppleActivityKind,
        title: String,
        startedAt: Long,
        revision: Long = 1L,
        lifecycle: AppleActivityLifecycle = AppleActivityLifecycle.ACTIVE,
        source: String = "pkg.$id",
        urgent: Boolean = false,
    ) = AppleActivityRecord(
        id = id,
        source = source,
        kind = kind,
        lifecycle = lifecycle,
        title = title,
        startedAt = startedAt,
        updatedAt = startedAt,
        revision = revision,
        urgent = urgent,
        event = event(id.hashCode().toLong(), title),
    )

    @Test
    fun t01_idleWhenNoActivities() {
        val state = AppleIslandState()
        val vm = state.toViewModel(nowMs = 1_000L)
        assertEquals(AppleIslandPresentation.IDLE, vm.presentation)
        assertNull(vm.primary)
        assertNull(vm.activeEvent)
    }

    @Test
    fun t02_t03_t04_mediaThenTimerThenTimerEnds() {
        var s = AppleIslandState()
        // T02: music starts -> compact
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("music:1", AppleActivityKind.MEDIA, "Song", 1_000L), 1_000L))
        var vm = s.toViewModel(1_000L)
        assertEquals(AppleIslandPresentation.COMPACT, vm.presentation)
        assertEquals("music:1", vm.primary?.id)

        // T03: timer starts during music -> minimal; timer (70) beats media (60)
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("timer:1", AppleActivityKind.TIMER, "05:00", 2_000L), 2_000L))
        vm = s.toViewModel(2_000L)
        assertEquals(AppleIslandPresentation.MINIMAL, vm.presentation)
        assertEquals("timer:1", vm.primary?.id)
        assertEquals("music:1", vm.secondary?.id)

        // T04: timer ends -> media returns to compact primary
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.End("timer:1", revision = 2L, nowMs = 3_000L))
        vm = s.toViewModel(3_000L)
        assertEquals(AppleIslandPresentation.COMPACT, vm.presentation)
        assertEquals("music:1", vm.primary?.id)
        assertNull(vm.secondary)
    }

    @Test
    fun navigationPriorityBeatsTimerAndMusic() {
        var s = AppleIslandState()
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("music:1", AppleActivityKind.MEDIA, "Song", 1_000L), 1_000L))
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("timer:1", AppleActivityKind.TIMER, "05:00", 2_000L), 2_000L))
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("nav:amap", AppleActivityKind.NAVIGATION, "200米左转", 3_000L), 3_000L))
        val vm = s.toViewModel(3_000L)
        assertEquals(AppleIslandPresentation.MINIMAL, vm.presentation)
        assertEquals("nav:amap", vm.primary?.id)
        assertEquals("timer:1", vm.secondary?.id)
        assertEquals(listOf("nav:amap", "timer:1", "music:1"), vm.orderedActivities.map { it.id })
    }

    @Test
    fun t05_transientAlertExpiresAndRestoresLatestBackgroundState() {
        var s = AppleIslandState()
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("music:1", AppleActivityKind.MEDIA, "Track A", 1_000L, revision = 1L), 1_000L))
        val chargeAlert = AppleTransientAlert(
            id = "charge:1",
            dedupKey = "charging",
            durationMs = 1_800L,
            createdAt = 2_000L,
            event = event(99L, "Charging 80%"),
        )
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Transient(chargeAlert, nowMs = 2_000L))
        assertEquals(AppleIslandPresentation.TRANSIENT, s.toViewModel(2_500L).presentation)

        // While charging transient is up, music updates to Track B in the background
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("music:1", AppleActivityKind.MEDIA, "Track B", 2_600L, revision = 2L), 2_600L))
        assertEquals(AppleIslandPresentation.TRANSIENT, s.toViewModel(3_000L).presentation)

        // Transient expires at 3800ms -> restores latest Track B (not stale Track A)
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Tick(nowMs = 3_900L))
        val vm = s.toViewModel(3_900L)
        assertEquals(AppleIslandPresentation.COMPACT, vm.presentation)
        assertEquals("Track B", vm.primary?.title)
    }

    @Test
    fun t06_t07_t08_expandedProtectedUntilTargetEndsAndCollapsePreservesTask() {
        var s = AppleIslandState()
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("music:1", AppleActivityKind.MEDIA, "Song", 1_000L), 1_000L))
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Expand("music:1", nowMs = 1_500L))
        assertEquals(AppleIslandPresentation.EXPANDED, s.toViewModel(1_500L).presentation)

        // T06: non-urgent event (timer) arrives while expanded -> does NOT interrupt expanded card
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("timer:1", AppleActivityKind.TIMER, "03:00", 2_000L), 2_000L))
        assertEquals(AppleIslandPresentation.EXPANDED, s.toViewModel(2_000L).presentation)
        assertEquals("music:1", s.toViewModel(2_000L).expanded?.id)

        // T08: collapse does NOT end the activity
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Collapse(nowMs = 2_500L))
        assertEquals(AppleIslandPresentation.MINIMAL, s.toViewModel(2_500L).presentation)
        assertEquals(2, s.activities.size)

        // Re-expand music, then end music (T07) -> auto-collapses and falls back to timer
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Expand("music:1", nowMs = 3_000L))
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.End("music:1", revision = 2L, nowMs = 3_500L))
        val vm = s.toViewModel(3_500L)
        assertEquals(AppleIslandPresentation.COMPACT, vm.presentation)
        assertEquals("timer:1", vm.primary?.id)
    }

    @Test
    fun t09_endedActivityCannotBeResurrectedByLateUpsert() {
        var s = AppleIslandState()
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("timer:1", AppleActivityKind.TIMER, "01:00", 1_000L, revision = 1L), 1_000L))
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.End("timer:1", revision = 2L, nowMs = 2_000L))
        // Late upsert with same ID is ignored
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("timer:1", AppleActivityKind.TIMER, "00:59", 2_500L, revision = 3L), 2_500L))
        assertEquals(AppleIslandPresentation.IDLE, s.toViewModel(2_500L).presentation)
    }

    @Test
    fun t10_samePriorityFrequentUpdatesKeepStableOrder() {
        var s = AppleIslandState()
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("prog:a", AppleActivityKind.PROGRESS, "A", 1_000L, revision = 1L), 1_000L))
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("prog:b", AppleActivityKind.PROGRESS, "B", 2_000L, revision = 1L), 2_000L))
        // Rapid updates to B must not leapfrog A
        for (rev in 2L..6L) {
            s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("prog:b", AppleActivityKind.PROGRESS, "B $rev", 2_000L + rev * 100, revision = rev), 2_000L + rev * 100))
        }
        val vm = s.toViewModel(3_000L)
        assertEquals("prog:a", vm.primary?.id)
        assertEquals("prog:b", vm.secondary?.id)
    }

    @Test
    fun t12_clearSourceRemovesActivitiesImmediately() {
        var s = AppleIslandState()
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("nav:amap", AppleActivityKind.NAVIGATION, "左转", 1_000L, source = "com.autonavi.minimap"), 1_000L))
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.ClearSource("com.autonavi.minimap", nowMs = 2_000L))
        assertEquals(AppleIslandPresentation.IDLE, s.toViewModel(2_000L).presentation)
    }

    @Test
    fun t15_resyncDropsGhostTasks() {
        var s = AppleIslandState()
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("ghost:1", AppleActivityKind.TIMER, "Ghost", 1_000L), 1_000L))
        val live = record("nav:amap", AppleActivityKind.NAVIGATION, "300米直行", 2_000L)
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Resync(listOf(live), nowMs = 2_000L))
        val vm = s.toViewModel(2_000L)
        assertEquals(AppleIslandPresentation.COMPACT, vm.presentation)
        assertEquals("nav:amap", vm.primary?.id)
        assertEquals(1, s.activities.size)
    }

    @Test
    fun t18_pausedMediaDropsBelowProgressAndResumesAbove() {
        var s = AppleIslandState()
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("prog:1", AppleActivityKind.PROGRESS, "Download", 1_000L), 1_000L))
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("music:1", AppleActivityKind.MEDIA, "Song", 2_000L, revision = 1L, lifecycle = AppleActivityLifecycle.ACTIVE), 2_000L))
        // Playing media (60) > Progress (50)
        assertEquals("music:1", s.toViewModel(2_000L).primary?.id)

        // Pause media -> Paused media (30) < Progress (50)
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("music:1", AppleActivityKind.MEDIA, "Song", 2_000L, revision = 2L, lifecycle = AppleActivityLifecycle.PAUSED), 3_000L))
        assertEquals("prog:1", s.toViewModel(3_000L).primary?.id)

        // Resume media -> Playing media (60) > Progress (50)
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("music:1", AppleActivityKind.MEDIA, "Song", 2_000L, revision = 3L, lifecycle = AppleActivityLifecycle.ACTIVE), 4_000L))
        assertEquals("music:1", s.toViewModel(4_000L).primary?.id)
    }

    @Test
    fun transientBurstRespectsFourSecondCapAndOneSecondCooldown() {
        var s = AppleIslandState()
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Upsert(record("music:1", AppleActivityKind.MEDIA, "Song", 500L), 500L))
        // Queue 3 alerts back to back (each 1800ms -> 5400ms total > 4000ms cap)
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Transient(AppleTransientAlert("a1", "k1", 1, 1_800L, 1_000L, event = event(1, "A1")), 1_000L))
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Transient(AppleTransientAlert("a2", "k2", 1, 1_800L, 1_100L, event = event(2, "A2")), 1_100L))
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Transient(AppleTransientAlert("a3", "k3", 1, 1_800L, 1_200L, event = event(3, "A3")), 1_200L))

        // At 2800ms -> a1 expires, a2 starts (capped to end at 5000ms = burstStart 1000 + 4000)
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Tick(2_800L))
        assertEquals("a2", s.toViewModel(2_900L).transient?.id)

        // At 5000ms -> burst cap hit! Enters 1000ms cooldown -> returns to base music state even though a3 is queued!
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Tick(5_000L))
        assertEquals(AppleIslandPresentation.COMPACT, s.toViewModel(5_500L).presentation)
        assertEquals("music:1", s.toViewModel(5_500L).primary?.id)

        // At 6000ms -> cooldown ends, a3 may now show
        s = AppleIslandReducer.reduce(s, AppleEngineEvent.Tick(6_000L))
        assertEquals("a3", s.toViewModel(6_100L).transient?.id)
    }
}
