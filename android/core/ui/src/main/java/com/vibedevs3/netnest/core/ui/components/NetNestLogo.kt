package com.vibedevs3.netnest.core.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.core.ui.R

@Composable
fun NetNestLogo(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_netnest_logo),
        contentDescription = stringResource(id = R.string.netnest_logo_content_description),
        tint = tint,
        modifier = modifier.size(size)
    )
}
