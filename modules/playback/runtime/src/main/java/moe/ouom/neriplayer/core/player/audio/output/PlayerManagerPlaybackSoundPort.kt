package moe.ouom.neriplayer.core.player.audio.output

import moe.ouom.neriplayer.core.player.host.settingsRepo
import moe.ouom.neriplayer.core.player.PlayerManager
import moe.ouom.neriplayer.core.player.lifecycle.updateAudioOffloadPreferences
import moe.ouom.neriplayer.data.model.playback.PlaybackSoundConfig

internal object PlayerManagerPlaybackSoundPort : PlaybackSoundPort {
    override fun updateAudioOffloadPreferences(reason: String) {
        PlayerManager.updateAudioOffloadPreferences(reason)
    }

    override fun debugStackHint(): String = PlayerManager.debugStackHint()

    override suspend fun persistConfig(config: PlaybackSoundConfig) {
        settingsRepo.setPlaybackSpeed(config.speed)
        settingsRepo.setPlaybackPitch(config.pitch)
        settingsRepo.setPlaybackVolumeBalance(config.volumeBalance)
        settingsRepo.setPlaybackVolumeNormalizationEnabled(config.volumeNormalizationEnabled)
    }

    override suspend fun persistHighResolution(enabled: Boolean) {
        settingsRepo.setPlaybackHighResolutionOutputEnabled(enabled)
    }
}
