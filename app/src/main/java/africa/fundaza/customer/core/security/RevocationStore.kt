package africa.fundaza.customer.core.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** Tokens signed out of on this phone that the server has not yet revoked. */
interface RevocationStore {
    suspend fun add(token: String)
    suspend fun all(): List<String>
    suspend fun remove(token: String)
}

private val Context.revocationStore: DataStore<Preferences> by preferencesDataStore(name = "pending_revocations")

/**
 * Kept apart from the session store, which sign-out clears, and encrypted as
 * the session token is: a token waiting here still opens the account until the
 * server revokes it.
 */
@Singleton
class KeystoreRevocationStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cipher: TokenCipher,
) : RevocationStore {

    override suspend fun add(token: String) {
        val (cipherText, iv) = cipher.encrypt(token)
        context.revocationStore.edit { it[PENDING] = it[PENDING].orEmpty() + "$cipherText:$iv" }
    }

    override suspend fun all(): List<String> = entries().map { it.second }

    override suspend fun remove(token: String) {
        val gone = entries().filter { it.second == token }.map { it.first }.toSet()
        if (gone.isNotEmpty()) context.revocationStore.edit { it[PENDING] = it[PENDING].orEmpty() - gone }
    }

    /** Each stored entry with the token it decrypts to; one that no longer decrypts is dropped. */
    private suspend fun entries(): List<Pair<String, String>> {
        val stored = context.revocationStore.data.first()[PENDING].orEmpty()
        val readable = stored.mapNotNull { entry ->
            val (cipherText, iv) = entry.split(':', limit = 2).takeIf { it.size == 2 } ?: return@mapNotNull null
            runCatching { entry to cipher.decrypt(cipherText, iv) }.getOrNull()
        }
        if (readable.size != stored.size) {
            // Key invalidated (e.g. device restored): unrecoverable, and the token expires on its own.
            context.revocationStore.edit { it[PENDING] = readable.map { r -> r.first }.toSet() }
        }
        return readable
    }

    private companion object {
        val PENDING = stringSetPreferencesKey("tokens")
    }
}
