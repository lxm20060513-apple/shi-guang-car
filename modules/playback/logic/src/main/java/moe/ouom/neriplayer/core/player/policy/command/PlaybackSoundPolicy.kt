package moe.ouom.neriplayer.core.player.policy.command

import moe.ouom.neriplayer.data.model.playback.PlaybackSoundConfig
import moe.ouom.neriplayer.data.model.playback.normalizePlaybackPitch
import moe.ouom.neriplayer.data.model.playback.normalizePlaybackSpeed
import moe.ouom.neriplayer.data.model.playback.normalizePlaybackVolumeBalance

fun resolvePlaybackSoundConfigForEngine(
    baseConfig: PlaybackSoundConfig
): PlaybackSoundConfig {
    return baseConfig.copy(
        speed = normalizePlaybackSpeed(baseConfig.speed),
        pitch = normalizePlaybackPitch(baseConfig.pitch),
        volumeBalance = normalizePlaybackVolumeBalance(baseConfig.volumeBalance)
    )
}
