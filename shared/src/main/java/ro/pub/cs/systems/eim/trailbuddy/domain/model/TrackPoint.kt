package ro.pub.cs.systems.eim.trailbuddy.domain.model

data class TrackPoint(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double? = null,
    val accuracy: Float? = null,
    val timestamp: Long,
)
