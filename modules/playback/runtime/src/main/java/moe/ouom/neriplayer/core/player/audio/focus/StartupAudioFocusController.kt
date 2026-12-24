package moe.ouom.neriplayer.core.player.audio.focus

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import moe.ouom.neriplayer.common.logging.NPLogger

object StartupAudioFocusController {
    private const val TAG = "NERI-StartupFocus"
    private val lock = Any()
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var hasFocus = false
    private var requestedFocusGain = 0
    private var focusLeaseGeneration = 0L

    fun updateForForeground(
        context: Context,
        enabled: Boolean,
        allowMixedPlayback: Boolean,
        transportActive: Boolean,
        reason: String
    ) {
        if (enabled && !allowMixedPlayback && !transportActive) {
            if (!canPreemptAudioFocus(context)) {
                release("preempt_unavailable:$reason")
                return
            }
            request(
                context = context,
                reason = reason,
                focusGain = AudioManager.AUDIOFOCUS_GAIN
            )
        } else {
            release("focus_not_owned:$reason:transport=$transportActive")
        }
    }

    fun release(reason: String) {
        releaseInternal(reason)
    }

    fun forceRelease(reason: String) {
        release(reason)
    }

    private fun canPreemptAudioFocus(context: Context): Boolean {
        return try {
            val manager = context.applicationContext
                .getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            !manager.isMusicActive && manager.activePlaybackConfigurations.isEmpty()
        } catch (error: Exception) {
            NPLogger.w(TAG, "Skipping preempt audio focus because playback state is unavailable", error)
            false
        }
    }

    private fun request(
        context: Context,
        reason: String,
        focusGain: Int
    ): Boolean {
        val matchingLeaseExists = synchronized(lock) {
            focusRequest != null &&
                hasFocus &&
                requestedFocusGain == focusGain
        }
        if (matchingLeaseExists) return true
        releaseInternal("replace_focus:$reason")
        val manager = context.applicationContext
            .getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val lease = synchronized(lock) {
            requestedFocusGain = focusGain
            focusLeaseGeneration += 1L
            val generation = focusLeaseGeneration
            val request = buildFocusRequest(
                generation = generation,
                focusGain = focusGain
            )
            audioManager = manager
            focusRequest = request
            generation to request
        }
        val (generation, request) = lease
        val result = manager.requestAudioFocus(request)
        val granted = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        val stillCurrent = synchronized(lock) {
            if (focusLeaseGeneration != generation || focusRequest !== request) {
                false
            } else {
                hasFocus = granted
                if (!granted) {
                    audioManager = null
                    focusRequest = null
                    requestedFocusGain = 0
                }
                true
            }
        }
        if (!stillCurrent && granted) {
            runCatching { manager.abandonAudioFocusRequest(request) }
        }
        NPLogger.d(TAG, "request reason=$reason result=$result owned=${isFocused()}")
        return stillCurrent && granted
    }

    private fun releaseInternal(reason: String) {
        val lease = synchronized(lock) {
            focusLeaseGeneration += 1L
            hasFocus = false
            requestedFocusGain = 0
            val manager = audioManager
            val request = focusRequest
            audioManager = null
            focusRequest = null
            if (manager != null && request != null) manager to request else null
        }
        val result = lease?.let { (manager, request) ->
            runCatching { manager.abandonAudioFocusRequest(request) }
                .onFailure { error ->
                    NPLogger.w(TAG, "release failed reason=$reason", error)
                }
                .getOrNull()
        }
        NPLogger.d(TAG, "release reason=$reason result=${result ?: "not_owned"}")
    }

    private fun buildFocusRequest(
        generation: Long,
        focusGain: Int
    ): AudioFocusRequest {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val listener = AudioManager.OnAudioFocusChangeListener listener@{ change ->
            val focusOwned = synchronized(lock) {
                if (focusLeaseGeneration != generation || focusRequest == null) {
                    return@listener
                }
                hasFocus = change == AudioManager.AUDIOFOCUS_GAIN
                hasFocus
            }
            NPLogger.d(TAG, "focus change=$change owned=$focusOwned generation=$generation")
        }
        return AudioFocusRequest.Builder(focusGain)
            .setAudioAttributes(attributes)
            .setAcceptsDelayedFocusGain(false)
            .setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener(
                listener,
                Handler(Looper.getMainLooper())
            )
            .build()
    }

    private fun isFocused(): Boolean = synchronized(lock) { hasFocus }
}
