package com.mycall.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Process
import java.util.concurrent.atomic.AtomicBoolean

class AudioEngine {
    private val running = AtomicBoolean(false)
    private var thread: Thread? = null
    private val processor = VoiceProcessor(VoicePreset.DEEP)
    @Volatile private var preset = VoicePreset.DEEP

    fun setPreset(value: VoicePreset) {
        preset = value
        processor.setPreset(value)
    }

    fun start(onError: (String) -> Unit) {
        if (running.get()) return
        running.set(true)
        thread = Thread {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            val sampleRate = 16000
            val channelIn = AudioFormat.CHANNEL_IN_MONO
            val channelOut = AudioFormat.CHANNEL_OUT_MONO
            val encoding = AudioFormat.ENCODING_PCM_16BIT
            val minRecord = AudioRecord.getMinBufferSize(sampleRate, channelIn, encoding)
            val minTrack = AudioTrack.getMinBufferSize(sampleRate, channelOut, encoding)
            val bufferSize = maxOf(minRecord, minTrack, 2048)

            var recorder: AudioRecord? = null
            var track: AudioTrack? = null
            try {
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    sampleRate,
                    channelIn,
                    encoding,
                    bufferSize
                )

                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(encoding)
                    .setSampleRate(sampleRate)
                    .setChannelMask(channelOut)
                    .build()
                track = AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(bufferSize * 2)
                    .build()

                if (recorder.state != AudioRecord.STATE_INITIALIZED ||
                    track.state != AudioTrack.STATE_INITIALIZED
                ) {
                    throw IllegalStateException("Audio device could not be initialized")
                }

                val buffer = ShortArray(bufferSize)
                val phase = FloatArray(1)
                recorder.startRecording()
                track.play()

                while (running.get()) {
                    processor.setPreset(preset)
                    val readCount = recorder.read(buffer, 0, bufferSize)
                    if (readCount > 0) {
                        val changed = processor.process(buffer, readCount, phase)
                        track.write(changed, 0, changed.size)
                    }
                }
            } catch (error: Throwable) {
                onError(error.message ?: "Audio error")
            } finally {
                try { recorder?.stop() } catch (_: Throwable) {}
                recorder?.release()
                try { track?.stop() } catch (_: Throwable) {}
                track?.release()
                running.set(false)
            }
        }
        thread?.start()
    }

    fun stop() {
        running.set(false)
        thread?.join(500)
        thread = null
    }

    fun isRunning(): Boolean = running.get()
}
