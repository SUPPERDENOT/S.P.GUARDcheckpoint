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
    override val resizeBaseHeightDp = 164

    override fun beforeRender(context: Context) {
        val store = BluetoothAccessorySnapshotStore(context)
        val cached = store.read()
        // Preserve a fresh event/profile-proxy snapshot during its immediate RemoteViews refresh.
        if (cached.updatedAtMillis > 0L && System.currentTimeMillis() - cached.updatedAtMillis < 5_000L) return
        store.write(BluetoothAccessoryReader(context).readConnectedDevices())
    }

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())

    override fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig
    ): RemoteViews {
        val effective = config.forProvider(javaClass.name)
        val telemetry = snapshot.telemetry
        val reader = BluetoothAccessoryReader(context)
        val bluetooth = BluetoothAccessorySnapshotStore(context).read()
        val permissionMissing = !reader.hasConnectPermission() || !bluetooth.permissionGranted
        val accessories = bluetooth.accessories
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, telemetry.temperatureCelsius).palette
        val phoneColor = resolveWidgetBatteryRingColor(
            telemetry.temperatureCelsius, telemetry.batteryChargeStatus, palette.accent
        )
        val companionMetrics = effective.orderedVisibleMetrics()
            .filterNot { it == WidgetMetric.BATTERY_STATUS }
            .take(2)
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        val accessorySlots = listOf(
            Triple(R.id.hub_accessory_1_ring, R.id.hub_accessory_1_percent, R.id.hub_accessory_1_icon),
            Triple(R.id.hub_accessory_2_ring, R.id.hub_accessory_2_percent, R.id.hub_accessory_2_icon)
        )
        val rowSlots = listOf(
            Triple(R.id.hub_accessory_1_name, R.id.hub_accessory_1_detail, accessories.getOrNull(0)),
            Triple(R.id.hub_accessory_2_name, R.id.hub_accessory_2_detail, accessories.getOrNull(1))
        )
        return baseViews(context, R.layout.widget_bento_deck, snapshot, 280f / 164f, appWidgetId, effective).apply {
            setImageViewBitmap(
                R.id.hub_phone_ring,
                WidgetBatteryRingRenderer.render(px(60), telemetry.batteryPercent, phoneColor, palette.outline)
            )
            setTextViewText(R.id.hub_phone_percent, telemetry.batteryPercent?.let { "$it%" } ?: "--%")
            setTextViewText(R.id.hub_phone_status, WidgetTelemetryFormatter.batteryChargeLabel(telemetry))
            setTextViewText(R.id.hub_phone_badge, when (telemetry.batteryChargeStatus) {
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING -> "CHG"
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.FULL -> "FULL"
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING -> "DRAIN"
                else -> "—"
            })
            setTextViewText(
                R.id.hub_phone_metrics,
                companionMetrics.joinToString(" · ") { WidgetTelemetryFormatter.companionMetricValue(it, telemetry) }
                    .ifBlank { "Pilih maksimal 2 metrik" }
            )
            val accessoryCountText = when {
                permissionMissing -> "Perangkat Terkoneksi · status tidak tersedia"
                accessories.isEmpty() -> "Perangkat Terkoneksi · 0 perangkat"
                accessories.size > 2 -> "Perangkat Terkoneksi · " + accessories.size + " perangkat (+" + (accessories.size - 2) + " lainnya)"
                else -> "Perangkat Terkoneksi · " + accessories.size + " perangkat"
            }
            setTextViewText(R.id.hub_accessory_count, accessoryCountText)
            setViewVisibility(R.id.hub_accessory_count, View.VISIBLE)
            setViewVisibility(R.id.hub_accessory_status_badge, if (accessories.isNotEmpty() && !permissionMissing) View.VISIBLE else View.GONE)
            setTextViewText(R.id.hub_accessory_status_badge, if (accessories.isNotEmpty() && !permissionMissing) "Tersambung" else "")
            accessorySlots.forEachIndexed { index, slot ->
                val accessory = accessories.getOrNull(index)
                val batteryColor = if ((accessory?.batteryPercent ?: 100) <= 20) palette.caution else palette.accent
                setImageViewBitmap(
                    slot.first,
                    WidgetBatteryRingRenderer.render(px(44), accessory?.batteryPercent, batteryColor, palette.outline)
                )
                setTextViewText(slot.second, accessory?.batteryPercent?.let { "$it%" } ?: "—")
                setTextViewText(slot.third, accessory?.let { iconFor(it.iconKey) }.orEmpty())
                setViewVisibility(slot.first, if (accessory == null) View.GONE else View.VISIBLE)
                setViewVisibility(slot.second, if (accessory == null) View.GONE else View.VISIBLE)
                setViewVisibility(slot.third, if (accessory == null) View.GONE else View.VISIBLE)
            }
            rowSlots.forEachIndexed { index, slot ->
                val (nameId, detailId, accessory) = slot
                setTextViewText(nameId, accessory?.name.orEmpty())
                setTextViewText(
                    detailId,
                    accessory?.let { "Tersambung · " + it.profile }.orEmpty()
                )
                setViewVisibility(nameId, if (accessory != null) View.VISIBLE else View.GONE)
                setViewVisibility(detailId, if (accessory != null) View.VISIBLE else View.GONE)
            }
            setViewVisibility(R.id.hub_accessory_1_container, if (accessories.isNotEmpty()) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.hub_accessory_2_container, if (accessories.size > 1) View.VISIBLE else View.GONE)
            val hasAccessories = accessories.isNotEmpty() && !permissionMissing
            setViewVisibility(R.id.hub_accessory_list, if (hasAccessories) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.hub_empty_state, if (hasAccessories) View.GONE else View.VISIBLE)
            setTextViewText(
                R.id.hub_empty_state,
                if (permissionMissing) "Izinkan Bluetooth untuk memantau TWS"
                else "Tidak ada perangkat Bluetooth terkoneksi"
            )
            setTextColor(R.id.hub_header, palette.foreground)
            setTextColor(
                R.id.hub_refresh_button,
                if (palette.isDark) 0xFF38BDF8.toInt() else 0xFF0284C7.toInt()
            )
            setTextColor(R.id.hub_empty_state, palette.secondary)
            setTextColor(R.id.hub_phone_icon, palette.secondary)
            setTextColor(R.id.hub_phone_badge, palette.accent)
            setTextColor(R.id.hub_accessory_status_badge, palette.accent)
            setTextColor(R.id.hub_phone_percent, palette.foreground)
            setTextColor(R.id.hub_phone_status, palette.secondary)
            setTextColor(R.id.hub_phone_metrics, palette.foreground)
            setTextColor(R.id.hub_accessory_count, palette.secondary)
            setTextColor(R.id.hub_accessory_1_percent, palette.foreground)
            setTextColor(R.id.hub_accessory_2_percent, palette.foreground)
            setTextColor(R.id.hub_accessory_1_name, palette.foreground)
            setTextColor(R.id.hub_accessory_2_name, palette.foreground)
            setTextColor(R.id.hub_accessory_1_detail, palette.secondary)
            setTextColor(R.id.hub_accessory_2_detail, palette.secondary)
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val refresh = Intent(context, BluetoothWidgetEventReceiver::class.java)
                    .setAction(BluetoothWidgetEventReceiver.ACTION_REFRESH)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                val pending = PendingIntent.getBroadcast(
                    context, 540000 + appWidgetId, refresh,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.hub_refresh_button, pending)
                setContentDescription(R.id.hub_refresh_button, "Refresh perangkat Bluetooth")
            }
        }
    }

    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScale(views, scale, 16f, R.id.hub_phone_percent)
        WidgetResizeScale.applyTextScale(
            views, scale, 9f,
            R.id.hub_phone_status, R.id.hub_phone_metrics, R.id.hub_accessory_count,
            R.id.hub_accessory_1_name, R.id.hub_accessory_2_name,
            R.id.hub_accessory_1_detail, R.id.hub_accessory_2_detail
        )
    }

    private fun iconFor(key: String): String = when (key) {
        "HEADSET" -> "🎧"
        "WATCH" -> "⌚"
        "SPEAKER" -> "🔊"
        else -> "ᛒ"
    }
}
