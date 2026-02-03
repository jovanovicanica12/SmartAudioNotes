package com.example.san.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NotesDao {

    @Transaction
    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE title LIKE '%' || :q || '%' ORDER BY createdAt DESC")
    fun observeSearch(q: String): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id")
    fun observeOne(id: Long): Flow<NoteWithTags?>

    @Insert
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("UPDATE notes SET transcript = :text WHERE id = :id")
    suspend fun updateTranscript(id: Long, text: String)

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun findTagByName(name: String): TagEntity?

    @Insert
    suspend fun insertTag(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(ref: NoteTagCrossRef)

    @Query("DELETE FROM note_tags WHERE noteId = :noteId AND tagId = :tagId")
    suspend fun deleteCrossRef(noteId: Long, tagId: Long)
}