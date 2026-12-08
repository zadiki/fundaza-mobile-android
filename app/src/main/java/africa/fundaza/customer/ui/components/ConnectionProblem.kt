package africa.fundaza.customer.ui.components

import africa.fundaza.customer.R
import africa.fundaza.customer.core.network.SUPPORT_EMAIL
import africa.fundaza.customer.ui.theme.Bricolage
import africa.fundaza.customer.ui.theme.Forest200
import africa.fundaza.customer.ui.theme.Forest700
import africa.fundaza.customer.ui.theme.Forest800
import africa.fundaza.customer.ui.theme.Forest900
import africa.fundaza.customer.ui.theme.Marigold
import africa.fundaza.customer.ui.theme.Paper
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * What a connection problem is, as far as the phone can tell.
 *
 * The API only knows a call failed; the phone knows whether it has a working
 * internet connection. Telling the two apart is what lets the screen say
 * something useful: "turn on your data" and "we're having trouble" need
 * different advice.
 */
private data class ProblemCopy(
    val offline: Boolean,
    val title: String,
    val body: String,
    val tips: List<String>,
    val footnote: String,
)

private fun copyFor(online: Boolean): ProblemCopy = if (!online) {
    ProblemCopy(
        offline = true,
        title = "You're offline",
        body = "Fundaza needs an internet connection to open your account and move money. " +
            "Transfers you've already sent are not affected.",
        tips = listOf(
            "Turn on mobile data or Wi-Fi",
            "Check that flight mode is off",
            "On Wi-Fi, make sure the network itself has internet",
        ),
        footnote = "We'll reconnect by ourselves as soon as you're back online.",
    )
} else {
    ProblemCopy(
        offline = false,
        title = "Fundaza isn't answering",
        body = "Your internet is working, but we couldn't connect to Fundaza just now. " +
            "This is usually brief.",
        tips = listOf(
            "Transfers already on their way keep moving on our side",
            "Your account and transfers are kept on our side, not on this phone",
            "Try again in a minute or two",
        ),
        footnote = "Still stuck after a few minutes? Email $SUPPORT_EMAIL",
    )
}

/**
 * The whole screen shown when the app can't reach Fundaza at all (at launch,
 * before anything else can load). It wears the splash's forest and marigold so
 * the app still feels like Fundaza while it waits, and retries by itself when
 * the phone comes back online.
 */
@Composable
fun ConnectionProblemScreen(onRetry: () -> Unit, modifier: Modifier = Modifier, onSignOut: (() -> Unit)? = null) {
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    val online = rememberIsOnline()
    RetryWhenBackOnline(online, onRetry)
    val copy = copyFor(online)

    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Forest800, Forest900))),
    ) {
        // The brand mark, large and faint, so the page is unmistakably Fundaza's.
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier
                .size(420.dp)
                .align(Alignment.TopEnd)
                .offset(x = 140.dp, y = (-90).dp)
                .graphicsLayer { alpha = 0.10f },
        )

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "fundaza",
                color = Marigold,
                fontFamily = Bricolage,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
            )
            Spacer(Modifier.height(40.dp))

            ProblemBadge(copy.offline)
            Spacer(Modifier.height(24.dp))

            Text(
                copy.title,
                color = Paper,
                fontFamily = Bricolage,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                lineHeight = 36.sp,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(12.dp))
            Text(copy.body, color = Paper.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyLarge)

            Spacer(Modifier.height(28.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Forest700.copy(alpha = 0.55f))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                copy.tips.forEach { tip -> Tip(tip) }
            }

            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Marigold, contentColor = Forest900),
            ) {
                Text("Try again", style = MaterialTheme.typography.labelLarge)
            }
            if (onSignOut != null) {
                // Signing out needs no connection: a shared phone can always be handed back.
                TextButton(onClick = { confirmSignOut = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text("Sign out", color = Paper, style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                copy.footnote,
                color = Forest200,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (confirmSignOut && onSignOut != null) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out?") },
            text = { Text("You can sign out without a connection. This phone stops showing your account straight away.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    onSignOut()
                }) { Text("Sign out") }
            },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") } },
        )
    }
}

/**
 * The same message, sized for the middle of a screen that has its own top bar
 * and navigation: a forest card rather than a whole page.
 */
@Composable
fun ConnectionProblemPanel(onRetry: (() -> Unit)?, modifier: Modifier = Modifier) {
    val online = rememberIsOnline()
    if (onRetry != null) RetryWhenBackOnline(online, onRetry)
    val copy = copyFor(online)

    Box(modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(Forest800, Forest900)))
                .padding(24.dp),
        ) {
            ProblemBadge(copy.offline)
            Spacer(Modifier.height(18.dp))
            Text(
                copy.title,
                color = Paper,
                fontFamily = Bricolage,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(copy.body, color = Paper.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
            copy.tips.forEach { tip ->
                Tip(tip)
                Spacer(Modifier.height(10.dp))
            }
            if (onRetry != null) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Marigold, contentColor = Forest900),
                ) {
                    Text("Try again", style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(copy.footnote, color = Forest200, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** The round mark at the top of the message, gently pulsing while we wait. */
@Composable
private fun ProblemBadge(offline: Boolean) {
    val pulse by rememberInfiniteTransition(label = "connection").animateFloat(
        initialValue = 0.35f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Restart),
        label = "pulse",
    )
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(76.dp)
                .graphicsLayer { scaleX = 1.35f - pulse; scaleY = 1.35f - pulse; alpha = pulse }
                .clip(CircleShape)
                .background(Marigold),
        )
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(Marigold.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (offline) Icons.Outlined.WifiOff else Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = Marigold,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
private fun Tip(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 7.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(Marigold),
        )
        Spacer(Modifier.width(12.dp))
        Text(text, color = Paper, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Calls [onRetry] once each time the phone goes from offline to online. */
@Composable
private fun RetryWhenBackOnline(online: Boolean, onRetry: () -> Unit) {
    var wasOffline by remember { mutableStateOf(!online) }
    LaunchedEffect(online) {
        if (!online) {
            wasOffline = true
        } else if (wasOffline) {
            wasOffline = false
            onRetry()
        }
    }
}

/**
 * Whether the phone has a working internet connection, kept up to date.
 * "Working" means Android has checked the network actually reaches the
 * internet, so Wi-Fi with no internet behind it counts as offline.
 */
@Composable
fun rememberIsOnline(): Boolean {
    val context = LocalContext.current
    val connectivity = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }
    var online by remember { mutableStateOf(connectivity.isOnlineNow()) }

    DisposableEffect(connectivity) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                online = capabilities.isWorkingInternet()
            }

            override fun onLost(network: Network) {
                online = connectivity.isOnlineNow()
            }
        }
        connectivity.registerDefaultNetworkCallback(callback)
        onDispose { connectivity.unregisterNetworkCallback(callback) }
    }
    return online
}

private fun ConnectivityManager.isOnlineNow(): Boolean =
    getNetworkCapabilities(activeNetwork)?.isWorkingInternet() == true

private fun NetworkCapabilities.isWorkingInternet(): Boolean =
    hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
