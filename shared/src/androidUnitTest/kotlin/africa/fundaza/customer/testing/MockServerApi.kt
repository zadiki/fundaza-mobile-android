package africa.fundaza.customer.testing

import africa.fundaza.customer.core.network.fundazaJson
import africa.fundaza.customer.data.remote.FundazaApi
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.MockWebServer

/** The real API client, pointed at a local fake server, as the app configures it (without a session). */
fun mockServerApi(server: MockWebServer, json: Json = fundazaJson()): FundazaApi = FundazaApi(
    HttpClient(OkHttp) {
        expectSuccess = false
        defaultRequest { url(server.url("/").toString()) }
        install(ContentNegotiation) { json(json) }
    },
    json,
)
