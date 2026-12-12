package ro.pub.cs.systems.eim.trailbuddy.data.places

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import ro.pub.cs.systems.eim.trailbuddy.data.HikeRepository
import ro.pub.cs.systems.eim.trailbuddy.domain.places.PlaceNames
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume

class PlaceResolver(private val context: Context) {
    suspend fun nameAt(latitude: Double, longitude: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.forLanguageTag("ro-RO"))
        val address = withTimeoutOrNull(TIMEOUT_MS) { firstAddress(geocoder, latitude, longitude) } ?: return null
        return PlaceNames.pick(
            featureName = address.featureName,
            thoroughfare = address.thoroughfare,
            subThoroughfare = address.subThoroughfare,
            locality = address.locality,
            subAdminArea = address.subAdminArea,
            adminArea = address.adminArea,
        )
    }

    private suspend fun firstAddress(geocoder: Geocoder, latitude: Double, longitude: Double): Address? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                geocoder.getFromLocation(
                    latitude,
                    longitude,
                    1,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (continuation.isActive) continuation.resume(addresses.firstOrNull())
                        }

                        override fun onError(errorMessage: String?) {
                            Log.d(TAG, "geocodare esuata: $errorMessage")
                            if (continuation.isActive) continuation.resume(null)
                        }
                    },
                )
            }
        } else {
            withContext(Dispatchers.IO) {
                try {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                } catch (e: IOException) {
                    Log.d(TAG, "geocodare esuata", e)
                    null
                } catch (e: IllegalArgumentException) {
                    null
                }
            }
        }

    companion object {
        private const val TAG = "PlaceResolver"
        private const val TIMEOUT_MS = 8_000L
    }
}

class HikePlaces(
    private val repository: HikeRepository,
    private val resolver: PlaceResolver,
) {
    suspend fun ensure(hikeId: String) {
        val hike = repository.getHike(hikeId) ?: return
        if (hike.deleted || (hike.startPlace != null && hike.endPlace != null)) return
        val (first, last) = repository.getEndpoints(hikeId) ?: return
        val start = hike.startPlace ?: resolver.nameAt(first.latitude, first.longitude)
        val end = hike.endPlace ?: resolver.nameAt(last.latitude, last.longitude)
        if (start != hike.startPlace || end != hike.endPlace) {
            repository.setPlaces(hikeId, start, end)
        }
    }
}
