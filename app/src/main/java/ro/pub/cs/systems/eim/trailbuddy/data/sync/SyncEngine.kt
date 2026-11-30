package ro.pub.cs.systems.eim.trailbuddy.data.sync

import android.util.Log
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeDao
import ro.pub.cs.systems.eim.trailbuddy.data.remote.RemoteHikeDataSource
import ro.pub.cs.systems.eim.trailbuddy.domain.sync.LocalHikeMeta
import ro.pub.cs.systems.eim.trailbuddy.domain.sync.LocalSyncState
import ro.pub.cs.systems.eim.trailbuddy.domain.sync.SyncPlanner

data class SyncReport(val uploaded: Int, val downloaded: Int, val purged: Int)

class SyncEngine(
    private val dao: HikeDao,
    private val remote: RemoteHikeDataSource,
) {
    suspend fun sync(uid: String, displayName: String): SyncReport {
        val local = dao.getFinishedIncludingDeleted(uid).map {
            LocalHikeMeta(it.id, it.updatedAt, it.syncState, it.deleted)
        }
        val plan = SyncPlanner.plan(local, remote.listMine(uid))
        Log.d(TAG, "plan: up=${plan.uploads.size} down=${plan.downloads.size} purge=${plan.purgeLocal.size} mark=${plan.markSynced.size}")

        var uploaded = 0
        for (id in plan.uploads) {
            val hike = dao.getHike(id) ?: continue
            val points = if (hike.deleted) emptyList() else dao.getPoints(id)
            remote.upload(hike, points, displayName)

            if (hike.deleted) dao.purge(id) else dao.markSynced(id, hike.updatedAt)
            uploaded++
        }

        var downloaded = 0
        for (id in plan.downloads) {
            val (hike, points) = remote.download(id) ?: continue
            dao.replaceWithRemote(hike.copy(syncState = LocalSyncState.SYNCED), points)
            downloaded++
        }

        plan.purgeLocal.forEach { dao.purge(it) }
        plan.markSynced.forEach { id -> dao.getHike(id)?.let { dao.markSynced(id, it.updatedAt) } }

        return SyncReport(uploaded, downloaded, plan.purgeLocal.size)
    }

    private companion object {
        const val TAG = "SyncEngine"
    }
}
