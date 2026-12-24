@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package moe.ouom.neriplayer.core.player.engine.datasource

import android.net.Uri
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import moe.ouom.neriplayer.platform.bilibili.auth.BiliCookieRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class ConditionalHttpRequestHeaderInjectionTest {

    private val cookieRepo = mock(BiliCookieRepository::class.java).also {
        `when`(it.cookieFlow).thenReturn(MutableStateFlow(emptyMap()))
    }

    private val server = ScriptedHttpServer { spec ->
        ScriptedHttpResponse(
            code = 206,
            headers = mapOf(
                "Content-Range" to listOf("bytes ${spec.position}-${spec.position + 3}/4")
            ),
            body = ByteArray(4) { it.toByte() }
        )
    }
    private val factories = mutableListOf<ConditionalHttpDataSourceFactory>()

    @After
    fun closeFactories() {
        factories.forEach(ConditionalHttpDataSourceFactory::close)
    }

    @Test
    fun `bilibili stream hosts get the web referer and user agent`() {
        val sent = headersSentFor(
            mockHttpUri("https://upos-sz-mirrorcos.bilivideo.com/upgcxcode/42/audio.m4s?e=1"),
            linkedMapOf("Accept" to "*/*", "Referer" to "https://example.com")
        )

        assertEquals(
            mapOf(
                "Accept" to "*/*",
                "Referer" to "https://www.bilibili.com",
                "User-Agent" to BILI_WEB_USER_AGENT
            ),
            sent
        )
    }

    @Test
    fun `trusted http streams get public headers and drop caller cookies`() {
        for (url in listOf(
            "http://cdn.bilivideo.com/audio.m4s",
            "http://cdn.bilivideo.cn/audio.m4s",
            "HTTP://b-demo.edge.mountaintoys.cn/audio.m4s"
        )) {
            val sent = headersSentFor(
                mockHttpUri(url),
                linkedMapOf(
                    "Accept" to "audio/*",
                    "Cookie" to "SESSDATA=old-session",
                    "cOoKiE" to "SESSDATA=another-session"
                )
            )

            assertFalse(url, sent.keys.any { it.equals("Cookie", ignoreCase = true) })
            assertEquals(url, "https://www.bilibili.com", sent["Referer"])
            assertEquals(url, BILI_WEB_USER_AGENT, sent["User-Agent"])
            assertEquals(url, "audio/*", sent["Accept"])
        }
    }

    @Test
    fun `bili cookies require trusted https while public headers allow trusted http`() = runBlocking {
        `when`(cookieRepo.cookieFlow).thenReturn(MutableStateFlow(mapOf("SESSDATA" to "synthetic-session")))
        val sourceFactory = factory()
        val trustedHttps = mockHttpUri("https://cdn.bilivideo.com/audio.m4s")
        withTimeout(5_000) {
            while (headersSentFor(trustedHttps, emptyMap(), sourceFactory)["Cookie"] != "SESSDATA=synthetic-session") {
                delay(1)
            }
        }

        for (url in listOf(
            "https://cdn.bilivideo.com/audio.m4s",
            "https://cdn.bilivideo.cn/audio.m4s",
            "https://b-demo.edge.mountaintoys.cn/audio.m4s"
        )) {
            val sent = headersSentFor(mockHttpUri(url), emptyMap(), sourceFactory)
            assertEquals(url, "SESSDATA=synthetic-session", sent["Cookie"])
            assertEquals(url, "https://www.bilibili.com", sent["Referer"])
            assertEquals(url, BILI_WEB_USER_AGENT, sent["User-Agent"])
        }
        for (url in listOf(
            "http://cdn.bilivideo.com/audio.m4s",
            "http://cdn.bilivideo.cn/audio.m4s",
            "http://b-demo.edge.mountaintoys.cn/audio.m4s"
        )) {
            val sent = headersSentFor(mockHttpUri(url), emptyMap(), sourceFactory)
            assertFalse(url, sent.keys.any { it.equals("Cookie", ignoreCase = true) })
            assertEquals(url, "https://www.bilibili.com", sent["Referer"])
            assertEquals(url, BILI_WEB_USER_AGENT, sent["User-Agent"])
        }
        for (url in listOf(
            "https://bilivideo.com.attacker.example/audio.m4s",
            "http://notbilivideo.com/audio.m4s",
            "https://library.example/audio.m4s",
            "ftp://cdn.bilivideo.com/audio.m4s",
            "custom://cdn.bilivideo.com/audio.m4s"
        )) {
            val original = mapOf("Accept" to "audio/*")
            assertEquals(url, original, headersSentFor(mockHttpUri(url), original, sourceFactory))
        }
    }

    @Test
    fun `bilibili stream urls are recognised even when the uri has no parsed host`() {
        for (scheme in listOf("https", "http")) {
            val hostless = mock(Uri::class.java).also {
                `when`(it.scheme).thenReturn(scheme)
                `when`(it.toString()).thenReturn("$scheme://cn-hk-eq-01-13.bilivideo.com/live/1.flv")
            }

            assertEquals(
                scheme,
                mapOf("Referer" to "https://www.bilibili.com", "User-Agent" to BILI_WEB_USER_AGENT),
                headersSentFor(hostless, emptyMap())
            )
        }
    }



    @Test
    fun `other hosts are forwarded with the caller headers only`() {
        val original = mapOf(
            "Accept" to "audio/*",
            "Referer" to "https://example.com/",
            "Cookie" to "custom-server-session=synthetic"
        )

        assertEquals(original, headersSentFor(mockHttpUri("https://cdn.example.com/a.mp3"), original))
        assertEquals(
            original,
            headersSentFor(mockHttpUri("https://redirector.googlevideo.com/generate_204"), original)
        )
    }

    private fun factory(): ConditionalHttpDataSourceFactory {
        return ConditionalHttpDataSourceFactory(server, cookieRepo)
            .also(factories::add)
    }

    private fun headersSentFor(
        uri: Uri,
        headers: Map<String, String>,
        sourceFactory: ConditionalHttpDataSourceFactory = factory()
    ): Map<String, String> {
        val source = sourceFactory.createDataSource()
        source.open(httpGet(uri, headers = headers))
        source.close()
        return server.requests.last().httpRequestHeaders
    }

    private companion object {
        const val BILI_WEB_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
            "AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Safari/537.36"
    }
}
