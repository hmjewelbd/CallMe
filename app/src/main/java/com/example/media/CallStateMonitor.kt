package com.example.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat

/**
 * Monitors real device call state transitions so active voice recordings
 * auto-save immediately when an active call disconnects (OFFHOOK -> IDLE).
 */
class CallStateMonitor(
    private val context: Context,
    private val onCallEnded: () -> Unit,
    private val onCallStarted: () -> Unit = {},
) {
    private val telephonyManager: TelephonyManager? =
        context.getSystemService(TelephonyManager::class.java)
    private var lastState: Int = TelephonyManager.CALL_STATE_IDLE
    private var isRegistered: Boolean = false

    private var telephonyCallback: Any? = null
    @Suppress("DEPRECATION")
    private var legacyListener: PhoneStateListener? = null

    fun start() {
        if (isRegistered) return
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE,
        ) == PackageManager.PERMISSION_GRANTED
        val tm = telephonyManager ?: return
        if (!hasPermission) return

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                registerModernCallback(tm)
            } else {
                registerLegacyListener(tm)
            }
            isRegistered = true
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun registerModernCallback(tm: TelephonyManager) {
        val cb = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
            override fun onCallStateChanged(state: Int) {
                handleStateTransition(state)
            }
        }
        tm.registerTelephonyCallback(context.mainExecutor, cb)
        telephonyCallback = cb
    }

    @Suppress("DEPRECATION")
    private fun registerLegacyListener(tm: TelephonyManager) {
        val listener = object : PhoneStateListener() {
            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                handleStateTransition(state)
            }
        }
        tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
        legacyListener = listener
    }

    private fun handleStateTransition(newState: Int) {
        if (lastState != TelephonyManager.CALL_STATE_OFFHOOK &&
            newState == TelephonyManager.CALL_STATE_OFFHOOK
        ) {
            onCallStarted()
        }
        if (lastState == TelephonyManager.CALL_STATE_OFFHOOK &&
            newState == TelephonyManager.CALL_STATE_IDLE
        ) {
            onCallEnded()
        }
        lastState = newState
    }

    fun stop() {
        val tm = telephonyManager ?: return
        if (!isRegistered) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (telephonyCallback as? TelephonyCallback)?.let {
                    tm.unregisterTelephonyCallback(it)
                }
                telephonyCallback = null
            } else {
                @Suppress("DEPRECATION")
                legacyListener?.let {
                    tm.listen(it, PhoneStateListener.LISTEN_NONE)
                }
                legacyListener = null
            }
        }
        isRegistered = false
    }
}
