package com.vibedevs3.netnest.domain.health.repository

import com.vibedevs3.netnest.domain.health.model.BoxHealth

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
     * Retrieves the live global DNS filtering protection status from the Box.
     */
    suspend fun getFilteringStatus(): Result<Boolean>

    /**
     * Updates the global DNS filtering protection status on the Box.
     */
    suspend fun setFilteringStatus(enabled: Boolean): Result<Boolean>
}
