package moe.ouom.neriplayer.navigation

import android.net.Uri
import moe.ouom.neriplayer.data.model.SongItem
import moe.ouom.neriplayer.ui.viewmodel.tab.rankExploreSongSearchResults

/**
 * 灵动智擎（RingCard）语音点播（2026-12-24）。
 *
 * 深链：`timbre://voice?action=play&q=稻香` → 打开探索页搜这首歌并自动播放最匹配的一条；
 * `action=search` 只把搜索词填进探索页（不自动播）。
 */
data class VoicePlayRequest(
    val token: Long,
    val query: String,
    val autoPlay: Boolean = true
)

const val VOICE_PLAY_SCHEME = "timbre"
const val VOICE_PLAY_HOST = "voice"

/** 是否是灵动智擎语音点播深链（`timbre://voice...`）。 */
fun matchesVoicePlayUri(uri: Uri?): Boolean {
    if (uri == null) return false
    return uri.scheme.equals(VOICE_PLAY_SCHEME, ignoreCase = true) &&
        uri.host.equals(VOICE_PLAY_HOST, ignoreCase = true)
}

/** 解析语音点播深链；搜索词为空或不是语音深链时返回 null。 */
fun parseVoicePlayUri(uri: Uri?): VoicePlayRequest? {
    if (!matchesVoicePlayUri(uri)) return null
    val query = (
        uri?.getQueryParameter("q")
            ?: uri?.getQueryParameter("query")
            ?: uri?.getQueryParameter("keyword")
        ).orEmpty().trim()
    if (query.isEmpty()) return null
    val action = uri?.getQueryParameter("action").orEmpty().trim().lowercase()
    return VoicePlayRequest(
        token = 0L,
        query = query,
        autoPlay = action != "search"
    )
}

/** 语音点播选歌：按搜索词排序后取最匹配的一条。纯函数。 */
fun pickVoicePlaySong(query: String, songs: List<SongItem>): SongItem? {
    if (query.isBlank() || songs.isEmpty()) return null
    return rankExploreSongSearchResults(query, songs).firstOrNull()
}
