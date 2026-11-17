package com.vibedevs3.netnest.domain.health.repository

import com.vibedevs3.netnest.domain.health.model.AvailableWifiNetwork
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.model.BoxSystemInfo
import com.vibedevs3.netnest.domain.health.model.FilteringState

/**
 * Repository interface for probing and observing NetNest Box system health.
 */
interface HealthRepository {
    /**
     * Probes the health endpoint on the specified candidate Box Base URL.
     * @param candidateBaseUrl normalized URL string (e.g. "http://192.168.0.171:8000/api/v1/")
     */
    suspend fun probeHealth(candidateBaseUrl: String): Result<BoxHealth>

    /**
     * Latency-tolerant health probe used for LAN sweeping and setup-hotspot
     * polling, where dozens of endpoints are probed in parallel and a slow
     * non-Box host must not consume the whole discovery budget.
     *
     * Defaults to [probeHealth] so test fakes keep working unchanged.
     */
    suspend fun probeHealthFast(
        candidateBaseUrl: String,
        timeoutMs: Long = 900L
    ): Result<BoxHealth> = probeHealth(candidateBaseUrl)

    /**
     * Retrieves the live global DNS filtering protection status from the Box.
     */
    suspend fun getFilteringStatus(): Result<Boolean>

    /**
     * Updates the global DNS filtering protection status on the Box.
     */
    suspend fun setFilteringStatus(enabled: Boolean): Result<Boolean>

    /**
     * Retrieves filtering state including any server-authoritative pause.
     */
    suspend fun getFilteringState(): Result<FilteringState>

    /**
     * Temporarily pauses filtering for [durationMinutes]. The box persists the
     * expiry and restores protection automatically.
     */
    suspend fun pauseFiltering(durationMinutes: Int): Result<FilteringState>

    /**
     * Restores filtering immediately and clears any pending pause.
     */
    suspend fun resumeFiltering(): Result<FilteringState>

    /**
     * Retrieves appliance identity and DNS diagnostics.
     */
    suspend fun getSystemInfo(): Result<BoxSystemInfo>

    /**
     * Executes a full factory reset on the Box appliance, wiping all local data,
     * child profiles, rules, schedules, and admin credentials.
     */
    suspend fun factoryReset(): Result<Unit>

    /**
     * Scans for available 2.4 GHz Wi-Fi networks in vicinity (NetNest Lite).
     */
    suspend fun scanWifi(): Result<List<AvailableWifiNetwork>>

    /**
     * Provisions Wi-Fi credentials to the appliance (NetNest Lite).
     */
    suspend fun configureWifi(ssid: String, password: String): Result<Unit>
}
