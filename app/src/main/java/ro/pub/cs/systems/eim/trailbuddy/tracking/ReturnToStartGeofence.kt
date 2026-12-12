package ro.pub.cs.systems.eim.trailbuddy.tracking

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.tasks.await
import ro.pub.cs.systems.eim.trailbuddy.domain.geo.ReturnToStart
import ro.pub.cs.systems.eim.trailbuddy.receivers.GeofenceReceiver

class ReturnToStartGeofence(private val context: Context) {
    private val client: GeofencingClient by lazy { LocationServices.getGeofencingClient(context) }

    @SuppressLint("MissingPermission")
    suspend fun add(latitude: Double, longitude: Double): Boolean {
        if (!hasPermission(context)) {
            Log.i(TAG, "geofence omis: lipseste permisiunea de locatie in fundal")
            return false
        }
        val geofence = Geofence.Builder()
            .setRequestId(REQUEST_ID)
            .setCircularRegion(latitude, longitude, ReturnToStart.GEOFENCE_RADIUS_METERS.toFloat())
            .setExpirationDuration(EXPIRATION_MS)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
            .build()
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(0)
            .addGeofence(geofence)
            .build()
        return try {
            client.addGeofences(request, pendingIntent()).await()
            Log.i(TAG, "geofence armat la start (${ReturnToStart.GEOFENCE_RADIUS_METERS.toInt()} m)")
            true
        } catch (e: Exception) {
            Log.w(TAG, "nu am putut inregistra geofence-ul", e)
            false
        }
    }

    suspend fun remove() {
        try {
            client.removeGeofences(listOf(REQUEST_ID)).await()
        } catch (e: Exception) {
            Log.d(TAG, "geofence-ul nu mai era inregistrat", e)
        }
    }

    private fun pendingIntent(): PendingIntent {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, GeofenceReceiver::class.java).setAction(GeofenceReceiver.ACTION_GEOFENCE_EVENT),
            flags,
        )
    }

    companion object {
        private const val TAG = "ReturnToStart"
        private const val REQUEST_ID = "trailbuddy-return-to-start"
        private const val REQUEST_CODE = 300
        private const val EXPIRATION_MS = 12 * 60 * 60 * 1000L

        fun hasPermission(context: Context): Boolean {
            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
            val background = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
            return fine && background
        }
    }
}
