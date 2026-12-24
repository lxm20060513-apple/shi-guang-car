package moe.ouom.neriplayer.core.player.audio.route

import android.media.AudioDeviceInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class AudioDeviceRoutePolicyTest {
    private val playing = AudioDeviceRouteSnapshot(
        initialized = true,
        isPlaying = true,
        playWhenReady = true,
        resumeRequested = true,
        stopOnBluetoothDisconnect = true
    )

    @Test
    fun `immediate wired loss requires active system playback and a speaker destination`() {
        val wired = AudioDeviceInfo.TYPE_WIRED_HEADPHONES
        val usb = AudioDeviceInfo.TYPE_USB_DEVICE
        val speaker = AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        assertTrue(pausesForImmediateOutputDisconnect(playing, wired, speaker))
        assertTrue(pausesForImmediateOutputDisconnect(playing, wired, null))
        assertFalse(pausesForImmediateOutputDisconnect(playing, null, speaker))
        assertFalse(pausesForImmediateOutputDisconnect(playing, speaker, null))
        assertFalse(pausesForImmediateOutputDisconnect(
            playing.copy(isPlaying = false, playWhenReady = false, resumeRequested = false), wired, speaker
        ))
        assertFalse(pausesForImmediateOutputDisconnect(playing, wired, usb))
    }

    @Test
    fun `Bluetooth confirmation only applies to an active disconnect`() {
        val bluetooth = AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
        val speaker = AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        assertTrue(pausesForBluetoothDisconnect(playing, bluetooth, speaker))
        assertTrue(pausesForBluetoothDisconnect(playing, bluetooth, null))
        assertFalse(pausesForBluetoothDisconnect(playing.copy(stopOnBluetoothDisconnect = false), bluetooth, speaker))
        assertFalse(pausesForBluetoothDisconnect(
            playing.copy(isPlaying = false, playWhenReady = false, resumeRequested = false), bluetooth, speaker
        ))
        assertFalse(pausesForBluetoothDisconnect(playing, null, speaker))
        assertFalse(pausesForBluetoothDisconnect(playing, speaker, null))
        assertFalse(pausesForBluetoothDisconnect(playing, bluetooth, bluetooth))
    }

    @Test
    fun `disconnect protection remains active while buffering or resolving the next track`() {
        val speaker = AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        val buffering = playing.copy(isPlaying = false, resumeRequested = false)
        val resolving = playing.copy(isPlaying = false, playWhenReady = false)

        for (state in listOf(buffering, resolving)) {
            assertTrue(pausesForImmediateOutputDisconnect(state, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, speaker))
            assertTrue(pausesForBluetoothDisconnect(state, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, speaker))
        }
    }

    @Test
    fun `output selection prefers Bluetooth then wired`() {
        val usb = output(AudioDeviceInfo.TYPE_USB_DEVICE)
        val bluetooth = output(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
        val wired = output(AudioDeviceInfo.TYPE_WIRED_HEADPHONES)
        val speaker = output(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)
        val devices = arrayOf(speaker, wired, bluetooth, usb)
        assertEquals(bluetooth, preferredOutputDevice(devices))
        assertEquals(wired, preferredOutputDevice(arrayOf(speaker, wired, usb)))
        assertNull(preferredOutputDevice(arrayOf(speaker)))
        assertNull(preferredOutputDevice(emptyArray()))
    }

    private fun output(type: Int): AudioDeviceInfo = mock(AudioDeviceInfo::class.java).also {
        `when`(it.type).thenReturn(type)
    }
}
