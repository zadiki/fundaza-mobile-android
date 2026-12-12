package africa.fundaza.customer.security

import africa.fundaza.customer.core.security.StoredToken
import africa.fundaza.customer.core.security.TokenStore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlin.time.Instant

private val Context.sessionStore: DataStore<Preferences> by preferencesDataStore(name = "session")

/**
 * The API is explicit: the token is "shown once and never retrievable again;
 * store it in the platform keystore, not in preferences". So the token is
 * encrypted with an AES-GCM key that never leaves the Android Keystore, and
 * only the ciphertext touches disk.
 */
class KeystoreTokenStore(
    private val context: Context,
    private val cipher: TokenCipher,
) : TokenStore {

    override suspend fun load(): StoredToken? {
        val prefs = context.sessionStore.data.first()
        val cipherText = prefs[CIPHER_TEXT] ?: return null
        val iv = prefs[IV] ?: return null
        val token = runCatching { cipher.decrypt(cipherText, iv) }.getOrNull()
        if (token == null) {
            // Key was invalidated (e.g. device restored); the token is unrecoverable.
            clear()
            return null
        }
        val expiresAt = prefs[EXPIRES_AT]?.let { runCatching { Instant.parse(it) }.getOrNull() }
        return StoredToken(token, expiresAt)
    }

    override suspend fun save(token: StoredToken) {
        val (cipherText, iv) = cipher.encrypt(token.token)
        context.sessionStore.edit {
            it[CIPHER_TEXT] = cipherText
            it[IV] = iv
            if (token.expiresAt != null) it[EXPIRES_AT] = token.expiresAt.toString() else it.remove(EXPIRES_AT)
        }
    }

    override suspend fun clear() {
        context.sessionStore.edit { it.clear() }
    }

    private companion object {
        val CIPHER_TEXT = stringPreferencesKey("token_ct")
        val IV = stringPreferencesKey("token_iv")
        val EXPIRES_AT = stringPreferencesKey("expires_at")
    }
}
