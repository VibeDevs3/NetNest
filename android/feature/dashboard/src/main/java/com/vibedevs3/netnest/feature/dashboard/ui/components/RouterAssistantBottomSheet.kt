package com.vibedevs3.netnest.feature.dashboard.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.ui.res.painterResource
import com.vibedevs3.netnest.core.ui.R as CoreUiR
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.domain.health.model.DnsDiagnosticReport
import com.vibedevs3.netnest.domain.health.model.RouterBrand
import com.vibedevs3.netnest.feature.dashboard.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouterAssistantBottomSheet(
    report: DnsDiagnosticReport?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val boxIp = report?.expectedBoxIp?.takeIf { it.isNotBlank() }
    val secondaryDnsIp = boxIp?.let { calculateSecondaryIp(it) }
    val gatewayIp = report?.gatewayIp?.takeIf { it.isNotBlank() }
    val brandName = report?.detectedRouterBrand?.displayName ?: RouterBrand.GENERIC.displayName
    val ipUnavailable = stringResource(R.string.dashboard_router_ip_unavailable)
    val displayPrimary = boxIp ?: ipUnavailable
    val displaySecondary = secondaryDnsIp ?: ipUnavailable

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header with router brand badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(CoreUiR.drawable.ic_router),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column {
                    Text(
                        text = stringResource(R.string.dashboard_router_sheet_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.dashboard_router_sheet_detected, brandName),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Warning note about Secondary DNS
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painter = painterResource(CoreUiR.drawable.ic_warning),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.dashboard_router_sheet_secondary_warning_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (boxIp != null && secondaryDnsIp != null) {
                                stringResource(
                                    R.string.dashboard_router_sheet_secondary_warning,
                                    boxIp,
                                    secondaryDnsIp
                                )
                            } else {
                                stringResource(R.string.dashboard_router_sheet_secondary_warning_no_ip)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 1-Tap Copy IP Cards
            Text(
                text = stringResource(R.string.dashboard_router_sheet_copy_header),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            val primaryCopied = stringResource(R.string.dashboard_router_copy_primary, displayPrimary)
            val secondaryCopied = stringResource(R.string.dashboard_router_copy_secondary, displaySecondary)
            DnsCopyCard(
                label = stringResource(R.string.dashboard_router_sheet_primary_dns),
                ip = displayPrimary,
                enabled = boxIp != null,
                onCopy = {
                    if (boxIp != null) copyToClipboard(context, boxIp, primaryCopied)
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            DnsCopyCard(
                label = stringResource(R.string.dashboard_router_sheet_secondary_dns),
                ip = displaySecondary,
                enabled = secondaryDnsIp != null,
                onCopy = {
                    if (secondaryDnsIp != null) {
                        copyToClipboard(context, secondaryDnsIp, secondaryCopied)
                    }
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Quick 3-step Instructions
            Text(
                text = stringResource(R.string.dashboard_router_sheet_steps_header),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            InstructionStep(number = "1", text = stringResource(R.string.dashboard_router_sheet_step_1))
            InstructionStep(number = "2", text = stringResource(R.string.dashboard_router_sheet_step_2))
            InstructionStep(
                number = "3",
                text = if (boxIp != null && secondaryDnsIp != null) {
                    stringResource(R.string.dashboard_router_sheet_step_3, boxIp, secondaryDnsIp)
                } else {
                    stringResource(R.string.dashboard_router_sheet_step_3_no_ip)
                }
            )
            InstructionStep(number = "4", text = stringResource(R.string.dashboard_router_sheet_step_4))

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.dashboard_router_sheet_wifi_tip),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Open Router Page Button
            Button(
                onClick = {
                    if (gatewayIp.isNullOrBlank()) return@Button
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("http://$gatewayIp"))
                    context.startActivity(intent)
                },
                enabled = !gatewayIp.isNullOrBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (gatewayIp.isNullOrBlank()) {
                        stringResource(R.string.dashboard_router_sheet_open_router_unavailable)
                    } else {
                        stringResource(R.string.dashboard_router_sheet_open_router, gatewayIp)
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(text = stringResource(R.string.dashboard_router_sheet_done))
            }
        }
    }
}

@Composable
private fun DnsCopyCard(
    label: String,
    ip: String,
    onCopy: () -> Unit,
    enabled: Boolean = true
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = ip,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(onClick = onCopy, enabled = enabled) {
                Icon(
                    painter = painterResource(CoreUiR.drawable.ic_copy),
                    contentDescription = stringResource(R.string.dashboard_router_copy_ip_cd),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun InstructionStep(
    number: String,
    text: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "$number.",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun calculateSecondaryIp(primaryIp: String): String {
    val parts = primaryIp.split(".")
    if (parts.size == 4) {
        val last = parts[3].toIntOrNull()
        if (last != null) {
            val sec = if (last < 254) last + 1 else last - 1
            return "${parts[0]}.${parts[1]}.${parts[2]}.$sec"
        }
    }
    return primaryIp
}

private fun copyToClipboard(context: Context, text: String, message: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("NetNest DNS", text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
