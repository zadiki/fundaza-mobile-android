package africa.fundaza.customer.core.money

/**
 * An amount and its currency. The API sends amounts as strings precisely so
 * that "449790.0000" survives the trip; we parse straight into [Decimal]
 * and never pass through a Double.
 */
data class Money(val amount: Decimal, val currency: String) {

    /** "KES 449,790.00" — grouped, at the currency's own minor-unit precision. */
    fun format(): String = "$currency ${formatAmount()}"

    fun formatAmount(): String = groupThousands(amount.toFixed(fractionDigits(currency)))

    val isZero: Boolean get() = amount.isZero

    companion object {
        fun parse(amount: String, currency: String): Money = Money(Decimal(amount.trim()), currency)

        /** ISO 4217 minor units; two for everything not listed. */
        fun fractionDigits(currency: String): Int = when (currency.uppercase()) {
            in ZERO_DECIMAL -> 0
            in THREE_DECIMAL -> 3
            in FOUR_DECIMAL -> 4
            else -> 2
        }

        private val ZERO_DECIMAL = setOf(
            "BIF", "CLP", "DJF", "GNF", "ISK", "JPY", "KMF", "KRW", "PYG", "RWF", "UGX", "UYI",
            "VND", "VUV", "XAF", "XOF", "XPF",
        )
        private val THREE_DECIMAL = setOf("BHD", "IQD", "JOD", "KWD", "LYD", "OMR", "TND")
        private val FOUR_DECIMAL = setOf("CLF", "UYW")
    }
}

/** "449790.00" → "449,790.00". */
internal fun groupThousands(plain: String): String {
    val negative = plain.startsWith('-')
    val digits = plain.removePrefix("-")
    val whole = digits.substringBefore('.')
    val fraction = digits.substringAfter('.', "")
    val grouped = whole.reversed().chunked(3).joinToString(",").reversed()
    return buildString {
        if (negative) append('-')
        append(grouped)
        if (fraction.isNotEmpty()) append('.').append(fraction)
    }
}

/** "1 CNY = 17.82 KES" — enough digits to be honest, not so many it's noise. */
fun formatRate(rate: Decimal, from: String, to: String): String {
    val shown = rate.setScale(4, Rounding.HALF_UP)
    val text = if (shown.fractionDigits < 2) shown.toFixed(2) else shown.toPlainString()
    return "1 $from = $text $to"
}

/**
 * What the customer typed in an amount field, cleaned for the API: digits and
 * one decimal point, at most four decimal places (the API's own limit).
 * Returns null when the input is not a positive amount yet.
 */
fun parseAmountInput(raw: String): Decimal? {
    val cleaned = raw.replace(",", "").replace(" ", "").trim()
    if (cleaned.isEmpty()) return null
    if (!Regex("^\\d+(\\.\\d{0,4})?$").matches(cleaned)) return null
    val value = cleaned.toDecimalOrNull() ?: return null
    return value.takeIf { it.signum() > 0 }
}

/** Keep what can still become a valid amount while the customer is typing. */
fun sanitiseAmountInput(raw: String): String {
    val cleaned = raw.filter { it.isDigit() || it == '.' }
    val firstDot = cleaned.indexOf('.')
    if (firstDot < 0) return cleaned.take(12)
    val whole = cleaned.substring(0, firstDot).take(12)
    val fraction = cleaned.substring(firstDot + 1).replace(".", "").take(4)
    return "$whole.$fraction"
}
