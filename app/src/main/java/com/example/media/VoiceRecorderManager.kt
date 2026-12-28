package com.example.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ActiveRecordingState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0L,
    val contactName: String? = null,
    val phoneNumber: String? = null,
    val amplitudes: List<Float> = List(24) { 0.12f },
    val filePath: String? = null,
)

data class SavedRecordingResult(
    val filePath: String,
    val title: String,
    val contactName: String?,
    val phoneNumber: String?,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val autoSavedOnCallEnd: Boolean,
)

class VoiceRecorderManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var recorder: MediaRecorder? = null
    private var timerJob: Job? = null
    private var startTimeMs: Long = 0L
    private var currentFile: File? = null
    private var currentContactName: String? = null
    private var currentPhoneNumber: String? = null

    private val _state = MutableStateFlow(ActiveRecordingState())
    val state: StateFlow<ActiveRecordingState> = _state.asStateFlow()

    fun startRecording(contactName: String? = null, phoneNumber: String? = null): Boolean {
        if (_state.value.isRecording) return true

        val dir = File(context.filesDir, "recordings").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outputFile = File(dir, "alap_rec_$stamp.m4a")

        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        return try {
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            currentFile = outputFile
            currentContactName = contactName?.takeIf { it.isNotBlank() }
            currentPhoneNumber = phoneNumber?.takeIf { it.isNotBlank() }
            startTimeMs = System.currentTimeMillis()

            _state.value = ActiveRecordingState(
                isRecording = true,
                elapsedMs = 0L,
                contactName = currentContactName,
                phoneNumber = currentPhoneNumber,
                amplitudes = List(24) { 0.12f },
                filePath = outputFile.absolutePath,
            )

            timerJob = scope.launch {
                val rolling = MutableList(24) { 0.12f }
                while (isActive && _state.value.isRecording) {
                    val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    val normalized = (amp / 22000f).coerceIn(0.10f, 1.0f)
                    rolling.removeAt(0)
                    rolling.add(normalized)
                    _state.value = _state.value.copy(
                        elapsedMs = System.currentTimeMillis() - startTimeMs,
                        amplitudes = rolling.toList(),
                    )
                    delay(110L)
                }
            }
            true
        } catch (_: Exception) {
            runCatching { mediaRecorder.release() }
            runCatching { outputFile.delete() }
            recorder = null
            currentFile = null
            _state.value = ActiveRecordingState()
            false
        }
    }

    fun stopAndSave(autoSavedOnCallEnd: Boolean = false): SavedRecordingResult? {
        if (!_state.value.isRecording) return null
        timerJob?.cancel()
        timerJob = null

        val durationMs = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(500L)
        val file = currentFile
        val contactName = currentContactName
        val phoneNumber = currentPhoneNumber

        val stoppedCleanly = try {
            recorder?.stop()
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { recorder?.release() }
            recorder = null
        }

        _state.value = ActiveRecordingState()
        currentFile = null
        currentContactName = null
        currentPhoneNumber = null

        if (!stoppedCleanly || file == null || !file.exists() || file.length() == 0L) {
            runCatching { file?.delete() }
            return null
        }

        val timeTitle = SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date())
        val label = when {
            !contactName.isNullOrBlank() -> "$contactName • $timeTitle"
            !phoneNumber.isNullOrBlank() -> "$phoneNumber • $timeTitle"
            else -> "ভয়েজ নোট • $timeTitle"
        }

        return SavedRecordingResult(
            filePath = file.absolutePath,
            title = label,
            contactName = contactName,
            phoneNumber = phoneNumber,
            durationMs = durationMs,
            fileSizeBytes = file.length(),
            autoSavedOnCallEnd = autoSavedOnCallEnd,
        )
    }

    fun release() {
        timerJob?.cancel()
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
    }
}
