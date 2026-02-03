package com.example.san.ui.record

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.san.audio.WavRecorder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class RecordUiState(
    val title: String = "",
    val isRecording: Boolean = false,
    val audioPath: String? = null,
    val error: String? = null,
    val saving: Boolean = false
)

class RecordViewModel(
    app: Application,
    private val createNote: suspend (title: String, audioPath: String) -> Long
) : AndroidViewModel(app) {

    private val _ui = MutableStateFlow(RecordUiState())
    val ui = _ui.asStateFlow()

    private val recorder = WavRecorder()
    private var currentFile: File? = null

    fun onTitleChange(v: String) {
        _ui.value = _ui.value.copy(title = v)
    }

    fun startRecording() {
        viewModelScope.launch {
            try {
                val ctx = getApplication<Application>()

                val dir = File(ctx.filesDir, "audio")
                dir.mkdirs()

                val file = File(dir, "note_${System.currentTimeMillis()}.wav")
                currentFile = file

                recorder.start(file)

                _ui.value = _ui.value.copy(
                    isRecording = true,
                    audioPath = file.absolutePath,
                    error = null
                )
            } catch (e: Exception) {
                _ui.value = _ui.value.copy(
                    error = e.message ?: "Greška pri snimanju."
                )
            }
        }
    }

    fun setError(msg: String) {
        _ui.update { it.copy(error = msg) }
    }

    private fun stopRecordingInternal() {
        val stoppedFile = recorder.stop() ?: currentFile
        val file = stoppedFile ?: return

        _ui.value = _ui.value.copy(
            isRecording = false,
            audioPath = file.absolutePath
        )
    }

    fun stopIUpisiBelesku(onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            try {
                _ui.value = _ui.value.copy(saving = true, error = null)

                if (_ui.value.isRecording) {
                    stopRecordingInternal()
                }

                val title = _ui.value.title.trim().ifBlank { "Bez naslova" }
                val audioPath = _ui.value.audioPath

                if (audioPath.isNullOrBlank()) {
                    _ui.value = _ui.value.copy(
                        saving = false,
                        error = "Audio putanja je prazna."
                    )
                    return@launch
                }

                val f = File(audioPath)
                val size = if (f.exists()) f.length() else 0L

                if (!f.exists() || size <= 44L) {
                    _ui.value = _ui.value.copy(
                        saving = false,
                        error = "Audio fajl nije validan (veličina ${size}B). Proveri dozvolu za mikrofon."
                    )
                    return@launch
                }

                val newId = createNote(title, audioPath)

                _ui.value = _ui.value.copy(saving = false, error = null)
                onSaved(newId)
            } catch (e: Exception) {
                _ui.value = _ui.value.copy(
                    saving = false,
                    error = e.message ?: "Greška pri čuvanju beleške."
                )
            }
        }
    }
}