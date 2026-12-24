package moe.ouom.neriplayer.ui.screen.tab.settings.playback

import android.content.Context
import androidx.compose.runtime.Composable
import moe.ouom.neriplayer.common.R as CoreCommonR

internal fun neteaseQualityLabelRes(value: String): Int? = when (value) {
    "standard" -> CoreCommonR.string.settings_audio_quality_standard
    "higher" -> CoreCommonR.string.settings_audio_quality_higher
    "exhigh" -> CoreCommonR.string.settings_audio_quality_exhigh
    "lossless" -> CoreCommonR.string.settings_audio_quality_lossless
    "hires" -> CoreCommonR.string.quality_hires
    "jyeffect" -> CoreCommonR.string.settings_audio_quality_jyeffect
    "sky" -> CoreCommonR.string.settings_audio_quality_sky
    "jymaster" -> CoreCommonR.string.settings_audio_quality_jymaster
    else -> null
}


internal fun biliQualityLabelRes(value: String): Int? =
    biliPremiumQualityLabelRes(value) ?: biliRegularQualityLabelRes(value)

private fun biliPremiumQualityLabelRes(value: String): Int? = when (value) {
    "dolby" -> CoreCommonR.string.settings_audio_quality_dolby
    "hires" -> CoreCommonR.string.quality_hires
    "lossless" -> CoreCommonR.string.settings_audio_quality_lossless
    else -> null
}

private fun biliRegularQualityLabelRes(value: String): Int? = when (value) {
    "high" -> CoreCommonR.string.settings_audio_quality_high
    "medium" -> CoreCommonR.string.settings_audio_quality_medium
    "low" -> CoreCommonR.string.settings_audio_quality_low
    else -> null
}

private fun Context.qualityLabel(value: String, labelRes: Int?): String =
    if (labelRes == null) value else getString(labelRes)

internal data class SettingsQualityPresentation(
    val neteaseLabel: String,
    val biliLabel: String
)

@Composable
internal fun rememberSettingsQualityPresentation(
    context: Context,
    neteaseValue: String,
    biliValue: String
): SettingsQualityPresentation {
    return SettingsQualityPresentation(
        neteaseLabel = context.qualityLabel(neteaseValue, neteaseQualityLabelRes(neteaseValue)),
        biliLabel = context.qualityLabel(biliValue, biliQualityLabelRes(biliValue))
    )
}
