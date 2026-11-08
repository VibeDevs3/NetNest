package com.vibedevs3.netnest.kids.ui

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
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
    private var pairingInfo by mutableStateOf<PairingInfo?>(null)
    private var showManualPairingDialog by mutableStateOf(false)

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
        pairingInfo = kidsPairingManager.getPairingInfo()

        setContent {
            MaterialTheme {
                ChildMainScreen(
                    pairingInfo = pairingInfo,
                    isAdminActive = isAdminActive,
                    isAccessibilityActive = isAccessibilityActive,
                    isVpnActive = isVpnActive,
                    onRequestScanQr = { startQrScan() },
                    onRequestManualPair = { showManualPairingDialog = true },
                    onUnpair = { handleUnpair() },
                    onRequestAdmin = { requestDeviceAdmin() },
                    onRequestAccessibility = { requestAccessibility() },
                    onRequestVpn = { requestVpn() },
                    onOpenPinChallenge = {
                        val intent = Intent(this, PinChallengeActivity::class.java)
                        startActivity(intent)
                    }
                )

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
                pairingInfo = kidsPairingManager.getPairingInfo()
                Toast.makeText(this, "Paired for ${parsed.childName}", Toast.LENGTH_SHORT).show()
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
                            pairingInfo = kidsPairingManager.getPairingInfo()
                            Toast.makeText(this, "Paired successfully for ${parsed.childName}", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(this, "Unrecognized NetNest QR Code", Toast.LENGTH_LONG).show()
                        }
                    }
                }
                .addOnFailureListener {
                    // Fallback to manual entry if Google Play Services scanner unavailable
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
        pairingInfo = kidsPairingManager.getPairingInfo()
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
    onRequestScanQr: () -> Unit,
    onRequestManualPair: () -> Unit,
    onUnpair: () -> Unit,
    onRequestAdmin: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestVpn: () -> Unit,
    onOpenPinChallenge: () -> Unit
) {
    val isPaired = pairingInfo?.isPaired == true
    val allShieldsActive = isAdminActive && isAccessibilityActive && isVpnActive

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.child_setup_title),
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Pairing State Card
            if (!isPaired) {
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
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF10B981).copy(alpha = 0.12f)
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
                            color = Color(0xFF10B981),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.child_pairing_status_linked, pairingInfo.childName),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF047857)
                            )
                            Text(
                                text = stringResource(R.string.child_pairing_box_info, pairingInfo.boxIp, pairingInfo.profileId),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF065F46)
                            )
                        }
                        TextButton(onClick = onUnpair) {
                            Text(
                                text = stringResource(R.string.child_pairing_unpair_button),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            // Section 2: Overall Shield Status Hero Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (allShieldsActive)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (allShieldsActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(
                                    if (allShieldsActive) com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check
                                    else com.vibedevs3.netnest.core.ui.R.drawable.ic_warning
                                ),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = if (allShieldsActive)
                                stringResource(R.string.child_status_protected)
                            else
                                stringResource(R.string.child_status_unprotected),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (allShieldsActive)
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (allShieldsActive)
                                "This phone is protected against DNS bypass and uninstallation."
                            else
                                "Activate the 3 permissions below to lock protection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (allShieldsActive)
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            else
                                MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Text(
                text = "Required Shields",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Permission 1: Anti-Uninstall Device Admin
            ShieldSetupCard(
                title = stringResource(R.string.perm_device_admin_title),
                description = stringResource(R.string.perm_device_admin_desc),
                isActive = isAdminActive,
                actionLabel = if (isAdminActive) "Enabled" else "Enable Admin",
                onAction = onRequestAdmin
            )

            // Permission 2: Settings Guardian Accessibility Service
            ShieldSetupCard(
                title = stringResource(R.string.perm_accessibility_title),
                description = stringResource(R.string.perm_accessibility_desc),
                isActive = isAccessibilityActive,
                actionLabel = if (isAccessibilityActive) "Guarding" else "Open Settings",
                onAction = onRequestAccessibility
            )

            // Permission 3: Everywhere Shield VPN
            ShieldSetupCard(
                title = stringResource(R.string.perm_vpn_title),
                description = stringResource(R.string.perm_vpn_desc),
                isActive = isVpnActive,
                actionLabel = if (isVpnActive) "Active" else "Start Shield",
                onAction = onRequestVpn
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Parent PIN Session Unlock Button
            OutlinedButton(
                onClick = onOpenPinChallenge,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Parent Unlock Settings (PIN)")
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
