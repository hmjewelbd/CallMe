package com.example

import android.app.Application
import com.example.data.local.AlapDatabase
import com.example.data.local.AlapPreferences
import com.example.data.repository.AlapRepository
import com.example.media.AudioPlayerManager
import com.example.media.VoiceRecorderManager
import com.example.telecom.OngoingCallController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val database by lazy { AlapDatabase.getInstance(application) }
    private val preferences by lazy { AlapPreferences(application) }
    val repository by lazy { AlapRepository(application, database.alapDao(), preferences) }
    val recorder by lazy { VoiceRecorderManager(application) }
    val player by lazy { AudioPlayerManager() }

    val ongoingCallController by lazy {
        OngoingCallController(
            onAutoSaveRecordingOnCallEnd = { _, _ ->
                if (recorder.state.value.isRecording) {
                    val saved = recorder.stopAndSave(autoSavedOnCallEnd = true)
                    if (saved != null) {
                        appScope.launch {
                            repository.saveRecordingMetadata(saved)
                        }
                    }
                }
            },
            onResolveContact = { number ->
                val contact = repository.findContactByNumber(number)
                Triple(contact?.name, contact?.photoUri, contact?.presetAvatarKey)
            },
        )
    }

    fun toggleQuietRecording(contactName: String? = null, phoneNumber: String? = null): Boolean {
        return if (recorder.state.value.isRecording) {
            val saved = recorder.stopAndSave(autoSavedOnCallEnd = false)
            if (saved != null) {
                appScope.launch {
                    repository.saveRecordingMetadata(saved)
                }
            }
            false
        } else {
            player.stop()
            val currentCall = ongoingCallController.uiState.value
            recorder.startRecording(
                contactName = contactName ?: currentCall.contactName,
                phoneNumber = phoneNumber ?: currentCall.phoneNumber.ifBlank { null },
            )
        }
    }
}

class AlapApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
