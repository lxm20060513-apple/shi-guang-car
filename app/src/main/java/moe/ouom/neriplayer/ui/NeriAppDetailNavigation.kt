package moe.ouom.neriplayer.ui

import android.net.Uri
import androidx.navigation.NavHostController
import moe.ouom.neriplayer.data.model.BiliUploaderSummary
import moe.ouom.neriplayer.data.model.NeteaseArtistSummary
import moe.ouom.neriplayer.navigation.Destinations
import moe.ouom.neriplayer.ui.navigation.biliUploaderSourceRoute
import moe.ouom.neriplayer.ui.navigation.navigationGson

internal fun NavHostController.navigateToNeteaseArtist(artist: NeteaseArtistSummary) {
    val json = Uri.encode(navigationGson.toJson(artist))
    val currentEntry = currentBackStackEntry
    val currentIsArtist =
        currentEntry?.destination?.route == Destinations.NeteaseArtistDetail.route
    val currentArtist = currentEntry
        ?.arguments
        ?.getString("artistJson")
        ?.let {
            runCatching {
                navigationGson.fromJson(it, NeteaseArtistSummary::class.java)
            }.getOrNull()
        }
    if (currentArtist?.id == artist.id) {
        return
    }
    if (currentIsArtist) {
        popBackStack()
    }
    navigate("netease_artist_detail/$json") {
        launchSingleTop = true
    }
}
internal fun NavHostController.navigateToBiliUploader(uploader: BiliUploaderSummary) {
    if (uploader.mid <= 0L) return
    val currentEntry = currentBackStackEntry
    val currentIsUploader =
        currentEntry?.destination?.route == Destinations.BiliUploaderDetail.route
    val currentUploader = currentEntry
        ?.arguments
        ?.getString("uploaderJson")
        ?.let {
            runCatching {
                navigationGson.fromJson(it, BiliUploaderSummary::class.java)
            }.getOrNull()
        }
    if (currentUploader?.mid == uploader.mid) {
        return
    }
    if (currentIsUploader) {
        popBackStack()
    }
    navigate(biliUploaderSourceRoute(uploader)) {
        launchSingleTop = true
    }
}
