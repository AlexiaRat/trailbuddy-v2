package ro.pub.cs.systems.eim.trailbuddy.data.remote

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeEntity
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeStatus
import ro.pub.cs.systems.eim.trailbuddy.data.local.TrackPointEntity
import ro.pub.cs.systems.eim.trailbuddy.data.local.Visibility
import ro.pub.cs.systems.eim.trailbuddy.domain.sync.LocalSyncState
import ro.pub.cs.systems.eim.trailbuddy.domain.sync.RemoteHikeMeta
import ro.pub.cs.systems.eim.trailbuddy.domain.sync.TrackChunker

class RemoteHikeDataSource(private val firebase: FirebaseServices) {
    private val hikes get() = firebase.firestore.collection(Collections.HIKES)

    suspend fun listMine(uid: String): List<RemoteHikeMeta> =
        hikes.whereEqualTo("ownerId", uid).get().await().documents.map {
            RemoteHikeMeta(
                id = it.id,
                updatedAt = it.getLong("updatedAt") ?: 0L,
                deleted = it.getBoolean("deleted") ?: false,
            )
        }

    suspend fun upload(hike: HikeEntity, points: List<TrackPointEntity>, ownerName: String) {
        val db = firebase.firestore
        val hikeRef = hikes.document(hike.id)
        val batch = db.batch()

        val chunks = if (hike.deleted) emptyList() else TrackChunker.chunk(points)
        chunks.forEachIndexed { index, chunk ->
            batch.set(
                hikeRef.collection(Collections.CHUNKS).document(index.toString()),
                mapOf(
                    "index" to index,
                    "points" to chunk.map { p ->
                        mapOf("seq" to p.seq, "la" to p.latitude, "lo" to p.longitude, "al" to p.altitude, "ac" to p.accuracy?.toDouble(), "t" to p.timestamp)
                    },
                ),
            )
        }
        if (hike.deleted) {
            val existing = hikeRef.collection(Collections.CHUNKS).get().await()
            existing.documents.forEach { batch.delete(it.reference) }
        }

        batch.set(
            hikeRef,
            mapOf(
                "ownerId" to hike.ownerId,
                "ownerName" to ownerName,
                "name" to hike.name,
                "startTime" to hike.startTime,
                "endTime" to hike.endTime,
                "distanceMeters" to hike.distanceMeters,
                "movingTimeMs" to hike.movingTimeMs,
                "activeTimeMs" to hike.activeTimeMs,
                "elevationGainMeters" to hike.elevationGainMeters,
                "elevationLossMeters" to hike.elevationLossMeters,
                "maxAltitude" to hike.maxAltitude,
                "pointCount" to hike.pointCount,
                "chunkCount" to chunks.size,
                "visibility" to hike.visibility.name,

                "startPlace" to hike.startPlace,
                "endPlace" to hike.endPlace,
                "updatedAt" to hike.updatedAt,
                "deleted" to hike.deleted,
            ),
            SetOptions.merge(),
        )
        batch.commit().await()
    }

    suspend fun download(id: String): Pair<HikeEntity, List<TrackPointEntity>>? {
        val doc = hikes.document(id).get().await()
        if (!doc.exists()) return null
        val hike = doc.toHikeEntity()
        val chunks = doc.reference.collection(Collections.CHUNKS).get().await().documents
            .sortedBy { it.getLong("index") ?: 0L }
        val points = chunks.flatMap { chunk ->
            @Suppress("UNCHECKED_CAST")
            val raw = chunk.get("points") as? List<Map<String, Any?>> ?: emptyList()
            raw.map { p ->
                TrackPointEntity(
                    hikeId = id,
                    seq = (p["seq"] as Number).toInt(),
                    latitude = (p["la"] as Number).toDouble(),
                    longitude = (p["lo"] as Number).toDouble(),
                    altitude = (p["al"] as? Number)?.toDouble(),
                    accuracy = (p["ac"] as? Number)?.toFloat(),
                    timestamp = (p["t"] as Number).toLong(),
                )
            }
        }
        return hike to points
    }

    private fun DocumentSnapshot.toHikeEntity() = HikeEntity(
        id = id,
        ownerId = getString("ownerId").orEmpty(),
        name = getString("name") ?: "Drumetie",
        status = HikeStatus.FINISHED,
        startTime = getLong("startTime") ?: 0L,
        endTime = getLong("endTime"),
        distanceMeters = getDouble("distanceMeters") ?: 0.0,
        movingTimeMs = getLong("movingTimeMs") ?: 0L,
        activeTimeMs = getLong("activeTimeMs") ?: 0L,
        elevationGainMeters = getDouble("elevationGainMeters") ?: 0.0,
        elevationLossMeters = getDouble("elevationLossMeters") ?: 0.0,
        maxAltitude = getDouble("maxAltitude"),
        pointCount = (getLong("pointCount") ?: 0L).toInt(),
        visibility = runCatching { Visibility.valueOf(getString("visibility") ?: "FRIENDS") }.getOrDefault(Visibility.FRIENDS),
        updatedAt = getLong("updatedAt") ?: 0L,
        syncState = LocalSyncState.SYNCED,
        deleted = getBoolean("deleted") ?: false,
        startPlace = getString("startPlace"),
        endPlace = getString("endPlace"),
    )
}
