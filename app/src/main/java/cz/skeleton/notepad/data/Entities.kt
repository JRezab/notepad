package cz.skeleton.notepad.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val pinned: Boolean = false,
    val updatedAt: Long,
)

/**
 * Soukromá poznámka: title + content jsou zašifrované v [blob] (AES-GCM, klíč
 * odemykaný biometrií). V plaintextu zůstávají jen metadata potřebná pro řazení.
 */
@Entity(tableName = "private_notes")
data class PrivateNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val blob: ByteArray,
    val pinned: Boolean = false,
    val updatedAt: Long,
)
