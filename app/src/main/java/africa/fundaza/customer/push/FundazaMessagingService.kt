package africa.fundaza.customer.push

import africa.fundaza.customer.core.push.DeviceRegistration
import org.koin.android.ext.android.inject

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class FundazaMessagingService : FirebaseMessagingService() {

    private val registration: DeviceRegistration by inject()
    private val notifier: Notifier by inject()

    override fun onNewToken(token: String) {
        registration.onNewToken(token)
    }

    /** Only called while the app is in the foreground; otherwise the system shows it. */
    override fun onMessageReceived(message: RemoteMessage) {
        val n = message.notification ?: return
        notifier.show(n.title, n.body)
    }
}
