package moe.ouom.neriplayer.ui.screen.tab

import androidx.compose.runtime.mutableIntStateOf
import moe.ouom.neriplayer.ui.i18n.UiText
import androidx.compose.runtime.mutableStateOf
import moe.ouom.neriplayer.common.R as CoreCommonR
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.SettingsAccountAuthController
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.SettingsAuthDialogState
import moe.ouom.neriplayer.ui.screen.tab.settings.auth.SettingsAccountPlatform
import moe.ouom.neriplayer.ui.viewmodel.auth.BiliAuthEvent
import moe.ouom.neriplayer.ui.viewmodel.auth.BiliAuthViewModel
import moe.ouom.neriplayer.ui.viewmodel.debug.NeteaseAuthEvent
import moe.ouom.neriplayer.ui.viewmodel.debug.NeteaseAuthViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions

class SettingsAccountAuthControllerTest {
    private val neteaseVm = mock(NeteaseAuthViewModel::class.java)
    private val biliVm = mock(BiliAuthViewModel::class.java)
    private val dialogs = SettingsAuthDialogState(
        biliTab = mutableIntStateOf(0),
        neteaseTab = mutableIntStateOf(0)
    )
    private val messages = mutableListOf<UiText?>()
    private val latestMessageAction = mutableStateOf<(UiText?) -> Unit>({ messages += it })
    private val controller = SettingsAccountAuthController(
        neteaseVm, biliVm, dialogs, latestMessageAction
    )

    @Test
    fun `platform login opens only its own sheet and resets its selected tab`() {
        listOf(
            SettingsAccountPlatform.Netease,
            SettingsAccountPlatform.Bilibili
        ).forEach { platform ->
            dialogs.showNeteaseSheet = false
            dialogs.showBiliSheet = false
            dialogs.neteaseTab.intValue = 2
            dialogs.biliTab.intValue = 3

            controller.actions.openPlatformLogin(platform)

            assertEquals(platform == SettingsAccountPlatform.Netease, dialogs.showNeteaseSheet)
            assertEquals(platform == SettingsAccountPlatform.Bilibili, dialogs.showBiliSheet)
            assertEquals(if (platform == SettingsAccountPlatform.Netease) 0 else 2, dialogs.neteaseTab.intValue)
            assertEquals(if (platform == SettingsAccountPlatform.Bilibili) 0 else 3, dialogs.biliTab.intValue)
        }
        assertEquals(listOf<UiText?>(null, null), messages)
        verifyNoInteractions(neteaseVm, biliVm)
    }

    @Test
    fun `platform saved authorization opens only its own management dialog`() {
        listOf(
            SettingsAccountPlatform.Netease,
            SettingsAccountPlatform.Bilibili
        ).forEach { platform ->
            dialogs.showNeteaseSavedCookieDialog = false
            dialogs.showBiliSavedCookieDialog = false

            controller.actions.openPlatformSavedAuthorization(platform)

            assertEquals(platform == SettingsAccountPlatform.Netease, dialogs.showNeteaseSavedCookieDialog)
            assertEquals(platform == SettingsAccountPlatform.Bilibili, dialogs.showBiliSavedCookieDialog)
            assertFalse(dialogs.showNeteaseSheet)
            assertFalse(dialogs.showBiliSheet)
        }
        assertEquals(listOf<UiText?>(null, null), messages)
        verifyNoInteractions(neteaseVm, biliVm)
    }

    @Test
    fun `unavailable qq platform does not open a dialog or clear an existing message`() {
        messages += UiText.Literal("retained")
        dialogs.neteaseTab.intValue = 2
        dialogs.biliTab.intValue = 3

        controller.actions.openPlatformLogin(SettingsAccountPlatform.QqMusic)
        controller.actions.openPlatformSavedAuthorization(SettingsAccountPlatform.QqMusic)

        assertFalse(dialogs.showNeteaseSheet)
        assertFalse(dialogs.showBiliSheet)
        assertFalse(dialogs.showNeteaseSavedCookieDialog)
        assertFalse(dialogs.showBiliSavedCookieDialog)
        assertEquals(2, dialogs.neteaseTab.intValue)
        assertEquals(3, dialogs.biliTab.intValue)
        assertEquals(listOf(UiText.Literal("retained")), messages)
        verifyNoInteractions(neteaseVm, biliVm)
    }

    @Test
    fun `login events own their sheet and success state`() {
        controller.actions.openNeteaseAtTab(2)
        controller.actions.openNeteaseSavedCookieDialog()
        controller.onNeteaseEvent(NeteaseAuthEvent.ShowSnack(UiText.Literal("netease error")))
        controller.onNeteaseEvent(NeteaseAuthEvent.AskConfirmSend("***1234"))
        assertEquals(2, dialogs.neteaseTab.intValue)
        assertTrue(dialogs.showNeteaseConfirmDialog)
        assertEquals("***1234", dialogs.confirmPhoneMasked)

        controller.onNeteaseEvent(NeteaseAuthEvent.LoginSuccess)
        assertFalse(dialogs.showNeteaseSheet)
        assertFalse(dialogs.showNeteaseSavedCookieDialog)
        assertEquals(CoreCommonR.string.settings_netease_login_success, dialogs.loginSuccessTitleRes)
        assertEquals(listOf(null, null, UiText.Literal("netease error"), null), messages)
        verify(neteaseVm).refreshAuthHealth()
        controller.actions.dismissLoginSuccess()
        assertEquals(null, dialogs.loginSuccessTitleRes)
    }

    @Test
    fun `bili actions keep their own tab and credentials`() {
        controller.actions.openBiliAtTab(1)
        controller.actions.openBiliSavedCookieDialog()
        controller.onBiliEvent(BiliAuthEvent.ShowSnack(UiText.Literal("bili error")))
        controller.onBiliEvent(BiliAuthEvent.LoginSuccess)
        assertEquals(1, dialogs.biliTab.intValue)
        assertFalse(dialogs.showBiliSheet)
        assertFalse(dialogs.showBiliSavedCookieDialog)
        assertEquals(CoreCommonR.string.settings_bili_login_success, dialogs.loginSuccessTitleRes)
        verify(biliVm).refreshAuthHealth()

        assertEquals(listOf(null, null, UiText.Literal("bili error"), null), messages)
    }

    @Test
    fun `saved credential logout closes only its own dialog`() {
        controller.actions.openNeteaseSavedCookieDialog()
        controller.actions.openBiliSavedCookieDialog()

        controller.actions.logoutNetease()
        controller.actions.logoutBili()

        assertFalse(dialogs.showNeteaseSavedCookieDialog)
        assertFalse(dialogs.showBiliSavedCookieDialog)
        verify(neteaseVm).clearCookies()
        verify(biliVm).clearCookies()
    }

    @Test
    fun `event callback uses the latest inline message recipient`() {
        val replacementMessages = mutableListOf<UiText?>()
        latestMessageAction.value = { replacementMessages += it }

        controller.onBiliEvent(BiliAuthEvent.ShowSnack(UiText.Literal("updated")))

        assertTrue(messages.isEmpty())
        assertEquals(listOf(UiText.Literal("updated")), replacementMessages)
    }
}
