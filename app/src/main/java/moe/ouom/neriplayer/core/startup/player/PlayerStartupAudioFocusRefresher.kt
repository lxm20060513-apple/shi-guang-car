package moe.ouom.neriplayer.core.startup.player

import android.content.Context
import moe.ouom.neriplayer.core.player.PlayerManager
import moe.ouom.neriplayer.core.player.audio.focus.StartupAudioFocusController

internal class PlayerStartupAudioFocusRefresher(
    private val context: Context
) {
    fun refreshForeground(
        lifecycleResumed: Boolean,
        preemptAudioFocus: Boolean,
        allowMixedPlayback: Boolean,
        reason: String
    ) {
        val playerInitialized = if (lifecycleResumed) {
            PlayerManager.isPlayerInitialized()
        } else {
            false
        }
        val canReadPlayerRuntimeState = lifecycleResumed && playerInitialized
        val transportActive = if (canReadPlayerRuntimeState) {
            runCatching { PlayerManager.isTransportActive() }.getOrDefault(false)
        } else {
            false
        }
        val plan = PlayerStartupAudioFocusPlanner.planForegroundRefresh(
            lifecycleResumed = lifecycleResumed,
            playerInitialized = playerInitialized,
            reason = reason,
            preemptAudioFocus = preemptAudioFocus,
            allowMixedPlayback = allowMixedPlayback,
            transportActive = transportActive
        )
        apply(plan)
    }

    fun releaseForInactiveSettingsChange(
        preemptAudioFocus: Boolean,
        allowMixedPlayback: Boolean
    ): Boolean {
        if (
            !PlayerStartupAudioFocusPlanner.shouldReleaseWhenSettingsChangeInactive(
                preemptAudioFocus = preemptAudioFocus,
                allowMixedPlayback = allowMixedPlayback
            )
        ) {
            return false
        }
        release("settings_changed_inactive")
        return true
    }

    fun release(reason: String) {
        StartupAudioFocusController.release(reason)
    }

    private fun apply(plan: PlayerStartupAudioFocusPlan) {
        if (!plan.shouldUpdate) {
            return
        }
        StartupAudioFocusController.updateForForeground(
            context = context,
            enabled = plan.enabled,
            allowMixedPlayback = plan.allowMixedPlayback,
            transportActive = plan.transportActive,
            reason = plan.reason
        )
    }
}
