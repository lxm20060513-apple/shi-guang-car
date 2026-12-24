package moe.ouom.neriplayer.core.player.engine.datasource

/*
 * NeriPlayer - A unified Android player for streaming music and videos from multiple online platforms.
 * Copyright (C) 2025-2025 NeriPlayer developers
 * https://github.com/cwuom/NeriPlayer
 *
 * This software is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 3 of the License, or
 * (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this software.
 * If not, see <https://www.gnu.org/licenses/>.
 *
 * File: moe.ouom.neriplayer.core.player/ConditionalHttpDataSourceFactory
 * Created: 2025/8/15
 */

import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import moe.ouom.neriplayer.platform.bilibili.auth.BiliCookieRepository
import moe.ouom.neriplayer.platform.bilibili.api.stream.isBiliStreamHost
import moe.ouom.neriplayer.platform.bilibili.api.stream.isBiliStreamUrl

internal fun removeExplicitRangeHeader(headers: Map<String, String>): Map<String, String> {
    return LinkedHashMap<String, String>().apply {
        headers.forEach { (name, value) ->
            if (!name.equals("Range", ignoreCase = true)) {
                put(name, value)
            }
        }
    }
}

/**
 * 自定义的 HttpDataSource.Factory:
 * - 按 host/路径动态注入请求头 (B 站拉流)
 * - 监听鉴权仓库变化, 实时刷新注入的 Cookie 字符串
 */
@UnstableApi
class ConditionalHttpDataSourceFactory(
    private val baseFactory: HttpDataSource.Factory,
    private val cookieRepo: BiliCookieRepository
) : HttpDataSource.Factory {

    companion object {
        private const val BILI_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/124.0.0.0 Safari/537.36"
    }

    @Volatile
    private var latestCookieHeader: String = ""

    /**
     * 当前正在播放的流上下文。
     *
     * Media3 的 MediaItem 不能携带 HTTP 请求头（1.10.1 只有 DRM 用的
     * setDrmLicenseRequestHeaders），所以音乐平台的 Referer 与音源脚本返回的
     * 请求头只能在这一层注入。
     *
     * 播放器是单流串行的，播放新曲时覆盖这份上下文即可。
     */
    @Volatile
    var currentStreamContext: PlatformStreamContext = PlatformStreamContext.NONE

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    init {
        scope.launch {
            cookieRepo.cookieFlow.collect { cookies ->
                latestCookieHeader = cookies.entries.joinToString("; ") { "${it.key}=${it.value}" }
            }
        }
    }

    override fun createDataSource(): HttpDataSource {
        val dataSource = ServerAwareHttpDataSource(ResumableChunkedHttpDataSource(
            upstreamFactory = baseFactory,
            transformDataSpec = { dataSpec ->
                when {
                    shouldInjectBiliHeaders(dataSpec.uri) -> {
                        val headers = buildBiliHeaders(
                            dataSpec.httpRequestHeaders,
                            allowCookies = dataSpec.uri.scheme.equals("https", ignoreCase = true)
                        )
                        dataSpec.buildUpon()
                            .setHttpRequestHeaders(headers)
                            .build()
                    }
                    shouldInjectMusicStreamHeaders(dataSpec.uri) -> {
                        val headers = PlatformStreamHeaders.buildMusicStreamHeaders(
                            uri = dataSpec.uri,
                            original = dataSpec.httpRequestHeaders,
                            scriptHeaders = currentStreamContext.headersFor(dataSpec.uri)
                        )
                        dataSpec.buildUpon()
                            .setHttpRequestHeaders(headers)
                            .build()
                    }
                    else -> dataSpec
                }
            }
        ))
        return dataSource
    }

    override fun setDefaultRequestProperties(defaultRequestProperties: Map<String, String>): HttpDataSource.Factory {
        baseFactory.setDefaultRequestProperties(defaultRequestProperties)
        return this
    }

    /** Server prefetch keeps the same resource/auth adapters with individually cancellable calls. */
    internal fun forServerPrefetch(calls: okhttp3.Call.Factory): ConditionalHttpDataSourceFactory =
        ConditionalHttpDataSourceFactory(androidx.media3.datasource.okhttp.OkHttpDataSource.Factory(calls),
            cookieRepo)

    fun close() {
        scope.cancel()
    }

    /**
     * 是否需要为该 URI 注入 B 站拉流所需的请求头
     */
    private fun shouldInjectBiliHeaders(uri: Uri): Boolean {
        return (uri.scheme.equals("https", ignoreCase = true) || uri.scheme.equals("http", ignoreCase = true)) &&
            (isBiliStreamHost(uri.host.orEmpty()) || isBiliStreamUrl(uri.toString()))
    }


    /**
     * 是否需要为该 URI 注入音乐平台拉流所需的请求头
     *
     * 只在 URL 能识别出平台时才注入，避免给本地文件、第三方探测请求
     * 之类无关地址加上 Referer。
     */
    private fun shouldInjectMusicStreamHeaders(uri: Uri): Boolean {
        if (PlatformStreamHeaders.isKuwoCarPreviewHost(uri)) return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false
        return PlatformStreamHeaders.refererFor(uri.toString()) != null
    }

    /**
     * 基于原始请求头构建 B 站拉流所需的头部 (Referer/UA/Cookie)
     */
    private fun buildBiliHeaders(original: Map<String, String>, allowCookies: Boolean): Map<String, String> {
        val newHeaders = LinkedHashMap<String, String>(original)
        newHeaders["Referer"] = "https://www.bilibili.com"
        newHeaders["User-Agent"] = BILI_USER_AGENT
        if (!allowCookies) {
            newHeaders.keys.removeAll { it.equals("Cookie", ignoreCase = true) }
        } else if (latestCookieHeader.isNotBlank()) {
            newHeaders["Cookie"] = latestCookieHeader
        }
        return newHeaders
    }


}
