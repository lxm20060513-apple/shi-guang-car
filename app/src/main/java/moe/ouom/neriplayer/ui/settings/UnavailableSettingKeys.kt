package moe.ouom.neriplayer.ui.settings

/** 已下线入口的设置项：保留存储值兼容旧配置，但界面与搜索都不再展示。 */
internal val retiredSettingKeys: Set<String> = setOf(
    "always_use_new_tab_style",
    // 车机版已移除 YouTube Music，相关设置保留存储兼容但不展示
    "youtube_enabled",
    "youtube_audio_quality",
    "mobile_data_youtube_audio_quality",
    "download_youtube_audio_quality",
    "youtube_playback_source",
    "lyricon_enabled"
)


/**
 * 车机版已删除手机专属设置实现；以下 retired 键保留存储兼容旧配置，界面与搜索都不展示。
 * 包括触感反馈、高刷新率、USB 设备接入/USB 独占播放、预测返回手势、移动数据音质/流量提醒、
 * 状态栏/悬浮窗/灵动岛/锁屏歌词（小米超级岛、ColorOS 锁屏、实时更新通知）、
 * 播放页保持亮屏。蓝牙歌词与蓝牙元数据保留（车载相关）。
 */
internal val carHiddenSettingKeys: Set<String> = setOf(
    "haptic_feedback_enabled",
    "prefer_high_refresh_rate",
    "usb_device_attach_handling_enabled",
    "usb_exclusive_playback",
    "usb_exclusive_device_key",
    "usb_exclusive_sample_rate_mode",
    "usb_exclusive_bit_depth_mode",
    "usb_exclusive_bit_perfect",
    "usb_exclusive_buffer_profile",
    "usb_exclusive_unsupported_format_policy",
    "usb_exclusive_sample_rate_compatibility",
    "usb_exclusive_bit_depth_compatibility",
    "usb_exclusive_channel_compatibility",
    "usb_exclusive_foreground_buffer_ms",
    "usb_exclusive_background_buffer_ms",
    "usb_exclusive_volume_risk_threshold_dbfs",
    "usb_exclusive_floating_keep_alive",
    "predictive_back_preview_enabled",
    "coherent_feedback_enabled",
    "nowplaying_keep_screen_on",
    "mobile_data_follow_default_audio_quality",
    "mobile_data_netease_audio_quality",
    "mobile_data_youtube_audio_quality",
    "mobile_data_bili_audio_quality",
    "mobile_data_downgrade_quality",
    "mobile_data_high_risk_prompt_enabled",
    "live_update_lyric_enabled",
    "status_bar_lyrics_enabled",
    "dynamic_island_lyrics_enabled",
    "coloros_lockscreen_lyrics_enabled",
    "xiaomi_super_island_lyric_enabled",
    "floating_lyrics_enabled",
    "floating_lyrics_hide_in_app",
    "floating_lyrics_long_press_drag_enabled",
    "floating_lyrics_text_color",
    "floating_lyrics_render_style",
    "floating_lyrics_outline_color",
    "floating_lyrics_font_size_sp",
    "floating_lyrics_outline_width_dp",
    "floating_lyrics_lyric_alpha",
    "floating_lyrics_translation_outline_width_dp",
    "floating_lyrics_translation_alpha",
    "floating_lyrics_max_width_dp",
    "floating_lyrics_position_x",
    "floating_lyrics_position_y",
    "floating_lyrics_landscape_position_x",
    "floating_lyrics_landscape_position_y",
    "floating_lyrics_alignment",
    "floating_lyrics_show_translation",
    "floating_lyrics_reveal_animation_enabled",
    "floating_lyrics_sentence_count",
    "floating_lyrics_long_line_mode",
    "floating_lyrics_landscape_max_width_dp"
)

/** 当前设备上不提供入口的设置项；设备能力不会在运行期改变，解析一次即可。 */
internal val unavailableSettingKeys: Set<String> = retiredSettingKeys + carHiddenSettingKeys
