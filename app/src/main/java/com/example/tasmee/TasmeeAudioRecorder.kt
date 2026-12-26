package com.example.tasmee

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Captures 16 kHz mono 16-bit PCM audio via Android [AudioRecord] with simple RMS-based
 * Voice Activity Detection (VAD) tuned for Quranic recitation (tolerates brief breathing
 * and madd pauses while emitting responsive WAV chunks for Whisper transcription).
 */
class TasmeeAudioRecorder {

    companion object {
        const val SAMPLE_RATE = 16_000
        private const val CHANNELS = 1
        private const val BYTES_PER_SAMPLE = 2
        private const val READ_CHUNK_MS = 100
        private const val READ_CHUNK_SAMPLES = (SAMPLE_RATE * READ_CHUNK_MS) / 1000
        private const val READ_CHUNK_BYTES = READ_CHUNK_SAMPLES * BYTES_PER_SAMPLE

        private const val SPEECH_RMS_THRESHOLD = 0.018f
        private const val SILENCE_FLUSH_MS = 1_250L
        private const val MIN_SPEECH_MS = 550L
        private const val MAX_CHUNK_MS = 6_500L

        /**
         * Wraps raw 16-bit little-endian PCM bytes in a valid 44-byte RIFF/WAVE header.
         */
        fun encodePcm16ToWav(
            pcmData: ByteArray,
            sampleRate: Int = SAMPLE_RATE,
            channels: Int = CHANNELS
        ): ByteArray {
            val byteRate = sampleRate * channels * BYTES_PER_SAMPLE
            val blockAlign = channels * BYTES_PER_SAMPLE
            val totalDataLen = pcmData.size + 36
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put('R'.code.toByte())
                put('I'.code.toByte())
                put('F'.code.toByte())
                put('F'.code.toByte())
                putInt(totalDataLen)
                put('W'.code.toByte())
                put('A'.code.toByte())
                put('V'.code.toByte())
                put('E'.code.toByte())
                put('f'.code.toByte())
                put('m'.code.toByte())
                put('t'.code.toByte())
                put(' '.code.toByte())
                putInt(16) // PCM subchunk size
                putShort(1.toShort()) // AudioFormat = PCM
                putShort(channels.toShort())
                putInt(sampleRate)
                putInt(byteRate)
                putShort(blockAlign.toShort())
                putShort((BYTES_PER_SAMPLE * 8).toShort())
                put('d'.code.toByte())
                put('a'.code.toByte())
                put('t'.code.toByte())
                put('a'.code.toByte())
                putInt(pcmData.size)
            }.array()
            val out = ByteArray(44 + pcmData.size)
            System.arraycopy(header, 0, out, 0, 44)
            System.arraycopy(pcmData, 0, out, 44, pcmData.size)
            return out
        }

        private fun computeRms(buffer: ByteArray, bytesRead: Int): Float {
            if (bytesRead < 2) return 0f
            var sumSq = 0.0
            val sampleCount = bytesRead / 2
            var i = 0
            while (i + 1 < bytesRead) {
                val low = buffer[i].toInt() and 0xFF
                val high = buffer[i + 1].toInt()
                val sample = ((high shl 8) or low).toShort() / 32768.0
                sumSq += sample * sample
                i += 2
            }
            return sqrt(sumSq / sampleCount).toFloat().coerceIn(0f, 1f)
        }
    }

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null

    val isRecording: Boolean
        get() = recordingJob?.isActive == true

    @SuppressLint("MissingPermission")
    fun start(
        scope: CoroutineScope,
        onLevelChanged: (Float) -> Unit,
        onSpeechChunkReady: (wavBytes: ByteArray) -> Unit,
        onError: (String) -> Unit
    ) {
        stop()
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf == AudioRecord.ERROR || minBuf == AudioRecord.ERROR_BAD_VALUE) {
            onError("تعذّر تهيئة الميكروفون على هذا الجهاز.")
            return
        }
        val bufferSize = maxOf(minBuf * 2, READ_CHUNK_BYTES * 4)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
        } catch (t: Throwable) {
            onError("تعذّر فتح الميكروفون: ${t.localizedMessage ?: "خطأ غير معروف"}")
            return
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            onError("الميكروفون غير جاهز حالياً. تأكد من منح الإذن.")
            return
        }
        audioRecord = recorder
        try {
            recorder.startRecording()
        } catch (t: Throwable) {
            recorder.release()
            audioRecord = null
            onError("تعذّر بدء التسجيل: ${t.localizedMessage ?: "خطأ غير معروف"}")
            return
        }

        recordingJob = scope.launch(Dispatchers.IO) {
            val tempBuf = ByteArray(READ_CHUNK_BYTES)
            val speechStream = ByteArrayOutputStream(SAMPLE_RATE * BYTES_PER_SAMPLE * 4)
            var hasSpeech = false
            var speechMs = 0L
            var silenceMs = 0L
            var chunkMs = 0L

            try {
                while (isActive) {
                    val read = recorder.read(tempBuf, 0, tempBuf.size)
                    if (read <= 0) continue

                    val rms = computeRms(tempBuf, read)
                    val visualLevel = (rms * 5.5f).coerceIn(0f, 1f)
                    onLevelChanged(visualLevel)

                    val isVoiced = rms >= SPEECH_RMS_THRESHOLD
                    val sliceMs = (read * 1000L) / (SAMPLE_RATE * BYTES_PER_SAMPLE)

                    if (isVoiced) {
                        if (!hasSpeech) {
                            hasSpeech = true
                            speechMs = 0L
                            silenceMs = 0L
                            chunkMs = 0L
                        }
                        speechStream.write(tempBuf, 0, read)
                        speechMs += sliceMs
                        silenceMs = 0L
                        chunkMs += sliceMs
                    } else if (hasSpeech) {
                        speechStream.write(tempBuf, 0, read)
                        silenceMs += sliceMs
                        chunkMs += sliceMs
                    }

                    val shouldFlush = hasSpeech && speechMs >= MIN_SPEECH_MS && (
                        silenceMs >= SILENCE_FLUSH_MS || chunkMs >= MAX_CHUNK_MS
                        )
                    if (shouldFlush) {
                        val pcm = speechStream.toByteArray()
                        speechStream.reset()
                        hasSpeech = false
                        speechMs = 0L
                        silenceMs = 0L
                        chunkMs = 0L
                        onSpeechChunkReady(encodePcm16ToWav(pcm))
                    }
                }
            } catch (_: Throwable) {
                // Stopped gracefully or interrupted
            } finally {
                if (hasSpeech && speechMs >= MIN_SPEECH_MS) {
                    val pcm = speechStream.toByteArray()
                    if (pcm.isNotEmpty()) {
                        onSpeechChunkReady(encodePcm16ToWav(pcm))
                    }
                }
                onLevelChanged(0f)
                safeReleaseRecorder(recorder)
            }
        }
    }

    fun stop() {
        val job = recordingJob
        recordingJob = null
        job?.cancel()
        val recorder = audioRecord
        audioRecord = null
        if (recorder != null) {
            safeReleaseRecorder(recorder)
        }
    }

    private fun safeReleaseRecorder(recorder: AudioRecord) {
        try {
            if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                recorder.stop()
            }
        } catch (_: Throwable) {
        }
        try {
            recorder.release()
        } catch (_: Throwable) {
        }
    }
}
