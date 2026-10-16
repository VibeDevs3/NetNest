package com.vibedevs3.netnest.feature.profiles

import com.vibedevs3.netnest.core.ui.text.UiText

sealed interface ProfilesEvent {
    data object NavigateToConnectBox : ProfilesEvent
    data class ShowMessage(val message: UiText) : ProfilesEvent
}
