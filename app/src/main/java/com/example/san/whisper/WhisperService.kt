package com.example.san.whisper

import android.content.Context
import java.io.File

class WhisperService(private val context: Context) {

    fun modelFile(): File = File(context.filesDir, "whisper/ggml-base-q5_1.bin")

    fun transcribe(wavPath: String, language: String = "sr"): String {
        val model = modelFile()
        require(model.exists() && model.length() > 0) {
            "Whisper model ne postoji ili je prazan: ${model.absolutePath}"
        }

        return WhisperEngine.transcribeWav(
            modelPath = model.absolutePath,
            wavPath = wavPath,
            language = language
        )
    }
}