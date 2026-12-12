package africa.fundaza.customer.ui

import africa.fundaza.customer.core.network.ApiError
import africa.fundaza.customer.core.network.ApiResult
import africa.fundaza.customer.ui.components.LoadState
import africa.fundaza.customer.ui.components.toFailed
import africa.fundaza.customer.ui.components.toLoadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A screen shows the connection message only when no answer came back at all. */
class LoadStateTest {

    @Test
    fun `a call that never got an answer is marked as a network failure`() {
        val failed = ApiError.Network().toFailed()

        assertTrue(failed.network)
        assertEquals(ApiError.Network().message, failed.message)
    }

    @Test
    fun `an answer from the server is not a network failure`() {
        listOf(
            ApiError.Server(500),
            ApiError.Validation("Please check the details and try again."),
            ApiError.NotFound(),
        ).forEach { assertFalse(it.toFailed().network) }
    }

    @Test
    fun `a failed result keeps the flag when it becomes a load state`() {
        val result: ApiResult<String> = ApiResult.Failure(ApiError.Network())
        val state = result.toLoadState()

        assertTrue((state as LoadState.Failed).network)
    }
}
