package com.vibedevs3.netnest.core.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Notifier for lifecycle events of the local NetNest Box connection session.
 * Emits when the box invalidates the active admin token (e.g., HTTP 401 or session epoch bumped).
 */
interface BoxSessionNotifier {
    val sessionExpiredEvents: Flow<Unit>
    fun notifySessionExpired()
}

@Singleton
class DefaultBoxSessionNotifier @Inject constructor() : BoxSessionNotifier {
    private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val sessionExpiredEvents: Flow<Unit> = _events.asSharedFlow()

    override fun notifySessionExpired() {
        _events.tryEmit(Unit)
    }
}
