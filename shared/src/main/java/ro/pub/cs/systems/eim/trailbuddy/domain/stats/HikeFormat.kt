package ro.pub.cs.systems.eim.trailbuddy.domain.stats

import java.util.Locale
import kotlin.math.roundToLong

object HikeFormat {
    private val RO: Locale = Locale.forLanguageTag("ro-RO")

    fun paceSecondsPerKm(distanceMeters: Double, movingTimeMs: Long): Double? {
        if (distanceMeters < 10.0 || movingTimeMs <= 0) return null
        return (movingTimeMs / 1000.0) / (distanceMeters / 1000.0)
    }

    fun formatPace(secondsPerKm: Double?): String {
        if (secondsPerKm == null || !secondsPerKm.isFinite() || secondsPerKm <= 0 || secondsPerKm >= 99 * 60) {
            return "--:--"
        }
        val total = secondsPerKm.roundToLong()
        return String.format(Locale.ROOT, "%d:%02d", total / 60, total % 60)
    }

    fun speedKmh(distanceMeters: Double, movingTimeMs: Long): Double {
        if (movingTimeMs <= 0) return 0.0
        return (distanceMeters / 1000.0) / (movingTimeMs / 3_600_000.0)
    }

    fun formatDuration(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0) / 1000)
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return if (h > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.ROOT, "%02d:%02d", m, s)
        }
    }

    fun formatDistance(meters: Double): String {
        val rounded = meters.roundToLong()
        return if (rounded < 1000) {
            String.format(RO, "%d m", rounded)
        } else {
            String.format(RO, "%.2f km", meters / 1000.0)
        }
    }

    fun formatElevation(meters: Double): String = String.format(RO, "%d m", meters.roundToLong())
}
