package moe.ouom.neriplayer.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import moe.ouom.neriplayer.R
import moe.ouom.neriplayer.ui.component.navigation.cleanSelectedTabIcon
import moe.ouom.neriplayer.ui.theme.LocalHasCustomBackground
import moe.ouom.neriplayer.ui.theme.NeriDesign
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import moe.ouom.neriplayer.ui.BottomBarLayoutInsets
import moe.ouom.neriplayer.ui.banner.OfflineModeBottomBanner
import moe.ouom.neriplayer.ui.component.navigation.isNeriNavigationDestinationSelected
import moe.ouom.neriplayer.ui.component.navigation.resolveBottomBarFallbackScrimAlpha
import moe.ouom.neriplayer.ui.component.navigation.resolveBottomBarSelectionAlpha
import moe.ouom.neriplayer.ui.effect.glass.AdvancedGlassRole
import moe.ouom.neriplayer.ui.effect.glass.AdvancedGlassSurface
import moe.ouom.neriplayer.ui.effect.glass.LocalAdvancedGlassController
import moe.ouom.neriplayer.ui.haptic.performHapticFeedback
import moe.ouom.neriplayer.ui.resolveBottomBarLayoutInsets
import moe.ouom.neriplayer.ui.util.isCarLandscapeWindow
import moe.ouom.neriplayer.util.platform.PHONE_SMALLEST_SCREEN_WIDTH_DP

// iPadOS 风格侧边栏宽度：阿维塔 11 中控 960dp 宽时约占 22%，与确认效果图一致
internal val AppNavigationRailWidth = 212.dp
private val AppNavigationRailMinWindowWidth = 840.dp

internal fun shouldUseAppNavigationRail(
    smallestScreenWidthDp: Int,
    availableWidth: Dp,
    availableHeight: Dp = Dp.Infinity
): Boolean {
    if (availableWidth < AppNavigationRailMinWindowWidth) return false
    if (smallestScreenWidthDp >= PHONE_SMALLEST_SCREEN_WIDTH_DP) return true
    // 车机横屏（中控 960x540 / 副驾 960x360）：smallestWidth 不足 600，
    // 按平板口径会被误判成手机，单独放行；手机竖屏宽度远达不到 900dp。
    return isCarLandscapeWindow(availableWidth, availableHeight)
}

internal fun resolveAppNavigationLayoutInsets(
    useNavigationRail: Boolean,
    baseBlurRequested: Boolean,
    bottomBarInset: Dp,
    reservedMiniPlayerHeight: Dp
): BottomBarLayoutInsets = if (useNavigationRail) {
    // 侧栏宿主已经消费系统底部安全区，页面只需要给迷你播放器留位置
    BottomBarLayoutInsets(0.dp, reservedMiniPlayerHeight, 0.dp)
} else {
    resolveBottomBarLayoutInsets(baseBlurRequested, bottomBarInset, reservedMiniPlayerHeight)
}

@Composable
internal fun AppAdaptiveNavigationContent(
    useNavigationRail: Boolean,
    showNowPlaying: Boolean,
    offlineMode: Boolean,
    railContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val safeModifier = if (useNavigationRail) {
        modifier.windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        )
    } else modifier
    Row(safeModifier) {
        if (useNavigationRail) {
            // 侧栏由播放覆盖层自然盖住，避免覆盖层入场前突然消失或退出时突然出现
            Box(
                Modifier
                    .width(AppNavigationRailWidth)
                    .fillMaxHeight()
                    .focusProperties { canFocus = !showNowPlaying }
                    .pointerInput(showNowPlaying) {
                        if (showNowPlaying) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                                }
                            }
                        }
                    }
                    .then(if (showNowPlaying) Modifier.clearAndSetSemantics {} else Modifier)
            ) {
                railContent()
            }
        }
        Column(
            Modifier.weight(1f).fillMaxHeight().testTag("appNavigationContent")
        ) {
            Box(Modifier.fillMaxWidth().weight(1f)) { content() }
            if (useNavigationRail) {
                AnimatedVisibility(visible = offlineMode && !showNowPlaying) { OfflineModeBottomBanner() }
            }
        }
    }
}

@Composable
internal fun AppNavigationRail(
    presentation: AppBottomBarPresentation,
    onMainTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectAlpha = resolveBottomBarSelectionAlpha(
        presentation.hasCustomBackground,
        presentation.alwaysUseNewTabStyle
    )
    val scrimAlpha = resolveBottomBarFallbackScrimAlpha(
        selectAlpha,
        LocalAdvancedGlassController.current.isBaseBlurRequested
    )
    val clean = NeriDesign.isClean
    val fallbackColor = if (clean) {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(
            alpha = if (LocalHasCustomBackground.current) 0.62f else 0.94f
        )
    } else {
        MaterialTheme.colorScheme.background.copy(alpha = scrimAlpha)
    }
    AdvancedGlassSurface(
        // 侧栏只覆盖背景，右栏的页面 backdrop 不在侧栏的采样范围内
        role = AdvancedGlassRole.NavigationRail,
        modifier = modifier.width(AppNavigationRailWidth).fillMaxHeight().testTag("appNavigationRail"),
        fallbackColor = fallbackColor,
        tintColor = if (clean) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        }
    ) {
        // iPadOS 风格侧边栏：顶部品牌区 + 多彩图标底菜单行，行高 64dp 车机盲操友好。
        // 菜单项与原主导航一一对应（首页/探索/媒体库/设置），不新增不存在的入口。
        // 副驾屏（高约 360dp）收紧品牌区与行高，避免菜单溢出。
        BoxWithConstraints(Modifier.fillMaxSize()) {
        val compactRail = maxHeight < 420.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Bottom))
                .padding(horizontal = 14.dp, vertical = if (compactRail) 10.dp else 18.dp)
                .testTag("appNavigationItemsViewport")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground_car),
                    contentDescription = null,
                    modifier = Modifier.size(if (compactRail) 36.dp else 44.dp).clip(RoundedCornerShape(11.dp))
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.splash_app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(if (compactRail) 12.dp else 26.dp))
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presentation.items.forEach { (destination, icon) ->
                    val label = stringResource(destination.labelResId)
                    val selected = presentation.selectedMainTabRoute == destination.route ||
                        isNeriNavigationDestinationSelected(presentation.currentDestination, destination)
                    val chipColors = sidebarChipColors(destination.route)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compactRail) 56.dp else 64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .clickable {
                                context.performHapticFeedback()
                                onMainTabSelected(destination.route)
                            }
                            .padding(horizontal = 12.dp)
                            .testTag("appNavigationItem_${destination.route}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(chipColors)),
                            contentAlignment = Alignment.Center
                        ) {
                            val railIcon = if (clean && selected) {
                                cleanSelectedTabIcon(destination) ?: icon
                            } else {
                                icon
                            }
                            Icon(
                                railIcon,
                                contentDescription = label,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = label,
                            modifier = Modifier.testTag("appNavigationLabel_${destination.route}"),
                            fontSize = 17.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selected) {
                            Spacer(Modifier.weight(1f))
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }
        }
        }
        }
    }
}

/** iPadOS 侧边栏多彩图标底：按原主导航 route 配色，不新增入口。 */
private fun sidebarChipColors(route: String): List<Color> = when (route) {
    "home" -> listOf(Color(0xFFF78FB0), Color(0xFFF2604C))
    "explore" -> listOf(Color(0xFF5AC8FA), Color(0xFF0A84FF))
    "library" -> listOf(Color(0xFFFF6482), Color(0xFFFA2D48))
    "settings" -> listOf(Color(0xFFAEAEB2), Color(0xFF636366))
    else -> listOf(Color(0xFFF78FB0), Color(0xFFF2604C))
}
