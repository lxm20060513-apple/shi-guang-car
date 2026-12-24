package moe.ouom.neriplayer.platform.youtube.config

import java.io.IOException

/**
 * 车机版已移除 YouTube Music 功能（入口/页面/登录/取流实现均已删除）。
 * 保留此门控桩仅为旧数据容错：任何残留的 YouTube 分支一律视为关闭，
 * 旧歌单/队列中的 YouTube 歌曲在播放时走失败/跳过路径，不会崩溃。
 */
object YouTubeFeatureGate {
    fun isEnabled(): Boolean = false

    @Suppress("UNUSED_PARAMETER")
    fun update(enabled: Boolean) {
        // 已移除功能，忽略旧设置值，恒为关闭
    }
}

class YouTubeFeatureDisabledException : IOException(
    "YouTube is removed in the car build"
)
