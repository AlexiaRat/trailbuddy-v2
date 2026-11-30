package ro.pub.cs.systems.eim.trailbuddy.domain.stats

import ro.pub.cs.systems.eim.trailbuddy.domain.geo.GeoMath
import ro.pub.cs.systems.eim.trailbuddy.domain.model.TrackPoint

data class TrackFilterConfig(

    val maxAccuracyMeters: Float = 35f,

    val minStepMeters: Double = 3.0,

    val maxSpeedMps: Double = 50.0,

    val movingSpeedThresholdMps: Double = 0.3,

    val elevationThresholdMeters: Double = 3.0,

    val maxVerticalSpeedMps: Double = 5.0,
)

enum class AddResult { ACCEPTED, REJECTED_ACCURACY, REJECTED_SPIKE, REJECTED_OUT_OF_ORDER, JITTER }

data class HikeStats(
    val distanceMeters: Double,
    val movingTimeMs: Long,
    val totalTimeMs: Long,
    val elevationGainMeters: Double,
    val elevationLossMeters: Double,
    val maxAltitude: Double?,
    val minAltitude: Double?,
    val acceptedPoints: Int,
) {
    companion object {
        val EMPTY = HikeStats(0.0, 0, 0, 0.0, 0.0, null, null, 0)
    }
}

class TrackAccumulator(private val config: TrackFilterConfig = TrackFilterConfig()) {
    private var firstSeen: TrackPoint? = null
    private var lastSeen: TrackPoint? = null
    private var lastKept: TrackPoint? = null
    private val elevation = ElevationGainTracker(config.elevationThresholdMeters, config.maxVerticalSpeedMps)

    var distanceMeters: Double = 0.0
        private set
    var movingTimeMs: Long = 0
        private set
    var acceptedPoints: Int = 0
        private set

    val lastKeptPoint: TrackPoint? get() = lastKept

    fun add(point: TrackPoint): AddResult {
        val accuracy = point.accuracy
        if (accuracy != null && accuracy > config.maxAccuracyMeters) return AddResult.REJECTED_ACCURACY

        val previous = lastKept
        if (previous == null) {
            firstSeen = point
            lastSeen = point
            keep(point)
            return AddResult.ACCEPTED
        }

        val dtMs = point.timestamp - previous.timestamp
        if (dtMs <= 0) return AddResult.REJECTED_OUT_OF_ORDER

        val step = GeoMath.distanceMeters(previous, point)
        val speed = step / (dtMs / 1000.0)
        if (speed > config.maxSpeedMps) return AddResult.REJECTED_SPIKE

        lastSeen = point
        if (step < config.minStepMeters) {
            return AddResult.JITTER
        }

        distanceMeters += step
        if (speed >= config.movingSpeedThresholdMps) movingTimeMs += dtMs
        keep(point)
        return AddResult.ACCEPTED
    }

    private fun keep(point: TrackPoint) {
        lastKept = point
        acceptedPoints++
        elevation.add(point.altitude, point.timestamp)
    }

    fun stats(): HikeStats {
        val first = firstSeen ?: return HikeStats.EMPTY
        val last = lastSeen ?: first
        return HikeStats(
            distanceMeters = distanceMeters,
            movingTimeMs = movingTimeMs,
            totalTimeMs = last.timestamp - first.timestamp,
            elevationGainMeters = elevation.gain,
            elevationLossMeters = elevation.loss,
            maxAltitude = elevation.max,
            minAltitude = elevation.min,
            acceptedPoints = acceptedPoints,
        )
    }

    companion object {
        fun compute(points: List<TrackPoint>, config: TrackFilterConfig = TrackFilterConfig()): HikeStats {
            val acc = TrackAccumulator(config)
            points.forEach { acc.add(it) }
            return acc.stats()
        }
    }
}

class ElevationGainTracker(
    private val thresholdMeters: Double,
    private val maxVerticalSpeedMps: Double = Double.POSITIVE_INFINITY,
) {
    private var reference: Double? = null
    private var lastGood: Double? = null
    private var lastGoodTimeMs: Long? = null
    private var goodSamples = 0

    private var pending: Pair<Double, Long>? = null

    var gain: Double = 0.0
        private set
    var loss: Double = 0.0
        private set
    var max: Double? = null
        private set
    var min: Double? = null
        private set

    fun add(altitude: Double?, timestampMs: Long? = null) {
        if (altitude == null || altitude.isNaN()) return
        val good = lastGood
        val goodTime = lastGoodTimeMs
        if (good != null && goodTime != null && timestampMs != null && isJump(good, goodTime, altitude, timestampMs)) {
            val held = pending
            if (held != null && !isJump(held.first, held.second, altitude, timestampMs)) {
                if (goodSamples == 1) {
                    max = null
                    min = null
                }
                reference = null
                pending = null
                accept(held.first, held.second)
                accept(altitude, timestampMs)
            } else {
                pending = altitude to timestampMs
            }
            return
        }
        pending = null
        accept(altitude, timestampMs)
    }

    private fun isJump(fromAltitude: Double, fromMs: Long, toAltitude: Double, toMs: Long): Boolean {
        if (toMs <= fromMs) return false
        return kotlin.math.abs(toAltitude - fromAltitude) / ((toMs - fromMs) / 1000.0) > maxVerticalSpeedMps
    }

    private fun accept(altitude: Double, timestampMs: Long?) {
        lastGood = altitude
        lastGoodTimeMs = timestampMs
        goodSamples++
        max = maxOf(max ?: altitude, altitude)
        min = minOf(min ?: altitude, altitude)
        val ref = reference
        if (ref == null) {
            reference = altitude
            return
        }
        val diff = altitude - ref
        if (diff >= thresholdMeters) {
            gain += diff
            reference = altitude
        } else if (diff <= -thresholdMeters) {
            loss += -diff
            reference = altitude
        }
    }
}
