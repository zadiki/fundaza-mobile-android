package africa.fundaza.customer.di

import africa.fundaza.customer.core.legal.LegalPages
import africa.fundaza.customer.core.network.ApiCaller
import africa.fundaza.customer.core.network.fundazaHttpClient
import africa.fundaza.customer.core.network.fundazaJson
import africa.fundaza.customer.core.platform.AppConfig
import africa.fundaza.customer.core.push.DeviceRegistration
import africa.fundaza.customer.core.security.SessionManager
import africa.fundaza.customer.core.security.TokenRevoker
import africa.fundaza.customer.data.remote.FundazaApi
import africa.fundaza.customer.data.repository.AuthRepository
import africa.fundaza.customer.data.repository.AuthRepositoryImpl
import africa.fundaza.customer.data.repository.BeneficiaryRepository
import africa.fundaza.customer.data.repository.BeneficiaryRepositoryImpl
import africa.fundaza.customer.data.repository.CorridorRepository
import africa.fundaza.customer.data.repository.CorridorRepositoryImpl
import africa.fundaza.customer.data.repository.CorridorSync
import africa.fundaza.customer.data.repository.CustomerRepository
import africa.fundaza.customer.data.repository.CustomerRepositoryImpl
import africa.fundaza.customer.data.repository.DeviceRepository
import africa.fundaza.customer.data.repository.DeviceRepositoryImpl
import africa.fundaza.customer.data.repository.DocumentRepository
import africa.fundaza.customer.data.repository.DocumentRepositoryImpl
import africa.fundaza.customer.data.repository.KycRepository
import africa.fundaza.customer.data.repository.KycRepositoryImpl
import africa.fundaza.customer.data.repository.PriceRepository
import africa.fundaza.customer.data.repository.PriceRepositoryImpl
import africa.fundaza.customer.data.repository.SignUpRepository
import africa.fundaza.customer.data.repository.SignUpRepositoryImpl
import africa.fundaza.customer.data.repository.TransferRepository
import africa.fundaza.customer.data.repository.TransferRepositoryImpl
import africa.fundaza.customer.data.repository.WalletRepository
import africa.fundaza.customer.data.repository.WalletRepositoryImpl
import africa.fundaza.customer.ui.AppViewModel
import africa.fundaza.customer.ui.feature.auth.LoginViewModel
import africa.fundaza.customer.ui.feature.home.HomeViewModel
import africa.fundaza.customer.ui.feature.price.PriceViewModel
import africa.fundaza.customer.ui.feature.profile.ProfileViewModel
import africa.fundaza.customer.ui.feature.recipients.AddRecipientViewModel
import africa.fundaza.customer.ui.feature.recipients.RecipientDetailViewModel
import africa.fundaza.customer.ui.feature.recipients.RecipientsViewModel
import africa.fundaza.customer.ui.feature.send.SendViewModel
import africa.fundaza.customer.ui.feature.signup.RegisterViewModel
import africa.fundaza.customer.ui.feature.signup.SignUpStepsViewModel
import africa.fundaza.customer.ui.feature.transfers.TransferDetailViewModel
import africa.fundaza.customer.ui.feature.transfers.TransfersViewModel
import africa.fundaza.customer.ui.feature.verification.VerificationViewModel
import africa.fundaza.customer.ui.feature.wallet.WalletViewModel
import io.ktor.client.engine.HttpClientEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * Everything the apps share. Each platform adds a module that provides:
 * [AppConfig], [africa.fundaza.customer.core.platform.DeviceInfo],
 * [africa.fundaza.customer.core.platform.LocalFiles], [HttpClientEngine],
 * the token and revocation stores, the corridor store, the push token
 * source and the country locator.
 */
val sharedModule: Module = module {
    single { fundazaJson() }
    single<Clock> { Clock.System }
    // Lives as long as the process, for work that must outlive a screen.
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single { LegalPages(get()) }

    singleOf(::SessionManager)
    single { ApiCaller(get()) }
    single {
        val config = get<AppConfig>()
        fundazaHttpClient(get<HttpClientEngine>(), config.apiBaseUrl, get(), get(), config.debug)
    }
    single { FundazaApi(get(), get()) }
    singleOf(::TokenRevoker)
    singleOf(::DeviceRegistration)
    singleOf(::CorridorSync)

    singleOf(::AuthRepositoryImpl) { bind<AuthRepository>() }
    singleOf(::CustomerRepositoryImpl) { bind<CustomerRepository>() }
    singleOf(::CorridorRepositoryImpl) { bind<CorridorRepository>() }
    singleOf(::BeneficiaryRepositoryImpl) { bind<BeneficiaryRepository>() }
    singleOf(::TransferRepositoryImpl) { bind<TransferRepository>() }
    singleOf(::DocumentRepositoryImpl) { bind<DocumentRepository>() }
    singleOf(::WalletRepositoryImpl) { bind<WalletRepository>() }
    singleOf(::SignUpRepositoryImpl) { bind<SignUpRepository>() }
    singleOf(::KycRepositoryImpl) { bind<KycRepository>() }
    singleOf(::DeviceRepositoryImpl) { bind<DeviceRepository>() }
    singleOf(::PriceRepositoryImpl) { bind<PriceRepository>() }

    viewModelOf(::AppViewModel)
    viewModelOf(::LoginViewModel)
    viewModelOf(::RegisterViewModel)
    viewModelOf(::SignUpStepsViewModel)
    viewModel { PriceViewModel(get(), get()) }
    viewModelOf(::HomeViewModel)
    viewModelOf(::TransfersViewModel)
    viewModelOf(::TransferDetailViewModel)
    viewModelOf(::RecipientsViewModel)
    viewModelOf(::RecipientDetailViewModel)
    viewModelOf(::AddRecipientViewModel)
    viewModelOf(::SendViewModel)
    viewModelOf(::WalletViewModel)
    viewModelOf(::ProfileViewModel)
    viewModelOf(::VerificationViewModel)
}

/**
 * Starts dependency injection and the background work that follows the
 * session: push registration, keeping routes fresh, and retrying revocations
 * of tokens signed out of while offline.
 */
fun startFundaza(platform: Module, extra: KoinApplication.() -> Unit = {}): KoinApplication {
    val app = startKoin {
        extra()
        modules(sharedModule, platform)
    }
    val koin = app.koin
    koin.get<DeviceRegistration>().start()
    koin.get<CorridorSync>().start()
    koin.get<TokenRevoker>().retry()
    return app
}
