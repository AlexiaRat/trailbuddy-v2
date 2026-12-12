package ro.pub.cs.systems.eim.trailbuddy.domain.places

import java.util.Locale
import kotlin.math.abs
import ro.pub.cs.systems.eim.trailbuddy.domain.geo.GeoMath

object PlaceNames {
    private val RO = Locale.forLanguageTag("ro-RO")

    private val ABBREVIATIONS = listOf(
        "Vârful" to "Vf.",
        "Vîrful" to "Vf.",
        "Varful" to "Vf.",
        "Cabana" to "Cab.",
        "Refugiul" to "Ref.",
        "Muntele" to "Mt.",
    )

    fun pick(
        featureName: String?,
        thoroughfare: String?,
        subThoroughfare: String?,
        locality: String?,
        subAdminArea: String?,
        adminArea: String?,
    ): String? {
        val feature = featureName?.trim()?.takeIf { f ->
            f.isNotEmpty() &&
                f.any { it.isLetter() } &&
                f.none { it.isDigit() } &&
                !f.equals(thoroughfare?.trim(), ignoreCase = true) &&
                !f.equals(subThoroughfare?.trim(), ignoreCase = true)
        }
        val name = feature
            ?: listOf(locality, subAdminArea, adminArea).firstNotNullOfOrNull { it?.trim()?.takeIf(String::isNotEmpty) }
        return name?.let(::abbreviate)
    }

    fun abbreviate(name: String): String {
        val clean = name.trim()
        for ((long, short) in ABBREVIATIONS) {
            if (clean.length > long.length && clean.startsWith("$long ", ignoreCase = true)) {
                return short + clean.substring(long.length)
            }
        }
        return clean
    }

    fun formatCoordinates(latitude: Double, longitude: Double): String {
        val lat = String.format(RO, "%.2f° %s", abs(latitude), if (latitude >= 0) "N" else "S")
        val lon = String.format(RO, "%.2f° %s", abs(longitude), if (longitude >= 0) "E" else "V")
        return "$lat $lon"
    }

    private const val LOOP_RADIUS_METERS = 300.0

    fun routeLabel(
        start: String?,
        end: String?,
        startCoordinates: Pair<Double, Double>? = null,
        endCoordinates: Pair<Double, Double>? = null,
    ): String? {
        val from = start?.trim()?.takeIf { it.isNotEmpty() }
            ?: startCoordinates?.let { formatCoordinates(it.first, it.second) }
        val to = end?.trim()?.takeIf { it.isNotEmpty() }
            ?: endCoordinates?.let { formatCoordinates(it.first, it.second) }
        return when {
            from == null -> to
            to == null -> from
            from.equals(to, ignoreCase = true) ->
                if (isLoop(startCoordinates, endCoordinates)) "$from (circuit)" else from
            else -> "$from → $to"
        }
    }

    private fun isLoop(start: Pair<Double, Double>?, end: Pair<Double, Double>?): Boolean {
        if (start == null || end == null) return false
        return GeoMath.distanceMeters(start.first, start.second, end.first, end.second) <= LOOP_RADIUS_METERS
    }
}
