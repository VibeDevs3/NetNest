package com.vibedevs3.netnest.feature.dashboard.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.core.ui.components.NetNestEmptyState
import com.vibedevs3.netnest.feature.dashboard.R

/**
 * First-run state: no box paired yet.
 *
 * Rendered card-free on purpose: [NetNestEmptyState] is the one component that must
 * never sit inside a container, so the illustration leads the screen directly.
 */
@Composable
fun HomeUnpairedCard(
    onConnectBox: () -> Unit,
    modifier: Modifier = Modifier
) {
    NetNestEmptyState(
        iconResId = com.vibedevs3.netnest.core.ui.R.drawable.ic_netnest_box,
        title = stringResource(R.string.dashboard_home_unpaired_headline),
        subtitle = stringResource(R.string.dashboard_home_unpaired_description),
        action = {
            Button(onClick = onConnectBox) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.dashboard_home_pair_box_button))
            }
        },
        modifier = modifier.fillMaxSize()
    )
}
