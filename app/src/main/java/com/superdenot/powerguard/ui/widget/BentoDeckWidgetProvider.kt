package com.superdenot.powerguard.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R

/** 4×2 Device & TWS Battery Hub. Accessory battery is shown only when a source exposes it. */
class BentoDeckWidgetProvider : InstrumentWidgetProvider() {
    override val resizeBaseWidthDp = 280
    override val resizeBaseHeightDp = 148

    override fun beforeRender(context: Context) {
        val store = BluetoothAccessorySnapshotStore(context)
        val cached = store.read()
        if (cached.updatedAtMillis > 0L && System.currentTimeMillis() - cached.updatedAtMillis < 5_000L) return
        store.write(BluetoothAccessoryReader(context).readConnectedDevices())
    }

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val effective = config.forProvider(javaClass.name)
        val telemetry = snapshot.telemetry
        val safeBatteryPercent = telemetry.batteryPercent?.takeIf { it in 0..100 }
        val reader = BluetoothAccessoryReader(context)
        val bluetooth = BluetoothAccessorySnapshotStore(context).read()
        val permissionMissing = !reader.hasConnectPermission() || !bluetooth.permissionGranted
        val accessories = bluetooth.accessories
        val presentation = resolveBentoAccessoryLayout(accessories)
        val resolvedStyle = WidgetStyleResolver.resolve(effective, snapshot.palette, telemetry.temperatureCelsius)
        val palette = resolvedStyle.palette
        val phoneColor = resolveWidgetBatteryRingColor(telemetry.temperatureCelsius, telemetry.batteryChargeStatus, palette.accent)
        val companionMetrics = effective.orderedVisibleMetrics()
            .filterNot { it == WidgetMetric.BATTERY_STATUS }
            .filterNot { it == WidgetMetric.SOH_PERCENT && telemetry.sohPercent == null }
            .take(2)
        val widthDp = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, resizeBaseWidthDp) else resizeBaseWidthDp
        val updateTimestamp = maxOf(snapshot.updatedAtMillis, bluetooth.updatedAtMillis)
        val updatedAt = if (updateTimestamp > 0L) java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(updateTimestamp)) else "—"
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        val gridSlots = listOf(
            Triple(R.id.hub_accessory_1_container, R.id.hub_accessory_1_ring, R.id.hub_accessory_1_percent) to R.id.hub_accessory_1_name,
            Triple(R.id.hub_accessory_2_container, R.id.hub_accessory_2_ring, R.id.hub_accessory_2_percent) to R.id.hub_accessory_2_name,
            Triple(R.id.hub_accessory_3_container, R.id.hub_accessory_3_ring, R.id.hub_accessory_3_percent) to R.id.hub_accessory_3_name,
            Triple(R.id.hub_accessory_4_container, R.id.hub_accessory_4_ring, R.id.hub_accessory_4_percent) to R.id.hub_accessory_4_name
        )
        return baseViews(context, R.layout.widget_bento_deck, snapshot, 280f / 148f, appWidgetId, effective).apply {
            setTextViewText(R.id.hub_header, if (widthDp < resizeBaseWidthDp) "PERANGKAT & TWS" else "PERANGKAT & AKSESORIS")
            setTextViewText(R.id.hub_updated_at, updatedAt)
            setImageViewBitmap(R.id.hub_phone_ring, WidgetBatteryRingRenderer.render(px(62), safeBatteryPercent, phoneColor, palette.instrumentGaugeOutline(), density))
            setTextViewText(R.id.hub_phone_percent, WidgetTelemetryFormatter.batteryPercentText(safeBatteryPercent))
            setTextViewText(R.id.hub_phone_status, WidgetTelemetryFormatter.batteryChargeLabel(telemetry))
            setTextViewText(R.id.hub_phone_badge, when (telemetry.batteryChargeStatus) {
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING -> "CHG"
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.FULL -> if (telemetry.isPowerConnected) "FULL" else "DRAIN"
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING -> "DRAIN"
                else -> "—"
            })
            setTextViewText(R.id.hub_phone_metrics, companionMetrics.joinToString(" · ") { WidgetTelemetryFormatter.companionMetricValue(it, telemetry) })
            val hasAccessories = accessories.isNotEmpty() && !permissionMissing && bluetooth.adapterEnabled == true
            val countText = when {
                permissionMissing -> "Perangkat Terkoneksi · status tidak tersedia"
                bluetooth.adapterEnabled == false -> "Bluetooth nonaktif"
                bluetooth.adapterEnabled == null -> "Status Bluetooth tidak tersedia"
                accessories.isEmpty() -> "Perangkat Terkoneksi · 0 perangkat"
                else -> "Perangkat Terkoneksi · ${accessories.size} perangkat"
            }
            setTextViewText(R.id.hub_accessory_count, countText)
            setViewVisibility(R.id.hub_accessory_status_badge, if (hasAccessories) View.VISIBLE else View.GONE)
            setTextViewText(R.id.hub_accessory_status_badge, if (hasAccessories) "Tersambung" else "")
            setViewVisibility(R.id.hub_empty_state, if (hasAccessories) View.GONE else View.VISIBLE)
            val emptyStateText = when {
                permissionMissing -> "Izinkan Bluetooth untuk memantau TWS"
                bluetooth.adapterEnabled == false -> "Aktifkan Bluetooth untuk melihat aksesori"
                bluetooth.adapterEnabled == null -> "Status Bluetooth tidak tersedia"
                else -> "ᛒ  Tidak ada perangkat Bluetooth terkoneksi"
            }
            setTextViewText(R.id.hub_empty_state, emptyStateText)
            val single = accessories.firstOrNull().takeIf { hasAccessories && presentation.isSingle }
            setViewVisibility(R.id.hub_accessory_single, if (single != null) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.hub_accessory_list, if (hasAccessories && !presentation.isSingle) View.VISIBLE else View.GONE)
            setImageViewBitmap(R.id.hub_accessory_single_ring, WidgetBatteryRingRenderer.render(px(44), single?.batteryPercent, palette.accent, palette.instrumentGaugeOutline(), density))
            setTextViewText(R.id.hub_accessory_single_percent, single?.batteryPercent?.let { "$it%" } ?: "—")
            setTextViewText(R.id.hub_accessory_single_name, single?.name.orEmpty())
            setTextViewText(R.id.hub_accessory_single_detail, if (single != null) "Tersambung · Audio Bluetooth" else "")
            setTextViewText(R.id.hub_accessory_single_badge, if (single != null) "Tersambung" else "")
            gridSlots.forEachIndexed { index, slot ->
                val (containerId, ringId, percentId) = slot.first
                val nameId = slot.second
                val accessory = presentation.visibleAccessories.getOrNull(index)
                val isOverflow = presentation.overflowCount > 0 && index == 3
                val showSlot = !presentation.isSingle && hasAccessories && (accessory != null || isOverflow)
                setViewVisibility(containerId, if (showSlot) View.VISIBLE else View.GONE)
                if (isOverflow) {
                    setViewVisibility(ringId, View.GONE)
                    setViewVisibility(percentId, View.GONE)
                    setTextViewText(nameId, "+${presentation.overflowCount}")
                } else {
                    setViewVisibility(ringId, if (accessory != null) View.VISIBLE else View.GONE)
                    setViewVisibility(percentId, if (accessory != null) View.VISIBLE else View.GONE)
                    val ringColor = if ((accessory?.batteryPercent ?: 100) <= 20) palette.caution else palette.accent
                    setImageViewBitmap(ringId, WidgetBatteryRingRenderer.render(px(40), accessory?.batteryPercent, ringColor, palette.instrumentGaugeOutline(), density))
                    setTextViewText(percentId, accessory?.batteryPercent?.let { "$it%" } ?: "—")
                    setTextViewText(nameId, accessory?.name.orEmpty())
                }
                setTextColor(percentId, palette.foreground)
                setTextColor(nameId, palette.foreground)
            }
            setTextColor(R.id.hub_header, palette.foreground)
            setTextColor(R.id.hub_refresh_button, palette.accent)
            setTextColor(R.id.hub_updated_at, palette.secondary)
            setTextColor(R.id.hub_empty_state, palette.secondary)
            setViewVisibility(R.id.hub_phone_icon, View.GONE)
            setTextColor(R.id.hub_phone_badge, resolvedStyle.badgeColor)
            setTextColor(R.id.hub_accessory_status_badge, resolvedStyle.badgeColor)
            setTextColor(R.id.hub_phone_percent, palette.foreground)
            setTextColor(R.id.hub_phone_status, palette.secondary)
            setTextColor(R.id.hub_phone_metrics, palette.foreground)
            setTextColor(R.id.hub_accessory_count, palette.secondary)
            setTextColor(R.id.hub_accessory_single_percent, palette.foreground)
            setTextColor(R.id.hub_accessory_single_name, palette.foreground)
            setTextColor(R.id.hub_accessory_single_detail, palette.secondary)
            setTextColor(R.id.hub_accessory_single_badge, resolvedStyle.badgeColor)
            setViewVisibility(R.id.widget_settings_button, if (widthDp >= 280) View.VISIBLE else View.GONE)
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val refresh = Intent(context, BluetoothWidgetEventReceiver::class.java)
                    .setAction(BluetoothWidgetEventReceiver.ACTION_REFRESH)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                val pending = PendingIntent.getBroadcast(context, 540000 + appWidgetId, refresh,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                setOnClickPendingIntent(R.id.hub_refresh_button, pending)
                setContentDescription(R.id.hub_refresh_button, "Refresh perangkat Bluetooth")
            }
        }
    }

    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScale(views, scale, 16f, R.id.hub_phone_percent)
        WidgetResizeScale.applyTextScale(views, scale, 9f, R.id.hub_phone_status, R.id.hub_phone_metrics, R.id.hub_accessory_count,
            R.id.hub_accessory_1_name, R.id.hub_accessory_2_name, R.id.hub_accessory_3_name, R.id.hub_accessory_4_name)
        val ringScale = scale.copy(
            horizontal = scale.horizontal.coerceAtLeast(1f),
            vertical = scale.vertical.coerceAtLeast(1f)
        )
        WidgetResizeScale.applySquareViewScale(views, ringScale, 62, 64, R.id.hub_phone_ring_container, R.id.hub_phone_ring)
        WidgetResizeScale.applySquareViewScale(views, ringScale, 44, 44, R.id.hub_accessory_single_ring_frame, R.id.hub_accessory_single_ring)
        WidgetResizeScale.applySquareViewScale(views, ringScale, 40, 44,
            R.id.hub_accessory_1_ring_frame, R.id.hub_accessory_1_ring,
            R.id.hub_accessory_2_ring_frame, R.id.hub_accessory_2_ring,
            R.id.hub_accessory_3_ring_frame, R.id.hub_accessory_3_ring,
            R.id.hub_accessory_4_ring_frame, R.id.hub_accessory_4_ring)
    }
}

internal data class BentoAccessoryPresentation(val isSingle: Boolean, val visibleAccessories: List<BluetoothAccessory>, val overflowCount: Int)

internal fun resolveBentoAccessoryLayout(accessories: List<BluetoothAccessory>): BentoAccessoryPresentation = when {
    accessories.size == 1 -> BentoAccessoryPresentation(true, accessories.take(1), 0)
    accessories.size > 4 -> BentoAccessoryPresentation(false, accessories.take(3), accessories.size - 3)
    else -> BentoAccessoryPresentation(false, accessories.take(4), 0)
}
