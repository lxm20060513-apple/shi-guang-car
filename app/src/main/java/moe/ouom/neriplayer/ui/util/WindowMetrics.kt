package moe.ouom.neriplayer.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun currentWindowWidthDp(): Dp {
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    return with(density) { containerSize.width.toDp() }
}

@Composable
internal fun currentWindowHeightDp(): Dp {
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    return with(density) { containerSize.height.toDp() }
}

/**
 * 车机横屏判定：阿维塔 11 中控 960x540dp（可用高约 492dp）、副驾屏 960x360dp。
 * 这类屏幕 smallestWidth 只有 540/360，按平板口径会被误判成手机，
 * 因此用「宽 >= 900dp 且高在车机横屏区间」单独识别；手机横屏宽度达不到 900dp，
 * 平板横屏高度通常超过 640dp，两者都不会误入。
 */
internal fun isCarLandscapeWindow(availableWidth: Dp, availableHeight: Dp): Boolean =
    availableWidth >= 900.dp && availableHeight in 320.dp..640.dp

/** 当前窗口是否为车机横屏（见 [isCarLandscapeWindow]）。 */
@Composable
internal fun isCarLandscape(): Boolean =
    isCarLandscapeWindow(currentWindowWidthDp(), currentWindowHeightDp())

/** 副驾屏一类矮横屏：高度不足 420dp，布局要收紧纵向节奏但不能溢出。 */
internal fun isShortLandscapeWindow(availableWidth: Dp, availableHeight: Dp): Boolean =
    availableWidth > availableHeight && availableHeight < 420.dp
