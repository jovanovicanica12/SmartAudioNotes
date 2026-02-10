package com.example.san.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max

class WavRecorder(
    private val sampleRate: Int = 16000,
    private val channels: Int = 1,
    private val bitsPerSample: Int = 16
) {
    private var audioRecord: AudioRecord? = null
    private var recThread: Thread? = null
    private val isRecording = AtomicBoolean(false)

    private var outFile: File? = null

    fun isRecording(): Boolean = isRecording.get()

    fun start(outputWavFile: File) {
        if (isRecording.get()) return

        val channelConfig = if (channels == 1) {
            AudioFormat.CHANNEL_IN_MONO
        } else {
            AudioFormat.CHANNEL_IN_STEREO
        }
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT

        val minBufBytes = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        if (minBufBytes <= 0) throw IllegalStateException("Neispravan minBufferSize: $minBufBytes")

        val bufferSizeBytes = max(minBufBytes, sampleRate) * 2

        val ar = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            audioFormat,
            bufferSizeBytes
        )

        if (ar.state != AudioRecord.STATE_INITIALIZED) {
            ar.release()
            throw IllegalStateException("AudioRecord nije inicijalizovan (STATE=${ar.state})")
        }

        outputWavFile.parentFile?.mkdirs()
        if (outputWavFile.exists()) outputWavFile.delete()

        outFile = outputWavFile

        FileOutputStream(outputWavFile).use { it.write(ByteArray(44)) }

        audioRecord = ar
        isRecording.set(true)

        ar.startRecording()

        recThread = Thread {
            val shortBuf = ShortArray(minBufBytes / 2)
            try {
                FileOutputStream(outputWavFile, true).use { fos ->
                    while (isRecording.get()) {
                        val readShorts = ar.read(shortBuf, 0, shortBuf.size)
                        if (readShorts > 0) {
                            val bytes = ByteArray(readShorts * 2)
                            var bi = 0
                            for (i in 0 until readShorts) {
                                val s = shortBuf[i].toInt()
                                bytes[bi++] = (s and 0xFF).toByte()
                                bytes[bi++] = ((s shr 8) and 0xFF).toByte()
                            }
                            fos.write(bytes)
                            fos.flush()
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

        try { ar?.stop() } catch (_: Throwable) {}
        try { ar?.release() } catch (_: Throwable) {}

        try { recThread?.join() } catch (_: Throwable) {}
        recThread = null

        val file = outFile
        if (file != null) {
            val pcmDataSizeBytes = (file.length() - 44L).coerceAtLeast(0L)
            fixWavHeader(
                wavFile = file,
                pcmDataSizeBytes = pcmDataSizeBytes,
                sampleRate = sampleRate,
                channels = channels,
                bitsPerSample = bitsPerSample
            )
        }

        return file
    }

    private fun fixWavHeader(
        wavFile: File,
        pcmDataSizeBytes: Long,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ) {
        val bytesPerSample = bitsPerSample / 8
        val byteRate = sampleRate * channels * bytesPerSample
        val blockAlign = (channels * bytesPerSample).toShort()
        val dataSize = pcmDataSizeBytes.toInt()
        val riffChunkSize = 36 + dataSize

        RandomAccessFile(wavFile, "rw").use { raf ->
            raf.seek(0)

            raf.writeBytes("RIFF")
            raf.writeIntLE(riffChunkSize)
            raf.writeBytes("WAVE")

            raf.writeBytes("fmt ")
            raf.writeIntLE(16)
            raf.writeShortLE(1)
            raf.writeShortLE(channels.toShort())
            raf.writeIntLE(sampleRate)
            raf.writeIntLE(byteRate)
            raf.writeShortLE(blockAlign)
            raf.writeShortLE(bitsPerSample.toShort())

            raf.writeBytes("data")
            raf.writeIntLE(dataSize)
        }
    }

    private fun RandomAccessFile.writeIntLE(v: Int) {
        write(v and 0xFF)
        write((v shr 8) and 0xFF)
        write((v shr 16) and 0xFF)
        write((v shr 24) and 0xFF)
    }

    private fun RandomAccessFile.writeShortLE(v: Short) {
        val i = v.toInt()
        write(i and 0xFF)
        write((i shr 8) and 0xFF)
    }
}