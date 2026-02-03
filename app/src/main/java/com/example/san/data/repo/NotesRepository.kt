package com.example.san.data.repo


import com.example.san.data.db.*
import kotlinx.coroutines.flow.Flow

class NotesRepository(private val dao: NotesDao) {

    fun observeNotes(search: String): Flow<List<NoteWithTags>> =
        if (search.isBlank()) dao.observeAll() else dao.observeSearch(search.trim())

    fun observeNote(id: Long): Flow<NoteWithTags?> = dao.observeOne(id)

    suspend fun createNote(title: String, audioPath: String): Long {
        val t = title.trim().ifBlank { "Bez naslova" }
        return dao.insertNote(NoteEntity(title = t, audioPath = audioPath))
    }

    suspend fun renameNote(note: NoteEntity, newTitle: String) {
        val t = newTitle.trim().ifBlank { note.title }
        dao.updateNote(note.copy(title = t))
    }

    suspend fun deleteNote(note: NoteEntity) = dao.deleteNote(note)

    suspend fun addTag(noteId: Long, tagNameRaw: String) {
        val tagName = tagNameRaw.trim().lowercase()
        if (tagName.isBlank()) return

        val existing = dao.findTagByName(tagName)
        val tagId = existing?.id ?: dao.insertTag(TagEntity(name = tagName))
        dao.insertCrossRef(NoteTagCrossRef(noteId, tagId))
    }

    suspend fun removeTag(noteId: Long, tagId: Long) {
        dao.deleteCrossRef(noteId, tagId)
    }

    suspend fun setTranscript(noteId: Long, text: String) {
        dao.updateTranscript(noteId, text)
    }
}