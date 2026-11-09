package com.vibedevs3.netnest.feature.profiles.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import com.vibedevs3.netnest.feature.profiles.R
import com.vibedevs3.netnest.feature.profiles.model.CompanionPairingStep
import com.vibedevs3.netnest.feature.profiles.ui.components.PairCompanionBottomSheet
import com.vibedevs3.netnest.feature.profiles.viewmodel.ChildProfileViewModel

private const val PLAYSTORE_URL = "https://play.google.com/store/apps/details?id=com.vibedevs3.netnest.kids"
private const val PLAYSTORE_URL_DISPLAY = "play.google.com/store/apps/details?id=com.vibedevs3.netnest.kids"

/**
 * Commercial separate screen explaining why to pair the NetNest Kids companion app,
 * directing the parent to download from Google Play Store with link sharing/opening,
 * and presenting a fixed footer action to pair child phone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairKidsAppScreen(
    profileId: Int,
    childName: String = "",
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChildProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val clipboardManager = LocalClipboardManager.current
    val effectiveName = childName.ifBlank { uiState.childName }

    Scaffold(
        topBar = {
            NetNestSecondaryTopAppBar(
                title = stringResource(R.string.pair_kids_screen_title),
                onNavigateBack = onNavigateBack
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = { viewModel.openPairCompanionSheet() },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_device_phone),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.pair_kids_btn_pair),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Hero Header
                PairKidsHeroHeader(childName = effectiveName)

                // Step 1: Install from Play Store
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.pair_kids_step_download_section),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp)
                    )

                    Surface(
                        shape = groupedCornerShape(index = 0, totalCount = 1),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_globe),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.pair_kids_step_download_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.pair_kids_step_download_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Play Store link row
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        try {
                                            uriHandler.openUri(PLAYSTORE_URL)
                                        } catch (_: Exception) {
                                            clipboardManager.setText(AnnotatedString(PLAYSTORE_URL))
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.pair_kids_playstore_copied_toast),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.pair_kids_playstore_link_label),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = PLAYSTORE_URL_DISPLAY,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(PLAYSTORE_URL))
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.pair_kids_playstore_copied_toast),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_copy),
                                                contentDescription = "Copy Link",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                try {
                                                    uriHandler.openUri(PLAYSTORE_URL)
                                                } catch (_: Exception) {
                                                    clipboardManager.setText(AnnotatedString(PLAYSTORE_URL))
                                                    Toast.makeText(
                                                        context,
                                                        context.getString(R.string.pair_kids_playstore_copied_toast),
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_globe),
                                                contentDescription = "Open Link",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = stringResource(R.string.pair_kids_playstore_tap_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                // Section 2: Why Pair NetNest Kids?
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.pair_kids_why_section_title),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp)
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        BenefitItemRow(
                            index = 0,
                            totalCount = 3,
                            icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                            iconTint = Color(0xFF10B981),
                            title = stringResource(R.string.pair_kids_benefit_everywhere_title),
                            description = stringResource(R.string.pair_kids_benefit_everywhere_desc)
                        )
                        BenefitItemRow(
                            index = 1,
                            totalCount = 3,
                            icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield),
                            iconTint = MaterialTheme.colorScheme.primary,
                            title = stringResource(R.string.pair_kids_benefit_tamper_title),
                            description = stringResource(R.string.pair_kids_benefit_tamper_desc)
                        )
                        BenefitItemRow(
                            index = 2,
                            totalCount = 3,
                            icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_schedule),
                            iconTint = MaterialTheme.colorScheme.tertiary,
                            title = stringResource(R.string.pair_kids_benefit_schedules_title),
                            description = stringResource(R.string.pair_kids_benefit_schedules_desc)
                        )
                    }
                }

                // Section 3: How Pairing Works
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.pair_kids_how_it_works_section),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp)
                    )

                    Surface(
                        shape = groupedCornerShape(index = 0, totalCount = 1),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PairingInstructionStep(
                                number = "1",
                                text = stringResource(R.string.pair_kids_how_it_works_step1)
                            )
                            PairingInstructionStep(
                                number = "2",
                                text = stringResource(R.string.pair_kids_how_it_works_step2)
                            )
                            PairingInstructionStep(
                                number = "3",
                                text = stringResource(R.string.pair_kids_how_it_works_step3)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Pair NetNest Kids companion modal bottom sheet
    if (uiState.showPairCompanionSheet) {
        PairCompanionBottomSheet(
            childName = effectiveName,
            pin = uiState.pairCompanionPin,
            pairingStep = uiState.pairCompanionStep,
            isAdditionalDevice = uiState.isCompanionPaired,
            onPinChange = viewModel::updateCompanionPin,
            onStartPairing = { pin ->
                viewModel.startPairingSession(pin)
                try {
                    val pinIntent = Intent("com.vibedevs3.netnest.ACTION_COMPANION_PIN_CHANGED").apply {
                        putExtra("profileId", profileId)
                        putExtra("newPin", pin)
                        setPackage("com.vibedevs3.netnest.kids")
                    }
                    context.sendBroadcast(pinIntent)
                } catch (_: Exception) {}
            },
            onChangePin = viewModel::editPairingPin,
            onCancelPairing = viewModel::cancelPairingSession,
            onPairingSuccess = viewModel::onCompanionPairedSuccess,
            pairUri = uiState.pairPayloadUri,
            manualCode = uiState.pairManualCode,
            onDismiss = {
                if (uiState.pairCompanionStep == CompanionPairingStep.PAIRED_SUCCESS) {
                    viewModel.finishPairingAndDismiss()
                    onNavigateBack()
                } else {
                    viewModel.dismissPairCompanionSheet()
                }
            }
        )
    }
}

@Composable
private fun PairKidsHeroHeader(
    childName: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_device_phone),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (childName.isNotBlank()) {
                stringResource(R.string.pair_kids_hero_title, childName)
            } else {
                stringResource(R.string.pair_kids_hero_title_generic)
            },
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                lineHeight = 32.sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.pair_kids_hero_desc),
            style = MaterialTheme.typography.bodyLarge.copy(
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

@Composable
private fun BenefitItemRow(
    index: Int,
    totalCount: Int,
    icon: Painter,
    iconTint: Color,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = groupedCornerShape(index = index, totalCount = totalCount),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PairingInstructionStep(
    number: String,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
