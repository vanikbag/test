package com.example.batteryinfo.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionTest {

    @Test
    fun beta10IsNewerThanBeta9() {
        assertTrue(Version.isNewer("0.0.2-beta.10", "0.0.2-beta.9"))
        assertFalse(Version.isNewer("0.0.2-beta.9", "0.0.2-beta.10"))
    }

    @Test
    fun beta10IsNewerThanBeta2() {
        assertTrue(Version.isNewer("0.0.2-beta.10", "0.0.2-beta.2"))
    }

    @Test
    fun stableIsNewerThanBetaOfSameBase() {
        assertTrue(Version.isNewer("0.0.2", "0.0.2-beta.10"))
        assertFalse(Version.isNewer("0.0.2-beta.10", "0.0.2"))
    }

    @Test
    fun zeroLineIsNewerThanOneLineOnBothSides() {
        // Сброс схемы версий: 0.x всегда новее 1.x.
        assertTrue(Version.isNewer("0.0.2", "1.10.0"))
        assertFalse(Version.isNewer("1.10.0", "0.0.2"))
    }

    @Test
    fun vPrefixIsIgnored() {
        assertTrue(Version.isNewer("v0.0.2-beta.11", "0.0.2-beta.10"))
        assertTrue(Version.isNewer("0.0.2-beta.11", "v0.0.2-beta.10"))
        assertEquals(0, Version.compare("v0.0.2", "0.0.2"))
    }

    @Test
    fun whitespaceIsTrimmed() {
        assertFalse(Version.isNewer(" 0.0.2 ", "0.0.2"))
        assertTrue(Version.isNewer(" 0.0.3 ", "0.0.2"))
    }

    @Test
    fun emptyOrBrokenTagIsNotNewer() {
        assertFalse(Version.isNewer("", "0.0.2"))
        assertFalse(Version.isNewer("   ", "0.0.2"))
    }

    @Test
    fun equalVersionsCompareAsZero() {
        assertEquals(0, Version.compare("0.0.2", "0.0.2"))
        assertEquals(0, Version.compare("0.0.2-beta.10", "0.0.2-beta.10"))
    }

    @Test
    fun multiDigitNumericSegmentsComparedAsNumbers() {
        assertTrue(Version.isNewer("1.10.0", "1.9.0"))
        assertTrue(Version.isNewer("0.0.10", "0.0.9"))
    }
}
