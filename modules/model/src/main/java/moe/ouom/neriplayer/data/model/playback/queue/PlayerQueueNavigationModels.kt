package moe.ouom.neriplayer.data.model.playback.queue

data class QueueNavigationStep(
    val index: Int,
    val reshuffleAtWrap: Boolean = false,
)

enum class QueueTrackCompletion {
    REPLAY_CURRENT,
    ADVANCE,
    WRAP,
    STOP,
}
