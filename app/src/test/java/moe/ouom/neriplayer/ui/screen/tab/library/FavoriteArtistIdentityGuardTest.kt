package moe.ouom.neriplayer.ui.screen.tab.library

import moe.ouom.neriplayer.data.model.BiliUploaderSummary
import moe.ouom.neriplayer.data.model.playlist.FavoritePlaylist
import moe.ouom.neriplayer.data.playlist.favorite.FAVORITE_SOURCE_BILI_ARTIST
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FavoriteArtistIdentityGuardTest {

    @Test
    fun `bilibili uploader needs a positive mid and a visible name`() {
        assertNull(favorite(FAVORITE_SOURCE_BILI_ARTIST, id = 0L).toFavoriteBiliUploader())
        assertNull(favorite(FAVORITE_SOURCE_BILI_ARTIST, name = "  ").toFavoriteBiliUploader())
    }

    @Test
    fun `bilibili uploader without avatar uses an empty avatar url`() {
        assertEquals(
            BiliUploaderSummary(mid = 42L, name = "Creator", avatarUrl = ""),
            favorite(FAVORITE_SOURCE_BILI_ARTIST, coverUrl = null).toFavoriteBiliUploader()
        )
    }



    private fun favorite(
        source: String,
        id: Long = 42L,
        name: String = "Creator",
        browseId: String? = null,
        coverUrl: String? = "avatar",
        subtitle: String? = "description"
    ) = FavoritePlaylist(
        id = id,
        name = name,
        coverUrl = coverUrl,
        trackCount = 0,
        source = source,
        browseId = browseId,
        subtitle = subtitle,
        songs = emptyList()
    )
}
