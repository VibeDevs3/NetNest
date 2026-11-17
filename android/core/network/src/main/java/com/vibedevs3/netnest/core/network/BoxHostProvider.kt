package com.vibedevs3.netnest.core.network

/**
 * Provides the active NetNest Box Base URL (e.g. "http://192.168.0.171:8000/api/v1/").
 * Implemented by the data layer (DataStore) and consumed by network interceptors.
 */
interface BoxHostProvider {
    /**
     * Returns the active base URL or null if not yet configured.
     */
    fun getBaseUrl(): String?

    /**
     * Sets an in-memory candidate base URL used during pairing/setup
     * before credentials and pairing are confirmed in persistent storage.
     */
    fun setCandidateBaseUrl(url: String?)

    /**
     * Returns the candidate base URL, if any.
     */
    fun getCandidateBaseUrl(): String?
}
