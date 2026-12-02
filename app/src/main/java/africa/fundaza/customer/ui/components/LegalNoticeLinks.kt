package africa.fundaza.customer.ui.components

import africa.fundaza.customer.core.legal.LegalPages
import africa.fundaza.customer.core.legal.openUrl
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

private val notices = listOf(
    "Privacy Notice" to LegalPages.privacy,
    "Cookie Notice" to LegalPages.cookies,
    "Terms of Service" to LegalPages.terms,
    "Fraud and Security" to LegalPages.fraud,
)

/** Links to the published Kenya notices on the same origin as the API. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LegalNoticeLinks(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        notices.forEach { (label, url) ->
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .clickable { context.openUrl(url) }
                    .padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
fun LegalNoticeColumn(modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            "Legal",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LegalNoticeLinks()
    }
}
