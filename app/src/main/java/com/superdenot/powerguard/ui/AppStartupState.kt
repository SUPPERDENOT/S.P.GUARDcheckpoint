package com.superdenot.powerguard.ui

/**
 * The exact permission predicate used by Overview's Kesiapan Sistem summary.
 * Usage access remains part of that existing readiness contract.
 */
internal fun isSystemReadinessGranted(
    notificationPermissionGranted: Boolean,
    batteryOptimizationIgnored: Boolean,
    usageAccessGranted: Boolean
): Boolean = notificationPermissionGranted && batteryOptimizationIgnored && usageAccessGranted

internal fun shouldShowInitialPermissionSetup(
    systemReadinessGranted: Boolean,
    dismissedThisSession: Boolean,
    manuallyRequested: Boolean = false
): Boolean = manuallyRequested || (!systemReadinessGranted && !dismissedThisSession)

internal enum class MonitoringHeaderStatus(val label: String) {
    ACTIVE("Aktif"),
    INACTIVE("Nonaktif"),
    PERMISSION_REQUIRED("Perlu Izin")
}

internal fun resolveMonitoringHeaderStatus(
    monitoringEnabled: Boolean,
    systemReadinessGranted: Boolean
): MonitoringHeaderStatus = when {
    !monitoringEnabled -> MonitoringHeaderStatus.INACTIVE
    !systemReadinessGranted -> MonitoringHeaderStatus.PERMISSION_REQUIRED
    else -> MonitoringHeaderStatus.ACTIVE
}
