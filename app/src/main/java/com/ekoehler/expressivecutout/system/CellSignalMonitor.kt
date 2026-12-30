package com.ekoehler.expressivecutout.system

import android.content.Context
import android.os.Build
import android.telephony.PhoneStateListener
import android.telephony.ServiceState
import android.telephony.SignalStrength
import android.telephony.SubscriptionManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.getSystemService
import com.ekoehler.expressivecutout.events.CellBus
import com.ekoehler.expressivecutout.events.CellStatus
import com.ekoehler.expressivecutout.permissions.Permissions

/**
 * Watches the mobile signal of the default data SIM and publishes it to [CellBus]. The signal
 * level needs no permission; the network label (5G, 4G, …) is read only while the optional
 * READ_PHONE_STATE grant is held. Paired [start] / [stop].
 */
class CellSignalMonitor(private val context: Context) {

    /**
     * The registered listener, held as [Any] because its type is version-dependent: a
     * [TelephonyCallback] on Android 12+ and a [PhoneStateListener] below it. Null while stopped.
     */
    private var listener: Any? = null

    /** The telephony manager the listener is registered on, kept so [stop] unregisters from the same SIM. */
    private var telephony: TelephonyManager? = null

    private var level: Int? = null
    private var inService = true
    private var displayOverride: Int = TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE

    /**
     * Registers for signal changes on the default data SIM. Safe to call again: a second call
     * keeps the registration in place. A failure is logged and leaves the widget without a reading.
     */
    fun start() {
        if (listener != null) {
            return
        }
        val base = context.getSystemService<TelephonyManager>() ?: return
        val manager = runCatching {
            base.createForSubscriptionId(SubscriptionManager.getDefaultDataSubscriptionId())
        }.getOrDefault(base)
        val withLabel = Permissions.isPhoneStateGranted(context)

        val registered: Any = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (withLabel) LabelledCallback(manager) else SignalCallback(manager)
        } else {
            legacyListener(manager)
        }

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                manager.registerTelephonyCallback(context.mainExecutor, registered as TelephonyCallback)
            } else {
                @Suppress("DEPRECATION")
                manager.listen(registered as PhoneStateListener, LEGACY_EVENTS)
            }
            listener = registered
            telephony = manager
        }.onFailure { Log.w(TAG, "Cell signal unavailable; the Network widget stays hidden", it) }
    }

    /** Unregisters, forgets the last reading and publishes null so the widget disappears. */
    fun stop() {
        val registered = listener
        val manager = telephony
        listener = null
        telephony = null
        level = null
        inService = true
        displayOverride = TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE
        CellBus.publish(null)
        if (registered == null || manager == null) {
            return
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                manager.unregisterTelephonyCallback(registered as TelephonyCallback)
            } else {
                @Suppress("DEPRECATION")
                manager.listen(registered as PhoneStateListener, PhoneStateListener.LISTEN_NONE)
            }
        }.onFailure { Log.w(TAG, "Failed to drop the cell signal listener", it) }
    }

    /** API 31+ listener for signal strength and service state, without the network label. */
    private open inner class SignalCallback(protected val manager: TelephonyManager) :
        TelephonyCallback(),
        TelephonyCallback.SignalStrengthsListener,
        TelephonyCallback.ServiceStateListener {

        override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
            level = signalStrength.level
            publish(manager)
        }

        override fun onServiceStateChanged(serviceState: ServiceState) {
            inService = serviceState.state == ServiceState.STATE_IN_SERVICE
            publish(manager)
        }
    }

    /** API 31+ listener that also follows the display info, which carries the real 5G state. */
    private inner class LabelledCallback(manager: TelephonyManager) :
        SignalCallback(manager),
        TelephonyCallback.DisplayInfoListener {

        override fun onDisplayInfoChanged(telephonyDisplayInfo: TelephonyDisplayInfo) {
            displayOverride = telephonyDisplayInfo.overrideNetworkType
            publish(manager)
        }
    }

    /**
     * Below Android 12: a [PhoneStateListener] reading the same values. ponytail: 5G non-standalone
     * shows as 4G here because display info is unavailable on API 29, upgrade by minSdk 30.
     */
    @Suppress("DEPRECATION")
    private fun legacyListener(manager: TelephonyManager) = object : PhoneStateListener() {
        override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
            level = signalStrength.level
            publish(manager)
        }

        override fun onServiceStateChanged(serviceState: ServiceState) {
            inService = serviceState.state == ServiceState.STATE_IN_SERVICE
            publish(manager)
        }
    }

    /** Combines the last signal, service and type readings into one [CellBus] update. */
    private fun publish(manager: TelephonyManager) {
        val current = level
        if (current == null || !inService) {
            CellBus.publish(null)
            return
        }
        val label = if (Permissions.isPhoneStateGranted(context)) {
            val type = runCatching { manager.dataNetworkType }.getOrDefault(TelephonyManager.NETWORK_TYPE_UNKNOWN)
            labelFor(type, displayOverride)
        } else {
            null
        }
        CellBus.publish(CellStatus(current.coerceIn(0, MAX_LEVEL), label))
    }

    /** Maps a data network type and the display override to the short label, or null when unknown. */
    private fun labelFor(type: Int, displayOverride: Int): String? = when {
        displayOverride == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA ||
            displayOverride == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED -> LABEL_5G
        displayOverride == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA -> LABEL_4G_PLUS
        else -> when (type) {
            TelephonyManager.NETWORK_TYPE_NR -> LABEL_5G
            TelephonyManager.NETWORK_TYPE_LTE -> LABEL_4G
            TelephonyManager.NETWORK_TYPE_HSPAP -> LABEL_H_PLUS
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA -> LABEL_H
            TelephonyManager.NETWORK_TYPE_UMTS,
            TelephonyManager.NETWORK_TYPE_EVDO_0,
            TelephonyManager.NETWORK_TYPE_EVDO_A,
            TelephonyManager.NETWORK_TYPE_EVDO_B,
            TelephonyManager.NETWORK_TYPE_EHRPD,
            TelephonyManager.NETWORK_TYPE_TD_SCDMA -> LABEL_3G
            TelephonyManager.NETWORK_TYPE_EDGE -> LABEL_E
            TelephonyManager.NETWORK_TYPE_GPRS,
            TelephonyManager.NETWORK_TYPE_CDMA,
            TelephonyManager.NETWORK_TYPE_1xRTT,
            TelephonyManager.NETWORK_TYPE_GSM -> LABEL_2G
            else -> null
        }
    }

    private companion object {
        const val TAG = "CellSignalMonitor"
        const val MAX_LEVEL = 4
        const val LABEL_5G = "5G"
        const val LABEL_4G_PLUS = "4G+"
        const val LABEL_4G = "4G"
        const val LABEL_H_PLUS = "H+"
        const val LABEL_H = "H"
        const val LABEL_3G = "3G"
        const val LABEL_E = "E"
        const val LABEL_2G = "2G"

        @Suppress("DEPRECATION")
        const val LEGACY_EVENTS =
            PhoneStateListener.LISTEN_SIGNAL_STRENGTHS or PhoneStateListener.LISTEN_SERVICE_STATE
    }
}
