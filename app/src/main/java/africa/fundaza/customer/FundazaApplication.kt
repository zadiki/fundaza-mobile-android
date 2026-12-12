package africa.fundaza.customer

import africa.fundaza.customer.core.security.TokenRevoker
import africa.fundaza.customer.di.startFundaza
import africa.fundaza.customer.push.Notifier
import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.android.get

class FundazaApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        startFundaza(androidModule) { androidContext(this@FundazaApplication) }
        get<Notifier>().createChannels()
        // A sign-out made offline is revoked on the server at the next launch
        // or the next time a network comes up.
        val revoker = get<TokenRevoker>()
        getSystemService(ConnectivityManager::class.java)?.registerDefaultNetworkCallback(
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = revoker.retry()
            },
        )
    }
}
