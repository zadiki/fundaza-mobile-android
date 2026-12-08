package africa.fundaza.customer.ui.components

import africa.fundaza.customer.core.network.ApiError
import africa.fundaza.customer.core.network.ApiResult

/** What a screen that reads one thing from the server is showing. */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Loaded<T>(val value: T, val refreshing: Boolean = false) : LoadState<T>
    /** [network] is set when no answer came back at all, so the screen can show the connection message. */
    data class Failed(val message: String, val network: Boolean = false) : LoadState<Nothing>

    val valueOrNull: T? get() = (this as? Loaded<T>)?.value
}

fun <T> ApiResult<T>.toLoadState(): LoadState<T> = when (this) {
    is ApiResult.Success -> LoadState.Loaded(value)
    is ApiResult.Failure -> error.toFailed()
}

fun ApiError.toFailed(): LoadState.Failed = LoadState.Failed(message, network = this is ApiError.Network)
