package com.example.media

import android.media.MediaPlayer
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

data class PlaybackState(
    val activeRecordingId: Long? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

class AudioPlayerManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun togglePlay(recordingId: Long, filePath: String) {
        val current = _state.value
        if (current.activeRecordingId == recordingId) {
            if (current.isPlaying) {
                runCatching { mediaPlayer?.pause() }
                _state.value = current.copy(isPlaying = false)
            } else {
                runCatching { mediaPlayer?.start() }
                _state.value = current.copy(isPlaying = true)
                startProgressLoop()
            }
            return
        }

        stop()
        val file = File(filePath)
        if (!file.exists()) return

        val player = MediaPlayer()
        runCatching {
            player.setDataSource(file.absolutePath)
            player.setOnCompletionListener {
                progressJob?.cancel()
                _state.value = _state.value.copy(
                    isPlaying = false,
                    positionMs = 0L,
                )
                runCatching { player.seekTo(0) }
            }
            player.prepare()
            player.start()
            mediaPlayer = player
            _state.value = PlaybackState(
                activeRecordingId = recordingId,
                isPlaying = true,
                positionMs = 0L,
                durationMs = player.duration.toLong().coerceAtLeast(1L),
            )
            startProgressLoop()
        }.onFailure {
            runCatching { player.release() }
            stop()
        }
    }

    fun seekTo(fraction: Float) {
        val player = mediaPlayer ?: return
        val duration = player.duration.takeIf { it > 0 } ?: return
        val target = (fraction.coerceIn(0f, 1f) * duration).toInt()
        runCatching { player.seekTo(target) }
        _state.value = _state.value.copy(positionMs = target.toLong())
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && _state.value.isPlaying) {
                val pos = runCatching { mediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)
                _state.value = _state.value.copy(positionMs = pos)
                delay(120L)
            }
        }
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        _state.value = PlaybackState()
    }
}
