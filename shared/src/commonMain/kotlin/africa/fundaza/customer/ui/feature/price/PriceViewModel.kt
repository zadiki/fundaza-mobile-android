package africa.fundaza.customer.ui.feature.price

import africa.fundaza.customer.core.location.CountryLocator
import africa.fundaza.customer.core.money.parseAmountInput
import africa.fundaza.customer.core.money.sanitiseAmountInput
import africa.fundaza.customer.core.network.ApiError
import africa.fundaza.customer.core.network.ApiResult
import africa.fundaza.customer.data.repository.PriceRepository
import africa.fundaza.customer.domain.model.AmountBasis
import africa.fundaza.customer.domain.model.PriceIndication
import africa.fundaza.customer.domain.model.PriceRoute
import africa.fundaza.customer.ui.components.LoadState
import africa.fundaza.customer.ui.components.toFailed
import androidx.compose.ui.text.intl.Locale
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PriceUiState(
    val routes: LoadState<List<PriceRoute>> = LoadState.Loading,
    val route: PriceRoute? = null,
    val basis: AmountBasis = AmountBasis.SEND,
    val amount: String = "",
    val deliveryCode: String? = null,
    val paymentCode: String? = null,
    val price: PriceIndication? = null,
    val pricing: Boolean = false,
    /** A refusal written by the server for the visitor, shown as-is. */
    val error: String? = null,
    /** The last price could not be asked for: no connection. */
    val offline: Boolean = false,
)

/**
 * The price screen before sign-in: the website's front door, in the app.
 * Opens on a route from the country the phone is in, when one is open, with
 * a sample send so there is a price on screen at once, and prices
 * again as the visitor types. Nothing is held: signing in gives a real quote.
 */
class PriceViewModel(
    private val prices: PriceRepository,
    private val countryLocator: CountryLocator,
    /** The country of the phone's language setting: a guess, for when its location is unknown. */
    private val localeCountry: () -> String? = { Locale.current.region },
) : ViewModel() {

    private val _state = MutableStateFlow(PriceUiState())
    val state: StateFlow<PriceUiState> = _state.asStateFlow()

    /** Whether the visitor has typed an amount; until then a route change brings its own sample. */
    private var typed = false
    private var pricing: Job? = null

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(routes = LoadState.Loading) }
        viewModelScope.launch {
            val located = async { countryLocator.currentCountry() }
            when (val result = prices.routes()) {
                is ApiResult.Success -> {
                    val routes = result.value
                    val opening = state.value.route?.let { chosen -> routes.firstOrNull { it.id == chosen.id } }
                        ?: routes.from(located.await())
                        ?: routes.from(localeCountry())
                        ?: routes.firstOrNull()
                    _state.update { it.copy(routes = LoadState.Loaded(routes)) }
                    opening?.let(::chooseRoute)
                }
                is ApiResult.Failure -> {
                    located.cancel()
                    _state.update { it.copy(routes = result.error.toFailed()) }
                }
            }
        }
    }

    private fun List<PriceRoute>.from(country: String?): PriceRoute? =
        country?.let { iso2 -> firstOrNull { it.originIso2.equals(iso2, ignoreCase = true) } }

    fun chooseRoute(route: PriceRoute) {
        _state.update { current ->
            current.copy(
                route = route,
                amount = if (typed && current.route?.sendCurrency == route.sendCurrency) current.amount else sampleAmount(route, current.basis),
                deliveryCode = current.deliveryCode?.takeIf { code -> route.deliveryMethods.any { it.code == code } }
                    ?: route.deliveryMethods.firstOrNull()?.code,
                paymentCode = current.paymentCode?.takeIf { code -> route.paymentMethods.any { it.code == code } }
                    ?: route.paymentMethods.firstOrNull()?.code,
                price = null,
                error = null,
            )
        }
        reprice(immediately = true)
    }

    fun chooseBasis(basis: AmountBasis) {
        val current = state.value
        if (basis == current.basis) return
        // Keep the same send: the figure on the other side becomes the one to edit.
        val carried = current.price?.let { if (basis == AmountBasis.SEND) it.sendAmount else it.receiveAmount }
        _state.update {
            it.copy(basis = basis, amount = carried?.amount?.toPlainString() ?: it.amount)
        }
        reprice(immediately = true)
    }

    fun onAmountChange(raw: String) {
        typed = true
        _state.update { it.copy(amount = sanitiseAmountInput(raw)) }
        reprice()
    }

    fun chooseDelivery(code: String) {
        _state.update { it.copy(deliveryCode = code) }
        reprice(immediately = true)
    }

    fun choosePayment(code: String) {
        _state.update { it.copy(paymentCode = code) }
        reprice(immediately = true)
    }

    fun retry() = if (state.value.routes is LoadState.Loaded) reprice(immediately = true) else load()

    private fun reprice(immediately: Boolean = false) {
        pricing?.cancel()
        val current = state.value
        val route = current.route ?: return
        val delivery = current.deliveryCode ?: return
        val amount = parseAmountInput(current.amount)
        if (amount == null) {
            _state.update { it.copy(price = null, pricing = false, error = null, offline = false) }
            return
        }
        pricing = viewModelScope.launch {
            // Typing prices once the visitor pauses, not on every key.
            if (!immediately) delay(TYPING_PAUSE_MS)
            _state.update { it.copy(pricing = true) }
            val result = prices.price(route, current.basis, amount, delivery, current.paymentCode)
            _state.update {
                when (result) {
                    is ApiResult.Success -> it.copy(price = result.value, pricing = false, error = null, offline = false)
                    is ApiResult.Failure -> it.copy(
                        price = null,
                        pricing = false,
                        offline = result.error is ApiError.Network,
                        error = (result.error as? ApiError.Validation)?.let { refusal ->
                            refusal.fieldErrors.values.flatten().firstOrNull() ?: refusal.message
                        } ?: result.error.message,
                    )
                }
            }
        }
    }

    private fun sampleAmount(route: PriceRoute, basis: AmountBasis): String {
        val currency = if (basis == AmountBasis.SEND) route.sendCurrency else route.receiveCurrency
        return SAMPLE_AMOUNTS[currency] ?: "100"
    }

    private companion object {
        const val TYPING_PAUSE_MS = 400L

        /** A send of roughly 100 USD in each currency, so the opening price looks like an everyday send. */
        val SAMPLE_AMOUNTS = mapOf(
            "USD" to "100",
            "EUR" to "100",
            "GBP" to "100",
            "KES" to "13000",
            "UGX" to "370000",
            "TZS" to "260000",
            "CNY" to "700",
            "SOS" to "57000",
            "AED" to "370",
        )
    }
}
