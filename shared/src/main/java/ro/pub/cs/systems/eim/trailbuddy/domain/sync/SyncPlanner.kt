package ro.pub.cs.systems.eim.trailbuddy.domain.sync

enum class LocalSyncState {
    DIRTY,

    SYNCED,
}

data class LocalHikeMeta(
    val id: String,
    val updatedAt: Long,
    val syncState: LocalSyncState,
    val deleted: Boolean,
)

data class RemoteHikeMeta(
    val id: String,
    val updatedAt: Long,
    val deleted: Boolean,
)

data class SyncPlan(

    val uploads: List<String> = emptyList(),

    val downloads: List<String> = emptyList(),

    val purgeLocal: List<String> = emptyList(),

    val markSynced: List<String> = emptyList(),
) {
    val isEmpty: Boolean get() = uploads.isEmpty() && downloads.isEmpty() && purgeLocal.isEmpty() && markSynced.isEmpty()
}

object SyncPlanner {
    fun plan(local: List<LocalHikeMeta>, remote: List<RemoteHikeMeta>): SyncPlan {
        val remoteById = remote.associateBy { it.id }
        val localById = local.associateBy { it.id }

        val uploads = mutableListOf<String>()
        val downloads = mutableListOf<String>()
        val purge = mutableListOf<String>()
        val markSynced = mutableListOf<String>()

        for (l in local) {
            val r = remoteById[l.id]
            when {
                r == null -> when {
                    l.deleted -> purge += l.id

                    else -> uploads += l.id
                }

                l.updatedAt > r.updatedAt -> uploads += l.id

                l.updatedAt < r.updatedAt -> if (r.deleted) purge += l.id else downloads += l.id

                else -> when {
                    l.deleted && r.deleted -> purge += l.id
                    l.syncState == LocalSyncState.DIRTY -> markSynced += l.id
                }
            }
        }

        for (r in remote) {
            if (r.id !in localById && !r.deleted) downloads += r.id
        }

        return SyncPlan(uploads, downloads, purge, markSynced)
    }
}

object TrackChunker {
    const val DEFAULT_CHUNK_SIZE = 500

    fun <T> chunk(points: List<T>, size: Int = DEFAULT_CHUNK_SIZE): List<List<T>> {
        require(size > 0) { "size trebuie sa fie pozitiv" }
        return points.chunked(size)
    }

    fun chunkCount(pointCount: Int, size: Int = DEFAULT_CHUNK_SIZE): Int =
        if (pointCount <= 0) 0 else (pointCount + size - 1) / size
}
