package africa.fundaza.customer.core.security

import kotlin.time.Clock
import kotlin.time.Instant

data class StoredToken(val token: String, val expiresAt: Instant?) {
    fun isExpired(now: Instant = Clock.System.now()): Boolean = expiresAt?.let { it < now } ?: false
}

/** Where the bearer token lives between launches. */
interface TokenStore {
    suspend fun load(): StoredToken?
    suspend fun save(token: StoredToken)
    suspend fun clear()
}
