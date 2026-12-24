package moe.ouom.neriplayer.core.player.audio.route

import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.ouom.neriplayer.common.logging.NPLogger
import moe.ouom.neriplayer.core.player.audio.isBluetoothOutputType
import moe.ouom.neriplayer.core.player.audio.requiresDisconnectConfirmation
import moe.ouom.neriplayer.data.model.playback.AudioDevice
import moe.ouom.neriplayer.core.player.policy.audio.bluetoothDisconnectSampleDelayMs
import moe.ouom.neriplayer.core.player.policy.audio.isBluetoothDisconnectTransient
import moe.ouom.neriplayer.core.player.policy.audio.shouldConfirmBluetoothDisconnect
import kotlin.time.Duration.Companion.milliseconds

internal data class AudioDeviceRouteSnapshot(
    val initialized: Boolean,
    val isPlaying: Boolean,
    val playWhenReady: Boolean,
    val resumeRequested: Boolean,
    val stopOnBluetoothDisconnect: Boolean
)

internal interface AudioDeviceRoutePort {
    fun snapshot(): AudioDeviceRouteSnapshot
    fun ensureInitialized()
    fun readCurrentDevice(): AudioDevice
    fun publishCurrentDevice(device: AudioDevice)
    fun registerCallback(callback: AudioDeviceCallback)
    fun unregisterCallback(callback: AudioDeviceCallback)
    fun suppressPlayback(reason: String)
    fun pausePlayback(reason: String)
    fun restorePlayback(reason: String)
}

internal class AudioDeviceRouteOwner(
    private val scope: CoroutineScope,
    private val port: AudioDeviceRoutePort
) {
    private var currentDevice: AudioDevice? = null
    private var callback: AudioDeviceCallback? = null
    private var bluetoothDisconnectPauseJob: Job? = null

    fun register() {
        val initial = port.readCurrentDevice()
        publish(initial)
        NPLogger.d("NERI-PlayerManager", "setupAudioDeviceCallback(): initialDevice=${initial.type}:${initial.name}")
        val registered = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                logCallbackDevices("audioDevicesAdded", addedDevices)
                onDeviceChange()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                logCallbackDevices("audioDevicesRemoved", removedDevices)
                onDeviceChange()
            }
        }
        callback = registered
        port.registerCallback(registered)
        NPLogger.d("NERI-PlayerManager", "setupAudioDeviceCallback(): callback registered")
    }

    private fun logCallbackDevices(reason: String, devices: Array<out AudioDeviceInfo>?) {
        val received = devices?.asList().orEmpty()
        val description = received.joinToString { "${it.type}:${it.productName}" }
        NPLogger.d("NERI-PlayerManager", "$reason(): count=${received.size}, devices=$description")
    }

    fun release() {
        callback?.let(port::unregisterCallback)
        callback = null
        cancelBluetoothDisconnectPause()
    }

    fun cancelBluetoothDisconnectPause() {
        bluetoothDisconnectPauseJob?.cancel()
        bluetoothDisconnectPauseJob = null
    }

    fun onAudioBecomingNoisy(): Boolean {
        port.ensureInitialized()
        val state = port.snapshot()
        if (!state.initialized) {
            NPLogger.d("NERI-PlayerManager", "handleAudioBecomingNoisy(): ignored because manager is not initialized")
            return false
        }
        val device = currentDevice
        return handleSystemNoisyRoute(state, device)
    }

    private fun handleSystemNoisyRoute(state: AudioDeviceRouteSnapshot, device: AudioDevice?): Boolean {
        if (!state.playbackActiveForNoisyRoute()) {
            NPLogger.d("NERI-PlayerManager", "handleAudioBecomingNoisy(): ignored because playback is already paused")
            return false
        }
        return handleActiveSystemNoisyRoute(state, device)
    }

    private fun handleActiveSystemNoisyRoute(state: AudioDeviceRouteSnapshot, device: AudioDevice?): Boolean {
        if (device != null && requiresDisconnectConfirmation(device.type)) return handleBluetoothNoisyRoute(state, device)
        port.suppressPlayback("becoming_noisy_immediate")
        port.pausePlayback("becoming_noisy_immediate")
        return true
    }

    private fun handleBluetoothNoisyRoute(state: AudioDeviceRouteSnapshot, device: AudioDevice): Boolean {
        if (!shouldPauseForBluetoothDisconnect(state, device, null)) return false
        schedulePauseForBluetoothDisconnect(device, "becoming_noisy")
        return true
    }

    fun onDeviceChange() {
        val previous = currentDevice
        val next = port.readCurrentDevice()
        publish(next)
        val routeChanged = routeChanged(previous, next)
        val state = port.snapshot()
        applyAndroidRoute(state, previous, next)
    }

    private fun routeChanged(previous: AudioDevice?, next: AudioDevice): Boolean =
        previous == null || previous.type != next.type || previous.name != next.name

    private fun applyAndroidRoute(
        state: AudioDeviceRouteSnapshot,
        previous: AudioDevice?,
        next: AudioDevice
    ) {
        NPLogger.d(
            "NERI-PlayerManager",
            "handleDeviceChange(): ${previous?.type}:${previous?.name} -> ${next.type}:${next.name}, isPlaying=${state.isPlaying}"
        )
        reconcilePlaybackAfterRouteChange(state, previous, next)
    }

    private fun reconcilePlaybackAfterRouteChange(
        state: AudioDeviceRouteSnapshot,
        previous: AudioDevice?,
        next: AudioDevice
    ) {
        if (shouldPauseForBluetoothDisconnect(state, previous, next)) {
            schedulePauseForBluetoothDisconnect(previous, "device_changed_to_${next.type}")
        } else if (shouldPauseForImmediateOutputDisconnect(state, previous, next)) {
            cancelBluetoothDisconnectPause()
            port.suppressPlayback("immediate_output_disconnect")
            port.pausePlayback("immediate_output_disconnect")
        } else if (next.type != AudioDeviceInfo.TYPE_BUILTIN_SPEAKER) {
            cancelBluetoothDisconnectPause()
            port.restorePlayback("device_changed_to_${next.type}")
        }
    }

    private fun publish(device: AudioDevice) {
        currentDevice = device
        port.publishCurrentDevice(device)
    }

    private fun shouldPauseForImmediateOutputDisconnect(
        state: AudioDeviceRouteSnapshot,
        previous: AudioDevice?,
        next: AudioDevice?
    ): Boolean = pausesForImmediateOutputDisconnect(state, previous?.type, next?.type)

    private fun shouldPauseForBluetoothDisconnect(
        state: AudioDeviceRouteSnapshot,
        previous: AudioDevice?,
        next: AudioDevice?
    ): Boolean = pausesForBluetoothDisconnect(state, previous?.type, next?.type)

    private fun schedulePauseForBluetoothDisconnect(previous: AudioDevice?, reason: String) {
        if (previous == null || !requiresDisconnectConfirmation(previous.type)) return
        cancelBluetoothDisconnectPause()
        port.suppressPlayback("bluetooth_disconnect_pending")
        bluetoothDisconnectPauseJob = scope.launch {
            val restoreReason = sampleBluetoothDisconnect(previous, reason)
            bluetoothDisconnectPauseJob = null
            if (restoreReason != null) {
                port.restorePlayback(restoreReason)
                return@launch
            }
            port.suppressPlayback("bluetooth_disconnect_confirmed:$reason")
            port.pausePlayback("bluetooth_disconnect_confirmed:$reason")
        }
    }

    /** 返回恢复输出的原因；确认断开时返回 null */
    private suspend fun sampleBluetoothDisconnect(previous: AudioDevice, reason: String): String? {
        val sampledRoutesAreBluetooth = mutableListOf<Boolean>()
        while (!isBluetoothDisconnectTransient(sampledRoutesAreBluetooth)) {
            delay(bluetoothDisconnectSampleDelayMs(sampledRoutesAreBluetooth.size).milliseconds)
            val state = port.snapshot()
            if (!state.stopOnBluetoothDisconnect || !state.playbackActiveForNoisyRoute()) {
                return "bluetooth_disconnect_canceled:$reason"
            }
            val confirmed = port.readCurrentDevice()
            publish(confirmed)
            if (!isBluetoothOutputType(confirmed.type) && confirmed.type != AudioDeviceInfo.TYPE_BUILTIN_SPEAKER) {
                return "bluetooth_disconnect_rerouted:${confirmed.type}"
            }
            sampledRoutesAreBluetooth += isBluetoothOutputType(confirmed.type)
            if (shouldConfirmBluetoothDisconnect(
                    stopOnBluetoothDisconnectEnabled = state.stopOnBluetoothDisconnect,
                    playbackActive = state.playbackActiveForNoisyRoute(),
                    previousRouteWasBluetooth = requiresDisconnectConfirmation(previous.type),
                    sampledRoutesAreBluetooth = sampledRoutesAreBluetooth
                )) {
                return null
            }
        }
        return "bluetooth_disconnect_transient:$reason"
    }

}
