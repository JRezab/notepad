package cz.skeleton.notepad.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.skeleton.notepad.data.NEW_NOTE_ID
import cz.skeleton.notepad.data.NoteUi
import cz.skeleton.notepad.data.NotesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VMFactory<T : ViewModel>(private val creator: () -> T) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
}

class NoteListViewModel(private val repo: NotesRepository) : ViewModel() {

    val query = MutableStateFlow("")

    val notes = combine(repo.observeNotes(), query) { list, q ->
        if (q.isBlank()) list
        else list.filter {
            it.title.contains(q, ignoreCase = true) || it.content.contains(q, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun togglePin(note: NoteUi) = viewModelScope.launch { repo.setPinned(note.id, !note.pinned) }

    fun delete(note: NoteUi) = viewModelScope.launch { repo.delete(note.id) }
}

class EditorViewModel(
    private val repo: NotesRepository,
    initialId: Long,
) : ViewModel() {

    var title by mutableStateOf("")
        private set
    var content by mutableStateOf("")
        private set
    var pinned by mutableStateOf(false)
        private set

    private var currentId = initialId
    private var loaded = false
    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            if (currentId != NEW_NOTE_ID) {
                repo.get(currentId)?.let {
                    title = it.title
                    content = it.content
                    pinned = it.pinned
                }
            }
            loaded = true
        }
    }

    fun onTitleChange(value: String) {
        title = value
        scheduleSave()
    }

    fun onContentChange(value: String) {
        content = value
        scheduleSave()
    }

    fun togglePin() {
        pinned = !pinned
        viewModelScope.launch {
            saveNow()
            if (currentId != NEW_NOTE_ID) repo.setPinned(currentId, pinned)
        }
    }

    fun deleteAndClose(onDone: () -> Unit) {
        saveJob?.cancel()
        viewModelScope.launch {
            if (currentId != NEW_NOTE_ID) repo.delete(currentId)
            currentId = NEW_NOTE_ID
            onDone()
        }
    }

    /** Uloží rozdělanou práci a teprve pak zavře editor. */
    fun close(onDone: () -> Unit) {
        saveJob?.cancel()
        viewModelScope.launch {
            saveNow()
            onDone()
        }
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(400)
            saveNow()
        }
    }

    private suspend fun saveNow() {
        if (!loaded) return
        if (title.isBlank() && content.isBlank()) {
            // Prázdnou poznámku nezakládáme; existující prázdnou smažeme.
            if (currentId != NEW_NOTE_ID) {
                repo.delete(currentId)
                currentId = NEW_NOTE_ID
            }
            return
        }
        currentId = repo.upsert(currentId, title, content)
    }
}
