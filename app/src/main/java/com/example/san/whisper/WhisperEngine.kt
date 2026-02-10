package com.example.san.whisper

object WhisperEngine {

    init {
        System.loadLibrary("whisper_jni")
    }

    external fun transcribeWavNative(
        modelPath: String,
        wavPath: String,
        language: String
    ): String

    fun transcribeWav(
        modelPath: String,
        wavPath: String,
        language: String = "sr"
    ): String {
        return transcribeWavNative(modelPath, wavPath, language)
    }
}