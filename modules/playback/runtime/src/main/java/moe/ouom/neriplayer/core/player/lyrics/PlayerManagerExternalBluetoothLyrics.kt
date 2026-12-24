package moe.ouom.neriplayer.core.player.lyrics

import moe.ouom.neriplayer.data.identity.sameIdentityAs
import moe.ouom.neriplayer.data.identity.stableKey

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import moe.ouom.neriplayer.common.logging.NPLogger
import moe.ouom.neriplayer.core.player.PlayerManager
import moe.ouom.neriplayer.core.player.audio.isBluetoothOutputType
import moe.ouom.neriplayer.core.player.metadata.ExternalBluetoothLyricPayload
import moe.ouom.neriplayer.core.player.metadata.findExternalBluetoothLyricLine
import moe.ouom.neriplayer.core.player.metadata.msUntilNextExternalLyricLine
import moe.ouom.neriplayer.core.player.metadata.findExternalTranslatedLyricLine
import moe.ouom.neriplayer.core.player.metadata.resolveExternalBluetoothLyricPayload
import moe.ouom.neriplayer.data.model.SongItem
import moe.ouom.neriplayer.core.player.policy.progress.PLAYBACK_PROGRESS_INTERACTIVE_UPDATE_INTERVAL_MS
import moe.ouom.neriplayer.core.player.policy.progress.resolveLyricBoundaryProgressIntervalMs
import moe.ouom.neriplayer.data.model.settings.lyrics.LyricSourcePreference
import moe.ouom.neriplayer.lyrics.offset.resolveEffectiveLyricOffsetMs
import moe.ouom.neriplayer.data.model.lyrics.LyricEntry
import moe.ouom.neriplayer.lyrics.parser.matchTranslationsToLineIndices

internal fun PlayerManager.syncExternalBluetoothLyrics(song: SongItem?): Unit = synchronized(this) {
    val currentSong = _currentSongFlow.value
    if (currentSong != null && !currentSong.sameIdentityAs(song)) return@synchronized
    val requestId = ++externalLyricRequestId
    externalTranslationRequestId++
    externalBluetoothLyricsLoadJob?.cancel()
    externalBluetoothLyricsLoadJob = null
    externalBluetoothTranslationLoadJob?.cancel()
    externalBluetoothTranslationLoadJob = null
    externalBluetoothLyrics = emptyList()
    externalBluetoothPreferredLyricSource = null
    externalTranslatedLyrics = emptyList()
    externalTranslationMatchesByIndex = emptyMap()
    externalBluetoothLyricsSongKey = song?.stableKey()
    clearExternalBluetoothLyricLine()

    if (!shouldProvideExternalLyricLine() || song == null) {
        return@synchronized
    }

    val songKey = song.stableKey()
    externalBluetoothLyricsLoadJob = ioScope.launch {
        val (loadedLyrics, preferredSource) = loadExternalLyrics(song)
        val lyrics = loadedLyrics.sortedBy { it.startTimeMs }
        currentCoroutineContext().ensureActive()

        synchronized(this@syncExternalBluetoothLyrics) {
            val currentSong = _currentSongFlow.value
            if (!shouldProvideExternalLyricLine() || currentSong?.sameIdentityAs(song) != true ||
                externalLyricRequestId != requestId
            ) return@launch

            externalBluetoothLyricsSongKey = songKey
            externalBluetoothLyrics = lyrics
            externalBluetoothPreferredLyricSource = preferredSource
            updateExternalBluetoothLyricLine(_playbackPositionMs.value)
            if (shouldProvideExternalTranslatedLyricLine()) {
                startExternalBluetoothTranslationLoad(song, songKey)
            }
        }
    }
}

internal fun PlayerManager.syncExternalTranslatedLyrics(song: SongItem?): Unit = synchronized(this) {
    val currentSong = _currentSongFlow.value
    if (currentSong != null && !currentSong.sameIdentityAs(song)) return@synchronized
    externalTranslationRequestId++
    externalBluetoothTranslationLoadJob?.cancel()
    externalBluetoothTranslationLoadJob = null
    if (!shouldProvideExternalTranslatedLyricLine()) {
        clearExternalTranslatedLyricLine()
        updateExternalBluetoothLyricLine(_playbackPositionMs.value)
        return@synchronized
    }
    if (!shouldProvideExternalLyricLine() || song == null) {
        clearExternalBluetoothLyricLine()
        return@synchronized
    }

    val songKey = song.stableKey()
    if (externalBluetoothLyricsSongKey != songKey || externalBluetoothLyrics.isEmpty()) {
        syncExternalBluetoothLyrics(song)
        return@synchronized
    }

    startExternalBluetoothTranslationLoad(song, songKey)
}

private fun PlayerManager.startExternalBluetoothTranslationLoad(
    song: SongItem,
    songKey: String
) {
    externalBluetoothTranslationLoadJob?.cancel()
    val translationRequestId = ++externalTranslationRequestId
    val lyricRequestId = externalLyricRequestId
    val skipPreferredSource = externalBluetoothPreferredLyricSource == null
    externalBluetoothTranslationLoadJob = ioScope.launch {
        val translatedLyrics = loadExternalTranslatedLyrics(
            song,
            skipPreferredSource = skipPreferredSource
        )
            .sortedBy { it.startTimeMs }
        currentCoroutineContext().ensureActive()

        synchronized(this@startExternalBluetoothTranslationLoad) {
            val currentSong = _currentSongFlow.value
            if (
                !shouldProvideExternalTranslatedLyricLine() ||
                currentSong?.sameIdentityAs(song) != true ||
                externalBluetoothLyricsSongKey != songKey ||
                externalTranslationRequestId != translationRequestId ||
                externalLyricRequestId != lyricRequestId
            ) return@launch

            externalTranslatedLyrics = translatedLyrics
            externalTranslationMatchesByIndex = matchTranslationsToLineIndices(
                lines = externalBluetoothLyrics,
                translations = translatedLyrics.filter { it.text.isNotBlank() }
            )
            updateExternalBluetoothLyricLine(_playbackPositionMs.value)
        }
    }
}

private suspend fun PlayerManager.loadExternalLyrics(
    song: SongItem
): Pair<List<LyricEntry>, LyricSourcePreference?> {
    return try {
        val preferred = getPreferredLyricSourceResult(song, defaultLyricSource)
        (preferred?.lyrics ?: getLyrics(song, skipPreferredSource = true)) to preferred?.source
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Throwable) {
        NPLogger.w(
            "NERI-PlayerManager",
            "external lyrics load failed: song=${song.name}/${song.id}",
            error
        )
        emptyList<LyricEntry>() to null
    }
}

private suspend fun PlayerManager.loadExternalTranslatedLyrics(
    song: SongItem,
    skipPreferredSource: Boolean
): List<LyricEntry> {
    return try {
        getTranslatedLyrics(song, skipPreferredSource)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Throwable) {
        NPLogger.w(
            "NERI-PlayerManager",
            "external translated lyrics load failed: song=${song.name}/${song.id}",
            error
        )
        emptyList()
    }
}

private fun PlayerManager.externalLyricOffsetMs(song: SongItem): Long = resolveEffectiveLyricOffsetMs(
    lyricSource = song.matchedLyricSource,
    cloudMusicDefaultOffsetMs = cloudMusicLyricDefaultOffsetMs,
    qqMusicDefaultOffsetMs = qqMusicLyricDefaultOffsetMs,
    userLyricOffsetMs = song.userLyricOffsetMs,
    kugouDefaultOffsetMs = kugouLyricDefaultOffsetMs,
    lrclibDefaultOffsetMs = lrclibLyricDefaultOffsetMs,
    amllTtmlDefaultOffsetMs = amllTtmlLyricDefaultOffsetMs,
    preferredLyricSource = externalBluetoothPreferredLyricSource,
    biliCcSubtitleDefaultOffsetMs = biliCcSubtitleLyricDefaultOffsetMs,
    isBiliCcSubtitleLyrics = isBiliCcSubtitleLyricsActive(song),
)

/** 当前歌曲外部歌词的下一行距离；歌词不属于当前歌曲时返回 null */
internal fun PlayerManager.msUntilNextExternalLyricLine(positionMs: Long): Long? {
    val song = _currentSongFlow.value ?: return null
    if (externalBluetoothLyricsSongKey != song.stableKey()) return null
    return msUntilNextExternalLyricLine(externalBluetoothLyrics, positionMs, externalLyricOffsetMs(song))
}

/** 只有外部歌词需要进度时的下一次刷新间隔；读不到位置时保持交互间隔 */
internal fun PlayerManager.externalLyricBoundaryProgressIntervalMs(positionMs: Long?): Long {
    positionMs ?: return PLAYBACK_PROGRESS_INTERACTIVE_UPDATE_INTERVAL_MS
    return resolveLyricBoundaryProgressIntervalMs(
        msUntilNextLine = msUntilNextExternalLyricLine(positionMs),
        playbackSpeed = player.playbackParameters.speed
    )
}

internal fun PlayerManager.updateExternalBluetoothLyricLine(positionMs: Long): Unit = synchronized(this) {
    if (!shouldProvideExternalLyricLine()) {
        clearExternalBluetoothLyricLine()
        return@synchronized
    }

    val song = _currentSongFlow.value
    val songKey = externalBluetoothLyricsSongKey
    if (song == null || songKey == null || songKey != song.stableKey()) {
        clearExternalBluetoothLyricLine()
        return@synchronized
    }

    val lyricOffsetMs = externalLyricOffsetMs(song)

    val line = findExternalBluetoothLyricLine(
        lyrics = externalBluetoothLyrics,
        positionMs = positionMs,
        lyricOffsetMs = lyricOffsetMs
    )
    val translatedLine = findExternalTranslatedLyricLine(
        lyrics = externalBluetoothLyrics,
        translations = externalTranslatedLyrics,
        positionMs = positionMs,
        lyricOffsetMs = lyricOffsetMs,
        translationMatchesByIndex = externalTranslationMatchesByIndex
    )

    if (_externalBluetoothLyricLineFlow.value != line) {
        _externalBluetoothLyricLineFlow.value = line
    }
    if (_externalTranslatedLyricLineFlow.value != translatedLine) {
        _externalTranslatedLyricLineFlow.value = translatedLine
    }
    val payload = resolveExternalBluetoothLyricPayload(
        lyricEnabled = externalBluetoothLyricsEnabled,
        translationEnabled = externalBluetoothTranslationEnabled,
        lyricLine = line,
        translationLine = translatedLine
    )
    if (_externalBluetoothLyricPayloadFlow.value != payload) {
        _externalBluetoothLyricPayloadFlow.value = payload
    }

}

internal fun PlayerManager.clearExternalBluetoothLyricLine(): Unit = synchronized(this) {
    if (_externalBluetoothLyricLineFlow.value != null) {
        _externalBluetoothLyricLineFlow.value = null
    }
    clearExternalTranslatedLyricLine()
    if (_externalBluetoothLyricPayloadFlow.value != ExternalBluetoothLyricPayload()) {
        _externalBluetoothLyricPayloadFlow.value = ExternalBluetoothLyricPayload()
    }
}

private fun PlayerManager.clearExternalTranslatedLyricLine() {
    externalTranslatedLyrics = emptyList()
    externalTranslationMatchesByIndex = emptyMap()
    if (_externalTranslatedLyricLineFlow.value != null) {
        _externalTranslatedLyricLineFlow.value = null
    }
}

private fun PlayerManager.shouldProvideExternalLyricLine(): Boolean {
    return externalBluetoothLyricsEnabled || externalBluetoothTranslationEnabled
}

private fun PlayerManager.shouldProvideExternalTranslatedLyricLine(): Boolean {
    return shouldProvideExternalTranslatedLyricLine(
        externalBluetoothTranslationEnabled = externalBluetoothTranslationEnabled,
    )
}

internal fun shouldProvideExternalTranslatedLyricLine(
    externalBluetoothTranslationEnabled: Boolean,
): Boolean {
    return externalBluetoothTranslationEnabled
}

internal fun PlayerManager.isExternalBluetoothLyricCadenceActive(): Boolean {
    val deviceType = _currentAudioDevice.value?.type
    val hasBluetoothOutput = deviceType != null && isBluetoothOutputType(deviceType)
    return hasBluetoothOutput &&
        (externalBluetoothLyricsEnabled || externalBluetoothTranslationEnabled) &&
        externalBluetoothLyrics.isNotEmpty()
}
