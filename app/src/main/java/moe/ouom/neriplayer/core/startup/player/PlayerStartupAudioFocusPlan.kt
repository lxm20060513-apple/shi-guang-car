package moe.ouom.neriplayer.core.startup.player

internal data class PlayerStartupAudioFocusPlan(
    val shouldUpdate: Boolean,
    val enabled: Boolean,
    val allowMixedPlayback: Boolean,
    val transportActive: Boolean,
    val reason: String,
    val skipReason: PlayerStartupAudioFocusSkipReason?
)

internal enum class PlayerStartupAudioFocusSkipReason {
    LifecycleNotResumed,
    PlayerNotInitialized
}

internal object PlayerStartupAudioFocusPlanner {
    const val APP_BOOTSTRAP_REASON = "app_bootstrap"

    fun planForegroundRefresh(
        lifecycleResumed: Boolean,
        playerInitialized: Boolean,
        reason: String,
        preemptAudioFocus: Boolean,
        allowMixedPlayback: Boolean,
        transportActive: Boolean
    ): PlayerStartupAudioFocusPlan {
        if (!lifecycleResumed) {
            return skipped(
                reason = reason,
                skipReason = PlayerStartupAudioFocusSkipReason.LifecycleNotResumed
            )
        }
        if (!playerInitialized) {
            return skipped(
                reason = reason,
                skipReason = PlayerStartupAudioFocusSkipReason.PlayerNotInitialized
            )
        }
        return foregroundPlan(
            preemptAudioFocus = preemptAudioFocus,
            allowMixedPlayback = allowMixedPlayback,
            transportActive = transportActive,
            reason = reason
        )
    }

    fun planBootstrap(
        preemptAudioFocus: Boolean,
        allowMixedPlayback: Boolean,
        transportActive: Boolean,
        reason: String
    ): PlayerStartupAudioFocusPlan {
        return foregroundPlan(
            preemptAudioFocus = preemptAudioFocus,
            allowMixedPlayback = allowMixedPlayback,
            transportActive = transportActive,
            reason = reason
        )
    }

    fun shouldReleaseWhenSettingsChangeInactive(
        preemptAudioFocus: Boolean,
        allowMixedPlayback: Boolean
    ): Boolean {
        return !preemptAudioFocus || allowMixedPlayback
    }

    private fun foregroundPlan(
        preemptAudioFocus: Boolean,
        allowMixedPlayback: Boolean,
        transportActive: Boolean,
        reason: String
    ): PlayerStartupAudioFocusPlan {
        return PlayerStartupAudioFocusPlan(
            shouldUpdate = true,
            enabled = preemptAudioFocus,
            allowMixedPlayback = allowMixedPlayback,
            transportActive = transportActive,
            reason = reason,
            skipReason = null
        )
    }

    private fun skipped(
        reason: String,
        skipReason: PlayerStartupAudioFocusSkipReason
    ): PlayerStartupAudioFocusPlan {
        return PlayerStartupAudioFocusPlan(
            shouldUpdate = false,
            enabled = false,
            allowMixedPlayback = true,
            transportActive = false,
            reason = reason,
            skipReason = skipReason
        )
    }

}
