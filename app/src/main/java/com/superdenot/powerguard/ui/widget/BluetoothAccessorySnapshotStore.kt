package com.superdenot.powerguard.ui.widget

import android.content.Context

internal class BluetoothAccessorySnapshotStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("spg_widget_bluetooth", Context.MODE_PRIVATE)

    fun write(snapshot: BluetoothAccessorySnapshot) {
        val names = snapshot.accessories.map { listOf(it.name, it.profile).joinToString("|") }.toSet()
        prefs.edit()
            .putStringSet(KEY_ITEMS, names)
            .putLong(KEY_UPDATED, snapshot.updatedAtMillis)
            .apply()
    }

    fun read(): BluetoothAccessorySnapshot {
        val items = prefs.getStringSet(KEY_ITEMS, emptySet()).orEmpty().mapNotNull { raw ->
            val parts = raw.split("|", limit = 2)
            if (parts.size != 2) null else BluetoothAccessory(parts[0], parts[1], null)
        }.sortedBy { it.name.lowercase() }
        return BluetoothAccessorySnapshot(items, prefs.getLong(KEY_UPDATED, 0L))
    }

    companion object {
        private const val KEY_ITEMS = "connected_accessories"
        private const val KEY_UPDATED = "updated_at"
    }
}
