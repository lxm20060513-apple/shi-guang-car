package moe.ouom.neriplayer.core.integration.download

import moe.ouom.neriplayer.core.di.AppContainer
import moe.ouom.neriplayer.core.download.host.DownloadCredentials
import moe.ouom.neriplayer.core.download.host.DownloadLyricServices
import moe.ouom.neriplayer.core.download.host.DownloadSourceServices

internal object AndroidDownloadServices : DownloadSourceServices, DownloadLyricServices, DownloadCredentials {
    override val subsonicRepository get() = AppContainer.subsonicRepository
    override val neteaseClient get() = AppContainer.neteaseClient
    override val biliClient get() = AppContainer.biliClient
    override val biliPlaybackRepository get() = AppContainer.biliPlaybackRepository
    override val lrcLibClient get() = AppContainer.lrcLibClient
    override val lxSourceRepository get() = runCatching { AppContainer.lxSourceRepository }.getOrNull()
    override fun biliCookies() = AppContainer.biliCookieRepo.getCookiesOnce()
}
