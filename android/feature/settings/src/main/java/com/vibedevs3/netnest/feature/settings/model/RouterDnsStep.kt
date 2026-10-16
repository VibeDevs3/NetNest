package com.vibedevs3.netnest.feature.settings.model

data class RouterDnsStep(
    val stepNumber: Int,
    val titleRes: Int,
    val descriptionRes: Int,
    val tipRes: Int? = null,
    val isCompleted: Boolean = false
)
