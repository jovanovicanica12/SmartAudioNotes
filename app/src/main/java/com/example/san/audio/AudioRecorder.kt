package com.example.san.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

class AudioRecorder(private val sampleRate: Int = 16000) {

    private var recorder: AudioRecord? = null
    private var recording = false

    fun start() {
        if (recording) return
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )

        recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            max(minBuf, sampleRate)
        )

        recorder?.startRecording()
        recording = true
    }

    fun stop() {
        recording = false
    }

    suspend fun stopAndSaveWav(outFile: File): File = withContext(Dispatchers.IO) {
        val r = recorder ?: error("Snimanje nije pokrenuto.")
        val buf = ShortArray(2048)
        val all = ArrayList<Short>(sampleRate * 60) // do ~60s u memoriji

        while (recording) {
            val read = r.read(buf, 0, buf.size)
            if (read > 0) {
                for (i in 0 until read) all.add(buf[i])
            }
        }

        r.stop()
        r.release()
        recorder = null

        val pcm = ShortArray(all.size)
        for (i in all.indices) pcm[i] = all[i]

        WavWriter.writeWav(outFile, sampleRate, pcm, pcm.size)
        outFile
    }
}