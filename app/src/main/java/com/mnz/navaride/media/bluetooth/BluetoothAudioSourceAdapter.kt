package com.mnz.navaride.media.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.mnz.navaride.core.log.BtLog
import com.mnz.navaride.domain.playback.BluetoothRemoteGate
import com.mnz.navaride.domain.playback.PlaybackSourceCoordinator
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

interface BluetoothAudioSourceAdapter : BluetoothRemoteGate {
    val status: Flow<BluetoothStatus>
    fun bindSourceCoordinator(coordinator: PlaybackSourceCoordinator) {}
    fun refreshState()
    fun hasPermission(): Boolean
    fun hasScanPermission(): Boolean
    fun isSupported(): Boolean
    fun startScan()
    fun stopScan()
    fun connectOrPairDevice(address: String)
    fun disconnectDevice(address: String)
    fun activateBluetoothAudio()
    fun playPauseRemote()
    override fun skipNextRemote()
    override fun skipPreviousRemote()
    fun openOemBluetoothApp(): Boolean
    fun dumpDiagnostics(): String = ""

    override val isRemotePlaying: Boolean
        get() = false

    override fun pauseRemote() {}
    override fun playRemote(): Boolean = false
}

/** Pure status computation, kept separate so it can be unit tested. */
fun computeBluetoothStatus(
    hasAdapter: Boolean,
    hasPermission: Boolean,
    enabled: Boolean,
    connectedDeviceName: String?,
    connectedNames: List<String> = listOfNotNull(connectedDeviceName),
    pairedNames: List<String> = emptyList(),
    hostDeviceName: String = "",
    isDiscoverable: Boolean = false,
    isDiscovering: Boolean = false,
    pairedDevices: List<BluetoothDeviceItem> = emptyList(),
    availableDevices: List<BluetoothDeviceItem> = emptyList(),
    a2dpSinkSupported: Boolean = false,
    mediaControllerConnected: Boolean = false,
    mediaMetadata: BluetoothMediaMetadata = BluetoothMediaMetadata(),
    hasOemBluetoothApp: Boolean = false,
    a2dpSinkConnectionState: Int? = null,
    a2dpSinkStreaming: Boolean = false,
    avrcpConnected: Boolean = false,
    hfpClientConnected: Boolean = false,
    lastCommandResult: String? = null,
    errorHint: BluetoothPlayError? = null
): BluetoothStatus {
    val effectiveConnectedNames = if (connectedNames.isNotEmpty()) {
        connectedNames
    } else {
        pairedDevices.filter { it.isConnected }.map { it.name }.ifEmpty { listOfNotNull(connectedDeviceName) }
    }
    val first = connectedDeviceName ?: effectiveConnectedNames.firstOrNull()
    val effectivePairedNames = if (pairedNames.isNotEmpty()) {
        pairedNames
    } else {
        pairedDevices.map { it.name }
    }

    return when {
        !hasAdapter -> BluetoothStatus(
            supportState = BluetoothSupportState.UNSUPPORTED,
            receiverState = BluetoothReceiverState.UNSUPPORTED
        )
        !hasPermission -> BluetoothStatus(
            supportState = BluetoothSupportState.PERMISSION_REQUIRED,
            receiverState = BluetoothReceiverState.UNSUPPORTED,
            hasOemBluetoothApp = hasOemBluetoothApp
        )
        !enabled -> BluetoothStatus(
            supportState = BluetoothSupportState.DISABLED,
            receiverState = BluetoothReceiverState.UNSUPPORTED,
            hasOemBluetoothApp = hasOemBluetoothApp
        )
        first != null -> BluetoothStatus(
            supportState = BluetoothSupportState.READY,
            receiverState = BluetoothReceiverState.CONNECTED,
            connectedDeviceName = first,
            connectedDeviceNames = effectiveConnectedNames,
            pairedDeviceNames = effectivePairedNames,
            hostDeviceName = hostDeviceName,
            isDiscoverable = isDiscoverable,
            isDiscovering = isDiscovering,
            pairedDevices = pairedDevices,
            availableDevices = availableDevices,
            a2dpSinkSupported = a2dpSinkSupported,
            mediaControllerConnected = mediaControllerConnected,
            mediaMetadata = mediaMetadata,
            hasOemBluetoothApp = hasOemBluetoothApp,
            a2dpSinkConnectionState = a2dpSinkConnectionState,
            a2dpSinkStreaming = a2dpSinkStreaming,
            avrcpConnected = avrcpConnected,
            hfpClientConnected = hfpClientConnected,
            lastCommandResult = lastCommandResult,
            errorHint = errorHint
        )
        else -> BluetoothStatus(
            supportState = BluetoothSupportState.READY,
            receiverState = BluetoothReceiverState.DISCONNECTED,
            pairedDeviceNames = effectivePairedNames,
            hostDeviceName = hostDeviceName,
            isDiscoverable = isDiscoverable,
            isDiscovering = isDiscovering,
            pairedDevices = pairedDevices,
            availableDevices = availableDevices,
            a2dpSinkSupported = a2dpSinkSupported,
            mediaControllerConnected = mediaControllerConnected,
            mediaMetadata = mediaMetadata,
            hasOemBluetoothApp = hasOemBluetoothApp,
            a2dpSinkConnectionState = a2dpSinkConnectionState,
            a2dpSinkStreaming = a2dpSinkStreaming,
            avrcpConnected = avrcpConnected,
            hfpClientConnected = hfpClientConnected,
            lastCommandResult = lastCommandResult,
            errorHint = errorHint
        )
    }
}

class SystemBluetoothAudioAdapter(
    private val context: Context,
    private val oemSwitcher: OemAudioSourceSwitcher = IntentBasedOemSwitcher(context)
) : BluetoothAudioSourceAdapter {

    companion object {
        /** Android hidden profile IDs for car head unit / audio receiver roles. */
        const val PROFILE_A2DP_SINK = 11
        const val PROFILE_AVRCP_CONTROLLER = 12
        const val PROFILE_HEADSET_CLIENT = 16

        private const val ACTION_A2DP_SINK_CONNECTION_STATE_CHANGED =
            "android.bluetooth.a2dp-sink.profile.action.CONNECTION_STATE_CHANGED"
        private const val ACTION_A2DP_SINK_PLAYING_STATE_CHANGED =
            "android.bluetooth.a2dp-sink.profile.action.PLAYING_STATE_CHANGED"
        private const val ACTION_AVRCP_CONNECTION_STATE_CHANGED =
            "android.bluetooth.avrcp-controller.profile.action.CONNECTION_STATE_CHANGED"
        private const val ACTION_HEADSET_CLIENT_CONNECTION_STATE_CHANGED =
            "android.bluetooth.headsetclient.profile.action.CONNECTION_STATE_CHANGED"
        private const val ACTION_MUSIC_METACHANGED = "com.android.music.metachanged"
        private const val ACTION_MUSIC_PLAYSTATECHANGED = "com.android.music.playstatechanged"

        private val OEM_BT_PACKAGES = listOf(
            "com.syu.bt",
            "com.ts.bt",
            "com.tw.bt",
            "com.autochips.bluetooth",
            "com.car.bt",
            "com.goodocom.gocsdk",
            "com.hzbhd.bt",
            "com.my.bt",
            "com.xyauto.bt",
            "com.roadrover.bt"
        )
    }

    private val _status = MutableStateFlow(BluetoothStatus())
    override val status: Flow<BluetoothStatus> = _status.asStateFlow()

    private val bluetoothAdapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private val mainHandler = Handler(Looper.getMainLooper())
    private val adapterScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** Devices currently reported connected by system broadcasts or profile proxies, keyed by MAC address. */
    private val connectedByAddress = ConcurrentHashMap<String, String>()

    /** Nearby devices found during discovery scan, keyed by MAC address. */
    private val discoveredByAddress = ConcurrentHashMap<String, BluetoothDevice>()

    /** Active BluetoothProfile proxies keyed by profile ID (11=A2DP_SINK, 12=AVRCP_CONTROLLER, 16=HFP_CLIENT, 2=A2DP, 1=HEADSET). */
    private val profileProxies = ConcurrentHashMap<Int, BluetoothProfile>()
    private val bindingProfiles = java.util.Collections.newSetFromMap(ConcurrentHashMap<Int, Boolean>())

    /** Metadata received from either BluetoothMediaBrowserService or AVRCP broadcasts. */
    @Volatile
    private var currentMetadata = BluetoothMediaMetadata()

    @Volatile
    private var a2dpSinkStreaming = false

    @Volatile
    private var lastCommandResult: String? = null

    @Volatile
    private var currentErrorHint: BluetoothPlayError? = null

    @Volatile
    private var sourceCoordinator: PlaybackSourceCoordinator? = null

    override fun bindSourceCoordinator(coordinator: PlaybackSourceCoordinator) {
        this.sourceCoordinator = coordinator
    }

    override val isRemotePlaying: Boolean
        get() = a2dpSinkStreaming || currentMetadata.isPlaying || (btMediaController?.isPlaying == true)

    private var btControllerFuture: ListenableFuture<MediaController>? = null
    private var btMediaController: MediaController? = null
    private var isConnectingMediaBrowser = false

    private val playVerifier = BluetoothPlayVerifier(
        scope = adapterScope,
        verifyDelayMs = 3_000L,
        isPlayingProvider = { isRemotePlaying },
        onRetrySendPlay = { sendPlayCommandOnce(isRetry = true) },
        onVerifyResult = { err ->
            if (currentErrorHint != err) {
                currentErrorHint = err
                refreshState()
            }
        }
    )

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val device = IntentCompat.getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)

            when (action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val devName = device?.let { nameOf(it) } ?: "unknown"
                    BtLog.i("ACL_CONNECTED: device=$devName (${device?.address})")
                    device?.let { connectedByAddress[it.address] = devName }
                    currentErrorHint = null
                    logSinkRoutingStatus()
                    scheduleMediaControllerConnectWithRetry(3)
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val devName = device?.let { nameOf(it) } ?: "unknown"
                    BtLog.i("ACL_DISCONNECTED: device=$devName (${device?.address})")
                    device?.let { connectedByAddress.remove(it.address) }
                    if (connectedByAddress.isEmpty()) {
                        currentMetadata = BluetoothMediaMetadata()
                        a2dpSinkStreaming = false
                        currentErrorHint = null
                        playVerifier.cancel()
                        sourceCoordinator?.onBluetoothDisconnected()
                    }
                }
                BluetoothDevice.ACTION_FOUND -> {
                    device?.let {
                        if (!it.address.isNullOrBlank()) {
                            discoveredByAddress[it.address] = it
                        }
                    }
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val bondState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                    BtLog.i("BOND_STATE_CHANGED: device=${device?.address} bondState=$bondState")
                    if (bondState == BluetoothDevice.BOND_BONDED && device != null) {
                        discoveredByAddress.remove(device.address)
                        // Wait briefly so we don't collide with the guest phone's own incoming
                        // A2DP/HFP connection attempt immediately after pairing completes.
                        mainHandler.postDelayed({
                            if (!isDeviceConnectedReflective(device)) {
                                connectBondedDeviceProfiles(device)
                            } else {
                                refreshState()
                            }
                        }, 1500L)
                    }
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    BtLog.i("ADAPTER_STATE_CHANGED: state=$state")
                    if (state == BluetoothAdapter.STATE_OFF || state == BluetoothAdapter.STATE_TURNING_OFF) {
                        connectedByAddress.clear()
                        discoveredByAddress.clear()
                        currentMetadata = BluetoothMediaMetadata()
                        a2dpSinkStreaming = false
                        currentErrorHint = null
                        playVerifier.cancel()
                        sourceCoordinator?.onBluetoothDisconnected()
                    } else if (state == BluetoothAdapter.STATE_ON) {
                        bindAllProfiles()
                        ensureBluetoothMediaControllerConnected()
                    }
                }
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED,
                ACTION_A2DP_SINK_CONNECTION_STATE_CHANGED,
                ACTION_AVRCP_CONNECTION_STATE_CHANGED,
                ACTION_HEADSET_CLIENT_CONNECTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
                    BtLog.i("PROFILE_STATE_CHANGED: action=${action.substringAfterLast('.')} device=${device?.address} state=$state")
                    device?.let {
                        if (state == BluetoothProfile.STATE_CONNECTED) {
                            connectedByAddress[it.address] = nameOf(it)
                            currentErrorHint = null
                            logSinkRoutingStatus()
                            scheduleMediaControllerConnectWithRetry(3)
                        } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                            if (action == ACTION_A2DP_SINK_CONNECTION_STATE_CHANGED) {
                                a2dpSinkStreaming = false
                            }
                            // Remove only if the device is no longer ACL-connected
                            if (!isDeviceConnectedReflective(it)) {
                                connectedByAddress.remove(it.address)
                                if (connectedByAddress.isEmpty()) {
                                    sourceCoordinator?.onBluetoothDisconnected()
                                }
                            }
                        }
                    }
                }
                ACTION_A2DP_SINK_PLAYING_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
                    val playing = state == BluetoothA2dp.STATE_PLAYING || state == 10
                    BtLog.i("A2DP_SINK_PLAYING_STATE_CHANGED: state=$state playing=$playing device=${device?.address}")
                    a2dpSinkStreaming = playing
                    currentMetadata = currentMetadata.copy(isPlaying = playing)
                    if (playing) {
                        playVerifier.onStreamConfirmed()
                    }
                    sourceCoordinator?.onBluetoothPlayingChanged(playing)
                    if (playing) {
                        logSinkRoutingStatus()
                        ensureBluetoothMediaControllerConnected()
                        // On AOSP Android 8.1 A2dpMediaBrowserService, sending play() triggers
                        // AUDIOFOCUS_GAIN on the A2DP Sink audio track so speakers unmute.
                        btMediaController?.let { ctrl ->
                            if (!ctrl.isPlaying) {
                                BtLog.i("A2DP_SINK playing=true -> invoking btMediaController.play() to activate A2DP Sink audio focus")
                                ctrl.play()
                            }
                        }
                    }
                }
                ACTION_MUSIC_METACHANGED,
                ACTION_MUSIC_PLAYSTATECHANGED -> {
                    val track = intent.getStringExtra("track") ?: intent.getStringExtra("title")
                    val artist = intent.getStringExtra("artist")
                    val album = intent.getStringExtra("album")
                    val hasPlayState = intent.hasExtra("playing")
                    val playing = if (hasPlayState) {
                        intent.getBooleanExtra("playing", currentMetadata.isPlaying)
                    } else currentMetadata.isPlaying
                    BtLog.i("LEGACY_META_BROADCAST: action=${action.substringAfterLast('.')} title=$track playing=$playing")
                    currentMetadata = currentMetadata.copy(
                        title = track ?: currentMetadata.title,
                        artist = artist ?: currentMetadata.artist,
                        album = album ?: currentMetadata.album,
                        isPlaying = playing
                    )
                    if (playing) {
                        playVerifier.onStreamConfirmed()
                    }
                    if (hasPlayState) {
                        sourceCoordinator?.onBluetoothPlayingChanged(playing)
                    }
                }
            }
            refreshState()
        }
    }

    init {
        BtLog.attachFile(File(context.filesDir, "navaride_logs.txt"))
        BtLog.i("SystemBluetoothAudioAdapter initialized (SDK=${Build.VERSION.SDK_INT}, model=${Build.MODEL})")
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_SCAN_MODE_CHANGED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_NAME_CHANGED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
            addAction(ACTION_A2DP_SINK_CONNECTION_STATE_CHANGED)
            addAction(ACTION_A2DP_SINK_PLAYING_STATE_CHANGED)
            addAction(ACTION_AVRCP_CONNECTION_STATE_CHANGED)
            addAction(ACTION_HEADSET_CLIENT_CONNECTION_STATE_CHANGED)
            addAction(ACTION_MUSIC_METACHANGED)
            addAction(ACTION_MUSIC_PLAYSTATECHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        bindAllProfiles()
        refreshState()
    }

    override fun isSupported(): Boolean = bluetoothAdapter != null

    override fun hasPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

    override fun hasScanPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }

    @SuppressLint("MissingPermission")
    private fun nameOf(device: BluetoothDevice): String =
        try {
            device.name?.takeIf { it.isNotBlank() } ?: device.address
        } catch (_: Throwable) {
            device.address
        }

    @SuppressLint("MissingPermission")
    private fun isPhoneOrAudioDevice(device: BluetoothDevice): Boolean =
        try {
            when (device.bluetoothClass?.majorDeviceClass) {
                BluetoothClass.Device.Major.PHONE,
                BluetoothClass.Device.Major.AUDIO_VIDEO,
                BluetoothClass.Device.Major.COMPUTER,
                BluetoothClass.Device.Major.UNCATEGORIZED,
                null -> true
                else -> false
            }
        } catch (_: Throwable) {
            true
        }

    /**
     * Checks `BluetoothDevice.isConnected()` via reflection.
     * On Android (API 21+), this queries `IBluetooth.isConnected(device)` at the ACL layer,
     * which reliably detects a connected phone even when connected via A2DP_SINK (11),
     * AVRCP_CONTROLLER (12), or HFP_CLIENT (16).
     */
    private fun isDeviceConnectedReflective(device: BluetoothDevice): Boolean =
        try {
            val method = BluetoothDevice::class.java.getMethod("isConnected")
            method.invoke(device) as? Boolean == true
        } catch (_: Throwable) {
            false
        }

    private fun bindAllProfiles() {
        val adapter = bluetoothAdapter ?: return
        if (!hasPermission()) return
        val enabled = try { adapter.isEnabled } catch (_: Throwable) { false }
        if (!enabled) return

        val profilesToQuery = listOf(
            PROFILE_A2DP_SINK,
            PROFILE_AVRCP_CONTROLLER,
            PROFILE_HEADSET_CLIENT,
            BluetoothProfile.A2DP,
            BluetoothProfile.HEADSET
        )
        for (profileId in profilesToQuery) {
            if (profileProxies.containsKey(profileId) || !bindingProfiles.add(profileId)) continue
            try {
                val ok = adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                        bindingProfiles.remove(profile)
                        profileProxies[profile] = proxy
                        BtLog.i("ProfileProxy connected: profileId=$profile (${proxy.javaClass.simpleName})")
                        syncConnectedFromProxies()
                        refreshState()
                    }

                    override fun onServiceDisconnected(profile: Int) {
                        bindingProfiles.remove(profile)
                        profileProxies.remove(profile)
                        BtLog.w("ProfileProxy disconnected: profileId=$profile")
                        refreshState()
                    }
                }, profileId)
                if (!ok) {
                    bindingProfiles.remove(profileId)
                }
            } catch (t: Throwable) {
                bindingProfiles.remove(profileId)
                BtLog.e("getProfileProxy failed for profileId=$profileId", t)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun syncConnectedFromProxies() {
        if (!hasPermission()) return
        for (proxy in profileProxies.values) {
            try {
                proxy.connectedDevices?.forEach { device ->
                    connectedByAddress[device.address] = nameOf(device)
                }
            } catch (_: Throwable) {
                // Ignore unsupported proxy query
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun getProfileConnectionState(profileId: Int, device: BluetoothDevice?): Int? {
        val proxy = profileProxies[profileId] ?: return null
        return try {
            if (device != null) {
                proxy.getConnectionState(device)
            } else {
                val devs = proxy.connectedDevices
                if (!devs.isNullOrEmpty()) BluetoothProfile.STATE_CONNECTED else BluetoothProfile.STATE_DISCONNECTED
            }
        } catch (_: Throwable) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    override fun refreshState() {
        val adapter = bluetoothAdapter
        val permitted = hasPermission()
        val enabled = try { adapter?.isEnabled == true } catch (_: Throwable) { false }
        val oemAvailable = oemSwitcher.isAvailable()

        if (adapter == null || !permitted || !enabled) {
            _status.value = computeBluetoothStatus(
                hasAdapter = adapter != null,
                hasPermission = permitted,
                enabled = enabled,
                connectedDeviceName = null,
                hasOemBluetoothApp = oemAvailable
            )
            return
        }

        bindAllProfiles()
        syncConnectedFromProxies()

        val bondedSet = try { adapter.bondedDevices ?: emptySet() } catch (_: Throwable) { emptySet() }
        val pairedList = mutableListOf<BluetoothDeviceItem>()
        var firstConnectedDevice: BluetoothDevice? = null

        for (device in bondedSet) {
            val connected = connectedByAddress.containsKey(device.address) || isDeviceConnectedReflective(device)
            val displayName = nameOf(device)
            if (connected) {
                connectedByAddress[device.address] = displayName
                if (firstConnectedDevice == null) firstConnectedDevice = device
            }
            pairedList.add(
                BluetoothDeviceItem(
                    name = displayName,
                    address = device.address,
                    isPaired = true,
                    isConnected = connected,
                    isPhoneOrAudio = isPhoneOrAudioDevice(device)
                )
            )
        }

        // Also include any ACL-connected device that was not in bondedSet
        val bondedAddresses = bondedSet.map { it.address }.toSet()
        for ((addr, name) in connectedByAddress) {
            if (addr !in bondedAddresses) {
                pairedList.add(
                    BluetoothDeviceItem(
                        name = name,
                        address = addr,
                        isPaired = false,
                        isConnected = true,
                        isPhoneOrAudio = true
                    )
                )
            }
        }

        val sortedPaired = pairedList.sortedWith(
            compareByDescending<BluetoothDeviceItem> { it.isConnected }
                .thenBy { it.name.lowercase() }
        )

        val availableList = discoveredByAddress.values
            .filter { it.address !in bondedAddresses && !connectedByAddress.containsKey(it.address) }
            .map { dev ->
                BluetoothDeviceItem(
                    name = nameOf(dev),
                    address = dev.address,
                    isPaired = false,
                    isConnected = false,
                    isPhoneOrAudio = isPhoneOrAudioDevice(dev)
                )
            }
            .sortedBy { it.name.lowercase() }

        val hostName = try { adapter.name ?: "" } catch (_: Throwable) { "" }
        val isDiscoverable = try {
            adapter.scanMode == BluetoothAdapter.SCAN_MODE_CONNECTABLE_DISCOVERABLE
        } catch (_: Throwable) {
            false
        }
        val isDiscovering = try { adapter.isDiscovering } catch (_: Throwable) { false }

        if (sortedPaired.any { it.isConnected }) {
            ensureBluetoothMediaControllerConnected()
        }

        val sinkState = getProfileConnectionState(PROFILE_A2DP_SINK, firstConnectedDevice)
        val avrcpState = getProfileConnectionState(PROFILE_AVRCP_CONTROLLER, firstConnectedDevice)
        val hfpState = getProfileConnectionState(PROFILE_HEADSET_CLIENT, firstConnectedDevice)

        val connectedNames = sortedPaired.filter { it.isConnected }.map { it.name }
        val pairedNames = sortedPaired.map { it.name }

        _status.value = computeBluetoothStatus(
            hasAdapter = true,
            hasPermission = true,
            enabled = true,
            connectedDeviceName = connectedNames.firstOrNull(),
            connectedNames = connectedNames,
            pairedNames = pairedNames,
            hostDeviceName = hostName,
            isDiscoverable = isDiscoverable,
            isDiscovering = isDiscovering,
            pairedDevices = sortedPaired,
            availableDevices = availableList,
            a2dpSinkSupported = profileProxies.containsKey(PROFILE_A2DP_SINK) ||
                profileProxies.containsKey(PROFILE_AVRCP_CONTROLLER),
            mediaControllerConnected = btMediaController != null,
            mediaMetadata = currentMetadata,
            hasOemBluetoothApp = oemAvailable,
            a2dpSinkConnectionState = sinkState,
            a2dpSinkStreaming = a2dpSinkStreaming || currentMetadata.isPlaying,
            avrcpConnected = avrcpState == BluetoothProfile.STATE_CONNECTED || btMediaController != null,
            hfpClientConnected = hfpState == BluetoothProfile.STATE_CONNECTED,
            lastCommandResult = lastCommandResult,
            errorHint = currentErrorHint
        )
    }

    @SuppressLint("MissingPermission")
    override fun startScan() {
        val adapter = bluetoothAdapter ?: return
        if (!hasPermission() || !hasScanPermission()) return
        try {
            discoveredByAddress.clear()
            if (adapter.isDiscovering) {
                adapter.cancelDiscovery()
            }
            val started = adapter.startDiscovery()
            BtLog.i("startScan: startDiscovery() returned $started")
            refreshState()
        } catch (t: Throwable) {
            BtLog.e("startScan failed", t)
            refreshState()
        }
    }

    @SuppressLint("MissingPermission")
    override fun stopScan() {
        val adapter = bluetoothAdapter ?: return
        if (!hasPermission()) return
        try {
            if (adapter.isDiscovering) {
                adapter.cancelDiscovery()
            }
        } catch (_: Throwable) {}
        refreshState()
    }

    @SuppressLint("MissingPermission")
    override fun connectOrPairDevice(address: String) {
        val adapter = bluetoothAdapter ?: return
        if (!hasPermission()) return
        try {
            if (adapter.isDiscovering) {
                adapter.cancelDiscovery()
            }
            val device = discoveredByAddress[address]
                ?: adapter.bondedDevices?.firstOrNull { it.address == address }
                ?: adapter.getRemoteDevice(address)

            BtLog.i("connectOrPairDevice: address=$address name=${nameOf(device)} bondState=${device.bondState}")
            if (device.bondState == BluetoothDevice.BOND_NONE) {
                val res = device.createBond()
                BtLog.i("createBond($address) -> $res")
            } else {
                connectBondedDeviceProfiles(device)
            }
            mainHandler.postDelayed({ refreshState() }, 800L)
        } catch (t: Throwable) {
            BtLog.e("connectOrPairDevice($address) failed", t)
            refreshState()
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectBondedDeviceProfiles(device: BluetoothDevice) {
        val sinkProfiles = listOf(
            PROFILE_A2DP_SINK,
            PROFILE_AVRCP_CONTROLLER,
            PROFILE_HEADSET_CLIENT
        )
        val hasSinkProxy = sinkProfiles.any { profileProxies.containsKey(it) }
        val isPhoneOrComputer = try {
            val major = device.bluetoothClass?.majorDeviceClass
            major == BluetoothClass.Device.Major.PHONE || major == BluetoothClass.Device.Major.COMPUTER
        } catch (_: Throwable) {
            false
        }

        // Never fire A2DP Source (2) and A2DP Sink (11) connection requests simultaneously against
        // a smartphone, as that causes an AVDTP signaling collision and drops the ACL link.
        val targetProfiles = if (hasSinkProxy || isPhoneOrComputer) {
            sinkProfiles
        } else {
            listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)
        }
        BtLog.i("connectBondedDeviceProfiles: device=${nameOf(device)} targetProfiles=$targetProfiles loadedProxies=${profileProxies.keys}")

        var privilegedRejected = false
        for (profileId in targetProfiles) {
            val proxy = profileProxies[profileId]
            if (proxy == null) {
                BtLog.w("connectBondedDeviceProfiles: profileId=$profileId has no bound proxy")
                continue
            }
            try {
                val alreadyConnected = try {
                    proxy.getConnectionState(device) == BluetoothProfile.STATE_CONNECTED
                } catch (t: Throwable) {
                    BtLog.w("getConnectionState(profile=$profileId) failed: ${t.javaClass.simpleName}: ${t.message}")
                    false
                }
                if (alreadyConnected) {
                    BtLog.i("connectBondedDeviceProfiles: profileId=$profileId already CONNECTED")
                    continue
                }

                try {
                    val policyMethod = proxy.javaClass.getMethod(
                        "setConnectionPolicy",
                        BluetoothDevice::class.java,
                        Int::class.javaPrimitiveType
                    )
                    val policyRes = policyMethod.invoke(proxy, device, 100)
                    BtLog.i("setConnectionPolicy(profile=$profileId, 100) -> $policyRes")
                } catch (t: Throwable) {
                    val cause = t.cause ?: t
                    BtLog.w("setConnectionPolicy(profile=$profileId) failed: ${cause.javaClass.simpleName}: ${cause.message}")
                }

                val connectMethod = proxy.javaClass.getMethod("connect", BluetoothDevice::class.java)
                val connectRes = connectMethod.invoke(proxy, device)
                BtLog.i("connect(profile=$profileId) -> $connectRes")
                lastCommandResult = "connect(p=$profileId)=$connectRes"
            } catch (t: Throwable) {
                val cause = t.cause ?: t
                if (cause is SecurityException) {
                    privilegedRejected = true
                    BtLog.w("connect(profile=$profileId) rejected by SecurityException (BLUETOOTH_PRIVILEGED required on this ROM); phone or OEM BT app must initiate audio profile connection")
                } else {
                    BtLog.e("connect(profile=$profileId) failed", cause)
                }
                lastCommandResult = "connect(p=$profileId) err=${cause.javaClass.simpleName}"
            }
        }
        if (privilegedRejected && !isDeviceConnectedReflective(device)) {
            currentErrorHint = BluetoothPlayError.PRIVILEGED_CONNECT_REJECTED
        }
        mainHandler.postDelayed({ refreshState() }, 1200L)
    }

    @SuppressLint("MissingPermission")
    override fun disconnectDevice(address: String) {
        val adapter = bluetoothAdapter ?: return
        if (!hasPermission()) return
        try {
            val device = adapter.bondedDevices?.firstOrNull { it.address == address }
                ?: adapter.getRemoteDevice(address)
            BtLog.i("disconnectDevice: address=$address")
            for ((profileId, proxy) in profileProxies) {
                try {
                    val disconnectMethod = proxy.javaClass.getMethod("disconnect", BluetoothDevice::class.java)
                    val res = disconnectMethod.invoke(proxy, device)
                    BtLog.i("disconnect(profile=$profileId) -> $res")
                } catch (t: Throwable) {
                    val cause = t.cause ?: t
                    BtLog.w("disconnect(profile=$profileId) failed: ${cause.javaClass.simpleName}")
                }
            }
            connectedByAddress.remove(address)
            if (connectedByAddress.isEmpty()) {
                currentMetadata = BluetoothMediaMetadata()
                a2dpSinkStreaming = false
                currentErrorHint = null
                playVerifier.cancel()
                sourceCoordinator?.onBluetoothDisconnected()
            }
            mainHandler.postDelayed({ refreshState() }, 800L)
        } catch (t: Throwable) {
            BtLog.e("disconnectDevice($address) failed", t)
            refreshState()
        }
    }

    private fun logSinkRoutingStatus() {
        val sinkProxy = profileProxies[PROFILE_A2DP_SINK]
        if (sinkProxy == null) {
            BtLog.w("SinkRoutingStatus: PROFILE_A2DP_SINK (11) proxy is not bound; audio routing depends on system/OEM Bluetooth service")
        } else {
            val connectedCount = try { sinkProxy.connectedDevices?.size ?: 0 } catch (_: Throwable) { -1 }
            BtLog.i("SinkRoutingStatus: PROFILE_A2DP_SINK (11) proxy bound (${sinkProxy.javaClass.simpleName}), connectedDevices=$connectedCount")
        }
    }

    override fun activateBluetoothAudio() {
        BtLog.i("activateBluetoothAudio invoked (btMediaController=${btMediaController != null})")
        playRemote()
    }

    private fun sendPlayCommandOnce(isRetry: Boolean) {
        val controller = btMediaController
        BtLog.i("sendPlayCommandOnce(isRetry=$isRetry): controller=${controller != null} isRemotePlaying=$isRemotePlaying")
        logSinkRoutingStatus()
        ensureBluetoothMediaControllerConnected()
        if (controller != null) {
            controller.prepare()
            controller.play()
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY)
        lastCommandResult = if (controller != null) {
            "playRemote(retry=$isRetry): controller.play() + KEYCODE_MEDIA_PLAY"
        } else {
            "playRemote(retry=$isRetry): KEYCODE_MEDIA_PLAY"
        }
        refreshState()
    }

    override fun playRemote(): Boolean {
        sendPlayCommandOnce(isRetry = false)
        playVerifier.onPlayRequested()
        return true
    }

    override fun pauseRemote() {
        playVerifier.cancel()
        val controller = btMediaController
        BtLog.i("pauseRemote invoked: controller=${controller != null} isRemotePlaying=$isRemotePlaying")
        if (controller != null) {
            controller.pause()
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE)
        a2dpSinkStreaming = false
        currentMetadata = currentMetadata.copy(isPlaying = false)
        lastCommandResult = if (controller != null) "pauseRemote: controller.pause() + KEYCODE_MEDIA_PAUSE" else "pauseRemote: KEYCODE_MEDIA_PAUSE"
        refreshState()
    }

    override fun playPauseRemote() {
        BtLog.i("playPauseRemote invoked: isRemotePlaying=$isRemotePlaying")
        if (isRemotePlaying) {
            pauseRemote()
        } else {
            playRemote()
        }
    }

    override fun skipNextRemote() {
        val controller = btMediaController
        BtLog.i("skipNextRemote invoked: controller=${controller != null}")
        if (controller != null) {
            controller.seekToNext()
            lastCommandResult = "controller.seekToNext()"
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            lastCommandResult = "KEYCODE_MEDIA_NEXT"
        }
        refreshState()
    }

    override fun skipPreviousRemote() {
        val controller = btMediaController
        BtLog.i("skipPreviousRemote invoked: controller=${controller != null}")
        if (controller != null) {
            controller.seekToPrevious()
            lastCommandResult = "controller.seekToPrevious()"
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            lastCommandResult = "KEYCODE_MEDIA_PREVIOUS"
        }
        refreshState()
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            BtLog.i("dispatchMediaKey: keyCode=$keyCode")
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        } catch (t: Throwable) {
            BtLog.e("dispatchMediaKey($keyCode) failed", t)
        }
    }

    private fun scheduleMediaControllerConnectWithRetry(remainingAttempts: Int) {
        ensureBluetoothMediaControllerConnected()
        if (remainingAttempts <= 1 || btMediaController != null) return
        mainHandler.postDelayed({
            if (btMediaController == null && connectedByAddress.isNotEmpty()) {
                BtLog.i("Retrying Bluetooth MediaBrowserService connection (remainingAttempts=${remainingAttempts - 1})")
                scheduleMediaControllerConnectWithRetry(remainingAttempts - 1)
            }
        }, 2000L)
    }

    /**
     * Discovers and binds to the system's Bluetooth AVRCP / A2DP Sink MediaBrowserService
     * when available on Android / Car Head Unit ROMs.
     */
    private fun ensureBluetoothMediaControllerConnected() {
        if (btMediaController != null || isConnectingMediaBrowser) return
        val candidates = findBluetoothMediaBrowserServices()
        BtLog.i("ensureBluetoothMediaControllerConnected: trying ${candidates.size} candidates: $candidates")
        if (candidates.isEmpty()) return
        isConnectingMediaBrowser = true
        tryConnectCandidate(candidates, 0)
    }

    private fun tryConnectCandidate(candidates: List<ComponentName>, index: Int) {
        if (index >= candidates.size) {
            isConnectingMediaBrowser = false
            BtLog.w("tryConnectCandidate: all ${candidates.size} Bluetooth MediaBrowserService candidates failed")
            return
        }
        val component = candidates[index]
        try {
            val token = SessionToken(context, component)
            val future = MediaController.Builder(context, token).buildAsync()
            btControllerFuture = future
            future.addListener({
                try {
                    val controller = future.get()
                    btMediaController = controller
                    isConnectingMediaBrowser = false
                    BtLog.i("Connected to Bluetooth MediaBrowserService: ${component.flattenToShortString()}")
                    controller.addListener(object : Player.Listener {
                        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                            BtLog.i("btController onMediaMetadataChanged: title=${mediaMetadata.title} artist=${mediaMetadata.artist}")
                            updateFromBtController(controller)
                        }

                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            BtLog.i("btController onIsPlayingChanged: isPlaying=$isPlaying playbackState=${controller.playbackState}")
                            updateFromBtController(controller)
                        }

                        override fun onEvents(player: Player, events: Player.Events) {
                            updateFromBtController(controller)
                        }
                    })
                    updateFromBtController(controller)
                } catch (t: Throwable) {
                    BtLog.w("Candidate ${component.flattenToShortString()} rejected connection: ${t.javaClass.simpleName}: ${t.message}")
                    tryConnectCandidate(candidates, index + 1)
                }
            }, MoreExecutors.directExecutor())
        } catch (t: Throwable) {
            BtLog.w("Candidate ${component.flattenToShortString()} buildAsync failed: ${t.javaClass.simpleName}")
            tryConnectCandidate(candidates, index + 1)
        }
    }

    private fun updateFromBtController(controller: MediaController) {
        val meta = controller.mediaMetadata
        val title = meta.title?.toString()?.takeIf { it.isNotBlank() } ?: currentMetadata.title
        val artist = meta.artist?.toString()?.takeIf { it.isNotBlank() } ?: currentMetadata.artist
        val album = meta.albumTitle?.toString()?.takeIf { it.isNotBlank() } ?: currentMetadata.album
        val wasPlaying = currentMetadata.isPlaying
        val nowPlaying = controller.isPlaying || a2dpSinkStreaming
        currentMetadata = BluetoothMediaMetadata(
            title = title,
            artist = artist,
            album = album,
            isPlaying = nowPlaying
        )
        if (nowPlaying) {
            playVerifier.onStreamConfirmed()
        }
        if (wasPlaying != nowPlaying) {
            sourceCoordinator?.onBluetoothPlayingChanged(nowPlaying)
        }
        refreshState()
    }

    private fun findBluetoothMediaBrowserServices(): List<ComponentName> {
        val results = LinkedHashSet<ComponentName>()
        try {
            val services = context.packageManager.queryIntentServices(
                Intent("android.media.browse.MediaBrowserService"),
                0
            )
            for (ri in services) {
                val pkg = ri.serviceInfo?.packageName ?: continue
                val cls = ri.serviceInfo?.name ?: continue
                if (pkg == context.packageName) continue
                val combined = "$pkg/$cls".lowercase()
                if (combined.contains("bluetooth") || combined.contains("a2dp") || combined.contains("avrcp")) {
                    results.add(ComponentName(pkg, cls))
                }
            }
        } catch (_: Throwable) {}

        results.add(ComponentName("com.android.bluetooth", "com.android.bluetooth.avrcpcontroller.BluetoothMediaBrowserService"))
        results.add(ComponentName("com.android.bluetooth", "com.android.bluetooth.a2dpsink.mbs.A2dpMediaBrowserService"))
        results.add(ComponentName("com.google.android.bluetooth", "com.android.bluetooth.avrcpcontroller.BluetoothMediaBrowserService"))
        return results.toList()
    }

    override fun openOemBluetoothApp(): Boolean {
        return oemSwitcher.switchToBluetoothSource()
    }

    @SuppressLint("MissingPermission")
    override fun dumpDiagnostics(): String {
        refreshState()
        val s = _status.value
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val installedOem = OEM_BT_PACKAGES.filter { pkg ->
            try {
                context.packageManager.getPackageInfo(pkg, 0) != null
            } catch (_: Throwable) {
                false
            }
        }
        val mbsCandidates = findBluetoothMediaBrowserServices().map { it.flattenToShortString() }
        val diag = buildString {
            appendLine("=== NavaRide Bluetooth & Audio Diagnostics ===")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT}, Fingerprint: ${Build.FINGERPRINT})")
            appendLine("SupportState: ${s.supportState}, ReceiverState: ${s.receiverState}")
            appendLine("Host Name: ${s.hostDeviceName}, Discoverable: ${s.isDiscoverable}")
            appendLine("Bound Profile Proxies: ${profileProxies.keys.sorted()}")
            appendLine("A2DP Sink (11) Supported: ${s.a2dpSinkSupported}, ConnState: ${s.a2dpSinkConnectionState}, Streaming: ${s.a2dpSinkStreaming}")
            appendLine("AVRCP (12) Connected: ${s.avrcpConnected}, HFP Client (16) Connected: ${s.hfpClientConnected}")
            appendLine("MediaController Connected: ${s.mediaControllerConnected}, LastCmd: ${s.lastCommandResult}")
            appendLine("Connected Devices: ${s.connectedDeviceNames}")
            appendLine("Remote Metadata: title='${s.mediaMetadata.title}', artist='${s.mediaMetadata.artist}', isPlaying=${s.mediaMetadata.isPlaying}")
            appendLine("AudioManager: mode=${am?.mode}, isMusicActive=${am?.isMusicActive}, btScoOn=${am?.isBluetoothScoOn}, a2dpOn=${am?.isBluetoothA2dpOn}")
            appendLine("MediaBrowser Candidates: $mbsCandidates")
            appendLine("Installed OEM BT Packages: $installedOem (hasLaunchableOem=${s.hasOemBluetoothApp})")
        }
        BtLog.i("Diagnostic snapshot captured:\n$diag")
        return diag
    }
}
