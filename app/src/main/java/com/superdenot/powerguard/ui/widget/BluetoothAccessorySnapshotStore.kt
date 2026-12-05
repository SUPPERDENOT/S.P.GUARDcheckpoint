package com.superdenot.powerguard.ui.widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal class BluetoothAccessorySnapshotStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("spg_widget_bluetooth", Context.MODE_PRIVATE)

    fun write(snapshot: BluetoothAccessorySnapshot) {
        val items = JSONArray()
        snapshot.accessories.forEach { item ->
            items.put(JSONObject()
                .put("name", item.name)
                .put("profile", item.profile)
                .put("icon", item.iconKey)
                .put("address", item.address.orEmpty())
                .put("battery", item.batteryPercent ?: -1))
        }
        prefs.edit()
            .putString(KEY_ITEMS, items.toString())
            .putBoolean(KEY_PERMISSION, snapshot.permissionGranted)
            .putLong(KEY_UPDATED, snapshot.updatedAtMillis)
            .apply()
    }

    fun removeDevice(address: String) {
        val current = read()
        write(current.copy(
            accessories = current.accessories.filterNot { it.address == address },
            updatedAtMillis = System.currentTimeMillis()
        ))
    }

    fun clear() {
        val current = read()
        write(BluetoothAccessorySnapshot(updatedAtMillis = System.currentTimeMillis(), permissionGranted = current.permissionGranted))
    }

    fun read(): BluetoothAccessorySnapshot {
        val raw = prefs.getString(KEY_ITEMS, "[]").orEmpty()
        val items = runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val battery = item.optInt("battery", -1).takeIf { it in 0..100 }
                    add(
                        BluetoothAccessory(
                            name = item.optString("name", "Bluetooth device"),
                            profile = item.optString("profile", "Bluetooth"),
                            batteryPercent = battery,
                            iconKey = item.optString("icon", "GENERIC"),
                            address = item.optString("address", "").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        return BluetoothAccessorySnapshot(
            accessories = items.sortedBy { it.name.lowercase() },
            updatedAtMillis = prefs.getLong(KEY_UPDATED, 0L),
            permissionGranted = prefs.getBoolean(KEY_PERMISSION, true)
        )
    }

    companion object {
        private const val KEY_ITEMS = "connected_accessories"
        private const val KEY_PERMISSION = "permission_granted"
        private const val KEY_UPDATED = "updated_at"
    }
}
