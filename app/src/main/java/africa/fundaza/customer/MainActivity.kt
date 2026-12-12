package africa.fundaza.customer

import africa.fundaza.customer.core.platform.LocalIdentityVerifier
import africa.fundaza.customer.platform.SumsubVerifier
import africa.fundaza.customer.ui.App
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // The system splash hands over on the first frame to the in-app SplashScreen,
        // which looks identical and stays up while the session and home screen load.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val verifier = SumsubVerifier(this)
        setContent {
            CompositionLocalProvider(LocalIdentityVerifier provides verifier) {
                App()
            }
        }
    }
}
