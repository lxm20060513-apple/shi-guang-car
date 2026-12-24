package moe.ouom.neriplayer.activity

/*
 * NeriPlayer - A unified Android player for streaming music and videos from multiple online platforms.
 * Copyright (C) 2025-2025 NeriPlayer developers
 * https://github.com/cwuom/NeriPlayer
 *
 * This software is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 3 of the License, or
 * (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this software.
 * If not, see <https://www.gnu.org/licenses/>.
 *
 * File: moe.ouom.neriplayer.activity/MainActivity
 * Created: 2025/8/8
 */

import moe.ouom.neriplayer.data.sync.mapping.toSongItem
import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import moe.ouom.neriplayer.ui.component.overlay.DensityScaledAlertDialog as AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import moe.ouom.neriplayer.data.settings.appearance.UiDensityScalePreference
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.ouom.neriplayer.TimbreApplication
import moe.ouom.neriplayer.common.R as CoreCommonR
import moe.ouom.neriplayer.core.di.AppContainer
import moe.ouom.neriplayer.core.download.GlobalDownloadManager
import moe.ouom.neriplayer.core.player.PlayerManager
import moe.ouom.neriplayer.core.player.service.AudioPlayerService
import moe.ouom.neriplayer.core.player.service.canUseDirectPlaybackServiceStart
import moe.ouom.neriplayer.core.startup.AppStartupWorkGate
import moe.ouom.neriplayer.core.startup.StartupStage
import moe.ouom.neriplayer.core.startup.StartupStageResolver
import moe.ouom.neriplayer.core.startup.STARTUP_LOADING_INDICATOR_DELAY_MILLIS
import moe.ouom.neriplayer.core.startup.shouldKeepSystemSplash
import moe.ouom.neriplayer.core.startup.shouldShowStartupLoadingIndicator
import moe.ouom.neriplayer.core.startup.crash.StartupCrashReportManager
import moe.ouom.neriplayer.core.startup.download.StartupDownloadRecoveryCoordinator
import moe.ouom.neriplayer.core.startup.logging.StartupLogInitializer
import moe.ouom.neriplayer.core.startup.player.PlayerPreloadedInitializer
import moe.ouom.neriplayer.core.startup.safemode.SafeModeRecoveryCoordinator
import moe.ouom.neriplayer.data.local.audioimport.LocalAudioImportManager
import moe.ouom.neriplayer.data.local.media.LocalMediaSupport
import moe.ouom.neriplayer.data.settings.SettingsRepository
import moe.ouom.neriplayer.core.startup.sync.StartupSyncScheduler
import moe.ouom.neriplayer.core.startup.sync.StartupSyncWarningCoordinator
import moe.ouom.neriplayer.core.startup.sync.StartupSyncWarningRepository
import moe.ouom.neriplayer.core.startup.theme.StartupNightModeSyncPlanner
import moe.ouom.neriplayer.core.startup.theme.StartupResourceNightMode
import moe.ouom.neriplayer.core.startup.theme.StartupThemeResolver
import moe.ouom.neriplayer.core.startup.navigation.StartDestinationSnapshotProvider
import moe.ouom.neriplayer.core.startup.theme.StartupThemeSnapshotProvider
import moe.ouom.neriplayer.data.model.navigation.LauncherShortcutRequest
import moe.ouom.neriplayer.navigation.ACTION_LAUNCHER_SHORTCUT_EXPLORE
import moe.ouom.neriplayer.navigation.VoicePlayRequest
import moe.ouom.neriplayer.navigation.launcherShortcutActionFromIntentAction
import moe.ouom.neriplayer.navigation.parseVoicePlayUri
import moe.ouom.neriplayer.ui.dialog.MobileDataDownloadInterruptionDialog
import moe.ouom.neriplayer.ui.dialog.startupDebugBuildWarningPrompt
import moe.ouom.neriplayer.ui.dialog.startupPreviewThemePrompt
import moe.ouom.neriplayer.ui.NeriApp
import moe.ouom.neriplayer.ui.component.overlay.LocalOverlaySurfaceScale
import moe.ouom.neriplayer.ui.component.overlay.LocalOverlayNavigationBarHidden
import moe.ouom.neriplayer.ui.effect.glass.AdvancedGlassOverscrollFactory
import moe.ouom.neriplayer.ui.feedback.AppFeedback
import moe.ouom.neriplayer.ui.screen.tab.settings.component.playback.LxScriptImporter
import moe.ouom.neriplayer.ui.util.ClipboardCopyResult
import moe.ouom.neriplayer.ui.util.copyPlainTextSafely
import moe.ouom.neriplayer.ui.onboarding.StartupOnboardingScreen
import moe.ouom.neriplayer.ui.screen.safemode.SafeModeScreen
import moe.ouom.neriplayer.ui.screen.about.AppUpdateAutoCheckHost
import moe.ouom.neriplayer.ui.sync.upgrade.StartupSyncUpgradePrompt
import moe.ouom.neriplayer.ui.theme.rememberActualSystemDarkTheme
import moe.ouom.neriplayer.util.crash.CrashReportStore
import moe.ouom.neriplayer.core.crash.ExceptionHandler
import moe.ouom.neriplayer.common.locale.LanguageManager
import moe.ouom.neriplayer.common.logging.NPLogger
import moe.ouom.neriplayer.util.platform.NightModeHelper
import moe.ouom.neriplayer.core.startup.safemode.SafeModeManager
import moe.ouom.neriplayer.util.platform.applyOnePlusHighDensityDisplayCorrection
import moe.ouom.neriplayer.util.platform.resolveOnePlusHighDensityUiScale

import kotlin.time.Duration.Companion.milliseconds
import moe.ouom.neriplayer.R as AppR
import androidx.compose.material3.TextButton

private const val STARTUP_SETTINGS_READ_TIMEOUT_MS = 3_000L
private const val STATE_NOW_PLAYING_OPEN = "nowPlayingOpen"
private const val STATE_PLAYER_PORTRAIT_REQUESTED = "playerPortraitRequested"

private data class PendingAudioServiceStart(
    val requestToken: Long,
    val source: String,
    val forceForeground: Boolean
)

/**
 * 拾光音乐：外部打开 .js 音乐源时的待确认导入请求。
 * 脚本属于第三方代码，导入即执行，所以先确认再读文件。
 */
internal data class PendingLxScriptImport(
    val uri: android.net.Uri,
    val displayName: String,
    val sizeBytes: Long,
    val replacesExisting: Boolean,
)

internal fun shouldUseLightSystemBarIcons(
    isDarkTheme: Boolean,
    isNowPlayingVisible: Boolean
): Boolean = isDarkTheme || isNowPlayingVisible

@Composable
private fun GitHubSyncWarningDialog(
    onConfirm: () -> Unit,
    onDismissReminder: () -> Unit
) {
    var countdown by remember { mutableIntStateOf(3) }
    LaunchedEffect(Unit) {
        while (countdown > 0) {
            delay(1000.milliseconds)
            countdown--
        }
    }

    AlertDialog(
        onDismissRequest = onConfirm,
        title = { Text(stringResource(CoreCommonR.string.github_sync_warning_title)) },
        text = { Text(stringResource(CoreCommonR.string.github_sync_warning_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(CoreCommonR.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissReminder,
                enabled = countdown == 0
            ) {
                Text(
                    if (countdown > 0) {
                        stringResource(CoreCommonR.string.github_sync_no_remind_countdown, countdown)
                    } else {
                        stringResource(CoreCommonR.string.github_sync_no_remind)
                    }
                )
            }
        }
    )
}

@Composable
internal fun AppUiDensityRoot(
    userScale: Float,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val baseDensity = LocalDensity.current
    val configuration = LocalConfiguration.current
    val appliedScale = UiDensityScalePreference
        .forDevice(configuration.smallestScreenWidthDp, configuration.uiMode).normalize(userScale)
    val scaledDensity = remember(baseDensity, appliedScale) {
        Density(
            density = baseDensity.density * appliedScale,
            fontScale = baseDensity.fontScale
        )
    }
    val uncorrectedDensityDpi = baseContext.applicationContext.resources
        .displayMetrics.densityDpi
    val surfaceScale = remember(appliedScale, uncorrectedDensityDpi) {
        resolveOnePlusHighDensityUiScale(
            userScale = appliedScale,
            manufacturer = Build.MANUFACTURER,
            brand = Build.BRAND,
            densityDpi = uncorrectedDensityDpi
        )
    }

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalOverlaySurfaceScale provides surfaceScale,
        content = content
    )
}

private data class AppResourceConfiguration(
    val resources: Resources,
    val configuration: Configuration
)

private val LocalAppResourceConfiguration = compositionLocalOf<AppResourceConfiguration> {
    error("App resources have not been provided")
}

@Composable
internal fun LocalizedAppContent(
    language: LanguageManager.Language,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val configuration = LocalConfiguration.current
    val localizedContext = remember(baseContext, language, configuration) {
        // 语言 Context 会替换已有密度覆盖，在应用入口恢复设备适配
        applyOnePlusHighDensityDisplayCorrection(LanguageManager.localizedContext(baseContext, language))
    }
    val appResources = remember(localizedContext, configuration) {
        AppResourceConfiguration(
            resources = localizedContext.resources,
            configuration = Configuration(localizedContext.resources.configuration)
        )
    }
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides appResources.configuration,
        LocalAppResourceConfiguration provides appResources,
        // 独立窗口会重设平台 Context，文案资源仍需跟随应用配置快照更新
        LocalResources providesComputed { LocalAppResourceConfiguration.currentValue.resources },
        content = content
    )
}

private fun MainActivity.setNeriContent(
    safeModeActive: Boolean,
    content: @Composable () -> Unit
) {
    setContent {
        val configuration = LocalConfiguration.current
        val hideNavigationBar = shouldHideTabletNavigationBar(
            smallestScreenWidthDp = configuration.smallestScreenWidthDp,
            isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
            safeModeActive = safeModeActive
        )
        CompositionLocalProvider(            LocalActivity provides this@setNeriContent,
            LocalActivityResultRegistryOwner provides this@setNeriContent,
            LocalOverscrollFactory provides AdvancedGlassOverscrollFactory,
            LocalOverlayNavigationBarHidden provides hideNavigationBar,
            content = content
        )
        // 应用内更新：启动静默检查 + 新版本提示弹窗（AlertDialog 为独立窗口，不影响主内容布局）
        AppUpdateAutoCheckHost()
    }
}

class MainActivity : ComponentActivity() {
    private val settingsRepository by lazy { SettingsRepository(applicationContext) }
    private val startupCrashReportManager by lazy { StartupCrashReportManager(applicationContext) }
    private var externalAudioImportJob: Job? = null
    private var externalAudioMetadataHydrationJob: Job? = null
    private var externalAudioRequestToken = 0L
    private var pendingExternalAudioServiceStart: PendingAudioServiceStart? = null
    private var launcherShortcutRequestToken = 0L
    private val pendingLauncherShortcutRequest =
        MutableStateFlow<LauncherShortcutRequest?>(null)
    private val launcherShortcutRequestFlow = pendingLauncherShortcutRequest.asStateFlow()
    /**
     * 拾光音乐：灵动智擎语音点播请求（`timbre://voice?action=play&q=歌名`）。
     * Activity 持有请求，NeriApp 切到探索页，ExploreScreen 搜到并起播后回清。
     */
    private var voicePlayRequestToken = 0L
    private val pendingVoicePlayRequest = MutableStateFlow<VoicePlayRequest?>(null)
    private val voicePlayRequestFlow = pendingVoicePlayRequest.asStateFlow()
    /**
     * 拾光音乐：外部“用拾光音乐打开 .js”待导入脚本。
     * 二次确认前只缓存 URI 与文件名，确认后才真正读文件并导入。
     */
    private val pendingLxScriptImport = MutableStateFlow<PendingLxScriptImport?>(null)
    private val lxScriptImportFlow = pendingLxScriptImport.asStateFlow()
    /**
     * 拾光音乐：外部导入脚本成功后跳到设置里的 LX 源管理页。
     * 与 launcherShortcutRequest 同构：Activity 持有请求，NeriApp 消费后清空。
     */
    private val pendingSettingsPageRequest =
        MutableStateFlow<moe.ouom.neriplayer.data.model.navigation.SettingsPageTarget?>(null)
    private val startupSyncWarningCoordinator by lazy {
        StartupSyncWarningCoordinator(
            StartupSyncWarningRepository(applicationContext)
        )
    }
    private var safeModeActive = false
    private var nowPlayingOrientationState = NowPlayingOrientationState()

    override fun attachBaseContext(newBase: Context) {
        val localizedContext = LanguageManager.applyLanguage(newBase)
        super.attachBaseContext(applyOnePlusHighDensityDisplayCorrection(localizedContext))
    }

    /**
     * 在创建界面前选择本次启动的主题和启动页快照，并区分安全模式入口
     * 快照只提供首帧初值，已保存的 Activity 和 Compose 状态继续走原有恢复路径
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        safeModeActive = SafeModeManager.shouldEnterSafeMode(this)
        val startupLoadingStartedAtMs = SystemClock.elapsedRealtime()
        val startupThemeSnapshot = StartupThemeSnapshotProvider.read(
            context = this,
            safeModeActive = safeModeActive
        )
        val startupStartDestinationSnapshot = StartDestinationSnapshotProvider.read(
            context = this,
            safeModeActive = safeModeActive
        )
        NightModeHelper.applyNightMode(
            followSystemDark = startupThemeSnapshot.followSystemDark,
            forceDark = startupThemeSnapshot.forceDark
        )
        // 系统启动页只用作首帧之前的白底过渡（图标为透明占位）。
        // setKeepOnScreenCondition 返回 false 时，系统页会保持到应用绘制出第一帧才撤掉，
        // 因此不会露出黑屏/白屏闪烁；撤掉后直接进入应用内自绘的动态启动页。
        installSplashScreen().setKeepOnScreenCondition { false }
        super.onCreate(savedInstanceState)
        nowPlayingOrientationState = NowPlayingOrientationState(
            playerOpen = !safeModeActive && savedInstanceState?.getBoolean(STATE_NOW_PLAYING_OPEN) == true,
            portraitRequested = !safeModeActive &&
                savedInstanceState?.getBoolean(STATE_PLAYER_PORTRAIT_REQUESTED) == true
        )
        applyNowPlayingOrientation()
        enableNeriEdgeToEdge()
        applyNavigationBarVisibility()
        observeImeDismissal()
        window.applyMainWindowBackground(
            StartupThemeResolver.resolveSnapshotUseDark(
                snapshot = startupThemeSnapshot,
                systemDark = StartupResourceNightMode.isDark(resources.configuration.uiMode)
            )
        )

        if (safeModeActive) {
            setNeriContent(safeModeActive = safeModeActive) {
                val uiDensityScale by settingsRepository.uiDensityScaleFlow
                    .collectAsStateWithLifecycle(initialValue = 1.0f)
                AppUiDensityRoot(uiDensityScale) {
                    val systemDark = rememberActualSystemDarkTheme()
                    val useDark = remember(systemDark) {
                        StartupThemeResolver.resolveSnapshotUseDark(
                            snapshot = startupThemeSnapshot,
                            systemDark = systemDark
                        )
                    }
                    NeriTheme(useDark = useDark, useDynamic = false) {
                        SideEffect {
                            val controller = WindowInsetsControllerCompat(window, window.decorView)
                            controller.isAppearanceLightStatusBars = !useDark
                            controller.isAppearanceLightNavigationBars = !useDark
                            window.applyMainWindowCaptionAppearance(useLightSystemBarIcons = useDark)
                            window.applyNeriSystemBarTransparency()
                        }
                        SafeModeScreen(
                            onRestoreNormal = ::restoreFromSafeMode
                        )
                    }
                }
            }
            return
        }

        setNeriContent(safeModeActive = safeModeActive) {
            var selectedAppLanguage by remember {
                mutableStateOf(LanguageManager.getCurrentLanguage(this@MainActivity))
            }
            val uiDensityScale by settingsRepository.uiDensityScaleFlow
                .collectAsStateWithLifecycle(initialValue = 1.0f)
            AppUiDensityRoot(uiDensityScale) {
                LocalizedAppContent(language = selectedAppLanguage) {
                    val devModeEnabled by settingsRepository.devModeEnabledFlow.collectAsStateWithLifecycle(
                        initialValue = false
                    )
                    val alwaysRecordLogsEnabled by settingsRepository.alwaysRecordLogsEnabledFlow.collectAsStateWithLifecycle(
                        initialValue = false
                    )
                    LaunchedEffect(devModeEnabled, alwaysRecordLogsEnabled) {
                        StartupLogInitializer.sync(
                            context = this@MainActivity,
                            devModeEnabled = devModeEnabled,
                            alwaysRecordLogsEnabled = alwaysRecordLogsEnabled
                        )
                    }

                    val dynamicColor by settingsRepository.dynamicColorFlow.collectAsStateWithLifecycle(
                        initialValue = startupThemeSnapshot.dynamicColor
                    )
                    val forceDark by settingsRepository.forceDarkFlow.collectAsStateWithLifecycle(
                        initialValue = startupThemeSnapshot.forceDark
                    )
                    val followSystemDark by settingsRepository.followSystemDarkFlow.collectAsStateWithLifecycle(
                        initialValue = startupThemeSnapshot.followSystemDark
                    )
                    val startupDisclaimerFlow = remember(settingsRepository) {
                        settingsRepository.disclaimerAcceptedFlow.catch { error ->
                            NPLogger.w(
                                "MainActivity",
                                "启动免责声明状态读取失败，回退到未同意: ${error.message}"
                            )
                            emit(false)
                        }
                    }
                    val startupOnboardingFlow = remember(settingsRepository) {
                        settingsRepository.startupOnboardingCompletedFlow.catch { error ->
                            NPLogger.w(
                                "MainActivity",
                                "启动引导状态读取失败，回退到未完成: ${error.message}"
                            )
                            emit(false)
                        }
                    }
                    val disclaimerAccepted by startupDisclaimerFlow
                        .collectAsStateWithLifecycle(initialValue = null)
                    val startupOnboardingCompleted by startupOnboardingFlow
                        .collectAsStateWithLifecycle(initialValue = null)
                    // not saveable: a recreated activity (e.g. locale change) must wait for a fresh read
                    var startupSettingsReadTimedOut by remember { mutableStateOf(false) }
                    LaunchedEffect(disclaimerAccepted, startupOnboardingCompleted) {
                        if (disclaimerAccepted != null && startupOnboardingCompleted != null) {
                            return@LaunchedEffect
                        }
                        delay(STARTUP_SETTINGS_READ_TIMEOUT_MS.milliseconds)
                        startupSettingsReadTimedOut = true
                    }
                    var pendingDisclaimerAccepted by rememberSaveable {
                        mutableStateOf(false)
                    }
                    LaunchedEffect(disclaimerAccepted) {
                        if (disclaimerAccepted == true) {
                            pendingDisclaimerAccepted = false
                        }
                    }

                    val systemDark = rememberActualSystemDarkTheme()
                    val currentResourceDark =
                        StartupResourceNightMode.isDark(resources.configuration.uiMode)
                    val nightModeSyncPlan =
                        remember(forceDark, followSystemDark, systemDark, currentResourceDark) {
                            StartupNightModeSyncPlanner.plan(
                                forceDark = forceDark,
                                followSystemDark = followSystemDark,
                                systemDark = systemDark,
                                currentResourceDark = currentResourceDark
                            )
                        }
                    val useDark = nightModeSyncPlan.useDark
                    var isNowPlayingVisible by remember { mutableStateOf(false) }
                    val useLightSystemBarIcons = shouldUseLightSystemBarIcons(
                        isDarkTheme = useDark,
                        isNowPlayingVisible = isNowPlayingVisible
                    )
                    LaunchedEffect(followSystemDark, forceDark, nightModeSyncPlan) {
                        if (nightModeSyncPlan.shouldApplyNightMode) {
                            NightModeHelper.applyNightMode(
                                followSystemDark = followSystemDark,
                                forceDark = forceDark
                            )
                        }
                    }

                    NeriTheme(useDark = useDark, useDynamic = dynamicColor) {
                        val startupScope = rememberCoroutineScope()
                        val clipboardManager = remember {
                            getSystemService(ClipboardManager::class.java)
                        }
                        var pendingStartupCrashReport by remember {
                            mutableStateOf<CrashReportStore.PendingCrashReport?>(null)
                        }
                        val exportCrashReportLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.CreateDocument("text/plain")
                        ) { uri: Uri? ->
                            val report = pendingStartupCrashReport
                                ?: return@rememberLauncherForActivityResult
                            uri ?: return@rememberLauncherForActivityResult
                            startupScope.launch(Dispatchers.IO) {
                                runCatching {
                                    startupCrashReportManager.exportReport(
                                        reportFile = report.file,
                                        destination = uri
                                    )
                                }.onSuccess {
                                    withContext(Dispatchers.Main) {
                                        AppFeedback.show(
                                            context = this@MainActivity,
                                            message = getString(AppR.string.log_exported)
                                        )
                                    }
                                }.onFailure { error ->
                                    withContext(Dispatchers.Main) {
                                        AppFeedback.show(
                                            context = this@MainActivity,
                                            message = getString(
                                                AppR.string.log_export_failed,
                                                error.message
                                            ),
                                            duration = SnackbarDuration.Long
                                        )
                                    }
                                }
                            }
                        }
                        var startupCrashReportReadCompleted by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            pendingStartupCrashReport =
                                startupCrashReportManager.readPendingReport()
                            startupCrashReportReadCompleted = true
                        }
                        LaunchedEffect(Unit) {
                            handleIncomingIntent(intent)
                        }
                        SideEffect {
                            val controller = WindowInsetsControllerCompat(window, window.decorView)
                            controller.isAppearanceLightStatusBars = !useLightSystemBarIcons
                            controller.isAppearanceLightNavigationBars = !useLightSystemBarIcons
                            window.applyMainWindowCaptionAppearance(useLightSystemBarIcons)
                            window.applyNeriSystemBarTransparency()
                        }

                        var playedEntrance by rememberSaveable { mutableStateOf(false) }
                        LaunchedEffect(Unit) { playedEntrance = true }

                        // 拾光音乐 W1 动态启动页：展示 2 秒（黑胶旋转 + 文字浮现），与白底扁平-动态预览一致
                        var showAnimatedSplash by rememberSaveable { mutableStateOf(true) }
                        LaunchedEffect(Unit) {
                            delay(2_000L.milliseconds)
                            showAnimatedSplash = false
                        }

                        val stage = remember(
                            disclaimerAccepted,
                            startupOnboardingCompleted,
                            pendingDisclaimerAccepted,
                            startupSettingsReadTimedOut
                        ) {
                            StartupStageResolver.resolve(
                                disclaimerAccepted = resolveStartupSetting(
                                    disclaimerAccepted,
                                    startupSettingsReadTimedOut
                                ),
                                startupOnboardingCompleted = resolveStartupSetting(
                                    startupOnboardingCompleted,
                                    startupSettingsReadTimedOut
                                ),
                                pendingDisclaimerAccepted = pendingDisclaimerAccepted
                            )
                        }
                        var hasDisplayedDisclaimer by rememberSaveable { mutableStateOf(false) }
                        var previousStartupStage by remember { mutableStateOf<StartupStage?>(null) }
                        var showStartupLoadingIndicator by rememberSaveable {
                            mutableStateOf(false)
                        }
                        LaunchedEffect(stage) {
                            if (stage == StartupStage.Loading) {
                                val elapsedMs =
                                    SystemClock.elapsedRealtime() - startupLoadingStartedAtMs
                                val remainingMs = (
                                        STARTUP_LOADING_INDICATOR_DELAY_MILLIS - elapsedMs
                                        ).coerceAtLeast(0L)
                                if (remainingMs > 0L) {
                                    delay(remainingMs.milliseconds)
                                }
                                if (stage == StartupStage.Loading) {
                                    showStartupLoadingIndicator = shouldShowStartupLoadingIndicator(
                                        SystemClock.elapsedRealtime() - startupLoadingStartedAtMs
                                    )
                                }
                                return@LaunchedEffect
                            }
                            showStartupLoadingIndicator = false
                            if (stage == StartupStage.Disclaimer) {
                                hasDisplayedDisclaimer = true
                            }
                            previousStartupStage = stage
                            if (!shouldKeepSystemSplash(stage)) {
                                withFrameNanos { }
                                AppStartupWorkGate.markInteractiveContentReady()
                            }
                        }
                        val pendingMobileDataDownloadInterruptionRequest by
                        GlobalDownloadManager.mobileDataDownloadInterruptionRequest.collectAsStateWithLifecycle()
                        val rootLifecycleOwner = LocalLifecycleOwner.current
                        var hasShownTokenWarning by rememberSaveable { mutableStateOf(false) }
                        var showTokenWarningDialog by rememberSaveable { mutableStateOf(false) }
                        var startupTokenWarningCheckCompleted by remember { mutableStateOf(false) }
                        LaunchedEffect(stage, rootLifecycleOwner.lifecycle) {
                            if (stage != StartupStage.Main) {
                                return@LaunchedEffect
                            }
                            StartupDownloadRecoveryCoordinator(
                                context = this@MainActivity,
                                awaitResumed = {
                                    while (!rootLifecycleOwner.lifecycle.currentState.isAtLeast(
                                            Lifecycle.State.RESUMED
                                        )
                                    ) {
                                        delay(100L.milliseconds)
                                    }
                                }
                            ).requestWhenMainReady()
                        }
                        LaunchedEffect(stage, rootLifecycleOwner.lifecycle) {
                            if (stage != StartupStage.Main) {
                                return@LaunchedEffect
                            }
                            delay(STARTUP_STAGE_CONTENT_DELAY_MILLIS.milliseconds)
                            rootLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                                val warningResult =
                                    startupSyncWarningCoordinator.check(hasShownTokenWarning)
                                hasShownTokenWarning = warningResult.hasShownWarning

                                if (warningResult.showWarning) {
                                    NPLogger.d("MainActivity", "显示 GitHub 配置警告")
                                    showTokenWarningDialog = true
                                }
                                startupTokenWarningCheckCompleted = true
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = stage,
                            transitionSpec = {
                                val enter = fadeIn(
                                    animationSpec = tween(420, easing = FastOutSlowInEasing)
                                ) + scaleIn(
                                    initialScale = 0.97f,
                                    animationSpec = tween(560, easing = FastOutSlowInEasing)
                                ) + slideInVertically(
                                    animationSpec = tween(
                                        durationMillis = STARTUP_STAGE_ENTER_DURATION_MILLIS,
                                        easing = FastOutSlowInEasing
                                    ),
                                    initialOffsetY = { fullHeight ->
                                        if (playedEntrance) fullHeight / 7 else fullHeight / 16
                                    }
                                )

                                val exit = fadeOut(
                                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                                ) + scaleOut(
                                    targetScale = 1.015f,
                                    animationSpec = tween(420, easing = FastOutSlowInEasing)
                                ) + slideOutVertically(
                                    animationSpec = tween(
                                        durationMillis = 420,
                                        easing = FastOutSlowInEasing
                                    ),
                                    targetOffsetY = { -it / 14 }
                                )

                                enter togetherWith exit using SizeTransform(clip = false)
                            },
                            label = "AppStageTransition"
                        ) { current ->
                            StartupStageContentGate(
                                stage = current,
                                previousStage = previousStartupStage,
                                disclaimerWasShown = hasDisplayedDisclaimer || pendingDisclaimerAccepted
                            ) {
                                when (current) {
                                    StartupStage.Loading -> {
                                        if (showStartupLoadingIndicator) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator()
                                            }
                                        } else {
                                            Box(modifier = Modifier.fillMaxSize())
                                        }
                                    }

                                    StartupStage.Disclaimer -> {
                                        val scope = rememberCoroutineScope()
                                        DisclaimerScreen(
                                            onAgree = {
                                                pendingDisclaimerAccepted = true
                                                scope.launch {
                                                    runCatching {
                                                        settingsRepository.setDisclaimerAccepted(
                                                            true
                                                        )
                                                    }.onFailure { error ->
                                                        pendingDisclaimerAccepted = false
                                                        NPLogger.e(
                                                            "MainActivity",
                                                            "accept disclaimer failed",
                                                            error
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                    }

                                    StartupStage.Onboarding -> {
                                        StartupOnboardingScreen(
                                            onLanguageChanged = { selectedAppLanguage = it }
                                        )
                                    }

                                    StartupStage.Main -> {
                                        // 弹窗状态管理和事件监听
                                        var showDialog by remember { mutableStateOf(false) }
                                        var dialogMessage by remember { mutableStateOf("") }
                                        var showErrorDialog by remember { mutableStateOf(false) }
                                        var errorTitle by remember { mutableStateOf("") }
                                        var errorMessage by remember { mutableStateOf("") }
                                        val lifecycleOwner = LocalLifecycleOwner.current
                                        // 初始化异常处理器事件监听
                                        LaunchedEffect(Unit) {
                                            ExceptionHandler.errorEvents.collect { event ->
                                                errorTitle = event.title
                                                errorMessage = event.message
                                                showErrorDialog = true
                                            }
                                        }

                                        LaunchedEffect(lifecycleOwner.lifecycle) {
                                            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                                                PlayerManager.playerEventFlow.collect { event ->
                                                    when (val presentation = playerEventPresentation(event)) {
                                                        is PlayerEventPresentation.Dialog -> {
                                                            dialogMessage = presentation.message
                                                            showDialog = true
                                                        }

                                                        is PlayerEventPresentation.Notice ->
                                                            AppFeedback.show(this@MainActivity, presentation.message)
                                                    }
                                                }
                                            }
                                        }

                                        if (showDialog) {
                                            AlertDialog(
                                                onDismissRequest = { showDialog = false },
                                                title = { Text(stringResource(AppR.string.dialog_hint)) },
                                                text = { Text(dialogMessage) },
                                                confirmButton = {
                                                    TextButton(onClick = {
                                                        showDialog = false
                                                    }) {
                                                        Text(stringResource(CoreCommonR.string.action_confirm))
                                                    }
                                                },
                                                dismissButton = null
                                            )
                                        }

                                        // 异常错误弹窗
                                        if (showErrorDialog) {
                                            AlertDialog(
                                                onDismissRequest = { showErrorDialog = false },
                                                title = { Text(errorTitle) },
                                                text = { Text(errorMessage) },
                                                confirmButton = {
                                                    TextButton(onClick = {
                                                        showErrorDialog = false
                                                    }) {
                                                        Text(stringResource(CoreCommonR.string.action_confirm))
                                                    }
                                                }
                                            )
                                        }

                                        val externalStartupDialogsAvailable = startupCrashReportReadCompleted &&
                                            startupTokenWarningCheckCompleted &&
                                            pendingStartupCrashReport == null &&
                                            !showTokenWarningDialog &&
                                            pendingMobileDataDownloadInterruptionRequest == null &&
                                            !showDialog && !showErrorDialog
                                        var appGlobalDialogVisible by remember { mutableStateOf(true) }
                                        // 拾光音乐：外部打开 .js 音乐源时的二次确认弹窗
                                        val pendingLxScript by lxScriptImportFlow
                                            .collectAsStateWithLifecycle()
                                        pendingLxScript?.let { request ->
                                            LxScriptImportConfirmDialog(
                                                request = request,
                                                onConfirm = { importPendingLxScript(request) },
                                                onDismiss = { pendingLxScriptImport.value = null }
                                            )
                                        }
                                        NeriApp(
                                            initialThemeSnapshot = startupThemeSnapshot,
                                            initialStartDestinationSnapshot =
                                                startupStartDestinationSnapshot,
                                            launcherShortcutRequestFlow = launcherShortcutRequestFlow,
                                            onLauncherShortcutRequestConsumed =
                                                ::clearLauncherShortcutRequest,
                                            voicePlayRequestFlow = voicePlayRequestFlow,
                                            onVoicePlayRequestConsumed = ::clearVoicePlayRequest,
                                            settingsPageRequestFlow = pendingSettingsPageRequest.asStateFlow(),
                                            onSettingsPageRequestConsumed = {
                                                pendingSettingsPageRequest.value = null
                                            },
                                            onIsDarkChanged = { isDark ->
                                                // 主题切换时保留窗口底色与内容主题一致
                                                window.applyMainWindowBackground(isDark || isNowPlayingVisible)
                                            },
                                            onNowPlayingVisibilityChanged = { visible ->
                                                isNowPlayingVisible = visible
                                                window.applyMainWindowBackground(useDark || visible)
                                            },
                                            onNowPlayingOpenChanged = { open ->
                                                nowPlayingOrientationState =
                                                    nowPlayingOrientationState.onPlayerOpenChanged(open)
                                                applyNowPlayingOrientation()
                                            },
                                            onPhoneLandscapeBack = {
                                                nowPlayingOrientationState =
                                                    nowPlayingOrientationState.returnToPortrait()
                                                applyNowPlayingOrientation()
                                            },
                                            onGlobalDialogVisibilityChanged = {
                                                appGlobalDialogVisible = it
                                            },
                                            canShowGlobalDialogs = externalStartupDialogsAvailable &&
                                                appGlobalDialogVisible,
                                            onLanguageChanged = { language ->
                                                selectedAppLanguage = language
                                            }
                                        )
                                        val startupDialogsAvailable = externalStartupDialogsAvailable &&
                                            !appGlobalDialogVisible
                                        val debugBuildWarningPending = startupDebugBuildWarningPrompt(
                                            canShowDialog = startupDialogsAvailable
                                        )
                                        val previewThemePromptPending = startupPreviewThemePrompt(
                                            canShowDialog = startupDialogsAvailable && !debugBuildWarningPending
                                        )
                                        StartupSyncUpgradePrompt(
                                            canShowDialog = startupDialogsAvailable &&
                                                !debugBuildWarningPending && !previewThemePromptPending
                                        )
                                    }
                                }
                            }
                        }

                        pendingMobileDataDownloadInterruptionRequest?.let { request ->
                            MobileDataDownloadInterruptionDialog(
                                request = request,
                                onContinue = {
                                    GlobalDownloadManager.continueDownloadsOnMobileData(
                                        this@MainActivity,
                                        request
                                    )
                                },
                                onWaitWifi = {
                                    GlobalDownloadManager.waitDownloadsForWifi(request)
                                },
                                onCancelAll = {
                                    GlobalDownloadManager.cancelAllDownloadsForMobileData(request)
                                }
                            )
                        }

                        if (showTokenWarningDialog) {
                            GitHubSyncWarningDialog(
                                onConfirm = {
                                    showTokenWarningDialog = false
                                },
                                onDismissReminder = {
                                    showTokenWarningDialog = false
                                    startupScope.launch {
                                        startupSyncWarningCoordinator.dismissReminder()
                                    }
                                }
                            )
                        }

                        pendingStartupCrashReport?.let { report ->
                            StartupCrashReportDialog(
                                report = report,
                                onCopy = {
                                    startupScope.launch(Dispatchers.IO) {
                                        val fullContent =
                                            startupCrashReportManager.readFullReport(report.file)
                                                ?: report.previewContent
                                        withContext(Dispatchers.Main) {
                                            if (fullContent.isNotBlank()) {
                                                val messageRes = when (
                                                    val result =
                                                        clipboardManager?.copyPlainTextSafely(
                                                            label = "crash_report",
                                                            text = fullContent
                                                        )
                                                ) {
                                                    is ClipboardCopyResult.Copied -> if (result.wasTruncated) {
                                                        CoreCommonR.string.toast_copy_truncated
                                                    } else {
                                                        AppR.string.log_copied
                                                    }

                                                    ClipboardCopyResult.TransactionTooLarge,
                                                    null -> CoreCommonR.string.toast_copy_failed
                                                }
                                                AppFeedback.show(
                                                    context = this@MainActivity,
                                                    message = getString(messageRes)
                                                )
                                            } else {
                                                AppFeedback.show(
                                                    context = this@MainActivity,
                                                    message = getString(AppR.string.log_cannot_read)
                                                )
                                            }
                                        }
                                    }
                                },
                                onExport = {
                                    exportCrashReportLauncher.launch(report.file.name)
                                },
                                onClose = {
                                    startupCrashReportManager.clearPendingReport()
                                    pendingStartupCrashReport = null
                                }
                            )
                        }
                    }
                        if (showAnimatedSplash) {
                            AnimatedSplashScreen()
                        }
                    }
                }
            }
        }

        scheduleStartupSyncIfNeeded()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        // 旋转只更新现有 Compose 页面，保留底层内容和返回层级
        super.onConfigurationChanged(newConfig)
        applyNowPlayingOrientation()
        applyNavigationBarVisibility()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(STATE_NOW_PLAYING_OPEN, nowPlayingOrientationState.playerOpen)
        outState.putBoolean(STATE_PLAYER_PORTRAIT_REQUESTED, nowPlayingOrientationState.portraitRequested)
        super.onSaveInstanceState(outState)
    }

    private fun applyNowPlayingOrientation() {
        val orientation = nowPlayingOrientationState.requestedOrientation(
            resources.configuration.smallestScreenWidthDp
        )
        if (requestedOrientation != orientation) requestedOrientation = orientation
    }

    private fun applyNavigationBarVisibility() {
        window.applyNeriSystemBarTransparency()
        val configuration = resources.configuration
        val hideNavigationBar = shouldHideTabletNavigationBar(
            smallestScreenWidthDp = configuration.smallestScreenWidthDp,
            isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
            safeModeActive = safeModeActive
        )
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        // 隐藏导航栏时仍允许侧边返回，避免平板首滑只唤出系统栏
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        if (hideNavigationBar) {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        }
    }

    private fun observeImeDismissal() {
        var imeVisible = false
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { view, insets ->
            val wasImeVisible = imeVisible
            imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            // 同窗口键盘关闭不一定改变焦点，只在关闭转换后恢复导航策略
            if (wasImeVisible && !imeVisible) {
                view.post {
                    if (!isDestroyed && hasWindowFocus()) applyNavigationBarVisibility()
                }
            }
            ViewCompat.onApplyWindowInsets(view, insets)
        }
    }

    private fun restoreFromSafeMode() {
        runCatching {
            SafeModeRecoveryCoordinator(
                initializeNormalComponents = {
                    (application as? TimbreApplication)?.initializeNormalComponents()
                },
                restoreNormalStartup = {
                    SafeModeManager.restoreNormalStartup(this)
                }
            ).restore()
            val restartIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            startActivity(restartIntent)
            finish()
        }.onFailure { error ->
            AppFeedback.show(
                context = this,
                message = getString(
                    AppR.string.safe_mode_restore_failed,
                    error.message ?: error.javaClass.simpleName
                ),
                duration = SnackbarDuration.Long
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (safeModeActive) {
            setIntent(intent)
            return
        }
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        applyNavigationBarVisibility()
        if (safeModeActive) {
            return
        }
        startPendingExternalAudioServiceIfNeeded()
    }

    override fun onStop() {
        if (!safeModeActive) {
            PlayerManager.flushPlaybackStatsAsync("activity_stop")
        }
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyNavigationBarVisibility()
        if (safeModeActive) {
            return
        }
        if (hasFocus) {
            startPendingExternalAudioServiceIfNeeded()
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (handleVoicePlayIntent(intent)) return
        if (handleLauncherShortcutIntent(intent)) return
        if (handlePlayFromSearchIntent(intent)) return
        if (handleLxScriptIntent(intent)) return
        handleExternalAudioIntent(intent)
    }

    /**
     * 灵动智擎语音点播深链：`timbre://voice?action=play&q=歌名`。
     *
     * 和系统 MEDIA_PLAY_FROM_SEARCH 只开探索页不同，这条是自家语音助手专用：
     * 带着搜索词进探索页，搜到第一首匹配的歌直接起播。
     */
    private fun handleVoicePlayIntent(intent: Intent?): Boolean {
        if (intent?.action != Intent.ACTION_VIEW) return false
        val request = parseVoicePlayUri(intent.data) ?: return false
        pendingVoicePlayRequest.value = request.copy(token = ++voicePlayRequestToken)
        setIntent(Intent(this, MainActivity::class.java))
        return true
    }

    private fun clearVoicePlayRequest(request: VoicePlayRequest) {
        if (pendingVoicePlayRequest.value?.token == request.token) {
            pendingVoicePlayRequest.value = null
        }
    }

    /**
     * 系统「播放音乐 / 播放某首歌」入口（语音助手、桌面音乐组件）。
     *
     * 只把应用带到探索页（搜索页），不做自动搜索与播放：
     * 跨平台搜索加换源播放要先定音源，自动播放容易播到不想要的结果。
     */
    private fun handlePlayFromSearchIntent(intent: Intent?): Boolean {
        if (intent?.action != MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) return false
        return handleLauncherShortcutIntent(Intent(ACTION_LAUNCHER_SHORTCUT_EXPLORE))
    }

    /**
     * 拾光音乐：处理“用拾光音乐打开 .js 音乐源”。
     *
     * 只在 ACTION_VIEW 且看起来是脚本时接管；这里只解析元信息并弹出确认框，
     * 真正的读取与导入由用户确认后在后台协程里做，避免阻塞主线程。
     */
    private fun handleLxScriptIntent(intent: Intent?): Boolean {
        if (intent?.action != Intent.ACTION_VIEW) return false
        val uri = intent.data ?: return false
        if (!LxScriptImporter.looksLikeScript(this, uri, intent.type)) return false
        if (pendingLxScriptImport.value != null) return true

        val displayName = queryDisplayName(uri) ?: "lx-source.js"
        val sizeBytes = queryFileSize(uri)
        val replacesExisting =
            AppContainer.lxSourceRepository.hasScriptNamed(displayName)
        pendingLxScriptImport.value = PendingLxScriptImport(
            uri = uri,
            displayName = displayName,
            sizeBytes = sizeBytes,
            replacesExisting = replacesExisting
        )
        setIntent(Intent(this, MainActivity::class.java))
        return true
    }

    private fun queryDisplayName(uri: android.net.Uri): String? =
        runCatching {
            contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun queryFileSize(uri: android.net.Uri): Long =
        runCatching {
            contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else -1L
            } ?: -1L
        }.getOrDefault(-1L)

    /**
     * 用户确认后导入脚本：读文件 → LX 仓库导入（同名覆盖）→ 提示结果。
     * 导入内部会跑 QuickJS 初始化，可能耗时数秒，必须放后台。
     */
    private fun importPendingLxScript(request: PendingLxScriptImport) {
        pendingLxScriptImport.value = null
        val context = applicationContext
        AppContainer.launchBackgroundIo {
            val result = runCatching {
                val (name, text) = LxScriptImporter.readScript(context, request.uri)
                LxScriptImporter.import(
                    repository = AppContainer.lxSourceRepository,
                    name = name,
                    scriptText = text
                )
            }
            result.fold(
                onSuccess = { imported ->
                    val message = when {
                        !imported.succeeded -> imported.errorMessage
                            ?: getString(CoreCommonR.string.settings_lx_state_fail)
                        imported.replaced -> getString(
                            CoreCommonR.string.settings_lx_import_replaced,
                            imported.item.name
                        )
                        else -> getString(CoreCommonR.string.settings_lx_imported)
                    }
                    AppFeedback.showToast(context, message)
                    if (imported.succeeded) {
                        // 导入成功：把用户带到 LX 源管理页，直接看到新脚本
                        pendingSettingsPageRequest.value =
                            moe.ouom.neriplayer.data.model.navigation.SettingsPageTarget.LxSources
                    }
                },
                onFailure = { error ->
                    AppFeedback.showToast(
                        context,
                        error.message
                            ?: getString(CoreCommonR.string.settings_lx_import_failed)
                    )
                }
            )
        }
    }

    private fun handleLauncherShortcutIntent(intent: Intent?): Boolean {
        val action = launcherShortcutActionFromIntentAction(intent?.action) ?: return false
        pendingLauncherShortcutRequest.value = LauncherShortcutRequest(
            token = ++launcherShortcutRequestToken,
            action = action
        )
        setIntent(Intent(this, MainActivity::class.java))
        return true
    }

    private fun clearLauncherShortcutRequest(request: LauncherShortcutRequest) {
        if (pendingLauncherShortcutRequest.value?.token == request.token) {
            pendingLauncherShortcutRequest.value = null
        }
    }

    @SuppressLint("ObsoleteSdkInt")
    private fun startPendingExternalAudioServiceIfNeeded() {
        val pendingStart = pendingExternalAudioServiceStart ?: return
        val isDestroyed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed
        if (
            !canUseDirectPlaybackServiceStart(
                isFinishing = isFinishing,
                isDestroyed = isDestroyed,
                lifecycleState = lifecycle.currentState,
                hasWindowFocus = hasWindowFocus()
            )
        ) {
            return
        }
        if (pendingStart.requestToken != externalAudioRequestToken) {
            pendingExternalAudioServiceStart = null
            return
        }
        val started = AudioPlayerService.startSyncService(
            this,
            pendingStart.source,
            forceForeground = pendingStart.forceForeground
        )
        if (started) {
            NPLogger.d(
                "MainActivity",
                "Retried audio service start after activity resumed: source=${pendingStart.source}"
            )
            pendingExternalAudioServiceStart = null
        }
    }

    private fun scheduleExternalAudioMetadataHydration(
        requestToken: Long,
        quickSong: moe.ouom.neriplayer.data.model.SongItem
    ) {
        externalAudioMetadataHydrationJob?.cancel()
        externalAudioMetadataHydrationJob = lifecycleScope.launch {
            delay(1200L.milliseconds)
            if (requestToken != externalAudioRequestToken) {
                return@launch
            }
            val detailedSong = withContext(Dispatchers.IO) {
                runCatching {
                    LocalMediaSupport.inspect(this@MainActivity, quickSong)
                        ?.let(LocalMediaSupport::toSongItem)
                }.getOrElse {
                    NPLogger.w(
                        "MainActivity",
                        "External audio metadata hydration skipped: ${it.message}"
                    )
                    null
                }
            } ?: return@launch
            if (requestToken != externalAudioRequestToken) {
                return@launch
            }
            PlayerManager.hydrateSongMetadata(
                originalSong = quickSong,
                updatedSong = LocalAudioImportManager.mergeImportedSongMetadata(
                    quickSong = quickSong,
                    detailedSong = detailedSong
                )
            )
        }
    }

    private fun scheduleStartupSyncIfNeeded() {
        val appContext = applicationContext
        AppContainer.launchBackgroundIo {
            StartupSyncScheduler(
                context = appContext,
                ioDispatcher = Dispatchers.IO
            ).scheduleIfNeeded()
        }
    }

    private fun handleExternalAudioIntent(intent: Intent?) {
        val action = intent?.action ?: return
        val uriList: List<Uri> = when (action) {
            Intent.ACTION_VIEW -> intent.data?.let(::listOf) ?: emptyList()
            Intent.ACTION_SEND -> getSharedSingleUri(intent)?.let(::listOf) ?: emptyList()
            Intent.ACTION_SEND_MULTIPLE -> getSharedMultipleUris(intent)
            else -> emptyList()
        }
        if (uriList.isEmpty()) return

        externalAudioImportJob?.cancel()
        externalAudioMetadataHydrationJob?.cancel()
        val requestToken = ++externalAudioRequestToken
        pendingExternalAudioServiceStart = null
        setIntent(Intent(this, MainActivity::class.java))

        externalAudioImportJob = lifecycleScope.launch {
            try {
                val result = LocalAudioImportManager.importExternalSongs(this@MainActivity, uriList)
                if (requestToken != externalAudioRequestToken) {
                    return@launch
                }
                if (result.songs.isNotEmpty()) {
                    PlayerPreloadedInitializer(application).initialize()
                    if (requestToken != externalAudioRequestToken) {
                        return@launch
                    }
                    PlayerManager.playPlaylist(result.songs, startIndex = 0)
                    result.songs.firstOrNull()?.let { firstSong ->
                        scheduleExternalAudioMetadataHydration(requestToken, firstSong)
                    }
                    // 让播放状态和 mini player 先稳定一帧，再拉起前台服务
                    delay(16L.milliseconds)
                    if (requestToken != externalAudioRequestToken) {
                        return@launch
                    }
                    NPLogger.d("MainActivity", "Starting audio service after external audio import")
                    val serviceStarted = AudioPlayerService.startSyncService(
                        this@MainActivity,
                        "external_audio_import",
                        forceForeground = true
                    )
                    if (!serviceStarted) {
                        pendingExternalAudioServiceStart = PendingAudioServiceStart(
                            requestToken = requestToken,
                            source = "external_audio_import",
                            forceForeground = true
                        )
                        NPLogger.w(
                            "MainActivity",
                            "Deferred audio service start until activity is resumed"
                        )
                    }
                }
            } catch (_: CancellationException) {
                // 只保留最新一次外部唤起请求
            }
        }
    }

    override fun onDestroy() {
        if (!safeModeActive) {
            PlayerManager.flushPlaybackStatsAsync("activity_destroy")
        }
        externalAudioImportJob?.cancel()
        externalAudioMetadataHydrationJob?.cancel()
        super.onDestroy()
        ExceptionHandler.cleanup()
    }

    @Suppress("DEPRECATION")
    private fun getSharedSingleUri(intent: Intent): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }

    @Suppress("DEPRECATION")
    private fun getSharedMultipleUris(intent: Intent): List<Uri> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
        }
    }
}

/* --------------------- 统一主题 --------------------- */

/**
 * 拾光音乐：导入外部 LX 脚本前的二次确认。
 * 脚本会被执行（QuickJS 求值），所以必须让用户明确确认文件与影响。
 */
@Composable
private fun LxScriptImportConfirmDialog(
    request: PendingLxScriptImport,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(CoreCommonR.string.lx_script_import_confirm_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(CoreCommonR.string.lx_script_import_confirm_name, request.displayName))
                if (request.sizeBytes > 0L) {
                    Text(
                        text = stringResource(
                            CoreCommonR.string.lx_script_import_confirm_size,
                            formatScriptSize(request.sizeBytes)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (request.replacesExisting) {
                    Text(
                        text = stringResource(CoreCommonR.string.lx_script_import_confirm_replace),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = stringResource(CoreCommonR.string.lx_script_import_confirm_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(CoreCommonR.string.lx_script_import_confirm_import))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(CoreCommonR.string.action_cancel))
            }
        }
    )
}

private fun formatScriptSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    if (bytes < 1024L * 1024L) return "${bytes / 1024L} KB"
    return String.format("%.1f MB", bytes / (1024.0 * 1024.0))
}

@Composable
fun NeriTheme(
    useDark: Boolean,
    useDynamic: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        else -> {
            if (useDark) darkColorScheme() else lightColorScheme()
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}

internal fun resolveStartupSetting(value: Boolean?, readTimedOut: Boolean): Boolean? {
    return value ?: false.takeIf { readTimedOut }
}

@Composable
private fun StartupCrashReportDialog(
    report: CrashReportStore.PendingCrashReport,
    onCopy: () -> Unit,
    onExport: () -> Unit,
    onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { },
        title = {
            Text(
                text = when (report.origin) {
                    CrashReportStore.CrashOrigin.Jvm ->
                        stringResource(AppR.string.startup_crash_report_title_jvm)

                    CrashReportStore.CrashOrigin.Native ->
                        stringResource(AppR.string.startup_crash_report_title_native)

                    CrashReportStore.CrashOrigin.Anr ->
                        stringResource(AppR.string.startup_crash_report_title_anr)

                    CrashReportStore.CrashOrigin.Unknown ->
                        stringResource(AppR.string.startup_crash_report_title)
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(
                        AppR.string.startup_crash_report_desc,
                        report.file.name
                    )
                )
                if (report.previewTruncated) {
                    Text(
                        text = stringResource(AppR.string.startup_crash_report_truncated),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(
                    text = report.previewContent.ifBlank {
                        stringResource(AppR.string.log_cannot_read)
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onCopy) {
                    Text(stringResource(AppR.string.debug_copy_all))
                }
                TextButton(onClick = onExport) {
                    Text(stringResource(AppR.string.log_export))
                }
                TextButton(onClick = onClose) {
                    Text(stringResource(CoreCommonR.string.action_close))
                }
            }
        },
        dismissButton = null
    )
}

@Composable
fun DisclaimerScreen(
    onAgree: () -> Unit,
    initialCountdownSeconds: Int = 5
) {    StartupDisclaimerContent(
        onAgree = onAgree,
        initialCountdownSeconds = initialCountdownSeconds
    )
}

// 拾光音乐 W1 动态启动图：白底 + 旋转黑胶 + 文字浮现 + 呼吸点，展示 2 秒后由 MainActivity 切走
@Composable
fun AnimatedSplashScreen() {
    val orange = Color(0xFFFF7A45)
    val ink = Color(0xFF1E1E28)
    val gray = Color(0xFF9A9AA5)
    val dotIdle = Color(0xFFE7E7EC)
    val transition = rememberInfiniteTransition(label = "splash")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_spin"
    )
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_pulse"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.foundation.Image(
                painter = painterResource(id = AppR.drawable.splash_logo_vector),
                contentDescription = null,
                modifier = Modifier
                    .size(170.dp)
                    .rotate(rotation)
            )
            Spacer(Modifier.height(44.dp))
            Text(
                text = stringResource(AppR.string.splash_app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = ink,
                letterSpacing = androidx.compose.ui.unit.TextUnit(8f, androidx.compose.ui.unit.TextUnitType.Sp)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(AppR.string.splash_app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = gray,
                letterSpacing = androidx.compose.ui.unit.TextUnit(4f, androidx.compose.ui.unit.TextUnitType.Sp)
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 66.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .scale(pulse)
                    .background(orange, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(dotIdle, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(dotIdle, CircleShape)
            )
        }
    }
}
