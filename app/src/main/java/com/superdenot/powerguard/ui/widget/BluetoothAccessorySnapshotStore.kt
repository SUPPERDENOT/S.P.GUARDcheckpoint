package com.superdenot.powerguard.ui.widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal data class LastBluetoothAccessory(val name: String, val batteryPercent: Int?, val updatedAtMillis: Long)

internal class BluetoothAccessorySnapshotStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("spg_widget_bluetooth", Context.MODE_PRIVATE)

    fun write(snapshot: BluetoothAccessorySnapshot, nowMillis: Long = System.currentTimeMillis()) = synchronized(LOCK) {
        val now = nowMillis
        val blocked = recentlyDisconnectedAddresses(now).keys
        val items = JSONArray()
        snapshot.accessories.filterNot { it.address != null && it.address in blocked }.forEach { item ->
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
            .putInt(KEY_ADAPTER_ENABLED, snapshot.adapterEnabled?.let { if (it) 1 else 0 } ?: -1)
            .putLong(KEY_UPDATED, snapshot.updatedAtMillis)
            .apply()
    }

    fun removeDevice(address: String) = synchronized(LOCK) {
        val now = System.currentTimeMillis()
        val current = readLocked(now)
        current.accessories.firstOrNull { it.address == address }?.let { item ->
            val history = JSONObject().put("name", item.name).put("battery", item.batteryPercent ?: -1).put("updated", now)
            prefs.edit().putString(KEY_LAST_ITEM, history.toString()).apply()
        }
        writeLocked(current.copy(
            accessories = current.accessories.filterNot { it.address == address },
            updatedAtMillis = now
        ), now)
    }

    fun markRecentlyDisconnected(address: String, nowMillis: Long = System.currentTimeMillis()) = synchronized(LOCK) {
        if (address.isBlank()) return@synchronized
        val active = recentlyDisconnectedAddresses(nowMillis).toMutableMap()
        active[address] = nowMillis + RECENT_DISCONNECT_TTL_MS
        persistDisconnects(active)
    }

    fun clearRecentlyDisconnected(address: String, nowMillis: Long = System.currentTimeMillis()) = synchronized(LOCK) {
        if (address.isBlank()) return@synchronized
        val active = recentlyDisconnectedAddresses(nowMillis).toMutableMap()
        active.remove(address)
        persistDisconnects(active)
    }

    fun isRecentlyDisconnected(address: String, nowMillis: Long = System.currentTimeMillis()): Boolean = synchronized(LOCK) {
        recentlyDisconnectedAddresses(nowMillis).containsKey(address)
    }

    fun clear(adapterEnabled: Boolean? = false) = synchronized(LOCK) {
        val now = System.currentTimeMillis()
        val current = readLocked(now)
        current.accessories.firstOrNull()?.let { item -> prefs.edit().putString(KEY_LAST_ITEM, JSONObject().put("name", item.name).put("battery", item.batteryPercent ?: -1).put("updated", now).toString()).apply() }
        writeLocked(BluetoothAccessorySnapshot(
            updatedAtMillis = now,
            permissionGranted = current.permissionGranted,
            adapterEnabled = adapterEnabled ?: current.adapterEnabled
        ), now)
    }

    fun touchSnapshotTimestamp(nowMillis: Long = System.currentTimeMillis()) = synchronized(LOCK) {
        prefs.edit().putLong(KEY_UPDATED, nowMillis).apply()
    }

    fun read(nowMillis: Long = System.currentTimeMillis()): BluetoothAccessorySnapshot = synchronized(LOCK) { readLocked(nowMillis) }

    fun readLastAccessory(): LastBluetoothAccessory? = synchronized(LOCK) {
        val raw = prefs.getString(KEY_LAST_ITEM, null) ?: return@synchronized null
        runCatching {
            val item = JSONObject(raw)
            val updated = item.optLong("updated", 0L)
            if (updated <= 0L) null else LastBluetoothAccessory(
                item.optString("name", "Bluetooth device"),
                item.optInt("battery", -1).takeIf { it in 0..100 },
                updated
            )
        }.getOrNull()
    }

    private fun readLocked(nowMillis: Long): BluetoothAccessorySnapshot {
        val blocked = recentlyDisconnectedAddresses(nowMillis).keys
        val raw = prefs.getString(KEY_ITEMS, "[]").orEmpty()
        val items = runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val address = item.optString("address", "").takeIf { it.isNotBlank() }
                    if (address != null && address in blocked) continue
                    val battery = item.optInt("battery", -1).takeIf { it in 0..100 }
                    add(BluetoothAccessory(
                        name = item.optString("name", "Bluetooth device"),
                        profile = item.optString("profile", "Bluetooth"),
                        batteryPercent = battery,
                        iconKey = item.optString("icon", "GENERIC"),
                        address = address
                    ))
                }
            }
        }.getOrDefault(emptyList())
        return BluetoothAccessorySnapshot(
            accessories = items.sortedBy { it.name.lowercase() },
            updatedAtMillis = prefs.getLong(KEY_UPDATED, 0L),
            permissionGranted = prefs.getBoolean(KEY_PERMISSION, true),
            adapterEnabled = when (prefs.getInt(KEY_ADAPTER_ENABLED, -1)) {
                1 -> true
                0 -> false
                else -> null
            }
        )
    }

    private fun writeLocked(snapshot: BluetoothAccessorySnapshot, nowMillis: Long) {
        val blocked = recentlyDisconnectedAddresses(nowMillis).keys
        val items = JSONArray()
        snapshot.accessories.filterNot { it.address != null && it.address in blocked }.forEach { item ->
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
            .putInt(KEY_ADAPTER_ENABLED, snapshot.adapterEnabled?.let { if (it) 1 else 0 } ?: -1)
            .putLong(KEY_UPDATED, snapshot.updatedAtMillis)
            .apply()
    }

    private fun recentlyDisconnectedAddresses(nowMillis: Long): Map<String, Long> {
        val raw = prefs.getString(KEY_RECENT_DISCONNECTS, "{}").orEmpty()
        val active = runCatching {
            val json = JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val address = keys.next()
                    val expiresAt = json.optLong(address, 0L)
                    if (expiresAt > nowMillis) put(address, expiresAt)
                }
            }
        }.getOrDefault(emptyMap())
        persistDisconnects(active)
        return active
    }

    private fun persistDisconnects(values: Map<String, Long>) {
        val json = JSONObject()
        values.forEach { (address, expiresAt) -> json.put(address, expiresAt) }
        prefs.edit().putString(KEY_RECENT_DISCONNECTS, json.toString()).apply()
    }

    companion object {
        const val RECENT_DISCONNECT_TTL_MS = 8_000L
        private val LOCK = Any()
        private const val KEY_ITEMS = "connected_accessories"
        private const val KEY_PERMISSION = "permission_granted"
        private const val KEY_ADAPTER_ENABLED = "adapter_enabled"
        private const val KEY_UPDATED = "updated_at"
        private const val KEY_RECENT_DISCONNECTS = "recently_disconnected_addresses"
        private const val KEY_LAST_ITEM = "last_accessory"
    }
}
