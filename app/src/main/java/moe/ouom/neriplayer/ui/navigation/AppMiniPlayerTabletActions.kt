package moe.ouom.neriplayer.ui.navigation

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import moe.ouom.neriplayer.core.player.PlayerManager
import moe.ouom.neriplayer.data.identity.stableKey
import moe.ouom.neriplayer.ui.component.overlay.DensityScaledModalBottomSheet
import moe.ouom.neriplayer.ui.component.playback.MiniPlayerTabletControls
import moe.ouom.neriplayer.ui.screen.nowplaying.NowPlayingQueueSheet
import moe.ouom.neriplayer.ui.screen.nowplaying.VolumeControlSheetContent

private enum class MiniPlayerSheet { Volume, Queue }

// 进度每秒多次更新，隐藏时停止上游收集，避免播放页打开期间持续重组底层迷你播放器
@OptIn(ExperimentalCoroutinesApi::class)
@Composable
internal fun playbackPositionWhileVisible(visible: Boolean, positionFlow: StateFlow<Long>): Long {
    val visibleState = rememberUpdatedState(visible)
    val gatedPosition = remember(positionFlow) {
        snapshotFlow { visibleState.value }.flatMapLatest { shown -> if (shown) positionFlow else emptyFlow() }
    }
    val initialPosition = remember(positionFlow) { positionFlow.value }
    return gatedPosition.collectAsStateWithLifecycle(initialValue = initialPosition).value
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberMiniPlayerTabletActions(
    visible: Boolean,
    offlineMode: Boolean,
    onOpenCurrentPlaybackSource: (() -> Unit)?
): MiniPlayerTabletControls {
    val position = playbackPositionWhileVisible(visible, PlayerManager.playbackPositionFlow)
    val duration by PlayerManager.playbackDurationFlow.collectAsStateWithLifecycle()
    val currentSong by PlayerManager.currentSongFlow.collectAsStateWithLifecycle()
    val shuffle by PlayerManager.shuffleModeFlow.collectAsStateWithLifecycle()
    val repeatMode by PlayerManager.repeatModeFlow.collectAsStateWithLifecycle()
    val seekEnabled = true
    var sheet by remember { mutableStateOf<MiniPlayerSheet?>(null) }
    LaunchedEffect(visible) {
        if (!visible) sheet = null
    }
    if (visible) {
        when (sheet) {
            MiniPlayerSheet.Volume -> DensityScaledModalBottomSheet(
                onDismissRequest = { sheet = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                sheetGesturesEnabled = false
            ) { VolumeControlSheetContent() }
            MiniPlayerSheet.Queue -> MiniPlayerQueueSheet(
                seekEnabled = seekEnabled,
                offlineMode = offlineMode,
                onDismissRequest = { sheet = null },
                onOpenCurrentPlaybackSource = onOpenCurrentPlaybackSource
            )
            null -> Unit
        }
    }
    val trackKey = currentSong?.stableKey()
    return MiniPlayerTabletControls(
        trackKey = trackKey,
        positionMs = position,
        durationMs = duration,
        seekEnabled = seekEnabled,
        shuffleEnabled = shuffle,
        repeatMode = repeatMode,
        onSeek = { target ->
            // 拖动中切歌时不把上一首的进度写到新歌曲
            if (trackKey != null && PlayerManager.currentSongFlow.value?.stableKey() == trackKey) {
                PlayerManager.seekTo(target)
            }
        },
        onShuffle = { PlayerManager.setShuffle(!PlayerManager.shuffleModeFlow.value) },
        onRepeat = { PlayerManager.cycleRepeatMode() },
        onVolume = { sheet = MiniPlayerSheet.Volume },
        onQueue = { sheet = MiniPlayerSheet.Queue }
    )
}

@Composable
private fun MiniPlayerQueueSheet(
    seekEnabled: Boolean,
    offlineMode: Boolean,
    onDismissRequest: () -> Unit,
    onOpenCurrentPlaybackSource: (() -> Unit)?
) {
    val queue by PlayerManager.currentQueueFlow.collectAsStateWithLifecycle()
    val currentSong by PlayerManager.currentSongFlow.collectAsStateWithLifecycle()
    val shuffle by PlayerManager.shuffleModeFlow.collectAsStateWithLifecycle()
    val revision by PlayerManager.currentQueueDisplayRevisionFlow.collectAsStateWithLifecycle()
    val snapshot = remember(queue, currentSong, shuffle, revision) {
        PlayerManager.currentQueueDisplaySnapshot()
    }
    NowPlayingQueueSheet(
        displayedQueueItems = snapshot.items,
        currentIndexInDisplay = snapshot.currentDisplayIndex,
        offlineMode = offlineMode,
        allowQueueReorder = seekEnabled,
        onDismissRequest = onDismissRequest,
        onOpenCurrentPlaybackSource = onOpenCurrentPlaybackSource
    )
}
