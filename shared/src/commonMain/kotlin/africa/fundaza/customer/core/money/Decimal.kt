package africa.fundaza.customer.core.money

import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode as IonRounding
import com.ionspin.kotlin.bignum.decimal.BigDecimal as IonDecimal

/** How a [Decimal] is rounded when it must lose digits. */
enum class Rounding(internal val ion: IonRounding) {
    /** 2.5 → 3, -2.5 → -3: what people expect of money. */
    HALF_UP(IonRounding.ROUND_HALF_AWAY_FROM_ZERO),
    HALF_EVEN(IonRounding.ROUND_HALF_TO_EVEN),
    /** Away from zero: 2.01 → 3. */
    UP(IonRounding.AWAY_FROM_ZERO),
    /** Towards zero: 2.99 → 2. */
    DOWN(IonRounding.TOWARDS_ZERO),
}

/**
 * An exact decimal number, the same on Android and iOS. The API sends amounts
 * as strings precisely so that "449790.0000" survives the trip; they are parsed
 * straight into this and never pass through a Double.
 *
 * Equality is by value: `Decimal("1.50") == Decimal("1.5")`.
 */
class Decimal private constructor(private val value: IonDecimal) : Comparable<Decimal> {

    operator fun plus(other: Decimal) = Decimal(value.add(other.value))
    operator fun minus(other: Decimal) = Decimal(value.subtract(other.value))
    operator fun times(other: Decimal) = Decimal(value.multiply(other.value))

    /** This divided by [other], kept to [scale] decimal places. */
    fun divide(other: Decimal, scale: Int, rounding: Rounding): Decimal =
        Decimal(value.divide(other.value, DecimalMode(DIVISION_PRECISION, rounding.ion)))
            .setScale(scale, rounding)

    /** This divided by [other], to [significantDigits] significant digits (16 is Java's DECIMAL64). */
    fun divideToSignificant(other: Decimal, significantDigits: Int = 16, rounding: Rounding = Rounding.HALF_EVEN): Decimal =
        Decimal(value.divide(other.value, DecimalMode(significantDigits.toLong(), rounding.ion)))

    /** Rounded to [scale] decimal places (the value only: [toPlainString] still drops trailing zeros). */
    fun setScale(scale: Int, rounding: Rounding = Rounding.HALF_UP): Decimal =
        Decimal(value.roundToDigitPositionAfterDecimalPoint(scale.toLong(), rounding.ion))

    /** Rounded to [digits] significant digits: 1234 → 1200 for two. */
    fun roundToSignificant(digits: Int, rounding: Rounding = Rounding.HALF_UP): Decimal =
        if (isZero) this else Decimal(value.roundSignificand(DecimalMode(digits.toLong(), rounding.ion)))

    fun signum(): Int = value.signum()

    val isZero: Boolean get() = value.isZero()

    /** Digits after the point once trailing zeros are dropped: 17.8200 → 2, 100 → 0. */
    val fractionDigits: Int get() = toPlainString().substringAfter('.', "").length

    /** Plain digits, no exponent, no trailing zeros: "25000.5", "100", "0.05". */
    fun toPlainString(): String {
        val text = value.toStringExpanded()
        if ('.' !in text) return text
        val trimmed = text.trimEnd('0').trimEnd('.')
        return if (trimmed == "-0" || trimmed.isEmpty()) "0" else trimmed
    }

    /** Exactly [digits] decimal places, rounded half up: "12.30", "449790". */
    fun toFixed(digits: Int): String {
        val plain = setScale(digits, Rounding.HALF_UP).toPlainString()
        if (digits <= 0) return plain
        val whole = plain.substringBefore('.')
        val fraction = plain.substringAfter('.', "").padEnd(digits, '0')
        return "$whole.$fraction"
    }

    override fun compareTo(other: Decimal): Int = value.compareTo(other.value)

    override fun equals(other: Any?): Boolean = other is Decimal && compareTo(other) == 0

    override fun hashCode(): Int = toPlainString().hashCode()

    override fun toString(): String = toPlainString()

    companion object {
        private const val DIVISION_PRECISION = 34L

        val ZERO = Decimal(IonDecimal.ZERO)
        val ONE = Decimal(IonDecimal.ONE)

        /** Parses "449790.0000"; throws [NumberFormatException] when it is not a plain decimal number. */
        operator fun invoke(text: String): Decimal =
            text.toDecimalOrNull() ?: throw NumberFormatException("Not a decimal number: \"$text\"")

        fun of(value: Long): Decimal = Decimal(IonDecimal.fromLong(value))

        private val PLAIN = Regex("^[-+]?(\\d+(\\.\\d*)?|\\.\\d+)$")

        internal fun parseOrNull(text: String): Decimal? {
            val cleaned = text.trim()
            if (!PLAIN.matches(cleaned)) return null
            return runCatching { Decimal(IonDecimal.parseString(cleaned)) }.getOrNull()
        }
    }
}

/** "449790.0000" → 449790; null when it is not a plain decimal number. */
fun String.toDecimalOrNull(): Decimal? = Decimal.parseOrNull(this)

fun String.toDecimal(): Decimal = Decimal(this)
