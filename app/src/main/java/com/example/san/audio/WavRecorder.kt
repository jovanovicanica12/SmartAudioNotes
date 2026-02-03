package com.example.san.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.concurrent.atomic.AtomicBoolean

class WavRecorder(
    private val sampleRate: Int = 16000,
    private val channelConfig: Int = AudioFormat.CHANNEL_IN_MONO,
    private val audioFormat: Int = AudioFormat.ENCODING_PCM_16BIT
) {
    private var audioRecord: AudioRecord? = null
    private var recThread: Thread? = null
    private val isRecording = AtomicBoolean(false)

    private var outFile: File? = null
    private var dataBytesWritten: Long = 0L

    fun isRecording(): Boolean = isRecording.get()

    fun start(outputWavFile: File) {
        if (isRecording.get()) return

        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        if (minBuf == AudioRecord.ERROR || minBuf == AudioRecord.ERROR_BAD_VALUE) {
            throw IllegalStateException("Neispravan minBufferSize: $minBuf")
        }

        val ar = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            audioFormat,
            minBuf * 2
        )

        if (ar.state != AudioRecord.STATE_INITIALIZED) {
            ar.release()
            throw IllegalStateException("AudioRecord nije inicijalizovan (STATE=${ar.state})")
        }

        outputWavFile.parentFile?.mkdirs()
        if (outputWavFile.exists()) outputWavFile.delete()

        outFile = outputWavFile
        dataBytesWritten = 0L

        FileOutputStream(outputWavFile).use { fos ->
            fos.write(makeWavHeaderPlaceholder())
        }

        audioRecord = ar
        isRecording.set(true)

        ar.startRecording()

        recThread = Thread {
            val buffer = ByteArray(minBuf)
            try {
                FileOutputStream(outputWavFile, true).use { fos ->
                    while (isRecording.get()) {
                        val read = ar.read(buffer, 0, buffer.size)
                        if (read > 0) {
                            fos.write(buffer, 0, read)
                            dataBytesWritten += read.toLong()
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }.apply { start() }
    }

    fun stop(): File? {
        if (!isRecording.get()) return null

        isRecording.set(false)

        val ar = audioRecord
        audioRecord = null

        try {
            ar?.stop()
        } catch (_: Throwable) { }
        try {
            ar?.release()
        } catch (_: Throwable) { }

        try {
            recThread?.join(800)
        } catch (_: Throwable) { }
        recThread = null

        val file = outFile
        if (file != null) {
            fixWavHeader(file, dataBytesWritten)
        }
        return file
    }

    private fun makeWavHeaderPlaceholder(): ByteArray {
        // 44 bajta WAV header (RIFF + fmt + data), popunjava se u fixWavHeader
        return ByteArray(44) { 0 }
    }

    private fun fixWavHeader(wavFile: File, pcmDataSize: Long) {
        val channels = if (channelConfig == AudioFormat.CHANNEL_IN_MONO) 1 else 2
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = (channels * (bitsPerSample / 8)).toShort()
        val riffChunkSize = 36 + pcmDataSize

        RandomAccessFile(wavFile, "rw").use { raf ->
            raf.seek(0)

            raf.writeBytes("RIFF")
            raf.writeIntLE(riffChunkSize.toInt())
            raf.writeBytes("WAVE")

            raf.writeBytes("fmt ")
            raf.writeIntLE(16) // PCM
            raf.writeShortLE(1) // audio format = PCM
            raf.writeShortLE(channels.toShort())
            raf.writeIntLE(sampleRate)
            raf.writeIntLE(byteRate)
            raf.writeShortLE(blockAlign)
            raf.writeShortLE(bitsPerSample.toShort())

            raf.writeBytes("data")
            raf.writeIntLE(pcmDataSize.toInt())
        }
    }

    private fun RandomAccessFile.writeIntLE(value: Int) {
        write(byteArrayOf(
            (value and 0xff).toByte(),
            ((value shr 8) and 0xff).toByte(),
            ((value shr 16) and 0xff).toByte(),
            ((value shr 24) and 0xff).toByte()
        ))
    }

    private fun RandomAccessFile.writeShortLE(value: Short) {
        val v = value.toInt()
        write(byteArrayOf(
            (v and 0xff).toByte(),
            ((v shr 8) and 0xff).toByte()
        ))
    }
}