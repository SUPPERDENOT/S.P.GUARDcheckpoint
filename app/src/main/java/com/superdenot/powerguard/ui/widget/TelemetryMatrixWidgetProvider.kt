package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import kotlin.math.roundToInt

/** DIAGNOSTIK: ordered companion telemetry with a dedicated frame, divider, and responsive text system. */
class TelemetryMatrixWidgetProvider : InstrumentWidgetProvider() {
    override val configIntentUsesWidgetDataUri = true
    override val resizeBaseWidthDp = 180
    override val resizeBaseHeightDp = 110

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())

    override fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig
    ): RemoteViews {
        val effective = config.forProvider(javaClass.name)
        val metrics = effective.orderedVisibleMetrics().take(4)
        val telemetry = snapshot.telemetry.normalizedForDisplay()
        val dimensions = DiagnosticWidgetSizeResolver.dimensions(context, appWidgetId)
        val footprint = DiagnosticWidgetSizeResolver.footprint(dimensions.widthDp)
        val compact = footprint == DiagnosticWidgetFootprint.TWO_BY_TWO
        val hero = metrics.size == 2
        val stackedHero = hero && compact
        val layout = if (stackedHero) R.layout.widget_telemetry_matrix_two else R.layout.widget_telemetry_matrix
        val colors = DiagnosticWidgetStyleResolver.resolve(
            effective, snapshot.palette, telemetry.temperatureCelsius
        )
        val rawMetrics = metrics.map { metric ->
            val (value, subtitle) = when (metric) {
                WidgetMetric.CHARGING_ETA, WidgetMetric.BATTERY_ETA -> etaPresentation(metric, telemetry)
                WidgetMetric.BATTERY_STATUS -> diagnosticBatteryStatusPresentation(telemetry)
                else -> diagnosticMetricValue(metric, telemetry) to ""
            }
            DiagnosticMetricText(
                metric = metric,
                label = diagnosticMetricLabel(metric),
                value = value.ifBlank { WidgetTelemetryFormatter.PLACEHOLDER_DASH },
                subtitle = subtitle
            )
        }
        val density = context.resources.displayMetrics.density
        val doubleRim = effective.frameStyle == WidgetFrameStyle.DOUBLE_RIM
        val additionalHorizontalInset = if (doubleRim) 4f else 0f
        val slotIsFullWidth = metrics.mapIndexed { index, _ ->
            stackedHero || (metrics.size == 3 && index == 2)
        }
        val slotAvailableWidths = metrics.mapIndexed { index, _ ->
            DiagnosticWidgetTextSizer.availableWidthPx(
                dimensions.widthDp, density, footprint, hero = stackedHero,
                additionalHorizontalInsetDp = additionalHorizontalInset,
                fullWidth = !stackedHero && metrics.size == 3 && index == 2
            )
        }
        val statusViewIds = listOf(
            R.id.matrix_metric_1_status_value, R.id.matrix_metric_2_status_value,
            R.id.matrix_metric_3_status_value, R.id.matrix_metric_4_status_value
        )
        val renderedMetrics = rawMetrics.mapIndexed { index, metric ->
            val value = if (metric.value == DiagnosticWidgetTextSizer.CALCULATING_FULL) {
                if (metrics.size == 4 && DiagnosticWidgetTextSizer.isNarrowFourCellWidth(dimensions.widthDp)) {
                    // Preserve the compact copy for a genuinely narrow four-cell 2×2 footprint.
                    DiagnosticWidgetTextSizer.CALCULATING_COMPACT
                } else {
                    // A 3×2 launcher can report 250–260dp while the visual footprint bucket
                    // still says TWO_BY_TWO; decide those cells by their actual native text width.
                    DiagnosticWidgetTextSizer.resolveCalculatingLabel(
                        context, layout, statusViewIds[index], slotAvailableWidths[index], footprint
                    )
                }
            } else metric.value
            metric.copy(value = value)
        }
        val fontSelections = renderedMetrics.mapIndexed { index, metric ->
            DiagnosticWidgetTextSizer.select(
                context, listOf(metric.value), slotAvailableWidths[index], footprint,
                hero = hero || slotIsFullWidth[index]
            )
        }
        val labelSizes = metrics.indices.map { index ->
            val metric = renderedMetrics[index]
            val calculatingBottomInCompactThreeGrid = compact && metrics.size == 3 && index == 2 &&
                (metric.value == DiagnosticWidgetTextSizer.CALCULATING_FULL ||
                    metric.value == DiagnosticWidgetTextSizer.CALCULATING_COMPACT)
            if (calculatingBottomInCompactThreeGrid) 8f
            else DiagnosticWidgetTextSizer.labelSizeSp(footprint, hero || slotIsFullWidth[index])
        }
        val subtitleSize = when (footprint) {
            DiagnosticWidgetFootprint.TWO_BY_TWO -> 8f
            DiagnosticWidgetFootprint.THREE_BY_TWO -> 8.5f
            DiagnosticWidgetFootprint.FOUR_BY_TWO -> 9f
        }
        val availableCellHeights = renderedMetrics.map { metric ->
            val isCalculating = metric.value == DiagnosticWidgetTextSizer.CALCULATING_FULL ||
                metric.value == DiagnosticWidgetTextSizer.CALCULATING_COMPACT
            val cellVerticalPaddingDp = when {
                isCalculating -> 0f
                stackedHero -> 2f
                compact -> 1f
                else -> 3f
            }
            // Reserve the thin gaps used by the centered label/status/subtitle group.
            val interlineGapDp = when {
                metric.subtitle.isEmpty() -> 0f
                isCalculating -> 2f
                else -> 1f
            }
            DiagnosticWidgetTextSizer.availableCellHeightPx(
                dimensions.heightDp, density,
                additionalVerticalInsetDp = if (doubleRim) 8f else 0f,
                cellVerticalPaddingDp = cellVerticalPaddingDp + interlineGapDp / 2f
            )
        }
        val resolvedMetricLayouts = renderedMetrics.mapIndexed { index, metric ->
            val availableWidth = slotAvailableWidths[index]
            val labelSize = labelSizes[index]
            if (metric.subtitle.isEmpty()) {
                metric to null
            } else {
                val calculatingBottomThreeMetric = metrics.size == 3 && index == 2 &&
                    (metric.value == DiagnosticWidgetTextSizer.CALCULATING_FULL ||
                        metric.value == DiagnosticWidgetTextSizer.CALCULATING_COMPACT)
                val measured = DiagnosticWidgetTextSizer.selectThreeLineTypography(
                    context, metric.label, metric.value, metric.subtitle,
                    availableWidth, availableCellHeights[index], footprint, labelSize,
                    subtitleSize, hero = hero || slotIsFullWidth[index],
                    minimumValueSp = if (calculatingBottomThreeMetric) 6f else 8f
                )
                if (measured.overflowsVertically && !calculatingBottomThreeMetric) {
                    val fallbackValue = if (metric.metric == WidgetMetric.BATTERY_STATUS) {
                        diagnosticBatteryStatusFallbackValue(metric.value, metric.subtitle)
                    } else metric.value
                    val fallbackTypography = DiagnosticWidgetTextSizer.selectThreeLineTypography(
                        context, metric.label, fallbackValue, "",
                        availableWidth, availableCellHeights[index], footprint, labelSize,
                        subtitleSize, hero = hero || slotIsFullWidth[index]
                    )
                    metric.copy(value = fallbackValue, subtitle = "") to fallbackTypography
                } else {
                    metric to measured
                }
            }
        }
        val stamp = DiagnosticWidgetTimestamp.format(snapshot.updatedAtMillis)
        val frameWidthPx = (dimensions.widthDp * density).roundToInt().coerceAtLeast(1)
        val frameHeightPx = (dimensions.heightDp * density).roundToInt().coerceAtLeast(1)
        val outerRadiusPx = context.resources.getDimension(DiagnosticWidgetFrameRenderer.OUTER_RADIUS_DIMEN)
        val frame = DiagnosticWidgetFrameRenderer.render(
            frameWidthPx,
            frameHeightPx,
            density,
            outerRadiusPx,
            effective.frameStyle,
            colors.borderPrimary,
            colors.borderSecondary
        )

        return baseViews(
            context, layout, snapshot, 180f / 110f, appWidgetId,
            effective.copy(frameStyle = WidgetFrameStyle.NONE)
        ).apply {
            setImageViewResource(R.id.widget_surface, R.drawable.bg_widget_diagnostic_surface)
            setInt(R.id.widget_surface, "setColorFilter", colors.palette.background)
            setInt(R.id.widget_surface, "setImageAlpha", colors.fillAlpha)
            setViewVisibility(R.id.widget_low_opacity_scrim, View.GONE)
            val doubleRim = effective.frameStyle == WidgetFrameStyle.DOUBLE_RIM
            val horizontalInsetPx = if (doubleRim) (4f * density).roundToInt() else 0
            val topInsetPx = if (doubleRim) (4f * density).roundToInt() else 0
            val bottomInsetPx = if (doubleRim) (4f * density).roundToInt() else 0
            setViewPadding(
                R.id.matrix_content_container,
                horizontalInsetPx,
                topInsetPx,
                horizontalInsetPx,
                bottomInsetPx
            )
            // The decorative overlay is outside the inset content container.
            val overlayStartInsetPx = if (doubleRim) 0 else (4f * density).roundToInt()
            val overlayEndInsetPx = if (doubleRim) (4f * density).roundToInt() else 0
            setViewPadding(
                R.id.matrix_settings_overlay,
                overlayStartInsetPx,
                topInsetPx,
                overlayEndInsetPx,
                0
            )
            if (compact && !hero) {
                val compactCellHorizontalInsetPx = (3f * density).roundToInt()
                val compactCellVerticalInsetPx = (1f * density).roundToInt()
                listOf(
                    R.id.matrix_metric_cell_1,
                    R.id.matrix_metric_cell_2,
                    R.id.matrix_metric_cell_3,
                    R.id.matrix_metric_cell_4
                ).forEach { cellId ->
                    setViewPadding(
                        cellId,
                        compactCellHorizontalInsetPx,
                        compactCellVerticalInsetPx,
                        compactCellHorizontalInsetPx,
                        compactCellVerticalInsetPx
                    )
                }
            }

            if (frame != null) {
                frame.density = context.resources.displayMetrics.densityDpi
                setImageViewBitmap(R.id.widget_rim, frame)
                setViewVisibility(R.id.widget_rim, View.VISIBLE)
            } else {
                setViewVisibility(R.id.widget_rim, View.GONE)
            }

            setTextViewText(R.id.matrix_pulse_icon, "~")
            setTextViewText(R.id.matrix_header, "DIAGNOSTIK")
            setTextViewTextSize(
                R.id.matrix_header,
                TypedValue.COMPLEX_UNIT_SP,
                if (compact) 10.5f else 12f
            )
            setTextViewText(R.id.matrix_updated_at, stamp)
            setTextViewTextSize(R.id.matrix_updated_at, TypedValue.COMPLEX_UNIT_SP, 9f)
            setTextColor(R.id.matrix_header, colors.palette.foreground)
            setTextColor(R.id.matrix_pulse_icon, colors.borderPrimary)
            setTextColor(R.id.matrix_updated_at, colors.palette.secondary)
            setTextColor(R.id.widget_settings_button, colors.palette.accent)
            setTextViewText(R.id.widget_settings_button, "")
            setContentDescription(R.id.widget_settings_button, "Setelan widget Diagnostik")
            setTextViewText(R.id.matrix_settings_icon, "⚙")
            setTextViewTextSize(R.id.matrix_settings_icon, TypedValue.COMPLEX_UNIT_DIP, 14f)
            setTextColor(R.id.matrix_settings_icon, colors.palette.accent)
            setViewVisibility(R.id.widget_settings_button, View.VISIBLE)
            setViewVisibility(R.id.matrix_settings_overlay, View.VISIBLE)
            setViewVisibility(R.id.matrix_settings_icon, View.VISIBLE)

            val slots = listOf(
                listOf(R.id.matrix_metric_cell_1, R.id.matrix_metric_1_label, R.id.matrix_metric_1_value, R.id.matrix_metric_1_subtitle, R.id.matrix_metric_1_status_value),
                listOf(R.id.matrix_metric_cell_2, R.id.matrix_metric_2_label, R.id.matrix_metric_2_value, R.id.matrix_metric_2_subtitle, R.id.matrix_metric_2_status_value),
                listOf(R.id.matrix_metric_cell_3, R.id.matrix_metric_3_label, R.id.matrix_metric_3_value, R.id.matrix_metric_3_subtitle, R.id.matrix_metric_3_status_value),
                listOf(R.id.matrix_metric_cell_4, R.id.matrix_metric_4_label, R.id.matrix_metric_4_value, R.id.matrix_metric_4_subtitle, R.id.matrix_metric_4_status_value)
            )
            slots.forEachIndexed { index, ids ->
                val (cellId, labelId, valueId, subtitleId, statusId) = ids
                val resolvedMetric = resolvedMetricLayouts.getOrNull(index)
                val metric = resolvedMetric?.first
                setViewVisibility(cellId, if (metric == null) View.GONE else View.VISIBLE)
                if (metric == null) {
                    setViewVisibility(labelId, View.GONE)
                    setViewVisibility(valueId, View.GONE)
                    setViewVisibility(subtitleId, View.GONE)
                    if (!stackedHero || index < 2) setViewVisibility(statusId, View.GONE)
                } else {
                    val calculating = metric.value == DiagnosticWidgetTextSizer.CALCULATING_FULL ||
                        metric.value == DiagnosticWidgetTextSizer.CALCULATING_COMPACT
                    setTextViewText(labelId, metric.label)
                    setTextViewText(valueId, if (calculating) "" else metric.value)
                    setTextViewText(statusId, if (calculating) metric.value else "")
                    setTextViewText(subtitleId, metric.subtitle)
                    setViewVisibility(labelId, View.VISIBLE)
                    setViewVisibility(valueId, if (calculating) View.GONE else View.VISIBLE)
                    setViewVisibility(statusId, if (calculating) View.VISIBLE else View.GONE)
                    setViewVisibility(
                        subtitleId,
                        if (metric.subtitle.isEmpty()) View.GONE else View.VISIBLE
                    )
                    val typography = resolvedMetric?.second
                    if (calculating && metrics.size == 3 && index == 2 && typography != null) {
                        // Reserve the measured label and subtitle rows before native autosize
                        // measures the middle status TextView; otherwise it can consume the
                        // remaining compact cell height and collapse "tersisa" to zero.
                        val measuredRows = typography.measuredHeightsPx
                        val fixedRowsHeightPx = (measuredRows.firstOrNull() ?: 0f) +
                            (measuredRows.lastOrNull() ?: 0f)
                        val minimumStatusHeightPx = TypedValue.applyDimension(
                            TypedValue.COMPLEX_UNIT_SP, 6f, context.resources.displayMetrics
                        )
                        val statusMaxHeightPx = (
                            availableCellHeights[index] - fixedRowsHeightPx
                        ).coerceAtLeast(minimumStatusHeightPx)
                        setInt(statusId, "setMaxHeight", statusMaxHeightPx.roundToInt())
                    }
                    if (calculating) {
                        val statusCellHorizontalInsetDp = when {
                            stackedHero -> 8f
                            compact -> 3f
                            else -> 5f
                        }
                        val statusCellHorizontalInsetPx = (statusCellHorizontalInsetDp * density).roundToInt()
                        setViewPadding(cellId, statusCellHorizontalInsetPx, 0,
                            statusCellHorizontalInsetPx, 0)
                    }
                    setTextViewTextSize(labelId, TypedValue.COMPLEX_UNIT_SP, typography?.labelSp ?: labelSizes.getOrElse(index) { 10f })
                    if (!calculating) {
                        setTextViewTextSize(
                            valueId, TypedValue.COMPLEX_UNIT_SP,
                            typography?.valueSp ?: fontSelections.getOrNull(index)?.sizesSp?.singleOrNull() ?: 11f
                        )
                    }
                    setTextViewTextSize(
                        subtitleId, TypedValue.COMPLEX_UNIT_SP, typography?.subtitleSp ?: subtitleSize
                    )
                    setTextColor(labelId, colors.palette.secondary)
                    setTextColor(valueId, colors.palette.foreground)
                    setTextColor(statusId, colors.palette.foreground)
                    setTextColor(subtitleId, colors.palette.secondary)
                }
            }

            val showFrame = effective.frameStyle != WidgetFrameStyle.NONE
            if (stackedHero) {
                setViewVisibility(R.id.matrix_two_metric_rows, View.VISIBLE)
                setViewVisibility(R.id.matrix_grid_rows, View.GONE)
                setViewVisibility(R.id.matrix_divider_horizontal_two, if (showFrame) View.VISIBLE else View.INVISIBLE)
                setViewVisibility(R.id.matrix_divider_vertical_top, View.GONE)
                setViewVisibility(R.id.matrix_divider_horizontal, View.GONE)
                setViewVisibility(R.id.matrix_divider_vertical_bottom, View.GONE)
            } else {
                setViewVisibility(R.id.matrix_two_metric_rows, View.GONE)
                setViewVisibility(R.id.matrix_grid_rows, View.VISIBLE)
                setViewVisibility(R.id.matrix_row_top, if (metrics.isNotEmpty()) View.VISIBLE else View.GONE)
                setViewVisibility(R.id.matrix_row_bottom, if (metrics.size >= 3) View.VISIBLE else View.GONE)
                setViewVisibility(
                    R.id.matrix_divider_vertical_top,
                    when {
                        metrics.size < 2 -> View.GONE
                        showFrame -> View.VISIBLE
                        else -> View.INVISIBLE
                    }
                )
                setViewVisibility(
                    R.id.matrix_divider_horizontal,
                    when {
                        metrics.size < 3 -> View.GONE
                        showFrame -> View.VISIBLE
                        else -> View.INVISIBLE
                    }
                )
                setViewVisibility(
                    R.id.matrix_divider_vertical_bottom,
                    when {
                        metrics.size < 4 -> View.GONE
                        showFrame -> View.VISIBLE
                        else -> View.INVISIBLE
                    }
                )
                setViewVisibility(R.id.matrix_divider_horizontal_two, View.GONE)
            }
            applyDiagnosticDividerColor(
                this,
                colors.dividerColor,
                R.id.matrix_divider_vertical_top,
                R.id.matrix_divider_vertical_bottom,
                R.id.matrix_divider_horizontal,
                R.id.matrix_divider_horizontal_two
            )
            setViewVisibility(R.id.matrix_selection_hint, if (metrics.size < 2) View.VISIBLE else View.GONE)
            setTextColor(R.id.matrix_selection_hint, colors.palette.secondary)
        }
    }

    internal fun createPreviewRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig
    ): RemoteViews = createRemoteViews(context, snapshot, appWidgetId, config).apply {
        setOnClickPendingIntent(R.id.widget_settings_button, null)
        listOf(
            R.id.matrix_divider_vertical_top,
            R.id.matrix_divider_vertical_bottom,
            R.id.matrix_divider_horizontal,
            R.id.matrix_divider_horizontal_two
        ).forEach { setViewVisibility(it, View.INVISIBLE) }
    }

    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) = Unit

    private fun etaPresentation(
        metric: WidgetMetric,
        telemetry: WidgetTelemetrySnapshot
    ): Pair<String, String> {
        val charging = telemetry.batteryChargeStatus == BatteryChargeStatus.CHARGING
        val discharging = telemetry.batteryChargeStatus == BatteryChargeStatus.DISCHARGING
        val isChargingEta = metric == WidgetMetric.CHARGING_ETA
        val isBatteryEta = metric == WidgetMetric.BATTERY_ETA
        val active = (isChargingEta && charging) || (isBatteryEta && discharging)
        if (!active) {
            return WidgetTelemetryFormatter.PLACEHOLDER_DASH to
                if (isChargingEta) "saat diisi" else "saat dipakai"
        }
        val raw = if (isChargingEta) {
            WidgetTelemetryFormatter.chargingEta(telemetry)
        } else {
            WidgetTelemetryFormatter.batteryEta(telemetry)
        }
        val value = when {
            raw == WidgetTelemetryFormatter.PLACEHOLDER_DASH ||
                raw in setOf("Penuh", "Nonaktif", "Mengisi daya", "Belum tersedia") ->
                WidgetTelemetryFormatter.PLACEHOLDER_DASH
            raw == "Menghitung…" -> "Menghitung..."
            raw.startsWith("~") -> raw.removeSuffix(" penuh")
            else -> WidgetTelemetryFormatter.PLACEHOLDER_DASH
        }
        val subtitle = when {
            value == WidgetTelemetryFormatter.PLACEHOLDER_DASH ->
                if (isChargingEta) "saat diisi" else "saat dipakai"
            isChargingEta -> "menuju penuh"
            else -> "tersisa"
        }
        return value to subtitle
    }

    private fun diagnosticMetricLabel(metric: WidgetMetric): String = when (metric) {
        WidgetMetric.VOLTAGE_V -> "Tegangan"
        WidgetMetric.TEMPERATURE_C -> "Suhu"
        WidgetMetric.SOH_PERCENT -> "SOH"
        WidgetMetric.POWER_W -> "Daya"
        WidgetMetric.DEEP_SLEEP_PERCENT -> "Deep Sleep"
        else -> WidgetTelemetryFormatter.metricLabel(metric, compact = false)
    }

    private fun diagnosticBatteryStatusPresentation(
        telemetry: WidgetTelemetrySnapshot
    ): Pair<String, String> {
        val percent = telemetry.batteryPercent?.takeIf { it >= 0 }?.coerceAtMost(100)?.let { "$it%" }
        val status = WidgetTelemetryFormatter.batteryChargeLabel(telemetry)
            .ifBlank { WidgetTelemetryFormatter.PLACEHOLDER_DASH }
        return if (percent != null) percent to status else status to ""
    }

    private fun diagnosticMetricValue(
        metric: WidgetMetric,
        telemetry: WidgetTelemetrySnapshot
    ): String = when (metric) {
        WidgetMetric.BATTERY_STATUS -> diagnosticBatteryStatusPresentation(telemetry).let { (value, subtitle) ->
            if (subtitle.isEmpty()) value else "$value · $subtitle"
        }
        WidgetMetric.SOH_PERCENT -> telemetry.sohPercent
            ?.takeIf { it.isFinite() }
            ?.coerceIn(0f, 100f)?.roundToInt()?.let { "$it%" } ?: WidgetTelemetryFormatter.PLACEHOLDER_DASH
        WidgetMetric.DEEP_SLEEP_PERCENT -> telemetry.sleepPercent
            ?.takeIf { it.isFinite() }
            ?.coerceIn(0f, 100f)?.roundToInt()?.let { "$it%" } ?: WidgetTelemetryFormatter.PLACEHOLDER_DASH
        else -> WidgetTelemetryFormatter.metricValue(metric, telemetry)
    }

    private data class DiagnosticMetricText(
        val metric: WidgetMetric,
        val label: String,
        val value: String,
        val subtitle: String
    )
}
