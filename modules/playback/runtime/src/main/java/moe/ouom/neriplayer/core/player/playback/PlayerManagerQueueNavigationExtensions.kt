@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package moe.ouom.neriplayer.core.player.playback

import moe.ouom.neriplayer.common.logging.NPLogger
import moe.ouom.neriplayer.core.player.PlayerManager
import moe.ouom.neriplayer.core.player.persistence.scheduleStatePersist
import moe.ouom.neriplayer.data.model.playback.PlaybackCommandSource
import moe.ouom.neriplayer.data.model.playback.queue.PlaybackFailureAdvanceAction
import moe.ouom.neriplayer.data.model.playback.queue.PlayerQueueSnapshot
import moe.ouom.neriplayer.data.model.playback.queue.QueueNavigationStep
import moe.ouom.neriplayer.data.model.playback.queue.QueueTrackCompletion
import moe.ouom.neriplayer.core.player.queue.policy.PlayerQueueNavigationOwner
import moe.ouom.neriplayer.core.player.queue.policy.failure.resolvePlaybackFailureAdvanceAction

internal fun PlayerManager.handleTrackEnded() {
    clearPendingSeekPosition()
    val finishedSong = _currentSongFlow.value
    val finishedDurationMs = PlayerQueueNavigationOwner.finishedDuration(
        song = finishedSong,
        reportedDurationMs = playbackDurationFlow.value,
    )
    persistLongFormPlaybackProgress(
        song = finishedSong,
        positionMs = finishedDurationMs,
        durationMs = finishedDurationMs
    )
    _playbackPositionMs.value = 0L
    val isLastInPlaylist = currentIndex >= currentPlaylist.lastIndex
    NPLogger.d(
        "NERI-PlayerManager",
        "handleTrackEnded: currentIndex=$currentIndex, queueSize=${currentPlaylist.size}, repeatMode=$repeatModeSetting, shuffle=${player.shuffleModeEnabled}, isLastInPlaylist=$isLastInPlaylist"
    )
    finishTrackEnd(isLastInPlaylist)
}

private fun PlayerManager.finishTrackEnd(isLastInPlaylist: Boolean) {
    finishLocalTrackEnd(isLastInPlaylist)
}

private fun PlayerManager.finishLocalTrackEnd(isLastInPlaylist: Boolean) {
    if (sleepTimerManager.shouldStopOnTrackEnd(isLastInPlaylist)) {
        pause()
        sleepTimerManager.cancel()
        return
    }
    dispatchTrackCompletion()
}

private fun PlayerManager.dispatchTrackCompletion() {
    val action = PlayerQueueNavigationOwner.trackCompletion(
        queueSize = currentPlaylist.size,
        currentIndex = currentIndex,
        repeatMode = repeatModeSetting,
    )
    if (action == QueueTrackCompletion.STOP) {
        stopPlaybackPreservingQueue()
        return
    }
    markAutoTrackAdvance()
    playAfterTrackCompletion(action)
}

private fun PlayerManager.playAfterTrackCompletion(action: QueueTrackCompletion) {
    if (action == QueueTrackCompletion.REPLAY_CURRENT) {
        playAtIndex(
            index = currentIndex,
            commandSource = activePlaybackCommandSource,
            allowRememberedLongFormPosition = false
        )
        return
    }
    nextImpl(
        force = PlayerQueueNavigationOwner.forceWrapAfterCompletion(action),
        commandSource = activePlaybackCommandSource,
        bypassLoudVolumeWarning = true
    )
}

internal fun PlayerManager.advanceAfterPlaybackFailure(
    source: String,
    commandSource: PlaybackCommandSource = activePlaybackCommandSource
) {
    clearPendingSeekPosition()
    persistCurrentLongFormPlaybackProgress()
    _playbackPositionMs.value = 0L

    val action = resolvePlaybackFailureAdvanceAction(
        currentIndex = currentIndex,
        playlistSize = currentPlaylist.size,
        repeatMode = repeatModeSetting
    )
    NPLogger.d(
        "NERI-PlayerManager",
        "advanceAfterPlaybackFailure: source=$source, action=$action, currentIndex=$currentIndex, queueSize=${currentPlaylist.size}, repeatMode=$repeatModeSetting, shuffle=${player.shuffleModeEnabled}"
    )

    dispatchFailureAdvance(action, commandSource)
}

private fun PlayerManager.dispatchFailureAdvance(
    action: PlaybackFailureAdvanceAction,
    commandSource: PlaybackCommandSource,
) {
    if (action == PlaybackFailureAdvanceAction.STOP) {
        stopPlaybackPreservingQueue(clearMediaUrl = true)
        return
    }
    markAutoTrackAdvance()
    nextImpl(
        force = PlayerQueueNavigationOwner.forceWrapAfterFailure(action),
        commandSource = commandSource,
        bypassLoudVolumeWarning = true,
    )
}

internal fun PlayerManager.publishShuffledCurrentSong(shuffledQueue: PlayerQueueSnapshot?) {
    if (shuffledQueue == null) return
    bumpCurrentQueueDisplayRevision()
    setCurrentSongForPlayback(shuffledQueue.playlist.getOrNull(shuffledQueue.currentIndex))
}

private fun PlayerManager.reshuffleCurrentQueueForRepeatAllCycle(): Boolean {
    if (!mayReshuffleCurrentQueueForRepeatAllCycle()) return false
    return performRepeatAllShuffle()
}

private fun PlayerManager.performRepeatAllShuffle(): Boolean {
    val shuffledQueue = updateCurrentQueue(bumpDisplayRevision = true) { snapshot ->
        PlayerQueueNavigationOwner.repeatAllShuffle(
            queue = snapshot,
        )
    } ?: return false
    NPLogger.d(
        "NERI-PlayerManager",
        "reshuffleCurrentQueueForRepeatAllCycle: queueSize=${shuffledQueue.playlist.size}, currentIndex=${shuffledQueue.currentIndex}"
    )
    return true
}

private fun PlayerManager.mayReshuffleCurrentQueueForRepeatAllCycle(): Boolean =
    PlayerQueueNavigationOwner.mayRepeatAllShuffle(
        shuffleEnabled = player.shuffleModeEnabled,
        repeatMode = repeatModeSetting,
    )

internal fun PlayerManager.nextImpl(
    force: Boolean = false,
    commandSource: PlaybackCommandSource = PlaybackCommandSource.LOCAL,
    bypassLoudVolumeWarning: Boolean = false,
    allowRememberedLongFormPosition: Boolean = false
) {
    ensureInitialized()
    if (!initialized) return
    requestNextTrack(force, commandSource, bypassLoudVolumeWarning, allowRememberedLongFormPosition)
}

private fun PlayerManager.requestNextTrack(
    force: Boolean,
    commandSource: PlaybackCommandSource,
    bypassLoudVolumeWarning: Boolean,
    allowRememberedLongFormPosition: Boolean,
) {
    val step = PlayerQueueNavigationOwner.nextStep(currentPlaylist.size, currentIndex, repeatModeSetting, force)
    confirmNextTrack(step, force, commandSource, bypassLoudVolumeWarning, allowRememberedLongFormPosition)
}

private fun PlayerManager.confirmNextTrack(
    step: QueueNavigationStep?,
    force: Boolean,
    commandSource: PlaybackCommandSource,
    bypassLoudVolumeWarning: Boolean,
    allowRememberedLongFormPosition: Boolean,
) {
    if (step == null) {
        NPLogger.d("NERI-Player", "Already at the end of the playlist.")
        return
    }
    confirmNextTrackVolume(step, force, commandSource, bypassLoudVolumeWarning, allowRememberedLongFormPosition)
}

private fun PlayerManager.confirmNextTrackVolume(
    step: QueueNavigationStep,
    force: Boolean,
    commandSource: PlaybackCommandSource,
    bypassLoudVolumeWarning: Boolean,
    allowRememberedLongFormPosition: Boolean,
) {
    logQueueNavigation("next", commandSource)
    applyNextTrack(step, force, commandSource, allowRememberedLongFormPosition)
}

private fun PlayerManager.applyNextTrack(
    step: QueueNavigationStep,
    force: Boolean,
    commandSource: PlaybackCommandSource,
    allowRememberedLongFormPosition: Boolean,
) {
    val useTransitionFade = queueNavigationTransitionFade()
    currentIndex = resolvedNextIndex(step)
    playAtIndex(
        currentIndex,
        useTrackTransitionFade = useTransitionFade,
        commandSource = commandSource,
        allowRememberedLongFormPosition = allowRememberedLongFormPosition
    )
    emitPlaybackCommand(
        type = "NEXT",
        source = commandSource,
        queue = currentPlaylist.toList(),
        currentIndex = currentIndex,
        positionMs = _playbackPositionMs.value,
        force = force
    )
}

private fun PlayerManager.resolvedNextIndex(step: QueueNavigationStep): Int =
    if (step.reshuffleAtWrap) reshuffledWrapIndex() else step.index

private fun PlayerManager.reshuffledWrapIndex(): Int =
    if (reshuffleCurrentQueueForRepeatAllCycle()) currentIndex else 0

internal fun PlayerManager.previousImpl(
    commandSource: PlaybackCommandSource = PlaybackCommandSource.LOCAL,
    bypassLoudVolumeWarning: Boolean = false
) {
    ensureInitialized()
    if (!initialized) return
    requestPreviousTrack(commandSource, bypassLoudVolumeWarning)
}

private fun PlayerManager.requestPreviousTrack(
    commandSource: PlaybackCommandSource,
    bypassLoudVolumeWarning: Boolean,
) {
    val targetIndex = PlayerQueueNavigationOwner.previousIndex(currentPlaylist.size, currentIndex, repeatModeSetting)
    confirmPreviousTrack(targetIndex, commandSource, bypassLoudVolumeWarning)
}

private fun PlayerManager.confirmPreviousTrack(
    targetIndex: Int?,
    commandSource: PlaybackCommandSource,
    bypassLoudVolumeWarning: Boolean,
) {
    if (targetIndex == null) {
        NPLogger.d("NERI-Player", "Already at the start of the playlist.")
        return
    }
    confirmPreviousTrackVolume(targetIndex, commandSource, bypassLoudVolumeWarning)
}

private fun PlayerManager.confirmPreviousTrackVolume(
    targetIndex: Int,
    commandSource: PlaybackCommandSource,
    bypassLoudVolumeWarning: Boolean,
) {
    logQueueNavigation("previous", commandSource)
    applyPreviousTrack(targetIndex, commandSource)
}

private fun PlayerManager.applyPreviousTrack(targetIndex: Int, commandSource: PlaybackCommandSource) {
    val useTransitionFade = queueNavigationTransitionFade()
    currentIndex = targetIndex
    playAtIndex(currentIndex, useTrackTransitionFade = useTransitionFade, commandSource = commandSource)
    emitPlaybackCommand(
        type = "PREVIOUS",
        source = commandSource,
        queue = currentPlaylist.toList(),
        currentIndex = currentIndex,
        positionMs = _playbackPositionMs.value
    )
}

private fun PlayerManager.queueNavigationTransitionFade(): Boolean =
    PlayerQueueNavigationOwner.shouldUseTransitionFade(
        fadeEnabled = playbackCrossfadeNextEnabled,
        isPlaying = player.isPlaying,
        playWhenReady = player.playWhenReady,
    )

private fun PlayerManager.logQueueNavigation(action: String, commandSource: PlaybackCommandSource) {
    NPLogger.d(
        "NERI-PlayerManager",
        "$action requested: source=$commandSource, isShuffle=${player.shuffleModeEnabled}, currentIndex=$currentIndex, queueSize=${currentPlaylist.size}, stack=[${debugStackHint()}]"
    )
}

internal fun PlayerManager.cycleRepeatModeImpl(
    commandSource: PlaybackCommandSource = PlaybackCommandSource.LOCAL
) {
    ensureInitialized()
    if (!initialized) return
    cycleRepeatModeIfAllowed(commandSource)
}

private fun PlayerManager.cycleRepeatModeIfAllowed(commandSource: PlaybackCommandSource) {
    val previousMode = repeatModeSetting
    val newMode = PlayerQueueNavigationOwner.nextRepeatMode(previousMode)
    repeatModeSetting = newMode
    syncExoRepeatMode()
    _repeatModeFlow.value = newMode
    NPLogger.d(
        "NERI-PlayerManager",
        "cycleRepeatMode: previousMode=$previousMode, newMode=$newMode, exoRepeatMode=${player.repeatMode}"
    )
    scheduleStatePersist()
    emitPlaybackCommand(
        type = "PLAYBACK_MODE",
        source = commandSource,
        repeatMode = newMode,
        shuffleEnabled = player.shuffleModeEnabled
    )
}

internal fun PlayerManager.setShuffleImpl(
    enabled: Boolean,
    commandSource: PlaybackCommandSource = PlaybackCommandSource.LOCAL
) {
    ensureInitialized()
    if (!initialized) return
    setShuffleIfAllowed(enabled, commandSource)
}

private fun PlayerManager.setShuffleIfAllowed(enabled: Boolean, commandSource: PlaybackCommandSource) {
    applyShuffleRequest(enabled, commandSource)
}

private fun PlayerManager.applyShuffleRequest(enabled: Boolean, commandSource: PlaybackCommandSource) {
    if (player.shuffleModeEnabled == enabled) {
        handleUnchangedShuffleMode(enabled)
        return
    }
    changeShuffleMode(enabled, commandSource)
}

private fun PlayerManager.handleUnchangedShuffleMode(enabled: Boolean) {
    if (!enabled) clearStaleShuffleRestoreSnapshot()
}

private fun PlayerManager.clearStaleShuffleRestoreSnapshot() {
    val hadRestoreSnapshot = queueStore.clearShuffleRestore()
    if (hadRestoreSnapshot) {
        statePersistenceWriter.invalidate()
        scheduleStatePersist()
    }
}

private fun PlayerManager.changeShuffleMode(enabled: Boolean, commandSource: PlaybackCommandSource) {
    NPLogger.d(
        "NERI-PlayerManager",
        "setShuffle: enabled=$enabled, currentIndex=$currentIndex, queueSize=${currentPlaylist.size}"
    )
    updateQueueShuffleMode(enabled, commandSource)
    player.shuffleModeEnabled = enabled
    scheduleStatePersist()
    emitPlaybackCommand(
        type = "PLAYBACK_MODE",
        source = commandSource,
        queue = currentPlaylist.toList(),
        currentIndex = currentIndex,
        repeatMode = repeatModeSetting,
        shuffleEnabled = enabled
    )
}

private fun PlayerManager.updateQueueShuffleMode(enabled: Boolean, commandSource: PlaybackCommandSource) {
    if (commandSource == PlaybackCommandSource.REMOTE_SYNC) {
        queueStore.setShuffleMode(enabled, clearRestore = true)
        return
    }
    publishShuffledCurrentSong(queueStore.setLocalShuffle(enabled, _currentSongFlow.value))
}
