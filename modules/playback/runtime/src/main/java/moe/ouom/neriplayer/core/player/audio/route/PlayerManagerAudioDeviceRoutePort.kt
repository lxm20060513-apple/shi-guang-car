package moe.ouom.neriplayer.core.player.audio.route


import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import moe.ouom.neriplayer.common.R as CoreCommonR
import moe.ouom.neriplayer.common.logging.NPLogger
import moe.ouom.neriplayer.core.player.PlayerManager
import moe.ouom.neriplayer.core.player.audio.isBluetoothOutputType
import moe.ouom.neriplayer.core.player.audio.isUsbOutputType
import moe.ouom.neriplayer.data.model.playback.AudioDevice
import moe.ouom.neriplayer.core.player.playback.pauseForAudioRouteLoss
import moe.ouom.neriplayer.core.player.playback.restorePlaybackAfterTransientAudioRouteLoss
import moe.ouom.neriplayer.core.player.playback.suppressPlaybackForAudioRouteLoss

internal object PlayerManagerAudioDeviceRoutePort : AudioDeviceRoutePort {
    private fun audioManager(): AudioManager =
        PlayerManager.application.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    override fun snapshot(): AudioDeviceRouteSnapshot = AudioDeviceRouteSnapshot(
        initialized = PlayerManager.initialized,
        isPlaying = PlayerManager._isPlayingFlow.value,
        playWhenReady = PlayerManager._playWhenReadyFlow.value,
        resumeRequested = PlayerManager.resumePlaybackRequested,
        stopOnBluetoothDisconnect = PlayerManager.stopOnBluetoothDisconnectEnabled
    )

    override fun ensureInitialized() {
        PlayerManager.ensureInitialized()
    }

    override fun readCurrentDevice(): AudioDevice {
        val devices = audioManager().getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val selected = preferredOutputDevice(devices)
        if (selected != null) return toAudioDevice(selected)
        return AudioDevice(
            PlayerManager.getLocalizedString(CoreCommonR.string.device_speaker),
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        )
    }

    private fun toAudioDevice(device: AudioDeviceInfo): AudioDevice =
        if (isBluetoothOutputType(device.type)) toBluetoothDevice(device) else toWiredOrUsbDevice(device)

    private fun toWiredOrUsbDevice(device: AudioDeviceInfo): AudioDevice =
        if (isUsbOutputType(device.type)) toUsbDevice(device) else AudioDevice(
            PlayerManager.getLocalizedString(CoreCommonR.string.device_wired_headset), device.type
        )

    private fun toBluetoothDevice(device: AudioDeviceInfo): AudioDevice = try {
        AudioDevice(
            name = device.productName.toString()
                .ifBlank { PlayerManager.getLocalizedString(CoreCommonR.string.device_bluetooth_headset) },
            type = device.type
        )
    } catch (_: SecurityException) {
        AudioDevice(
            PlayerManager.getLocalizedString(CoreCommonR.string.device_bluetooth_headset),
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
        )
    }

    private fun toUsbDevice(device: AudioDeviceInfo): AudioDevice = AudioDevice(
        name = device.productName.toString()
            .ifBlank { PlayerManager.getLocalizedString(CoreCommonR.string.device_usb_audio) },
        type = device.type
    )

    override fun publishCurrentDevice(device: AudioDevice) {
        PlayerManager._currentAudioDevice.value = device
    }

    override fun registerCallback(callback: AudioDeviceCallback) {
        audioManager().registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
    }

    override fun unregisterCallback(callback: AudioDeviceCallback) {
        runCatching { audioManager().unregisterAudioDeviceCallback(callback) }
            .onFailure { NPLogger.w("NERI-PlayerManager", "release(): unregisterAudioDeviceCallback failed", it) }
    }

    override fun suppressPlayback(reason: String) {
        PlayerManager.suppressPlaybackForAudioRouteLoss(reason)
    }

    override fun pausePlayback(reason: String) {
        PlayerManager.pauseForAudioRouteLoss(reason)
    }

    override fun restorePlayback(reason: String) {
        PlayerManager.restorePlaybackAfterTransientAudioRouteLoss(reason)
    }
}
