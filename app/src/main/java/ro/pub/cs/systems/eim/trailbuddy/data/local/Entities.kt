package ro.pub.cs.systems.eim.trailbuddy.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ro.pub.cs.systems.eim.trailbuddy.domain.model.TrackPoint
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.ActiveTimer
import ro.pub.cs.systems.eim.trailbuddy.domain.sync.LocalSyncState

enum class HikeStatus { RECORDING, PAUSED, FINISHED }

enum class Visibility { PRIVATE, FRIENDS }

@Entity(tableName = "hikes", indices = [Index("ownerId"), Index("status")])
data class HikeEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val name: String,
    val status: HikeStatus,
    val startTime: Long,
    val endTime: Long? = null,
    val distanceMeters: Double = 0.0,
    val movingTimeMs: Long = 0,

    val activeTimeMs: Long = 0,
    val elevationGainMeters: Double = 0.0,
    val elevationLossMeters: Double = 0.0,
    val maxAltitude: Double? = null,
    val pointCount: Int = 0,
    val visibility: Visibility = Visibility.FRIENDS,

    val updatedAt: Long,
    val syncState: LocalSyncState = LocalSyncState.DIRTY,

    val deleted: Boolean = false,

    val timerAccumulatedMs: Long = 0,
    val timerRunningSince: Long? = null,

    val startPlace: String? = null,

    val endPlace: String? = null,
)

fun HikeEntity.timer(): ActiveTimer = ActiveTimer(timerAccumulatedMs, timerRunningSince)

@Entity(
    tableName = "track_points",
    foreignKeys = [
        ForeignKey(
            entity = HikeEntity::class,
            parentColumns = ["id"],
            childColumns = ["hikeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],

    indices = [Index(value = ["hikeId", "seq"], unique = true)],
)
data class TrackPointEntity(
    @PrimaryKey(autoGenerate = true) val pointId: Long = 0,
    val hikeId: String,
    val seq: Int,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double?,
    val accuracy: Float?,
    val timestamp: Long,
) {
    fun toDomain() = TrackPoint(latitude, longitude, altitude, accuracy, timestamp)

    companion object {
        fun from(hikeId: String, seq: Int, p: TrackPoint) = TrackPointEntity(
            hikeId = hikeId,
            seq = seq,
            latitude = p.latitude,
            longitude = p.longitude,
            altitude = p.altitude,
            accuracy = p.accuracy,
            timestamp = p.timestamp,
        )
    }
}

data class HikeTotals(
    val count: Int,
    val distance: Double,
    val gain: Double,
    val moving: Long,
)
