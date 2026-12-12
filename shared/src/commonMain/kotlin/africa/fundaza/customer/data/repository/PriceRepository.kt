package africa.fundaza.customer.data.repository

import africa.fundaza.customer.core.network.ApiCaller
import africa.fundaza.customer.core.network.ApiResult
import africa.fundaza.customer.data.remote.FundazaApi
import africa.fundaza.customer.data.remote.dto.PriceRequestDto
import africa.fundaza.customer.core.money.toDecimalOrNull
import africa.fundaza.customer.data.remote.toDomain
import africa.fundaza.customer.domain.model.AmountBasis
import africa.fundaza.customer.domain.model.PriceIndication
import africa.fundaza.customer.domain.model.PriceMethod
import africa.fundaza.customer.domain.model.PriceRoute
import africa.fundaza.customer.core.money.Decimal

/** Prices for somebody who has not signed in. Needs no token. */
interface PriceRepository {
    suspend fun routes(): ApiResult<List<PriceRoute>>
    suspend fun price(
        route: PriceRoute,
        basis: AmountBasis,
        amount: Decimal,
        deliveryMethodCode: String,
        paymentMethodCode: String?,
    ): ApiResult<PriceIndication>
}

class PriceRepositoryImpl(
    private val api: FundazaApi,
    private val call: ApiCaller,
) : PriceRepository {

    override suspend fun routes(): ApiResult<List<PriceRoute>> = call {
        api.priceRoutes().data.map { route ->
            PriceRoute(
                id = route.id,
                originIso2 = route.origin.iso2,
                originName = route.origin.name,
                destinationIso2 = route.destination.iso2,
                destinationName = route.destination.name,
                sendCurrency = route.sendCurrencyCode,
                receiveCurrency = route.receiveCurrencyCode,
                deliveryMethods = route.deliveryMethods.map { PriceMethod(it.code, it.name) },
                paymentMethods = route.paymentMethods.map { PriceMethod(it.code, it.name) },
            )
        }
    }

    override suspend fun price(
        route: PriceRoute,
        basis: AmountBasis,
        amount: Decimal,
        deliveryMethodCode: String,
        paymentMethodCode: String?,
    ): ApiResult<PriceIndication> = call {
        val price = api.price(
            PriceRequestDto(
                corridorId = route.id,
                amountBasis = basis.wire,
                amount = amount.toPlainString(),
                deliveryMethodCode = deliveryMethodCode,
                paymentMethodCode = paymentMethodCode,
            ),
        ).data
        PriceIndication(
            sendAmount = price.sendAmount.toDomain(),
            receiveAmount = price.receiveAmount.toDomain(),
            totalPayable = price.totalPayable.toDomain(),
            rate = price.customerRate.toDecimalOrNull(),
            charges = price.charges.map { it.toDomain() },
        )
    }
}
