package ro.pub.cs.systems.eim.trailbuddy.domain.stats

data class ActiveTimer(
    val accumulatedMs: Long = 0,
    val runningSince: Long? = null,
) {
    val isRunning: Boolean get() = runningSince != null

    fun start(nowMs: Long): ActiveTimer = if (isRunning) this else copy(runningSince = nowMs)

    fun pause(nowMs: Long): ActiveTimer {
        val since = runningSince ?: return this
        return ActiveTimer(accumulatedMs + (nowMs - since).coerceAtLeast(0), null)
    }

    fun elapsedMs(nowMs: Long): Long =
        accumulatedMs + (runningSince?.let { (nowMs - it).coerceAtLeast(0) } ?: 0)
}
