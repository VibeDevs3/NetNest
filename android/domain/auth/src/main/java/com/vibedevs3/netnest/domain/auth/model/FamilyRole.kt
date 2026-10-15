package com.vibedevs3.netnest.domain.auth.model

/**
 * Stable domain enumeration of family roles / relationships for parent cloud profiles.
 *
 * @property storageKey The canonical lowercase string representation persisted in Supabase PostgreSQL.
 */
enum class FamilyRole(val storageKey: String) {
    FATHER("father"),
    MOTHER("mother"),
    GUARDIAN("guardian"),
    BROTHER("brother"),
    SISTER("sister"),
    OTHER("other");

    companion object {
        /**
         * Resolves a [FamilyRole] from its [storageKey] representation (case-insensitive).
         * Returns null if [key] is null, blank, or unmapped.
         */
        fun fromStorageKey(key: String?): FamilyRole? {
            if (key.isNullOrBlank()) return null
            val trimmed = key.trim()
            return entries.firstOrNull {
                it.storageKey.equals(trimmed, ignoreCase = true) || it.name.equals(trimmed, ignoreCase = true)
            }
        }
    }
}
