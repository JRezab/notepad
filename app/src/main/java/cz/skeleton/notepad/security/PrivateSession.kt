package cz.skeleton.notepad.security

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import javax.crypto.SecretKey

/**
 * Drží rozbalený datový klíč (DEK) jen po dobu, kdy je uživatel v sekci soukromých
 * poznámek. Maže se při opuštění sekce a při odchodu aplikace do pozadí.
 */
object PrivateSession {

    var dek: SecretKey? by mutableStateOf(null)
        private set

    val unlocked: Boolean get() = dek != null

    fun unlock(key: SecretKey) {
        dek = key
    }

    fun clear() {
        dek = null
    }
}
