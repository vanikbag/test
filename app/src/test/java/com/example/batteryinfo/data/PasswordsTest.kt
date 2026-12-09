package com.example.batteryinfo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordsTest {

    @Test
    fun defaultPasswordWorksWhenHashIsBlank() {
        assertTrue(Passwords.check("", "admin"))
        assertFalse(Passwords.check("", "not-admin"))
    }

    @Test
    fun hashIsStableAndVerifiable() {
        val hash = Passwords.hash("secret")
        assertEquals(hash, Passwords.hash("secret"))
        assertTrue(Passwords.check(hash, "secret"))
        assertFalse(Passwords.check(hash, "Secret"))
    }

    @Test
    fun knownLegacyHashStillMatches() {
        // SHA-256("masterio-v1" + "admin")
        assertEquals(
            "e282d54cef9a72fc55e2b1734c24071c59e8d43e648950be6712ed686ac5ee39",
            Passwords.hash("admin")
        )
    }
}
