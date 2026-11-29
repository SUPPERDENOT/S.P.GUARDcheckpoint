package com.superdenot.powerguard.ui.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PopupDetectorSheetLayoutTest {
    @Test
    fun compactHeaderAndTimelineSpacingStayWithinTheApprovedRange() {
        assertTrue(POPUP_HEADER_VERTICAL_SPACING_DP in 6f..8f)
        assertTrue(POPUP_TIMELINE_VERTICAL_SPACING_DP in 6f..8f)
        assertEquals(32f, POPUP_SIMULATION_VISUAL_HEIGHT_DP, 0f)
    }

    @Test
    fun footerShowsActiveSuspectCountAsOneLineSummary() {
        assertEquals(
            "0 indikasi aktif · 24 jam",
            popupTimelineFooterSummary(
                hasUsagePermission = true,
                isLoadingArchive = false,
                isScanning = false,
                hasActivityData = true,
                activeSuspectCount = 0
            )
        )
        assertEquals(
            "3 indikasi aktif · 24 jam",
            popupTimelineFooterSummary(
                hasUsagePermission = true,
                isLoadingArchive = false,
                isScanning = false,
                hasActivityData = true,
                activeSuspectCount = 3
            )
        )
    }

    @Test
    fun footerSummaryKeepsUnavailableAndBusyStatesHonest() {
        assertEquals(
            "Akses penggunaan nonaktif",
            popupTimelineFooterSummary(false, false, false, false, 0)
        )
        assertEquals(
            "Memuat arsip...",
            popupTimelineFooterSummary(true, true, false, true, 0)
        )
        assertEquals(
            "Memindai aktivitas...",
            popupTimelineFooterSummary(true, false, true, true, 0)
        )
        assertEquals(
            "Data 24 jam belum tersedia",
            popupTimelineFooterSummary(true, false, false, false, 0)
        )
    }
}
