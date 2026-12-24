package moe.ouom.neriplayer.core.player.audio.route

import android.media.AudioDeviceInfo
import moe.ouom.neriplayer.core.player.audio.isBluetoothOutputType
import moe.ouom.neriplayer.core.player.audio.isWiredOutputType
import moe.ouom.neriplayer.core.player.audio.requiresDisconnectConfirmation

internal fun pausesForImmediateOutputDisconnect(
    state: AudioDeviceRouteSnapshot,
    previousType: Int?,
    nextType: Int?
): Boolean {
    if (previousType == null || !isWiredOutputType(previousType)) return false
    if (!state.playbackActiveForNoisyRoute()) return false
    return nextType == null || nextType == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
}

internal fun preferredOutputDevice(devices: Array<AudioDeviceInfo>): AudioDeviceInfo? {
    return devices.firstOrNull { isBluetoothOutputType(it.type) }
        ?: devices.firstOrNull { isWiredOutputType(it.type) }
}

internal fun AudioDeviceRouteSnapshot.playbackActiveForNoisyRoute(): Boolean =
    isPlaying || playWhenReady || resumeRequested

internal fun pausesForBluetoothDisconnect(
    state: AudioDeviceRouteSnapshot,
    previousType: Int?,
    nextType: Int?
): Boolean {
    if (!state.stopOnBluetoothDisconnect || !state.playbackActiveForNoisyRoute()) return false
    if (previousType == null || !requiresDisconnectConfirmation(previousType)) return false
    return nextType == null || nextType == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
}
