package moe.ouom.neriplayer.core.player.lyrics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerManagerExternalBluetoothLyricsTest {
    @Test
    fun externalTranslatedLyricsFollowBluetoothTranslationSwitch() {
        assertTrue(
            shouldProvideExternalTranslatedLyricLine(
                externalBluetoothTranslationEnabled = true,
            )
        )
        assertFalse(
            shouldProvideExternalTranslatedLyricLine(
                externalBluetoothTranslationEnabled = false,
            )
        )
    }
}
