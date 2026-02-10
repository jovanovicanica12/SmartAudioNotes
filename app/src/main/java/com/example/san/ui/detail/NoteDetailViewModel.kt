package com.example.san.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.san.data.db.NoteWithTags
import com.example.san.domain.usecase.AddTag
import com.example.san.domain.usecase.DeleteNote
import com.example.san.domain.usecase.ObserveNote
import com.example.san.domain.usecase.RemoveTag
import com.example.san.domain.usecase.RenameNote
import com.example.san.domain.usecase.SetTranscript
import com.example.san.whisper.WhisperService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class DetailUiState(
    val data: NoteWithTags? = null,
    val edit: Boolean = false,
    val izmenjenNaslov: String = "",
    val noviTag: String = "",
    val transkribuje: Boolean = false,
    val greska: String? = null
)

class NoteDetailViewModel(
    private val noteId: Long,
    private val observeNote: ObserveNote,
    private val renameNote: RenameNote,
    private val deleteNote: DeleteNote,
    private val addTag: AddTag,
    private val removeTag: RemoveTag,
    private val setTranscript: SetTranscript,
    private val whisper: WhisperService
) : ViewModel() {

    private val _ui = MutableStateFlow(DetailUiState())
    val ui: StateFlow<DetailUiState> = _ui

    init {
        viewModelScope.launch {
            observeNote(noteId).collect { nw ->
                _ui.value = _ui.value.copy(
                    data = nw,
                    izmenjenNaslov = if (_ui.value.edit) _ui.value.izmenjenNaslov else (nw?.note?.title ?: "")
                )
            }
        }
    }

    fun toggleEdit() {
        val cur = _ui.value.data?.note?.title.orEmpty()
        _ui.value = _ui.value.copy(edit = !_ui.value.edit, izmenjenNaslov = cur, greska = null)
    }

    fun onNaslovChange(v: String) {
        _ui.value = _ui.value.copy(izmenjenNaslov = v)
    }

    fun sacuvajNaslov() {
        val note = _ui.value.data?.note ?: return
        viewModelScope.launch {
            runCatching { renameNote(note, _ui.value.izmenjenNaslov) }
                .onFailure { _ui.value = _ui.value.copy(greska = it.message) }
            _ui.value = _ui.value.copy(edit = false)
        }
    }

    fun odustani() {
        val cur = _ui.value.data?.note?.title.orEmpty()
        _ui.value = _ui.value.copy(edit = false, izmenjenNaslov = cur)
    }

    fun onNoviTagChange(v: String) {
        _ui.value = _ui.value.copy(noviTag = v)
    }

    fun dodajTag() {
        val tag = _ui.value.noviTag
        viewModelScope.launch {
            runCatching { addTag(noteId, tag) }
                .onFailure { _ui.value = _ui.value.copy(greska = it.message) }
            _ui.value = _ui.value.copy(noviTag = "")
        }
    }

    fun obrisiTag(tagId: Long) {
        viewModelScope.launch {
            runCatching { removeTag(noteId, tagId) }
                .onFailure { _ui.value = _ui.value.copy(greska = it.message) }
        }
    }

    fun obrisiBelešku(onDeleted: () -> Unit) {
        val note = _ui.value.data?.note ?: return
        viewModelScope.launch {
            runCatching {
                deleteNote(note)
                runCatching { File(note.audioPath).delete() }
                onDeleted()
            }.onFailure {
                _ui.value = _ui.value.copy(greska = it.message)
            }
        }
    }

    fun transkribuj() {
        val note = _ui.value.data?.note ?: return
        _ui.value = _ui.value.copy(transkribuje = true, greska = null)

        viewModelScope.launch {
            runCatching {
                val text = withContext(Dispatchers.IO) {
                    whisper.transcribe(note.audioPath, "sr")
                }
                setTranscript(noteId, text)
            }.onFailure {
                _ui.value = _ui.value.copy(greska = it.message ?: "Transkripcija nije uspela.")
            }
            _ui.value = _ui.value.copy(transkribuje = false)
        }
    }
}