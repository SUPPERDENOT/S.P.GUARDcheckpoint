package com.superdenot.powerguard.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.MainActivity
import com.superdenot.powerguard.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Removes a duplicated trailing battery percentage from an accessory's display name. */
internal fun String.withoutBatteryPercentSuffix(): String =
    replace(Regex("""\s+(?:100|[1-9]?\d)%$"""), "").trimEnd()

/** Fixed 2×3 Bluetooth accessory instrument. Phone telemetry is intentionally excluded. */
class BentoDeckWidgetProvider : InstrumentWidgetProvider() {
    override val resizeBaseWidthDp = 144
    override val resizeBaseHeightDp = 204

    override fun beforeRender(context: Context) {
        val store = BluetoothAccessorySnapshotStore(context)
        val cached = store.read()
        if (cached.updatedAtMillis > 0L && System.currentTimeMillis() - cached.updatedAtMillis < 5_000L) return
        store.write(BluetoothAccessoryReader(context).readConnectedDevices())
    }

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews =
        renderRemoteViews(context, snapshot, appWidgetId, config, null, useStoredHistory = true, ignorePermissionForPreview = false)

    internal fun createPreviewRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig,
        mode: BentoDeckPreviewMode
    ): RemoteViews {
        val now = System.currentTimeMillis()
        val simulated = when (mode) {
            BentoDeckPreviewMode.EMPTY -> BluetoothAccessorySnapshot(
                updatedAtMillis = now, permissionGranted = true, adapterEnabled = true
            )
            BentoDeckPreviewMode.ONE_TWS -> BluetoothAccessorySnapshot(
                accessories = listOf(BluetoothAccessory("TWS Preview", "Audio", 76, "HEADSET", "preview-tws")),
                updatedAtMillis = now, permissionGranted = true, adapterEnabled = true
            )
            BentoDeckPreviewMode.THREE_DEVICES -> BluetoothAccessorySnapshot(
                accessories = listOf(
                    BluetoothAccessory("Aksesoris 18%", "Bluetooth", 18, "GENERIC", "preview-18"),
                    BluetoothAccessory("TWS 82%", "Audio", 82, "HEADSET", "preview-82"),
                    BluetoothAccessory("Aksesori", "Bluetooth", null, "GENERIC", "preview-unknown")
                ),
                updatedAtMillis = now, permissionGranted = true, adapterEnabled = true
            )
        }
        return renderRemoteViews(context, snapshot, appWidgetId, config, simulated, useStoredHistory = false, ignorePermissionForPreview = true)
    }

    private fun renderRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig,
        bluetoothOverride: BluetoothAccessorySnapshot?,
        useStoredHistory: Boolean,
        ignorePermissionForPreview: Boolean
    ): RemoteViews {
        val effectiveDimensions = WidgetEffectiveDimensions.forWidget(context, appWidgetId, 168, 204)
        val singleRingSizeDp = if (effectiveDimensions.widthDp >= 126 && effectiveDimensions.heightDp >= 185) 58 else 54
        val store = BluetoothAccessorySnapshotStore(context)
        val bluetooth = bluetoothOverride ?: store.read()
        val reader = BluetoothAccessoryReader(context)
        val permissionMissing = !ignorePermissionForPreview && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (!reader.hasConnectPermission() || !bluetooth.permissionGranted)
        val adapterEnabled = bluetooth.adapterEnabled == true
        val accessories = sortBluetoothAccessories(bluetooth.accessories)
        val palette = WidgetStyleResolver.resolve(config.forProvider(javaClass.name), snapshot.palette, null).palette
        val now = System.currentTimeMillis()
        val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(if (bluetooth.updatedAtMillis > 0L) bluetooth.updatedAtMillis else now))
        val pagePrefs = context.getSharedPreferences(PREFS_PAGE, Context.MODE_PRIVATE)
        val page = pagePrefs.getInt("page_$appWidgetId", 0).coerceAtLeast(0)
        val pageCount = if (accessories.size > 3) (accessories.size + 2) / 3 else 1
        val currentPage = page % pageCount
        val visible = if (accessories.size > 3) accessories.drop(currentPage * 3).take(3) else accessories.take(3)
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        val last = if (useStoredHistory) store.readLastAccessory() else null
        val emptyState = when {
            permissionMissing -> "Izin Perangkat Terdekat diperlukan"
            bluetooth.adapterEnabled == false -> "Bluetooth sedang mati"
            bluetooth.adapterEnabled == null -> "Status Bluetooth tidak tersedia"
            last != null -> "Riwayat aksesori tersedia"
            else -> "Belum ada aksesori terhubung"
        }
        val layout = baseViews(context, R.layout.widget_bento_deck, snapshot, 144f / 204f, appWidgetId, config.forProvider(javaClass.name)).apply {
            setTextViewText(R.id.hub_header, "AKSESORIS")
            setViewVisibility(R.id.hub_bluetooth_icon, View.VISIBLE)
            setTextViewTextSize(R.id.hub_header, TypedValue.COMPLEX_UNIT_DIP, 10.5f)
            setTextViewText(R.id.hub_updated_at, if (config.cardTapAction == WidgetCardTapAction.REFRESH_WIDGET) {
                WidgetManualRefreshFeedback.displayText(context, appWidgetId, stamp)
            } else stamp)
            setTextViewTextSize(R.id.hub_updated_at, TypedValue.COMPLEX_UNIT_DIP, 9.5f)
            setTextColor(R.id.hub_header, palette.foreground)
            setInt(R.id.hub_bluetooth_icon, "setColorFilter", 0xFF38BDF8.toInt())
            val refreshScanning = config.cardTapAction == WidgetCardTapAction.REFRESH_WIDGET &&
                WidgetManualRefreshFeedback.phase(context, appWidgetId) == RefreshPhase.SCANNING
            setTextColor(R.id.hub_updated_at, if (refreshScanning) palette.accent else palette.secondary)
            if (refreshScanning) setTextColor(R.id.hub_header, palette.accent)
            setTextColor(R.id.hub_refresh_button, palette.accent)
            setTextColor(R.id.widget_settings_button, palette.accent)
            setTextViewTextSize(R.id.hub_refresh_button, TypedValue.COMPLEX_UNIT_DIP, 14f)
            setTextViewTextSize(R.id.widget_settings_button, TypedValue.COMPLEX_UNIT_DIP, 14f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.hub_refresh_button, 24f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.hub_refresh_button, 36f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutWidth(R.id.widget_settings_button, 24f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.widget_settings_button, 36f, TypedValue.COMPLEX_UNIT_DIP)
            }
            val connected = accessories.isNotEmpty() && !permissionMissing && adapterEnabled
            val historyMode = !connected && last != null && !permissionMissing && bluetooth.adapterEnabled == true
            val showEmptyState = !connected && !historyMode
            setViewVisibility(R.id.hub_empty_container, if (showEmptyState) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.hub_empty_state, if (showEmptyState) View.VISIBLE else View.GONE)
            setTextViewText(R.id.hub_empty_state, emptyState)
            setTextColor(R.id.hub_empty_state, palette.secondary)
            setViewVisibility(R.id.hub_accessory_single, if ((connected && accessories.size == 1) || historyMode) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.hub_accessory_list, if (connected && accessories.size >= 2) View.VISIBLE else View.GONE)
            val single = accessories.singleOrNull().takeIf { connected }
            val historyTime = last?.let { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it.updatedAtMillis)) }
            val livePercent = single?.batteryPercent?.takeIf { it in 0..100 }
            val displayedPercent = if (single != null) livePercent else last?.batteryPercent?.takeIf { it in 0..100 }
            val singleColor = when {
                livePercent == null -> 0xFF38BDF8.toInt()
                livePercent <= 20 -> 0xFFF59E0B.toInt()
                else -> 0xFF10B981.toInt()
            }
            val displayedColor = if (historyMode) 0xFF64748B.toInt() else singleColor
            setImageViewBitmap(R.id.hub_accessory_single_ring, WidgetBatteryRingRenderer.render(px(singleRingSizeDp), displayedPercent, displayedColor, palette.instrumentGaugeOutline(), density))
            setTextViewTextSize(R.id.hub_accessory_single_percent, TypedValue.COMPLEX_UNIT_DIP, 15f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.hub_accessory_single_ring_frame, singleRingSizeDp.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.hub_accessory_single_ring_frame, singleRingSizeDp.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutWidth(R.id.hub_accessory_single_ring, singleRingSizeDp.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.hub_accessory_single_ring, singleRingSizeDp.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
            }
            val singleBatteryUnknown = single != null && livePercent == null
            setTextViewText(R.id.hub_accessory_single_percent, displayedPercent?.let { "$it%" }.orEmpty())
            setViewVisibility(R.id.hub_accessory_single_percent, if (singleBatteryUnknown) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.hub_accessory_single_bluetooth_icon, if (singleBatteryUnknown) View.VISIBLE else View.GONE)
            setTextColor(R.id.hub_accessory_single_percent, palette.foreground)
            setTextViewText(R.id.hub_accessory_single_name, (single?.name ?: last?.name.orEmpty()).withoutBatteryPercentSuffix())
            setTextViewText(R.id.hub_accessory_single_detail, when {
                historyMode -> "Terakhir • ${historyTime}"
                singleBatteryUnknown -> "Terhubung"
                else -> ""
            })
            setViewVisibility(R.id.hub_accessory_single_detail, if (historyMode || singleBatteryUnknown) View.VISIBLE else View.GONE)
            setTextViewText(R.id.hub_accessory_single_badge, "")
            setInt(R.id.hub_accessory_single_bluetooth_icon, "setColorFilter", 0xFF38BDF8.toInt())
            setTextColor(R.id.hub_accessory_single_name, palette.foreground)
            setTextColor(R.id.hub_accessory_single_detail, palette.secondary)
            setTextColor(R.id.hub_accessory_single_badge, palette.secondary)
            val rowIds = listOf(
                Triple(R.id.hub_accessory_1_container, R.id.hub_accessory_1_name, R.id.hub_accessory_1_percent) to (R.id.hub_accessory_1_bar to R.id.hub_accessory_1_bluetooth_icon),
                Triple(R.id.hub_accessory_2_container, R.id.hub_accessory_2_name, R.id.hub_accessory_2_percent) to (R.id.hub_accessory_2_bar to R.id.hub_accessory_2_bluetooth_icon),
                Triple(R.id.hub_accessory_3_container, R.id.hub_accessory_3_name, R.id.hub_accessory_3_percent) to (R.id.hub_accessory_3_bar to R.id.hub_accessory_3_bluetooth_icon)
            )
            rowIds.forEachIndexed { index, pair ->
                val (container, nameId, pctId) = pair.first
                val (barId, bluetoothIconId) = pair.second
                val accessory = visible.getOrNull(index)
                val unknownBattery = accessory != null && accessory.batteryPercent == null
                setViewVisibility(container, if (connected && accessories.size >= 2 && accessory != null) View.VISIBLE else View.GONE)
                setTextViewText(nameId, accessory?.name.orEmpty().withoutBatteryPercentSuffix())
                setTextViewText(pctId, accessory?.batteryPercent?.let { "$it%" } ?: "Terhubung")
                setViewVisibility(bluetoothIconId, if (unknownBattery) View.VISIBLE else View.GONE)
                setInt(bluetoothIconId, "setColorFilter", 0xFF38BDF8.toInt())
                setTextColor(nameId, palette.foreground)
                setTextColor(pctId, if (refreshScanning) palette.accent else if (unknownBattery) 0xFF38BDF8.toInt() else palette.secondary)
                setProgressBar(barId, 100, accessory?.batteryPercent ?: 0, false)
                setViewVisibility(barId, if (accessory?.batteryPercent != null) View.VISIBLE else View.INVISIBLE)
                setTextViewTextSize(nameId, TypedValue.COMPLEX_UNIT_DIP, if (accessories.size == 2) 11.5f else 10.5f)
            }
            val showPager = connected && accessories.size >= 4
            setViewVisibility(R.id.hub_page_button, if (showPager) View.VISIBLE else View.GONE)
            setTextViewText(R.id.hub_page_button, if (showPager) "+${accessories.size - 3} lagi ›" else "")
            setTextColor(R.id.hub_page_button, palette.accent)
            val showPermissionAction = permissionMissing && config.cardTapAction != WidgetCardTapAction.REFRESH_WIDGET
            setViewVisibility(R.id.hub_action_button, if (showPermissionAction) View.VISIBLE else View.GONE)
            setTextViewText(R.id.hub_action_button, if (showPermissionAction) "Izinkan" else "")
            setTextColor(R.id.hub_action_button, palette.caution)
            setOnClickPendingIntent(R.id.hub_action_button, null)
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val refresh = Intent(context, BluetoothWidgetEventReceiver::class.java).setAction(BluetoothWidgetEventReceiver.ACTION_REFRESH).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                setOnClickPendingIntent(R.id.hub_refresh_button, PendingIntent.getBroadcast(context, 540000 + appWidgetId, refresh, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                val pageIntent = Intent(context, BluetoothWidgetEventReceiver::class.java).setAction(BluetoothWidgetEventReceiver.ACTION_PAGE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                setOnClickPendingIntent(R.id.hub_page_button, PendingIntent.getBroadcast(context, 550000 + appWidgetId, pageIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                if (showPermissionAction) {
                    val open = Intent(context, MainActivity::class.java)
                        .putExtra(MainActivity.EXTRA_OPEN_PERMISSIONS, true)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    setOnClickPendingIntent(
                        R.id.hub_action_button,
                        PendingIntent.getActivity(
                            context, 560000 + appWidgetId, open,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                    )
                }
            }
        }
        return layout
    }

    override fun onWidgetDeleted(context: Context, appWidgetIds: IntArray) {
        val editor = context.getSharedPreferences(PREFS_PAGE, Context.MODE_PRIVATE).edit()
        appWidgetIds.forEach { editor.remove("page_$it") }
        editor.commit()
    }

    companion object { private const val PREFS_PAGE = "spg_widget_bento_pages" }
}