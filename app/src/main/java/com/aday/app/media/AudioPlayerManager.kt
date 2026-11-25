package com.aday.app.media

import android.media.MediaPlayer
import com.aday.app.data.local.MediaItemEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AudioPlayerManager(
    private val scope: CoroutineScope
) {
    private var player: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _activeItemId = MutableStateFlow<Long?>(null)
    val activeItemId: StateFlow<Long?> = _activeItemId.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    fun togglePlay(item: MediaItemEntity) {
        if (_activeItemId.value == item.id) {
            val current = player ?: return
            if (current.isPlaying) {
                current.pause()
                _isPlaying.value = false
            } else {
                current.start()
                _isPlaying.value = true
                startProgressLoop()
            }
            return
        }

        stop()
        try {
            val mediaPlayer = MediaPlayer().apply {
                setDataSource(item.filePath)
                prepare()
                setOnCompletionListener {
                    _isPlaying.value = false
                    _positionMs.value = 0L
                    progressJob?.cancel()
                }
                start()
            }
            player = mediaPlayer
            _activeItemId.value = item.id
            _durationMs.value = mediaPlayer.duration.toLong().coerceAtLeast(item.durationMs)
            _positionMs.value = 0L
            _isPlaying.value = true
            startProgressLoop()
        } catch (_: Exception) {
            stop()
        }
    }

    fun seekTo(itemId: Long, targetMs: Long) {
        if (_activeItemId.value != itemId) return
        val current = player ?: return
        runCatching {
            current.seekTo(targetMs.toInt())
            _positionMs.value = targetMs
        }
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
        _activeItemId.value = null
        _isPlaying.value = false
        _positionMs.value = 0L
        _durationMs.value = 0L
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main) {
            while (_isPlaying.value) {
                val current = player
                if (current != null && current.isPlaying) {
                    _positionMs.value = current.currentPosition.toLong()
                }
                delay(120L)
            }
        }
    }
}
