package com.vibedevs3.netnest.domain.auth.repository

/**
 * Domain repository contract for uploading and managing user profile avatars in cloud storage.
 */
interface AvatarStorageRepository {
    /**
     * Uploads the compressed avatar [imageBytes] into user-isolated cloud storage for [userId].
     * Returns the authenticated URL on success.
     */
    suspend fun uploadAvatar(userId: String, imageBytes: ByteArray): Result<String>
}
