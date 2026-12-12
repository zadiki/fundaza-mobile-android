package africa.fundaza.customer

import africa.fundaza.customer.core.location.CountryLocator
import africa.fundaza.customer.core.platform.AppConfig
import africa.fundaza.customer.core.platform.DeviceInfo
import africa.fundaza.customer.core.platform.IdentityVerifier
import africa.fundaza.customer.core.platform.IosDeviceInfo
import africa.fundaza.customer.core.platform.IosLocalFiles
import africa.fundaza.customer.core.platform.IosPushTokenProvider
import africa.fundaza.customer.core.platform.KeychainRevocationStore
import africa.fundaza.customer.core.platform.KeychainTokenStore
import africa.fundaza.customer.core.platform.LocalFiles
import africa.fundaza.customer.core.platform.LocalIdentityVerifier
import africa.fundaza.customer.core.platform.RegionCountryLocator
import africa.fundaza.customer.core.platform.SwiftPushTokenSource
import africa.fundaza.customer.core.push.DeviceRegistration
import africa.fundaza.customer.core.push.PushTokenSource
import africa.fundaza.customer.core.security.RevocationStore
import africa.fundaza.customer.core.security.TokenStore
import africa.fundaza.customer.data.local.CorridorStore
import africa.fundaza.customer.data.local.FileCorridorStore
import africa.fundaza.customer.di.startFundaza
import africa.fundaza.customer.ui.App
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.window.ComposeUIViewController
import com.liftric.kvault.KVault
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import kotlinx.io.files.Path
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIViewController

/**
 * Called once from the Swift app at launch, before [MainViewController].
 * [apiBaseUrl] and [versionName] come from Info.plist; the providers are the
 * Swift wrappers around the Sumsub and Firebase SDKs (null where not set up).
 */
fun startFundazaIos(
    apiBaseUrl: String,
    versionName: String,
    debug: Boolean,
    pushTokens: IosPushTokenProvider?,
) {
    val supportDir = (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).firstOrNull() as? String)
        ?: error("No Application Support directory")
    val vault = KVault("africa.fundaza.customer")
    startFundaza(
        module {
            single { AppConfig(apiBaseUrl, versionName, debug) }
            single<DeviceInfo> { IosDeviceInfo() }
            single<HttpClientEngine> { Darwin.create() }
            single<LocalFiles> { IosLocalFiles() }
            single<TokenStore> { KeychainTokenStore(vault) }
            single<RevocationStore> { KeychainRevocationStore(vault, get()) }
            single<CorridorStore> { FileCorridorStore(Path("$supportDir/corridors.json"), get()) }
            single<PushTokenSource> { SwiftPushTokenSource(pushTokens) }
            single<CountryLocator> { RegionCountryLocator() }
        },
    )
}

/** Firebase issued a new FCM token (call from MessagingDelegate). */
fun onNewPushToken(token: String) {
    KoinPlatform.getKoin().get<DeviceRegistration>().onNewToken(token)
}

/** The whole app as one view controller, for SwiftUI's UIViewControllerRepresentable. */
fun MainViewController(identityVerifier: IdentityVerifier?): UIViewController = ComposeUIViewController {
    CompositionLocalProvider(LocalIdentityVerifier provides identityVerifier) {
        App()
    }
}
