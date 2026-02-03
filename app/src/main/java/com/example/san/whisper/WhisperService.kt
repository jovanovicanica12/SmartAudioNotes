package com.example.san.whisper

import android.content.Context
import java.io.File


class WhisperService(
    private val context: Context
) {
    private fun modelFile(): File =
        File(context.filesDir, "whisper/ggml-tiny-q5_1.bin")

    fun transcribe(
        wavPath: String,
        language: String = "sr"
    ): String {
        val model = modelFile()
        require(model.exists()) {
            "Whisper model ne postoji: ${model.absolutePath}"
        }

        return WhisperEngine.transcribeWavNative(
            modelPath = model.absolutePath,
            wavPath = wavPath,
            language = language
        )
    }
}