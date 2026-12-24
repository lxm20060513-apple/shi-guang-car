package moe.ouom.neriplayer.ui.screen.host

import moe.ouom.neriplayer.data.model.NeteaseArtistSummary
import moe.ouom.neriplayer.ui.viewmodel.tab.AlbumSummary
import moe.ouom.neriplayer.ui.viewmodel.tab.BiliPlaylist
import moe.ouom.neriplayer.ui.viewmodel.tab.PlaylistSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExploreDetailBackTargetTest {

    private val artist = NeteaseArtistSummary(id = 6452L, name = "Artist")
    @Test
    fun `root level selections have no detail back target`() {
        assertNull(resolveExploreSelectedDetailBackTarget(null))
        assertNull(
            resolveExploreSelectedDetailBackTarget(
                ExploreSelectedItem.Netease(PlaylistSummary(1L, "Daily", "", 0L, 30))
            )
        )
        assertNull(
            resolveExploreSelectedDetailBackTarget(
                ExploreSelectedItem.Bilibili(BiliPlaylist(1L, 2L, 3L, "Fav", 4, ""))
            )
        )
        assertNull(resolveExploreSelectedDetailBackTarget(ExploreSelectedItem.NeteaseArtist(artist)))
    }

    @Test
    fun `artist album returns to its artist`() {
        assertEquals(
            ExploreSelectedItem.NeteaseArtist(artist),
            resolveExploreSelectedDetailBackTarget(
                ExploreSelectedItem.NeteaseArtistAlbum(artist, AlbumSummary(9L, "Album", "", 10))
            )
        )
    }



}
