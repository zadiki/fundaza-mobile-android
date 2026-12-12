package africa.fundaza.customer.core.legal

import africa.fundaza.customer.core.platform.AppConfig
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalUriHandler
import org.koin.compose.koinInject

/**
 * The Kenya legal notices published on the website the app talks to.
 * Same origin as the API, so a local or staging override stays consistent.
 */
class LegalPages(config: AppConfig) {
    private val origin = config.siteBaseUrl

    val privacy: String get() = "$origin/privacy"
    val cookies: String get() = "$origin/cookies"
    val terms: String get() = "$origin/terms"
    val fraud: String get() = "$origin/fraud"
    val site: String get() = origin
}

@Composable
fun rememberLegalPages(): LegalPages = koinInject()

/** Opens a web page in the phone's browser. With no browser, the tap is a no-op rather than a crash. */
@Composable
fun rememberUrlOpener(): (String) -> Unit {
    val handler = LocalUriHandler.current
    return remember(handler) { { url -> runCatching { handler.openUri(url) } } }
}
