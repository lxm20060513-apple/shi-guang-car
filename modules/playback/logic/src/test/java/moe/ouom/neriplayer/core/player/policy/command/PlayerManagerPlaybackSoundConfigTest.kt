package moe.ouom.neriplayer.core.player.policy.command

import moe.ouom.neriplayer.data.model.playback.PlaybackSoundConfig
import moe.ouom.neriplayer.data.model.playback.normalizePlaybackSpeed
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerManagerPlaybackSoundConfigTest {

    @Test
    fun `persisted playback config is normalized for the engine`() {
        val baseConfig = PlaybackSoundConfig(
            speed = 1.25f,
            pitch = 1.1f,
            volumeBalance = -0.4f,
            volumeNormalizationEnabled = true
        )

        val effectiveConfig = resolvePlaybackSoundConfigForEngine(baseConfig = baseConfig)

        assertEquals(normalizePlaybackSpeed(1.25f), effectiveConfig.speed, 0.0001f)
        assertEquals(baseConfig.pitch, effectiveConfig.pitch, 0.0001f)
        assertEquals(baseConfig.volumeBalance, effectiveConfig.volumeBalance, 0.0001f)
        assertEquals(baseConfig.volumeNormalizationEnabled, effectiveConfig.volumeNormalizationEnabled)
    }
}
