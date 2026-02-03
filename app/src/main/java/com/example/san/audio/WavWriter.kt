package com.example.san.audio

import java.io.File
import java.io.RandomAccessFile
import kotlin.math.min

object WavWriter {
    fun writeWav(file: File, sampleRate: Int, pcm16: ShortArray, samplesCount: Int) {
        RandomAccessFile(file, "rw").use { raf ->
            raf.setLength(0)

            val byteRate = sampleRate * 2
            val dataSize = samplesCount * 2
            val chunkSize = 36 + dataSize

            fun writeString(s: String) = raf.writeBytes(s)
            fun writeIntLE(v: Int) {
                raf.write(v and 0xFF)
                raf.write((v shr 8) and 0xFF)
                raf.write((v shr 16) and 0xFF)
                raf.write((v shr 24) and 0xFF)
            }
            fun writeShortLE(v: Int) {
                raf.write(v and 0xFF)
                raf.write((v shr 8) and 0xFF)
            }

            writeString("RIFF")
            writeIntLE(chunkSize)
            writeString("WAVE")

            writeString("fmt ")
            writeIntLE(16)
            writeShortLE(1)
            writeShortLE(1)
            writeIntLE(sampleRate)
            writeIntLE(byteRate)
            writeShortLE(2)
            writeShortLE(16)

            writeString("data")
            writeIntLE(dataSize)

            val buf = ByteArray(4096)
            var i = 0
            while (i < samplesCount) {
                val n = min((buf.size / 2), samplesCount - i)
                var bi = 0
                for (k in 0 until n) {
                    val s = pcm16[i + k].toInt()
                    buf[bi++] = (s and 0xFF).toByte()
                    buf[bi++] = ((s shr 8) and 0xFF).toByte()
                }
                raf.write(buf, 0, bi)
                i += n
            }
        }
    }
}