package ro.pub.cs.systems.eim.trailbuddy.data

import kotlinx.coroutines.flow.Flow
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeDao
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeEntity
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeStatus
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeTotals
import ro.pub.cs.systems.eim.trailbuddy.data.local.TrackPointEntity
import ro.pub.cs.systems.eim.trailbuddy.data.local.Visibility
import ro.pub.cs.systems.eim.trailbuddy.domain.model.TrackPoint
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.ActiveTimer
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.HikeStats
import ro.pub.cs.systems.eim.trailbuddy.domain.sync.LocalSyncState
import java.util.UUID

class HikeRepository(
    private val dao: HikeDao,
    private val requestSync: () -> Unit,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeHistory(ownerId: String): Flow<List<HikeEntity>> = dao.observeFinished(ownerId)

    fun observeHike(id: String): Flow<HikeEntity?> = dao.observeHike(id)

    fun observeTotals(ownerId: String): Flow<HikeTotals> = dao.observeTotals(ownerId)

    fun observePendingSync(ownerId: String): Flow<Int> = dao.observePendingSyncCount(ownerId)

    suspend fun getHike(id: String): HikeEntity? = dao.getHike(id)

    suspend fun getUnfinished(ownerId: String): HikeEntity? = dao.getUnfinished(ownerId)

    suspend fun getPoints(hikeId: String): List<TrackPoint> = dao.getPoints(hikeId).map { it.toDomain() }

    suspend fun getEndpoints(hikeId: String): Pair<TrackPoint, TrackPoint>? {
        val first = dao.getFirstPoint(hikeId) ?: return null
        val last = dao.getLastPoint(hikeId) ?: first
        return first.toDomain() to last.toDomain()
    }

    suspend fun startHike(ownerId: String, name: String, visibility: Visibility): HikeEntity {
        val now = clock()
        val hike = HikeEntity(
            id = UUID.randomUUID().toString(),
            ownerId = ownerId,
            name = name,
            status = HikeStatus.RECORDING,
            startTime = now,
            visibility = visibility,
            updatedAt = now,
        )
        dao.insertHike(hike)
        return hike
    }

    suspend fun appendPoint(hikeId: String, seq: Int, point: TrackPoint) {
        dao.insertPoint(TrackPointEntity.from(hikeId, seq, point))
    }

    suspend fun saveProgress(hikeId: String, status: HikeStatus, stats: HikeStats, timer: ActiveTimer, pointCount: Int) {
        val hike = dao.getHike(hikeId) ?: return
        dao.upsertHike(
            hike.copy(
                status = status,
                distanceMeters = stats.distanceMeters,
                movingTimeMs = stats.movingTimeMs,
                activeTimeMs = timer.elapsedMs(clock()),
                elevationGainMeters = stats.elevationGainMeters,
                elevationLossMeters = stats.elevationLossMeters,
                maxAltitude = stats.maxAltitude,
                pointCount = pointCount,
                timerAccumulatedMs = timer.accumulatedMs,
                timerRunningSince = timer.runningSince,
                updatedAt = clock(),
            ),
        )
    }

    suspend fun finishHike(hikeId: String, stats: HikeStats, timer: ActiveTimer, pointCount: Int): HikeEntity? {
        val hike = dao.getHike(hikeId) ?: return null
        if (pointCount == 0) {
            dao.purge(hikeId)
            return null
        }
        val now = clock()
        val paused = timer.pause(now)
        val finished = hike.copy(
            status = HikeStatus.FINISHED,
            endTime = now,
            distanceMeters = stats.distanceMeters,
            movingTimeMs = stats.movingTimeMs,
            activeTimeMs = paused.elapsedMs(now),
            elevationGainMeters = stats.elevationGainMeters,
            elevationLossMeters = stats.elevationLossMeters,
            maxAltitude = stats.maxAltitude,
            pointCount = pointCount,
            timerAccumulatedMs = paused.accumulatedMs,
            timerRunningSince = null,
            updatedAt = now,
            syncState = LocalSyncState.DIRTY,
        )
        dao.upsertHike(finished)
        requestSync()
        return finished
    }

    suspend fun rename(hikeId: String, name: String) = modify(hikeId) { it.copy(name = name.trim().ifBlank { it.name }) }

    suspend fun setVisibility(hikeId: String, visibility: Visibility) = modify(hikeId) { it.copy(visibility = visibility) }

    suspend fun delete(hikeId: String) = modify(hikeId) { it.copy(deleted = true) }

    suspend fun claimLocalHikes(newOwnerId: String): Int {
        val moved = dao.reassignOwner(LOCAL_OWNER, newOwnerId, clock())
        if (moved > 0) requestSync()
        return moved
    }

    suspend fun setPlaces(hikeId: String, startPlace: String?, endPlace: String?) {
        if (startPlace == null && endPlace == null) return
        modify(hikeId) { it.copy(startPlace = startPlace ?: it.startPlace, endPlace = endPlace ?: it.endPlace) }
    }

    private suspend fun modify(hikeId: String, change: (HikeEntity) -> HikeEntity) {
        val hike = dao.getHike(hikeId) ?: return
        dao.upsertHike(change(hike).copy(updatedAt = clock(), syncState = LocalSyncState.DIRTY))
        requestSync()
    }

    companion object {
        const val LOCAL_OWNER = "local"
    }
}
