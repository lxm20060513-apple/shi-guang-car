package moe.ouom.neriplayer.core.integration.download

import android.content.Context
import moe.ouom.neriplayer.core.di.AppContainer
import moe.ouom.neriplayer.core.download.host.DownloadEnvironment
import moe.ouom.neriplayer.core.startup.AppStartupWorkGate
import moe.ouom.neriplayer.core.startup.LegacyJsonCleanupScheduler
import moe.ouom.neriplayer.core.startup.app.InstrumentationTestRuntime

internal object AndroidDownloadEnvironment : DownloadEnvironment {
    override val applicationContext get() = AppContainer.applicationContext
    override val sharedOkHttpClient get() = AppContainer.sharedOkHttpClient
    override val instrumentationTestActive get() = InstrumentationTestRuntime.isActive

    // 车机版已删除流量提醒设置；下载切到移动数据时仍弹确认，避免 Wi-Fi 绑定任务无声卡住
    override suspend fun mobileDataHighRiskPromptEnabled(): Boolean = true

    override suspend fun awaitInteractiveContent() {
        AppStartupWorkGate.awaitInteractiveContentOrTimeout()
    }

    override fun scheduleQuarantineRecovery(context: Context) {
        LegacyJsonCleanupScheduler.scheduleQuarantineRecovery(context)
    }
}
