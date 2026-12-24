package moe.ouom.neriplayer.core.di.player

import android.app.Application
import moe.ouom.neriplayer.core.di.AppContainer
import moe.ouom.neriplayer.core.player.host.PlayerDependencies
import moe.ouom.neriplayer.core.player.host.PlayerEnvironment
import moe.ouom.neriplayer.core.player.host.PlayerRepositoryDependencies

internal fun installPlayerDependencies(application: Application) {
    PlayerDependencies.install(
        PlayerEnvironment(
            application = application,
            repositories = AppPlayerRepositories,
            downloads = AppPlayerDownloads,
            presentation = AppPlayerPresentation,
            isReady = AppContainer::isInitialized,
            launchBackgroundIo = AppContainer::launchBackgroundIo,
        )
    )
}

private object AppPlayerRepositories : PlayerRepositoryDependencies {
    override val subsonicRepository get() = AppContainer.subsonicRepository
    override val settingsRepo get() = AppContainer.settingsRepo
    override val biliCookieRepo get() = AppContainer.biliCookieRepo
    override val neteaseCookieRepo get() = AppContainer.neteaseCookieRepo
    override val biliClient get() = AppContainer.biliClient
    override val neteaseClient get() = AppContainer.neteaseClient
    override val biliPlaybackRepository get() = AppContainer.biliPlaybackRepository
    override val biliSponsorBlockRepository get() = AppContainer.biliSponsorBlockRepository
    override val biliVideoSkipRepository get() = AppContainer.biliVideoSkipRepository
    override val cloudMusicSearchApi get() = AppContainer.cloudMusicSearchApi
    override val qqMusicSearchApi get() = AppContainer.qqMusicSearchApi
    override val lrcLibClient get() = AppContainer.lrcLibClient
    override val amllTtmlClient get() = AppContainer.amllTtmlClient
    override val editableLyricsMatcher get() = AppContainer.editableLyricsMatcher
    override val playHistoryRepo get() = AppContainer.playHistoryRepo
    override val playlistUsageRepo get() = AppContainer.playlistUsageRepo
    override val playbackStatsRepo get() = AppContainer.playbackStatsRepo
    override val localPlaylistPlaybackStatsRepo get() = AppContainer.localPlaylistPlaybackStatsRepo
    override val sharedOkHttpClient get() = AppContainer.sharedOkHttpClient
    override val lxSourceRepository get() = runCatching { AppContainer.lxSourceRepository }.getOrNull()
    override val qqCookieRepo get() = AppContainer.qqCookieRepo
    override val kugouCookieRepo get() = AppContainer.kugouCookieRepo
    override val kuwoCookieRepo get() = AppContainer.kuwoCookieRepo
    override val qishuiCookieRepo get() = AppContainer.qishuiCookieRepo
}
