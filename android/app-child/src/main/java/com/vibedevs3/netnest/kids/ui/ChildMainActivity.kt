package com.vibedevs3.netnest.kids.ui

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.vibedevs3.netnest.kids.ui.components.CommercialPinEntryView
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.kids.R
import com.vibedevs3.netnest.kids.pairing.KidsPairingManager
import com.vibedevs3.netnest.kids.pairing.PairingInfo
import com.vibedevs3.netnest.kids.pairing.PairingVerificationResult
import com.vibedevs3.netnest.kids.pairing.PairingVerificationService
import com.vibedevs3.netnest.kids.security.NetNestAccessibilityService
import com.vibedevs3.netnest.kids.security.NetNestAdminReceiver
import com.vibedevs3.netnest.kids.security.PinSessionManager
import com.vibedevs3.netnest.kids.ui.components.PinPadBottomSheet
import com.vibedevs3.netnest.kids.ui.components.ShieldStatusCard
import com.vibedevs3.netnest.kids.vpn.NetNestVpnService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ChildFlowState {
    UNPAIRED,
    PERMISSIONS_WIZARD,
    CHILD_MODE
}

/**
 * Clean vertical scrollbar modifier adhering to user specification.
 * Draws a subtle floating scrollbar on the right edge of scrollable columns.
 */
fun Modifier.drawVerticalScrollbar(
    scrollState: ScrollState,
    color: Color = Color.Gray.copy(alpha = 0.4f)
): Modifier = drawWithContent {
    drawContent()
    if (scrollState.maxValue > 0) {
        val viewHeight = this.size.height
        val totalHeight = (scrollState.maxValue + viewHeight).toFloat()
        val scrollbarHeight = (viewHeight * (viewHeight / totalHeight)).coerceAtLeast(28.dp.toPx())
        val scrollProgress = scrollState.value.toFloat() / scrollState.maxValue.toFloat()
        val scrollbarOffsetY = scrollProgress * (viewHeight - scrollbarHeight)

        drawRoundRect(
            color = color,
            topLeft = Offset(this.size.width - 6.dp.toPx(), scrollbarOffsetY),
            size = Size(4.dp.toPx(), scrollbarHeight),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
    }
}

@AndroidEntryPoint
class ChildMainActivity : ComponentActivity() {

    @Inject
    lateinit var pinSessionManager: PinSessionManager

    @Inject
    lateinit var kidsPairingManager: KidsPairingManager

    @Inject
    lateinit var pairingVerificationService: PairingVerificationService

    private var isAdminActive by mutableStateOf(false)
    private var isAccessibilityActive by mutableStateOf(false)
    private var isVpnActive by mutableStateOf(false)
    private var isBatteryOptIgnored by mutableStateOf(false)
    private var pairingInfo by mutableStateOf<PairingInfo?>(null)

    private var isVerifyingPairing by mutableStateOf(false)
    private var pairingErrorMessage by mutableStateOf<String?>(null)

    private var showParentSettingsSheet by mutableStateOf(false)
    private var showPinPadSheet by mutableStateOf(false)
    private var showChangePinDialog by mutableStateOf(false)
    private var showUnpairConfirmDialog by mutableStateOf(false)
    private var showHandoffDialog by mutableStateOf(false)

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

    private val pinChangeReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.vibedevs3.netnest.ACTION_COMPANION_PIN_CHANGED") {
                val newPin = intent.getStringExtra("newPin")
                if (!newPin.isNullOrBlank() && newPin.length == 4 && newPin.all { it.isDigit() }) {
                    pinSessionManager.setPin(newPin)
                    refreshStatuses()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            androidx.core.content.ContextCompat.registerReceiver(
                this,
                pinChangeReceiver,
                android.content.IntentFilter("com.vibedevs3.netnest.ACTION_COMPANION_PIN_CHANGED"),
                androidx.core.content.ContextCompat.RECEIVER_EXPORTED
            )
        } catch (_: Exception) {}
        handlePairingIntent(intent)
        refreshStatuses()

        if (kidsPairingManager.isPaired()) {
            try {
                val pairIntent = Intent("com.vibedevs3.netnest.ACTION_COMPANION_PAIRED").apply {
                    putExtra("profileId", kidsPairingManager.getPairingInfo().profileId)
                    putExtra("pin", pinSessionManager.getStoredPin())
                    putExtra("deviceName", android.os.Build.MODEL)
                    setPackage("com.vibedevs3.netnest")
                }
                sendBroadcast(pairIntent)
            } catch (_: Exception) {}
        }

        setContent {
            MaterialTheme {
                val flowState = when {
                    pairingInfo == null || !pairingInfo!!.isPaired -> ChildFlowState.UNPAIRED
                    !pairingInfo!!.isSetupComplete -> ChildFlowState.PERMISSIONS_WIZARD
                    else -> ChildFlowState.CHILD_MODE
                }

                ChildMainScreen(
                    flowState = flowState,
                    pairingInfo = pairingInfo,
                    isAdminActive = isAdminActive,
                    isAccessibilityActive = isAccessibilityActive,
                    isVpnActive = isVpnActive,
                    isBatteryOptIgnored = isBatteryOptIgnored,
                    isVerifyingPairing = isVerifyingPairing,
                    pairingErrorMessage = pairingErrorMessage,
                    onClearPairingError = { pairingErrorMessage = null },
                    onVerifyPin = { pin, boxIp ->
                        verifyAndCommitPairing(
                            boxIp = boxIp,
                            profileId = 1,
                            name = "Child Device",
                            pin = pin
                        )
                    },
                    onOpenParentAccess = {
                        if (pinSessionManager.isSessionUnlocked()) {
                            showParentSettingsSheet = true
                        } else {
                            showPinPadSheet = true
                        }
                    },
                    onRequestAdmin = { requestDeviceAdmin() },
                    onRequestAccessibility = { requestAccessibility() },
                    onRequestVpn = { requestVpn() },
                    onRequestBatteryExempt = { requestIgnoreBatteryOptimizations() },
                    onCompleteSetup = { showHandoffDialog = true },
                    onRequestUnpair = { showUnpairConfirmDialog = true }
                )

                // Handoff & Setup Completion Celebration Dialog
                if (showHandoffDialog) {
                    AlertDialog(
                        onDismissRequest = { /* Force action */ },
                        shape = RoundedCornerShape(28.dp),
                        icon = {
                            val checkIconShape = CircleShape
                            Surface(
                                shape = checkIconShape,
                                color = Color(0xFF10B981),
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(checkIconShape)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                        },
                        title = {
                            Text(
                                text = stringResource(
                                    R.string.child_handoff_title,
                                    pairingInfo?.childName ?: "Child"
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(
                                    R.string.child_handoff_desc,
                                    pairingInfo?.childName ?: "your child"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        confirmButton = {
                            val handoffBtnShape = RoundedCornerShape(percent = 50)
                            Button(
                                onClick = {
                                    kidsPairingManager.setSetupComplete(true)
                                    showHandoffDialog = false
                                    refreshStatuses()
                                    Toast.makeText(
                                        this,
                                        "Protection locked for ${pairingInfo?.childName}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(handoffBtnShape),
                                shape = handoffBtnShape,
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                            ) {
                                Text(
                                    text = stringResource(R.string.child_handoff_button),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )
                }

                // Dedicated 4-Dot Numeric PIN Pad Bottom Sheet
                if (showPinPadSheet) {
                    PinPadBottomSheet(
                        onDismiss = { showPinPadSheet = false },
                        onPinVerified = {
                            pinSessionManager.unlockSession()
                            showPinPadSheet = false
                            showParentSettingsSheet = true
                        },
                        verifyPin = { pin -> pinSessionManager.verifyPin(pin) }
                    )
                }

                // Parent Security Controls Bottom Sheet with FIXED Header & FIXED Footer
                if (showParentSettingsSheet) {
                    ParentSettingsBottomSheet(
                        pairingInfo = pairingInfo,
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
                            handleUnpair()
                        },
                        onUnpairClick = { showUnpairConfirmDialog = true },
                        onDismiss = { showParentSettingsSheet = false }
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
                                try {
                                    val pinIntent = Intent("com.vibedevs3.netnest.ACTION_COMPANION_PIN_CHANGED").apply {
                                        putExtra("profileId", pairingInfo?.profileId ?: 0)
                                        putExtra("newPin", newPin)
                                        setPackage("com.vibedevs3.netnest")
                                    }
                                    sendBroadcast(pinIntent)
                                } catch (_: Exception) {}
                                Toast.makeText(
                                    this,
                                    getString(R.string.child_change_pin_success),
                                    Toast.LENGTH_SHORT
                                ).show()
                                true
                            } else {
                                Toast.makeText(
                                    this,
                                    result.exceptionOrNull()?.message ?: "Failed to update PIN",
                                    Toast.LENGTH_SHORT
                                ).show()
                                false
                            }
                        }
                    )
                }

                // Unpair Confirmation Dialog
                if (showUnpairConfirmDialog) {
                    AlertDialog(
                        onDismissRequest = { showUnpairConfirmDialog = false },
                        shape = RoundedCornerShape(24.dp),
                        title = {
                            Text(
                                stringResource(R.string.child_unpair_confirm_title),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = { Text(stringResource(R.string.child_unpair_confirm_desc)) },
                        confirmButton = {
                            val confirmUnpairShape = RoundedCornerShape(50)
                            Button(
                                onClick = {
                                    showUnpairConfirmDialog = false
                                    showParentSettingsSheet = false
                                    handleUnpair()
                                },
                                shape = confirmUnpairShape,
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.clip(confirmUnpairShape)
                            ) {
                                Text(
                                    stringResource(R.string.child_unpair_confirm_button),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        dismissButton = {
                            val cancelUnpairShape = RoundedCornerShape(50)
                            TextButton(
                                onClick = { showUnpairConfirmDialog = false },
                                shape = cancelUnpairShape,
                                modifier = Modifier.clip(cancelUnpairShape)
                            ) {
                                Text(stringResource(R.string.pin_button_cancel))
                            }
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

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(pinChangeReceiver)
        } catch (_: Exception) {}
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
                verifyAndCommitPairing(
                    boxIp = parsed.boxIp,
                    profileId = parsed.profileId,
                    name = parsed.childName,
                    pin = parsed.parentPin
                )
            }
        }
    }

    private fun verifyAndCommitPairing(
        boxIp: String,
        profileId: Int = 1,
        name: String = "Child Device",
        pin: String
    ) {
        isVerifyingPairing = true
        pairingErrorMessage = null

        lifecycleScope.launch {
            val result = pairingVerificationService.verifyAndPair(
                boxIp = boxIp,
                profileId = profileId,
                childName = name,
                parentPin = pin
            )
            isVerifyingPairing = false

            when (result) {
                is PairingVerificationResult.Success -> {
                    refreshStatuses()
                    try {
                        val broadcastIntent = Intent("com.vibedevs3.netnest.ACTION_COMPANION_PAIRED").apply {
                            putExtra("profileId", profileId)
                            setPackage("com.vibedevs3.netnest")
                        }
                        sendBroadcast(broadcastIntent)
                    } catch (_: Exception) {}
                    Toast.makeText(
                        this@ChildMainActivity,
                        "Verified & Linked for ${result.info.childName}!",
                        Toast.LENGTH_LONG
                    ).show()
                }

                is PairingVerificationResult.BoxUnreachable -> {
                    pairingErrorMessage = result.message
                }

                is PairingVerificationResult.InvalidCode -> {
                    pairingErrorMessage = result.message
                }

                is PairingVerificationResult.RateLimited -> {
                    pairingErrorMessage = getString(R.string.child_pairing_rate_limit_desc, result.remainingSeconds)
                }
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

    private fun handleUnpair() {
        val pairing = kidsPairingManager.getPairingInfo()
        if (pairing.isSetupComplete && !pinSessionManager.isSessionUnlocked()) {
            Toast.makeText(this, "Unlock with Parent PIN first", Toast.LENGTH_SHORT).show()
            showPinPadSheet = true
            return
        }

        try {
            val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val adminComponent = ComponentName(this, NetNestAdminReceiver::class.java)
            if (dpm.isAdminActive(adminComponent)) {
                dpm.removeActiveAdmin(adminComponent)
            }
        } catch (e: Exception) {
            Log.e("ChildMainActivity", "Failed to remove active device admin", e)
        }

        try {
            NetNestVpnService.stop(this)
        } catch (_: Exception) {}

        kidsPairingManager.clearPairing()
        try {
            val unpairIntent = Intent("com.vibedevs3.netnest.ACTION_COMPANION_UNPAIRED").apply {
                putExtra("profileId", pairing.profileId)
                setPackage("com.vibedevs3.netnest")
            }
            sendBroadcast(unpairIntent)
        } catch (_: Exception) {}
        refreshStatuses()
        Toast.makeText(this, "Device unpaired & protection removed", Toast.LENGTH_SHORT).show()

        try {
            val uninstallIntent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$packageName")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(uninstallIntent)
        } catch (e: Exception) {
            Log.e("ChildMainActivity", "Failed to launch uninstall intent", e)
        }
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
    flowState: ChildFlowState,
    pairingInfo: PairingInfo?,
    isAdminActive: Boolean,
    isAccessibilityActive: Boolean,
    isVpnActive: Boolean,
    isBatteryOptIgnored: Boolean,
    isVerifyingPairing: Boolean = false,
    pairingErrorMessage: String? = null,
    onClearPairingError: () -> Unit = {},
    onVerifyPin: (pin: String, boxIp: String) -> Unit = { _, _ -> },
    onOpenParentAccess: () -> Unit,
    onRequestAdmin: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestVpn: () -> Unit,
    onRequestBatteryExempt: () -> Unit,
    onCompleteSetup: () -> Unit,
    onRequestUnpair: () -> Unit
) {
    val topBarTitle = when (flowState) {
        ChildFlowState.UNPAIRED -> "NetNest Kids Guardian"
        ChildFlowState.PERMISSIONS_WIZARD -> "Device Protection Setup"
        ChildFlowState.CHILD_MODE -> "NetNest Safe Shield"
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = topBarTitle,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (flowState) {
                ChildFlowState.UNPAIRED -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawVerticalScrollbar(rememberScrollState())
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CommercialPinEntryView(
                            isVerifying = isVerifyingPairing,
                            errorMessage = pairingErrorMessage,
                            onClearError = onClearPairingError,
                            onVerifyPin = onVerifyPin,
                            defaultBoxIp = pairingInfo?.boxIp ?: KidsPairingManager.DEFAULT_BOX_IP
                        )
                    }
                }

                ChildFlowState.PERMISSIONS_WIZARD -> {
                    CommercialStepperView(
                        childName = pairingInfo?.childName ?: "Child Device",
                        isAdminActive = isAdminActive,
                        isAccessibilityActive = isAccessibilityActive,
                        isVpnActive = isVpnActive,
                        isBatteryOptIgnored = isBatteryOptIgnored,
                        onRequestAdmin = onRequestAdmin,
                        onRequestAccessibility = onRequestAccessibility,
                        onRequestVpn = onRequestVpn,
                        onRequestBatteryExempt = onRequestBatteryExempt,
                        onCompleteSetup = onCompleteSetup,
                        onRequestUnpair = onRequestUnpair
                    )
                }

                ChildFlowState.CHILD_MODE -> {
                    CommercialChildProtectedView(
                        childName = pairingInfo?.childName ?: "Child Device",
                        isAdminActive = isAdminActive,
                        isAccessibilityActive = isAccessibilityActive,
                        isVpnActive = isVpnActive,
                        onOpenParentAccess = onOpenParentAccess
                    )
                }
            }
        }
    }
}

/**
 * Screen 2: Commercial Stepper View
 * Visual progress bar + numbered steps with immediate green checkmarks.
 * Anchored Fixed Footer for action buttons.
 */
@Composable
private fun CommercialStepperView(
    childName: String,
    isAdminActive: Boolean,
    isAccessibilityActive: Boolean,
    isVpnActive: Boolean,
    isBatteryOptIgnored: Boolean,
    onRequestAdmin: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestVpn: () -> Unit,
    onRequestBatteryExempt: () -> Unit,
    onCompleteSetup: () -> Unit,
    onRequestUnpair: () -> Unit
) {
    val scrollState = rememberScrollState()
    val activeCount = listOf(isAdminActive, isAccessibilityActive, isVpnActive, isBatteryOptIgnored).count { it }
    val progressFloat by animateFloatAsState(targetValue = activeCount / 4f, label = "progress")
    val allCriticalActive = isAdminActive && isAccessibilityActive && isVpnActive

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // ==================== SCROLLABLE BODY WITH SCROLLBAR ====================
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .drawVerticalScrollbar(scrollState)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Progress Guidance Card
            val guidanceCardShape = RoundedCornerShape(24.dp)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(guidanceCardShape),
                shape = guidanceCardShape,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Setting Up Protection",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )

                        val statusPillShape = RoundedCornerShape(50)
                        Surface(
                            shape = statusPillShape,
                            color = if (allCriticalActive) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            modifier = Modifier.clip(statusPillShape)
                        ) {
                            Text(
                                text = "$activeCount of 4 Ready",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (allCriticalActive) Color(0xFF047857) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progressFloat },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (allCriticalActive) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Text(
                        text = "Turn on each Android shield below so NetNest can keep $childName safe and prevent uninstallation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }

            Text(
                text = "Required Protection Steps",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Shield 1: Admin
            ShieldStatusCard(
                title = "1. Anti-Uninstall Shield",
                description = "Prevents $childName from uninstalling NetNest without Parent PIN.",
                isActive = isAdminActive,
                actionLabel = "Enable Shield",
                activeLabel = "Protected",
                onAction = onRequestAdmin
            )

            // Shield 2: Accessibility
            ShieldStatusCard(
                title = "2. Settings Guardian",
                description = "Prevents tampering with Safe DNS, VPN, or clearing app data.",
                isActive = isAccessibilityActive,
                actionLabel = "Enable Guardian",
                activeLabel = "Guarding",
                onAction = onRequestAccessibility
            )

            // Shield 3: VPN
            ShieldStatusCard(
                title = "3. Everywhere DNS Shield",
                description = "Filters web content and enforces bedtime across Wi-Fi and mobile data.",
                isActive = isVpnActive,
                actionLabel = "Start DNS Shield",
                activeLabel = "Active",
                onAction = onRequestVpn
            )

            // Shield 4: Battery Keep-Alive
            ShieldStatusCard(
                title = "4. Background Keep-Alive",
                description = "Keeps NetNest running 24/7 without being put to sleep by Android.",
                isActive = isBatteryOptIgnored,
                actionLabel = "Allow Background",
                activeLabel = "Always Active",
                onAction = onRequestBatteryExempt
            )

            Spacer(modifier = Modifier.height(4.dp))
        }

        // ==================== FIXED FOOTER FOR ACTION BUTTONS ====================
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                if (allCriticalActive) {
                    val completeBtnShape = RoundedCornerShape(percent = 50)
                    Button(
                        onClick = onCompleteSetup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(completeBtnShape),
                        shape = completeBtnShape,
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Complete Setup & Lock $childName's Phone ➔",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                } else {
                    val warnHelperShape = RoundedCornerShape(20.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(warnHelperShape),
                        shape = warnHelperShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Please turn on the required shields above to complete setup.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                val cancelBtnShape = RoundedCornerShape(50)
                TextButton(
                    onClick = onRequestUnpair,
                    shape = cancelBtnShape,
                    modifier = Modifier.clip(cancelBtnShape)
                ) {
                    Text(
                        text = "Cancel & Unpair Device",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightBenefitRow(
    iconRes: Int,
    iconTint: Color,
    title: String,
    subtitle: String
) {
    val rowShape = RoundedCornerShape(18.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape),
        shape = rowShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val iconBadgeShape = CircleShape
            Surface(
                shape = iconBadgeShape,
                color = iconTint.copy(alpha = 0.15f),
                modifier = Modifier
                    .size(40.dp)
                    .clip(iconBadgeShape)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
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
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Screen 3: Reassuring Child Protected Mode (Active once setup is locked)
 * Warm, reassuring, friendly, non-threatening for the child.
 * With Parent Controls button placed firmly at the bottom footer.
 */
@Composable
private fun CommercialChildProtectedView(
    childName: String,
    isAdminActive: Boolean,
    isAccessibilityActive: Boolean,
    isVpnActive: Boolean,
    onOpenParentAccess: () -> Unit
) {
    val scrollState = rememberScrollState()
    val allCriticalActive = isAdminActive && isAccessibilityActive && isVpnActive

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // ==================== SCROLLABLE REASSURANCE BODY ====================
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .drawVerticalScrollbar(scrollState)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Reassurance Card with Dual Glow Rings
            val heroCardShape = RoundedCornerShape(28.dp)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroCardShape),
                shape = heroCardShape,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (allCriticalActive)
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
                    val outerGlowShape = CircleShape
                    Surface(
                        shape = outerGlowShape,
                        color = if (allCriticalActive) Color(0xFF10B981).copy(alpha = 0.2f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        modifier = Modifier
                            .size(88.dp)
                            .clip(outerGlowShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val innerGlowShape = CircleShape
                            Surface(
                                shape = innerGlowShape,
                                color = if (allCriticalActive) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(innerGlowShape)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "You're Protected!",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (allCriticalActive) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Hi $childName! NetNest Safe Shield is active and keeping your device safe.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (allCriticalActive) Color(0xFF047857) else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 3 Reassurance Badges
            HighlightBenefitRow(
                iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check,
                iconTint = Color(0xFF10B981),
                title = "Safe Web Browsing",
                subtitle = "Harmful, adult, and scam websites are blocked automatically."
            )

            HighlightBenefitRow(
                iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_schedule,
                iconTint = Color(0xFF3B82F6),
                title = "Bedtime & Routine In Sync",
                subtitle = "Scheduled downtime rules are active."
            )

            HighlightBenefitRow(
                iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_device_phone,
                iconTint = Color(0xFF8B5CF6),
                title = "Everywhere Shield",
                subtitle = "Protected across home Wi-Fi and mobile 4G/5G data."
            )

            // Tamper Alert Card: Shown ONLY if a shield was dropped after setup
            if (!allCriticalActive) {
                val alertCardShape = RoundedCornerShape(20.dp)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(alertCardShape),
                    shape = alertCardShape,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "One or more shields were disabled. Tap to restore protection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val unlockBtnShape = RoundedCornerShape(50)
                        FilledTonalButton(
                            onClick = onOpenParentAccess,
                            shape = unlockBtnShape,
                            elevation = ButtonDefaults.filledTonalButtonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .clip(unlockBtnShape)
                        ) {
                            Text(
                                text = "Unlock & Fix",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        // ==================== FIXED BOTTOM BAR: PARENT CONTROLS BUTTON ====================
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val parentPillShape = RoundedCornerShape(percent = 50)
                FilledTonalButton(
                    onClick = onOpenParentAccess,
                    shape = parentPillShape,
                    elevation = ButtonDefaults.filledTonalButtonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(parentPillShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.child_parent_controls_pill),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Parent Controls Bottom Sheet with:
 * - FIXED Header (Title & Linked Device Badge)
 * - SCROLLABLE Middle Body with Scrollbar Indicator
 * - FIXED Footer (Close & Unpair Buttons)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentSettingsBottomSheet(
    pairingInfo: PairingInfo?,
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
    val scrollState = rememberScrollState()

    NetNestModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            // ==================== FIXED HEADER ====================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.child_parent_settings_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.child_sheet_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // ==================== SCROLLABLE BODY WITH SCROLLBAR ====================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .drawVerticalScrollbar(scrollState)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (pairingInfo != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val linkedBadgeShape = RoundedCornerShape(50)
                        Surface(
                            shape = linkedBadgeShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier
                                .height(30.dp)
                                .clip(linkedBadgeShape)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Linked: ${pairingInfo.childName} · NetNest Box",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                ShieldStatusCard(
                    title = "1. Anti-Uninstall Shield",
                    description = "Prevents NetNest from being uninstalled from device settings.",
                    isActive = isAdminActive,
                    actionLabel = "Enable Admin",
                    activeLabel = "Protected",
                    onAction = onRequestAdmin
                )

                ShieldStatusCard(
                    title = "2. Settings Guardian",
                    description = "Prevents tampering with Safe DNS or VPN profiles.",
                    isActive = isAccessibilityActive,
                    actionLabel = "Open Settings",
                    activeLabel = "Guarding",
                    onAction = onRequestAccessibility
                )

                ShieldStatusCard(
                    title = "3. Everywhere DNS Shield",
                    description = "Enforces DNS filtering across Wi-Fi and mobile data.",
                    isActive = isVpnActive,
                    actionLabel = "Start Shield",
                    activeLabel = "Active",
                    onAction = onRequestVpn
                )

                ShieldStatusCard(
                    title = "4. Background Keep-Alive",
                    description = "Allows continuous background operation without battery throttling.",
                    isActive = isBatteryOptIgnored,
                    actionLabel = "Allow Background",
                    activeLabel = "Always Active",
                    onAction = onRequestBatteryExempt
                )

                Spacer(modifier = Modifier.height(2.dp))

                val changePinBtnShape = RoundedCornerShape(percent = 50)
                FilledTonalButton(
                    onClick = onChangePinClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(changePinBtnShape),
                    shape = changePinBtnShape,
                    elevation = ButtonDefaults.filledTonalButtonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp)
                ) {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.child_change_pin_button), fontWeight = FontWeight.Bold)
                }

                val repairBtnShape = RoundedCornerShape(percent = 50)
                OutlinedButton(
                    onClick = onRepairClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(repairBtnShape),
                    shape = repairBtnShape
                ) {
                    Icon(
                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_device_phone),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Re-pair with 4-Digit Code", fontWeight = FontWeight.SemiBold)
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // ==================== FIXED FOOTER ====================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val closeBtnShape = RoundedCornerShape(percent = 50)
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(closeBtnShape),
                    shape = closeBtnShape
                ) {
                    Text(stringResource(R.string.child_sheet_close), fontWeight = FontWeight.SemiBold)
                }

                val sheetUnpairBtnShape = RoundedCornerShape(percent = 50)
                Button(
                    onClick = onUnpairClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(sheetUnpairBtnShape),
                    shape = sheetUnpairBtnShape,
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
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
        shape = RoundedCornerShape(24.dp),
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
                    shape = RoundedCornerShape(16.dp),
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
                    shape = RoundedCornerShape(16.dp),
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
                    shape = RoundedCornerShape(16.dp),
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
            val saveBtnShape = RoundedCornerShape(50)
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
                shape = saveBtnShape,
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                modifier = Modifier.clip(saveBtnShape),
                enabled = currentPin.length == 4 && newPin.length == 4 && confirmPin.length == 4
            ) {
                Text(stringResource(R.string.child_change_pin_save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            val cancelDialogBtnShape = RoundedCornerShape(50)
            TextButton(
                onClick = onDismiss,
                shape = cancelDialogBtnShape,
                modifier = Modifier.clip(cancelDialogBtnShape)
            ) {
                Text(stringResource(R.string.pin_button_cancel))
            }
        }
    )
}
