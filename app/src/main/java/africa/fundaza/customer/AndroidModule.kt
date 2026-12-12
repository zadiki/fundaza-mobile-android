package africa.fundaza.customer

import africa.fundaza.customer.core.location.CountryLocator
import africa.fundaza.customer.core.platform.AndroidLocalFiles
import africa.fundaza.customer.core.platform.AppConfig
import africa.fundaza.customer.core.platform.DeviceInfo
import africa.fundaza.customer.core.platform.LocalFiles
import africa.fundaza.customer.core.push.PushTokenSource
import africa.fundaza.customer.core.security.RevocationStore
import africa.fundaza.customer.core.security.TokenStore
import africa.fundaza.customer.data.local.CorridorStore
import africa.fundaza.customer.data.local.FileCorridorStore
import africa.fundaza.customer.platform.DeviceCountryLocator
import africa.fundaza.customer.push.FirebasePushTokenSource
import africa.fundaza.customer.push.Notifier
import africa.fundaza.customer.security.KeystoreRevocationStore
import africa.fundaza.customer.security.KeystoreTokenStore
import africa.fundaza.customer.security.TokenCipher
import android.os.Build
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.io.files.Path
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import java.io.File

/** What only Android knows how to do, for the shared code. */
val androidModule = module {
    single {
        AppConfig(
            apiBaseUrl = BuildConfig.API_BASE_URL,
            versionName = BuildConfig.VERSION_NAME,
            debug = BuildConfig.DEBUG,
        )
    }
    single<DeviceInfo> {
        object : DeviceInfo {
            override val name: String = run {
                val maker = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
                val model = Build.MODEL
                if (model.startsWith(maker, ignoreCase = true)) model else "$maker $model"
            }
            override val platform: String = "ANDROID"
        }
    }
    single<HttpClientEngine> { OkHttp.create() }
    single<LocalFiles> { AndroidLocalFiles(androidContext()) }
    single { TokenCipher() }
    single<TokenStore> { KeystoreTokenStore(androidContext(), get()) }
    single<RevocationStore> { KeystoreRevocationStore(androidContext(), get()) }
    single<CorridorStore> { FileCorridorStore(Path(File(androidContext().filesDir, "corridors.json").path), get()) }
    single<PushTokenSource> { FirebasePushTokenSource(androidContext()) }
    single<CountryLocator> { DeviceCountryLocator(androidContext()) }
    single { Notifier(androidContext()) }
}
