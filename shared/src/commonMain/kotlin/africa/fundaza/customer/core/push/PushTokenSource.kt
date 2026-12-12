package africa.fundaza.customer.core.push

/** Where this install's push token comes from. */
interface PushTokenSource {
    /** The current token, or null when push isn't available on this build or device. */
    suspend fun token(): String?
}
