package com.mnz.navaride.media.bluetooth

import android.Manifest
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

interface BluetoothAudioSourceAdapter {
    val status: Flow<BluetoothStatus>
    fun refreshState()
    fun hasPermission(): Boolean
    fun isSupported(): Boolean
}

/** Pure status computation, kept separate so it can be unit tested. */
fun computeBluetoothStatus(
    hasAdapter: Boolean,
    hasPermission: Boolean,
    enabled: Boolean,
    connectedDeviceName: String?,
    connectedNames: List<String> = listOfNotNull(connectedDeviceName),
    pairedNames: List<String> = emptyList()
): BluetoothStatus {
    val first = connectedDeviceName ?: connectedNames.firstOrNull()
    return when {
        !hasAdapter -> BluetoothStatus(BluetoothSupportState.UNSUPPORTED, BluetoothReceiverState.UNSUPPORTED)
        !hasPermission -> BluetoothStatus(BluetoothSupportState.PERMISSION_REQUIRED, BluetoothReceiverState.UNSUPPORTED)
        !enabled -> BluetoothStatus(BluetoothSupportState.DISABLED, BluetoothReceiverState.UNSUPPORTED)
        first != null -> BluetoothStatus(
            BluetoothSupportState.READY, BluetoothReceiverState.CONNECTED, first,
            connectedDeviceNames = connectedNames.ifEmpty { listOf(first) },
            pairedDeviceNames = pairedNames
        )
        else -> BluetoothStatus(
            BluetoothSupportState.READY, BluetoothReceiverState.DISCONNECTED,
            pairedDeviceNames = pairedNames
        )
    }
}

class SystemBluetoothAudioAdapter(
    private val context: Context
) : BluetoothAudioSourceAdapter {

    private val _status = MutableStateFlow(BluetoothStatus())
    override val status: Flow<BluetoothStatus> = _status.asStateFlow()

    private val bluetoothAdapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    /** Devices currently connected, by address. Kept up to date from system connection events. */
    private val connected = LinkedHashMap<String, String>()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val device = intent?.let {
                IntentCompat.getParcelableExtra(it, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            }
            when (intent?.action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> device?.let { connected[it.address] = nameOf(it) }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> device?.let { connected.remove(it.address) }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (state == BluetoothAdapter.STATE_OFF || state == BluetoothAdapter.STATE_TURNING_OFF) {
                        connected.clear()
                    }
                }
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
                    device?.let {
                        if (state == BluetoothProfile.STATE_CONNECTED) connected[it.address] = nameOf(it)
                        else if (state == BluetoothProfile.STATE_DISCONNECTED) connected.remove(it.address)
                    }
                }
            }
            refreshState()
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        refreshState()
    }

    override fun isSupported(): Boolean = bluetoothAdapter != null

    override fun hasPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

    @android.annotation.SuppressLint("MissingPermission")
    private fun nameOf(device: BluetoothDevice): String =
        try { device.name ?: device.address } catch (_: SecurityException) { device.address }

    @android.annotation.SuppressLint("MissingPermission")
    private fun pairedNames(adapter: BluetoothAdapter): List<String> =
        try { adapter.bondedDevices.map { nameOf(it) }.sorted() } catch (_: SecurityException) { emptyList() }

    override fun refreshState() {
        val adapter = bluetoothAdapter
        val permitted = hasPermission()
        val enabled = try { adapter?.isEnabled == true } catch (_: SecurityException) { false }
        _status.value = computeBluetoothStatus(
            adapter != null, permitted, enabled, null,
            connectedNames = connected.values.toList(),
            pairedNames = if (adapter != null && permitted && enabled) pairedNames(adapter) else emptyList()
        )
        if (adapter != null && permitted && enabled) {
            // Connections made before the app started are not announced again, so ask the
            // public profiles (audio and hands-free) which devices are connected.
            queryProfile(adapter, BluetoothProfile.A2DP)
            queryProfile(adapter, BluetoothProfile.HEADSET)
        }
    }

    @android.annotation.SuppressLint("MissingPermission")
    private fun queryProfile(adapter: BluetoothAdapter, profileId: Int) {
        try {
            adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    try {
                        proxy.connectedDevices.forEach { connected[it.address] = nameOf(it) }
                    } catch (_: SecurityException) {
                        // Permission was revoked while the proxy was connecting.
                    }
                    _status.value = computeBluetoothStatus(
                        true, hasPermission(), adapter.isEnabled, null,
                        connectedNames = connected.values.toList(),
                        pairedNames = pairedNames(adapter)
                    )
                    adapter.closeProfileProxy(profile, proxy)
                }

                override fun onServiceDisconnected(profile: Int) = Unit
            }, profileId)
        } catch (_: SecurityException) {
            _status.value = computeBluetoothStatus(true, false, true, null)
        }
    }
}
