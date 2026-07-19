package cz.skeleton.notepad.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun get(id: Long): Note?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: Note): Long

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE notes SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)
}

@Dao
interface PrivateNoteDao {
    @Query("SELECT * FROM private_notes ORDER BY pinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<PrivateNote>>

    @Query("SELECT * FROM private_notes WHERE id = :id")
    suspend fun get(id: Long): PrivateNote?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: PrivateNote): Long

    @Query("DELETE FROM private_notes WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE private_notes SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM private_notes")
    suspend fun clearAll()
}
