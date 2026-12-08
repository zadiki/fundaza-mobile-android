package africa.fundaza.customer

import africa.fundaza.customer.core.push.DeviceRegistration
import africa.fundaza.customer.core.push.Notifier
import africa.fundaza.customer.core.security.TokenRevoker
import africa.fundaza.customer.data.repository.CorridorSync
import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class FundazaApp : Application() {

    @Inject lateinit var notifier: Notifier
    @Inject lateinit var deviceRegistration: DeviceRegistration
    @Inject lateinit var corridorSync: CorridorSync
    @Inject lateinit var tokenRevoker: TokenRevoker

    override fun onCreate() {
        super.onCreate()
        notifier.createChannels()
        deviceRegistration.start()
        corridorSync.start()
        // A sign-out made offline is revoked on the server at the next launch
        // or the next time a network comes up.
        tokenRevoker.retry()
        getSystemService(ConnectivityManager::class.java)?.registerDefaultNetworkCallback(
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = tokenRevoker.retry()
            },
        )
    }
}
