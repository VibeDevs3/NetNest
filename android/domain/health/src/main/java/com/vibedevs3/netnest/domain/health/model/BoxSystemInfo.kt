package com.vibedevs3.netnest.domain.health.model

/**
 * Global filtering state as reported by the box.
 *
 * A pause is server-authoritative: [pausedUntil] is persisted on the box and
 * protection returns on its own even if the app is closed.
 *
 * @property enabled Whether the DNS engine is currently applying filtering.
 * @property pausedUntil ISO-8601 instant at which a temporary pause expires,
 * or null when no pause is scheduled.
 */
data class FilteringState(
    val enabled: Boolean,
    val pausedUntil: String? = null
) {
    /** True when the box has a pending, timed pause. */
    val hasScheduledPause: Boolean
        get() = pausedUntil != null

    companion object {
        val UNKNOWN = FilteringState(enabled = true, pausedUntil = null)
    }
}

/**
 * Appliance identity and DNS diagnostics for the dashboard status strip.
 *
 * @property dnsLatencyMs Median of three real resolver probes. Null when the
 * probe could not complete; never zero-inflated.
 * @property lastActivitySyncAt ISO-8601 instant of the last successful DNS log sync.
 */
data class BoxSystemInfo(
    val boxName: String,
    val lanIp: String? = null,
    val dnsPort: Int = 53,
    val dnsEngineVersion: String? = null,
    val dnsLatencyMs: Int? = null,
    val filtering: FilteringState = FilteringState.UNKNOWN,
    val lastActivitySyncAt: String? = null,
    val boxModel: String? = null,
    val firmwareVersion: String? = null
)
