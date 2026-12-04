package com.superdenot.powerguard.ui.widget

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

internal data class BluetoothAccessory(
    val name: String,
    val profile: String,
    val batteryPercent: Int? = null
)

internal data class BluetoothAccessorySnapshot(
    val accessories: List<BluetoothAccessory> = emptyList(),
    val updatedAtMillis: Long = 0L
)

internal class BluetoothAccessoryReader(private val context: Context) {
    fun hasConnectPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun readConnectedDevices(): BluetoothAccessorySnapshot {
        if (!hasConnectPermission()) return BluetoothAccessorySnapshot(updatedAtMillis = System.currentTimeMillis())
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            ?: return BluetoothAccessorySnapshot(updatedAtMillis = System.currentTimeMillis())
        val adapter = manager.adapter ?: return BluetoothAccessorySnapshot(updatedAtMillis = System.currentTimeMillis())
        if (!adapter.isEnabled) return BluetoothAccessorySnapshot(updatedAtMillis = System.currentTimeMillis())
        // Public profile APIs expose connection state, not a portable accessory battery percentage.
        val devices = linkedMapOf<String, BluetoothAccessory>()
        listOf(BluetoothProfile.HEADSET, BluetoothProfile.A2DP).forEach { profile ->
            val proxy = runCatching { manager.getConnectedDevices(profile) }.getOrNull().orEmpty()
            proxy.forEach { device ->
                val label = runCatching { (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) device.alias else null) ?: device.name }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: "Bluetooth device"
                val key = runCatching { device.address }.getOrNull() ?: label
                val profileName = if (profile == BluetoothProfile.HEADSET) "Headset" else "Audio"
                devices.putIfAbsent(key, BluetoothAccessory(label, profileName, null))
            }
        }
        return BluetoothAccessorySnapshot(devices.values.toList(), System.currentTimeMillis())
    }
}
