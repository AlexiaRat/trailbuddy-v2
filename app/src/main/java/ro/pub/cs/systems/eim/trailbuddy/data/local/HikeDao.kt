package ro.pub.cs.systems.eim.trailbuddy.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class HikeDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertHike(hike: HikeEntity)

    @Upsert
    abstract suspend fun upsertHike(hike: HikeEntity)

    @Query("SELECT * FROM hikes WHERE id = :id")
    abstract suspend fun getHike(id: String): HikeEntity?

    @Query("SELECT * FROM hikes WHERE id = :id")
    abstract fun observeHike(id: String): Flow<HikeEntity?>

    @Query(
        "SELECT * FROM hikes WHERE ownerId = :ownerId AND status = 'FINISHED' AND deleted = 0 " +
            "ORDER BY startTime DESC",
    )
    abstract fun observeFinished(ownerId: String): Flow<List<HikeEntity>>

    @Query(
        "SELECT * FROM hikes WHERE ownerId = :ownerId AND status != 'FINISHED' AND deleted = 0 " +
            "ORDER BY startTime DESC LIMIT 1",
    )
    abstract suspend fun getUnfinished(ownerId: String): HikeEntity?

    @Query("SELECT * FROM hikes WHERE ownerId = :ownerId AND status = 'FINISHED'")
    abstract suspend fun getFinishedIncludingDeleted(ownerId: String): List<HikeEntity>

    @Query(
        "SELECT COUNT(*) AS count, COALESCE(SUM(distanceMeters), 0) AS distance, " +
            "COALESCE(SUM(elevationGainMeters), 0) AS gain, COALESCE(SUM(movingTimeMs), 0) AS moving " +
            "FROM hikes WHERE ownerId = :ownerId AND status = 'FINISHED' AND deleted = 0",
    )
    abstract fun observeTotals(ownerId: String): Flow<HikeTotals>

    @Query("SELECT COUNT(*) FROM hikes WHERE ownerId = :ownerId AND status = 'FINISHED' AND syncState = 'DIRTY'")
    abstract fun observePendingSyncCount(ownerId: String): Flow<Int>

    @Query("UPDATE hikes SET syncState = 'SYNCED' WHERE id = :id AND updatedAt = :version")
    abstract suspend fun markSynced(id: String, version: Long): Int

    @Query("DELETE FROM hikes WHERE id = :id")
    abstract suspend fun purge(id: String)

    @Query("UPDATE hikes SET ownerId = :newOwner, syncState = 'DIRTY', updatedAt = :now WHERE ownerId = :oldOwner")
    abstract suspend fun reassignOwner(oldOwner: String, newOwner: String, now: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertPoint(point: TrackPointEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertPoints(points: List<TrackPointEntity>)

    @Query("SELECT * FROM track_points WHERE hikeId = :hikeId ORDER BY seq")
    abstract suspend fun getPoints(hikeId: String): List<TrackPointEntity>

    @Query("SELECT * FROM track_points WHERE hikeId = :hikeId ORDER BY seq ASC LIMIT 1")
    abstract suspend fun getFirstPoint(hikeId: String): TrackPointEntity?

    @Query("SELECT * FROM track_points WHERE hikeId = :hikeId ORDER BY seq DESC LIMIT 1")
    abstract suspend fun getLastPoint(hikeId: String): TrackPointEntity?

    @Query("DELETE FROM track_points WHERE hikeId = :hikeId")
    abstract suspend fun deletePoints(hikeId: String)

    @Transaction
    open suspend fun replaceWithRemote(hike: HikeEntity, points: List<TrackPointEntity>) {
        upsertHike(hike)
        deletePoints(hike.id)
        insertPoints(points)
    }
}
