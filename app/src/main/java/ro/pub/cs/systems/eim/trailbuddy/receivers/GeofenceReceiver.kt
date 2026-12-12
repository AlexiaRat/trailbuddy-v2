package ro.pub.cs.systems.eim.trailbuddy.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingService
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingStatus

class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as TrailBuddyApp).container
        when (intent.action) {
            ACTION_GEOFENCE_EVENT -> {
                val event = GeofencingEvent.fromIntent(intent) ?: return
                if (event.hasError()) {
                    Log.w(TAG, "eroare geofence: " + GeofenceStatusCodes.getStatusCodeString(event.errorCode))
                    return
                }
                if (event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER) return
                val state = container.trackingState.state.value
                if (TrackingService.isRunning && state.status == TrackingStatus.RECORDING) {
                    Log.i(TAG, "drumetul s-a intors la start")
                    container.notifications.showBackAtStart(state.hikeName)
                }
                val pending = goAsync()
                container.appScope.launch {
                    try {
                        container.returnToStartGeofence.remove()
                    } finally {
                        pending.finish()
                    }
                }
            }

            ACTION_STOP_HIKE -> {
                container.notifications.cancelBackAtStart()
                TrackingService.stop(context)
            }

            ACTION_KEEP_GOING -> container.notifications.cancelBackAtStart()
        }
    }

    companion object {
        private const val TAG = "GeofenceReceiver"
        const val ACTION_GEOFENCE_EVENT = "ro.pub.cs.systems.eim.trailbuddy.action.GEOFENCE_EVENT"
        const val ACTION_STOP_HIKE = "ro.pub.cs.systems.eim.trailbuddy.action.GEOFENCE_STOP_HIKE"
        const val ACTION_KEEP_GOING = "ro.pub.cs.systems.eim.trailbuddy.action.GEOFENCE_KEEP_GOING"
    }
}
