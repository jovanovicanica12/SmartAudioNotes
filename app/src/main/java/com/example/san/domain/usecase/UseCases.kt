package com.example.san.domain.usecase

import com.example.san.data.db.NoteEntity
import com.example.san.data.db.NoteWithTags
import com.example.san.data.repo.NotesRepository
import kotlinx.coroutines.flow.Flow

class ObserveNotes(private val repo: NotesRepository) {
    operator fun invoke(search: String): Flow<List<NoteWithTags>> = repo.observeNotes(search)
}
class ObserveNote(private val repo: NotesRepository) {
    operator fun invoke(id: Long): Flow<NoteWithTags?> = repo.observeNote(id)
}
class CreateNote(private val repo: NotesRepository) {
    suspend operator fun invoke(title: String, audioPath: String): Long = repo.createNote(title, audioPath)
}
class RenameNote(private val repo: NotesRepository) {
    suspend operator fun invoke(note: NoteEntity, newTitle: String) = repo.renameNote(note, newTitle)
}
class DeleteNote(private val repo: NotesRepository) {
    suspend operator fun invoke(note: NoteEntity) = repo.deleteNote(note)
}
class AddTag(private val repo: NotesRepository) {
    suspend operator fun invoke(noteId: Long, tag: String) = repo.addTag(noteId, tag)
}
class RemoveTag(private val repo: NotesRepository) {
    suspend operator fun invoke(noteId: Long, tagId: Long) = repo.removeTag(noteId, tagId)
}
class SetTranscript(private val repo: NotesRepository) {
    suspend operator fun invoke(noteId: Long, text: String) = repo.setTranscript(noteId, text)
}