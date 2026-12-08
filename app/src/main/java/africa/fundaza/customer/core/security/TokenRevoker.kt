package africa.fundaza.customer.core.security

import africa.fundaza.customer.core.network.ApiCaller
import africa.fundaza.customer.core.network.ApiResult
import africa.fundaza.customer.core.util.ApplicationScope
import africa.fundaza.customer.data.remote.FundazaApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Revokes a signed-out token on the server, whenever the server can be reached.
 *
 * Signing out never waits for this: the phone forgets the token at once, with
 * or without a connection. But until the server revokes it the token still
 * works, and the server keeps pushing that person's transfer updates to this
 * phone. So the token is written down first and crossed off only once the
 * server has revoked it (or says it is already dead), and every launch and
 * every return of a network tries again.
 */
@Singleton
class TokenRevoker @Inject constructor(
    private val api: FundazaApi,
    private val call: ApiCaller,
    private val store: RevocationStore,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val lock = Mutex()

    fun revoke(token: String) {
        scope.launch {
            store.add(token)
            flush()
        }
    }

    /** Try every token still waiting. Stops at the first that cannot reach the server. */
    fun retry() {
        scope.launch { flush() }
    }

    internal suspend fun flush() = lock.withLock {
        for (token in store.all()) {
            val result = call { api.revokeToken("Bearer $token") }
            val done = result is ApiResult.Success && result.value.code().let { it in 200..299 || it == 401 || it == 404 }
            if (!done) return@withLock
            store.remove(token)
        }
    }
}
