package com.example.sttvisualizer.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

class AudioLevelMeter(
    private val externalScope: CoroutineScope,
    private val sampleRateHz: Int = 16000,
    private val framesPerBuffer: Int = 1024,
) {
    private var audioRecord: AudioRecord? = null
    private var readJob: Job? = null

    private val _decibels = MutableStateFlow(0f)
    val decibels: StateFlow<Float> = _decibels

    fun start() {
        if (readJob != null) return

        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRateHz,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(framesPerBuffer * 2)

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRateHz,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuffer
        )

        val buffer = ShortArray(framesPerBuffer)
        audioRecord?.startRecording()

        // Exponential moving average smoothing for stable UI
        val alpha = 0.2f
        var smoothedDb = 0f

        readJob = externalScope.launch(Dispatchers.Default) {
            while (isActive) {
                val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                if (read > 0) {
                    val rms = computeRms(buffer, read)
                    val db = if (rms > 0f) (20f * log10(rms / REFERENCE_RMS)) else MIN_DB
                    smoothedDb = alpha * db + (1 - alpha) * smoothedDb
                    _decibels.value = smoothedDb.coerceIn(MIN_DB, MAX_DB)
                }
            }
        }
    }

    suspend fun stop() {
        readJob?.cancelAndJoin()
        readJob = null
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
    }

    private fun computeRms(data: ShortArray, size: Int): Float {
        var sumSquares = 0.0
        for (i in 0 until size) {
            val v = data[i].toDouble() / Short.MAX_VALUE
            sumSquares += v * v
        }
        val meanSquare = sumSquares / size
        return sqrt(meanSquare).toFloat()
    }

    companion object {
        private const val MIN_DB = -80f
        private const val MAX_DB = 0f
        private const val REFERENCE_RMS = 1e-4f // Adjust to calibrate
    }
}