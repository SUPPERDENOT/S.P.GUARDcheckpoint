package com.superdenot.powerguard.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppStartupStateTest {

    @Test
    fun freshLaunchAutomaticallyShowsSetupWhenReadinessIsMissing() {
        assertTrue(shouldShowInitialPermissionSetup(false, false))
    }

    @Test
    fun freshLaunchDoesNotShowSetupWhenReadinessIsComplete() {
        assertFalse(shouldShowInitialPermissionSetup(true, false))
    }

    @Test
    fun continueActionDismissesSetupForTheCurrentSessionOnly() {
        val dismissedThisSession = true
        assertFalse(shouldShowInitialPermissionSetup(false, dismissedThisSession))
        assertTrue(shouldShowInitialPermissionSetup(false, dismissedThisSession = false))
    }

    @Test
    fun settingsCanExplicitlyReopenSetupEvenWhenReadinessIsComplete() {
        assertTrue(
            shouldShowInitialPermissionSetup(
                systemReadinessGranted = true,
                dismissedThisSession = true,
                manuallyRequested = true
            )
        )
    }

    @Test
    fun readinessRequiresNotificationBatteryOptimizationAndUsageAccess() {
        assertTrue(isSystemReadinessGranted(true, true, true))
        assertFalse(isSystemReadinessGranted(false, true, true))
        assertFalse(isSystemReadinessGranted(true, false, true))
        assertFalse(isSystemReadinessGranted(true, true, false))
    }

    @Test
    fun headerPillIsNonaktifWhenMonitoringIsOffEvenIfPermissionsAreMissing() {
        assertEquals(
            MonitoringHeaderStatus.INACTIVE,
            resolveMonitoringHeaderStatus(false, false)
        )
        assertEquals("Nonaktif", MonitoringHeaderStatus.INACTIVE.label)
    }

    @Test
    fun headerPillRequestsPermissionWhenMonitoringIsOnButReadinessIsMissing() {
        assertEquals(
            MonitoringHeaderStatus.PERMISSION_REQUIRED,
            resolveMonitoringHeaderStatus(true, false)
        )
        assertEquals("Perlu Izin", MonitoringHeaderStatus.PERMISSION_REQUIRED.label)
    }

    @Test
    fun headerPillIsAktifOnlyWhenMonitoringAndReadinessAreBothEnabled() {
        assertEquals(
            MonitoringHeaderStatus.ACTIVE,
            resolveMonitoringHeaderStatus(true, true)
        )
        assertEquals("Aktif", MonitoringHeaderStatus.ACTIVE.label)
    }
}
