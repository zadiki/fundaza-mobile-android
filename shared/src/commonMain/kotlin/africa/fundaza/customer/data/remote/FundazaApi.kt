package africa.fundaza.customer.data.remote

import africa.fundaza.customer.core.network.HttpStatusException
import africa.fundaza.customer.data.remote.dto.BeneficiaryDto
import africa.fundaza.customer.data.remote.dto.BeneficiaryFieldDto
import africa.fundaza.customer.data.remote.dto.CorridorDto
import africa.fundaza.customer.data.remote.dto.CorridorMethodsDto
import africa.fundaza.customer.data.remote.dto.CountryOptionDto
import africa.fundaza.customer.data.remote.dto.CreateBeneficiaryDto
import africa.fundaza.customer.data.remote.dto.CreateTransactionDto
import africa.fundaza.customer.data.remote.dto.CurrentUserDto
import africa.fundaza.customer.data.remote.dto.CustomerDto
import africa.fundaza.customer.data.remote.dto.DeviceRequest
import africa.fundaza.customer.data.remote.dto.Envelope
import africa.fundaza.customer.data.remote.dto.GoodsRequirementDto
import africa.fundaza.customer.data.remote.dto.IndividualDetailsRequest
import africa.fundaza.customer.data.remote.dto.InvoiceGoodsDto
import africa.fundaza.customer.data.remote.dto.KycSessionDto
import africa.fundaza.customer.data.remote.dto.KycStateDto
import africa.fundaza.customer.data.remote.dto.MpesaRequest
import africa.fundaza.customer.data.remote.dto.MpesaSessionDto
import africa.fundaza.customer.data.remote.dto.PhoneCodeRequest
import africa.fundaza.customer.data.remote.dto.PriceDto
import africa.fundaza.customer.data.remote.dto.PriceRequestDto
import africa.fundaza.customer.data.remote.dto.PriceRouteDto
import africa.fundaza.customer.data.remote.dto.QuoteDto
import africa.fundaza.customer.data.remote.dto.QuoteRequestDto
import africa.fundaza.customer.data.remote.dto.SaveInstrumentDto
import africa.fundaza.customer.data.remote.dto.SignUpDto
import africa.fundaza.customer.data.remote.dto.SignUpRequest
import africa.fundaza.customer.data.remote.dto.SignedUpDto
import africa.fundaza.customer.data.remote.dto.TokenDto
import africa.fundaza.customer.data.remote.dto.TokenRequest
import africa.fundaza.customer.data.remote.dto.TransactionDto
import africa.fundaza.customer.data.remote.dto.TransferDocumentDto
import africa.fundaza.customer.data.remote.dto.WalletDto
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

/** A file going up in a multipart request. */
class UploadFile(val name: String, val bytes: ByteArray, val mimeType: String?)

/**
 * The Fundaza mobile API, v1. See fundaza-server docs/mobile-api.md and `/api/documentation`.
 *
 * Every call either returns the decoded body or throws: [HttpStatusException]
 * when the server refused, an IOException when it could not be reached.
 * The revoke calls return the bare status code instead and never throw on a
 * refusal: a token the server already forgot (401, 404) counts as revoked.
 */
class FundazaApi(private val client: HttpClient, private val json: Json) {

    suspend fun issueToken(body: TokenRequest): Envelope<TokenDto> = post("api/v1/auth/tokens", body)

    suspend fun revokeCurrentToken(): Int = status { client.delete("api/v1/auth/tokens/current") }

    /** Revokes the token named here, not the session's: used after sign-out, when there is none. */
    suspend fun revokeToken(bearer: String): Int =
        status { client.delete("api/v1/auth/tokens/current") { header(HttpHeaders.Authorization, bearer) } }

    suspend fun me(): Envelope<CurrentUserDto> = get("api/v1/me")

    suspend fun customer(): Envelope<CustomerDto> = get("api/v1/customers/me")

    suspend fun corridors(): Envelope<List<CorridorDto>> = get("api/v1/corridors")

    suspend fun corridorMethods(corridorId: Long): Envelope<CorridorMethodsDto> = get("api/v1/corridors/$corridorId/methods")

    suspend fun beneficiaryFields(countryIso2: String, deliveryMethodCode: String): Envelope<List<BeneficiaryFieldDto>> =
        get("api/v1/beneficiaries/fields") {
            parameter("country_iso2", countryIso2)
            parameter("delivery_method_code", deliveryMethodCode)
        }

    suspend fun beneficiaries(): Envelope<List<BeneficiaryDto>> = get("api/v1/beneficiaries")

    suspend fun beneficiary(id: Long): Envelope<BeneficiaryDto> = get("api/v1/beneficiaries/$id")

    suspend fun createBeneficiary(body: CreateBeneficiaryDto): Envelope<BeneficiaryDto> = post("api/v1/beneficiaries", body)

    suspend fun saveInstrument(id: Long, body: SaveInstrumentDto): Envelope<BeneficiaryDto> =
        post("api/v1/beneficiaries/$id/instruments", body)

    suspend fun deleteBeneficiary(id: Long): Unit = unit { client.delete("api/v1/beneficiaries/$id") }

    suspend fun quote(body: QuoteRequestDto): Envelope<QuoteDto> = post("api/v1/quotes", body)

    /** Whether this send must list the goods it pays for: a payment for goods to a company in China. */
    suspend fun goodsRequirement(reference: String, beneficiaryId: Long): Envelope<GoodsRequirementDto> =
        get("api/v1/quotes/$reference/goods") { parameter("beneficiary_id", beneficiaryId) }

    suspend fun transactions(): Envelope<List<TransactionDto>> = get("api/v1/transactions")

    suspend fun transaction(reference: String): Envelope<TransactionDto> = get("api/v1/transactions/$reference")

    suspend fun createTransaction(body: CreateTransactionDto): Envelope<TransactionDto> = post("api/v1/transactions", body)

    /** Asks Safaricom to show an M-Pesa prompt on the customer's phone for this transfer. */
    suspend fun startMpesa(reference: String, body: MpesaRequest): Envelope<MpesaSessionDto> =
        post("api/v1/transactions/$reference/mpesa", body)

    suspend fun uploadDocument(documentTypeCode: String, file: UploadFile): Envelope<TransferDocumentDto> =
        multipart("api/v1/documents", mapOf("document_type_code" to documentTypeCode), file)

    /** What an uploaded PDF invoice seems to bill, read on the server, to pre-fill the goods. */
    suspend fun invoiceGoods(id: Long): Envelope<InvoiceGoodsDto> = get("api/v1/documents/$id/goods")

    suspend fun wallet(): Envelope<WalletDto> = get("api/v1/wallet")

    suspend fun registerDevice(body: DeviceRequest): Unit = unit {
        client.post("api/v1/devices") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }
    }

    // --- sign-up: a login with no customer yet -------------------------------

    suspend fun countries(): Envelope<List<CountryOptionDto>> = get("api/v1/countries")

    /** Public: the routes the price screen before sign-in offers. */
    suspend fun priceRoutes(): Envelope<List<PriceRouteDto>> = get("api/v1/prices/routes")

    /** Public: a price indication, nothing held. */
    suspend fun price(body: PriceRequestDto): Envelope<PriceDto> = post("api/v1/prices", body)

    suspend fun signUp(body: SignUpRequest): Envelope<SignedUpDto> = post("api/v1/sign-ups", body)

    suspend fun currentSignUp(): Envelope<SignUpDto> = get("api/v1/sign-ups/current")

    suspend fun resendSignUpEmail(): Unit = unit { client.post("api/v1/sign-ups/current/email") }

    suspend fun sendSignUpPhoneCode(): Unit = unit { client.post("api/v1/sign-ups/current/phone/code") }

    suspend fun confirmSignUpPhone(body: PhoneCodeRequest): Envelope<SignUpDto> = post("api/v1/sign-ups/current/phone", body)

    suspend fun finishSignUpAsIndividual(body: IndividualDetailsRequest): Envelope<CustomerDto> =
        post("api/v1/sign-ups/current/individual", body)

    // --- verification ----------------------------------------------------------

    suspend fun kyc(): Envelope<KycStateDto> = get("api/v1/customers/me/kyc")

    suspend fun kycSession(): Envelope<KycSessionDto> = post("api/v1/customers/me/kyc/session")

    suspend fun uploadIdentity(
        documentType: String,
        documentNumber: String,
        issuingCountryIso2: String,
        expiresAt: String,
        file: UploadFile,
    ): Envelope<KycStateDto> = multipart(
        "api/v1/customers/me/kyc/documents",
        mapOf(
            "document_type" to documentType,
            "document_number" to documentNumber,
            "issuing_country_iso2" to issuingCountryIso2,
            "expires_at" to expiresAt,
        ),
        file,
    )

    suspend fun submitKyc(): Envelope<KycStateDto> = post("api/v1/customers/me/kyc/submit")

    suspend fun restartKyc(): Envelope<KycStateDto> = post("api/v1/customers/me/kyc/restart")

    // --- plumbing --------------------------------------------------------------

    private suspend inline fun <reified T> get(path: String, block: HttpRequestBuilder.() -> Unit = {}): T =
        client.get(path, block).decoded()

    private suspend inline fun <reified T> post(path: String): T = client.post(path).decoded()

    private suspend inline fun <reified T, reified B : Any> post(path: String, body: B): T =
        client.post(path) {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.decoded()

    private suspend inline fun <reified T> multipart(path: String, fields: Map<String, String>, file: UploadFile): T =
        client.submitFormWithBinaryData(
            url = path,
            formData = formData {
                fields.forEach { (name, value) -> append(name, value) }
                append(
                    "file",
                    file.bytes,
                    Headers.build {
                        file.mimeType?.let { append(HttpHeaders.ContentType, it) }
                        append(HttpHeaders.ContentDisposition, "filename=\"${file.name.replace("\"", "")}\"")
                    },
                )
            },
        ).decoded()

    private suspend inline fun status(send: () -> HttpResponse): Int = send().status.value

    private suspend inline fun unit(send: () -> HttpResponse) {
        send().decodedOrThrow()
    }

    /** Decoded whatever Content-Type the answer claims, as the server's JSON always is. */
    private suspend inline fun <reified T> HttpResponse.decoded(): T {
        decodedOrThrow()
        return json.decodeFromString(serializer<T>(), bodyAsText())
    }

    private suspend fun HttpResponse.decodedOrThrow() {
        if (!status.isSuccess()) throw HttpStatusException(status.value, runCatching { bodyAsText() }.getOrNull())
    }
}
