package moe.ouom.neriplayer.data.model.settings.playback

import moe.ouom.neriplayer.data.model.playback.DEFAULT_PLAYBACK_LOUDNESS_GAIN_MB
import moe.ouom.neriplayer.data.model.playback.DEFAULT_PLAYBACK_PITCH
import moe.ouom.neriplayer.data.model.playback.DEFAULT_PLAYBACK_SPEED
import moe.ouom.neriplayer.data.model.playback.DEFAULT_PLAYBACK_VOLUME_BALANCE
import moe.ouom.neriplayer.data.model.playback.PlaybackEqualizerPresetId
import moe.ouom.neriplayer.data.model.settings.lyrics.DEFAULT_AMLL_TTML_LYRIC_OFFSET_MS
import moe.ouom.neriplayer.data.model.settings.lyrics.DEFAULT_BILI_CC_SUBTITLE_LYRIC_OFFSET_MS
import moe.ouom.neriplayer.data.model.settings.lyrics.DEFAULT_CLOUD_MUSIC_LYRIC_OFFSET_MS
import moe.ouom.neriplayer.data.model.settings.lyrics.DEFAULT_KUGOU_LYRIC_OFFSET_MS
import moe.ouom.neriplayer.data.model.settings.lyrics.DEFAULT_LRCLIB_LYRIC_OFFSET_MS
import moe.ouom.neriplayer.data.model.settings.lyrics.DEFAULT_LYRIC_SOURCE
import moe.ouom.neriplayer.data.model.settings.lyrics.DEFAULT_QQ_MUSIC_LYRIC_OFFSET_MS

data class PlaybackPreferenceSnapshot(
    val audioQuality: String = "exhigh",
    val biliAudioQuality: String = "high",
    val keepLastPlaybackProgress: Boolean = true,
    val rememberLongFormPlaybackProgress: Boolean = true,
    val keepPlaybackModeState: Boolean = true,
    val neteaseAutoSourceSwitch: Boolean = false,
    val neteaseLocalSourceFallback: Boolean = false,
    val lxSourceEnabled: Boolean = false,
    val lxSourceQuality: String = "320k",
    val playbackFadeIn: Boolean = true,
    val playbackCrossfadeNext: Boolean = true,
    val sleepTimerFinishCurrentOnExpiry: Boolean = false,
    val playbackFadeInDurationMs: Long = 500L,
    val playbackFadeOutDurationMs: Long = 500L,
    val playbackCrossfadeInDurationMs: Long = 500L,
    val playbackCrossfadeOutDurationMs: Long = 500L,
    val playbackSpeed: Float = DEFAULT_PLAYBACK_SPEED,
    val playbackPitch: Float = DEFAULT_PLAYBACK_PITCH,
    val playbackLoudnessGainMb: Int = DEFAULT_PLAYBACK_LOUDNESS_GAIN_MB,
    val playbackVolumeBalance: Float = DEFAULT_PLAYBACK_VOLUME_BALANCE,
    val playbackVolumeNormalizationEnabled: Boolean = false,
    val playbackHighResolutionOutputEnabled: Boolean = false,
    val playbackEqualizerEnabled: Boolean = false,
    val playbackEqualizerPreset: String = PlaybackEqualizerPresetId.FLAT,
    val playbackEqualizerCustomBandLevels: List<Int> = emptyList(),
    val audioEffectsSettingsJson: String = "",
    val stopOnBluetoothDisconnect: Boolean = true,
    val allowMixedPlayback: Boolean = false,
    val preemptAudioFocus: Boolean = true,
    val cloudMusicLyricDefaultOffsetMs: Long = DEFAULT_CLOUD_MUSIC_LYRIC_OFFSET_MS,
    val qqMusicLyricDefaultOffsetMs: Long = DEFAULT_QQ_MUSIC_LYRIC_OFFSET_MS,
    val kugouLyricDefaultOffsetMs: Long = DEFAULT_KUGOU_LYRIC_OFFSET_MS,
    val lrclibLyricDefaultOffsetMs: Long = DEFAULT_LRCLIB_LYRIC_OFFSET_MS,
    val amllTtmlLyricDefaultOffsetMs: Long = DEFAULT_AMLL_TTML_LYRIC_OFFSET_MS,
    val biliCcSubtitleLyricDefaultOffsetMs: Long = DEFAULT_BILI_CC_SUBTITLE_LYRIC_OFFSET_MS,
    val amllLyricsEnabled: Boolean = true,
    val preferWordTimedLyrics: Boolean = true,
    val defaultLyricSource: String = DEFAULT_LYRIC_SOURCE,
    val maxCacheSizeBytes: Long = DEFAULT_CACHE_SIZE_BYTES
)
