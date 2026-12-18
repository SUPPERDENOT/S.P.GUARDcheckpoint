package com.superdenot.powerguard.ui.widget

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class WidgetConfigStoreTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test
    fun persistsAndDeletesOnlyTheRequestedWidgetConfiguration() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { temporaryFolder.newFile("spg_widget_configs.preferences_pb") }
            )
            val store = WidgetConfigStore(dataStore, Unit)
            val first = WidgetConfig(
                brightnessMode = WidgetBrightnessMode.DARK,
                accentPalette = WidgetAccentPalette.ELECTRIC_COBALT,
                backgroundOpacityPercent = 37,
                metricOrder = listOf(WidgetMetric.PEAK_SESSION, WidgetMetric.SOH_PERCENT, WidgetMetric.CURRENT_MA, WidgetMetric.POPUP_GUARD_STATUS),
                visibleMetrics = setOf(WidgetMetric.BATTERY_STATUS, WidgetMetric.SOH_PERCENT, WidgetMetric.CURRENT_MA, WidgetMetric.PEAK_SESSION, WidgetMetric.POPUP_GUARD_STATUS),
                primarySparklineMetric = WidgetMetric.POWER_W,
                cardTapAction = WidgetCardTapAction.OFF,
                frameStyle = WidgetFrameStyle.NONE
            )
            val second = WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT)
            val gradient = WidgetConfig(
                brightnessMode = WidgetBrightnessMode.LIGHT,
                accentPalette = WidgetAccentPalette.SPG_CYAN,
                backgroundOpacityPercent = 15,
                frameStyle = WidgetFrameStyle.GRADIENT_RIM
            )
            val refresh = WidgetConfig(cardTapAction = WidgetCardTapAction.REFRESH_WIDGET)
            store.save(101, first)
            store.save(202, second)
            store.save(303, gradient)
            store.save(404, refresh)

            assertEquals(first.normalized(), store.read(101))
            assertEquals(WidgetCardTapAction.OFF, store.read(101).cardTapAction)
            assertEquals(WidgetFrameStyle.NONE, store.read(101).frameStyle)
            assertTrue(store.read(101).visibleMetrics.contains(WidgetMetric.PEAK_SESSION))
            assertEquals(listOf(WidgetMetric.SOH_PERCENT, WidgetMetric.CURRENT_MA, WidgetMetric.BATTERY_STATUS), store.read(101).orderedVisibleMetrics())
            assertEquals(second.normalized(), store.read(202))
            assertEquals(gradient.normalized(), store.read(303))
            assertEquals(refresh.normalized(), store.read(404))
            assertEquals(WidgetFrameStyle.GRADIENT_RIM, store.read(303).frameStyle)
            assertEquals(WidgetCardTapAction.REFRESH_WIDGET, store.read(404).cardTapAction)
            assertEquals(WidgetCardTapAction.REFRESH_WIDGET,
                store.read(404).forProvider(BentoDeckWidgetProvider::class.java.name).cardTapAction)

            store.delete(intArrayOf(101))
            assertEquals(WidgetConfig(), store.read(101))
            assertEquals(second.normalized(), store.read(202))
            assertEquals(gradient.normalized(), store.read(303))
        } finally {
            scope.cancel()
        }
    }
}
