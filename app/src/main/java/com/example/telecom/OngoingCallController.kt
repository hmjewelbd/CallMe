package com.example.telecom

import android.media.AudioManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class KothaCallState {
    IDLE,
    RINGING,
    DIALING,
    ACTIVE,
    HOLDING,
    DISCONNECTING,
    DISCONNECTED,
}

data class OngoingCallUiState(
    val hasCall: Boolean = false,
    val phoneNumber: String = "",
    val contactName: String? = null,
    val photoUri: String? = null,
    val presetAvatarKey: String? = null,
    val callState: KothaCallState = KothaCallState.IDLE,
    val elapsedMs: Long = 0L,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isOnHold: Boolean = false,
)

class OngoingCallController(
    private val onAutoSaveRecordingOnCallEnd: (String?, String?) -> Unit,
    private val onResolveContact: suspend (String) -> Triple<String?, String?, String?>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var serviceRef: InCallService? = null
    private var activeCall: Call? = null
    private var timerJob: Job? = null
    private var connectedAtMs: Long = 0L

    private val _uiState = MutableStateFlow(OngoingCallUiState())
    val uiState: StateFlow<OngoingCallUiState> = _uiState.asStateFlow()

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            if (call != activeCall) return
            updateFromCall(call)
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            if (call != activeCall) return
            updateFromCall(call)
        }
    }

    fun attachService(service: InCallService) {
        serviceRef = service
    }

    fun detachService(service: InCallService) {
        if (serviceRef === service) {
            serviceRef = null
        }
    }

    fun onCallAdded(call: Call) {
        activeCall?.unregisterCallback(callCallback)
        activeCall = call
        call.registerCallback(callCallback)
        connectedAtMs = 0L
        updateFromCall(call)

        val number = extractNumber(call)
        if (number.isNotBlank()) {
            scope.launch {
                val (name, photo, preset) = onResolveContact(number)
                if (activeCall === call) {
                    _uiState.value = _uiState.value.copy(
                        contactName = name ?: _uiState.value.contactName,
                        photoUri = photo ?: _uiState.value.photoUri,
                        presetAvatarKey = preset ?: _uiState.value.presetAvatarKey,
                    )
                }
            }
        }
    }

    fun onCallRemoved(call: Call) {
        if (call !== activeCall) return
        val lastName = _uiState.value.contactName
        val lastNumber = _uiState.value.phoneNumber.ifBlank { extractNumber(call) }
        call.unregisterCallback(callCallback)
        activeCall = null
        stopTimer()
        _uiState.value = OngoingCallUiState(callState = KothaCallState.DISCONNECTED)
        onAutoSaveRecordingOnCallEnd(lastName, lastNumber)
    }

    @Suppress("DEPRECATION")
    fun onAudioStateChanged(audioState: CallAudioState) {
        _uiState.value = _uiState.value.copy(
            isMuted = audioState.isMuted,
            isSpeakerOn = audioState.route == CallAudioState.ROUTE_SPEAKER,
        )
    }

    private fun updateFromCall(call: Call) {
        val rawState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            call.details.state
        } else {
            @Suppress("DEPRECATION")
            call.state
        }

        val mapped = when (rawState) {
            Call.STATE_RINGING -> KothaCallState.RINGING
            Call.STATE_DIALING,
            Call.STATE_CONNECTING,
            -> KothaCallState.DIALING
            Call.STATE_ACTIVE -> KothaCallState.ACTIVE
            Call.STATE_HOLDING -> KothaCallState.HOLDING
            Call.STATE_DISCONNECTING -> KothaCallState.DISCONNECTING
            Call.STATE_DISCONNECTED -> KothaCallState.DISCONNECTED
            else -> KothaCallState.DIALING
        }

        val number = extractNumber(call)
        val callerDisplay = call.details.callerDisplayName?.takeIf { it.isNotBlank() }

        _uiState.value = _uiState.value.copy(
            hasCall = mapped != KothaCallState.DISCONNECTED && mapped != KothaCallState.IDLE,
            phoneNumber = number.ifBlank { _uiState.value.phoneNumber },
            contactName = _uiState.value.contactName ?: callerDisplay,
            callState = mapped,
            isOnHold = mapped == KothaCallState.HOLDING,
        )

        if (mapped == KothaCallState.ACTIVE) {
            if (connectedAtMs == 0L) {
                connectedAtMs = System.currentTimeMillis()
                startTimer()
            }
        } else if (mapped == KothaCallState.DISCONNECTED) {
            stopTimer()
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive && activeCall != null) {
                _uiState.value = _uiState.value.copy(
                    elapsedMs = (System.currentTimeMillis() - connectedAtMs).coerceAtLeast(0L),
                )
                delay(1000L)
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        connectedAtMs = 0L
    }

    fun answer() {
        activeCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun rejectOrHangup() {
        val call = activeCall ?: return
        val state = _uiState.value.callState
        if (state == KothaCallState.RINGING) {
            call.reject(false, null)
        } else {
            call.disconnect()
        }
    }

    fun toggleHold() {
        val call = activeCall ?: return
        if (_uiState.value.isOnHold) {
            call.unhold()
        } else {
            call.hold()
        }
    }

    @Suppress("DEPRECATION")
    fun toggleMute() {
        val service = serviceRef ?: return
        val next = !_uiState.value.isMuted
        service.setMuted(next)
        _uiState.value = _uiState.value.copy(isMuted = next)
    }

    @Suppress("DEPRECATION")
    fun toggleSpeaker() {
        val service = serviceRef ?: return
        val next = !_uiState.value.isSpeakerOn
        val route = if (next) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_WIRED_OR_EARPIECE
        service.setAudioRoute(route)
        _uiState.value = _uiState.value.copy(isSpeakerOn = next)
    }

    fun playDtmf(digit: Char) {
        activeCall?.let { call ->
            call.playDtmfTone(digit)
            scope.launch {
                delay(160L)
                runCatching { call.stopDtmfTone() }
            }
        }
    }

    private fun extractNumber(call: Call): String {
        return call.details.handle?.schemeSpecificPart?.trim().orEmpty()
    }
}
