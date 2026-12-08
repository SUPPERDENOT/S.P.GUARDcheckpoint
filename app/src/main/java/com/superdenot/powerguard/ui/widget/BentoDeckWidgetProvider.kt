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

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val store = BluetoothAccessorySnapshotStore(context)
        val bluetooth = store.read()
        val reader = BluetoothAccessoryReader(context)
        val permissionMissing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (!reader.hasConnectPermission() || !bluetooth.permissionGranted)
        val adapterEnabled = bluetooth.adapterEnabled == true
        val accessories = bluetooth.accessories
            .map { it.copy(batteryPercent = normalizeBluetoothBatteryLevel(it.batteryPercent)) }
            .distinctBy { it.address?.lowercase(Locale.ROOT) ?: it.name.trim().lowercase(Locale.ROOT) }
            .sortedWith(compareBy<BluetoothAccessory> { it.batteryPercent == null }.thenBy { it.batteryPercent ?: Int.MAX_VALUE }.thenBy { it.name.lowercase(Locale.ROOT) })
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
        val last = store.readLastAccessory()
        val emptyState = when {
            permissionMissing -> "Izin Bluetooth diperlukan"
            bluetooth.adapterEnabled == false -> "Bluetooth sedang mati"
            bluetooth.adapterEnabled == null -> "Status Bluetooth tidak tersedia"
            last != null -> "Riwayat aksesori tersedia"
            else -> "Belum ada aksesori terhubung"
        }
        val layout = baseViews(context, R.layout.widget_bento_deck, snapshot, 144f / 204f, appWidgetId, config.forProvider(javaClass.name)).apply {
            setTextViewText(R.id.hub_header, "ᛒ AKSESORIS")
            setTextViewTextSize(R.id.hub_header, TypedValue.COMPLEX_UNIT_DIP, 10.5f)
            setTextViewText(R.id.hub_updated_at, stamp)
            setTextViewTextSize(R.id.hub_updated_at, TypedValue.COMPLEX_UNIT_DIP, 9.5f)
            setTextColor(R.id.hub_header, palette.foreground)
            setTextColor(R.id.hub_updated_at, palette.secondary)
            setTextColor(R.id.hub_refresh_button, palette.accent)
            setTextColor(R.id.widget_settings_button, palette.accent)
            setTextViewTextSize(R.id.hub_refresh_button, TypedValue.COMPLEX_UNIT_DIP, 15f)
            setTextViewTextSize(R.id.widget_settings_button, TypedValue.COMPLEX_UNIT_DIP, 15f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.hub_refresh_button, 28f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.hub_refresh_button, 36f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutWidth(R.id.widget_settings_button, 28f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.widget_settings_button, 36f, TypedValue.COMPLEX_UNIT_DIP)
            }
            val connected = accessories.isNotEmpty() && !permissionMissing && adapterEnabled
            setViewVisibility(R.id.hub_empty_state, if (connected || (last != null && !permissionMissing && bluetooth.adapterEnabled == true)) View.GONE else View.VISIBLE)
            setTextViewText(R.id.hub_empty_state, emptyState)
            setTextColor(R.id.hub_empty_state, palette.secondary)
            val historyMode = !connected && last != null && !permissionMissing && bluetooth.adapterEnabled == true
            setViewVisibility(R.id.hub_accessory_single, if ((connected && accessories.size == 1) || historyMode) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.hub_accessory_list, if (connected && accessories.size >= 2) View.VISIBLE else View.GONE)
            val single = accessories.singleOrNull().takeIf { connected }
            val historyTime = last?.let { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it.updatedAtMillis)) }
            val singleColor = when {
                single?.batteryPercent == null -> 0xFF38BDF8.toInt()
                single?.batteryPercent?.let { it <= 20 } == true -> 0xFFF59E0B.toInt()
                else -> 0xFF10B981.toInt()
            }
            val displayedPercent = single?.batteryPercent ?: last?.batteryPercent
            val displayedColor = if (historyMode) 0xFF64748B.toInt() else singleColor
            setImageViewBitmap(R.id.hub_accessory_single_ring, WidgetBatteryRingRenderer.render(px(54), displayedPercent, displayedColor, palette.instrumentGaugeOutline(), density))
            setTextViewText(R.id.hub_accessory_single_percent, displayedPercent?.let { "$it%" } ?: "ᛒ")
            setTextColor(R.id.hub_accessory_single_percent, if (displayedPercent == null) 0xFF38BDF8.toInt() else palette.foreground)
            setTextViewText(R.id.hub_accessory_single_name, single?.name ?: last?.name.orEmpty())
            setTextViewText(R.id.hub_accessory_single_detail, when { historyMode -> "Terakhir • ${historyTime}"; single?.batteryPercent != null -> "Baterai ${single.batteryPercent}%"; single != null -> "Terhubung"; else -> "" })
            setTextViewText(R.id.hub_accessory_single_badge, "")
            setTextColor(R.id.hub_accessory_single_name, palette.foreground)
            setTextColor(R.id.hub_accessory_single_detail, palette.secondary)
            setTextColor(R.id.hub_accessory_single_badge, palette.secondary)
            val rowIds = listOf(
                Triple(R.id.hub_accessory_1_container, R.id.hub_accessory_1_name, R.id.hub_accessory_1_percent) to R.id.hub_accessory_1_bar,
                Triple(R.id.hub_accessory_2_container, R.id.hub_accessory_2_name, R.id.hub_accessory_2_percent) to R.id.hub_accessory_2_bar,
                Triple(R.id.hub_accessory_3_container, R.id.hub_accessory_3_name, R.id.hub_accessory_3_percent) to R.id.hub_accessory_3_bar
            )
            rowIds.forEachIndexed { index, pair ->
                val (container, nameId, pctId) = pair.first
                val accessory = visible.getOrNull(index)
                setViewVisibility(container, if (connected && accessories.size >= 2 && accessory != null) View.VISIBLE else View.GONE)
                setTextViewText(nameId, accessory?.name.orEmpty())
                setTextViewText(pctId, accessory?.batteryPercent?.let { "$it%" } ?: "Terhubung")
                setTextColor(nameId, palette.foreground)
                setTextColor(pctId, palette.secondary)
                setProgressBar(pair.second, 100, accessory?.batteryPercent ?: 0, false)
                setViewVisibility(pair.second, if (accessory?.batteryPercent != null) View.VISIBLE else View.INVISIBLE)
                setTextViewTextSize(nameId, TypedValue.COMPLEX_UNIT_DIP, if (accessories.size == 2) 11.5f else 10.5f)
            }
            val showPager = connected && accessories.size >= 4
            setViewVisibility(R.id.hub_page_button, if (showPager) View.VISIBLE else View.GONE)
            setTextViewText(R.id.hub_page_button, if (showPager) "+${accessories.size - 3} lagi ›" else "")
            setTextColor(R.id.hub_page_button, palette.accent)
            val showAction = !connected && (permissionMissing || bluetooth.adapterEnabled == false || last != null)
            setViewVisibility(R.id.hub_action_button, if (showAction) View.VISIBLE else View.GONE)
            setTextViewText(R.id.hub_action_button, when { permissionMissing -> "Atur Izin ›"; bluetooth.adapterEnabled == false -> "Aktifkan ›"; last != null -> "Buka App ›"; else -> "" })
            setTextColor(R.id.hub_action_button, if (permissionMissing || bluetooth.adapterEnabled == false) palette.caution else palette.accent)
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val refresh = Intent(context, BluetoothWidgetEventReceiver::class.java).setAction(BluetoothWidgetEventReceiver.ACTION_REFRESH).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                setOnClickPendingIntent(R.id.hub_refresh_button, PendingIntent.getBroadcast(context, 540000 + appWidgetId, refresh, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                val pageIntent = Intent(context, BluetoothWidgetEventReceiver::class.java).setAction(BluetoothWidgetEventReceiver.ACTION_PAGE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                setOnClickPendingIntent(R.id.hub_page_button, PendingIntent.getBroadcast(context, 550000 + appWidgetId, pageIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                val open = Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_PERMISSIONS, true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                setOnClickPendingIntent(R.id.hub_action_button, PendingIntent.getActivity(context, 560000 + appWidgetId, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            }
        }
        return layout
    }

    companion object { private const val PREFS_PAGE = "spg_widget_bento_pages" }
}