package com.vibedevs3.netnest.domain.auth.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class FamilyRoleTest {

    @Test
    fun `fromStorageKey resolves exact storage keys`() {
        assertEquals(FamilyRole.FATHER, FamilyRole.fromStorageKey("father"))
        assertEquals(FamilyRole.MOTHER, FamilyRole.fromStorageKey("mother"))
        assertEquals(FamilyRole.GUARDIAN, FamilyRole.fromStorageKey("guardian"))
        assertEquals(FamilyRole.BROTHER, FamilyRole.fromStorageKey("brother"))
        assertEquals(FamilyRole.SISTER, FamilyRole.fromStorageKey("sister"))
        assertEquals(FamilyRole.OTHER, FamilyRole.fromStorageKey("other"))
    }

    @Test
    fun `fromStorageKey resolves case-insensitively and with whitespace`() {
        assertEquals(FamilyRole.FATHER, FamilyRole.fromStorageKey(" Father "))
        assertEquals(FamilyRole.MOTHER, FamilyRole.fromStorageKey("MOTHER"))
        assertEquals(FamilyRole.GUARDIAN, FamilyRole.fromStorageKey("guardian\n"))
        assertEquals(FamilyRole.BROTHER, FamilyRole.fromStorageKey("Brother"))
    }

    @Test
    fun `fromStorageKey resolves enum names directly`() {
        assertEquals(FamilyRole.FATHER, FamilyRole.fromStorageKey("FATHER"))
        assertEquals(FamilyRole.SISTER, FamilyRole.fromStorageKey("SISTER"))
        assertEquals(FamilyRole.OTHER, FamilyRole.fromStorageKey("OTHER"))
    }

    @Test
    fun `fromStorageKey returns null for null blank or unknown keys`() {
        assertNull(FamilyRole.fromStorageKey(null))
        assertNull(FamilyRole.fromStorageKey(""))
        assertNull(FamilyRole.fromStorageKey("   "))
        assertNull(FamilyRole.fromStorageKey("uncle"))
        assertNull(FamilyRole.fromStorageKey("invalid_key"))
    }
}
