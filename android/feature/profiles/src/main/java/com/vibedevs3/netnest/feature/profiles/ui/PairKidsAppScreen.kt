package com.vibedevs3.netnest.feature.profiles.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar
import com.vibedevs3.netnest.feature.profiles.R
import com.vibedevs3.netnest.feature.profiles.model.CompanionPairingStep
import com.vibedevs3.netnest.feature.profiles.ui.components.PairCompanionBottomSheet
import com.vibedevs3.netnest.feature.profiles.viewmodel.ChildProfileViewModel

private const val PLAYSTORE_URL = "https://play.google.com/store/apps/details?id=com.vibedevs3.netnest.kids"
private const val PLAYSTORE_URL_DISPLAY = "play.google.com/store/apps/details?id=com.vibedevs3.netnest.kids"

/**
 * Commercial companion intro screen:
 * 1. Prominent Kids App Logo hero image.
 * 2. Clear, simple explanation (3 focused benefits) in a 24.dp rounded surface card.
 * 3. Where to download card (Google Play Store with copyable link).
 * 4. Fixed footer CTA to pair child phone.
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
                        .padding(horizontal = 20.dp, vertical = 14.dp),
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
                    .widthIn(max = 500.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Kids App Logo Hero Image
                Image(
                    painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_kids_logo),
                    contentDescription = stringResource(R.string.pair_kids_screen_title),
                    modifier = Modifier
                        .size(84.dp)
                        .shadow(elevation = 8.dp, shape = RoundedCornerShape(22.dp), spotColor = Color(0x33000000))
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
                    contentScale = ContentScale.Crop
                )

                Spacer(modifier = Modifier.height(16.dp))

                val heroTitle = if (effectiveName.isNotBlank()) {
                    stringResource(R.string.pair_kids_hero_title, effectiveName)
                } else {
                    stringResource(R.string.pair_kids_hero_title_generic)
                }
                Text(
                    text = heroTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.pair_kids_hero_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Section 1: Why it's needed (Concise 3 benefits)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pair_kids_why_section_title),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            BenefitRow(
                                icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_globe),
                                iconTint = MaterialTheme.colorScheme.primary,
                                iconBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                title = stringResource(R.string.pair_kids_benefit_everywhere_title),
                                description = stringResource(R.string.pair_kids_benefit_everywhere_desc)
                            )
                            BenefitRow(
                                icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                                iconTint = Color(0xFF10B981),
                                iconBg = Color(0xFF10B981).copy(alpha = 0.12f),
                                title = stringResource(R.string.pair_kids_benefit_tamper_title),
                                description = stringResource(R.string.pair_kids_benefit_tamper_desc)
                            )
                            BenefitRow(
                                icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_schedule),
                                iconTint = Color(0xFF8B5CF6),
                                iconBg = Color(0xFF8B5CF6).copy(alpha = 0.12f),
                                title = stringResource(R.string.pair_kids_benefit_schedule_title),
                                description = stringResource(R.string.pair_kids_benefit_schedule_desc)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 2: Where to Download (Google Play Store)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pair_kids_download_section_title),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(all = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_google_logo),
                                        contentDescription = null,
                                        tint = Color.Unspecified,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.pair_kids_step_download_title),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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

                            // Copyable / Clickable Link Pill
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
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.pair_kids_playstore_link_label),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = PLAYSTORE_URL_DISPLAY,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(PLAYSTORE_URL))
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.pair_kids_playstore_copied_toast),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_copy),
                                                contentDescription = "Copy Link",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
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
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_globe),
                                                contentDescription = "Open Link",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Extra breathing room before bottom bar
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Pairing Bottom Sheet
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
            onPairingSuccess = {
                viewModel.onCompanionPairedSuccess()
                onNavigateBack()
            },
            pairUri = uiState.pairPayloadUri,
            manualCode = uiState.pairManualCode,
            onDismiss = if (uiState.pairCompanionStep == CompanionPairingStep.PAIRED_SUCCESS) {
                {
                    viewModel.finishPairingAndDismiss()
                    onNavigateBack()
                }
            } else {
                viewModel::dismissPairCompanionSheet
            }
        )
    }
}

/**
 * Clean benefit row with icon badge, title, and concise 1-line description.
 */
@Composable
private fun BenefitRow(
    icon: Painter,
    iconTint: Color,
    iconBg: Color,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconBg),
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
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp
            )
        }
    }
}
