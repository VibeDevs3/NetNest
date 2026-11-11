package com.vibedevs3.netnest.core.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vibedevs3.netnest.core.ui.R
import kotlinx.coroutines.launch

@Composable
fun NetNestBoxOfflineState(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    isRetrying: Boolean = false
) {
    NetNestEmptyState(
        illustrationResId = R.drawable.img_netnest_box_connected,
        title = stringResource(R.string.box_offline_title),
        subtitle = stringResource(R.string.box_offline_desc),
        action = {
            Button(
                onClick = onRetry,
                enabled = !isRetrying,
                modifier = Modifier.height(48.dp),
                shape = CircleShape
            ) {
                if (isRetrying) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.box_offline_retry))
                }
            }
        },
        modifier = modifier
    )
}

@Composable
fun rememberOfflineAction(
    isBoxReachable: Boolean,
    snackbarHostState: SnackbarHostState
): (() -> Unit) -> Unit {
    val scope = rememberCoroutineScope()
    val message = stringResource(R.string.box_offline_snackbar)
    return remember(isBoxReachable, snackbarHostState, message) {
        { action ->
            if (isBoxReachable) {
                action()
            } else {
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
        }
    }
}
