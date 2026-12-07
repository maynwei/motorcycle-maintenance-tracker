package com.motorcycletracker

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Milestone 1 smoke unit test verifying the JVM test runner works cleanly.
 */
class BootstrapUnitTest {
    @Test
    fun appVersionMetadata_isConsistent() {
        assertEquals("com.motorcycletracker", AppConfigInfo.APPLICATION_ID)
    }
}

private object AppConfigInfo {
    const val APPLICATION_ID = "com.motorcycletracker"
}
