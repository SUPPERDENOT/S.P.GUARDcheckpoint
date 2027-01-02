package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.TextPaint
import android.graphics.Typeface
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Fixed 2×2 two-column split card. The upright tank represents battery percentage only. */
class PrecisionTelemetryWidgetProvider : InstrumentWidgetProvider() {
    override val configIntentUsesWidgetDataUri = true
    override val resizeBaseWidthDp = 104
    override val resizeBaseHeightDp = 110
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val effective = config.forProvider(javaClass.name)
        val t = snapshot.telemetry.normalizedForDisplay()
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, t.temperatureCelsius).palette
        val currentValue = t.currentMa?.let {
            WidgetTelemetryFormatter.currentForStatus(it, t.batteryChargeStatus, t.isPowerConnected, compact = true)
        } ?: "Menghitung"
        val currentMagnitudeText = currentValue.removePrefix("+").removePrefix("-").substringBefore(' ')
        val currentIsCalculating = currentMagnitudeText.toFloatOrNull()?.isFinite() != true
        val statusLabel = WidgetTelemetryFormatter.batteryChargeLabel(t)
        val density = context.resources.displayMetrics.density
        val options = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId) else Bundle.EMPTY
        val hostSize = precisionHostDimensions(options)
        val gaugeSize = precisionGaugeDimensions(hostSize)
        val tankW = gaugeSize.widthDp
        val tankH = gaugeSize.heightDp
        val frameInsetDp = if (effective.frameStyle == WidgetFrameStyle.DOUBLE_RIM) 16 else 0
        val leftSlotDp = hostSize.widthDp - tankW - 15 - frameInsetDp
        val percentSizeDp = when {
            hostSize.widthDp <= 104 || hostSize.heightDp <= 110 -> 18
            hostSize.heightDp < 180 -> 24
            hostSize.widthDp >= 160 -> 34
            else -> 30
        }
        val statusSize = 8f
        val detailSize = if (hostSize.heightDp < 180) 8.5f else 9f
        val unitScale = if (detailSize == 8.5f) 0.94f else 0.89f
        val temperatureCelsius = t.temperatureCelsius?.takeIf { it.isFinite() }
        val temperature = temperatureCelsius?.let(WidgetTelemetryFormatter::temperature) ?: "—"
        val temperatureValueColor = resolvePrecisionTemperatureColor(temperatureCelsius, palette.isDark)
        val voltage = WidgetTelemetryFormatter.voltage(t.voltageMv)
        val power = WidgetTelemetryFormatter.powerForStatus(t.powerWatt, t.batteryChargeStatus, t.isPowerConnected, compact = true)
        val validBatteryPercent = t.batteryPercent?.takeIf { it in 0..100 }
        val etaMinutes = t.chargingEtaMinutes?.takeIf {
            statusLabel == "Charging" && validBatteryPercent != null && validBatteryPercent in 1..99 && it > 0L
        }
        val etaText = etaMinutes?.let { minutes ->
            val hours = minutes / 60L
            val remainingMinutes = minutes % 60L
            if (minutes >= 60L) {
                if (remainingMinutes == 0L) "ETA\u00A0${hours}j" else "ETA\u00A0${hours}j${remainingMinutes}m"
            } else {
                "ETA\u00A0${minutes}m"
            }
        }
        val soh = t.sohPercent?.takeIf { it.isFinite() && it in 0f..100f }?.let { "SOH ${it.toInt()}%" } ?: "SOH --%"
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        val time = if (snapshot.updatedAtMillis <= 0L) "--:--" else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAtMillis))
        val hasBatteryData = t.batteryPercent?.takeIf { it in 0..100 } != null || t.currentMa != null ||
            t.voltageMv?.takeIf { it > 0 } != null || t.powerWatt?.isFinite() == true ||
            t.temperatureCelsius?.isFinite() == true || t.sohPercent?.isFinite() == true
        return baseViews(context, R.layout.widget_precision_telemetry, snapshot, 104f / 110f, appWidgetId, effective).apply {
            setTextViewText(R.id.precision_header, "SPG BATERAI")
            setTextViewText(R.id.battery_empty_state, "Data baterai belum tersedia.\nBuka aplikasi untuk menyegarkan.")
            setTextColor(R.id.battery_empty_state, palette.secondary)
            setViewVisibility(R.id.battery_empty_state, if (hasBatteryData) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.precision_content_row, if (hasBatteryData) View.VISIBLE else View.GONE)
            val statusColors = resolvePrecisionStatusColors(
                WidgetTelemetryFormatter.batteryChargeLabel(t), palette.isDark, palette.secondary, t.temperatureCelsius
            )
            val heroPercentText: CharSequence = when (validBatteryPercent) {
                null -> "—"
                100 -> "100"
                else -> SpannableString("$validBatteryPercent%").apply {
                    val symbolStart = length - 1
                    setSpan(RelativeSizeSpan(0.60f), symbolStart, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    setSpan(StyleSpan(Typeface.BOLD), symbolStart, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            val showSeparatePercentSymbol = validBatteryPercent == 100
            val heroColor = resolvePrecisionHeroPercentColor(statusLabel, palette.isDark)
            val currentTextColor = resolveCurrentTextColor(snapshot.telemetry.currentMa, t.batteryChargeStatus, validBatteryPercent, temperatureCelsius, palette.isDark)
            val statusPaint = TextPaint().apply { textSize = statusSize * density; typeface = Typeface.create("sans-serif", Typeface.NORMAL) }
            val displayStatusLabel = if (statusLabel == "Discharging") "Discharge" else statusLabel
            val bulletText = "•\u2009$displayStatusLabel"
            val statusText = if (hostSize.widthDp > 104 && hostSize.heightDp > 110 &&
                leftSlotDp >= 47 && statusPaint.measureText(bulletText) <= (leftSlotDp - 2) * density) {
                SpannableString(bulletText).apply { setSpan(ForegroundColorSpan(statusColors.textColor), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
            } else SpannableString(displayStatusLabel)
            val rawChargingCurrentNegative = t.batteryChargeStatus == BatteryChargeStatus.CHARGING &&
                snapshot.telemetry.currentMa?.let { it < 0 } == true
            val (formattedCurrentSign, currentMagnitude) = splitPrecisionSign(currentValue)
            val currentSign = if (rawChargingCurrentNegative && currentMagnitude.substringBefore(' ').toFloatOrNull()?.let { it != 0f } == true) "-" else formattedCurrentSign
            val (formattedPowerSign, powerMagnitude) = splitPrecisionSign(power)
            val powerSign = if (rawChargingCurrentNegative && formattedPowerSign.isNotEmpty()) "-" else formattedPowerSign
            setTextViewText(R.id.battery_percent, heroPercentText)
            setTextViewText(R.id.battery_percent_symbol, "%")
            setViewVisibility(R.id.battery_percent_symbol, if (showSeparatePercentSymbol) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.battery_percent_row, if (validBatteryPercent != null) View.VISIBLE else View.GONE)
            setTextViewText(R.id.battery_status_line, statusText)
            setTextViewText(R.id.battery_current_sign, currentSign)
            setTextViewText(R.id.battery_current_line, if (currentIsCalculating) "" else instrumentMetricText(currentMagnitude, "", " mA", currentTextColor, currentTextColor, unitScale, unitUsesValueColor = true))
            setTextViewText(R.id.battery_current_calculating_line, if (currentIsCalculating) currentValue else "")
            setViewVisibility(R.id.precision_current_row, if (currentIsCalculating) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.battery_current_calculating_line, if (currentIsCalculating) View.VISIBLE else View.GONE)
            setTextViewText(R.id.metric_line_one_sign, "")
            setTextViewText(R.id.metric_line_one, instrumentMetricText(temperature, "", " °C", temperatureValueColor, temperatureValueColor, unitScale, unitUsesValueColor = true))
            setTextViewText(R.id.metric_line_volt_sign, "")
            setTextViewText(R.id.metric_line_volt, instrumentMetricText(voltage, "", " V", palette.foreground, palette.secondary, unitScale))
            setTextViewText(R.id.metric_line_watt_sign, powerSign)
            setTextViewText(R.id.metric_line_watt, instrumentMetricText(powerMagnitude, "", " W", palette.foreground, palette.secondary, unitScale))
            setTextViewText(R.id.metric_line_eta, etaText?.let { instrumentMetricText(it, "ETA\u00A0", "", palette.foreground, palette.secondary, unitScale) } ?: "ETA —")
            setViewVisibility(R.id.metric_line_eta, if (statusLabel == "Charging" && etaText != null) View.VISIBLE else View.GONE)
            setTextViewText(R.id.metric_line_two, instrumentMetricText(soh, "SOH ", "%", palette.foreground, palette.secondary, unitScale))
            setViewVisibility(R.id.metric_line_one, View.VISIBLE)
            setViewVisibility(R.id.metric_line_volt, View.VISIBLE)
            setViewVisibility(R.id.metric_line_watt, View.VISIBLE)
            setViewVisibility(R.id.metric_line_two, View.VISIBLE)
            setTextViewText(R.id.battery_updated_at, time)
            setImageViewBitmap(R.id.battery_tank, WidgetTankGaugeRenderer.render(px(tankW),px(tankH),t.batteryPercent?.toFloat(),resolveWidgetBatteryRingColor(t.temperatureCelsius,t.batteryChargeStatus,palette.accent),palette.instrumentGaugeOutline(),density,cornerRadiusDp=8f,strokeWidthDp=1.5f))
            setTextViewTextSize(R.id.battery_percent,TypedValue.COMPLEX_UNIT_DIP,percentSizeDp.toFloat())
            setTextViewTextSize(R.id.battery_percent_symbol,TypedValue.COMPLEX_UNIT_DIP, when (percentSizeDp) { 18 -> 6.5f; 24 -> 8.5f; 30 -> 10.5f; else -> 12f })
            setTextViewTextSize(R.id.battery_status_line,TypedValue.COMPLEX_UNIT_DIP,statusSize)
            listOf(R.id.battery_current_sign, R.id.battery_current_line, R.id.metric_line_one_sign, R.id.metric_line_one, R.id.metric_line_volt_sign, R.id.metric_line_volt, R.id.metric_line_watt_sign, R.id.metric_line_watt, R.id.metric_line_eta, R.id.metric_line_two)
                .forEach { setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_DIP, detailSize) }
            setTextViewTextSize(R.id.battery_current_calculating_line, TypedValue.COMPLEX_UNIT_DIP, 8f)
            setTextViewTextSize(R.id.widget_settings_button,TypedValue.COMPLEX_UNIT_DIP,16f)
            setViewVisibility(R.id.widget_settings_button,View.VISIBLE)
            setTextColor(R.id.precision_header,palette.foreground); setTextColor(R.id.widget_settings_button,palette.accent)
            setTextColor(R.id.battery_percent, heroColor)
            setTextColor(R.id.battery_percent_symbol, heroColor)
            setTextColor(R.id.battery_status_line,statusColors.textColor)
            setTextColor(R.id.battery_current_sign, currentTextColor)
            setTextColor(R.id.battery_current_line, currentTextColor)
            setTextColor(R.id.battery_current_calculating_line, palette.secondary)
            setInt(R.id.precision_status_divider, "setBackgroundColor", statusColors.dividerColor)
            listOf(R.id.metric_line_one_sign, R.id.metric_line_one, R.id.metric_line_volt_sign, R.id.metric_line_volt, R.id.metric_line_watt_sign, R.id.metric_line_watt, R.id.metric_line_eta, R.id.metric_line_two)
                .forEach { setTextColor(it, palette.foreground) }
            if (effective.frameStyle == WidgetFrameStyle.DOUBLE_RIM) setViewPadding(R.id.precision_content_row, (8f * density).roundToInt(), 0, (8f * density).roundToInt(), 0)
            setTextColor(R.id.battery_updated_at,palette.secondary)
            // API 30 uses bitmap intrinsic dimensions; RemoteViews dimension actions require API 31+.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.battery_tank, tankW.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.battery_tank, tankH.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutWidth(R.id.battery_tank_container, tankW.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
            }
        }
    }
    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) = Unit
}

private fun splitPrecisionSign(value: String): Pair<String, String> {
    val sign = value.firstOrNull()?.takeIf { it == '+' || it == '-' }?.toString().orEmpty()
    val magnitude = value.removePrefix(sign)
    return if (magnitude.toFloatOrNull() == 0f) "" to magnitude else sign to magnitude
}

internal fun resolvePrecisionTemperatureColor(temperatureCelsius: Float?, isDark: Boolean): Int {
    val normal = if (isDark) 0xFFF8FAFC.toInt() else 0xFF0F172A.toInt()
    val temperature = temperatureCelsius?.takeIf { it.isFinite() } ?: return normal
    return when {
        temperature < 39.0f -> normal
        temperature < 41.0f -> if (isDark) 0xFFFCD34D.toInt() else 0xFFB45309.toInt()
        temperature < 45.0f -> if (isDark) 0xFFF59E0B.toInt() else 0xFF92400E.toInt()
        else -> if (isDark) 0xFFF87171.toInt() else 0xFFDC2626.toInt()
    }
}

internal fun resolveCurrentTextColor(
    currentMa: Int?,
    status: BatteryChargeStatus,
    batteryPercent: Int?,
    tempC: Float?,
    isDark: Boolean
): Int {
    val neutral = if (isDark) 0xFFF8FAFC.toInt() else 0xFF0F172A.toInt()
    val amber = if (isDark) 0xFFFBBF24.toInt() else 0xFFB45309.toInt()
    val blue = if (isDark) 0xFF7DD3FC.toInt() else 0xFF0369A1.toInt()
    val red = if (isDark) 0xFFF87171.toInt() else 0xFFDC2626.toInt()
    val current = currentMa ?: return neutral
    return when (status) {
        BatteryChargeStatus.CHARGING -> when {
            current < -50 -> red
            current >= 1000 -> blue
            current in -50..999 && batteryPercent != null && batteryPercent < 80 &&
                tempC != null && tempC.isFinite() && tempC < 39.0f -> amber
            else -> neutral
        }
        BatteryChargeStatus.DISCHARGING -> if (current <= -1800) red else neutral
        BatteryChargeStatus.FULL, BatteryChargeStatus.NOT_CHARGING, BatteryChargeStatus.UNKNOWN -> neutral
    }
}

internal fun resolvePrecisionHeroPercentColor(statusLabel: String, isDark: Boolean): Int =
    if (statusLabel == "Charging") {
        if (isDark) 0xFF7CC9A1.toInt() else 0xFF2E7D5B.toInt()
    } else {
        if (isDark) 0xFFF8FAFC.toInt() else 0xFF0F172A.toInt()
    }

internal data class PrecisionStatusColors(val textColor: Int, val dividerColor: Int)

internal fun resolvePrecisionStatusColors(
    statusLabel: String,
    isDark: Boolean,
    neutralTextColor: Int,
    temperatureCelsius: Float? = null
): PrecisionStatusColors {
    val normal = when (statusLabel) {
        "Charging" -> if (isDark) PrecisionStatusColors(0xFF4ADE80.toInt(), 0x664ADE80.toInt())
            else PrecisionStatusColors(0xFF166534.toInt(), 0x33166534.toInt())
        "Discharging" -> if (isDark) PrecisionStatusColors(0xFF38BDF8.toInt(), 0x33FFFFFF.toInt())
            else PrecisionStatusColors(0xFF075985.toInt(), 0x330F172A.toInt())
        else -> PrecisionStatusColors(neutralTextColor, if (isDark) 0x26FFFFFF.toInt() else 0x260F172A.toInt())
    }
    val divider = if (temperatureCelsius?.isFinite() == true && temperatureCelsius >= 41.0f) {
        if (isDark) 0x99F59E0B.toInt() else 0x66B45309.toInt()
    } else normal.dividerColor
    return normal.copy(dividerColor = divider)
}

private fun instrumentMetricText(
    text: String,
    labelPrefix: String,
    unitSuffix: String,
    valueColor: Int,
    labelColor: Int,
    unitScale: Float = 0.89f,
    unitUsesValueColor: Boolean = false
): SpannableString {
    val result = SpannableString(text)
    if (text.isEmpty()) return result
    if (labelPrefix.isNotEmpty()) {
        val end = minOf(labelPrefix.length, text.length)
        result.setSpan(ForegroundColorSpan(labelColor), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        result.setSpan(RelativeSizeSpan(unitScale), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        result.setSpan(TypefaceSpan("sans-serif-medium"), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    val valueStart = labelPrefix.length.coerceAtMost(text.length)
    val effectiveUnitSuffix = unitSuffix.takeIf { it.isNotEmpty() && text.endsWith(it) }.orEmpty()
    val valueEnd = (text.length - effectiveUnitSuffix.length).coerceAtLeast(valueStart)
    if (valueEnd > valueStart) {
        result.setSpan(ForegroundColorSpan(valueColor), valueStart, valueEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        result.setSpan(StyleSpan(Typeface.BOLD), valueStart, valueEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    if (effectiveUnitSuffix.isNotEmpty()) {
        val start = text.length - effectiveUnitSuffix.length
        result.setSpan(ForegroundColorSpan(if (unitUsesValueColor) valueColor else labelColor), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        result.setSpan(RelativeSizeSpan(unitScale), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        result.setSpan(TypefaceSpan("sans-serif-medium"), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    return result
}

internal data class PrecisionHostDimensions(val widthDp: Int, val heightDp: Int)
internal data class PrecisionGaugeDimensions(val widthDp: Int, val heightDp: Int)

internal fun precisionHostDimensions(options: Bundle, sdkInt: Int = Build.VERSION.SDK_INT): PrecisionHostDimensions {
    // API 30 and lower: portrait uses MIN_WIDTH × MAX_HEIGHT.
    var hostWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 104)
        .takeIf { it > 0 }?.coerceAtLeast(104) ?: 104
    var hostHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110)
        .takeIf { it > 0 }?.coerceAtLeast(110) ?: 110
    if (sdkInt >= Build.VERSION_CODES.S) {
        @Suppress("DEPRECATION")
        val sizes = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
            .orEmpty()
            .filter { it.width > 0f && it.height > 0f }
        // Prefer a reported portrait footprint; use the largest valid size only when no portrait exists.
        val active = sizes.filter { it.height >= it.width }
            .maxByOrNull { it.width * it.height }
            ?: sizes.maxByOrNull { it.width * it.height }
        if (active != null) {
            hostWidthDp = maxOf(hostWidthDp, active.width.roundToInt())
            hostHeightDp = maxOf(hostHeightDp, active.height.roundToInt())
        }
    }
    return PrecisionHostDimensions(hostWidthDp, hostHeightDp)
}

internal fun precisionGaugeDimensions(options: Bundle, sdkInt: Int = Build.VERSION.SDK_INT): PrecisionGaugeDimensions =
    precisionGaugeDimensions(precisionHostDimensions(options, sdkInt))

internal fun precisionGaugeDimensions(host: PrecisionHostDimensions): PrecisionGaugeDimensions {
    val bodyHeightDp = (host.heightDp - 49).coerceAtLeast(1)
    val targetHeightDp = (bodyHeightDp * 0.82f).roundToInt().coerceIn(76, 112)
    val widthFromHeight = (42 + ((targetHeightDp - 76) / 2f).roundToInt()).coerceIn(42, 60)
    val widthFromHost = (host.widthDp - 62).coerceIn(42, 60)
    val widthDp = minOf(widthFromHeight, widthFromHost)
    return PrecisionGaugeDimensions(widthDp, 76 + (widthDp - 42) * 2)
}
