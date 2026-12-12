package africa.fundaza.customer.ui.components

import africa.fundaza.customer.core.legal.rememberUrlOpener
import africa.fundaza.customer.core.legal.rememberLegalPages
import africa.fundaza.customer.core.legal.LegalPages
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

private fun notices(legal: LegalPages) = listOf(
    "Privacy Notice" to legal.privacy,
    "Cookie Notice" to legal.cookies,
    "Terms of Service" to legal.terms,
    "Fraud and Security" to legal.fraud,
)

/** Links to the published Kenya notices on the same origin as the API. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LegalNoticeLinks(modifier: Modifier = Modifier) {
    val openUrl = rememberUrlOpener()
    val notices = notices(rememberLegalPages())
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
                    .clickable { openUrl(url) }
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
