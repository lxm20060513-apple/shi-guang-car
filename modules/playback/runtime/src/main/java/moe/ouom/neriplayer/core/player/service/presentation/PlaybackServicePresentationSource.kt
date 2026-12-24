package moe.ouom.neriplayer.core.player.service.presentation

import moe.ouom.neriplayer.data.identity.stableKey

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import moe.ouom.neriplayer.data.model.settings.lyrics.BluetoothMetadataMode
import moe.ouom.neriplayer.core.player.host.PlayerDependencies
import moe.ouom.neriplayer.core.player.PlayerManager
import moe.ouom.neriplayer.core.player.metadata.ExternalBluetoothLyricPayload
import moe.ouom.neriplayer.data.model.playback.SleepTimerState
import moe.ouom.neriplayer.data.local.media.LocalSongSupport
import moe.ouom.neriplayer.data.local.media.displayAlbum
import moe.ouom.neriplayer.data.local.playlist.system.FavoritesPlaylist
import moe.ouom.neriplayer.data.model.SongItem
import moe.ouom.neriplayer.data.model.stableKey

internal data class PlaybackServicePlaybackSnapshot(
    val song: SongItem?,
    val playerSongPresent: Boolean,
    val playerPositionMs: Long,
    val buffering: Boolean,
    val transportActive: Boolean,
    val enginePlaying: Boolean,
    val playbackControlPlaying: Boolean,
    val audioRouteMuted: Boolean,
    val playbackSpeed: Float,
    val queue: List<SongItem> = emptyList(),
    val queueIndex: Int = -1,
)

internal data class PlaybackServiceMetadataInputs(
    val payload: ExternalBluetoothLyricPayload,
    val audioDeviceType: Int?,
    val album: String? = null,
)

internal data class PlaybackServiceTimerInputs(
    val state: SleepTimerState,
    val remaining: String,
)

internal interface PlaybackServicePresentationSource {
    fun playback(): PlaybackServicePlaybackSnapshot
    fun metadata(): PlaybackServiceMetadataInputs
    fun bluetoothMetadataModes(): Flow<BluetoothMetadataMode> = emptyFlow()
    fun timer(): PlaybackServiceTimerInputs
    fun favoriteSongKeys(): Set<String>
    fun localPlaylistsReady(): Boolean
    fun isLocalSong(song: SongItem): Boolean
}

internal class AndroidPlaybackServicePresentationSource(
    private val context: Context,
) : PlaybackServicePresentationSource {
    override fun playback(): PlaybackServicePlaybackSnapshot {
        val queue = PlayerManager.currentQueueSnapshot()
        return PlaybackServicePlaybackSnapshot(
            song = PlayerManager.currentSongFlow.value,
            playerSongPresent = PlayerManager.currentSongFlow.value != null,
            playerPositionMs = PlayerManager.playbackPositionFlow.value,
            buffering = PlayerManager.isTransportBuffering(),
            transportActive = PlayerManager.isTransportActive(),
            enginePlaying = PlayerManager.isPlayingFlow.value,
            playbackControlPlaying = PlayerManager.playbackControlPlayingFlow.value,
            audioRouteMuted = PlayerManager.audioRouteMuteSuppressedFlow.value,
            playbackSpeed = PlayerManager.playbackSoundStateFlow.value.speed,
            queue = queue.playlist,
            queueIndex = queue.currentIndex,
        )
    }

    override fun bluetoothMetadataModes(): Flow<BluetoothMetadataMode> =
        PlayerDependencies.repositories.settingsRepo.bluetoothMetadataModeFlow

    override fun metadata(): PlaybackServiceMetadataInputs = PlaybackServiceMetadataInputs(
        payload = PlayerManager.externalBluetoothLyricPayloadFlow.value,
        audioDeviceType = PlayerManager.currentAudioDeviceFlow.value?.type,
        album = metadataAlbum(),
    )

    override fun timer(): PlaybackServiceTimerInputs = PlaybackServiceTimerInputs(
        state = PlayerManager.sleepTimerManager.timerState.value,
        remaining = PlayerManager.sleepTimerManager.formatRemainingTimeForNotification(),
    )

    override fun favoriteSongKeys(): Set<String> {
        if (!PlayerManager.localPlaylistsReady) return emptySet()
        return buildSet {
            favoritePlaylistSongs().forEach { song ->
                add(song.stableKey())
                FavoritesPlaylist.toSyncableSongOrNull(song)?.let { add(it.stableKey()) }
            }
        }
    }

    override fun localPlaylistsReady(): Boolean = PlayerManager.localPlaylistsReady

    override fun isLocalSong(song: SongItem): Boolean = LocalSongSupport.isLocalSong(song, context)

    private fun favoritePlaylistSongs(): List<SongItem> {
        val playlist = FavoritesPlaylist.firstOrNull(PlayerManager.playlistsFlow.value, context)
            ?: return emptyList()
        return playlist.songs
    }

    private fun metadataAlbum(): String? = PlayerManager.currentSongFlow.value?.displayAlbum(context)

}

