package com.example.san.di

import android.content.Context
import com.example.san.data.db.AppDatabase
import com.example.san.data.repo.NotesRepository
import com.example.san.domain.usecase.*
import com.example.san.whisper.WhisperService

class AppContainer(context: Context) {

    private val dao = AppDatabase.get(context).dao()
    private val repo = NotesRepository(dao)

    val observeNotes = ObserveNotes(repo)
    val observeNote = ObserveNote(repo)
    val createNote = CreateNote(repo)
    val renameNote = RenameNote(repo)
    val deleteNote = DeleteNote(repo)
    val addTag = AddTag(repo)
    val removeTag = RemoveTag(repo)
    val setTranscript = SetTranscript(repo)

    val whisperService = WhisperService(context)
}