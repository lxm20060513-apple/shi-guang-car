package moe.ouom.neriplayer.ui.screen.tab.settings.page

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.vector.ImageVector
import moe.ouom.neriplayer.common.R as CoreCommonR
import moe.ouom.neriplayer.data.settings.AutoSettingsSchema
import moe.ouom.neriplayer.data.model.navigation.SettingsPageTarget
import moe.ouom.neriplayer.ksp.annotations.AutoSettingsSectionEntry
import moe.ouom.neriplayer.R as AppR

internal enum class SettingsPage(    val titleRes: Int,
    val descriptionRes: Int,
    val icon: ImageVector
) {
    General(
        AutoSettingsSchema.general.metadata,
        Icons.Outlined.Settings
    ),
    Language(
        titleRes = CoreCommonR.string.settings_page_language,
        descriptionRes = CoreCommonR.string.settings_page_language_desc,
        icon = Icons.Outlined.Translate
    ),
    AudioEffects(
        titleRes = AppR.string.settings_audio_effects_title,
        descriptionRes = AppR.string.settings_audio_effects_desc,
        icon = Icons.Outlined.GraphicEq
    ),
    Theme(
        AutoSettingsSchema.theme.metadata,
        Icons.Outlined.Palette
    ),
    Accounts(
        titleRes = CoreCommonR.string.settings_login_platforms,
        descriptionRes = CoreCommonR.string.settings_accounts_desc,
        icon = Icons.Filled.AccountCircle
    ),
    Personalization(
        titleRes = CoreCommonR.string.settings_page_home_start,
        descriptionRes = CoreCommonR.string.settings_page_home_start_desc,
        icon = Icons.Outlined.Tune
    ),
    NowPlaying(
        titleRes = CoreCommonR.string.settings_page_now_playing,
        descriptionRes = CoreCommonR.string.settings_page_now_playing_desc,
        icon = Icons.Outlined.Album
    ),
    Background(
        titleRes = CoreCommonR.string.settings_page_background,
        descriptionRes = CoreCommonR.string.settings_page_background_desc,
        icon = Icons.Outlined.Wallpaper
    ),
    Motion(
        AutoSettingsSchema.motion.metadata,
        Icons.Outlined.Bolt
    ),
    Lyrics(
        titleRes = CoreCommonR.string.settings_page_lyrics,
        descriptionRes = CoreCommonR.string.settings_page_lyrics_desc,
        icon = Icons.Outlined.Lyrics
    ),
    ExternalLyrics(
        titleRes = CoreCommonR.string.settings_page_external_lyrics,
        descriptionRes = CoreCommonR.string.settings_page_external_lyrics_desc,
        icon = Icons.Outlined.Subtitles
    ),
    Network(
        AutoSettingsSchema.network.metadata,
        Icons.Outlined.Router
    ),
    Playback(
        AutoSettingsSchema.playback.metadata,
        Icons.AutoMirrored.Outlined.PlaylistPlay
    ),
    PlaybackSource(
        titleRes = CoreCommonR.string.settings_playback_source,
        descriptionRes = CoreCommonR.string.settings_playback_source_desc,
        icon = Icons.Outlined.LibraryMusic
    ),
    LxSources(
        AutoSettingsSchema.lxSource.metadata,
        Icons.Outlined.LibraryMusic
    ),
    AudioQuality(
        AutoSettingsSchema.audioQuality.metadata,
        Icons.Filled.Audiotrack
    ),
    Storage(
        AutoSettingsSchema.storage.metadata,
        Icons.Outlined.Storage
    ),
    StorageCacheDetails(
        titleRes = CoreCommonR.string.settings_storage_cache_details,
        descriptionRes = CoreCommonR.string.settings_storage_cache_details_desc,
        icon = Icons.Outlined.Storage
    ),
    Downloads(
        AutoSettingsSchema.download.metadata,
        Icons.Outlined.Download
    ),
    Backup(
        AutoSettingsSchema.backup.metadata,
        Icons.Outlined.Sync
    ),
    About(
        titleRes = CoreCommonR.string.settings_about,
        descriptionRes = CoreCommonR.string.settings_about_desc,
        icon = Icons.Outlined.Info
    );

    constructor(section: AutoSettingsSectionEntry, fallbackIcon: ImageVector) : this(
        titleRes = section.titleRes,
        descriptionRes = section.descriptionRes,
        icon = section.icon.toSettingsPageIcon(fallbackIcon)
    )
}

/** Mirrors the desktop settings layout: one group per concern, nothing hidden behind another page. */
/** Lets nested settings rows open a second-level page without threading callbacks through. */
internal val LocalSettingsPageNavigator = staticCompositionLocalOf<((SettingsPage) -> Unit)?> { null }

internal val SettingsHomePageGroups: List<List<SettingsPage>> = listOf(
    listOf(SettingsPage.Accounts),
    listOf(
        SettingsPage.General,
        SettingsPage.Language
    ),
    listOf(
        SettingsPage.Playback,
        SettingsPage.AudioQuality,
        SettingsPage.AudioEffects,
        SettingsPage.PlaybackSource,
        SettingsPage.LxSources
    ),
    listOf(
        SettingsPage.Theme,
        SettingsPage.NowPlaying,
        SettingsPage.Background,
        SettingsPage.Personalization,
        SettingsPage.Motion
    ),
    listOf(
        SettingsPage.Lyrics,
        SettingsPage.ExternalLyrics
    ),
    listOf(
        SettingsPage.Downloads,
        SettingsPage.Storage,
        SettingsPage.Network
    ),
    listOf(SettingsPage.Backup),
    listOf(SettingsPage.About)
)

/** Card indices of the shared lyrics section rendered on each lyrics page, in display order. */
internal val LyricsPageCards = listOf(4, 1, 3)
internal val ExternalLyricsPageCards = listOf(2)

/**
 * 把跨层公开的目标枚举映射到具体设置页。
 * 未知目标返回 null，调用方应保持当前页面不变。
 */
internal fun settingsPageForTarget(target: SettingsPageTarget): SettingsPage? = when (target) {
    SettingsPageTarget.LxSources -> SettingsPage.LxSources
}

internal fun SettingsPage.backTargetPage(): SettingsPage? = when (this) {
    SettingsPage.StorageCacheDetails -> SettingsPage.Storage
    else -> null
}
