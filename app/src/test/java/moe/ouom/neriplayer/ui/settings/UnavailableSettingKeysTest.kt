package moe.ouom.neriplayer.ui.settings

import org.junit.Assert.assertTrue
import org.junit.Test

class UnavailableSettingKeysTest {
    @Test
    fun retiredPhoneOnlyKeysAreUnavailable() {
        assertTrue("status_bar_lyrics_enabled" in unavailableSettingKeys)
        assertTrue("lyricon_enabled" in unavailableSettingKeys)
        assertTrue("floating_lyrics_enabled" in unavailableSettingKeys)
        assertTrue("haptic_feedback_enabled" in unavailableSettingKeys)
    }
}
