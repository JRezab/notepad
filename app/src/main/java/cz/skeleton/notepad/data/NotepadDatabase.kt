package cz.skeleton.notepad.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [Note::class, PrivateNote::class],
    version = 1,
    exportSchema = false,
)
abstract class NotepadDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun privateNoteDao(): PrivateNoteDao
}
