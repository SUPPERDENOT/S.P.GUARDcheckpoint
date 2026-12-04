package com.superdenot.powerguard.ui.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.MainActivity
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class WidgetProviderRemoteViewsTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val populatedSnapshot = StoredWidgetSnapshot(
        telemetry = WidgetTelemetrySnapshot(
            currentMa = 1850,
            voltageMv = 4120,
            powerWatt = 7.4f,
            temperatureCelsius = 34.2f,
            sohPercent = 96f,
            sleepPercent = 88f,
            currentSparklineMa = listOf(1600f, 1720f, 1850f)
        ),
        benchmark = WidgetBenchmarkSnapshot(
            topChargerName = "Charger X",
            topSustainedPowerW = 12.4,
            stabilityPercent = 94
        ),
        palette = WidgetPalette.fallback()
    )

    private fun inflate(provider: InstrumentWidgetProvider, snapshot: StoredWidgetSnapshot): View {
        val view = provider.createRemoteViews(context, snapshot).apply(context, FrameLayout(context))
        val surface = view.findViewById<ImageView>(R.id.widget_surface)
        assertNotNull("Runtime RemoteViews must retain the primary widget surface", surface)
        assertTrue(
            "Runtime widget surface must use the single XML outer shell drawable",
            surface.drawable is GradientDrawable
        )
        return view
    }


    private fun dimensionDpToPx(value: String): Int {
        // Compiled XmlResourceParser values may be normalized to "dip" rather than "dp".
        val dp = value.removeSuffix("dip").removeSuffix("dp").toFloat()
        return (dp * context.resources.displayMetrics.density + 0.5f).toInt()
    }

    private fun assertRemoteViewsSafePreviewTree(root: View, label: String) {
        val allowedClasses = setOf(
            FrameLayout::class.java,
            LinearLayout::class.java,
            ImageView::class.java,
            TextView::class.java
        )
        var textViewCount = 0
        var shapeBackgroundCount = 0

        fun visit(view: View) {
            assertTrue(
                "$label contains non-RemoteViews-safe class ${view.javaClass.name}",
                view.javaClass in allowedClasses
            )
            view.background?.let { drawable ->
                assertTrue(
                    "$label must use only ColorDrawable or XML shape backgrounds, found ${drawable.javaClass.name}",
                    drawable is ColorDrawable || drawable is GradientDrawable
                )
                shapeBackgroundCount++
            }
            if (view is TextView) {
                assertTrue("$label contains an empty TextView", view.text.toString().isNotBlank())
                assertTrue(
                    "$label TextViews must not depend on compound drawable artwork",
                    view.compoundDrawables.all { it == null } &&
                        view.compoundDrawablesRelative.all { it == null }
                )
                textViewCount++
            }
            if (view is ImageView) {
                assertNotNull("$label ImageViews must have a static preview drawable", view.drawable)
                assertFalse("$label preview ImageViews must remain passive", view.hasOnClickListeners())
            }
            if (view is ViewGroup) {
                for (index in 0 until view.childCount) visit(view.getChildAt(index))
            }
        }

        visit(root)
        assertTrue("$label root must be a FrameLayout or LinearLayout", root is FrameLayout || root is LinearLayout)
        assertTrue(
            "$label root must use a simple XML shape background",
            root.background is GradientDrawable || root.background is ColorDrawable
        )
        assertTrue("$label must contain static text", textViewCount > 0)
        assertTrue("$label must contain pure shape/color backgrounds", shapeBackgroundCount > 0)
    }

    @Test
    fun applicationDoesNotSetThemeAndEveryRegisteredActivityDeclaresPowerGuardTheme() {
        val packageManager = context.packageManager
        val applicationInfo = packageManager.getApplicationInfo(context.packageName, 0)
        assertEquals(
            "Application theme must remain unset so the theme is scoped to activities",
            0,
            applicationInfo.theme
        )

        val activities = packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_ACTIVITIES)
            .activities
            .orEmpty()
        val appActivities = activities.filter {
            it.name.startsWith("${MainActivity::class.java.packageName}.")
        }
        assertFalse("Manifest must register at least one SPG activity", appActivities.isEmpty())

        appActivities.forEach { activity ->
            val activityInfo = packageManager.getActivityInfo(
                ComponentName(context, activity.name),
                0
            )
            assertEquals(
                "${activity.name} must explicitly retain Theme.PowerGuard",
                R.style.Theme_PowerGuard,
                activityInfo.theme
            )
        }
    }

    @Test
    fun manifestRegistersThreeResizableImmediateWidgetsWithIsolatedPreviewStrategies() {
        val providers = listOf(
            listOf(PrecisionTelemetryWidgetProvider::class.java, 2 to 2, true, true),
            listOf(TacticalHudWidgetProvider::class.java, 4 to 1, true, true),
            listOf(BentoDeckWidgetProvider::class.java, 4 to 2, true, true)
        )
        providers.forEach { entry ->
            val providerClass = entry[0] as Class<*>
            val size = entry[1] as Pair<Int, Int>
            val expectsPreviewImage = entry[2] as Boolean
            val expectsPreviewLayout = entry[3] as Boolean
            val receiver = context.packageManager.getReceiverInfo(
                ComponentName(context, providerClass),
                PackageManager.GET_META_DATA
            )
            assertTrue(receiver.enabled)
            assertTrue(receiver.exported)
            assertTrue("Widget receiver label must be available in the picker", receiver.loadLabel(context.packageManager).isNotBlank())
            val metadataId = receiver.metaData.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER)
            assertTrue(metadataId != 0)
            val parser = context.resources.getXml(metadataId)
            while (parser.eventType != XmlPullParser.START_TAG) parser.next()
            assertEquals("appwidget-provider", parser.name)
            val namespace = "http://schemas.android.com/apk/res/android"
            assertEquals("0", parser.getAttributeValue(namespace, "updatePeriodMillis"))
            assertEquals(3, parser.getAttributeIntValue(namespace, "resizeMode", 0))
            assertEquals(size.first.toString(), parser.getAttributeValue(namespace, "targetCellWidth"))
            assertEquals(size.second.toString(), parser.getAttributeValue(namespace, "targetCellHeight"))
            assertTrue(!parser.getAttributeValue(namespace, "minWidth").isNullOrBlank())
            assertTrue(!parser.getAttributeValue(namespace, "minHeight").isNullOrBlank())
            assertTrue(!parser.getAttributeValue(namespace, "minResizeWidth").isNullOrBlank())
            assertTrue(!parser.getAttributeValue(namespace, "minResizeHeight").isNullOrBlank())
            assertEquals(1, parser.getAttributeIntValue(namespace, "widgetCategory", 0))
            assertEquals("com.superdenot.powerguard.ui.widget.WidgetConfigActivity", parser.getAttributeValue(namespace, "configure"))

            val previewImageId = parser.getAttributeResourceValue(namespace, "previewImage", 0)
            val previewLayoutId = parser.getAttributeResourceValue(namespace, "previewLayout", 0)
            assertEquals("${providerClass.simpleName} previewImage strategy mismatch", expectsPreviewImage, previewImageId != 0)
            assertEquals("${providerClass.simpleName} previewLayout strategy mismatch", expectsPreviewLayout, previewLayoutId != 0)
            val initialLayoutId = parser.getAttributeResourceValue(namespace, "initialLayout", 0)
            assertTrue("initialLayout must resolve", initialLayoutId != 0)
            if (expectsPreviewLayout) {
                assertNotEquals(
                    "Static picker preview must remain separate from runtime RemoteViews layout",
                    initialLayoutId,
                    previewLayoutId
                )
            }
            if (expectsPreviewImage) assertNotNull(context.getDrawable(previewImageId))
            parser.close()
        }
    }

    @Test
    fun pickerLayoutsUseReferenceImageTextShapePreviewsAndKeepRuntimeLayoutsSeparate() {
        val providers = listOf(
            PrecisionTelemetryWidgetProvider::class.java,
            TacticalHudWidgetProvider::class.java,
            BentoDeckWidgetProvider::class.java
        )
        providers.forEach { providerClass ->
            val receiver = context.packageManager.getReceiverInfo(
                ComponentName(context, providerClass),
                PackageManager.GET_META_DATA
            )
            val metadataId = receiver.metaData.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER)
            val parser = context.resources.getXml(metadataId)
            while (parser.eventType != XmlPullParser.START_TAG) parser.next()
            val namespace = "http://schemas.android.com/apk/res/android"
            val previewLayoutId = parser.getAttributeResourceValue(namespace, "previewLayout", 0)
            val initialLayoutId = parser.getAttributeResourceValue(namespace, "initialLayout", 0)
            val providerMinWidth = parser.getAttributeValue(namespace, "minWidth")
            val providerMinHeight = parser.getAttributeValue(namespace, "minHeight")
            parser.close()

            assertTrue("previewLayout must resolve for ${providerClass.simpleName}", previewLayoutId != 0)
            assertTrue("initialLayout must resolve for ${providerClass.simpleName}", initialLayoutId != 0)
            assertNotEquals(
                "${providerClass.simpleName} must use a dedicated static picker layout",
                initialLayoutId,
                previewLayoutId
            )
            assertTrue("minWidth must be declared for ${providerClass.simpleName}", !providerMinWidth.isNullOrBlank())
            assertTrue("minHeight must be declared for ${providerClass.simpleName}", !providerMinHeight.isNullOrBlank())

            val expectedMinWidthPx = dimensionDpToPx(requireNotNull(providerMinWidth))
            val expectedMinHeightPx = dimensionDpToPx(requireNotNull(providerMinHeight))

            val previewInflated = LayoutInflater.from(context)
                .inflate(previewLayoutId, FrameLayout(context), false)
            assertEquals(
                "${providerClass.simpleName} preview root minWidth must match provider metadata",
                expectedMinWidthPx,
                previewInflated.minimumWidth
            )
            assertEquals(
                "${providerClass.simpleName} preview root minHeight must match provider metadata",
                expectedMinHeightPx,
                previewInflated.minimumHeight
            )
            assertRemoteViewsSafePreviewTree(previewInflated, providerClass.simpleName)

            val previewRemoteViews = RemoteViews(context.packageName, previewLayoutId)
                .apply(context, FrameLayout(context))
            assertRemoteViewsSafePreviewTree(previewRemoteViews, "${providerClass.simpleName} RemoteViews preview")

            val runtimeInflated = LayoutInflater.from(context)
                .inflate(initialLayoutId, FrameLayout(context), false)
            val primarySurface = runtimeInflated.findViewById<ImageView>(R.id.widget_surface)
            assertNotNull(
                "${providerClass.simpleName} runtime layout must retain its primary bitmap surface",
                primarySurface
            )
            assertNotNull(
                "${providerClass.simpleName} runtime surface must have its XML fallback before bitmap binding",
                primarySurface.drawable
            )
            assertEquals(
                "${providerClass.simpleName} runtime surface must preserve its existing scale behavior",
                ImageView.ScaleType.FIT_XY,
                primarySurface.scaleType
            )
        }
    }


    @Test
    fun tacticalHudPickerPreviewUsesStaticGraphiteCardAndProviderMetadata() {
        val root = LayoutInflater.from(context).inflate(
            R.layout.widget_tactical_hud_preview,
            FrameLayout(context),
            false
        )
        assertTrue("Tactical picker preview root must be a LinearLayout", root is LinearLayout)
        val linearRoot = root as LinearLayout
        assertEquals(dimensionDpToPx("300dp"), linearRoot.layoutParams.width)
        assertEquals(dimensionDpToPx("84dp"), linearRoot.layoutParams.height)
        assertEquals(dimensionDpToPx("280dp"), linearRoot.minimumWidth)
        assertEquals(dimensionDpToPx("72dp"), linearRoot.minimumHeight)
        assertTrue("Tactical picker preview must use a literal ColorDrawable background", linearRoot.background is ColorDrawable)
        assertEquals(Color.parseColor("#FF12161F"), (linearRoot.background as ColorDrawable).color)
        assertEquals("Tactical picker preview must contain two content groups", 2, linearRoot.childCount)

        val telemetry = linearRoot.getChildAt(0) as LinearLayout
        val battery = linearRoot.getChildAt(1) as LinearLayout
        assertEquals(3, telemetry.childCount)
        assertEquals(2, battery.childCount)
        assertEquals("TACTICAL HUD", (telemetry.getChildAt(0) as TextView).text.toString())
        assertEquals("— mA", (telemetry.getChildAt(1) as TextView).text.toString())
        assertEquals("— W · —°C", (telemetry.getChildAt(2) as TextView).text.toString())
        assertEquals("BATTERY", (battery.getChildAt(0) as TextView).text.toString())
        assertEquals("SOH — · SLEEP —", (battery.getChildAt(1) as TextView).text.toString())
        assertTrue("Preview must not use neon cyan text", telemetry.childrenAreNotCyan())
        assertFalse("Tactical preview content must remain passive", linearRoot.hasOnClickListeners())

        val receiver = context.packageManager.getReceiverInfo(
            ComponentName(context, TacticalHudWidgetProvider::class.java),
            PackageManager.GET_META_DATA
        )
        val metadataId = receiver.metaData.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER)
        val parser = context.resources.getXml(metadataId)
        while (parser.eventType != XmlPullParser.START_TAG) parser.next()
        val namespace = "http://schemas.android.com/apk/res/android"
        val previewImageId = parser.getAttributeResourceValue(namespace, "previewImage", 0)
        assertTrue("Tactical previewImage must resolve", previewImageId != 0)
        assertEquals("full_widget_preview", context.resources.getResourceEntryName(previewImageId))
        assertEquals(
            R.layout.widget_tactical_hud_preview,
            parser.getAttributeResourceValue(namespace, "previewLayout", 0)
        )
        assertEquals(
            R.layout.widget_tactical_hud,
            parser.getAttributeResourceValue(namespace, "initialLayout", 0)
        )
        assertEquals(0, parser.getAttributeIntValue(namespace, "updatePeriodMillis", -1))
        parser.close()
    }

    private fun ViewGroup.childrenAreNotCyan(): Boolean {
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child is TextView && child.currentTextColor == Color.parseColor("#FF00E5FF")) return false
            if (child is ViewGroup && !child.childrenAreNotCyan()) return false
        }
        return true
    }

    @Test
    fun allLauncherPreviewImagesDecodeAsRasterBitmaps() {
        val previews = listOf(
            PrecisionTelemetryWidgetProvider::class.java to (216 to 216),
            TacticalHudWidgetProvider::class.java to (750 to 216),
            BentoDeckWidgetProvider::class.java to (600 to 540)
        )
        previews.forEach { (providerClass, expectedSize) ->
            val receiver = context.packageManager.getReceiverInfo(
                ComponentName(context, providerClass),
                PackageManager.GET_META_DATA
            )
            val metadataId = receiver.metaData.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER)
            val parser = context.resources.getXml(metadataId)
            while (parser.eventType != XmlPullParser.START_TAG) parser.next()
            val namespace = "http://schemas.android.com/apk/res/android"
            val previewImageId = parser.getAttributeResourceValue(namespace, "previewImage", 0)
            assertTrue("previewImage must resolve for ${providerClass.simpleName}", previewImageId != 0)
            val rawPng = context.resources.openRawResource(previewImageId).use { it.readBytes() }
            assertTrue("PNG signature must be valid", rawPng.size >= 26 && rawPng[0] == 0x89.toByte() && rawPng[1] == 0x50.toByte() && rawPng[2] == 0x4E.toByte() && rawPng[3] == 0x47.toByte())
            assertEquals("PNG bit depth must be 8", 8, rawPng[24].toInt() and 0xFF)
            assertEquals("PNG color type must be truecolor with alpha (6)", 6, rawPng[25].toInt() and 0xFF)
            val bitmap = BitmapFactory.decodeResource(context.resources, previewImageId)
            assertNotNull("previewImage must decode as PNG bitmap for ${providerClass.simpleName}", bitmap)
            val decodedBitmap = requireNotNull(bitmap)
            assertEquals(expectedSize.first, decodedBitmap.width)
            assertEquals(expectedSize.second, decodedBitmap.height)
            decodedBitmap.recycle()
            parser.close()
        }
    }

    @Test
    fun precisionTelemetryBindsSohCurrentSparklinePowerAndPopupAction() {
        val view = inflate(PrecisionTelemetryWidgetProvider(), populatedSnapshot)

        assertEquals("96%", (view.findViewById<TextView>(R.id.soh_value)).text.toString())
        assertEquals("+1850 mA", view.findViewById<TextView>(R.id.current_value).text.toString())
        assertEquals("+7.4 W · 34.2°C", view.findViewById<TextView>(R.id.power_temperature).text.toString())
        assertNotNull(view.findViewById<View>(R.id.current_sparkline))
        assertEquals(ImageView.ScaleType.FIT_CENTER, view.findViewById<ImageView>(R.id.soh_arc).scaleType)
        assertTrue(view.findViewById<View>(R.id.action_popup_button).hasOnClickListeners())
        assertFalse(view.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        assertFalse(view.findViewById<View>(R.id.current_value).hasOnClickListeners())
        assertFalse(view.findViewById<View>(R.id.soh_arc).hasOnClickListeners())
    }

    @Test
    fun tacticalHudBindsSleepAndOnlyItsTwoActionButtonsAreClickable() {
        val view = inflate(TacticalHudWidgetProvider(), populatedSnapshot)

        val telemetryLine = view.findViewById<TextView>(R.id.telemetry_line_one)
        assertEquals("+1850mA · +7.4W · 34.2°C", telemetryLine.text.toString())
        assertEquals(1, telemetryLine.maxLines)
        assertEquals(10f, telemetryLine.textSize / context.resources.displayMetrics.scaledDensity, 0.1f)
        assertEquals(
            10,
            (view.findViewById<TextView>(R.id.action_popup_label).paddingStart /
                context.resources.displayMetrics.density).toInt()
        )
        assertEquals("Sleep 88%", view.findViewById<TextView>(R.id.telemetry_line_two).text.toString())
        assertTrue(view.findViewById<View>(R.id.action_popup_button).hasOnClickListeners())
        assertTrue(view.findViewById<View>(R.id.action_benchmark_button).hasOnClickListeners())
        assertFalse(view.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        assertFalse(view.findViewById<View>(R.id.telemetry_line_one).hasOnClickListeners())
        assertFalse(view.findViewById<View>(R.id.telemetry_line_two).hasOnClickListeners())
    }

    @Test
    fun bentoDeckBindsLeaderboardStabilityHealthAndTwoExplicitActions() {
        val view = inflate(BentoDeckWidgetProvider(), populatedSnapshot)

        assertEquals("+1850 mA", view.findViewById<TextView>(R.id.bento_current).text.toString())
        assertEquals("+7.4 W · 4.12 V", view.findViewById<TextView>(R.id.bento_power_voltage).text.toString())
        assertEquals("Siaga Benchmark", view.findViewById<TextView>(R.id.bento_charger_rank).text.toString())
        assertEquals("Uji 30d", view.findViewById<TextView>(R.id.bento_charger_stability).text.toString())
        assertEquals("SOH 96% · Sleep 88%", view.findViewById<TextView>(R.id.bento_health_sleep).text.toString())
        assertNotNull(view.findViewById<View>(R.id.bento_segmented_progress))
        assertTrue(view.findViewById<View>(R.id.action_popup_button).hasOnClickListeners())
        assertTrue(view.findViewById<View>(R.id.action_charger_button).hasOnClickListeners())
        assertFalse(view.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        assertFalse(view.findViewById<View>(R.id.bento_current).hasOnClickListeners())
        assertFalse(view.findViewById<View>(R.id.tile_top_left_background).hasOnClickListeners())
    }

    @Test
    fun bentoDeckFallsBackToTacticalHudBelow115DpAndKeepsBentoAtThreshold() {
        val provider = BentoDeckWidgetProvider()

        val compact = provider.createRemoteViewsForHeight(context, populatedSnapshot, 114)
            .apply(context, FrameLayout(context))
        assertNotNull(compact.findViewById<View>(R.id.telemetry_line_one))
        assertNull(compact.findViewById<View>(R.id.bento_current))
        assertNotNull(compact.findViewById<View>(R.id.action_popup_button))
        assertNotNull(compact.findViewById<View>(R.id.action_benchmark_button))

        val full = provider.createRemoteViewsForHeight(context, populatedSnapshot, 115)
            .apply(context, FrameLayout(context))
        assertNotNull(full.findViewById<View>(R.id.bento_current))
        assertNull(full.findViewById<View>(R.id.telemetry_line_one))
    }

    @Test
    fun providersExposeGearReentryAndConfigurableCardTapOnlyForRealWidgetIds() {
        val widgetId = 77
        val views = PrecisionTelemetryWidgetProvider()
            .createRemoteViews(
                context, populatedSnapshot, widgetId,
                WidgetConfig(cardTapAction = WidgetCardTapAction.ANALYSIS)
            )
            .apply(context, FrameLayout(context))
        assertTrue(views.findViewById<View>(R.id.widget_settings_button).hasOnClickListeners())
        assertTrue(views.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        assertFalse(views.findViewById<View>(R.id.current_value).hasOnClickListeners())
        views.findViewById<View>(R.id.widget_root).performClick()
        assertEquals(
            WidgetDeepLinkContract.ACTION_ANALYSIS,
            shadowOf(context.applicationContext as Application).nextStartedActivity
                .getStringExtra(WidgetDeepLinkContract.EXTRA_WIDGET_ACTION)
        )
    }

    @Test
    fun eachExplicitButtonLaunchesOnlyItsContractedDestination() {
        val app = context.applicationContext as Application
        val precision = inflate(PrecisionTelemetryWidgetProvider(), populatedSnapshot)
        precision.findViewById<View>(R.id.action_popup_button).performClick()
        assertEquals(
            WidgetDeepLinkContract.ACTION_POPUP_DETECTOR,
            shadowOf(app).nextStartedActivity.getStringExtra(WidgetDeepLinkContract.EXTRA_WIDGET_ACTION)
        )

        val tactical = inflate(TacticalHudWidgetProvider(), populatedSnapshot)
        tactical.findViewById<View>(R.id.action_popup_button).performClick()
        assertEquals(
            WidgetDeepLinkContract.ACTION_POPUP_DETECTOR,
            shadowOf(app).nextStartedActivity.getStringExtra(WidgetDeepLinkContract.EXTRA_WIDGET_ACTION)
        )
        tactical.findViewById<View>(R.id.action_benchmark_button).performClick()
        assertEquals(
            WidgetDeepLinkContract.ACTION_CHARGER_BENCHMARK_30D,
            shadowOf(app).nextStartedActivity.getStringExtra(WidgetDeepLinkContract.EXTRA_WIDGET_ACTION)
        )

        val bento = inflate(BentoDeckWidgetProvider(), populatedSnapshot)
        bento.findViewById<View>(R.id.action_popup_button).performClick()
        assertEquals(
            WidgetDeepLinkContract.ACTION_POPUP_DETECTOR,
            shadowOf(app).nextStartedActivity.getStringExtra(WidgetDeepLinkContract.EXTRA_WIDGET_ACTION)
        )
        bento.findViewById<View>(R.id.action_charger_button).performClick()
        assertEquals(
            WidgetDeepLinkContract.ACTION_CHARGER_BENCHMARK,
            shadowOf(app).nextStartedActivity.getStringExtra(WidgetDeepLinkContract.EXTRA_WIDGET_ACTION)
        )
    }

    @Test
    fun allProvidersRenderHonestEmptyFallbacks() {
        val empty = StoredWidgetSnapshot(
            telemetry = WidgetTelemetrySnapshot(),
            benchmark = WidgetBenchmarkSnapshot(),
            palette = WidgetPalette.fallback()
        )
        val precision = inflate(PrecisionTelemetryWidgetProvider(), empty)
        val tactical = inflate(TacticalHudWidgetProvider(), empty)
        val bento = inflate(BentoDeckWidgetProvider(), empty)

        assertEquals("--%", precision.findViewById<TextView>(R.id.soh_value).text.toString())
        assertEquals("— mA", precision.findViewById<TextView>(R.id.current_value).text.toString())
        assertEquals("Sleep --", tactical.findViewById<TextView>(R.id.telemetry_line_two).text.toString())
        assertEquals("Siaga Benchmark", bento.findViewById<TextView>(R.id.bento_charger_rank).text.toString())
        assertEquals("Uji 30d", bento.findViewById<TextView>(R.id.bento_charger_stability).text.toString())
    }

    @Test
    fun eachSnapshotWriteBroadcastsUpdateToAllThreeProvidersWithoutSchedulingWork() {
        val app = context.applicationContext as Application
        val store = WidgetSnapshotStore(context)

        store.updateTelemetry(WidgetTelemetrySnapshot(currentMa = 1800))
        store.updateBenchmark(WidgetBenchmarkSnapshot("Charger X", 12.4, 94))
        store.updateStandbyAudit(88.0)
        store.updateTheme(WidgetPalette.fallback())

        val broadcasts = shadowOf(app).broadcastIntents
        assertEquals(12, broadcasts.size)
        assertTrue(broadcasts.all { it.action == android.appwidget.AppWidgetManager.ACTION_APPWIDGET_UPDATE })
        broadcasts.chunked(3).forEach { group ->
            assertEquals(
                WidgetRefreshDispatcher.providerClasses.toSet(),
                group.mapNotNull { it.component?.className?.let { name ->
                    WidgetRefreshDispatcher.providerClasses.firstOrNull { type -> type.name == name }
                } }.toSet()
            )
            assertTrue(group.all {
                it.extras?.containsKey(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_IDS) == true
            })
        }
    }
    @Test
    fun batteryStatusMetricRendersOnlyWhenEnabledAndRespectsMetricVisibility() {
        val snapshot = populatedSnapshot.copy(
            telemetry = populatedSnapshot.telemetry.copy(
                batteryPercent = 84,
                batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
                isChargingStatusAvailable = true
            )
        )
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.BATTERY_STATUS, WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W),
            visibleMetrics = setOf(WidgetMetric.BATTERY_STATUS)
        )
        val view = PrecisionTelemetryWidgetProvider()
            .createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, config)
            .apply(context, FrameLayout(context))
        assertEquals("Status Baterai · 84% · Charging", view.findViewById<TextView>(R.id.battery_status_line).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.soh_panel).visibility)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.sparkline_metric_label).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.power_temperature).visibility)
    }

    @Test
    fun precisionSparklineMetricSelectorUpdatesSeriesIdentityAndKeepsSohRing() {
        val samples = mapOf(
            WidgetMetric.CURRENT_MA.name to listOf(1f, 2f),
            WidgetMetric.POWER_W.name to listOf(3f, 4f),
            WidgetMetric.TEMPERATURE_C.name to listOf(5f, 6f),
            WidgetMetric.VOLTAGE_V.name to listOf(7f, 8f)
        )
        val snapshot = populatedSnapshot.copy(telemetry = populatedSnapshot.telemetry.copy(sparklineSamples = samples))
        val options = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V)
        options.forEach { metric ->
            val view = PrecisionTelemetryWidgetProvider().createRemoteViews(
                context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID,
                WidgetConfig(primarySparklineMetric = metric)
            ).apply(context, FrameLayout(context))
            assertEquals(metric.label, view.findViewById<TextView>(R.id.sparkline_metric_label).text.toString())
            assertEquals(samples.getValue(metric.name), WidgetStyleResolver.sparklineSamples(metric, snapshot.telemetry))
            assertNotNull(view.findViewById<ImageView>(R.id.current_sparkline).drawable)
            assertEquals(View.VISIBLE, view.findViewById<View>(R.id.soh_panel).visibility)
        }
    }

    @Test
    fun bentoBottomLeftUsesNextEnabledMetricsWhenHealthMetricsAreHidden() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V, WidgetMetric.BATTERY_STATUS),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V, WidgetMetric.BATTERY_STATUS)
        )
        val view = BentoDeckWidgetProvider().createRemoteViews(
            context, populatedSnapshot, AppWidgetManager.INVALID_APPWIDGET_ID, config
        ).apply(context, FrameLayout(context))
        val fallback = view.findViewById<TextView>(R.id.bento_health_sleep)
        assertEquals(View.VISIBLE, fallback.visibility)
        assertTrue(fallback.text.toString().contains("Suhu"))
        assertTrue(fallback.text.toString().isNotBlank())
    }

    @Test
    fun actionPillsUseResolvedPaletteInsteadOfFixedDrawableColors() {
        val light = PrecisionTelemetryWidgetProvider().createRemoteViews(
            context, populatedSnapshot, AppWidgetManager.INVALID_APPWIDGET_ID,
            WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, accentPalette = WidgetAccentPalette.ELECTRIC_COBALT)
        ).apply(context, FrameLayout(context))
        val dark = PrecisionTelemetryWidgetProvider().createRemoteViews(
            context, populatedSnapshot, AppWidgetManager.INVALID_APPWIDGET_ID,
            WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK, accentPalette = WidgetAccentPalette.SPG_CYAN)
        ).apply(context, FrameLayout(context))
        assertEquals(0xFF1D4ED8.toInt(), light.findViewById<TextView>(R.id.action_popup_label).currentTextColor)
        assertEquals(WidgetStyleResolver.ELECTRIC_CYAN, dark.findViewById<TextView>(R.id.action_popup_label).currentTextColor)
        val lightStyle = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, accentPalette = WidgetAccentPalette.ELECTRIC_COBALT),
            populatedSnapshot.palette, null
        )
        val darkStyle = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK, accentPalette = WidgetAccentPalette.SPG_CYAN),
            populatedSnapshot.palette, null
        )
        val lightPill = WidgetActionPillRenderer.render(120, 28, lightStyle, 1f)
        val darkPill = WidgetActionPillRenderer.render(120, 28, darkStyle, 1f)
        assertNotEquals(lightPill.getPixel(60, 14), darkPill.getPixel(60, 14))
        assertEquals("Uji 30d", BentoDeckWidgetProvider().createRemoteViews(
            context, populatedSnapshot.copy(telemetry = populatedSnapshot.telemetry.copy(isCharging = false)),
            AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()
        ).apply(context, FrameLayout(context)).findViewById<TextView>(R.id.bento_charger_stability).text.toString())
    }


}
