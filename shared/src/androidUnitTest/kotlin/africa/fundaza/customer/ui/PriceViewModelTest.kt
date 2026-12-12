package africa.fundaza.customer.ui

import africa.fundaza.customer.core.money.Decimal
import africa.fundaza.customer.core.money.Money
import africa.fundaza.customer.core.network.ApiError
import africa.fundaza.customer.core.network.ApiResult
import africa.fundaza.customer.data.repository.PriceRepository
import africa.fundaza.customer.domain.model.AmountBasis
import africa.fundaza.customer.domain.model.PriceIndication
import africa.fundaza.customer.domain.model.PriceMethod
import africa.fundaza.customer.domain.model.PriceRoute
import africa.fundaza.customer.testing.FakeCountryLocator
import africa.fundaza.customer.testing.MainDispatcherRule
import africa.fundaza.customer.ui.feature.price.PriceViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PriceViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val kenyaToSomalia = PriceRoute(
        id = 3, originIso2 = "KE", originName = "Kenya", destinationIso2 = "SO", destinationName = "Somalia",
        sendCurrency = "KES", receiveCurrency = "USD",
        deliveryMethods = listOf(PriceMethod("MOBILE_MONEY", "Mobile money")),
        paymentMethods = listOf(PriceMethod("MOBILE_MONEY", "M-Pesa")),
    )

    private class FakePrices(var answer: ApiResult<PriceIndication>) : PriceRepository {
        val asked = mutableListOf<Pair<AmountBasis, Decimal>>()
        override suspend fun routes(): ApiResult<List<PriceRoute>> = ApiResult.Success(routes)
        override suspend fun price(route: PriceRoute, basis: AmountBasis, amount: Decimal, deliveryMethodCode: String, paymentMethodCode: String?): ApiResult<PriceIndication> {
            asked += basis to amount
            return answer
        }
        var routes: List<PriceRoute> = emptyList()
    }

    private val indication = PriceIndication(
        sendAmount = Money.parse("13000", "KES"),
        receiveAmount = Money.parse("99", "USD"),
        totalPayable = Money.parse("13200", "KES"),
        rate = Decimal("0.0077"),
        charges = emptyList(),
    )

    @Test
    fun `opens on the first route with a sample amount already priced`() = runTest(main.dispatcher) {
        val prices = FakePrices(ApiResult.Success(indication)).apply { routes = listOf(kenyaToSomalia) }

        val viewModel = PriceViewModel(prices, FakeCountryLocator(), localeCountry = { null })
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(kenyaToSomalia, state.route)
        assertEquals("13000", state.amount)
        assertEquals("MOBILE_MONEY", state.deliveryCode)
        assertEquals(indication, state.price)
    }

    @Test
    fun `opens from where the phone is, then its locale, then the first route`() = runTest(main.dispatcher) {
        val fromFrance = kenyaToSomalia.copy(id = 6, originIso2 = "FR", originName = "France")
        val fromSomalia = kenyaToSomalia.copy(id = 5, originIso2 = "SO", originName = "Somalia")
        val prices = FakePrices(ApiResult.Success(indication)).apply { routes = listOf(fromFrance, kenyaToSomalia, fromSomalia) }
        suspend fun opened(located: String?, locale: String?): String? {
            val viewModel = PriceViewModel(prices, FakeCountryLocator(located), localeCountry = { locale })
            advanceUntilIdle()
            return viewModel.state.value.route?.originIso2
        }

        assertEquals("KE", opened(located = "KE", locale = "SO"))
        assertEquals("SO", opened(located = null, locale = "SO"))
        assertEquals("SO", opened(located = "GB", locale = "SO"))
        assertEquals("FR", opened(located = null, locale = "GB"))
    }

    @Test
    fun `loading again keeps the route the visitor chose`() = runTest(main.dispatcher) {
        val fromSomalia = kenyaToSomalia.copy(id = 5, originIso2 = "SO", originName = "Somalia")
        val prices = FakePrices(ApiResult.Success(indication)).apply { routes = listOf(kenyaToSomalia, fromSomalia) }
        val viewModel = PriceViewModel(prices, FakeCountryLocator("KE"), localeCountry = { null })
        advanceUntilIdle()

        viewModel.chooseRoute(fromSomalia)
        viewModel.load()
        advanceUntilIdle()

        assertEquals(fromSomalia, viewModel.state.value.route)
    }

    @Test
    fun `typing prices once the visitor pauses, not on every key`() = runTest(main.dispatcher) {
        val prices = FakePrices(ApiResult.Success(indication)).apply { routes = listOf(kenyaToSomalia) }
        val viewModel = PriceViewModel(prices, FakeCountryLocator(), localeCountry = { null })
        advanceUntilIdle()
        prices.asked.clear()

        viewModel.onAmountChange("2")
        viewModel.onAmountChange("20")
        viewModel.onAmountChange("200")
        advanceUntilIdle()

        assertEquals(listOf(AmountBasis.SEND to Decimal("200")), prices.asked)
    }

    @Test
    fun `a refusal is shown in the server's words, and no connection says so`() = runTest(main.dispatcher) {
        val prices = FakePrices(ApiResult.Failure(ApiError.Validation("This route is not open. Choose another.")))
            .apply { routes = listOf(kenyaToSomalia) }
        val viewModel = PriceViewModel(prices, FakeCountryLocator(), localeCountry = { null })
        advanceUntilIdle()

        assertEquals("This route is not open. Choose another.", viewModel.state.value.error)
        assertNull(viewModel.state.value.price)

        prices.answer = ApiResult.Failure(ApiError.Network())
        viewModel.retry()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.offline)
    }
}
