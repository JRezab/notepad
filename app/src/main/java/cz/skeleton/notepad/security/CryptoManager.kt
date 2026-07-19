package cz.skeleton.notepad.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Dvouvrstvé šifrování soukromých poznámek:
 *
 * 1. Master klíč žije v Android Keystore (hardware), nejde exportovat a jeho použití
 *    vyžaduje biometrické ověření (CryptoObject v BiometricPrompt).
 * 2. Master klíč šifruje náhodný datový klíč (DEK), jehož zabalená podoba je uložena
 *    v souboru. Po ověření se DEK rozbalí do paměti a šifruje/dešifruje samotné poznámky.
 *
 * Jedno ověření tak odemkne celou sekci, ale data na disku zůstávají bez biometrie
 * kryptograficky nedostupná.
 */
object CryptoManager {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val MASTER_KEY_ALIAS = "notepad_master_key"
    private const val DEK_FILE_NAME = "notepad.dek"
    private const val AES_MODE = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12

    private fun keyStore(): KeyStore =
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun dekFile(context: Context): File = File(context.filesDir, DEK_FILE_NAME)

    fun hasDek(context: Context): Boolean = dekFile(context).exists()

    private fun getOrCreateMasterKey(): SecretKey {
        (keyStore().getKey(MASTER_KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                MASTER_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(true)
                .setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
                .setInvalidatedByBiometricEnrollment(true)
                .build()
        )
        return generator.generateKey()
    }

    /** Cipher pro první nastavení (zabalení nového DEK). Vyžaduje autorizaci biometrií. */
    fun setupCipher(): Cipher =
        Cipher.getInstance(AES_MODE).apply { init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey()) }

    /** Cipher pro odemčení existujícího DEK. Vyžaduje autorizaci biometrií. */
    fun unlockCipher(context: Context): Cipher {
        val iv = dekFile(context).readBytes().copyOfRange(0, GCM_IV_BYTES)
        return Cipher.getInstance(AES_MODE).apply {
            init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        }
    }

    /** Vygeneruje nový DEK, zabalí ho autorizovaným cipherem a uloží [iv][ciphertext]. */
    fun createDek(context: Context, authorizedCipher: Cipher): SecretKey {
        val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val wrapped = authorizedCipher.doFinal(raw)
        dekFile(context).writeBytes(authorizedCipher.iv + wrapped)
        return SecretKeySpec(raw, KeyProperties.KEY_ALGORITHM_AES)
    }

    fun unwrapDek(context: Context, authorizedCipher: Cipher): SecretKey {
        val bytes = dekFile(context).readBytes()
        val raw = authorizedCipher.doFinal(bytes.copyOfRange(GCM_IV_BYTES, bytes.size))
        return SecretKeySpec(raw, KeyProperties.KEY_ALGORITHM_AES)
    }

    fun encrypt(dek: SecretKey, plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_MODE)
        cipher.init(Cipher.ENCRYPT_MODE, dek)
        return cipher.iv + cipher.doFinal(plaintext)
    }

    fun decrypt(dek: SecretKey, blob: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_MODE)
        cipher.init(
            Cipher.DECRYPT_MODE,
            dek,
            GCMParameterSpec(GCM_TAG_BITS, blob.copyOfRange(0, GCM_IV_BYTES)),
        )
        return cipher.doFinal(blob.copyOfRange(GCM_IV_BYTES, blob.size))
    }

    /**
     * Smaže master klíč i zabalený DEK. Volá se když se biometrie na zařízení změnila
     * a klíč byl systémem zneplatněn — soukromé poznámky pak nelze obnovit.
     */
    fun resetPrivateStorage(context: Context) {
        runCatching { keyStore().deleteEntry(MASTER_KEY_ALIAS) }
        dekFile(context).delete()
    }
}
