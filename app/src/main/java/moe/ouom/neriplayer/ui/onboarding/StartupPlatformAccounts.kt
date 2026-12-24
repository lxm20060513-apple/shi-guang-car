package moe.ouom.neriplayer.ui.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import moe.ouom.neriplayer.common.R as CoreCommonR
import moe.ouom.neriplayer.core.di.AppContainer
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.SettingsAccountAuthorizationSnapshot
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.SettingsAccountCardUiState
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.SettingsAccountCardsContent
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.SettingsAccountPlatform
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.SettingsAccountProfile
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.SettingsAccountProfileRequest
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.SettingsAccountProfileState
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.hasValidSavedCookieHealth
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.loadBiliAccountProfile
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.loadNeteaseAccountProfile
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.rememberSettingsAccountProfile
import moe.ouom.neriplayer.ui.screen.tab.settings.component.InlineMessage
import moe.ouom.neriplayer.ui.screen.tab.settings.state.formatSyncTime
import moe.ouom.neriplayer.ui.viewmodel.auth.BiliAuthUiState
import moe.ouom.neriplayer.ui.viewmodel.debug.NeteaseAuthUiState
import moe.ouom.neriplayer.R as AppR

@Composable
internal fun StartupPlatformAccounts(
    biliState: BiliAuthUiState,
    neteaseState: NeteaseAuthUiState,
    isActive: Boolean,
    inlineMessage: String?,
    onInlineMessageChange: (String?) -> Unit,
    onLogin: (SettingsAccountPlatform) -> Unit,
    onManageSaved: (SettingsAccountPlatform) -> Unit
) {
    // 加密授权仓库首次访问留在 IO，避免平台步骤首次显示时阻塞绘制
    val biliAuthorizationFlow = remember {
        flow { emitAll(AppContainer.biliCookieRepo.cookieFlow) }
            .map { SettingsAccountAuthorizationSnapshot(it) }
            .distinctUntilChanged().flowOn(Dispatchers.IO)
    }
    val neteaseAuthorizationFlow = remember {
        flow { emitAll(AppContainer.neteaseCookieRepo.cookieFlow) }
            .map { SettingsAccountAuthorizationSnapshot(it) }
            .distinctUntilChanged().flowOn(Dispatchers.IO)
    }
    val emptyAuthorization = remember { SettingsAccountAuthorizationSnapshot(emptyMap()) }
    val biliAuthorization by biliAuthorizationFlow.collectAsStateWithLifecycle(initialValue = emptyAuthorization)
    val neteaseAuthorization by neteaseAuthorizationFlow.collectAsStateWithLifecycle(initialValue = emptyAuthorization)
    val profiles = rememberStartupAccountProfiles(
        neteaseRequest = SettingsAccountProfileRequest(
            neteaseState.hasSavedCookies, neteaseState.health.savedAt, neteaseAuthorization.identity
        ),
        biliRequest = SettingsAccountProfileRequest(
            biliState.hasSavedCookies, biliState.health.savedAt, biliAuthorization.identity
        ),
        isActive = isActive
    ) { platform ->
        when (platform) {
            SettingsAccountPlatform.Netease -> loadNeteaseAccountProfile(neteaseAuthorization)
            SettingsAccountPlatform.Bilibili -> loadBiliAccountProfile(biliAuthorization)
            SettingsAccountPlatform.QqMusic -> null
            SettingsAccountPlatform.Kugou -> null
            SettingsAccountPlatform.Kuwo -> null
            SettingsAccountPlatform.Qishui -> null
        }
    }
    StartupPlatformAccountsContent(
        accounts = listOf(
            SettingsAccountCardUiState(
                platform = SettingsAccountPlatform.Netease,
                hasSavedAuthorization = neteaseState.hasSavedCookies,
                authorizationComplete = hasValidSavedCookieHealth(neteaseState.health.state),
                savedAtLabel = startupAccountSavedAtText(neteaseState.health.savedAt),
                profile = profiles.netease.profile,
                profileLoading = profiles.netease.loading
            ),
            SettingsAccountCardUiState(
                platform = SettingsAccountPlatform.Bilibili,
                hasSavedAuthorization = biliState.hasSavedCookies,
                authorizationComplete = hasValidSavedCookieHealth(biliState.health.state),
                savedAtLabel = startupAccountSavedAtText(biliState.health.savedAt),
                profile = profiles.bili.profile,
                profileLoading = profiles.bili.loading
            ),
        ),
        inlineMessage = inlineMessage,
        onInlineMessageChange = onInlineMessageChange,
        onLogin = onLogin,
        onManageSaved = onManageSaved
    )
}

internal data class StartupAccountProfiles(
    val netease: SettingsAccountProfileState,
    val bili: SettingsAccountProfileState
)

@Composable
internal fun rememberStartupAccountProfiles(
    neteaseRequest: SettingsAccountProfileRequest,
    biliRequest: SettingsAccountProfileRequest,
    isActive: Boolean,
    loadProfile: suspend (SettingsAccountPlatform) -> SettingsAccountProfile?
): StartupAccountProfiles {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val active = isActive && lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    return StartupAccountProfiles(
        netease = rememberSettingsAccountProfile(neteaseRequest, active) {
            loadProfile(SettingsAccountPlatform.Netease)
        },
        bili = rememberSettingsAccountProfile(biliRequest, active) {
            loadProfile(SettingsAccountPlatform.Bilibili)
        },
    )
}

@Composable
internal fun StartupPlatformAccountsContent(
    accounts: List<SettingsAccountCardUiState>,
    inlineMessage: String?,
    onInlineMessageChange: (String?) -> Unit,
    onLogin: (SettingsAccountPlatform) -> Unit,
    onManageSaved: (SettingsAccountPlatform) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth().testTag("startupPlatformAccounts")) {
        StepHeader(
            icon = Icons.Outlined.Tune,
            title = stringResource(AppR.string.onboarding_platforms_title),
            description = stringResource(AppR.string.onboarding_platforms_desc)
        )
        Spacer(Modifier.height(18.dp))
        inlineMessage?.let {
            InlineMessage(text = it, onClose = { onInlineMessageChange(null) })
            Spacer(Modifier.height(14.dp))
        }
        SettingsAccountCardsContent(
            accounts = accounts,
            onLogin = onLogin,
            onManageSaved = onManageSaved,
            suppressInactiveNavigationSurface = true,
            fallbackColor = MaterialTheme.colorScheme.surfaceContainer
        )
        Spacer(Modifier.height(18.dp))
        HintCard(body = stringResource(AppR.string.onboarding_platforms_hint))
    }
}

@Composable
private fun startupAccountSavedAtText(savedAt: Long): String =
    if (savedAt > 0L) formatSyncTime(savedAt) else stringResource(CoreCommonR.string.time_just_now)
