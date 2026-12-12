package com.example.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateRepositoryTest {

    @Test
    fun testVersionComparison_NewerVersionAvailable() {
        assertTrue(isNewerVersion("1.0.0", "1.0.1"))
        assertTrue(isNewerVersion("1.0.1", "1.1.0"))
        assertTrue(isNewerVersion("1.0.1", "v2.0.0"))
        assertTrue(isNewerVersion("1.0", "1.0.1"))
        assertTrue(isNewerVersion("1.0.0", "1.0.0.1"))
    }

    @Test
    fun testVersionComparison_SameOrOlderVersion() {
        assertFalse(isNewerVersion("1.0.1", "1.0.1"))
        assertFalse(isNewerVersion("1.0.1", "v1.0.1"))
        assertFalse(isNewerVersion("1.0.1", "1.0.0"))
        assertFalse(isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(isNewerVersion("1.0.0", ""))
        assertFalse(isNewerVersion("1.0.0", "Tv"))
    }

    @Test
    fun testNormalizeVersion_StripsPrefixAndFindsNumber() {
        assertEquals("1.2.3", normalizeVersion("v1.2.3"))
        assertEquals("1.2.3", normalizeVersion("V1.2.3"))
        assertEquals("1.2.3", normalizeVersion("StreamTv v1.2.3"))
        assertNull(normalizeVersion("Tv"))
        assertNull(normalizeVersion(""))
    }
}
