package moe.ouom.neriplayer.core.player.quality

import moe.ouom.neriplayer.core.player.PlayerManager

internal fun PlayerManager.effectiveNeteaseQuality(): String = preferredQuality

internal fun PlayerManager.effectiveYouTubeQuality(): String = youtubePreferredQuality

internal fun PlayerManager.effectiveBiliQuality(): String = biliPreferredQuality
