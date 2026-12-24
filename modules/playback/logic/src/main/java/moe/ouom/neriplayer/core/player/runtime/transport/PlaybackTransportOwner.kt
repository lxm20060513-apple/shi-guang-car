package moe.ouom.neriplayer.core.player.runtime.transport

import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import moe.ouom.neriplayer.core.player.policy.command.shouldBootstrapPlaybackServiceOnAppLaunch
import moe.ouom.neriplayer.core.player.policy.command.shouldRunPlaybackServiceInForeground
import moe.ouom.neriplayer.core.player.policy.wake.DEFAULT_PLAYBACK_WAKE_MODE
import moe.ouom.neriplayer.core.player.policy.wake.resolveLoadingAwareWakeMode
import moe.ouom.neriplayer.core.player.policy.wake.resolvePlaybackWakeMode

data class PlaybackTransportSnapshot(
    val initialized: Boolean,
    val hasCurrentSong: Boolean,
    val resumeRequested: Boolean,
    val playJobActive: Boolean,
    val pendingPauseJobActive: Boolean,
    val playWhenReady: Boolean,
    val isPlaying: Boolean,
    val playerPlaybackState: Int,
    val currentPositionMs: Long,
    val restoredPlaybackCanAutoResume: Boolean,
    val playerInitialized: Boolean
)

interface PlaybackTransportPort {
    fun ensureInitialized()
    fun transportSnapshot(includePosition: Boolean = false, includeRestore: Boolean = false): PlaybackTransportSnapshot
    fun mixedPlayback(): Boolean
    fun isMainThread(): Boolean
    fun setAudioAttributes(handleFocus: Boolean)
    fun updateForegroundFocusGuard(enabled: Boolean, mixedPlayback: Boolean,
                                   transportActive: Boolean)
    fun setWakeMode(wakeMode: Int)
}

class PlaybackTransportOwner(
    private var mainScope: CoroutineScope,
    private val port: PlaybackTransportPort,
    private val nowElapsedMs: () -> Long
) {
    private var lastAutoTrackAdvanceAtMs = 0L
    private var currentWakeMode = DEFAULT_PLAYBACK_WAKE_MODE
    private var mediaWakeMode = DEFAULT_PLAYBACK_WAKE_MODE
    private var mediaLoading = true

    fun rebindScope(mainScope: CoroutineScope) {
        this.mainScope = mainScope
    }

    fun resetForRelease() {
        lastAutoTrackAdvanceAtMs = 0L
    }

    fun markAutoTrackAdvance() {
        lastAutoTrackAdvanceAtMs = nowElapsedMs()
    }

    fun isTransportActive(): Boolean {
        port.ensureInitialized()
        return isTransportActiveWithoutInitialization()
    }

    fun isTransportActiveWithoutInitialization(): Boolean =
        port.transportSnapshot().isActive()

    fun shouldRunForegroundService(): Boolean {
        port.ensureInitialized()
        val state = port.transportSnapshot()
        if (!state.initialized || !state.hasCurrentSong) return false
        return shouldRunPlaybackServiceInForeground(
            hasCurrentSong = state.hasCurrentSong,
            resumePlaybackRequested = state.resumeRequested,
            playJobActive = state.playJobActive,
            pendingPauseJobActive = state.pendingPauseJobActive,
            playWhenReady = state.playWhenReady,
            isPlaying = state.isPlaying,
            playerPlaybackState = state.playerPlaybackState
        )
    }

    fun shouldBootstrapService(): Boolean {
        port.ensureInitialized()
        val state = port.transportSnapshot(includeRestore = true)
        if (!state.initialized || !state.hasCurrentSong) return false
        return shouldBootstrapPlaybackServiceOnAppLaunch(
            hasCurrentSong = true,
            hasPendingRestoredPlaybackResume = state.restoredPlaybackCanAutoResume,
            resumePlaybackRequested = state.resumeRequested,
            playJobActive = state.playJobActive,
            pendingPauseJobActive = state.pendingPauseJobActive,
            playWhenReady = state.playWhenReady,
            isPlaying = state.isPlaying,
            playerPlaybackState = state.playerPlaybackState
        )
    }

    fun isBuffering(): Boolean {
        port.ensureInitialized()
        val state = port.transportSnapshot()
        if (!state.initialized || !state.isActive()) return false
        return state.hasBufferingIntent()
    }

    private fun PlaybackTransportSnapshot.hasBufferingIntent(): Boolean =
        playJobActive || playerPlaybackState == Player.STATE_BUFFERING

    fun shouldIgnoreExternalPause(source: String): Boolean {
        port.ensureInitialized()
        val state = port.transportSnapshot(includePosition = true)
        if (!state.initialized || !state.hasCurrentSong) return false
        if (source.isUserInitiatedExternalCommand()) return false
        return shouldGuardAutoTrackAdvancePause(state)
    }

    private fun shouldGuardAutoTrackAdvancePause(state: PlaybackTransportSnapshot): Boolean {
        if (!state.resumeRequested) return false
        val ageMs = nowElapsedMs() - lastAutoTrackAdvanceAtMs
        if (ageMs !in 0L..AUTO_TRANSITION_EXTERNAL_PAUSE_GUARD_MS) return false
        return state.isAutoAdvancePauseCandidate()
    }

    private fun PlaybackTransportSnapshot.isAutoAdvancePauseCandidate(): Boolean {
        if (playJobActive || playerPlaybackState == Player.STATE_ENDED) return true
        return playWhenReady && isAtStartOfReadyOrBufferingTrack()
    }

    private fun PlaybackTransportSnapshot.isAtStartOfReadyOrBufferingTrack(): Boolean {
        if (playerPlaybackState != Player.STATE_BUFFERING && playerPlaybackState != Player.STATE_READY) return false
        return currentPositionMs <= AUTO_TRANSITION_BUFFER_POSITION_GUARD_MS
    }

    fun applyAudioFocusPolicy() {
        if (!port.transportSnapshot().playerInitialized) return
        if (port.isMainThread()) applyAudioFocusPolicyOnMainThread()
        else mainScope.launch { applyAudioFocusPolicyOnMainThread() }
    }

    fun applyAudioFocusPolicyOnMainThread() {
        if (!port.transportSnapshot().playerInitialized) return
        val mixedPlayback = port.mixedPlayback()
        val handleFocus = !mixedPlayback
        port.setAudioAttributes(handleFocus)
        port.updateForegroundFocusGuard(
            enabled = false,
            mixedPlayback = mixedPlayback,
            transportActive = isTransportActiveWithoutInitialization()
        )
    }

    fun applyWakeModeForUrl(url: String?) {
        mediaWakeMode = resolvePlaybackWakeMode(url)
        mediaLoading = true
        updateWakeMode()
    }

    fun onMediaLoadingChanged(loading: Boolean) {
        mediaLoading = loading
        updateWakeMode()
    }

    fun applyInitialWakeMode() {
        mediaWakeMode = DEFAULT_PLAYBACK_WAKE_MODE
        mediaLoading = true
        port.setWakeMode(DEFAULT_PLAYBACK_WAKE_MODE)
        currentWakeMode = DEFAULT_PLAYBACK_WAKE_MODE
    }

    private fun updateWakeMode() {
        val mode = resolveLoadingAwareWakeMode(mediaWakeMode, mediaLoading)
        if (mode == currentWakeMode) return
        port.setWakeMode(mode)
        currentWakeMode = mode
    }

    private fun PlaybackTransportSnapshot.isActive(): Boolean = initialized && hasCurrentSong &&
        hasTransportIntent()

    private fun PlaybackTransportSnapshot.hasTransportIntent(): Boolean =
        resumeRequested || playJobActive || pendingPauseJobActive || playWhenReady || isPlaying

    private fun String.isUserInitiatedExternalCommand(): Boolean =
        equals("intent_pause", ignoreCase = true) ||
            equals("intent_stop", ignoreCase = true) ||
            startsWith("media_session_", ignoreCase = true)

    private companion object {
        const val AUTO_TRANSITION_EXTERNAL_PAUSE_GUARD_MS = 2_000L
        const val AUTO_TRANSITION_BUFFER_POSITION_GUARD_MS = 1_500L
    }
}
