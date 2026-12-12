package africa.fundaza.customer.core.network

import africa.fundaza.customer.core.security.SessionManager
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.SIMPLE
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import io.ktor.util.AttributeKey
import kotlinx.serialization.json.Json

/** The JSON the API speaks: tolerant of fields this version of the app doesn't know yet. */
fun fundazaJson(): Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

/** The token a request was sent with, so a 401 ends only the session that used it. */
private val SentToken = AttributeKey<String>("FundazaSentToken")

/**
 * Attaches the bearer token, and ends the session when the server stops
 * accepting it — wherever in the app that happens to be noticed first.
 */
internal fun bearerAuth(session: SessionManager) = createClientPlugin("FundazaBearerAuth") {
    onRequest { request, _ ->
        request.headers[HttpHeaders.Accept] = "application/json"
        // A request that names its own token (revoking one already signed out
        // of) keeps it: replacing it would revoke whoever is signed in now.
        if (request.headers[HttpHeaders.Authorization] == null) {
            session.currentToken()?.let { token ->
                request.headers[HttpHeaders.Authorization] = "Bearer $token"
                request.attributes.put(SentToken, token)
            }
        }
    }
    onResponse { response ->
        if (response.status.value == 401) {
            response.call.request.attributes.getOrNull(SentToken)?.let(session::onTokenRejected)
        }
    }
}

/**
 * The one HTTP client the app uses. [engine] is the platform's (OkHttp on
 * Android, NSURLSession on iOS); tests pass a mock.
 */
fun fundazaHttpClient(
    engine: HttpClientEngine,
    baseUrl: String,
    json: Json,
    session: SessionManager,
    debug: Boolean,
    extra: HttpClientConfig<*>.() -> Unit = {},
): HttpClient = HttpClient(engine) {
    // Failures come back as responses; FundazaApi turns them into HttpStatusException.
    expectSuccess = false
    defaultRequest { url(baseUrl) }
    install(ContentNegotiation) { json(json) }
    install(HttpTimeout) {
        connectTimeoutMillis = 15_000
        socketTimeoutMillis = 60_000
    }
    install(bearerAuth(session))
    if (debug) {
        install(Logging) {
            logger = Logger.SIMPLE
            level = LogLevel.BODY
            sanitizeHeader { it == HttpHeaders.Authorization }
        }
    }
    extra()
}
