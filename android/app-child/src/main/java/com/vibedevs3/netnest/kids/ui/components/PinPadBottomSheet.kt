package com.vibedevs3.netnest.kids.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibedevs3.netnest.core.ui.components.NetNestModalBottomSheet
import com.vibedevs3.netnest.kids.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinPadBottomSheet(
    onDismiss: () -> Unit,
    onPinVerified: () -> Unit,
    verifyPin: (String) -> Boolean
) {
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    NetNestModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header icon
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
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

            // Title & Subtitle
            Text(
                text = stringResource(R.string.pin_challenge_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = errorMessage ?: stringResource(R.string.pin_challenge_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = if (errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            // 4 Dots Pin Indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 4) {
                    val isFilled = i < enteredPin.length
                    val dotColor = when {
                        errorMessage != null -> MaterialTheme.colorScheme.error
                        isFilled -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Numeric Keypad
            Column(
                modifier = Modifier.fillMaxWidth(0.85f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Row 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    KeypadNumberButton(digit = "1") { onDigitClick("1", enteredPin) { pin ->
                        handlePinEntry(pin, verifyPin, onPinVerified, onDismiss) { newPin, err ->
                            enteredPin = newPin
                            errorMessage = err
                        }
                    }}
                    KeypadNumberButton(digit = "2") { onDigitClick("2", enteredPin) { pin ->
                        handlePinEntry(pin, verifyPin, onPinVerified, onDismiss) { newPin, err ->
                            enteredPin = newPin
                            errorMessage = err
                        }
                    }}
                    KeypadNumberButton(digit = "3") { onDigitClick("3", enteredPin) { pin ->
                        handlePinEntry(pin, verifyPin, onPinVerified, onDismiss) { newPin, err ->
                            enteredPin = newPin
                            errorMessage = err
                        }
                    }}
                }

                // Row 2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    KeypadNumberButton(digit = "4") { onDigitClick("4", enteredPin) { pin ->
                        handlePinEntry(pin, verifyPin, onPinVerified, onDismiss) { newPin, err ->
                            enteredPin = newPin
                            errorMessage = err
                        }
                    }}
                    KeypadNumberButton(digit = "5") { onDigitClick("5", enteredPin) { pin ->
                        handlePinEntry(pin, verifyPin, onPinVerified, onDismiss) { newPin, err ->
                            enteredPin = newPin
                            errorMessage = err
                        }
                    }}
                    KeypadNumberButton(digit = "6") { onDigitClick("6", enteredPin) { pin ->
                        handlePinEntry(pin, verifyPin, onPinVerified, onDismiss) { newPin, err ->
                            enteredPin = newPin
                            errorMessage = err
                        }
                    }}
                }

                // Row 3
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    KeypadNumberButton(digit = "7") { onDigitClick("7", enteredPin) { pin ->
                        handlePinEntry(pin, verifyPin, onPinVerified, onDismiss) { newPin, err ->
                            enteredPin = newPin
                            errorMessage = err
                        }
                    }}
                    KeypadNumberButton(digit = "8") { onDigitClick("8", enteredPin) { pin ->
                        handlePinEntry(pin, verifyPin, onPinVerified, onDismiss) { newPin, err ->
                            enteredPin = newPin
                            errorMessage = err
                        }
                    }}
                    KeypadNumberButton(digit = "9") { onDigitClick("9", enteredPin) { pin ->
                        handlePinEntry(pin, verifyPin, onPinVerified, onDismiss) { newPin, err ->
                            enteredPin = newPin
                            errorMessage = err
                        }
                    }}
                }

                // Row 4: Cancel, 0, Backspace
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Cancel button
                    val cancelShape = CircleShape
                    Box(
                        modifier = Modifier
                            .size(68.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            shape = cancelShape,
                            modifier = Modifier.clip(cancelShape)
                        ) {
                            Text(
                                text = stringResource(R.string.pin_button_cancel),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    KeypadNumberButton(digit = "0") { onDigitClick("0", enteredPin) { pin ->
                        handlePinEntry(pin, verifyPin, onPinVerified, onDismiss) { newPin, err ->
                            enteredPin = newPin
                            errorMessage = err
                        }
                    }}

                    // Backspace button
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .clickable(enabled = enteredPin.isNotEmpty()) {
                                if (enteredPin.isNotEmpty()) {
                                    enteredPin = enteredPin.dropLast(1)
                                    errorMessage = null
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Backspace",
                            tint = if (enteredPin.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun onDigitClick(
    digit: String,
    current: String,
    onUpdated: (String) -> Unit
) {
    if (current.length < 4) {
        onUpdated(current + digit)
    }
}

private fun handlePinEntry(
    pin: String,
    verifyPin: (String) -> Boolean,
    onPinVerified: () -> Unit,
    onDismiss: () -> Unit,
    onStateChange: (newPin: String, error: String?) -> Unit
) {
    if (pin.length < 4) {
        onStateChange(pin, null)
        return
    }

    // 4 digits entered, evaluate immediately!
    if (verifyPin(pin)) {
        onStateChange(pin, null)
        onPinVerified()
        onDismiss()
    } else {
        onStateChange("", "Incorrect PIN. Please try again.")
    }
}

@Composable
private fun KeypadNumberButton(
    digit: String,
    onClick: () -> Unit
) {
    val keyShape = CircleShape
    Surface(
        onClick = onClick,
        shape = keyShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier
            .size(68.dp)
            .clip(keyShape)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
