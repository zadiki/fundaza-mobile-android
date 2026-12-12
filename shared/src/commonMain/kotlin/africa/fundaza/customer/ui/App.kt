package africa.fundaza.customer.ui

import africa.fundaza.customer.ui.navigation.FundazaApp
import africa.fundaza.customer.ui.theme.FundazaTheme
import androidx.compose.runtime.Composable
import org.koin.compose.viewmodel.koinViewModel

/** The whole app, as both platforms show it. */
@Composable
fun App(appViewModel: AppViewModel = koinViewModel()) {
    FundazaTheme {
        FundazaApp(appViewModel)
    }
}
