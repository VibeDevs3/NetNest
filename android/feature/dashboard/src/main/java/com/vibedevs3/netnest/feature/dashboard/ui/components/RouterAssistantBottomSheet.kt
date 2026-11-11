package com.vibedevs3.netnest.feature.dashboard.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.core.ui.R as CoreUiR
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import com.vibedevs3.netnest.domain.health.model.DnsDiagnosticReport
import com.vibedevs3.netnest.domain.health.model.RouterBrand
import com.vibedevs3.netnest.feature.dashboard.R

private val PillShape = RoundedCornerShape(percent = 50)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouterAssistantBottomSheet(
    report: DnsDiagnosticReport?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val boxIp = report?.expectedBoxIp?.takeIf { it.isNotBlank() }
    val secondaryDnsIp = boxIp?.let { secondaryDnsAlias(it) }
    val gatewayIp = report?.gatewayIp?.takeIf { it.isNotBlank() }
    val brand = report?.detectedRouterBrand
    val title = if (brand != null && brand != RouterBrand.GENERIC) {
        stringResource(R.string.dashboard_router_sheet_title, brand.displayName)
    } else {
        stringResource(R.string.dashboard_router_sheet_title_generic)
    }
    val unavailable = stringResource(R.string.dashboard_router_ip_unavailable)
    val step1 = if (gatewayIp != null) {
        stringResource(R.string.dashboard_router_sheet_step_1, gatewayIp)
    } else {
        stringResource(R.string.dashboard_router_sheet_step_1_no_ip)
    }

    NetNestModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.dashboard_router_sheet_why_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.dashboard_router_sheet_why_body_two),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                DnsNumberRow(
                    index = 0,
                    label = stringResource(R.string.dashboard_router_sheet_primary_dns),
                    value = boxIp ?: unavailable,
                    canCopy = boxIp != null,
                    onCopy = { if (boxIp != null) copyToClipboard(context, boxIp) }
                )
                DnsNumberRow(
                    index = 1,
                    label = stringResource(R.string.dashboard_router_sheet_secondary_dns),
                    value = secondaryDnsIp ?: unavailable,
                    canCopy = secondaryDnsIp != null,
                    onCopy = { if (secondaryDnsIp != null) copyToClipboard(context, secondaryDnsIp) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = step1,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.dashboard_router_sheet_step_2),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.dashboard_router_sheet_step_3),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.dashboard_router_sheet_step_4),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.dashboard_router_sheet_step_5),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    if (gatewayIp.isNullOrBlank()) return@Button
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("http://$gatewayIp")))
                },
                enabled = !gatewayIp.isNullOrBlank(),
                shape = PillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = if (gatewayIp.isNullOrBlank()) {
                        stringResource(R.string.dashboard_router_sheet_open_router_unavailable)
                    } else {
                        stringResource(R.string.dashboard_router_sheet_open_router, gatewayIp)
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun DnsNumberRow(
    index: Int,
    label: String,
    value: String,
    canCopy: Boolean,
    onCopy: () -> Unit
) {
    Surface(
        shape = groupedCornerShape(index = index, totalCount = 2),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(
                onClick = onCopy,
                enabled = canCopy,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(CoreUiR.drawable.ic_copy),
                    contentDescription = stringResource(R.string.dashboard_router_copy_ip_cd),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/** Same alias the box adds on its LAN interface so both router DNS fields hit NetNest. */
private fun secondaryDnsAlias(primaryIp: String): String {
    val parts = primaryIp.split(".")
    if (parts.size != 4) return primaryIp
    val last = parts[3].toIntOrNull() ?: return primaryIp
    val secondary = if (last < 254) last + 1 else last - 1
    return "${parts[0]}.${parts[1]}.${parts[2]}.$secondary"
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("NetNest DNS", text))
}
