package com.vibedevs3.netnest.feature.profiles.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar
import com.vibedevs3.netnest.core.ui.theme.netnestExtendedColors
import com.vibedevs3.netnest.feature.profiles.R
import com.vibedevs3.netnest.feature.profiles.model.CompanionPairingStep
import com.vibedevs3.netnest.feature.profiles.ui.components.PairCompanionBottomSheet
import com.vibedevs3.netnest.feature.profiles.viewmodel.ChildProfileViewModel
import kotlinx.coroutines.launch

private const val KIDS_APP_PACKAGE = "com.vibedevs3.netnest.kids"
private const val MARKET_URI = "market://details?id=$KIDS_APP_PACKAGE"
private const val PLAYSTORE_URL = "https://play.google.com/store/apps/details?id=$KIDS_APP_PACKAGE"

private val HeroShape = RoundedCornerShape(24.dp)
private val AppIconShape = RoundedCornerShape(26.dp)
private val CardShape = RoundedCornerShape(24.dp)
private val PlayBadgeShape = RoundedCornerShape(16.dp)

/**
 * Commercial companion intro screen explaining why a child phone needs NetNest Kids.
 *
 * Layout:
 * 1. Hero: NetNest Kids app icon, plain-language promise, and the "outside home" reason.
 * 2. How it works: three connected steps (At home -> Away from home -> With NetNest Kids).
 * 3. Official Google Play badge (no URL text, no copy actions).
 * 4. Fixed footer CTA that opens the existing pairing sheet.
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
    val effectiveName = childName.ifBlank { uiState.childName }
    val hasName = effectiveName.isNotBlank()
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val canScroll = scrollState.maxValue > 0
    val atBottom by remember(scrollState) {
        derivedStateOf {
            scrollState.maxValue > 0 && scrollState.value >= scrollState.maxValue - 24
        }
    }
    val arrowRotation by animateFloatAsState(
        targetValue = if (atBottom) 180f else 0f,
        label = "scrollArrowRotation"
    )

    Scaffold(
        floatingActionButton = {
            if (canScroll) {
                FloatingActionButton(
                    onClick = {
                        coroutineScope.launch {
                            scrollState.animateScrollTo(if (atBottom) 0 else scrollState.maxValue)
                        }
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_keyboard_arrow_down),
                        contentDescription = stringResource(
                            if (atBottom) R.string.pair_kids_scroll_top else R.string.pair_kids_scroll_more
                        ),
                        modifier = Modifier
                            .size(24.dp)
                            .rotate(arrowRotation)
                    )
                }
            }
        },
        floatingActionButtonPosition = FabPosition.Center,
        topBar = {
            NetNestSecondaryTopAppBar(
                title = stringResource(R.string.pair_kids_screen_title),
                onNavigateBack = onNavigateBack
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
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
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                KidsAppHero(
                    childName = effectiveName,
                    hasName = hasName
                )

                Spacer(modifier = Modifier.height(24.dp))

                HowItWorksCard()

                Spacer(modifier = Modifier.height(24.dp))

                PlayStoreBlock(
                    childName = effectiveName,
                    hasName = hasName,
                    onOpenStore = {
                        openPlayStoreListing(
                            uriHandler = uriHandler,
                            onUnavailable = {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.pair_kids_playstore_unavailable),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                )

                // Keeps the last card clear of the centered floating scroll button.
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }

    // Pairing Bottom Sheet (unchanged flow)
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
                        setPackage(KIDS_APP_PACKAGE)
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
 * Branded hero: the actual NetNest Kids app icon on a soft violet-to-surface panel,
 * followed by the plain-language promise and the outside-home explanation.
 */
@Composable
private fun KidsAppHero(
    childName: String,
    hasName: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(HeroShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .padding(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.img_netnest_kids_logo),
                contentDescription = stringResource(R.string.pair_kids_screen_title),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(108.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = AppIconShape,
                        spotColor = Color(0x33000000),
                        ambientColor = Color(0x1A000000)
                    )
                    .clip(AppIconShape)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = if (hasName) {
                    stringResource(R.string.pair_kids_hero_title, childName)
                } else {
                    stringResource(R.string.pair_kids_hero_title_generic)
                },
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    lineHeight = 31.sp
                ),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (hasName) {
                    stringResource(R.string.pair_kids_hero_desc, childName)
                } else {
                    stringResource(R.string.pair_kids_hero_desc_generic)
                },
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Commercial three-step timeline that explains the problem in plain language:
 * home Wi-Fi is protected, mobile data skips it, and NetNest Kids closes that gap.
 */
@Composable
private fun HowItWorksCard(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.pair_kids_how_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 4.dp)
        )

        Surface(
            shape = CardShape,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                HowItWorksStep(
                    icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_wifi),
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    iconBackground = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    title = stringResource(R.string.pair_kids_step_home_title),
                    description = stringResource(R.string.pair_kids_step_home_desc),
                    showConnector = true
                )

                HowItWorksStep(
                    icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_globe),
                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    iconBackground = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    title = stringResource(R.string.pair_kids_step_away_title),
                    description = stringResource(R.string.pair_kids_step_away_desc),
                    showConnector = true
                )

                HowItWorksStep(
                    icon = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                    iconTint = MaterialTheme.netnestExtendedColors.statusOnline,
                    iconBackground = MaterialTheme.netnestExtendedColors.statusOnlineContainer,
                    title = stringResource(R.string.pair_kids_step_kids_title),
                    description = stringResource(R.string.pair_kids_step_kids_desc),
                    showConnector = false
                )

                Spacer(modifier = Modifier.height(16.dp))

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                        contentDescription = null,
                        tint = MaterialTheme.netnestExtendedColors.statusOnline,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.pair_kids_reassurance),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HowItWorksStep(
    icon: Painter,
    iconTint: Color,
    iconBackground: Color,
    title: String,
    description: String,
    showConnector: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            modifier = Modifier
                .width(40.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (showConnector) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (showConnector) 22.dp else 0.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * "Get the app" section: a short numbered install sequence plus the official Google
 * Play badge. The badge artwork ships with a white background, so the matching white
 * tile keeps it clean in both light and dark themes.
 */
@Composable
private fun PlayStoreBlock(
    childName: String,
    hasName: Boolean,
    onOpenStore: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.pair_kids_get_app_section_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 4.dp)
        )

        Surface(
            shape = CardShape,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                InstallStep(
                    step = "1",
                    title = stringResource(R.string.pair_kids_install_play_title),
                    description = if (hasName) {
                        stringResource(R.string.pair_kids_install_play_desc, childName)
                    } else {
                        stringResource(R.string.pair_kids_install_play_desc_generic)
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                InstallStep(
                    step = "2",
                    title = stringResource(R.string.pair_kids_install_kids_title),
                    description = stringResource(R.string.pair_kids_install_kids_desc)
                )

                Spacer(modifier = Modifier.height(14.dp))

                InstallStep(
                    step = "3",
                    title = stringResource(R.string.pair_kids_install_pair_title),
                    description = if (hasName) {
                        stringResource(R.string.pair_kids_install_pair_desc, childName)
                    } else {
                        stringResource(R.string.pair_kids_install_pair_desc_generic)
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    onClick = onOpenStore,
                    shape = PlayBadgeShape,
                    color = Color.White,
                    modifier = Modifier
                        .clip(PlayBadgeShape)
                        .align(Alignment.CenterHorizontally)
                ) {
                    Image(
                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.img_google_play_badge_en),
                        contentDescription = stringResource(R.string.pair_kids_get_app_content_desc),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .width(178.dp)
                            .aspectRatio(646f / 250f)
                    )
                }
            }
        }
    }
}

@Composable
private fun InstallStep(
    step: String,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer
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
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Opens the store listing in the Play Store app, falling back to the web listing.
 * Only shows an error toast when neither route can be resolved.
 */
private fun openPlayStoreListing(
    uriHandler: androidx.compose.ui.platform.UriHandler,
    onUnavailable: () -> Unit
) {
    runCatching { uriHandler.openUri(MARKET_URI) }
        .recoverCatching { uriHandler.openUri(PLAYSTORE_URL) }
        .onFailure { onUnavailable() }
}
