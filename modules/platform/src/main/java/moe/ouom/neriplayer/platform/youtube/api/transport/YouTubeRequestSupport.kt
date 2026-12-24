package moe.ouom.neriplayer.platform.youtube.api.transport

/*
 * 车机版已移除 YouTube Music 功能。此文件仅保留旧数据容错所需的纯字符串工具：
 * 旧歌单/队列/同步/下载记录里 YouTube 歌曲的 mediaUri 识别与稳定 ID，
 * 以及 googlevideo 等 host 判断（供缓存/下载策略识别旧链接）。
 * 登录、取流、请求头构建等实现已全部删除。
 */

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import moe.ouom.neriplayer.network.security.matchesRootDomain

const val YOUTUBE_MUSIC_MEDIA_URI_SCHEME: String = "ytmusic"
private const val YOUTUBE_MUSIC_MEDIA_URI_HOST: String = "video"
private const val YOUTUBE_ROOT_DOMAIN: String = "youtube.com"
private const val YOUTUBE_SHORT_DOMAIN: String = "youtu.be"
private const val YOUTUBE_GOOGLEVIDEO_ROOT_DOMAIN: String = "googlevideo.com"
private const val YOUTUBE_INNERTUBE_HOST: String = "youtubei.googleapis.com"

fun normalizeYouTubeHost(host: String?): String {
    return host
        ?.trim()
        ?.trimEnd('.')
        ?.lowercase(Locale.US)
        .orEmpty()
}

fun isYouTubeMusicHost(host: String?): Boolean {
    return normalizeYouTubeHost(host) == "music.youtube.com"
}

fun isYouTubePageHost(host: String?): Boolean {
    val normalizedHost = normalizeYouTubeHost(host)
    return normalizedHost == YOUTUBE_SHORT_DOMAIN ||
        normalizedHost.isExactOrSubdomainOf(YOUTUBE_ROOT_DOMAIN)
}

fun isYouTubeGoogleVideoHost(host: String?): Boolean {
    return normalizeYouTubeHost(host).isExactOrSubdomainOf(YOUTUBE_GOOGLEVIDEO_ROOT_DOMAIN)
}

fun isYouTubeInnertubeHost(host: String?): Boolean {
    return normalizeYouTubeHost(host) == YOUTUBE_INNERTUBE_HOST
}

fun isTrustedYouTubeHost(host: String?): Boolean {
    return isYouTubePageHost(host) ||
        isYouTubeGoogleVideoHost(host) ||
        isYouTubeInnertubeHost(host)
}

fun buildYouTubeMusicMediaUri(videoId: String, playlistId: String? = null): String {
    val encodedVideoId = videoId.urlEncode()
    return buildString {
        append("$YOUTUBE_MUSIC_MEDIA_URI_SCHEME://$YOUTUBE_MUSIC_MEDIA_URI_HOST/")
        append(encodedVideoId)
        if (!playlistId.isNullOrBlank()) {
            append("?playlistId=")
            append(playlistId.urlEncode())
        }
    }
}

fun extractYouTubeMusicVideoId(mediaUri: String?): String? {
    if (mediaUri.isNullOrBlank()) {
        return null
    }

    return runCatching {
        when {
            mediaUri.startsWith("$YOUTUBE_MUSIC_MEDIA_URI_SCHEME://$YOUTUBE_MUSIC_MEDIA_URI_HOST/") -> {
                mediaUri
                    .removePrefix("$YOUTUBE_MUSIC_MEDIA_URI_SCHEME://$YOUTUBE_MUSIC_MEDIA_URI_HOST/")
                    .substringBefore('?')
                    .substringBefore('#')
                    .urlDecode()
                    .takeIf { it.isNotBlank() }
            }
            else -> {
                val uri = URI(mediaUri)
                val host = uri.host?.lowercase(Locale.US)
                when {
                    host == YOUTUBE_SHORT_DOMAIN -> {
                        uri.path
                            ?.trim('/')
                            ?.takeIf { it.isNotBlank() }
                    }
                    isYouTubePageHost(host) -> {
                        parseQueryParameters(uri.rawQuery)["v"]?.takeIf { it.isNotBlank() }
                    }
                    else -> null
                }
            }
        }
    }.getOrNull()
}

fun youtubeMusicThumbnailUrl(videoId: String): String {
    return "https://i.ytimg.com/vi/${videoId.trim()}/hqdefault.jpg"
}

fun stableYouTubeMusicId(value: String): Long {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .take(8)
        .toByteArray()
    var result = 0L
    digest.forEach { byte ->
        result = (result shl 8) or (byte.toLong() and 0xff)
    }
    return if (result == 0L) 1L else result
}

private fun parseQueryParameters(rawQuery: String?): Map<String, String> {
    if (rawQuery.isNullOrBlank()) {
        return emptyMap()
    }

    return rawQuery
        .split('&')
        .mapNotNull { segment ->
            val key = segment.substringBefore('=').urlDecode()
            if (key.isBlank()) {
                null
            } else {
                val value = segment.substringAfter('=', "").urlDecode()
                key to value
            }
        }
        .toMap()
}

private fun String.isExactOrSubdomainOf(rootDomain: String): Boolean {
    return matchesRootDomain(rootDomain)
}

private fun String.urlEncode(): String = URLEncoder.encode(this, Charsets.UTF_8.name())

private fun String.urlDecode(): String = URLDecoder.decode(this, Charsets.UTF_8.name())
