package moe.ouom.neriplayer.ui.screen.tab.library

import moe.ouom.neriplayer.data.model.BiliUploaderSummary
import moe.ouom.neriplayer.data.model.playlist.FavoritePlaylist
import moe.ouom.neriplayer.data.playlist.favorite.FAVORITE_SOURCE_BILI_ARTIST

internal fun FavoritePlaylist.toFavoriteBiliUploader(): BiliUploaderSummary? {
    if (source != FAVORITE_SOURCE_BILI_ARTIST || id <= 0 || name.isBlank()) return null
    return BiliUploaderSummary(id, name, coverUrl.orEmpty())
}

