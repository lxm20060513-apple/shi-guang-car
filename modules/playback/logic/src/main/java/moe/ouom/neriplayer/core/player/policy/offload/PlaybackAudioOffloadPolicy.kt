package moe.ouom.neriplayer.core.player.policy.offload

import moe.ouom.neriplayer.data.model.playback.PlaybackAudioSource

enum class PcmAudioRequirement {
    NETEASE_STREAM,
    BILIBILI_STREAM,
    PLAYBACK_SPEED,
    PLAYBACK_PITCH,
    AUDIO_EFFECTS,
    BALANCE,
    VOLUME_NORMALIZATION,
    HIGH_RESOLUTION,
    AUDIO_REACTIVE,
    OFFLOAD_STALL_FALLBACK,
}

fun pcmAudioRequirements(
    playbackSpeed: Float,
    playbackPitch: Float,
    audioEffectsActive: Boolean,
    volumeBalance: Float,
    volumeNormalizationEnabled: Boolean,
    highResolutionOutputEnabled: Boolean,
    audioReactiveActive: Boolean,
    audioSource: PlaybackAudioSource?,
    offloadStallFallbackActive: Boolean,
): Set<PcmAudioRequirement> = buildSet {
    addSourceRequirements(audioSource)
    addPlaybackParameterRequirements(playbackSpeed, playbackPitch)
    addSoundEffectRequirements(audioEffectsActive, volumeBalance, volumeNormalizationEnabled)
    addOutputRequirements(highResolutionOutputEnabled, audioReactiveActive)
    // 部分设备的 offload sink 会吞下压缩流却不出声, 本次会话内保持 PCM 管线
    if (offloadStallFallbackActive) add(PcmAudioRequirement.OFFLOAD_STALL_FALLBACK)
}

fun shouldUpdateAudioOffloadForReactiveChange(
    audioReactiveEnabled: Boolean,
    playbackActive: Boolean,
    currentAudioReactiveEnabled: Boolean = audioReactiveEnabled,
): Boolean {
    return audioReactiveEnabled == currentAudioReactiveEnabled &&
        (currentAudioReactiveEnabled || !playbackActive)
}
