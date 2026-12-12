package africa.fundaza.customer.core.platform

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What each app tells the shared code about itself. Android reads it from
 * BuildConfig; iOS from the app's Info.plist.
 */
data class AppConfig(
    /** Where the API lives, ending in "/": "https://app.fundaza.africa/". */
    val apiBaseUrl: String,
    /** "0.1.0", shown on the profile screen. */
    val versionName: String,
    /** Debug builds log API traffic (never the token). */
    val debug: Boolean,
) {
    /** The public website shares the API's origin. */
    val siteBaseUrl: String get() = apiBaseUrl.trimEnd('/')
}

/** This phone, as the server should know it. */
interface DeviceInfo {
    /** "Samsung SM-A515F", "iPhone": named so the customer can tell which device to revoke. */
    val name: String

    /** "ANDROID" or "IOS", as the server's device endpoint takes it. */
    val platform: String
}

/** A file the customer picked, read through the platform (a content:// URI on Android, a file URL on iOS). */
data class FileInfo(val name: String?, val size: Long, val mimeType: String?)

interface LocalFiles {
    /** What the file is, or null when it can no longer be opened. [FileInfo.size] is -1 when unknown. */
    suspend fun describe(uri: String): FileInfo?

    suspend fun read(uri: String): ByteArray?
}

/**
 * The identity provider's (Sumsub's) own capture screens: document photo and
 * selfie. Each app wraps the provider's native SDK; the server still decides
 * the screening, and an approval waits for both.
 */
interface IdentityVerifier {
    fun launch(
        token: String,
        /** Called on the SDK's own thread when the token runs out; returns a fresh one, or null. */
        freshToken: () -> String?,
        onSubmitted: () -> Unit,
        onClosed: () -> Unit,
        onFailed: (String) -> Unit,
    )
}

/** Set by the app at the root of the UI; null where the provider SDK is not available. */
val LocalIdentityVerifier = staticCompositionLocalOf<IdentityVerifier?> { null }
