package com.aday.app.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class AudioRecorderManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L
    private var timerJob: Job? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    fun start(outputFile: File): Boolean {
        if (_isRecording.value) return false
        return try {
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            currentFile = outputFile
            startTimeMs = System.currentTimeMillis()
            _elapsedMs.value = 0L
            _isRecording.value = true

            timerJob?.cancel()
            timerJob = scope.launch(Dispatchers.Main) {
                while (_isRecording.value) {
                    _elapsedMs.value = System.currentTimeMillis() - startTimeMs
                    delay(100L)
                }
            }
            true
        } catch (_: Exception) {
            cleanupFailedStart(outputFile)
            false
        }
    }

    fun stop(): Pair<File, Long>? {
        if (!_isRecording.value) return null
        val file = currentFile ?: return null
        val duration = System.currentTimeMillis() - startTimeMs

        timerJob?.cancel()
        timerJob = null
        _isRecording.value = false
        _elapsedMs.value = 0L

        return try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            currentFile = null
            Pair(file, duration)
        } catch (_: Exception) {
            releaseSilently()
            file.delete()
            null
        }
    }

    fun cancel() {
        val file = currentFile
        timerJob?.cancel()
        timerJob = null
        _isRecording.value = false
        _elapsedMs.value = 0L
        releaseSilently()
        file?.delete()
        currentFile = null
    }

    private fun cleanupFailedStart(outputFile: File) {
        releaseSilently()
        outputFile.delete()
        currentFile = null
        _isRecording.value = false
        _elapsedMs.value = 0L
    }

    private fun releaseSilently() {
        try {
            recorder?.reset()
        } catch (_: Exception) {
        }
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
    }
}
