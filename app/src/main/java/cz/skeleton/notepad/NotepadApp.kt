package cz.skeleton.notepad

import android.app.Application
import androidx.room.Room
import cz.skeleton.notepad.data.NotepadDatabase
import cz.skeleton.notepad.data.PlainNotesRepository
import cz.skeleton.notepad.data.PrivateNotesRepository

class NotepadApp : Application() {

    val database: NotepadDatabase by lazy {
        Room.databaseBuilder(this, NotepadDatabase::class.java, "notepad.db").build()
    }

    val notesRepository: PlainNotesRepository by lazy {
        PlainNotesRepository(database.noteDao())
    }

    val privateNotesRepository: PrivateNotesRepository by lazy {
        PrivateNotesRepository(database.privateNoteDao())
    }
}
