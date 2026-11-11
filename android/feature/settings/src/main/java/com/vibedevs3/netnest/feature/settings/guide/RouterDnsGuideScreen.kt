package com.vibedevs3.netnest.feature.settings.guide

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vibedevs3.netnest.core.ui.components.NetNestSecondaryTopAppBar
import com.vibedevs3.netnest.core.ui.theme.NetNestViolet
import com.vibedevs3.netnest.core.ui.theme.groupedCornerShape
import com.vibedevs3.netnest.core.ui.theme.netnestExtendedColors
import com.vibedevs3.netnest.feature.settings.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TOTAL_STEPS = 4

/**
 * Commercial multi-screen step wizard for Router DNS configuration.
 * Pattern: Apple AirPort / Google Nest / eero — one task per screen, fixed footer action.
 */
@Composable
fun RouterDnsGuideScreen(
    modifier: Modifier = Modifier,
    viewModel: RouterDnsGuideViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val pagerState = rememberPagerState(pageCount = { TOTAL_STEPS })
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    val copyToClipboard: (String) -> Unit = { text ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("NetNest DNS IP", text))
        Toast.makeText(context, context.getString(R.string.router_guide_ip_copied), Toast.LENGTH_SHORT).show()
    }

    BackHandler {
        if (pagerState.currentPage > 0) {
            coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            NetNestSecondaryTopAppBar(
                title = stringResource(R.string.router_guide_title),
                onNavigateBack = {
                    if (pagerState.currentPage > 0) {
                        coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    } else {
                        onNavigateBack()
                    }
                }
            )
        },
        bottomBar = {
            GuideFixedFooter(
                currentPage = pagerState.currentPage,
                pageCount = TOTAL_STEPS,
                isVerifying = uiState.isVerifyingDns,
                isDnsActive = uiState.isDnsActive,
                onNext = { coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                onVerifyClick = { viewModel.verifyDnsEnforcement() },
                onFinish = onNavigateBack
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { page ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 540.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    when (page) {
                        0 -> Step1CopyIpPage(
                            ipAddress = uiState.boxIpAddress,
                            isBoxConfigured = uiState.isBoxConfigured,
                            onCopyIp = { copyToClipboard(uiState.boxIpAddress) }
                        )
                        1 -> Step2RouterLoginPage(
                            gatewayIp = uiState.gatewayIp,
                            routerBrand = uiState.routerBrand,
                            onOpenRouter = {
                                val gateway = uiState.gatewayIp
                                if (gateway.isNotBlank()) {
                                    try { uriHandler.openUri("http://$gateway") } catch (_: Exception) {}
                                }
                            }
                        )
                        2 -> Step3ConfigureDnsPage(
                            boxIp = uiState.boxIpAddress,
                            isBoxConfigured = uiState.isBoxConfigured,
                            onCopyIp = { copyToClipboard(uiState.boxIpAddress) },
                            onCopySecondary = {
                                copyToClipboard(secondaryDnsAlias(uiState.boxIpAddress))
                            }
                        )
                        3 -> Step4VerifyDnsPage(
                            isDnsActive = uiState.isDnsActive,
                            errorMessage = uiState.verificationErrorMessage
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

// ─── Footer ─────────────────────────────────────────────────────────────────

@Composable
private fun GuideFixedFooter(
    currentPage: Int,
    pageCount: Int,
    isVerifying: Boolean,
    isDnsActive: Boolean?,
    onNext: () -> Unit,
    onVerifyClick: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Pill step indicator
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pageCount) { index ->
                    val selected = currentPage == index
                    val w by animateDpAsState(
                        if (selected) 24.dp else 6.dp,
                        spring(0.8f, 300f), "dotW"
                    )
                    val c by animateColorAsState(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                        label = "dotC"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(w)
                            .clip(CircleShape)
                            .background(c)
                    )
                }
            }

            // Single CTA
            if (currentPage < pageCount - 1) {
                PillButton(text = stringResource(R.string.router_guide_btn_continue), onClick = onNext)
            } else {
                when {
                    isDnsActive == true -> PillButton(
                        text = stringResource(R.string.router_guide_btn_finish),
                        onClick = onFinish
                    )
                    else -> Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = onVerifyClick,
                            enabled = !isVerifying,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            if (isVerifying) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.router_guide_test_verifying),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            } else {
                                Icon(
                                    imageVector = if (isDnsActive == false) Icons.Rounded.Refresh else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.router_guide_test_dns),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            }
                        }
                        if (isDnsActive == false) {
                            TextButton(onClick = onFinish) {
                                Text(
                                    text = stringResource(R.string.router_guide_finish_anyway),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        modifier = modifier.fillMaxWidth().height(52.dp)
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
    }
}

// ─── Step Hero ───────────────────────────────────────────────────────────────

/**
 * Hero header: icon centered, step badge top-right, then large headline + description.
 * Layout reads top-to-bottom not left-to-right to give breathing room.
 */
@Composable
private fun StepHeroHeader(
    stepNumber: Int,
    iconRes: Int,
    headline: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Step badge top-right, icon left
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "$stepNumber / $TOTAL_STEPS",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = headline,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                lineHeight = 32.sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge.copy(
                lineHeight = 24.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )

        Spacer(Modifier.height(28.dp))
    }
}

// ─── Step 1: Copy DNS IP ─────────────────────────────────────────────────────

@Composable
private fun Step1CopyIpPage(
    ipAddress: String,
    isBoxConfigured: Boolean,
    onCopyIp: () -> Unit
) {
    var isCopied by remember { mutableStateOf(false) }
    LaunchedEffect(isCopied) {
        if (isCopied) { delay(2000); isCopied = false }
    }

    StepHeroHeader(
        stepNumber = 1,
        iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_dns,
        headline = stringResource(R.string.router_guide_step1_hero_title),
        description = stringResource(R.string.router_guide_step1_hero_desc)
    )

    // Large DNS IP display card — tap whole card to copy
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = isBoxConfigured && ipAddress.isNotBlank()) {
                onCopyIp(); isCopied = true
            }
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
            Text(
                text = stringResource(R.string.router_guide_dns_address_label),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isBoxConfigured && ipAddress.isNotBlank()) ipAddress else "--.--.--.--",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 42.sp
                    ),
                    color = if (isBoxConfigured && ipAddress.isNotBlank()) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    }
                )

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCopied) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCopied) {
                        Icon(Icons.Rounded.Check, null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp))
                    } else {
                        Icon(painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_copy), null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = if (!isBoxConfigured) {
                    stringResource(R.string.router_guide_box_unconnected_desc)
                } else if (isCopied) {
                    stringResource(R.string.router_guide_ip_copied)
                } else {
                    stringResource(R.string.router_guide_tap_to_copy)
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (isCopied) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = when {
                    !isBoxConfigured -> MaterialTheme.colorScheme.error
                    isCopied -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }

    Spacer(Modifier.height(10.dp))

    // Safety note
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                contentDescription = null,
                tint = NetNestViolet,
                modifier = Modifier.size(20.dp).padding(top = 1.dp)
            )
            Text(
                text = stringResource(R.string.router_guide_reassurance_desc),
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ─── Step 2: Log in to Router ────────────────────────────────────────────────

@Composable
private fun Step2RouterLoginPage(
    gatewayIp: String,
    routerBrand: String?,
    onOpenRouter: () -> Unit
) {
    StepHeroHeader(
        stepNumber = 2,
        iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_device_router,
        headline = stringResource(R.string.router_guide_step2_hero_title),
        description = stringResource(R.string.router_guide_step2_hero_desc)
    )

    // Gateway card — full tap to open
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable { onOpenRouter() }
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.router_guide_router_admin_label),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
                if (!routerBrand.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = routerBrand,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "http://$gatewayIp",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_globe),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.router_guide_tap_to_open),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Spacer(Modifier.height(10.dp))

    // Sticker tip
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_device_router),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp).padding(top = 1.dp)
            )
            Text(
                text = stringResource(R.string.router_guide_step2_sticker_tip),
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ─── Step 3: Configure DNS ───────────────────────────────────────────────────

@Composable
private fun Step3ConfigureDnsPage(
    boxIp: String,
    isBoxConfigured: Boolean,
    onCopyIp: () -> Unit,
    onCopySecondary: () -> Unit
) {
    var isCopied by remember { mutableStateOf(false) }
    var isSecondaryCopied by remember { mutableStateOf(false) }
    LaunchedEffect(isCopied) {
        if (isCopied) { delay(2000); isCopied = false }
    }
    LaunchedEffect(isSecondaryCopied) {
        if (isSecondaryCopied) { delay(2000); isSecondaryCopied = false }
    }
    val secondaryIp = secondaryDnsAlias(boxIp)
    val canCopy = isBoxConfigured && boxIp.isNotBlank()

    StepHeroHeader(
        stepNumber = 3,
        iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_dns,
        headline = stringResource(R.string.router_guide_step3_hero_title),
        description = stringResource(R.string.router_guide_step3_hero_desc)
    )

    // Primary DNS — grouped top card, tap to copy
    Surface(
        shape = groupedCornerShape(index = 0, totalCount = 2),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(groupedCornerShape(index = 0, totalCount = 2))
            .clickable(enabled = canCopy) {
                onCopyIp(); isCopied = true
            }
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(
                text = stringResource(R.string.router_guide_step3_primary_label).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isBoxConfigured && boxIp.isNotBlank()) boxIp else "--.--.--.--",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCopied) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCopied) {
                        Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_copy), null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(2.dp))

    // Secondary DNS — grouped bottom card, tap to copy
    Surface(
        shape = groupedCornerShape(index = 1, totalCount = 2),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(groupedCornerShape(index = 1, totalCount = 2))
            .clickable(enabled = canCopy) {
                onCopySecondary(); isSecondaryCopied = true
            }
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(
                text = stringResource(R.string.router_guide_step3_secondary_label).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (canCopy) secondaryIp else "--.--.--.--",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSecondaryCopied) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSecondaryCopied) {
                        Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_copy), null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(10.dp))

    // Protection note
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                painter = painterResource(com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp).padding(top = 1.dp)
            )
            Text(
                text = stringResource(R.string.router_guide_step3_protection_note),
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ─── Step 4: Verify ──────────────────────────────────────────────────────────

@Composable
private fun Step4VerifyDnsPage(
    isDnsActive: Boolean?,
    errorMessage: String?
) {
    StepHeroHeader(
        stepNumber = 4,
        iconRes = com.vibedevs3.netnest.core.ui.R.drawable.ic_shield_check,
        headline = stringResource(R.string.router_guide_step4_hero_title),
        description = stringResource(R.string.router_guide_step4_hero_desc)
    )

    // Before-you-test list
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ChecklistItem(number = "1", text = stringResource(R.string.router_guide_step4_save_tip))
            ChecklistItem(number = "2", text = stringResource(R.string.router_guide_step4_reconnect_tip))
        }
    }

    // Result banner
    AnimatedVisibility(
        visible = isDnsActive != null,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Spacer(Modifier.height(10.dp))
        if (isDnsActive == true) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.netnestExtendedColors.statusOnlineContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, null,
                        tint = MaterialTheme.netnestExtendedColors.onStatusOnlineContainer,
                        modifier = Modifier.size(22.dp))
                    Text(
                        text = stringResource(R.string.router_guide_test_success),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.netnestExtendedColors.onStatusOnlineContainer
                    )
                }
            }
        } else if (isDnsActive == false) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Rounded.Close, null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp).padding(top = 2.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.router_guide_test_failure),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        if (!errorMessage.isNullOrBlank()) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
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

@Composable
private fun ChecklistItem(number: String, text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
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
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
