package com.vibedevs3.netnest.feature.profiles.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.feature.profiles.R
import com.vibedevs3.netnest.feature.profiles.model.CompanionPairingStep

/**
 * Material 3 Expressive Pair Companion Bottom Sheet.
 * Follows commercial parental control workflow:
 * 1. Parent creates a 4-digit passcode using on-screen numeric keypad.
 * 2. Sheet stays locked open with live waiting indicator while code is entered on child device.
 * 3. Shows device paired celebration upon successful handshake.
 * Flat surfaces, zero elevation/shadows, clipped boundaries, and zero technical IP/port clutter.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairCompanionBottomSheet(
    childName: String = "",
    pin: String = "",
    pairingStep: CompanionPairingStep = CompanionPairingStep.CREATE_PIN,
    isAdditionalDevice: Boolean = false,
    onPinChange: (String) -> Unit = {},
    onStartPairing: (String) -> Unit = {},
    onChangePin: () -> Unit = {},
    onCancelPairing: () -> Unit = {},
    onPairingSuccess: () -> Unit = {},
    pairUri: String = "",
    manualCode: String = "",
    onDismiss: () -> Unit
) {
    var localPin by remember(pin) { mutableStateOf(pin) }

    val cursorTransition = rememberInfiniteTransition(label = "cursor")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursorAlpha"
    )

    val scrollState = rememberScrollState()

    NetNestModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Dismiss button at top right
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopEnd
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AnimatedContent(
                targetState = pairingStep,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
                label = "pairingStepAnimation"
            ) { targetStep ->
                when (targetStep) {
                    CompanionPairingStep.CREATE_PIN -> {
                        CreatePinStepContent(
                            childName = childName,
                            pin = localPin,
                            cursorAlpha = cursorAlpha,
                            onDigitEntered = { digit ->
                                if (localPin.length < 4) {
                                    val next = localPin + digit
                                    localPin = next
                                    onPinChange(next)
                                }
                            },
                            onBackspace = {
                                if (localPin.isNotEmpty()) {
                                    val next = localPin.dropLast(1)
                                    localPin = next
                                    onPinChange(next)
                                }
                            },
                            onAutoGenerate = {
                                val generated = (1000..9999).random().toString()
                                localPin = generated
                                onPinChange(generated)
                            },
                            onStartPairing = {
                                if (localPin.length == 4) {
                                    onStartPairing(localPin)
                                }
                            },
                            onCancel = onDismiss
                        )
                    }

                    CompanionPairingStep.WAITING_FOR_CHILD -> {
                        WaitingForChildStepContent(
                            childName = childName,
                            pin = localPin.ifBlank { pin },
                            isAdditionalDevice = isAdditionalDevice,
                            onChangePin = onChangePin,
                            onCancelPairing = onCancelPairing,
                            onPairingSuccess = onPairingSuccess
                        )
                    }

                    CompanionPairingStep.PAIRED_SUCCESS -> {
                        PairedSuccessStepContent(
                            childName = childName,
                            onDone = onDismiss
                        )
                    }
                }
            }
        }
    }
}

/**
 * Step 1: Parent Creates 4-Digit Passcode using Tactile Keypad
 */
@Composable
private fun CreatePinStepContent(
    childName: String,
    pin: String,
    cursorAlpha: Float,
    onDigitEntered: (String) -> Unit,
    onBackspace: () -> Unit,
    onAutoGenerate: () -> Unit,
    onStartPairing: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Icon (Key / Shield)
        val iconShape = CircleShape
        Surface(
            shape = iconShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .size(60.dp)
                .clip(iconShape)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // Title & Description
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.child_profile_pair_create_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (childName.isNotBlank()) {
                    stringResource(R.string.child_profile_pair_create_desc, childName)
                } else {
                    stringResource(R.string.child_profile_pair_create_desc_generic)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
        }

        // 4-Digit Input Display Boxes
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until 4) {
                val digit = pin.getOrNull(i)?.toString()
                val isCurrent = i == pin.length
                val isFilled = digit != null
                val digitShape = RoundedCornerShape(20.dp)

                Surface(
                    shape = digitShape,
                    color = if (isFilled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(
                        width = if (isCurrent) 2.5.dp else 1.5.dp,
                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .size(width = 64.dp, height = 76.dp)
                        .clip(digitShape)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isFilled -> {
                                Text(
                                    text = digit!!,
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            isCurrent -> {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .alpha(cursorAlpha)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                            else -> {
                                Text(
                                    text = "–",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Auto-Generate Option
        val autoGenShape = RoundedCornerShape(percent = 50)
        TextButton(
            onClick = onAutoGenerate,
            shape = autoGenShape,
            modifier = Modifier.clip(autoGenShape)
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.child_profile_pair_generate_button),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Tactile Keypad
        TactileNumericKeypad(
            onDigitClick = onDigitEntered,
            onBackspace = onBackspace
        )

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val cancelBtnShape = RoundedCornerShape(percent = 50)
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(cancelBtnShape),
                shape = cancelBtnShape
            ) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            val startBtnShape = RoundedCornerShape(percent = 50)
            Button(
                onClick = onStartPairing,
                enabled = pin.length == 4,
                modifier = Modifier
                    .weight(1.4f)
                    .height(52.dp)
                    .clip(startBtnShape),
                shape = startBtnShape,
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = stringResource(R.string.child_profile_pair_start_button),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Step 2: Waiting for Phone with 4-Digit Display (Sheet Stays Open)
 */
@Composable
private fun WaitingForChildStepContent(
    childName: String,
    pin: String,
    isAdditionalDevice: Boolean = false,
    onChangePin: () -> Unit = {},
    onCancelPairing: () -> Unit,
    onPairingSuccess: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Smartphone Icon
        val iconShape = CircleShape
        Surface(
            shape = iconShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .size(60.dp)
                .clip(iconShape)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_device_phone),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        // Title & Description
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val titleText = when {
                isAdditionalDevice && childName.isNotBlank() -> stringResource(R.string.child_profile_pair_another_title, childName)
                isAdditionalDevice -> stringResource(R.string.child_profile_pair_another_title_generic)
                childName.isNotBlank() -> stringResource(R.string.child_profile_pair_waiting_title, childName)
                else -> stringResource(R.string.child_profile_pair_waiting_title_generic)
            }
            val descText = when {
                isAdditionalDevice && childName.isNotBlank() -> stringResource(R.string.child_profile_pair_another_desc, childName)
                isAdditionalDevice -> stringResource(R.string.child_profile_pair_another_desc_generic)
                childName.isNotBlank() -> stringResource(R.string.child_profile_pair_waiting_desc, childName)
                else -> stringResource(R.string.child_profile_pair_waiting_desc_generic)
            }

            Text(
                text = titleText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = descText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
        }

        // 4-Digit Hero Display Boxes
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until 4) {
                val digit = pin.getOrNull(i)?.toString() ?: "•"
                val digitBoxShape = RoundedCornerShape(20.dp)
                Surface(
                    shape = digitBoxShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .size(width = 64.dp, height = 76.dp)
                        .clip(digitBoxShape)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = digit,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Pulsing Live Indicator
        val activeBadgeShape = RoundedCornerShape(percent = 50)
        Surface(
            shape = activeBadgeShape,
            color = Color(0xFF10B981).copy(alpha = 0.12f),
            contentColor = Color(0xFF047857),
            modifier = Modifier.clip(activeBadgeShape)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = Color(0xFF10B981)
                )
                Text(
                    text = stringResource(R.string.child_profile_pair_waiting_badge),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 3 Simple Steps Reminder Card
        val stepsCardShape = RoundedCornerShape(20.dp)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(stepsCardShape),
            shape = stepsCardShape,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PairStepRow(
                    number = "1",
                    text = stringResource(R.string.child_profile_pair_step_1)
                )
                PairStepRow(
                    number = "2",
                    text = stringResource(R.string.child_profile_pair_step_2)
                )
                PairStepRow(
                    number = "3",
                    text = stringResource(R.string.child_profile_pair_step_3)
                )
            }
        }

        // Change PIN Option
        val changeCodeShape = RoundedCornerShape(percent = 50)
        TextButton(
            onClick = onChangePin,
            shape = changeCodeShape,
            modifier = Modifier.clip(changeCodeShape)
        ) {
            Text(
                text = stringResource(R.string.child_profile_pair_change_code),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Cancel Pairing Button
        val cancelBtnShape = RoundedCornerShape(percent = 50)
        OutlinedButton(
            onClick = onCancelPairing,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(cancelBtnShape),
            shape = cancelBtnShape
        ) {
            Text(
                text = stringResource(R.string.child_profile_pair_cancel_session),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * Step 3: Device Linked Celebration
 */
@Composable
private fun PairedSuccessStepContent(
    childName: String,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Dual Glow Ring Green Check Crest
        val outerCrestShape = CircleShape
        Surface(
            shape = outerCrestShape,
            color = Color(0xFF10B981).copy(alpha = 0.18f),
            modifier = Modifier
                .size(76.dp)
                .clip(outerCrestShape)
        ) {
            Box(contentAlignment = Alignment.Center) {
                val innerCrestShape = CircleShape
                Surface(
                    shape = innerCrestShape,
                    color = Color(0xFF10B981),
                    modifier = Modifier
                        .size(54.dp)
                        .clip(innerCrestShape)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }

        // Title & Description
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.child_profile_pair_success_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (childName.isNotBlank()) {
                    stringResource(R.string.child_profile_pair_success_desc, childName)
                } else {
                    stringResource(R.string.child_profile_pair_success_desc_generic)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
        }

        // Protective Status Card
        val cardShape = RoundedCornerShape(20.dp)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape),
            shape = cardShape,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFE8F5E9).copy(alpha = 0.6f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color(0xFF047857),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Anti-Uninstall & Safe DNS Shields active",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF047857)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color(0xFF047857),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Protection locked with Parent PIN",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF047857)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Done & View Profile Button
        val doneBtnShape = RoundedCornerShape(percent = 50)
        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(doneBtnShape),
            shape = doneBtnShape,
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF10B981)
            )
        ) {
            Text(
                text = stringResource(R.string.child_profile_pair_finish_button),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

/**
 * Reusable Tactile Numeric Keypad
 */
@Composable
private fun TactileNumericKeypad(
    onDigitClick: (String) -> Unit,
    onBackspace: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val numRows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "⌫")
        )

        for (row in numRows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (key in row) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (key.isNotEmpty()) {
                            val keyShape = RoundedCornerShape(18.dp)
                            Surface(
                                shape = keyShape,
                                color = if (key == "⌫")
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                else
                                    MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clip(keyShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(bounded = true)
                                    ) {
                                        if (key == "⌫") {
                                            onBackspace()
                                        } else {
                                            onDigitClick(key)
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (key == "⌫") MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PairStepRow(
    number: String,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val circleShape = CircleShape
        Surface(
            shape = circleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            modifier = Modifier
                .size(24.dp)
                .clip(circleShape)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}
