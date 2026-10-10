package com.vibedevs3.netnest.feature.auth.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.feature.auth.R
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    onContinueToAuth: () -> Unit
) {
    var isVisible by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { 3 })
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        isVisible = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Fixed Bottom Sheet Background
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.45f),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shadowElevation = 8.dp
        ) {}

        // Main Pager Content
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessLow)) +
                    slideInVertically(animationSpec = spring(stiffness = Spring.StiffnessLow)) { 40 },
            modifier = Modifier.fillMaxSize()
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Top Hero Graphic Area (55% height)
                    Box(
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when (page) {
                            0 -> Image(
                                painter = painterResource(id = R.drawable.ic_onboarding_security),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize()
                            )
                            1 -> Image(
                                painter = painterResource(id = R.drawable.ic_onboarding_family),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize()
                            )
                            2 -> Image(
                                painter = painterResource(id = R.drawable.ic_onboarding_analytics),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Bottom Text Area (45% height)
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp)
                            .padding(top = 40.dp), // Push text down a bit from the sheet edge
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = when (page) {
                                0 -> stringResource(R.string.onboarding_slide1_title)
                                1 -> stringResource(R.string.onboarding_slide2_title)
                                else -> stringResource(R.string.onboarding_slide3_title)
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.primary
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text(
                            text = when (page) {
                                0 -> stringResource(R.string.onboarding_slide1_desc)
                                1 -> stringResource(R.string.onboarding_slide2_desc)
                                else -> stringResource(R.string.onboarding_slide3_desc)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Fixed Skip Button (Top Right)
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessLow)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 48.dp, end = 16.dp)
        ) {
            TextButton(onClick = onContinueToAuth) {
                Text(
                    text = stringResource(R.string.onboarding_skip_button),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Fixed Bottom Area (Indicators and CTA)
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessLow)) +
                    slideInVertically(animationSpec = spring(stiffness = Spring.StiffnessLow)) { 100 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp, start = 24.dp, end = 24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Page Indicators
                Row(
                    modifier = Modifier.padding(bottom = 32.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(pagerState.pageCount) { iteration ->
                        val color = if (pagerState.currentPage == iteration) 
                            MaterialTheme.colorScheme.primary 
                        else 
                            MaterialTheme.colorScheme.primaryContainer
                        
                        val width = if (pagerState.currentPage == iteration) 24.dp else 8.dp
                        
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .clip(CircleShape)
                                .background(color)
                                .height(8.dp)
                                .width(width)
                        )
                    }
                }

                // CTA Button
                Button(
                    onClick = {
                        if (pagerState.currentPage < pagerState.pageCount - 1) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            onContinueToAuth()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    AnimatedContent(
                        targetState = pagerState.currentPage == pagerState.pageCount - 1,
                        label = "buttonText"
                    ) { isLastPage ->
                        if (isLastPage) {
                            Text(
                                text = stringResource(R.string.onboarding_get_started_button),
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.onboarding_next_button),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
