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

enum class BluetoothPlayError {
    NO_STREAM,
    PRIVILEGED_CONNECT_REJECTED
}

data class BluetoothDeviceItem(
    val name: String,
    val address: String,
    val isPaired: Boolean,
    val isConnected: Boolean,
    val isPhoneOrAudio: Boolean = true
)

data class BluetoothMediaMetadata(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val isPlaying: Boolean = false
)

data class BluetoothStatus(
    val supportState: BluetoothSupportState = BluetoothSupportState.UNSUPPORTED,
    val receiverState: BluetoothReceiverState = BluetoothReceiverState.UNSUPPORTED,
    val connectedDeviceName: String? = null,
    val connectedDeviceNames: List<String> = emptyList(),
    val pairedDeviceNames: List<String> = emptyList(),
    val hostDeviceName: String = "",
    val isDiscoverable: Boolean = false,
    val isDiscovering: Boolean = false,
    val pairedDevices: List<BluetoothDeviceItem> = emptyList(),
    val availableDevices: List<BluetoothDeviceItem> = emptyList(),
    val a2dpSinkSupported: Boolean = false,
    val mediaControllerConnected: Boolean = false,
    val mediaMetadata: BluetoothMediaMetadata = BluetoothMediaMetadata(),
    val hasOemBluetoothApp: Boolean = false,
    val a2dpSinkConnectionState: Int? = null,
    val a2dpSinkStreaming: Boolean = false,
    val avrcpConnected: Boolean = false,
    val hfpClientConnected: Boolean = false,
    val lastCommandResult: String? = null,
    val errorHint: BluetoothPlayError? = null
)

