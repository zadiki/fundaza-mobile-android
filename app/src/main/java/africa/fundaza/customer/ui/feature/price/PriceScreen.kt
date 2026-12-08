package africa.fundaza.customer.ui.feature.price

import africa.fundaza.customer.core.money.formatRate
import africa.fundaza.customer.domain.model.AmountBasis
import africa.fundaza.customer.domain.model.PriceIndication
import africa.fundaza.customer.domain.model.PriceRoute
import africa.fundaza.customer.ui.components.Banner
import africa.fundaza.customer.ui.components.BannerTone
import africa.fundaza.customer.ui.components.ChoiceChip
import africa.fundaza.customer.ui.components.ConnectionProblemPanel
import africa.fundaza.customer.ui.components.ErrorState
import africa.fundaza.customer.ui.components.Eyebrow
import africa.fundaza.customer.ui.components.FCard
import africa.fundaza.customer.ui.components.KeyValueRow
import africa.fundaza.customer.ui.components.LoadState
import africa.fundaza.customer.ui.components.LoadingState
import africa.fundaza.customer.ui.components.MessageState
import africa.fundaza.customer.ui.components.MoneyText
import africa.fundaza.customer.ui.components.PrimaryButton
import africa.fundaza.customer.ui.components.SecondaryButton
import africa.fundaza.customer.ui.components.SelectField
import africa.fundaza.customer.ui.components.flagOf
import africa.fundaza.customer.ui.theme.Bricolage
import africa.fundaza.customer.ui.theme.Forest200
import africa.fundaza.customer.ui.theme.Forest800
import africa.fundaza.customer.ui.theme.Forest900
import africa.fundaza.customer.ui.theme.Marigold
import africa.fundaza.customer.ui.theme.Paper
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * What a transfer costs, before signing in — the app's version of the
 * website's front door. Every figure comes from the server; nothing is held.
 */
@Composable
fun PriceScreen(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onRegister: () -> Unit,
    viewModel: PriceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .imePadding(),
    ) {
        Header(onBack)

        Column(
            Modifier
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .navigationBarsPadding(),
        ) {
            when (val routes = state.routes) {
                LoadState.Loading -> LoadingState(Modifier.height(240.dp))
                is LoadState.Failed -> ErrorState(routes, onRetry = viewModel::load, modifier = Modifier.height(420.dp))
                is LoadState.Loaded -> if (routes.value.isEmpty()) {
                    MessageState(
                        icon = Icons.Outlined.Info,
                        title = "No routes are open just now",
                        body = "Nothing can be priced until one is. Please look again later.",
                    )
                } else {
                    PriceForm(state, routes.value, viewModel)
                }
            }

            Spacer(Modifier.height(28.dp))
            PrimaryButton("Sign in to send", onClick = onSignIn)
            Spacer(Modifier.height(12.dp))
            SecondaryButton("New to Fundaza? Create an account", onClick = onRegister)
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Forest800, Forest900)))
            .statusBarsPadding()
            .padding(start = 8.dp, end = 24.dp, bottom = 28.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Paper)
        }
        Column(Modifier.padding(start = 16.dp)) {
            Text(
                "See the price",
                color = Marigold,
                fontFamily = Bricolage,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "What will it cost?",
                color = Paper,
                fontFamily = Bricolage,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                lineHeight = 36.sp,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Choose where the money goes and how much. The rate and every fee update as you type. No account needed.",
                color = Forest200,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun PriceForm(state: PriceUiState, routes: List<PriceRoute>, viewModel: PriceViewModel) {
    val route = state.route ?: return

    SelectField(
        label = "Route",
        options = routes,
        selected = route,
        optionLabel = { "${flagOf(it.originIso2)} ${it.originName} → ${flagOf(it.destinationIso2)} ${it.destinationName}" },
        onSelect = viewModel::chooseRoute,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(16.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ChoiceChip(
            text = "You send",
            selected = state.basis == AmountBasis.SEND,
            onClick = { viewModel.chooseBasis(AmountBasis.SEND) },
            modifier = Modifier.weight(1f),
        )
        ChoiceChip(
            text = "They receive",
            selected = state.basis == AmountBasis.RECEIVE,
            onClick = { viewModel.chooseBasis(AmountBasis.RECEIVE) },
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(12.dp))

    val currency = if (state.basis == AmountBasis.SEND) route.sendCurrency else route.receiveCurrency
    OutlinedTextField(
        value = state.amount,
        onValueChange = viewModel::onAmountChange,
        label = { Text(if (state.basis == AmountBasis.SEND) "Amount you send" else "Amount they receive") },
        suffix = { Text(currency) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    )

    if (route.deliveryMethods.size > 1) {
        Spacer(Modifier.height(16.dp))
        Eyebrow("How they receive it")
        Spacer(Modifier.height(8.dp))
        MethodChips(route.deliveryMethods.map { it.code to it.name }, state.deliveryCode, viewModel::chooseDelivery)
    }
    if (route.paymentMethods.size > 1) {
        Spacer(Modifier.height(16.dp))
        Eyebrow("How you pay")
        Spacer(Modifier.height(8.dp))
        MethodChips(route.paymentMethods.map { it.code to it.name }, state.paymentCode, viewModel::choosePayment)
    }

    Spacer(Modifier.height(20.dp))
    when {
        state.offline -> ConnectionProblemPanel(onRetry = viewModel::retry, modifier = Modifier.height(380.dp))
        state.error != null -> Banner(state.error, tone = BannerTone.Error, icon = Icons.Outlined.ErrorOutline)
        else -> PriceCard(state.price, state.pricing, route)
    }
}

@Composable
private fun MethodChips(options: List<Pair<String, String>>, selected: String?, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (code, name) ->
                    ChoiceChip(text = name, selected = code == selected, onClick = { onSelect(code) }, modifier = Modifier.weight(1f))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PriceCard(price: PriceIndication?, pricing: Boolean, route: PriceRoute) {
    FCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("They receive", modifier = Modifier.weight(1f))
            if (pricing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
        }
        Spacer(Modifier.height(6.dp))
        AnimatedContent(targetState = price, label = "receive") { shown ->
            if (shown == null) {
                Text(
                    "Enter an amount to see the price.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                MoneyText(shown.receiveAmount, style = MaterialTheme.typography.displaySmall)
            }
        }

        if (price != null) {
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))
            KeyValueRow("You send", price.sendAmount.format())
            price.charges.forEach { charge -> KeyValueRow(charge.label, charge.amount.format()) }
            price.rate?.let { KeyValueRow("Exchange rate", formatRate(it, route.sendCurrency, route.receiveCurrency), mono = true) }
            Spacer(Modifier.height(4.dp))
            KeyValueRow("Total to pay", price.totalPayable.format(), strong = true)
            Spacer(Modifier.height(14.dp))
            Banner(
                "This is a guide, not a held price. When you sign in and send, the price is held for you before you pay.",
                tone = BannerTone.Info,
                icon = Icons.Outlined.Info,
            )
        }
    }
}
