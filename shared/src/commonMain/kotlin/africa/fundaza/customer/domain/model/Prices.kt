package africa.fundaza.customer.domain.model

import africa.fundaza.customer.core.money.Decimal
import africa.fundaza.customer.core.money.Money

/** A way to receive or to pay, as the price screen offers it. */
data class PriceMethod(val code: String, val name: String)

/** An open route somebody who has not signed in can see a price on. */
data class PriceRoute(
    val id: Long,
    val originIso2: String,
    val originName: String,
    val destinationIso2: String,
    val destinationName: String,
    val sendCurrency: String,
    val receiveCurrency: String,
    val deliveryMethods: List<PriceMethod>,
    val paymentMethods: List<PriceMethod>,
)

/** Whether the amount typed is what they send or what should arrive. */
enum class AmountBasis(val wire: String) { SEND("send"), RECEIVE("receive") }

/**
 * What a send would cost, as the website's front door shows it. An indication:
 * nothing is held on the server, so it cannot be sent.
 */
data class PriceIndication(
    val sendAmount: Money,
    val receiveAmount: Money,
    val totalPayable: Money,
    val rate: Decimal?,
    val charges: List<Charge>,
)
