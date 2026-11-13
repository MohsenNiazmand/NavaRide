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
    connectedDeviceName: String?
): BluetoothStatus = when {
    !hasAdapter -> BluetoothStatus(BluetoothSupportState.UNSUPPORTED, BluetoothReceiverState.UNSUPPORTED)
    !hasPermission -> BluetoothStatus(BluetoothSupportState.PERMISSION_REQUIRED, BluetoothReceiverState.UNSUPPORTED)
    !enabled -> BluetoothStatus(BluetoothSupportState.DISABLED, BluetoothReceiverState.UNSUPPORTED)
    connectedDeviceName != null -> BluetoothStatus(
        BluetoothSupportState.READY, BluetoothReceiverState.CONNECTED, connectedDeviceName
    )
    else -> BluetoothStatus(BluetoothSupportState.READY, BluetoothReceiverState.DISCONNECTED)
}

class SystemBluetoothAudioAdapter(
    private val context: Context
) : BluetoothAudioSourceAdapter {

    private val _status = MutableStateFlow(BluetoothStatus())
    override val status: Flow<BluetoothStatus> = _status.asStateFlow()

    private val bluetoothAdapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = refreshState()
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

    override fun refreshState() {
        val adapter = bluetoothAdapter
        val permitted = hasPermission()
        val enabled = try { adapter?.isEnabled == true } catch (_: SecurityException) { false }
        _status.value = computeBluetoothStatus(adapter != null, permitted, enabled, null)
        if (adapter != null && permitted && enabled) queryConnectedDevice(adapter)
    }

    /**
     * Reports a connected Bluetooth audio device from the public A2DP profile.
     * Whether this head unit can act as an audio receiver (A2DP Sink) is up to its firmware,
     * so only the connection itself is reported here.
     */
    private fun queryConnectedDevice(adapter: BluetoothAdapter) {
        try {
            adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    val name = try {
                        proxy.connectedDevices.firstOrNull()?.name
                    } catch (_: SecurityException) {
                        null
                    }
                    _status.value = computeBluetoothStatus(true, hasPermission(), adapter.isEnabled, name)
                    adapter.closeProfileProxy(profile, proxy)
                }

                override fun onServiceDisconnected(profile: Int) = Unit
            }, BluetoothProfile.A2DP)
        } catch (_: SecurityException) {
            _status.value = computeBluetoothStatus(true, false, true, null)
        }
    }
}
