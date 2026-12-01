package com.ekoehler.expressivecutout.overlay

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.ui.graphics.Color
import com.ekoehler.expressivecutout.data.IslandStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SamsungNowBarTest {

    private fun fakeEvent(id: Long, label: String): IslandEvent = IslandEvent(
        id = id,
        icon = IslandIcon.Vector(Icons.Rounded.Notifications),
        label = label,
        accent = Color(0xFF6B66F0),
    )

    @Test
    fun emptyAndSingleActivityShowNoSideArcs() {
        val empty = SamsungStackState()
        assertFalse(empty.hasLeftArc)
        assertFalse(empty.hasRightArc)
        assertNull(empty.activeEntry)

        val single = empty.upsert(SamsungStackEntry(SLOT_TIMER, fakeEvent(1L, "Timer")))
        assertEquals(0, single.activeIndex)
        assertFalse(single.hasLeftArc)
        assertFalse(single.hasRightArc)
    }

    @Test
    fun twoActivitiesShowExactSideArcPerPosition() {
        var stack = SamsungStackState()
            .upsert(SamsungStackEntry(SLOT_TIMER, fakeEvent(1L, "Timer")))
            .upsert(SamsungStackEntry(SLOT_MUSIC, fakeEvent(2L, "Music")))

        // Active at index 1 (rightmost): left arc only
        assertEquals(1, stack.activeIndex)
        assertTrue(stack.hasLeftArc)
        assertFalse(stack.hasRightArc)

        // Swipe right (delta = -1) pulls left sibling into focus -> index 0: right arc only
        stack = stack.moveBy(-1)
        assertEquals(0, stack.activeIndex)
        assertEquals(SLOT_TIMER, stack.activeEntry?.slotKey)
        assertFalse(stack.hasLeftArc)
        assertTrue(stack.hasRightArc)

        // Swiping further right clamps at 0
        assertEquals(stack, stack.moveBy(-1))
    }

    @Test
    fun threeActivitiesMiddleItemShowsBothArcs() {
        var stack = SamsungStackState()
            .upsert(SamsungStackEntry(SLOT_TIMER, fakeEvent(1L, "Timer")))
            .upsert(SamsungStackEntry("notif:remote", fakeEvent(2L, "Remote")))
            .upsert(SamsungStackEntry(SLOT_MUSIC, fakeEvent(3L, "Music")))

        // Active at index 2 -> left arc only
        assertEquals(2, stack.activeIndex)
        assertTrue(stack.hasLeftArc)
        assertFalse(stack.hasRightArc)

        // Move to middle index 1 ("Remote") -> BOTH arcs visible (1:1 Samsung reference)
        stack = stack.moveBy(-1)
        assertEquals(1, stack.activeIndex)
        assertEquals("notif:remote", stack.activeEntry?.slotKey)
        assertTrue(stack.hasLeftArc)
        assertTrue(stack.hasRightArc)

        // Move left to index 0 ("Timer") -> right arc only
        stack = stack.moveBy(-1)
        assertEquals(0, stack.activeIndex)
        assertFalse(stack.hasLeftArc)
        assertTrue(stack.hasRightArc)

        // Move back right (delta = +1) -> middle again -> both arcs
        stack = stack.moveBy(+1)
        assertEquals(1, stack.activeIndex)
        assertTrue(stack.hasLeftArc)
        assertTrue(stack.hasRightArc)
    }

    @Test
    fun inPlaceUpdatePreservesOrderAndFocus() {
        val initial = SamsungStackState()
            .upsert(SamsungStackEntry(SLOT_TIMER, fakeEvent(1L, "12:58")))
            .upsert(SamsungStackEntry(SLOT_MUSIC, fakeEvent(2L, "Song A")))
            .moveBy(-1) // Focus on Timer (index 0)

        // Background music track update must not steal focus away from Timer
        val updated = initial.upsert(
            SamsungStackEntry(SLOT_MUSIC, fakeEvent(3L, "Song B")),
            focusNew = false,
            focusUpdated = false,
        )
        assertEquals(2, updated.entries.size)
        assertEquals(0, updated.activeIndex)
        assertEquals("12:58", updated.activeEntry?.event?.label)
        assertEquals("Song B", updated.entries[1].event.label)
    }

    @Test
    fun removingSiblingDropsArcsWhenDownToOne() {
        var stack = SamsungStackState()
            .upsert(SamsungStackEntry(SLOT_TIMER, fakeEvent(1L, "Timer")))
            .upsert(SamsungStackEntry(SLOT_MUSIC, fakeEvent(2L, "Music")))

        stack = stack.removeBySlot(SLOT_MUSIC)
        assertEquals(1, stack.entries.size)
        assertEquals(0, stack.activeIndex)
        assertEquals(SLOT_TIMER, stack.activeEntry?.slotKey)
        assertFalse(stack.hasLeftArc)
        assertFalse(stack.hasRightArc)

        stack = stack.removeBySlot(SLOT_TIMER)
        assertTrue(stack.entries.isEmpty())
        assertEquals(-1, stack.activeIndex)
    }

    @Test
    fun sideArcGeometryIsConcentricAndValid() {
        val density = 3f
        val pillHeightPx = 34f * density
        val geom = samsungSideArcGeometry(pillHeightPx = pillHeightPx, density = density)
        assertEquals(pillHeightPx / 2f, geom.pillRadiusPx, 0.001f)
        assertTrue(geom.gapPx > 0f)
        assertTrue(geom.thicknessPx > 0f)
        assertTrue(geom.innerRadiusPx > geom.pillRadiusPx)
        assertTrue(geom.outerRadiusPx > geom.innerRadiusPx)
        assertTrue(samsungSideArcOverhangDp(34) > 5f)
    }

    @Test
    fun alwaysShowSideArcsToggleOnlyDecoratesSingleActivity() {
        // Off: strict original Samsung dynamic rule
        assertEquals(false to false, samsungSideArcVisibility(false, false, alwaysShowForSingle = false))
        assertEquals(true to false, samsungSideArcVisibility(true, false, alwaysShowForSingle = false))
        assertEquals(false to true, samsungSideArcVisibility(false, true, alwaysShowForSingle = false))
        assertEquals(true to true, samsungSideArcVisibility(true, true, alwaysShowForSingle = false))

        // On: single activity gets decorative arcs on both sides; multi-activity still follows true stack position
        assertEquals(true to true, samsungSideArcVisibility(false, false, alwaysShowForSingle = true))
        assertEquals(true to false, samsungSideArcVisibility(true, false, alwaysShowForSingle = true))
        assertEquals(false to true, samsungSideArcVisibility(false, true, alwaysShowForSingle = true))
        assertEquals(true to true, samsungSideArcVisibility(true, true, alwaysShowForSingle = true))
    }

    @Test
    fun islandStyleSerializationRoundTrip() {
        assertEquals(IslandStyle.STANDARD, IslandStyle.deserialize("STANDARD"))
        assertEquals(IslandStyle.SAMSUNG_NOW_BAR, IslandStyle.deserialize("SAMSUNG_NOW_BAR"))
        assertNull(IslandStyle.deserialize("UNKNOWN"))
        assertNull(IslandStyle.deserialize(null))
    }
}
