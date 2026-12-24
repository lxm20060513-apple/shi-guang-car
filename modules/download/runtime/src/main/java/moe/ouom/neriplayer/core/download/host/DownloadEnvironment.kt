package moe.ouom.neriplayer.core.download.host

import android.content.Context
import okhttp3.OkHttpClient

interface DownloadEnvironment {
    val applicationContext: Context
    val sharedOkHttpClient: OkHttpClient
    val instrumentationTestActive: Boolean

    suspend fun mobileDataHighRiskPromptEnabled(): Boolean
    suspend fun awaitInteractiveContent()
    fun scheduleQuarantineRecovery(context: Context)
}
