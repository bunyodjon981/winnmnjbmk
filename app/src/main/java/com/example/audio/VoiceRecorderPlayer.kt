package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

data class RecordedVoice(
    val base64Audio: String,
    val durationMs: Long
)

class VoiceRecorderPlayer {
    companion object {
        private const val SAMPLE_RATE = 16000
        private const val MAX_RECORD_MS = 15000L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var recordJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var pcmBuffer = ByteArrayOutputStream()
    private var startTimeMs: Long = 0L

    private var playJob: Job? = null
    private var activeTrack: AudioTrack? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    @SuppressLint("MissingPermission")
    fun startRecording(): Boolean {
        if (_isRecording.value) return false
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        } catch (_: Exception) {
            return false
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return false
        }

        pcmBuffer = ByteArrayOutputStream()
        startTimeMs = System.currentTimeMillis()
        audioRecord = recorder
        _isRecording.value = true

        recordJob = scope.launch {
            val chunk = ByteArray(minBuf)
            try {
                recorder.startRecording()
                while (isActive && _isRecording.value) {
                    val read = recorder.read(chunk, 0, chunk.size)
                    if (read > 0) {
                        synchronized(pcmBuffer) {
                            pcmBuffer.write(chunk, 0, read)
                        }
                    }
                    if (System.currentTimeMillis() - startTimeMs >= MAX_RECORD_MS) {
                        _isRecording.value = false
                        break
                    }
                }
            } catch (_: Exception) {
            }
        }
        return true
    }

    fun stopRecording(): RecordedVoice? {
        if (!_isRecording.value && audioRecord == null) return null
        _isRecording.value = false
        try {
            recordJob?.cancel()
            audioRecord?.stop()
        } catch (_: Exception) {
        }
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null
        recordJob = null

        val duration = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(300L)
        val rawBytes = synchronized(pcmBuffer) { pcmBuffer.toByteArray() }
        if (rawBytes.size < 1600) {
            return null
        }
        val encoded = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
        return RecordedVoice(base64Audio = encoded, durationMs = duration)
    }

    fun playVoice(messageId: String, base64Audio: String) {
        if (_playingMessageId.value == messageId) {
            stopPlayback()
            return
        }
        stopPlayback()
        _playingMessageId.value = messageId

        playJob = scope.launch {
            try {
                val pcmBytes = Base64.decode(base64Audio, Base64.NO_WRAP)
                if (pcmBytes.isEmpty()) {
                    _playingMessageId.value = null
                    return@launch
                }
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf.coerceAtLeast(pcmBytes.size.coerceAtMost(32768)))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                activeTrack = track
                track.play()

                var offset = 0
                val step = 4096
                while (isActive && offset < pcmBytes.size) {
                    val count = (pcmBytes.size - offset).coerceAtMost(step)
                    val written = track.write(pcmBytes, offset, count)
                    if (written <= 0) break
                    offset += written
                }

                // Wait briefly for tail audio buffer to finish
                val tailMs = ((pcmBytes.size.toLong() * 1000L) / (SAMPLE_RATE * 2L)).coerceAtMost(250L)
                kotlinx.coroutines.delay(tailMs)
            } catch (_: Exception) {
            } finally {
                try {
                    activeTrack?.stop()
                    activeTrack?.release()
                } catch (_: Exception) {
                }
                activeTrack = null
                if (_playingMessageId.value == messageId) {
                    _playingMessageId.value = null
                }
            }
        }
    }

    fun stopPlayback() {
        playJob?.cancel()
        playJob = null
        try {
            activeTrack?.stop()
            activeTrack?.release()
        } catch (_: Exception) {
        }
        activeTrack = null
        _playingMessageId.value = null
    }

    fun release() {
        stopRecording()
        stopPlayback()
    }
}
