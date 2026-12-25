package com.superdenot.powerguard.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test

class PopupDetectorSimulationPackageFilterTest {
    @Test
    fun simulationExcludesAndroidSettingsSystemAndSafeOrOwnPackages() {
        assertEquals(
            listOf("com.example.one", "com.example.two"),
            filterSimulationPackages(
                listOf("android", "com.android.settings", "com.superdenot.powerguard", "com.example.one", "com.safe", "com.example.two"),
                ownPackage = "com.superdenot.powerguard",
                safePackages = setOf("com.safe")
            )
        )
    }
}
