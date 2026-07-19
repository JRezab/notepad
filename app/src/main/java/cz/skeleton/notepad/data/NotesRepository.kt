package cz.skeleton.notepad.data

import cz.skeleton.notepad.security.CryptoManager
import cz.skeleton.notepad.security.PrivateSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

data class NoteUi(
    val id: Long,
    val title: String,
    val content: String,
    val pinned: Boolean,
    val updatedAt: Long,
)

const val NEW_NOTE_ID = -1L

/** Společné rozhraní pro běžné i soukromé poznámky — UI je díky němu sdílené. */
interface NotesRepository {
    fun observeNotes(): Flow<List<NoteUi>>
    suspend fun get(id: Long): NoteUi?

    /** Vloží nebo upraví poznámku, vrací její id. */
    suspend fun upsert(id: Long, title: String, content: String): Long
    suspend fun delete(id: Long)
    suspend fun setPinned(id: Long, pinned: Boolean)
}

class PlainNotesRepository(private val dao: NoteDao) : NotesRepository {

    override fun observeNotes(): Flow<List<NoteUi>> =
        dao.observeAll().map { list ->
            list.map { NoteUi(it.id, it.title, it.content, it.pinned, it.updatedAt) }
        }

    override suspend fun get(id: Long): NoteUi? =
        dao.get(id)?.let { NoteUi(it.id, it.title, it.content, it.pinned, it.updatedAt) }

    override suspend fun upsert(id: Long, title: String, content: String): Long {
        val existing = if (id != NEW_NOTE_ID) dao.get(id) else null
        val rowId = dao.upsert(
            Note(
                id = if (id == NEW_NOTE_ID) 0 else id,
                title = title,
                content = content,
                pinned = existing?.pinned ?: false,
                updatedAt = System.currentTimeMillis(),
            )
        )
        return if (id == NEW_NOTE_ID) rowId else id
    }

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun setPinned(id: Long, pinned: Boolean) = dao.setPinned(id, pinned)
}

class PrivateNotesRepository(private val dao: PrivateNoteDao) : NotesRepository {

    override fun observeNotes(): Flow<List<NoteUi>> =
        dao.observeAll().map { list ->
            val dek = PrivateSession.dek ?: return@map emptyList()
            list.mapNotNull { entity -> runCatching { decrypt(entity) }.getOrNull() }
        }

    override suspend fun get(id: Long): NoteUi? {
        PrivateSession.dek ?: return null
        return dao.get(id)?.let { entity -> runCatching { decrypt(entity) }.getOrNull() }
    }

    override suspend fun upsert(id: Long, title: String, content: String): Long {
        val dek = checkNotNull(PrivateSession.dek) { "Soukromé poznámky jsou zamčené" }
        val payload = JSONObject()
            .put("title", title)
            .put("content", content)
            .toString()
            .toByteArray(Charsets.UTF_8)
        val existing = if (id != NEW_NOTE_ID) dao.get(id) else null
        val rowId = dao.upsert(
            PrivateNote(
                id = if (id == NEW_NOTE_ID) 0 else id,
                blob = CryptoManager.encrypt(dek, payload),
                pinned = existing?.pinned ?: false,
                updatedAt = System.currentTimeMillis(),
            )
        )
        return if (id == NEW_NOTE_ID) rowId else id
    }

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun setPinned(id: Long, pinned: Boolean) = dao.setPinned(id, pinned)

    suspend fun clearAll() = dao.clearAll()

    private fun decrypt(entity: PrivateNote): NoteUi {
        val dek = checkNotNull(PrivateSession.dek)
        val json = JSONObject(String(CryptoManager.decrypt(dek, entity.blob), Charsets.UTF_8))
        return NoteUi(
            id = entity.id,
            title = json.optString("title"),
            content = json.optString("content"),
            pinned = entity.pinned,
            updatedAt = entity.updatedAt,
        )
    }
}
