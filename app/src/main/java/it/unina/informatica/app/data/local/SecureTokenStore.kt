package it.unina.informatica.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Archiviazione cifrata con Android Keystore (AES-256-GCM) per l'eventuale token OAuth GitHub,
 * senza dipendenze deprecate e compatibile da Android 8.0 (API 26) in su.
 */
class SecureTokenStore(context: Context) {
    private val prefs = context.getSharedPreferences("unina_secure_tokens", Context.MODE_PRIVATE)

    fun saveGithubToken(token: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        val encoded = Base64.encodeToString(iv + ciphertext, Base64.NO_WRAP)
        prefs.edit().putString(KEY_GITHUB_TOKEN, encoded).apply()
    }

    fun getGithubToken(): String? {
        val encoded = prefs.getString(KEY_GITHUB_TOKEN, null) ?: return null
        return runCatching {
            val raw = Base64.decode(encoded, Base64.NO_WRAP)
            if (raw.size <= GCM_IV_LEN) return null
            val iv = raw.copyOfRange(0, GCM_IV_LEN)
            val body = raw.copyOfRange(GCM_IV_LEN, raw.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(body), Charsets.UTF_8)
        }.getOrNull()
    }

    fun clearGithubToken() {
        prefs.edit().remove(KEY_GITHUB_TOKEN).apply()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        return gen.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "unina_github_oauth_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_GITHUB_TOKEN = "gh_token_gcm"
        private const val GCM_IV_LEN = 12
    }
}
