package moe.ouom.neriplayer.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Deblur
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BlurCircular
import androidx.compose.material.icons.rounded.BlurLinear
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CallToAction
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GTranslate
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Recommend
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Source
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VpnKeyOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import moe.ouom.neriplayer.ui.theme.ContinuousRoundedCornerShape

/** Per-setting symbol on its own hue; makes each row recognizable at a glance in clean style. */
internal data class SettingGlyph(val icon: ImageVector, val tint: Color)

private val Indigo = Color(0xFF5E5CE6)
private val Graphite = Color(0xFF8E8E93)
private val Blue = Color(0xFF0A84FF)
private val Red = Color(0xFFFF453A)
private val Orange = Color(0xFFFF9F0A)
private val Pink = Color(0xFFFF375F)
private val Teal = Color(0xFF30B0C7)
private val Green = Color(0xFF30D158)
private val Purple = Color(0xFFBF5AF2)
private val Cyan = Color(0xFF40C8E0)
private val Violet = Color(0xFF7D7AFF)
private val Mint = Color(0xFF00C7BE)
private val Slate = Color(0xFF636366)

private fun g(icon: ImageVector, tint: Color) = SettingGlyph(icon, tint)

/**
 * Glyph for a setting key (schema key or search id). Rows on one page never share a symbol,
 * and platform-specific rows use the platform's own mark so lists of near-identical titles
 * (per-platform quality, per-source offsets) can be told apart without reading.
 */
internal fun settingGlyphFor(key: String): SettingGlyph? = when (key) {
    // general & interface
    "explore_search_history_enabled" -> g(Icons.Rounded.History, Blue)
    "ui_density_scale" -> g(Icons.Rounded.AspectRatio, Blue)
    "playback_service_idle_shutdown_minutes" -> g(Icons.Rounded.PowerSettingsNew, Red)
    "always_record_logs_enabled" -> g(Icons.Rounded.BugReport, Graphite)
    "internationalization_enabled", "internationalization" -> g(Icons.Rounded.Language, Teal)
    "language" -> g(Icons.Rounded.Translate, Blue)
    "bili_skip_segment_prompt_enabled" -> g(Icons.Rounded.FastForward, Pink)
    // theme
    "ui_style" -> g(Icons.Rounded.Style, Indigo)
    "dynamic_color" -> g(Icons.Rounded.ColorLens, Purple)
    "theme_mode" -> g(Icons.Rounded.DarkMode, Indigo)
    "theme_palette_style" -> g(Icons.Rounded.Palette, Purple)
    "theme_color_spec" -> g(Icons.Rounded.Contrast, Graphite)
    "theme_seed_color" -> g(Icons.Rounded.Colorize, Pink)
    // quality
    "audio_quality", "download_netease_audio_quality" ->
        g(Icons.Rounded.MusicNote, Red)
    "bili_audio_quality", "download_bili_audio_quality" ->
        g(Icons.Rounded.LiveTv, Pink)
    // home & startup
    "default_start_destination" -> g(Icons.Rounded.RocketLaunch, Blue)
    "auto_show_keyboard" -> g(Icons.Rounded.Keyboard, Graphite)
    "home_card_continue" -> g(Icons.Rounded.PlayCircle, Red)
    "home_card_trending" -> g(Icons.Rounded.Whatshot, Orange)
    "home_card_radar" -> g(Icons.Rounded.Radar, Teal)
    "home_card_recommended" -> g(Icons.Rounded.Recommend, Pink)
    "home_card_bilibili" -> g(Icons.Rounded.LiveTv, Pink)
    "always_use_new_tab_style" -> g(Icons.Rounded.Tab, Indigo)
    // now playing
    "show_cover_source_badge" -> g(Icons.Rounded.Sell, Teal)
    "nowplaying_song_title_marquee_enabled" -> g(Icons.Rounded.TextFields, Blue)
    "nowplaying_toolbar_dock_enabled" -> g(Icons.Rounded.CallToAction, Slate)
    "nowplaying_immersive_mode" -> g(Icons.Rounded.Fullscreen, Indigo)
    "nowplaying_background_flow_enabled" -> g(Icons.Rounded.BlurOn, Blue)
    "nowplaying_landscape_3d_enabled" -> g(Icons.Rounded.AutoAwesome, Violet)
    "nowplaying_cover_lyrics_enabled" -> g(Icons.Rounded.Lyrics, Violet)
    "nowplaying_progress_show_quality_switch" -> g(Icons.Rounded.HighQuality, Orange)
    "nowplaying_progress_show_audio_codec" -> g(Icons.Rounded.AudioFile, Teal)
    "nowplaying_progress_show_audio_spec" -> g(Icons.Rounded.Equalizer, Pink)
    "nowplaying_control_placement" -> g(Icons.Rounded.SpaceDashboard, Blue)
    "nowplaying_control_size" -> g(Icons.Rounded.ZoomOutMap, Blue)
    // lyrics
    "lyric_font_scale", "lyrics_control_size" -> g(Icons.Rounded.FormatSize, Blue)
    "nowplaying_cover_lyric_font_scale" -> g(Icons.Rounded.TextIncrease, Violet)
    "nowplaying_cover_translation_font_scale" -> g(Icons.Rounded.Subtitles, Blue)
    "lyrics_page_lyric_font_scale" -> g(Icons.Rounded.TextFormat, Violet)
    "lyrics_page_translation_font_scale" -> g(Icons.Rounded.GTranslate, Blue)
    "show_lyric_translation" -> g(Icons.Rounded.Translate, Teal)
    "lyric_translation_use_phonetic" -> g(Icons.Rounded.RecordVoiceOver, Teal)
    "advanced_lyrics_enabled" -> g(Icons.Rounded.AutoAwesome, Violet)
    "lyric_blur_enabled" -> g(Icons.Rounded.BlurOn, Violet)
    "lyric_blur_amount" -> g(Icons.Rounded.BlurLinear, Violet)
    "prefer_word_timed_lyrics" -> g(Icons.Rounded.Timer, Orange)
    "default_lyric_source" -> g(Icons.Rounded.Source, Teal)
    "cloud_music_lyric_default_offset_ms" -> g(Icons.Rounded.Cloud, Red)
    "qq_music_lyric_default_offset_ms" -> g(Icons.Rounded.MusicNote, Green)
    "kugou_lyric_default_offset_ms" -> g(Icons.Rounded.GraphicEq, Blue)
    "lrclib_lyric_default_offset_ms" -> g(Icons.Rounded.Lyrics, Teal)
    "amll_ttml_lyric_default_offset_ms" -> g(Icons.Rounded.DataObject, Pink)
    // external lyrics
    "amll_lyrics_enabled" -> g(Icons.Rounded.Animation, Pink)
    "external_bluetooth_lyrics_enabled" -> g(Icons.Rounded.Bluetooth, Blue)
    "external_bluetooth_translation_enabled" -> g(SettingSymbols.BluetoothTranslation, Teal)
    "bluetooth_metadata_mode" -> g(Icons.Rounded.DirectionsCar, Indigo)
    // motion & glass
    "coherent_feedback_enabled" -> g(Icons.Rounded.TouchApp, Orange)
    "liquid_glass_enabled" -> g(Icons.Rounded.WaterDrop, Cyan)
    "advanced_blur_enabled" -> g(Icons.Rounded.BlurOn, Indigo)
    "enhanced_advanced_blur_enabled" -> g(Icons.Rounded.BlurCircular, Purple)
    "enhanced_advanced_blur_radius_dp" -> g(Icons.Rounded.BlurLinear, Purple)
    "advanced_blur_quality" -> g(Icons.Rounded.HighQuality, Graphite)
    // backgrounds
    "background_image_uri" -> g(Icons.Rounded.Image, Cyan)
    "background_image_blur" -> g(Icons.Rounded.BlurOn, Cyan)
    "background_image_alpha" -> g(Icons.Rounded.Opacity, Cyan)
    "nowplaying_audio_reactive_enabled" -> g(Icons.Rounded.GraphicEq, Pink)
    "nowplaying_dynamic_background_enabled" -> g(Icons.Rounded.Gradient, Purple)
    "nowplaying_cover_blur_background_enabled" -> g(Icons.Rounded.Wallpaper, Cyan)
    "nowplaying_cover_blur_amount" -> g(Icons.Rounded.Deblur, Teal)
    "nowplaying_cover_blur_darken" -> g(Icons.Rounded.Brightness6, Slate)
    // network, downloads & storage
    "bypass_proxy" -> g(Icons.Rounded.VpnKeyOff, Graphite)
    "download_follow_playback_audio_quality" -> g(Icons.Rounded.Link, Green)
    "download_metadata_post_processing_enabled" -> g(Icons.Rounded.LocalOffer, Orange)
    "standardized_lyric_embedding_enabled" -> g(Icons.Rounded.Lyrics, Violet)
    "download_parallelism" -> g(Icons.Rounded.DynamicFeed, Blue)
    "download_directory_uri" -> g(Icons.Rounded.Folder, Blue)
    "download_file_name_template" -> g(Icons.Rounded.DriveFileRenameOutline, Graphite)
    "max_cache_size_bytes" -> g(Icons.Rounded.Storage, Slate)
    "clear_cache" -> g(Icons.Rounded.CleaningServices, Red)
    // accounts & backup
    "netease_login" -> g(Icons.Rounded.MusicNote, Red)
    "bili_login" -> g(Icons.Rounded.LiveTv, Pink)
    "playlist_export" -> g(Icons.Rounded.IosShare, Blue)
    "playlist_import" -> g(Icons.Rounded.FileDownload, Green)
    "config_export" -> g(Icons.Rounded.Upload, Blue)
    "config_import" -> g(Icons.Rounded.SettingsBackupRestore, Green)
    "github_sync" -> g(Icons.Rounded.CloudSync, Graphite)
    "github_auto_sync" -> g(Icons.Rounded.Autorenew, Graphite)
    "webdav_sync" -> g(Icons.Rounded.Dns, Blue)
    "webdav_auto_sync" -> g(Icons.Rounded.Sync, Blue)
    "silent_github_sync_failure" -> g(Icons.Rounded.NotificationsOff, Graphite)
    "about_debug" -> g(Icons.Rounded.BugReport, Graphite)
    else -> null
}

/** Strips the `setting:` / `manual:` prefixes used by search ids and highlight targets. */
internal fun settingGlyphForTarget(targetId: String): SettingGlyph? =
    settingGlyphFor(targetId.substringAfter(':'))

@Composable
internal fun SettingGlyphTile(
    glyph: SettingGlyph,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(ContinuousRoundedCornerShape(size * 0.28f))
            .background(glyph.tint),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = glyph.icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.64f)
        )
    }
}

/** Hand-drawn symbols for concepts Material has no glyph for; 24-unit grid, even-odd cut-outs. */
internal object SettingSymbols {
    /** Bluetooth rune with a small translation mark, for sending translated lines to devices. */
    val BluetoothTranslation: ImageVector by lazy {
        ImageVector.Builder("BluetoothTranslation", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
                strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round
            ) {
                moveTo(4f, 7.5f); lineTo(11f, 14.5f); lineTo(7.5f, 18f); lineTo(7.5f, 4f)
                lineTo(11f, 7.5f); lineTo(4f, 14.5f)
            }
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                // speech tile with an "A"
                moveTo(14.5f, 9f); lineTo(20.5f, 9f)
                curveTo(21.33f, 9f, 22f, 9.67f, 22f, 10.5f); lineTo(22f, 16.5f)
                curveTo(22f, 17.33f, 21.33f, 18f, 20.5f, 18f); lineTo(16f, 18f); lineTo(14f, 20f); lineTo(14f, 10.5f)
                curveTo(14f, 9.67f, 14.67f, 9f, 14.5f, 9f); close()
                moveTo(17.5f, 10.8f); lineTo(16f, 16f); lineTo(17.1f, 16f); lineTo(17.4f, 14.9f)
                lineTo(18.6f, 14.9f); lineTo(18.9f, 16f); lineTo(20f, 16f); lineTo(18.5f, 10.8f); close()
                moveTo(17.65f, 13.9f); lineTo(18f, 12.5f); lineTo(18.35f, 13.9f); close()
            }
        }.build()
    }
}

/** iPadOS 设置行：多彩实色图标底 + 白色图标，车机上靠颜色即可辨认。 */
@Composable
internal fun SettingGlyphIcon(
    glyph: SettingGlyph,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    SettingGlyphTile(glyph = glyph, modifier = modifier, size = 36.dp)
}

/**
 * Drop-in for a settings row's leading [Icon]: in clean style it renders the row's own
 * glyph on a colorful solid tile (looked up by [key], else [fallbackHue], else slate).
 */
@Composable
internal fun SettingRowIcon(
    key: String?,
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = androidx.compose.material3.LocalContentColor.current,
    fallbackHue: Color? = null
) {
    if (!moe.ouom.neriplayer.ui.theme.NeriDesign.isClean) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = modifier,
            tint = tint
        )
        return
    }
    val glyph = key?.let(::settingGlyphFor)
    SettingGlyphTile(
        glyph = glyph ?: SettingGlyph(imageVector, fallbackHue ?: Slate),
        modifier = modifier,
        size = 36.dp
    )
}

@Composable
internal fun SettingRowIcon(
    key: String?,
    painter: androidx.compose.ui.graphics.painter.Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = androidx.compose.material3.LocalContentColor.current
) {
    val glyph = if (moe.ouom.neriplayer.ui.theme.NeriDesign.isClean) key?.let(::settingGlyphFor) else null
    if (glyph != null) {
        SettingGlyphTile(glyph = glyph, modifier = modifier, size = 36.dp)
        return
    }
    Icon(painter = painter, contentDescription = contentDescription, modifier = modifier, tint = tint)
}

