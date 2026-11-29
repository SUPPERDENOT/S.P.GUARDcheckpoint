package com.superdenot.powerguard.domain.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUsageHomeLauncherFilterTest {
    @Test
    fun excludesHomeLauncherPackagesAndThePowerGuardApp() {
        val homePackages = setOf("com.android.launcher3", "com.vendor.home")
        assertFalse(isEligible24HourAppPackage("com.android.launcher3", "com.superdenot.powerguard", homePackages))
        assertFalse(isEligible24HourAppPackage("com.vendor.home", "com.superdenot.powerguard", homePackages))
        assertFalse(isEligible24HourAppPackage("com.transsion.itel.launcher", "com.superdenot.powerguard", homePackages))
        assertFalse(isEligible24HourAppPackage("com.miui.home", "com.superdenot.powerguard", homePackages))
        assertFalse(isEligible24HourAppPackage("com.sec.android.app.launcher", "com.superdenot.powerguard", homePackages))
        assertFalse(isEligible24HourAppPackage("com.example.custom.launcher", "com.superdenot.powerguard", homePackages))
        assertFalse(isEligible24HourAppPackage("com.superdenot.powerguard", "com.superdenot.powerguard", homePackages))
        assertTrue(isEligible24HourAppPackage("com.example.reader", "com.superdenot.powerguard", homePackages))
    }
}
