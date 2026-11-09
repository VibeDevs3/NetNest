package com.vibedevs3.netnest.feature.profiles.navigation

import kotlinx.serialization.Serializable

@Serializable
data class PairKidsAppRoute(
    val profileId: Int,
    val childName: String = ""
)
