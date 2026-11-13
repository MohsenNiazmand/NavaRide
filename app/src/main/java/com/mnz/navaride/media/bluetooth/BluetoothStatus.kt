package com.mnz.navaride.media.bluetooth

enum class BluetoothSupportState {
    UNSUPPORTED,
    DISABLED,
    PERMISSION_REQUIRED,
    READY
}

enum class BluetoothReceiverState {
    UNSUPPORTED,
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

data class BluetoothStatus(
    val supportState: BluetoothSupportState = BluetoothSupportState.UNSUPPORTED,
    val receiverState: BluetoothReceiverState = BluetoothReceiverState.UNSUPPORTED,
    val connectedDeviceName: String? = null,
    val connectedDeviceNames: List<String> = emptyList(),
    val pairedDeviceNames: List<String> = emptyList()
)

