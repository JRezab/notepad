package cz.skeleton.notepad.security

import android.content.Context
import android.content.ContextWrapper
import android.security.keystore.KeyPermanentlyInvalidatedException
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import javax.crypto.SecretKey

sealed interface UnlockResult {
    data class Success(val dek: SecretKey) : UnlockResult
    data class Error(val message: String) : UnlockResult

    /** Biometrie na zařízení se změnila a master klíč byl zneplatněn. */
    data object KeyInvalidated : UnlockResult
    data object Cancelled : UnlockResult
}

object BiometricGate {

    fun canAuthenticate(context: Context): Boolean =
        BiometricManager.from(context)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS

    /**
     * Ukáže BiometricPrompt s CryptoObject navázaným na master klíč v Keystore.
     * Při prvním použití vytvoří nový DEK, jinak rozbalí existující.
     */
    fun unlock(activity: FragmentActivity, onResult: (UnlockResult) -> Unit) {
        val context = activity.applicationContext
        val firstTime = !CryptoManager.hasDek(context)

        val cipher = try {
            if (firstTime) CryptoManager.setupCipher() else CryptoManager.unlockCipher(context)
        } catch (e: KeyPermanentlyInvalidatedException) {
            onResult(UnlockResult.KeyInvalidated)
            return
        } catch (e: Exception) {
            onResult(UnlockResult.Error(e.message ?: "Chyba šifrování"))
            return
        }

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                val authorized = result.cryptoObject?.cipher
                if (authorized == null) {
                    onResult(UnlockResult.Error("Chybí autorizovaný cipher"))
                    return
                }
                try {
                    val dek =
                        if (firstTime) CryptoManager.createDek(context, authorized)
                        else CryptoManager.unwrapDek(context, authorized)
                    onResult(UnlockResult.Success(dek))
                } catch (e: Exception) {
                    onResult(UnlockResult.Error(e.message ?: "Odemčení selhalo"))
                }
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_CANCELED,
                    -> onResult(UnlockResult.Cancelled)
                    else -> onResult(UnlockResult.Error(errString.toString()))
                }
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Soukromé poznámky")
            .setSubtitle(
                if (firstTime) "Nastavení soukromého prostoru" else "Odemknout biometrií"
            )
            .setNegativeButtonText("Zrušit")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback)
            .authenticate(promptInfo, BiometricPrompt.CryptoObject(cipher))
    }
}

fun Context.findActivity(): FragmentActivity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is FragmentActivity) return current
        current = current.baseContext
    }
    return null
}
