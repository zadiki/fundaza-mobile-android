package africa.fundaza.customer.core

import africa.fundaza.customer.core.money.Decimal
import africa.fundaza.customer.core.money.Rounding
import africa.fundaza.customer.core.money.formatRate
import africa.fundaza.customer.core.money.toDecimalOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The exact arithmetic money relies on, the same on Android and iOS. */
class DecimalTest {

    @Test
    fun parsesOnlyPlainDecimals() {
        assertEquals(Decimal("449790"), "449790.0000".toDecimalOrNull())
        assertNull("1e5".toDecimalOrNull())
        assertNull("12.3.4".toDecimalOrNull())
        assertNull("".toDecimalOrNull())
    }

    @Test
    fun plainStringDropsTrailingZeros() {
        assertEquals("25000.5", Decimal("25000.5000").toPlainString())
        assertEquals("100", Decimal("100").toPlainString())
        assertEquals("0", Decimal("0.000").toPlainString())
        assertEquals("0.05", Decimal("0.0500").toPlainString())
    }

    @Test
    fun fixedRoundsHalfUpAndPads() {
        assertEquals("12.30", Decimal("12.3").toFixed(2))
        assertEquals("2.35", Decimal("2.345").toFixed(2))
        assertEquals("1235", Decimal("1234.5").toFixed(0))
        assertEquals("-2.35", Decimal("-2.345").toFixed(2))
    }

    @Test
    fun divisionAndSignificantRounding() {
        assertEquals(Decimal("5.6117"), Decimal("100").divide(Decimal("17.82"), 4, Rounding.HALF_UP))
        assertEquals(Decimal("1403"), Decimal("25000").divide(Decimal("17.82"), 0, Rounding.UP))
        assertEquals(Decimal("720"), Decimal("723.4").roundToSignificant(2))
        assertEquals(Decimal("13000"), Decimal("12903").roundToSignificant(2))
        assertEquals(Decimal("0.056"), Decimal("0.05612").roundToSignificant(2))
    }

    @Test
    fun ratesShowAtLeastTwoAndAtMostFourPlaces() {
        assertEquals("1 CNY = 17.82 KES", formatRate(Decimal("17.8200000000"), "CNY", "KES"))
        assertEquals("1 USD = 129.00 KES", formatRate(Decimal("129"), "USD", "KES"))
        assertEquals("1 KES = 0.0077 USD", formatRate(Decimal("0.00774"), "KES", "USD"))
    }
}
