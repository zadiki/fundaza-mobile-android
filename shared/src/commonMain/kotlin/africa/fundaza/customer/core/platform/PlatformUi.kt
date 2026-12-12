package africa.fundaza.customer.core.platform

import androidx.compose.runtime.Composable

/**
 * Whether the phone has a working internet connection, kept up to date.
 * Wi-Fi with no internet behind it counts as offline where the platform can tell.
 */
@Composable
expect fun rememberIsOnline(): Boolean

/**
 * A launcher for the system's document picker. Calling it with the accepted
 * MIME types opens the picker; [onPicked] gets the chosen file's URI and display name.
 */
@Composable
expect fun rememberDocumentPicker(onPicked: (uri: String, name: String?) -> Unit): (mimeTypes: List<String>) -> Unit

/** Asks, once, whether the app may show notifications (where the platform asks at all). */
@Composable
expect fun AskForNotifications()

/**
 * Asks, once per visit, to read the phone's rough location, to tell which
 * country the customer sends from. [onGranted] runs when permission is given.
 */
@Composable
expect fun AskForLocationOnce(onGranted: () -> Unit)

/** "Kenya" for "KE", in English; null when the platform doesn't know the code. */
expect fun countryDisplayName(iso2: String): String?

/** Text for the clipboard; [label] is what Android shows (iOS has no label). */
expect fun plainTextClipEntry(label: String, text: String): androidx.compose.ui.platform.ClipEntry
