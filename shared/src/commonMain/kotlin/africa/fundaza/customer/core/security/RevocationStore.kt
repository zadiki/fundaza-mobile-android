package africa.fundaza.customer.core.security

/**
 * Tokens signed out of on this phone that the server has not yet revoked.
 * Kept apart from the session store, which sign-out clears, and as protected
 * as the session token is: a token waiting here still opens the account until
 * the server revokes it.
 */
interface RevocationStore {
    suspend fun add(token: String)
    suspend fun all(): List<String>
    suspend fun remove(token: String)
}
