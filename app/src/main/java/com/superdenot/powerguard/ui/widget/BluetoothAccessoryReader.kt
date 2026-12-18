package com.superdenot.powerguard.ui.widget

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

internal data class BluetoothAccessory(
    val name: String,
    val profile: String,
    val batteryPercent: Int? = null,
    val iconKey: String = "GENERIC",
    val address: String? = null
)

internal data class BluetoothAccessorySnapshot(
    val accessories: List<BluetoothAccessory> = emptyList(),
    val updatedAtMillis: Long = 0L,
    val permissionGranted: Boolean = true,
    val adapterEnabled: Boolean? = true
)

internal class BluetoothAccessoryReader(private val context: Context) {
    fun hasConnectPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun readConnectedDevices(): BluetoothAccessorySnapshot {
        val permissionGranted = hasConnectPermission()
        widgetDiagnosticInfo(
            WIDGET_DIAGNOSTICS_TAG,
            "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_reader_started bluetoothConnectPermission=$permissionGranted"
        )
        return try {
            readConnectedDevicesUnsafe()
        } catch (error: SecurityException) {
            widgetDiagnosticWarn(
                WIDGET_DIAGNOSTICS_TAG,
                "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_reader_permission_denied exceptionType=${widgetDiagnosticExceptionType(error)}"
            )
            bluetoothPermissionDeniedSnapshot().also { snapshot ->
                widgetDiagnosticInfo(
                    WIDGET_DIAGNOSTICS_TAG,
                    "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_reader_completed reason=permission_denied ${bluetoothSnapshotDiagnosticSummary(snapshot)}"
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun readConnectedDevicesUnsafe(): BluetoothAccessorySnapshot {
        val now = System.currentTimeMillis()
        if (!hasConnectPermission()) {
            val snapshot = BluetoothAccessorySnapshot(updatedAtMillis = now, permissionGranted = false, adapterEnabled = null)
            widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_reader_unavailable reason=permission_denied ${bluetoothSnapshotDiagnosticSummary(snapshot)}")
            return snapshot
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            ?: return BluetoothAccessorySnapshot(updatedAtMillis = now, adapterEnabled = null).also {
                widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_reader_unavailable reason=manager_unavailable ${bluetoothSnapshotDiagnosticSummary(it)}")
            }
        val adapter = manager.adapter
            ?: return BluetoothAccessorySnapshot(updatedAtMillis = now, adapterEnabled = null).also {
                widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_reader_unavailable reason=adapter_unavailable ${bluetoothSnapshotDiagnosticSummary(it)}")
            }
        val adapterEnabled = bluetoothApiCall { adapter.isEnabled }
        widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_reader_adapter_state adapterState=${adapterEnabled?.let { if (it) "ON" else "OFF" } ?: "UNKNOWN"}")
        if (adapterEnabled != true) {
            val snapshot = BluetoothAccessorySnapshot(updatedAtMillis = now, adapterEnabled = adapterEnabled)
            widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_reader_unavailable reason=adapter_not_enabled ${bluetoothSnapshotDiagnosticSummary(snapshot)}")
            return snapshot
        }

        val devices = linkedMapOf<String, BluetoothAccessory>()
        val profileCounts = mutableListOf<String>()
        val profiles = mutableListOf(
            BluetoothProfile.GATT to "BLE",
            BluetoothProfile.HEADSET to "Headset",
            BluetoothProfile.A2DP to "Audio"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            profiles += BluetoothProfile.LE_AUDIO to "LE Audio"
        }
        profiles.forEach { (profile, profileName) ->
            val connected = bluetoothApiCall { manager.getConnectedDevices(profile) }.orEmpty()
            profileCounts += "$profileName=${connected.size}"
            widgetDiagnosticInfo(
                WIDGET_DIAGNOSTICS_TAG,
                "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_reader_profile_checked profile=$profileName resultCount=${connected.size}"
            )
            connected.forEach { device ->
                addDevice(devices, device, profileName, shouldAttemptGattBatteryRead(profile))
            }
        }

        // Some vendor stacks expose the connected state on bonded devices only.
        // This hidden method is best-effort and is never required for normal operation.
        val bondedDevices = bluetoothApiCall { adapter.bondedDevices }.orEmpty()
        var bondedConnectedCount = 0
        bondedDevices.forEach { device ->
            val connected = bluetoothApiCall {
                BluetoothDevice::class.java.getMethod("isConnected").invoke(device) as? Boolean
            } == true
            // The hidden isConnected() result does not identify the profile. Use the
            // public device type only to allow GATT fallback for LE-capable devices.
            val gattCapable = bluetoothApiCall { supportsGattBatteryService(device.type) } ?: false
            if (connected) {
                bondedConnectedCount++
                addDevice(devices, device, "Bluetooth", gattCapable)
            }
        }
        profileCounts += "BondedConnected=$bondedConnectedCount"

        val snapshot = BluetoothAccessorySnapshot(
            accessories = devices.values.sortedBy { it.name.lowercase() },
            updatedAtMillis = now,
            permissionGranted = true,
            adapterEnabled = true
        )
        widgetDiagnosticInfo(
            WIDGET_DIAGNOSTICS_TAG,
            "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_reader_completed checkedProfiles=${profileCounts.joinToString(",")} ${bluetoothSnapshotDiagnosticSummary(snapshot)}"
        )
        return snapshot
    }

    /** One-shot HEADSET/A2DP profile-proxy read, in addition to the synchronous manager snapshot. */
    @SuppressLint("MissingPermission")
    fun requestProfileProxySnapshot(onSnapshot: (BluetoothAccessorySnapshot) -> Unit) {
        widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_profile_proxy_started")
        try {
            requestProfileProxySnapshotUnsafe(onSnapshot)
        } catch (error: SecurityException) {
            widgetDiagnosticWarn(
                WIDGET_DIAGNOSTICS_TAG,
                "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_profile_proxy_failed exceptionType=${widgetDiagnosticExceptionType(error)}"
            )
            onSnapshot(bluetoothPermissionDeniedSnapshot())
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestProfileProxySnapshotUnsafe(onSnapshot: (BluetoothAccessorySnapshot) -> Unit) {
        val initial = readConnectedDevices()
        if (!initial.permissionGranted || initial.adapterEnabled != true) {
            widgetDiagnosticInfo(
                WIDGET_DIAGNOSTICS_TAG,
                "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_profile_proxy_skipped reason=reader_unavailable ${bluetoothSnapshotDiagnosticSummary(initial)}"
            )
            onSnapshot(initial)
            return
        }
        val app = context.applicationContext
        val manager = app.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            ?: run { onSnapshot(initial); return }
        val adapter = manager.adapter ?: run { onSnapshot(initial); return }
        if (!profileProxyReadInFlight.compareAndSet(false, true)) return
        val merged = linkedMapOf<String, BluetoothAccessory>()
        initial.accessories.forEach { item -> item.address?.let { merged[it] = item } }
        val pendingProfiles = mutableSetOf(BluetoothProfile.HEADSET, BluetoothProfile.A2DP).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(BluetoothProfile.LE_AUDIO)
        }
        widgetDiagnosticInfo(
            WIDGET_DIAGNOSTICS_TAG,
            "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_profile_proxy_profiles_requested profileCount=${pendingProfiles.size}"
        )
        val lock = Any()
        val completed = AtomicBoolean(false)
        val handler = Handler(Looper.getMainLooper())
        var timeout: Runnable? = null
        fun complete(resultOverride: BluetoothAccessorySnapshot? = null, reason: String = "profiles_complete") {
            if (!completed.compareAndSet(false, true)) return
            timeout?.let(handler::removeCallbacks)
            profileProxyReadInFlight.set(false)
            val result = resultOverride ?: synchronized(lock) {
                BluetoothAccessorySnapshot(
                    merged.values.sortedBy { it.name.lowercase() },
                    System.currentTimeMillis(),
                    permissionGranted = true,
                    adapterEnabled = initial.adapterEnabled
                )
            }
            widgetDiagnosticInfo(
                WIDGET_DIAGNOSTICS_TAG,
                "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_profile_proxy_completed reason=$reason ${bluetoothSnapshotDiagnosticSummary(result)}"
            )
            onSnapshot(result)
        }
        timeout = Runnable { complete(reason = "timeout") }
        handler.postDelayed(timeout!!, PROFILE_PROXY_TIMEOUT_MS)
        val listener = object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                if (completed.get()) {
                    runCatching { adapter.closeProfileProxy(profile, proxy) }.onFailure { error ->
                        widgetDiagnosticWarn(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_profile_proxy_close_failed profile=$profile exceptionType=${widgetDiagnosticExceptionType(error)}")
                    }
                    return
                }
                val shouldComplete = try {
                    val connectedDevices = bluetoothApiCall { proxy.connectedDevices }.orEmpty()
                    val profileName = when (profile) {
                        BluetoothProfile.HEADSET -> "Headset"
                        BluetoothProfile.A2DP -> "Audio"
                        BluetoothProfile.LE_AUDIO -> "LE Audio"
                        else -> "Bluetooth"
                    }
                    widgetDiagnosticInfo(
                        WIDGET_DIAGNOSTICS_TAG,
                        "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_profile_proxy_result profile=$profileName resultCount=${connectedDevices.size}"
                    )
                    synchronized(lock) {
                        connectedDevices.forEach { device -> addDevice(merged, device, profileName, gattConnected = false) }
                        pendingProfiles.remove(profile)
                        pendingProfiles.isEmpty()
                    }
                } catch (error: SecurityException) {
                    widgetDiagnosticWarn(
                        WIDGET_DIAGNOSTICS_TAG,
                        "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_profile_proxy_permission_revoked profile=$profile exceptionType=${widgetDiagnosticExceptionType(error)}"
                    )
                    runCatching { adapter.closeProfileProxy(profile, proxy) }.onFailure { closeError ->
                        widgetDiagnosticWarn(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_profile_proxy_close_failed profile=$profile exceptionType=${widgetDiagnosticExceptionType(closeError)}")
                    }
                    complete(bluetoothPermissionDeniedSnapshot(), "permission_revoked")
                    return
                }
                runCatching { adapter.closeProfileProxy(profile, proxy) }.onFailure { error ->
                    widgetDiagnosticWarn(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_profile_proxy_close_failed profile=$profile exceptionType=${widgetDiagnosticExceptionType(error)}")
                }
                if (shouldComplete) complete()
            }
            override fun onServiceDisconnected(profile: Int) {
                widgetDiagnosticInfo(
                    WIDGET_DIAGNOSTICS_TAG,
                    "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_profile_proxy_disconnected profile=$profile"
                )
                val shouldComplete = synchronized(lock) {
                    pendingProfiles.remove(profile)
                    pendingProfiles.isEmpty()
                }
                if (shouldComplete) complete()
            }
        }
        pendingProfiles.toList().forEach { profile ->
            val accepted = bluetoothApiCall { adapter.getProfileProxy(app, listener, profile) } ?: false
            widgetDiagnosticInfo(
                WIDGET_DIAGNOSTICS_TAG,
                "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_profile_proxy_request profile=$profile accepted=$accepted"
            )
            if (!accepted) synchronized(lock) { pendingProfiles.remove(profile) }
        }
        if (synchronized(lock) { pendingProfiles.isEmpty() }) complete()
    }

    @SuppressLint("MissingPermission")
    private fun addDevice(
        target: MutableMap<String, BluetoothAccessory>,
        device: BluetoothDevice,
        profileName: String,
        gattConnected: Boolean
    ) {
        val address = bluetoothApiCall { device.address } ?: return
        if (BluetoothAccessorySnapshotStore(context).isRecentlyDisconnected(address)) return
        val name = bluetoothApiCall {
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) device.alias else null) ?: device.name
        }?.takeIf { it.isNotBlank() } ?: "Bluetooth device"
        val icon = classify(device, name)
        val battery = reflectedBatteryLevel(device) ?: BluetoothBatteryLevelCache.read(context, address)
        val normalizedName = normalizeBluetoothAccessoryName(name)
        val duplicateKey = target.entries.firstOrNull { (key, item) ->
            key.equals(address, ignoreCase = true) ||
                ((item.address == null || address.isBlank()) && normalizeBluetoothAccessoryName(item.name) == normalizedName)
        }?.key ?: address
        val previous = target[duplicateKey]
        target[duplicateKey] = BluetoothAccessory(name, profileName, battery ?: previous?.batteryPercent, icon, address)
        if (battery == null && gattConnected) {
            BluetoothGattBatteryReader.request(context, device)
        }
    }

    @SuppressLint("MissingPermission")
    private fun reflectedBatteryLevel(device: BluetoothDevice): Int? = bluetoothApiCall {
        // getBatteryLevel is not part of the public SDK. Never make it a dependency;
        // hidden-API restrictions or vendor differences simply fall through to cache/GATT.
        BluetoothDevice::class.java.getMethod("getBatteryLevel").invoke(device) as? Int
    }?.let(::normalizeBluetoothBatteryLevel)

    @SuppressLint("MissingPermission")
    private fun classify(device: BluetoothDevice, name: String): String {
        val deviceClass = bluetoothApiCall { device.bluetoothClass?.deviceClass ?: 0 } ?: 0
        return classifyBluetoothAccessory(name, deviceClass)
    }

    companion object {
        private const val PROFILE_PROXY_TIMEOUT_MS = 1_800L
        private val profileProxyReadInFlight = AtomicBoolean(false)
    }
}

internal fun bluetoothSnapshotDiagnosticSummary(snapshot: BluetoothAccessorySnapshot): String {
    val available = snapshot.accessories.count { accessory -> accessory.batteryPercent?.let { it in 0..100 } == true }
    val unavailable = snapshot.accessories.size - available
    val adapterState = when (snapshot.adapterEnabled) {
        true -> "ON"
        false -> "OFF"
        null -> "UNKNOWN"
    }
    return "permissionGranted=${snapshot.permissionGranted} adapterState=$adapterState totalDevices=${snapshot.accessories.size} batteryLevelAvailable=$available batteryLevelUnavailable=$unavailable"
}

internal object BluetoothBatteryLevelCache {
    private const val PREFS = "spg_widget_bluetooth_battery"
    fun read(context: Context, address: String): Int? =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(address, -1).takeIf { it in 0..100 }

    fun write(context: Context, address: String, value: Int) {
        if (value !in 0..100) return
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(address, value).apply()
    }
}

/** Best-effort Battery Service read for already-connected GATT devices; no scanning or polling. */
private object BluetoothGattBatteryReader {
    private val activeAddresses = ConcurrentHashMap.newKeySet<String>()
    private val lastAttemptAt = ConcurrentHashMap<String, Long>()
    private val handler = Handler(Looper.getMainLooper())
    private val serviceUuid = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
    private val levelUuid = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")

    @SuppressLint("MissingPermission")
    fun request(context: Context, device: BluetoothDevice) {
        val app = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            BluetoothWidgetSync.refresh(app)
            return
        }
        val address = bluetoothApiCall { device.address } ?: return
        val now = SystemClock.elapsedRealtime()
        val previous = lastAttemptAt.put(address, now)
        if (previous != null && now - previous < 120_000L) return
        if (!activeAddresses.add(address)) return
        var gatt: BluetoothGatt? = null
        var timeout: Runnable? = null
        fun close(connection: BluetoothGatt?) {
            timeout?.let(handler::removeCallbacks)
            runCatching { connection?.disconnect() }
            runCatching { connection?.close() }
            activeAddresses.remove(address)
        }
        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(connection: BluetoothGatt, status: Int, newState: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_CONNECTED) {
                    try { connection.discoverServices() } catch (_: SecurityException) {
                        close(connection)
                        BluetoothWidgetSync.refresh(app)
                    } catch (_: Exception) { close(connection) }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED || status != BluetoothGatt.GATT_SUCCESS) {
                    close(connection)
                }
            }

            override fun onServicesDiscovered(connection: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    close(connection)
                    return
                }
                val characteristic = try {
                    connection.getService(serviceUuid)?.getCharacteristic(levelUuid)
                } catch (_: SecurityException) {
                    close(connection)
                    BluetoothWidgetSync.refresh(app)
                    return
                }
                val readStarted = try { characteristic != null && connection.readCharacteristic(characteristic) }
                    catch (_: SecurityException) { BluetoothWidgetSync.refresh(app); false }
                    catch (_: Exception) { false }
                if (!readStarted) close(connection)
            }

            override fun onCharacteristicRead(
                connection: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int
            ) {
                if (characteristic.uuid == levelUuid && status == BluetoothGatt.GATT_SUCCESS) {
                    characteristic.value?.firstOrNull()?.toInt()?.and(0xFF)?.takeIf { it in 0..100 }?.let { level ->
                        BluetoothBatteryLevelCache.write(app, address, level)
                        BluetoothWidgetSync.refresh(app)
                    }
                }
                close(connection)
            }

            override fun onCharacteristicRead(
                connection: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray,
                status: Int
            ) {
                if (characteristic.uuid == levelUuid && status == BluetoothGatt.GATT_SUCCESS) {
                    value.firstOrNull()?.toInt()?.and(0xFF)?.takeIf { it in 0..100 }?.let { level ->
                        BluetoothBatteryLevelCache.write(app, address, level)
                        BluetoothWidgetSync.refresh(app)
                    }
                }
                close(connection)
            }
        }
        val timeoutTask = Runnable { close(gatt) }
        timeout = timeoutTask
        gatt = try { bluetoothApiCall { device.connectGatt(app, false, callback, BluetoothDevice.TRANSPORT_LE) } }
            catch (_: SecurityException) { BluetoothWidgetSync.refresh(app); null }
        if (gatt == null) {
            activeAddresses.remove(address)
            return
        }
        handler.postDelayed(timeoutTask, 8_000L)
    }
}

internal object BluetoothWidgetSync {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshMutex = Mutex()
    private val burstHandler = Handler(Looper.getMainLooper())

    fun refreshBurst(context: Context, onComplete: (() -> Unit)? = null) {
        refresh(context, onComplete)
        listOf(800L, 2_500L).forEach { delayMs -> burstHandler.postDelayed({ refresh(context) }, delayMs) }
    }

    fun refresh(context: Context, onComplete: (() -> Unit)? = null) {
        val app = context.applicationContext
        scope.launch {
            try {
                refreshMutex.withLock {
                val sticky = app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                if (sticky != null) {
                    val rawLevel = sticky.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = sticky.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                    val level = if (rawLevel >= 0 && scale > 0) (rawLevel * 100) / scale else null
                    val rawStatus = sticky.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
                    val status = when (rawStatus) {
                        BatteryManager.BATTERY_STATUS_CHARGING -> BatteryChargeStatus.CHARGING
                        BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryChargeStatus.DISCHARGING
                        BatteryManager.BATTERY_STATUS_FULL -> BatteryChargeStatus.FULL
                        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryChargeStatus.NOT_CHARGING
                        else -> BatteryChargeStatus.UNKNOWN
                    }
                    WidgetSnapshotStore(app).updateBatteryStatus(
                        level,
                        status,
                        rawStatus in BatteryManager.BATTERY_STATUS_CHARGING..BatteryManager.BATTERY_STATUS_FULL
                    )
                }
                val reader = BluetoothAccessoryReader(app)
                BluetoothAccessorySnapshotStore(app).write(reader.readConnectedDevices())
                WidgetRefreshDispatcher.refreshAll(app)
                reader.requestProfileProxySnapshot { profileSnapshot ->
                    BluetoothAccessorySnapshotStore(app).write(profileSnapshot)
                    WidgetRefreshDispatcher.refreshAll(app)
                }
                }
            } finally {
                if (onComplete != null) withContext(Dispatchers.Main) { onComplete() }
            }
        }
    }
}


internal fun shouldAttemptGattBatteryRead(profile: Int): Boolean =
    profile == BluetoothProfile.GATT ||
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && profile == BluetoothProfile.LE_AUDIO)

internal fun supportsGattBatteryService(deviceType: Int): Boolean =
    deviceType == BluetoothDevice.DEVICE_TYPE_LE || deviceType == BluetoothDevice.DEVICE_TYPE_DUAL

internal fun normalizeBluetoothBatteryLevel(level: Int?): Int? = level?.takeIf { it in 0..100 }

internal fun bluetoothPermissionDeniedSnapshot(nowMillis: Long = System.currentTimeMillis()) =
    BluetoothAccessorySnapshot(updatedAtMillis = nowMillis, permissionGranted = false, adapterEnabled = null)

/** Rethrows permission revocation so the reader can render the explicit Atur Izin state. */
internal inline fun <T> bluetoothApiCall(block: () -> T): T? = try {
    block()
} catch (error: SecurityException) {
    widgetDiagnosticWarn(
        WIDGET_DIAGNOSTICS_TAG,
        "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_api_call_failed exceptionType=${widgetDiagnosticExceptionType(error)}"
    )
    throw error
} catch (error: java.lang.reflect.InvocationTargetException) {
    if (error.targetException is SecurityException) {
        widgetDiagnosticWarn(
            WIDGET_DIAGNOSTICS_TAG,
            "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_api_call_failed exceptionType=${widgetDiagnosticExceptionType(error.targetException)}"
        )
        throw error.targetException as SecurityException
    }
    widgetDiagnosticWarn(
        WIDGET_DIAGNOSTICS_TAG,
        "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_api_call_failed exceptionType=${widgetDiagnosticExceptionType(error.targetException ?: error)}"
    )
    null
} catch (error: Exception) {
    widgetDiagnosticWarn(
        WIDGET_DIAGNOSTICS_TAG,
        "elapsedRealtime=${SystemClock.elapsedRealtime()} event=bluetooth_api_call_failed exceptionType=${widgetDiagnosticExceptionType(error)}"
    )
    null
}

internal fun normalizeBluetoothAccessoryName(name: String): String =
    name.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

/** Merge duplicate profile records for one physical accessory; retain the best valid battery value. */
internal fun deduplicateBluetoothAccessories(items: List<BluetoothAccessory>): List<BluetoothAccessory> {
    val result = mutableListOf<BluetoothAccessory>()
    items.forEach { raw ->
        val item = raw.copy(batteryPercent = normalizeBluetoothBatteryLevel(raw.batteryPercent))
        val nameKey = normalizeBluetoothAccessoryName(item.name)
        val index = result.indexOfFirst { existing ->
            val sameAddress = existing.address != null && item.address != null && existing.address.equals(item.address, true)
            val sameFallbackName = (existing.address == null || item.address == null) &&
                normalizeBluetoothAccessoryName(existing.name) == nameKey
            sameAddress || sameFallbackName
        }
        if (index < 0) result += item else {
            val previous = result[index]
            result[index] = previous.copy(
                name = previous.name.takeIf { it.isNotBlank() && it != "Bluetooth device" } ?: item.name,
                batteryPercent = previous.batteryPercent ?: item.batteryPercent,
                iconKey = if (previous.iconKey == "GENERIC") item.iconKey else previous.iconKey,
                address = previous.address ?: item.address
            )
        }
    }
    return result
}

/** Known percentages ascend first; unexposed/invalid values are placed after all known values. */
internal fun sortBluetoothAccessories(items: List<BluetoothAccessory>): List<BluetoothAccessory> =
    deduplicateBluetoothAccessories(items).sortedWith(
        compareBy<BluetoothAccessory> { it.batteryPercent == null }
            .thenBy { it.batteryPercent ?: Int.MAX_VALUE }
            .thenBy { normalizeBluetoothAccessoryName(it.name) }
    )

internal fun classifyBluetoothAccessory(name: String, deviceClass: Int): String {
    val normalized = name.lowercase()
    if (listOf("watch", "band", "wearable", "smartwatch", "mi band", "fitbit").any(normalized::contains)) return "WATCH"
    if (listOf("speaker", "soundbar", "boombox", "jbl", "soundcore").any(normalized::contains)) return "SPEAKER"
    if (listOf("earbud", "earbuds", "tws", "airpod", "buds", "headset", "headphone").any(normalized::contains)) return "HEADSET"
    val majorClass = deviceClass and 0x1F00
    return when {
        deviceClass == 0x0414 -> "SPEAKER"
        majorClass == 0x0700 -> "WATCH"
        majorClass == 0x0400 -> "HEADSET"
        else -> "GENERIC"
    }
}
