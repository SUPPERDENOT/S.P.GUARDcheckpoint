package com.superdenot.powerguard.ui.analytics

/**
 * The shared navigation contract for a pending Quick Settings tile launch.
 * MainActivity and AnalyticsScreen use these destinations before acknowledging the request.
 */
internal data class PopupDetectorLaunchRoute(
    val bottomNavigationTab: Int = 2,
    val analyticsSubTab: Int = 2,
    val opensDetectorSheet: Boolean = true
)

internal fun popupDetectorLaunchRoute(requestId: Int): PopupDetectorLaunchRoute? =
    PopupDetectorLaunchRoute().takeIf { requestId > 0 }

internal fun resolveInitialAnalyticsSubTab(
    availableTabs: List<Int>,
    initialSubTab: Int,
    popupDetectorRequestId: Int
): Int =
    popupDetectorLaunchRoute(popupDetectorRequestId)?.analyticsSubTab
        ?.takeIf { it in availableTabs }
        ?: initialSubTab.takeIf { it in availableTabs }
        ?: availableTabs.first()

/**
 * Monotonic tile-launch request state. A request is pending only until the
 * matching screen acknowledges it; stale acknowledgements cannot consume a newer request.
 */
internal data class PopupDetectorOpenTrigger(
    val lastIssuedRequestId: Int = 0,
    val consumedRequestId: Int = 0
) {
    val pendingRequestId: Int
        get() = lastIssuedRequestId.takeIf { it > consumedRequestId } ?: 0

    fun issue(): PopupDetectorOpenTrigger =
        copy(lastIssuedRequestId = lastIssuedRequestId + 1)

    fun consume(requestId: Int): PopupDetectorOpenTrigger =
        if (requestId != 0 && requestId == pendingRequestId) {
            copy(consumedRequestId = requestId)
        } else {
            this
        }
}
