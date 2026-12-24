package moe.ouom.neriplayer.ui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
import moe.ouom.neriplayer.ui.component.overlay.DensityScaledAlertDialog as AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import moe.ouom.neriplayer.common.R as CoreCommonR
import moe.ouom.neriplayer.core.download.GlobalDownloadManager
import moe.ouom.neriplayer.data.local.media.displayName
import moe.ouom.neriplayer.data.model.traffic.TrafficNetworkType
import moe.ouom.neriplayer.R as AppR
import androidx.compose.material3.TextButton

internal fun trafficRiskNetworkLabelResource(networkType: TrafficNetworkType): Int = when (networkType) {
    TrafficNetworkType.ROAMING -> CoreCommonR.string.traffic_risk_network_roaming
    TrafficNetworkType.MOBILE -> CoreCommonR.string.traffic_risk_network_mobile
    TrafficNetworkType.WIFI -> CoreCommonR.string.traffic_risk_network_wifi
}

internal fun formatTrafficRiskDownloadMessage(
    request: GlobalDownloadManager.TrafficRiskDownloadRequest,
    networkLabel: String,
    singleMessage: (networkLabel: String, songName: String) -> String,
    batchMessage: (songCount: Int, networkLabel: String) -> String
): String = if (request.songCount <= 1) {
    singleMessage(networkLabel, request.songs.firstOrNull()?.displayName().orEmpty())
} else {
    batchMessage(request.songCount, networkLabel)
}

@Composable
private fun trafficRiskDownloadMessage(
    request: GlobalDownloadManager.TrafficRiskDownloadRequest,
    networkLabel: String
): String {
    val resources = LocalResources.current
    return formatTrafficRiskDownloadMessage(
        request = request,
        networkLabel = networkLabel,
        singleMessage = { network, songName ->
            resources.getString(CoreCommonR.string.traffic_risk_download_single_message, network, songName)
        },
        batchMessage = { count, network ->
            resources.getQuantityString(
                AppR.plurals.traffic_risk_download_batch_message, count, network, count
            )
        }
    )
}

@Composable
internal fun TrafficRiskDownloadDialog(
    request: GlobalDownloadManager.TrafficRiskDownloadRequest,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val networkLabel = stringResource(trafficRiskNetworkLabelResource(request.networkType))
    val message = trafficRiskDownloadMessage(request, networkLabel)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(CoreCommonR.string.traffic_risk_download_title)) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(CoreCommonR.string.traffic_risk_download_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(CoreCommonR.string.action_cancel))
            }
        }
    )
}

@Composable
internal fun MobileDataDownloadInterruptionDialog(
    request: GlobalDownloadManager.MobileDataDownloadInterruptionRequest,
    onContinue: () -> Unit,
    onWaitWifi: () -> Unit,
    onCancelAll: () -> Unit
) {
    val networkLabel = stringResource(trafficRiskNetworkLabelResource(request.networkType))

    AlertDialog(
        onDismissRequest = onWaitWifi,
        title = { Text(stringResource(CoreCommonR.string.mobile_data_download_interruption_title)) },
        confirmButton = {},
        dismissButton = {},
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    pluralStringResource(
                        AppR.plurals.mobile_data_download_interruption_message,
                        request.taskCount,
                        networkLabel,
                        request.taskCount
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onWaitWifi) {
                        Text(stringResource(CoreCommonR.string.mobile_data_download_wait_wifi))
                    }
                    TextButton(onClick = onContinue) {
                        Text(stringResource(CoreCommonR.string.traffic_risk_download_confirm))
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentWidth(Alignment.End)
                ) {
                    TextButton(onClick = onCancelAll) {
                        Text(
                            stringResource(CoreCommonR.string.mobile_data_download_cancel_all),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    )
}
