package moe.ouom.neriplayer.data.local.database.entity.stats

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "traffic_stats_bucket",
    indices = [
        Index(
            value = ["day_start_at"],
            orders = [Index.Order.DESC],
            name = "index_traffic_stats_bucket_day"
        )
    ]
)
data class TrafficStatsBucketEntity(
    @androidx.room.PrimaryKey
    @ColumnInfo(name = "day_start_at")
    val dayStartAt: Long,
    @ColumnInfo(name = "wifi_bytes")
    val wifiBytes: Long,
    @ColumnInfo(name = "mobile_bytes")
    val mobileBytes: Long,
    @ColumnInfo(name = "roaming_bytes")
    val roamingBytes: Long,
    @ColumnInfo(name = "playback_network_bytes")
    val playbackNetworkBytes: Long,
    @ColumnInfo(name = "download_network_bytes")
    val downloadNetworkBytes: Long,
    @ColumnInfo(name = "cache_hit_bytes")
    val cacheHitBytes: Long,
    @ColumnInfo(name = "request_count")
    val requestCount: Int,
    @ColumnInfo(name = "cache_hit_count")
    val cacheHitCount: Int
)

