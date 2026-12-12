package africa.fundaza.customer.core.location

/** Where the phone is right now, as an ISO 3166 alpha-2 code ("KE"), or null if unknown. */
interface CountryLocator {
    suspend fun currentCountry(): String?
}
