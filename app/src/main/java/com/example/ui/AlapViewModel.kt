package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.AlapApplication
import com.example.data.local.AlapSettings
import com.example.data.model.CallLogEntity
import com.example.data.model.ContactEntity
import com.example.data.model.ContactGroup
import com.example.data.model.RecordingEntity
import com.example.data.repository.AlapRepository
import com.example.media.ActiveRecordingState
import com.example.media.AudioPlayerManager
import com.example.media.CallStateMonitor
import com.example.media.PlaybackState
import com.example.media.VoiceRecorderManager
import com.example.ui.theme.AlapThemePalette
import com.example.ui.theme.ThemeMode
import com.example.util.PhoneActions
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppTab(val id: String) {
    FAVORITES("favorites"),
    RECENTS("recents"),
    DIALER("dialer"),
    RECORDINGS("recordings"),
}

data class ActiveCallSession(
    val name: String?,
    val phoneNumber: String,
    val photoUri: String?,
    val presetAvatarKey: String?,
    val startedAtMs: Long,
    val elapsedMs: Long = 0L,
    val callLogId: Long = 0L,
)

data class PendingCallConfirm(
    val name: String?,
    val phoneNumber: String,
    val photoUri: String?,
    val presetAvatarKey: String?,
)

class AlapViewModel(
    application: Application,
    private val repository: AlapRepository,
    private val recorder: VoiceRecorderManager,
    private val player: AudioPlayerManager,
) : AndroidViewModel(application) {

    val contacts: StateFlow<List<ContactEntity>> = repository.contacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val callLogs: StateFlow<List<CallLogEntity>> = repository.callLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recordings: StateFlow<List<RecordingEntity>> = repository.recordings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<AlapSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AlapSettings())

    val recordingState: StateFlow<ActiveRecordingState> = recorder.state
    val playbackState: StateFlow<PlaybackState> = player.state

    private val _activeTab = MutableStateFlow(AppTab.FAVORITES)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedGroup = MutableStateFlow(ContactGroup.ALL)
    val selectedGroup: StateFlow<ContactGroup> = _selectedGroup.asStateFlow()

    private val _dialNumber = MutableStateFlow("")
    val dialNumber: StateFlow<String> = _dialNumber.asStateFlow()

    private val _activeCall = MutableStateFlow<ActiveCallSession?>(null)
    val activeCall: StateFlow<ActiveCallSession?> = _activeCall.asStateFlow()

    private val _pendingConfirmCall = MutableStateFlow<PendingCallConfirm?>(null)
    val pendingConfirmCall: StateFlow<PendingCallConfirm?> = _pendingConfirmCall.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _editingContact = MutableStateFlow<ContactEntity?>(null)
    val editingContact: StateFlow<ContactEntity?> = _editingContact.asStateFlow()

    private val _showContactEditor = MutableStateFlow(false)
    val showContactEditor: StateFlow<Boolean> = _showContactEditor.asStateFlow()

    private val _prefillPhoneForEditor = MutableStateFlow("")
    val prefillPhoneForEditor: StateFlow<String> = _prefillPhoneForEditor.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var callTimerJob: Job? = null

    private val callStateMonitor = CallStateMonitor(
        context = application,
        onCallEnded = {
            if (settings.value.autoSaveOnCallEnd && recorder.state.value.isRecording) {
                stopAndSaveRecording(autoSavedOnCallEnd = true)
            }
            dismissActiveCallCompanion()
        },
    )

    init {
        callStateMonitor.start()
        viewModelScope.launch {
            repository.syncDeviceContacts()
            repository.syncDeviceCallLogs()
        }
    }

    fun refreshPhoneStateMonitor() {
        callStateMonitor.start()
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedGroup(group: ContactGroup) {
        _selectedGroup.value = group
    }

    fun appendDialDigit(digit: String) {
        if (_dialNumber.value.length < 20) {
            _dialNumber.value += digit
        }
    }

    fun setDialNumber(value: String) {
        _dialNumber.value = value.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }.take(20)
    }

    fun backspaceDialDigit() {
        val current = _dialNumber.value
        if (current.isNotEmpty()) {
            _dialNumber.value = current.dropLast(1)
        }
    }

    fun clearDialNumber() {
        _dialNumber.value = ""
    }

    fun openSettings() {
        _showSettingsSheet.value = true
    }

    fun closeSettings() {
        _showSettingsSheet.value = false
    }

    fun openAddContact(prefillPhone: String = "") {
        _editingContact.value = null
        _prefillPhoneForEditor.value = prefillPhone
        _showContactEditor.value = true
    }

    fun openEditContact(contact: ContactEntity) {
        _editingContact.value = contact
        _prefillPhoneForEditor.value = contact.phoneNumber
        _showContactEditor.value = true
    }

    fun closeContactEditor() {
        _showContactEditor.value = false
        _editingContact.value = null
        _prefillPhoneForEditor.value = ""
    }

    fun saveContact(
        existingId: Long,
        name: String,
        phoneNumber: String,
        pickedPhotoUri: Uri?,
        currentPhotoUri: String?,
        presetAvatarKey: String?,
        relationLabel: String,
        group: ContactGroup,
        isFavorite: Boolean,
        saveToDevice: Boolean,
    ) {
        val cleanName = name.trim()
        val cleanPhone = phoneNumber.trim()
        if (cleanName.isEmpty() || cleanPhone.isEmpty()) {
            _messages.tryEmit("নাম ও ফোন নম্বর লিখুন")
            return
        }
        viewModelScope.launch {
            val savedPhotoPath = pickedPhotoUri?.let {
                PhoneActions.copyPhotoToAppStorage(getApplication(), it)
            } ?: currentPhotoUri

            repository.saveContact(
                existingId = existingId,
                name = cleanName,
                phoneNumber = cleanPhone,
                photoUri = savedPhotoPath,
                presetAvatarKey = presetAvatarKey,
                relationLabel = relationLabel,
                group = group,
                isFavorite = isFavorite,
                alsoSaveToDevice = saveToDevice,
            )
            closeContactEditor()
            _messages.tryEmit("যোগাযোগ সফলভাবে সংরক্ষিত হয়েছে")
        }
    }

    fun toggleFavorite(contact: ContactEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(contact)
        }
    }

    fun deleteContact(contact: ContactEntity) {
        viewModelScope.launch {
            repository.deleteContact(contact)
            _messages.tryEmit("${contact.name} মুছে ফেলা হয়েছে")
        }
    }

    fun requestCall(
        phoneNumber: String,
        contactName: String? = null,
        photoUri: String? = null,
        presetAvatarKey: String? = null,
        skipConfirm: Boolean = false,
    ) {
        val clean = phoneNumber.trim()
        if (clean.isEmpty()) {
            _messages.tryEmit("অনুগ্রহ করে সঠিক নম্বর লিখুন")
            return
        }
        if (settings.value.confirmBeforeCall && !skipConfirm) {
            _pendingConfirmCall.value = PendingCallConfirm(
                name = contactName,
                phoneNumber = clean,
                photoUri = photoUri,
                presetAvatarKey = presetAvatarKey,
            )
            return
        }
        executeCall(clean, contactName, photoUri, presetAvatarKey)
    }

    fun confirmPendingCall() {
        val pending = _pendingConfirmCall.value ?: return
        _pendingConfirmCall.value = null
        executeCall(pending.phoneNumber, pending.name, pending.photoUri, pending.presetAvatarKey)
    }

    fun dismissPendingCall() {
        _pendingConfirmCall.value = null
    }

    private fun executeCall(
        phoneNumber: String,
        contactName: String?,
        photoUri: String?,
        presetAvatarKey: String?,
    ) {
        val launched = PhoneActions.placeCall(getApplication(), phoneNumber)
        if (!launched) {
            _messages.tryEmit("এই ডিভাইসে কল করা যাচ্ছে না")
            return
        }

        viewModelScope.launch {
            val matched = repository.findContactByNumber(phoneNumber)
            val resolvedName = contactName?.takeIf { it.isNotBlank() } ?: matched?.name
            val resolvedPhoto = photoUri ?: matched?.photoUri
            val resolvedPreset = presetAvatarKey ?: matched?.presetAvatarKey
            val logId = repository.logOutgoingCall(phoneNumber, resolvedName, resolvedPhoto)

            callTimerJob?.cancel()
            val started = System.currentTimeMillis()
            _activeCall.value = ActiveCallSession(
                name = resolvedName,
                phoneNumber = phoneNumber,
                photoUri = resolvedPhoto,
                presetAvatarKey = resolvedPreset,
                startedAtMs = started,
                callLogId = logId,
            )
            callTimerJob = viewModelScope.launch {
                while (isActive && _activeCall.value != null) {
                    _activeCall.value = _activeCall.value?.copy(
                        elapsedMs = System.currentTimeMillis() - started,
                    )
                    delay(1000L)
                }
            }
        }
    }

    fun dismissActiveCallCompanion() {
        if (settings.value.autoSaveOnCallEnd && recorder.state.value.isRecording) {
            stopAndSaveRecording(autoSavedOnCallEnd = true)
        }
        callTimerJob?.cancel()
        callTimerJob = null
        _activeCall.value = null
    }

    fun sendSms(phoneNumber: String, body: String = "") {
        val ok = PhoneActions.sendSms(getApplication(), phoneNumber, body)
        if (!ok) {
            _messages.tryEmit("মেসেজ পাঠানোর অ্যাপ পাওয়া যায়নি")
        }
    }

    fun syncDeviceContactsAndNotify() {
        viewModelScope.launch {
            val count = repository.syncDeviceContacts()
            _messages.tryEmit(
                if (count > 0) "$count টি ফোন কন্টাক্ট যুক্ত হয়েছে" else "কোনো নতুন কন্টাক্ট পাওয়া যায়নি",
            )
        }
    }

    fun syncDeviceCallLogsAndNotify() {
        viewModelScope.launch {
            val count = repository.syncDeviceCallLogs()
            _messages.tryEmit(
                if (count > 0) "সাম্প্রতিক কল তালিকা হালনাগাদ হয়েছে" else "কোনো কল হিস্ট্রি পাওয়া যায়নি",
            )
        }
    }

    fun deleteCallLog(log: CallLogEntity) {
        viewModelScope.launch {
            repository.deleteCallLog(log.id)
        }
    }

    // Recording & Playback
    fun toggleRecording(contactName: String? = null, phoneNumber: String? = null) {
        if (recorder.state.value.isRecording) {
            stopAndSaveRecording(autoSavedOnCallEnd = false)
        } else {
            player.stop()
            val call = _activeCall.value
            val started = recorder.startRecording(
                contactName = contactName ?: call?.name,
                phoneNumber = phoneNumber ?: call?.phoneNumber,
            )
            if (!started) {
                _messages.tryEmit("রেকর্ডিং শুরু করা যায়নি, মাইক্রোফোন অনুমতি যাচাই করুন")
            }
        }
    }

    fun stopAndSaveRecording(autoSavedOnCallEnd: Boolean) {
        val result = recorder.stopAndSave(autoSavedOnCallEnd = autoSavedOnCallEnd) ?: return
        val activeCallLogId = _activeCall.value?.callLogId ?: 0L
        viewModelScope.launch {
            val recId = repository.saveRecordingMetadata(result)
            if (activeCallLogId > 0L) {
                repository.attachRecordingToCall(activeCallLogId, recId)
            }
            _messages.tryEmit(
                if (autoSavedOnCallEnd) "কল শেষে রেকর্ডিং স্বয়ংক্রিয়ভাবে সংরক্ষিত হয়েছে"
                else "রেকর্ডিং সংরক্ষিত হয়েছে",
            )
        }
    }

    fun togglePlayRecording(recording: RecordingEntity) {
        player.togglePlay(recording.id, recording.filePath)
    }

    fun seekPlayback(fraction: Float) {
        player.seekTo(fraction)
    }

    fun renameRecording(recording: RecordingEntity, newTitle: String) {
        viewModelScope.launch {
            repository.renameRecording(recording.id, newTitle)
            _messages.tryEmit("নাম পরিবর্তন করা হয়েছে")
        }
    }

    fun deleteRecording(recording: RecordingEntity) {
        if (player.state.value.activeRecordingId == recording.id) {
            player.stop()
        }
        viewModelScope.launch {
            repository.deleteRecording(recording)
            _messages.tryEmit("রেকর্ডিং মুছে ফেলা হয়েছে")
        }
    }

    fun shareRecording(recording: RecordingEntity) {
        val ok = PhoneActions.shareRecording(getApplication(), recording.filePath, recording.title)
        if (!ok) {
            _messages.tryEmit("ফাইলটি শেয়ার করা যায়নি")
        }
    }

    // Settings
    fun setThemePalette(palette: AlapThemePalette) = viewModelScope.launch {
        repository.setThemePalette(palette)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        repository.setThemeMode(mode)
    }

    fun setAutoSaveOnCallEnd(enabled: Boolean) = viewModelScope.launch {
        repository.setAutoSaveOnCallEnd(enabled)
    }

    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.setHapticsEnabled(enabled)
    }

    fun setConfirmBeforeCall(enabled: Boolean) = viewModelScope.launch {
        repository.setConfirmBeforeCall(enabled)
    }

    fun setCompactFavorites(enabled: Boolean) = viewModelScope.launch {
        repository.setCompactFavorites(enabled)
    }

    fun setEmergencyContact(name: String, number: String) = viewModelScope.launch {
        repository.setEmergencyContact(name, number)
        _messages.tryEmit("জরুরি নম্বর সংরক্ষিত হয়েছে")
    }

    override fun onCleared() {
        super.onCleared()
        callTimerJob?.cancel()
        callStateMonitor.stop()
        player.stop()
        recorder.release()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlapApplication
                AlapViewModel(
                    application = app,
                    repository = app.container.repository,
                    recorder = app.container.recorder,
                    player = app.container.player,
                )
            }
        }
    }
}
