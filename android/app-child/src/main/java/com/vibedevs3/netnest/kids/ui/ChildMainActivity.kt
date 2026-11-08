package com.vibedevs3.netnest.kids.ui

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.kids.R
import com.vibedevs3.netnest.kids.pairing.KidsPairingManager
import com.vibedevs3.netnest.kids.pairing.PairingInfo
import com.vibedevs3.netnest.kids.security.NetNestAccessibilityService
import com.vibedevs3.netnest.kids.security.NetNestAdminReceiver
import com.vibedevs3.netnest.kids.security.PinSessionManager
import com.vibedevs3.netnest.kids.vpn.NetNestVpnService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class ChildMainActivity : ComponentActivity() {

    @Inject
    lateinit var pinSessionManager: PinSessionManager

    @Inject
    lateinit var kidsPairingManager: KidsPairingManager

    private var isAdminActive by mutableStateOf(false)
    private var isAccessibilityActive by mutableStateOf(false)
    private var isVpnActive by mutableStateOf(false)
    private var isBatteryOptIgnored by mutableStateOf(false)
    private var pairingInfo by mutableStateOf<PairingInfo?>(null)

    private var showManualPairingDialog by mutableStateOf(false)
    private var showParentSettingsSheet by mutableStateOf(false)
    private var showParentPinDialog by mutableStateOf(false)
    private var showChangePinDialog by mutableStateOf(false)
    private var showUnpairConfirmDialog by mutableStateOf(false)

    private val vpnLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            NetNestVpnService.start(this)
            isVpnActive = true
        }
    }

    private val adminLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshStatuses()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handlePairingIntent(intent)
        refreshStatuses()

        setContent {
            MaterialTheme {
                ChildMainScreen(
                    pairingInfo = pairingInfo,
                    isAdminActive = isAdminActive,
                    isAccessibilityActive = isAccessibilityActive,
                    isVpnActive = isVpnActive,
                    isBatteryOptIgnored = isBatteryOptIgnored,
                    onOpenParentAccess = {
                        if (pinSessionManager.isSessionUnlocked()) {
                            showParentSettingsSheet = true
                        } else {
                            showParentPinDialog = true
                        }
                    },
                    onRequestScanQr = { startQrScan() },
                    onRequestManualPair = { showManualPairingDialog = true },
                    onRequestAdmin = { requestDeviceAdmin() },
                    onRequestAccessibility = { requestAccessibility() },
                    onRequestVpn = { requestVpn() },
                    onRequestBatteryExempt = { requestIgnoreBatteryOptimizations() }
                )

                // Parent Settings Bottom Sheet
                if (showParentSettingsSheet) {
                    ParentSettingsBottomSheet(
                        isAdminActive = isAdminActive,
                        isAccessibilityActive = isAccessibilityActive,
                        isVpnActive = isVpnActive,
                        isBatteryOptIgnored = isBatteryOptIgnored,
                        onRequestAdmin = { requestDeviceAdmin() },
                        onRequestAccessibility = { requestAccessibility() },
                        onRequestVpn = { requestVpn() },
                        onRequestBatteryExempt = { requestIgnoreBatteryOptimizations() },
                        onChangePinClick = { showChangePinDialog = true },
                        onRepairClick = {
                            showParentSettingsSheet = false
                            startQrScan()
                        },
                        onUnpairClick = { showUnpairConfirmDialog = true },
                        onDismiss = { showParentSettingsSheet = false }
                    )
                }

                // Parent PIN Verification Dialog
                if (showParentPinDialog) {
                    ParentPinVerificationDialog(
                        onDismiss = { showParentPinDialog = false },
                        onPinVerified = {
                            pinSessionManager.unlockSession()
                            showParentPinDialog = false
                            showParentSettingsSheet = true
                        },
                        verifyPin = { pin -> pinSessionManager.verifyPin(pin) }
                    )
                }

                // Change Parent PIN Dialog
                if (showChangePinDialog) {
                    ChangePinDialog(
                        onDismiss = { showChangePinDialog = false },
                        onChangePin = { currentPin, newPin ->
                            val result = pinSessionManager.changePin(currentPin, newPin)
                            if (result.isSuccess) {
                                showChangePinDialog = false
                                Toast.makeText(this, getString(R.string.child_change_pin_success), Toast.LENGTH_SHORT).show()
                                true
                            } else {
                                Toast.makeText(this, result.exceptionOrNull()?.message ?: "Failed to update PIN", Toast.LENGTH_SHORT).show()
                                false
                            }
                        }
                    )
                }

                // Unpair Confirmation Dialog
                if (showUnpairConfirmDialog) {
                    AlertDialog(
                        onDismissRequest = { showUnpairConfirmDialog = false },
                        title = { Text(stringResource(R.string.child_pairing_unpair_button), fontWeight = FontWeight.Bold) },
                        text = { Text("Are you sure you want to unpair this device? NetNest protection will be disabled until re-paired.") },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showUnpairConfirmDialog = false
                                    showParentSettingsSheet = false
                                    handleUnpair()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Unpair")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showUnpairConfirmDialog = false }) {
                                Text(stringResource(R.string.pin_button_cancel))
                            }
                        }
                    )
                }

                // Manual Pairing Dialog
                if (showManualPairingDialog) {
                    ManualPairingDialog(
                        currentBoxIp = pairingInfo?.boxIp ?: KidsPairingManager.DEFAULT_BOX_IP,
                        onDismiss = { showManualPairingDialog = false },
                        onPairConfirmed = { boxIp, profileId, name, pin ->
                            kidsPairingManager.savePairing(
                                boxIp = boxIp,
                                profileId = profileId,
                                childName = name,
                                parentPin = pin
                            )
                            pairingInfo = kidsPairingManager.getPairingInfo()
                            showManualPairingDialog = false
                            Toast.makeText(this, "Paired for $name", Toast.LENGTH_SHORT).show()
                            // Also start VPN tunnel
                            requestVpn()
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatuses()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePairingIntent(intent)
    }

    private fun handlePairingIntent(intent: Intent?) {
        val dataString = intent?.dataString
        if (!dataString.isNullOrBlank()) {
            val parsed = kidsPairingManager.parsePairingPayload(dataString)
            if (parsed != null) {
                kidsPairingManager.savePairing(
                    boxIp = parsed.boxIp,
                    profileId = parsed.profileId,
                    childName = parsed.childName,
                    parentPin = parsed.parentPin
                )
                refreshStatuses()
                Toast.makeText(this, "Paired for ${parsed.childName}", Toast.LENGTH_SHORT).show()
                requestVpn()
            }
        }
    }

    private fun refreshStatuses() {
        pairingInfo = kidsPairingManager.getPairingInfo()

        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(this, NetNestAdminReceiver::class.java)
        isAdminActive = dpm.isAdminActive(adminComponent)

        isAccessibilityActive = isAccessibilityServiceEnabled(this, NetNestAccessibilityService::class.java)

        val vpnIntent = VpnService.prepare(this)
        isVpnActive = vpnIntent == null

        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        isBatteryOptIgnored = pm?.isIgnoringBatteryOptimizations(packageName) == true
    }

    private fun startQrScan() {
        try {
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAutoZoom()
                .build()

            val scanner = GmsBarcodeScanning.getClient(this, options)
            scanner.startScan()
                .addOnSuccessListener { barcode ->
                    val rawValue = barcode.rawValue
                    if (!rawValue.isNullOrBlank()) {
                        val parsed = kidsPairingManager.parsePairingPayload(rawValue)
                        if (parsed != null) {
                            kidsPairingManager.savePairing(
                                boxIp = parsed.boxIp,
                                profileId = parsed.profileId,
                                childName = parsed.childName,
                                parentPin = parsed.parentPin
                            )
                            refreshStatuses()
                            Toast.makeText(this, "Paired successfully for ${parsed.childName}", Toast.LENGTH_LONG).show()
                            requestVpn()
                        } else {
                            Toast.makeText(this, "Unrecognized NetNest QR Code", Toast.LENGTH_LONG).show()
                        }
                    }
                }
                .addOnFailureListener {
                    showManualPairingDialog = true
                }
        } catch (_: Exception) {
            showManualPairingDialog = true
        }
    }

    private fun handleUnpair() {
        if (!pinSessionManager.isSessionUnlocked()) {
            Toast.makeText(this, "Unlock with Parent PIN first", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, PinChallengeActivity::class.java)
            startActivity(intent)
            return
        }

        kidsPairingManager.clearPairing()
        refreshStatuses()
        Toast.makeText(this, "Device unpaired", Toast.LENGTH_SHORT).show()
    }

    private fun requestDeviceAdmin() {
        val adminComponent = ComponentName(this, NetNestAdminReceiver::class.java)
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                getString(R.string.device_admin_description)
            )
        }
        adminLauncher.launch(intent)
    }

    private fun requestAccessibility() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        startActivity(intent)
    }

    private fun requestVpn() {
        val prepareIntent = VpnService.prepare(this)
        if (prepareIntent != null) {
            vpnLauncher.launch(prepareIntent)
        } else {
            NetNestVpnService.start(this)
            isVpnActive = true
        }
    }

    private fun requestIgnoreBatteryOptimizations() {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            startActivity(fallback)
        }
    }

    private fun isAccessibilityServiceEnabled(context: Context, serviceClass: Class<*>): Boolean {
        val expectedComponentName = ComponentName(context, serviceClass)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServices)
        while (colonSplitter.hasNext()) {
            val componentNameString = colonSplitter.next()
            val enabledComponent = ComponentName.unflattenFromString(componentNameString)
            if (enabledComponent != null && enabledComponent == expectedComponentName) {
                return true
            }
        }
        return false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChildMainScreen(
    pairingInfo: PairingInfo?,
    isAdminActive: Boolean,
    isAccessibilityActive: Boolean,
    isVpnActive: Boolean,
    isBatteryOptIgnored: Boolean,
    onOpenParentAccess: () -> Unit,
    onRequestScanQr: () -> Unit,
    onRequestManualPair: () -> Unit,
    onRequestAdmin: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestVpn: () -> Unit,
    onRequestBatteryExempt: () -> Unit
) {
    val isPaired = pairingInfo?.isPaired == true
    val allShieldsActive = isAdminActive && isAccessibilityActive && isVpnActive

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (isPaired) "NetNest Safe Shield" else stringResource(R.string.child_setup_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onOpenParentAccess) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = stringResource(R.string.child_parent_settings_button),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isPaired) {
                // ==================== CHILD FRIENDLY MODE ====================
                // 1. Hero Reassurance Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (allShieldsActive)
                            Color(0xFFE8F5E9)
                        else
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (allShieldsActive) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.child_mode_hero_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (allShieldsActive) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = "Hi ${pairingInfo.childName}! ${stringResource(R.string.child_mode_hero_subtitle)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (allShieldsActive) Color(0xFF047857) else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // 2. Feature Reassurance Badges
                ReassuranceFeatureCard(
                    iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check,
                    iconTint = Color(0xFF10B981),
                    title = stringResource(R.string.child_mode_rule_web_title),
                    description = stringResource(R.string.child_mode_rule_web_desc)
                )

                ReassuranceFeatureCard(
                    iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_schedule,
                    iconTint = Color(0xFF3B82F6),
                    title = stringResource(R.string.child_mode_rule_bedtime_title),
                    description = stringResource(R.string.child_mode_rule_bedtime_desc)
                )

                ReassuranceFeatureCard(
                    iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_device_phone,
                    iconTint = Color(0xFF8B5CF6),
                    title = stringResource(R.string.child_mode_rule_vpn_title),
                    description = stringResource(R.string.child_mode_rule_vpn_desc)
                )

                // 3. Subtle parent alert banner if any shield dropped
                if (!allShieldsActive) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_warning),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Parent action needed: One or more shields require setup. Tap the lock icon above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

            } else {
                // ==================== FIRST RUN / SETUP MODE ====================
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_camera),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.child_pairing_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = stringResource(R.string.child_pairing_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        Button(
                            onClick = onRequestScanQr,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_camera),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.child_pairing_scan_button))
                        }

                        OutlinedButton(
                            onClick = onRequestManualPair,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(R.string.child_pairing_manual_button))
                        }
                    }
                }

                Text(
                    text = "Required Shields",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                ShieldSetupCard(
                    title = stringResource(R.string.perm_device_admin_title),
                    description = stringResource(R.string.perm_device_admin_desc),
                    isActive = isAdminActive,
                    actionLabel = if (isAdminActive) "Enabled" else "Enable Admin",
                    onAction = onRequestAdmin
                )

                ShieldSetupCard(
                    title = stringResource(R.string.perm_accessibility_title),
                    description = stringResource(R.string.perm_accessibility_desc),
                    isActive = isAccessibilityActive,
                    actionLabel = if (isAccessibilityActive) "Guarding" else "Open Settings",
                    onAction = onRequestAccessibility
                )

                ShieldSetupCard(
                    title = stringResource(R.string.perm_vpn_title),
                    description = stringResource(R.string.perm_vpn_desc),
                    isActive = isVpnActive,
                    actionLabel = if (isVpnActive) "Active" else "Start Shield",
                    onAction = onRequestVpn
                )

                ShieldSetupCard(
                    title = stringResource(R.string.child_battery_opt_title),
                    description = stringResource(R.string.child_battery_opt_desc),
                    isActive = isBatteryOptIgnored,
                    actionLabel = if (isBatteryOptIgnored) stringResource(R.string.child_battery_opt_active) else stringResource(R.string.child_battery_opt_button),
                    onAction = onRequestBatteryExempt
                )
            }
        }
    }
}

@Composable
private fun ReassuranceFeatureCard(
    iconRes: Int,
    iconTint: Color,
    title: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = iconTint.copy(alpha = 0.15f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentSettingsBottomSheet(
    isAdminActive: Boolean,
    isAccessibilityActive: Boolean,
    isVpnActive: Boolean,
    isBatteryOptIgnored: Boolean,
    onRequestAdmin: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestVpn: () -> Unit,
    onRequestBatteryExempt: () -> Unit,
    onChangePinClick: () -> Unit,
    onRepairClick: () -> Unit,
    onUnpairClick: () -> Unit,
    onDismiss: () -> Unit
) {
    NetNestModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.child_parent_settings_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.child_parent_settings_sheet_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Tamper Protection Status",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            ShieldSetupCard(
                title = stringResource(R.string.perm_device_admin_title),
                description = stringResource(R.string.perm_device_admin_desc),
                isActive = isAdminActive,
                actionLabel = if (isAdminActive) "Enabled" else "Enable Admin",
                onAction = onRequestAdmin
            )

            ShieldSetupCard(
                title = stringResource(R.string.perm_accessibility_title),
                description = stringResource(R.string.perm_accessibility_desc),
                isActive = isAccessibilityActive,
                actionLabel = if (isAccessibilityActive) "Guarding" else "Open Settings",
                onAction = onRequestAccessibility
            )

            ShieldSetupCard(
                title = stringResource(R.string.perm_vpn_title),
                description = stringResource(R.string.perm_vpn_desc),
                isActive = isVpnActive,
                actionLabel = if (isVpnActive) "Active" else "Start Shield",
                onAction = onRequestVpn
            )

            ShieldSetupCard(
                title = stringResource(R.string.child_battery_opt_title),
                description = stringResource(R.string.child_battery_opt_desc),
                isActive = isBatteryOptIgnored,
                actionLabel = if (isBatteryOptIgnored) stringResource(R.string.child_battery_opt_active) else stringResource(R.string.child_battery_opt_button),
                onAction = onRequestBatteryExempt
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Action Buttons
            FilledTonalButton(
                onClick = onChangePinClick,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.child_change_pin_button), fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onRepairClick,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_camera), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Re-pair NetNest Kids (Scan QR)", fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = onUnpairClick,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Text(stringResource(R.string.child_pairing_unpair_button), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ShieldSetupCard(
    title: String,
    description: String,
    isActive: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isActive) Icons.Default.Check else Icons.Default.Close,
                        contentDescription = null,
                        tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onAction,
                enabled = !isActive,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    disabledContentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ParentPinVerificationDialog(
    onDismiss: () -> Unit,
    onPinVerified: () -> Unit,
    verifyPin: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.pin_challenge_title), fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.pin_challenge_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 4) {
                            pin = it.filter { ch -> ch.isDigit() }
                            errorMessage = null
                        }
                    },
                    label = { Text("4-Digit Parent PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = errorMessage != null,
                    supportingText = {
                        if (errorMessage != null) {
                            Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (verifyPin(pin)) {
                        onPinVerified()
                    } else {
                        errorMessage = "Incorrect PIN. Please try again."
                    }
                },
                enabled = pin.length == 4
            ) {
                Text(stringResource(R.string.pin_button_unlock))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.pin_button_cancel))
            }
        }
    )
}

@Composable
fun ChangePinDialog(
    onDismiss: () -> Unit,
    onChangePin: (currentPin: String, newPin: String) -> Boolean
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.child_change_pin_dialog_title), fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = {
                        if (it.length <= 4) {
                            currentPin = it.filter { ch -> ch.isDigit() }
                            errorMessage = null
                        }
                    },
                    label = { Text(stringResource(R.string.child_change_pin_current_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = {
                        if (it.length <= 4) {
                            newPin = it.filter { ch -> ch.isDigit() }
                            errorMessage = null
                        }
                    },
                    label = { Text(stringResource(R.string.child_change_pin_new_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        if (it.length <= 4) {
                            confirmPin = it.filter { ch -> ch.isDigit() }
                            errorMessage = null
                        }
                    },
                    label = { Text(stringResource(R.string.child_change_pin_confirm_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = errorMessage != null,
                    supportingText = {
                        if (errorMessage != null) {
                            Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newPin != confirmPin) {
                        errorMessage = "New PIN and confirmation do not match"
                        return@Button
                    }
                    if (newPin.length != 4) {
                        errorMessage = "New PIN must be 4 digits"
                        return@Button
                    }
                    val ok = onChangePin(currentPin, newPin)
                    if (!ok) {
                        errorMessage = "Current PIN is incorrect"
                    }
                },
                enabled = currentPin.length == 4 && newPin.length == 4 && confirmPin.length == 4
            ) {
                Text(stringResource(R.string.child_change_pin_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.pin_button_cancel))
            }
        }
    )
}

@Composable
fun ManualPairingDialog(
    currentBoxIp: String,
    onDismiss: () -> Unit,
    onPairConfirmed: (boxIp: String, profileId: Int, name: String, pin: String) -> Unit
) {
    var boxIp by remember { mutableStateOf(currentBoxIp) }
    var profileIdText by remember { mutableStateOf("1") }
    var childName by remember { mutableStateOf("Child Device") }
    var pin by remember { mutableStateOf("1234") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.child_pairing_manual_dialog_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = boxIp,
                    onValueChange = { boxIp = it },
                    label = { Text(stringResource(R.string.child_pairing_manual_ip_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = profileIdText,
                    onValueChange = { profileIdText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(stringResource(R.string.child_pairing_manual_profile_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = childName,
                    onValueChange = { childName = it },
                    label = { Text(stringResource(R.string.child_pairing_manual_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4) pin = it.filter { ch -> ch.isDigit() } },
                    label = { Text(stringResource(R.string.child_pairing_manual_pin_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pId = profileIdText.toIntOrNull() ?: 1
                    onPairConfirmed(boxIp, pId, childName, pin)
                },
                enabled = boxIp.isNotBlank() && pin.length >= 4
            ) {
                Text(stringResource(R.string.child_pairing_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.pin_button_cancel))
            }
        }
    )
}
