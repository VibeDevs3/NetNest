package com.vibedevs3.netnest.feature.setup

import kotlinx.serialization.Serializable

/**
 * Type-safe Compose Navigation route for Connect Box.
 * [pairAnother] skips the connected summary and starts discovery for a different box.
 */
@Serializable
data class ConnectBoxRoute(
    val pairAnother: Boolean = false
)
