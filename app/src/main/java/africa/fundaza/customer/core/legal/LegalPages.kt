package africa.fundaza.customer.core.legal

import africa.fundaza.customer.BuildConfig
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/**
 * The Kenya legal notices published on the website the app talks to.
 * Same origin as the API, so a local or staging override stays consistent.
 */
object LegalPages {
    private val origin = BuildConfig.SITE_BASE_URL.trimEnd('/')

    val privacy: String get() = "$origin/privacy"
    val cookies: String get() = "$origin/cookies"
    val terms: String get() = "$origin/terms"
    val fraud: String get() = "$origin/fraud"
    val site: String get() = origin
}

fun Context.openUrl(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        // No browser; the tap is a no-op rather than a crash.
    }
}
