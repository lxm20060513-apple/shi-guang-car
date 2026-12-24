package moe.ouom.neriplayer.core.player.testing

import android.app.Application
import kotlinx.coroutines.Job
import moe.ouom.neriplayer.core.player.host.PlayerDependencies
import moe.ouom.neriplayer.core.player.host.PlayerDownloadAccess
import moe.ouom.neriplayer.core.player.host.PlayerEnvironment
import moe.ouom.neriplayer.core.player.host.PlayerPresentationHost
import moe.ouom.neriplayer.core.player.host.PlayerRepositoryDependencies
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

internal object PlayerTestEnvironment {
    // PlayerDependencies only ever accepts one Application per process.
    val application: Application = mock(Application::class.java).also {
        `when`(it.applicationContext).thenReturn(it)
    }

    fun install(
        repositories: PlayerRepositoryDependencies = mock(PlayerRepositoryDependencies::class.java),
        downloads: PlayerDownloadAccess = mock(PlayerDownloadAccess::class.java),
        presentation: PlayerPresentationHost = mock(PlayerPresentationHost::class.java)
    ) {
        PlayerDependencies.install(
            PlayerEnvironment(
                application = application,
                repositories = repositories,
                downloads = downloads,
                presentation = presentation,
                isReady = { false },
                launchBackgroundIo = { Job().apply { complete() } }
            )
        )
    }

    fun reset() = install()
}

