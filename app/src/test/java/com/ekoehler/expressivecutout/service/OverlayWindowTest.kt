package com.ekoehler.expressivecutout.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks which windows [CutoutAccessibilityService] treats as drawn over the foreground app. */
class OverlayWindowTest {

    /** The volume popup and the notification shade leave the app underneath in front. */
    @Test
    fun testSystemUiIsOverlayWhenUnlocked() {
        assertTrue(isOverlay(SYSTEM_UI, isKeyguardLocked = false))
    }

    /** The lock screen does replace the app that was in front. */
    @Test
    fun testSystemUiIsNotOverlayWhenLocked() {
        assertFalse(isOverlay(SYSTEM_UI, isKeyguardLocked = true))
    }

    /** The setting holds a component name, so only its package part has to match. */
    @Test
    fun testCurrentKeyboardIsOverlay() {
        assertTrue(isOverlay("com.example.keyboard"))
    }

    /** With no keyboard configured, an app must still count as a real switch. */
    @Test
    fun testMissingKeyboardSettingMatchesNothing() {
        assertFalse(isOverlay("com.example.keyboard", keyboard = null))
    }

    /** Any other package is a real app switch. */
    @Test
    fun testOrdinaryAppIsNotOverlay() {
        assertFalse(isOverlay("com.example.player"))
    }

    /** Calls the service's rule with an unlocked phone and a keyboard set, unless overridden. */
    private fun isOverlay(
        pkg: String,
        isKeyguardLocked: Boolean = false,
        keyboard: String? = "com.example.keyboard/.KeyboardService",
    ): Boolean = CutoutAccessibilityService.isOverlayWindow(pkg, isKeyguardLocked, keyboard)

    private companion object {
        /** Package name of Android's own system interface. */
        const val SYSTEM_UI = "com.android.systemui"
    }
}
