package com.vibedevs3.netnest.feature.profiles.model

import com.vibedevs3.netnest.core.ui.text.UiText

sealed interface ChildrenEvent {
    data object NavigateToConnectBox : ChildrenEvent
    data class ShowMessage(val message: UiText) : ChildrenEvent
}
