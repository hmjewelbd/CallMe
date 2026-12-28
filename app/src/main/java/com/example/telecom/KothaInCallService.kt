package com.example.telecom

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.example.AlapApplication
import com.example.ui.InCallActivity

/**
 * Android Telecom InCallService allowing Kotha to place, receive, and manage calls
 * directly inside this app without leaving to the system Phone app once set as default dialer.
 */
class KothaInCallService : InCallService() {

    private val callController: OngoingCallController
        get() = (application as AlapApplication).container.ongoingCallController

    override fun onCreate() {
        super.onCreate()
        callController.attachService(this)
    }

    override fun onDestroy() {
        callController.detachService(this)
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        callController.onCallAdded(call)
        val launchIntent = Intent(this, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(launchIntent)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        callController.onCallRemoved(call)
    }

    @Suppress("DEPRECATION")
    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        callController.onAudioStateChanged(audioState)
    }
}
