package ro.pub.cs.systems.eim.trailbuddy.domain.geo

object ReturnToStart {
    const val GEOFENCE_RADIUS_METERS = 75.0

    const val ARM_DISTANCE_METERS = 200.0

    fun shouldArm(
        startLatitude: Double,
        startLongitude: Double,
        latitude: Double,
        longitude: Double,
        alreadyArmed: Boolean,
        armDistanceMeters: Double = ARM_DISTANCE_METERS,
        radiusMeters: Double = GEOFENCE_RADIUS_METERS,
    ): Boolean {
        if (alreadyArmed) return false
        val threshold = maxOf(armDistanceMeters, radiusMeters * 2)
        return GeoMath.distanceMeters(startLatitude, startLongitude, latitude, longitude) > threshold
    }
}
