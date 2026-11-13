package com.mnz.navaride.media.bluetooth

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface BluetoothAudioSourceAdapter {
    val status: Flow<BluetoothStatus>
    fun refreshState()
}

class SystemBluetoothAudioAdapter(
    private val context: Context
) : BluetoothAudioSourceAdapter {

    private val _status = MutableStateFlow(BluetoothStatus())
    override val status: Flow<BluetoothStatus> = _status.asStateFlow()

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    init {
        refreshState()
    }

    override fun refreshState() {
        val adapter = bluetoothAdapter
        if (adapter == null) {
            _status.value = BluetoothStatus(
                supportState = BluetoothSupportState.UNSUPPORTED,
                receiverState = BluetoothReceiverState.UNSUPPORTED
            )
            return
        }

        val hasPermission = checkBluetoothPermissions()
        if (!hasPermission) {
            _status.value = BluetoothStatus(
                supportState = BluetoothSupportState.PERMISSION_REQUIRED,
                receiverState = BluetoothReceiverState.UNSUPPORTED
            )
            return
        }

        if (!adapter.isEnabled) {
            _status.value = BluetoothStatus(
                supportState = BluetoothSupportState.DISABLED,
                receiverState = BluetoothReceiverState.UNSUPPORTED
            )
            return
        }

        // Adapter is enabled and permissions granted.
        // On automotive head units, A2DP Sink profiles are handled at the system/HAL level.
        _status.value = BluetoothStatus(
            supportState = BluetoothSupportState.READY,
            receiverState = BluetoothReceiverState.DISCONNECTED
        )
    }

    private fun checkBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}

