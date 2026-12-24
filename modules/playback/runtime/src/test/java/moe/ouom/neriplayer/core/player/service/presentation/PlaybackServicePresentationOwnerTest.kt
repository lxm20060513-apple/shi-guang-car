package moe.ouom.neriplayer.core.player.service.presentation

import moe.ouom.neriplayer.data.identity.stableKey

import moe.ouom.neriplayer.core.player.service.artwork.PlaybackArtworkOwner
import moe.ouom.neriplayer.core.player.service.artwork.PlaybackArtworkSnapshot
import moe.ouom.neriplayer.core.player.service.notification.ServiceWidgetLabels
import android.content.Intent
import android.graphics.Bitmap
import android.media.session.PlaybackState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import moe.ouom.neriplayer.core.player.metadata.ExternalBluetoothLyricPayload
import moe.ouom.neriplayer.core.player.presentation.widget.PlaybackWidgetState
import moe.ouom.neriplayer.data.model.playback.SleepTimerState
import moe.ouom.neriplayer.data.model.SongItem
import moe.ouom.neriplayer.data.model.stableKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockingDetails

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class PlaybackServicePresentationOwnerTest {
    @Test
    fun `transport intent without engine playback remains paused`() {
        val requested = playback(song()).copy(
            transportActive = true,
            playbackControlPlaying = true,
        )

        assertEquals(PlaybackState.STATE_PAUSED, resolveServicePlaybackState(requested))
        assertEquals(0.0f, servicePlaybackSpeed(resolveServicePlaybackState(requested), requested))
        assertFalse(servicePlaybackControlPlaying(requested))
    }

    @Test
    fun `playback state projection prioritizes buffering over playing`() {
        val idle = playback(null)
        val buffering = playback(song()).copy(buffering = true, enginePlaying = true)
        assertEquals(PlaybackState.STATE_PAUSED, resolveServicePlaybackState(idle))
        assertEquals(PlaybackState.STATE_BUFFERING, resolveServicePlaybackState(buffering))
        assertEquals(PlaybackState.STATE_PLAYING, resolveServicePlaybackState(playback(song()).copy(enginePlaying = true)))
        assertEquals(2_000L, servicePlaybackPositionMs(buffering))
        assertEquals(2_000L, servicePlaybackPositionMs(idle))
        assertEquals(1.25f, servicePlaybackSpeed(PlaybackState.STATE_PLAYING, buffering))
        assertEquals(0.0f, servicePlaybackSpeed(PlaybackState.STATE_PAUSED, buffering))
        assertEquals(0, serviceFavoriteControlFingerprint(false, true))
        assertEquals(1, serviceFavoriteControlFingerprint(true, false))
        assertEquals(2, serviceFavoriteControlFingerprint(true, true))
    }

    @Test
    fun `buffering retains pause controls without reporting advancing playback`() {
        val buffering = playback(song()).copy(
            transportActive = true,
            buffering = true,
            playbackControlPlaying = true,
        )

        assertEquals(PlaybackState.STATE_BUFFERING, resolveServicePlaybackState(buffering))
        assertEquals(0.0f, servicePlaybackSpeed(resolveServicePlaybackState(buffering), buffering))
        assertTrue(servicePlaybackControlPlaying(buffering))
        assertFalse(servicePlaybackControlPlaying(buffering.copy(playbackControlPlaying = false)))
        assertTrue(servicePlaybackControlPlaying(playback(song()).copy(enginePlaying = true)))
    }

    @Test
    fun `external notification inputs reject unrelated media buttons`() {
        assertNull(mediaButtonKeyEvent(null))
        val unrelated = mock(Intent::class.java)
        `when`(unrelated.action).thenReturn(Intent.ACTION_VIEW)
        assertNull(mediaButtonKeyEvent(unrelated))
    }

    @Test
    fun `favorite refresh owns previous keys and reports only current song changes`() = runTest {
        val current = song()
        val source = FakeSource(playback(current))
        val owner = owner(source, backgroundScope)
        assertFalse(owner.refreshFavoriteSongKeys())
        source.favorites = setOf("another song")
        assertFalse(owner.refreshFavoriteSongKeys())
        source.favorites = setOf(current.stableKey())
        assertTrue(owner.refreshFavoriteSongKeys())
        assertFalse(owner.refreshFavoriteSongKeys())
        owner.resetFavoriteSongKeys()
        assertTrue(owner.refreshFavoriteSongKeys())
        source.favorites = emptySet()
        assertTrue(owner.refreshFavoriteSongKeys())
    }

    @Test
    fun `favorite controls require a ready playlist and noninteractive song`() = runTest {
        val current = song()
        val source = FakeSource(playback(current))
        val owner = owner(source, backgroundScope)

        assertFalse(owner.canToggleFavorite(null))
        assertTrue(owner.canToggleFavorite(current))
        val local = current.copy(mediaUri = "/music/local.mp3", localFilePath = "/music/local.mp3")
        source.currentPlayback = playback(local)
        source.localSong = true
        assertFalse(owner.canToggleFavorite(local))
        source.currentPlayback = playback(current)
        source.localSong = false
        source.playlistsReady = false
        assertFalse(owner.canToggleFavorite(current))
    }

    @Test
    fun `foreground notification publishes only a changed snapshot or forced refresh`() = runTest {
        val current = song()
        val source = FakeSource(playback(current))
        val port = mock(PlaybackServicePresentationPort::class.java)
        val artwork = mock(PlaybackArtworkOwner::class.java)
        val initialArtwork = artwork(null)
        val changedArtwork = artwork("content://covers/next.jpg")
        `when`(artwork.snapshotFor(current)).thenReturn(initialArtwork, initialArtwork, changedArtwork, changedArtwork)
        val owner = owner(source, backgroundScope, port, artwork)

        owner.updateNotification(false, false)
        owner.updateNotification(false, true)
        owner.updateNotification(false, true)
        owner.updateNotification(false, true)
        advanceTimeBy(500L)
        runCurrent()
        owner.updateNotification(true, true)
        advanceTimeBy(500L)
        runCurrent()

        assertEquals(3, callCount(port, "publishNotification"))
    }

    @Test
    fun `notification stops exposing pause for idle intent and keeps it while buffering`() = runTest {
        val current = song()
        val source = FakeSource(playback(current).copy(transportActive = true, playbackControlPlaying = true))
        val port = mock(PlaybackServicePresentationPort::class.java)
        val artwork = mock(PlaybackArtworkOwner::class.java)
        `when`(artwork.snapshotFor(current)).thenReturn(artwork(null))
        val owner = owner(source, backgroundScope, port, artwork)

        owner.updateNotification(false, true)
        val pausedInputs = mockingDetails(port).invocations
            .last { it.method.name == "publishNotification" }.arguments[0] as PlaybackServiceNotificationRenderInputs
        assertFalse(pausedInputs.playbackControlPlaying)

        source.currentPlayback = source.currentPlayback.copy(buffering = true)
        owner.updateNotification(false, true)
        advanceTimeBy(500L)
        runCurrent()
        val bufferingInputs = mockingDetails(port).invocations
            .last { it.method.name == "publishNotification" }.arguments[0] as PlaybackServiceNotificationRenderInputs
        assertTrue(bufferingInputs.playbackControlPlaying)
    }

    @Test
    fun `unchanged notification still publishes widget playback and buffering transitions`() = runTest {
        val current = song()
        val source = FakeSource(playback(current).copy(
            transportActive = true,
            enginePlaying = true,
            playbackControlPlaying = true,
        ))
        val port = mock(PlaybackServicePresentationPort::class.java)
        val artwork = mock(PlaybackArtworkOwner::class.java)
        `when`(port.hasInstalledWidgets()).thenReturn(true)
        `when`(port.widgetLabels()).thenReturn(
            ServiceWidgetLabels("Timbre", "Idle", "Buffering", "Playing", "Paused", "Ready")
        )
        `when`(artwork.snapshotFor(current)).thenReturn(artwork(null))
        val owner = owner(source, backgroundScope, port, artwork)

        owner.updateNotification(false, true)
        owner.updateNotification(false, true)
        source.currentPlayback = source.currentPlayback.copy(enginePlaying = false, buffering = true)
        owner.updateNotification(false, true)
        owner.updateNotification(false, true)
        source.currentPlayback = source.currentPlayback.copy(enginePlaying = true, buffering = false)
        owner.updateNotification(false, true)

        val states = mockingDetails(port).invocations
            .filter { it.method.name == "publishWidget" }
            .map { it.arguments[0] as PlaybackWidgetState }
        assertEquals(listOf(true, false, true), states.map { it.isPlaying })
        assertEquals(listOf("Playing", "Buffering", "Playing"), states.map { it.status })
        assertTrue(states.all { it.showPauseAction })
        assertEquals(1, callCount(port, "publishNotification"))
    }

    @Test
    fun `widget projection keeps its last state and respects force`() = runTest {
        val current = song()
        val source = FakeSource(playback(current))
        val port = mock(PlaybackServicePresentationPort::class.java)
        val artwork = mock(PlaybackArtworkOwner::class.java)
        `when`(port.hasInstalledWidgets()).thenReturn(true)
        `when`(port.widgetLabels()).thenReturn(
            ServiceWidgetLabels("Timbre", "Idle", "Buffering", "Playing", "Paused", "Ready")
        )
        `when`(artwork.snapshotFor(current)).thenReturn(artwork(null))
        val owner = owner(source, backgroundScope, port, artwork)

        owner.updateWidget(false)
        owner.updateWidget(false)
        owner.updateWidget(true)

        assertEquals(2, callCount(port, "publishWidget"))
    }

    @Test
    fun `widgets prefer current media artwork and retain the notification thumbnail fallback`() = runTest {
        val media = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val thumbnail = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        try {
            listOf(
                PlaybackArtworkSnapshot("cover", media, thumbnail, true, true, false) to media,
                PlaybackArtworkSnapshot("cover", media, thumbnail, false, true, true) to thumbnail,
                PlaybackArtworkSnapshot("cover", null, thumbnail, false, true, false) to thumbnail,
                PlaybackArtworkSnapshot(null, null, null, false, false, false) to null,
            ).forEach { (snapshot, expected) ->
                val current = song()
                val source = FakeSource(playback(current))
                val port = mock(PlaybackServicePresentationPort::class.java)
                val artwork = mock(PlaybackArtworkOwner::class.java)
                `when`(port.hasInstalledWidgets()).thenReturn(true)
                `when`(port.widgetLabels()).thenReturn(
                    ServiceWidgetLabels("NeriPlayer", "Idle", "Buffering", "Playing", "Paused", "Ready")
                )
                `when`(artwork.snapshotFor(current)).thenReturn(snapshot)

                owner(source, backgroundScope, port, artwork).updateWidget(true)

                val published = mockingDetails(port).invocations.single { it.method.name == "publishWidget" }
                assertSame(expected, published.arguments[1])
            }
        } finally {
            media.recycle()
            thumbnail.recycle()
        }
    }

    @Test
    fun `widget progress switches between full and partial updates`() = runTest {
        val current = song()
        val source = FakeSource(playback(current))
        val port = mock(PlaybackServicePresentationPort::class.java)
        val artwork = mock(PlaybackArtworkOwner::class.java)
        `when`(port.hasInstalledWidgets()).thenReturn(true)
        `when`(port.widgetLabels()).thenReturn(
            ServiceWidgetLabels("Timbre", "Idle", "Buffering", "Playing", "Paused", "Ready")
        )
        `when`(artwork.snapshotFor(current)).thenReturn(artwork(null))
        val owner = owner(source, backgroundScope, port, artwork)

        owner.updateWidgetProgress()
        owner.updateWidgetProgress()
        source.currentPlayback = source.currentPlayback.copy(transportActive = true, enginePlaying = true)
        owner.updateWidgetProgress()
        owner.updateWidgetProgress()

        assertEquals(2, callCount(port, "publishWidget"))
        assertEquals(1, callCount(port, "publishWidgetProgress"))
    }

    @Test
    fun `lyric metadata changes repost the notification once while the screen is on`() = runTest {
        val current = song()
        val source = FakeSource(playback(current))
        val port = mock(PlaybackServicePresentationPort::class.java)
        val artwork = lyricArtwork(current)
        val owner = owner(source, backgroundScope, port, artwork)
        owner.updateNotification(false, true)

        source.lyric = ExternalBluetoothLyricPayload("first line")
        owner.refreshLyricMetadata(true, true)
        owner.refreshLyricMetadata(true, true)
        advanceTimeBy(500L)
        runCurrent()
        source.lyric = ExternalBluetoothLyricPayload("second line")
        owner.refreshLyricMetadata(true, true)
        advanceTimeBy(500L)
        runCurrent()

        assertEquals(2, callCount(port, "setMetadata"))
        assertEquals(3, callCount(port, "publishNotification"))
    }

    @Test
    fun `screen off defers the lyric repost until the screen turns on`() = runTest {
        val current = song()
        val source = FakeSource(playback(current))
        val port = mock(PlaybackServicePresentationPort::class.java)
        val owner = owner(source, backgroundScope, port, lyricArtwork(current))
        owner.updateNotification(false, true)

        source.lyric = ExternalBluetoothLyricPayload("first line")
        owner.refreshLyricMetadata(false, true)
        source.lyric = ExternalBluetoothLyricPayload("second line")
        owner.refreshLyricMetadata(false, true)
        assertEquals(1, callCount(port, "publishNotification"))

        owner.onScreenInteractive(true)
        owner.onScreenInteractive(true)
        advanceTimeBy(500L)
        runCurrent()

        assertEquals(2, callCount(port, "publishNotification"))
    }

    private fun owner(
        source: FakeSource,
        scope: CoroutineScope,
        port: PlaybackServicePresentationPort = mock(PlaybackServicePresentationPort::class.java),
        artwork: PlaybackArtworkOwner = mock(PlaybackArtworkOwner::class.java),
    ) = PlaybackServicePresentationOwner(source, port, artwork, scope)

    private fun playback(song: SongItem?) = PlaybackServicePlaybackSnapshot(
        song = song,
        playerSongPresent = song != null,
        playerPositionMs = 2_000L,
        buffering = false,
        transportActive = false,
        enginePlaying = false,
        playbackControlPlaying = false,
        audioRouteMuted = false,
        playbackSpeed = 1.25f,
    )

    private fun song() = SongItem(
        id = 1,
        name = "Song",
        artist = "Artist",
        album = "Album",
        albumId = 1,
        durationMs = 10_000,
        coverUrl = null,
    )

    private fun artwork(source: String?) = PlaybackArtworkSnapshot(source, null, null, false, false, false)

    private fun lyricArtwork(song: SongItem): PlaybackArtworkOwner = mock(PlaybackArtworkOwner::class.java).also {
        `when`(it.snapshotFor(song)).thenReturn(artwork(null))
        `when`(it.observe(song)).thenReturn(artwork(null))
    }

    private fun callCount(port: PlaybackServicePresentationPort, method: String): Int =
        mockingDetails(port).invocations.count { it.method.name == method }

    private class FakeSource(var currentPlayback: PlaybackServicePlaybackSnapshot) : PlaybackServicePresentationSource {
        var favorites: Set<String> = emptySet()
        var playlistsReady = true
        var localSong = false
        var lyric = ExternalBluetoothLyricPayload()

        override fun playback() = currentPlayback
        override fun metadata() = PlaybackServiceMetadataInputs(lyric, android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
        override fun timer() = PlaybackServiceTimerInputs(SleepTimerState(), "")
        override fun favoriteSongKeys() = favorites
        override fun localPlaylistsReady() = playlistsReady
        override fun isLocalSong(song: SongItem) = localSong
    }
}
