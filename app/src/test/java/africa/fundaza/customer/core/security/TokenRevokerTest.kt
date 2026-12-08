package africa.fundaza.customer.core.security

import africa.fundaza.customer.core.network.ApiCaller
import africa.fundaza.customer.data.remote.FundazaApi
import africa.fundaza.customer.di.NetworkModule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** A token signed out of offline is revoked once the server answers, and only then forgotten. */
@OptIn(ExperimentalCoroutinesApi::class)
class TokenRevokerTest {

    private class MemoryRevocationStore : RevocationStore {
        val tokens = mutableListOf<String>()
        override suspend fun add(token: String) { tokens += token }
        override suspend fun all() = tokens.toList()
        override suspend fun remove(token: String) { tokens -= token }
    }

    private val server = MockWebServer()
    private val store = MemoryRevocationStore()
    private lateinit var api: FundazaApi

    @Before
    fun setUp() {
        server.start()
        val json = NetworkModule.json()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(FundazaApi::class.java)
    }

    @After
    fun tearDown() = server.shutdown()

    private fun revoker(scope: kotlinx.coroutines.CoroutineScope) =
        TokenRevoker(api, ApiCaller(NetworkModule.json()), store, scope)

    @Test
    fun `a token the server cannot be reached for stays waiting`() = runTest {
        store.add("17|old")
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

        revoker(this).flush()

        assertEquals(listOf("17|old"), store.tokens)
    }

    @Test
    fun `once the server answers, the named token is revoked and forgotten`() = runTest {
        store.add("17|old")
        server.enqueue(MockResponse().setResponseCode(204))

        revoker(this).flush()

        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/v1/auth/tokens/current", request.path)
        assertEquals("Bearer 17|old", request.getHeader("Authorization"))
        assertEquals(emptyList<String>(), store.tokens)
    }

    @Test
    fun `a token the server already refuses is forgotten, a server error is kept`() = runTest {
        store.add("17|dead")
        store.add("18|later")
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setResponseCode(503))

        revoker(this).flush()

        assertEquals(listOf("18|later"), store.tokens)
    }
}
