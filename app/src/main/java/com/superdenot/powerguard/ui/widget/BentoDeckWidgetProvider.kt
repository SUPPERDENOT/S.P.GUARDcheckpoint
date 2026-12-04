package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R

/** 4×2 Device & TWS Battery Hub. Accessory battery levels remain unknown unless a public API exposes them. */
class BentoDeckWidgetProvider : InstrumentWidgetProvider() {
    override val resizeBaseWidthDp = 280
    override val resizeBaseHeightDp = 164
    override fun beforeRender(context: Context) {
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessoryReader(context).readConnectedDevices())
    }

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val telemetry = snapshot.telemetry
        val reader = BluetoothAccessoryReader(context)
        val accessories = BluetoothAccessorySnapshotStore(context).read().accessories
        val palette = WidgetStyleResolver.resolve(config, snapshot.palette, telemetry.temperatureCelsius).palette
        val permissionMissing = !reader.hasConnectPermission()
        return baseViews(context, R.layout.widget_bento_deck, snapshot, 280f / 164f, appWidgetId, config).apply {
            setTextViewText(R.id.hub_phone_battery, telemetry.batteryPercent?.let { "${it}%" } ?: "Baterai tidak diekspos")
            setTextViewText(R.id.hub_phone_status, WidgetTelemetryFormatter.batteryStatus(telemetry))
            setTextViewText(R.id.hub_accessory_count, if (permissionMissing) "Izin Bluetooth diperlukan" else "${accessories.size} perangkat terhubung")
            val slots = listOf(
                Triple(R.id.hub_accessory_1_name, R.id.hub_accessory_1_detail, accessories.getOrNull(0)),
                Triple(R.id.hub_accessory_2_name, R.id.hub_accessory_2_detail, accessories.getOrNull(1))
            )
            slots.forEach { (nameId, detailId, accessory) ->
                setTextViewText(nameId, accessory?.name ?: if (permissionMissing) "Bluetooth belum diizinkan" else "Tidak ada aksesori aktif")
                setTextViewText(detailId, accessory?.let { "${it.profile} · Baterai tidak diekspos" } ?: "")
                setViewVisibility(detailId, if (accessory == null) View.GONE else View.VISIBLE)
            }
            setTextColor(R.id.hub_phone_battery, palette.foreground)
            setTextColor(R.id.hub_phone_status, palette.secondary)
            setTextColor(R.id.hub_accessory_count, palette.secondary)
            bindTextColors(this, palette, R.id.hub_accessory_1_name, R.id.hub_accessory_2_name)
            setTextColor(R.id.hub_accessory_1_detail, palette.secondary)
            setTextColor(R.id.hub_accessory_2_detail, palette.secondary)
        }
    }
    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScale(views, scale, 15f, R.id.hub_phone_battery)
        WidgetResizeScale.applyTextScale(views, scale, 11f, R.id.hub_phone_status, R.id.hub_accessory_count,
            R.id.hub_accessory_1_name, R.id.hub_accessory_2_name)
    }
}
