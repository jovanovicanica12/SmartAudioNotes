package com.example.san.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.san.SmartAudioNotesApp
import com.example.san.di.AppContainer
import com.example.san.ui.detail.NoteDetailViewModel
import com.example.san.ui.home.HomeViewModel
import com.example.san.ui.record.RecordViewModel

class HomeVmFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return HomeViewModel(container.observeNotes) as T
    }
}

class RecordVmFactory(
    private val app: SmartAudioNotesApp
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RecordViewModel::class.java)) {
            return RecordViewModel(
                app = app,
                createNote = { title, audioPath ->
                    app.container.createNote(title, audioPath)
                }
            ) as T
        }
        throw IllegalArgumentException("Nepoznat ViewModel: $modelClass")
    }
}

class DetailVmFactory(
    private val noteId: Long,
    private val container: AppContainer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return NoteDetailViewModel(
            noteId = noteId,
            observeNote = container.observeNote,
            renameNote = container.renameNote,
            deleteNote = container.deleteNote,
            addTag = container.addTag,
            removeTag = container.removeTag,
            setTranscript = container.setTranscript,
            whisper = container.whisperService
        ) as T
    }
}