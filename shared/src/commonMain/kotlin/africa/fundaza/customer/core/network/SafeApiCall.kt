package africa.fundaza.customer.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class ErrorBody(
    val message: String? = null,
    val errors: Map<String, List<String>>? = null,
)

/** The server answered, but not with success. [body] is the raw response text. */
class HttpStatusException(val code: Int, val body: String?) : Exception("HTTP $code")

/**
 * Runs one API call and turns every way it can fail into an [ApiError].
 * Cancellation is rethrown so structured concurrency keeps working.
 */
class ApiCaller(private val json: Json) {

    suspend operator fun <T> invoke(block: suspend () -> T): ApiResult<T> = try {
        ApiResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpStatusException) {
        ApiResult.Failure(errorFor(e.code, e.body))
    } catch (e: IOException) {
        // No answer at all: offline, DNS, TLS, or a timeout (all IOExceptions on both platforms).
        ApiResult.Failure(ApiError.Network())
    } catch (e: Exception) {
        ApiResult.Failure(ApiError.Unexpected())
    }

    fun errorFor(code: Int, rawBody: String?): ApiError {
        val body = rawBody
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { json.decodeFromString(ErrorBody.serializer(), it) }.getOrNull() }
        val message = body?.message?.takeIf { it.isNotBlank() }
        return when (code) {
            401 -> ApiError.Unauthenticated()
            403 -> ApiError.Forbidden(message ?: "You don't have permission to do this.")
            404 -> ApiError.NotFound(message ?: ApiError.NotFound().message)
            422 -> ApiError.Validation(
                message = message ?: "Please check the details and try again.",
                fieldErrors = body?.errors.orEmpty(),
            )
            429 -> ApiError.RateLimited()
            in 500..599 -> ApiError.Server(code)
            else -> ApiError.Server(code, message ?: ApiError.Server(code).message)
        }
    }
}
