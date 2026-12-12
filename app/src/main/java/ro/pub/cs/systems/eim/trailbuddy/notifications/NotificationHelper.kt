package ro.pub.cs.systems.eim.trailbuddy.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ro.pub.cs.systems.eim.trailbuddy.R
import ro.pub.cs.systems.eim.trailbuddy.domain.model.TrackPoint
import ro.pub.cs.systems.eim.trailbuddy.receivers.GeofenceReceiver
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.HikeFormat
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingService
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingStatus
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingUiState
import ro.pub.cs.systems.eim.trailbuddy.ui.MainActivity
import ro.pub.cs.systems.eim.trailbuddy.util.Intents

class NotificationHelper(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun canPost(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun post(id: Int, notification: Notification) {
        if (canPost()) manager.notify(id, notification)
    }

    fun trackingNotification(state: TrackingUiState): Notification {
        val now = System.currentTimeMillis()
        val elapsed = state.timer.elapsedMs(now)
        val title = when (state.status) {
            TrackingStatus.RECORDING -> "Inregistrez traseul"
            TrackingStatus.PAUSED -> "Traseu in pauza"
            TrackingStatus.IDLE -> "Pornesc GPS-ul…"
        }
        val details = buildList {
            add(HikeFormat.formatDistance(state.distanceMeters))
            add("↑ " + HikeFormat.formatElevation(state.elevationGainMeters))
            if (state.gpsSignalLost) add("fara semnal GPS")
        }.joinToString(" · ")

        val builder = NotificationCompat.Builder(context, CHANNEL_TRACKING)
            .setSmallIcon(R.drawable.ic_stat_trailbuddy)
            .setContentTitle(title)
            .setContentText(details)
            .setContentIntent(openAppIntent(REQUEST_OPEN_APP))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        if (state.status == TrackingStatus.RECORDING) {
            builder.setUsesChronometer(true).setWhen(now - elapsed).setShowWhen(true)
            builder.addAction(0, "Pauza", TrackingService.actionPendingIntent(context, TrackingService.ACTION_PAUSE, REQUEST_PAUSE))
        } else if (state.status == TrackingStatus.PAUSED) {
            builder.addAction(0, "Continua", TrackingService.actionPendingIntent(context, TrackingService.ACTION_RESUME, REQUEST_RESUME))
        }
        if (state.status != TrackingStatus.IDLE) {
            builder.addAction(0, "Stop", TrackingService.actionPendingIntent(context, TrackingService.ACTION_STOP, REQUEST_STOP))
        }
        return builder.build()
    }

    fun updateTracking(state: TrackingUiState) = post(ID_TRACKING, trackingNotification(state))

    fun showWatchReply(from: String, text: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_WATCH)
            .setSmallIcon(R.drawable.ic_stat_trailbuddy)
            .setContentTitle(from)
            .setContentText(text)
            .setContentIntent(openAppIntent(REQUEST_OPEN_APP))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .build()
        post(ID_WATCH_REPLY, notification)
    }

    fun showWatchSos(lastFix: TrackPoint?) {
        val builder = NotificationCompat.Builder(context, CHANNEL_WATCH_SOS)
            .setSmallIcon(R.drawable.ic_stat_trailbuddy)
            .setContentTitle("SOS de pe ceas")
            .setContentText("Ai cerut ajutor de pe ceas. Suna la 112 sau trimite locatia cuiva.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openAppIntent(REQUEST_OPEN_APP))
            .setOngoing(true)
            .addAction(0, "Suna la 112", activityIntent(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")), REQUEST_DIAL))
        if (lastFix != null) {
            val text = "SOS TrailBuddy: am nevoie de ajutor. Locatia mea: " +
                Intents.mapsLink(lastFix.latitude, lastFix.longitude)
            builder.addAction(0, "Trimite locatia", activityIntent(Intents.shareText(text), REQUEST_SHARE_LOCATION))
        }
        post(ID_WATCH_SOS, builder.build())
    }

    fun cancelWatchSos() = manager.cancel(ID_WATCH_SOS)

    fun showBackAtStart(hikeName: String) {
        fun action(action: String, requestCode: Int): PendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, GeofenceReceiver::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_RETURN)
            .setSmallIcon(R.drawable.ic_stat_trailbuddy)
            .setContentTitle("Te-ai intors la punctul de plecare")
            .setContentText("Opresti inregistrarea pentru \"$hikeName\"?")
            .setContentIntent(openAppIntent(REQUEST_OPEN_APP))
            .setAutoCancel(true)
            .addAction(0, "Stop", action(GeofenceReceiver.ACTION_STOP_HIKE, REQUEST_GEOFENCE_STOP))
            .addAction(0, "Continua", action(GeofenceReceiver.ACTION_KEEP_GOING, REQUEST_GEOFENCE_CONTINUE))
            .build()
        post(ID_BACK_AT_START, notification)
    }

    fun cancelBackAtStart() = manager.cancel(ID_BACK_AT_START)

    fun showLocalMessage(from: String, text: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_LOCAL)
            .setSmallIcon(R.drawable.ic_stat_trailbuddy)
            .setContentTitle(from)
            .setContentText(text)
            .setContentIntent(openAppIntent(REQUEST_OPEN_APP))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .build()
        post(ID_LOCAL_MESSAGE, notification)
    }

    fun showLocalSos(from: String, lat: Double?, lon: Double?) {
        val builder = NotificationCompat.Builder(context, CHANNEL_LOCAL_SOS)
            .setSmallIcon(R.drawable.ic_stat_trailbuddy)
            .setContentTitle("SOS de la $from")
            .setContentText(if (lat != null) "Are nevoie de ajutor. Vezi locatia pe harta." else "Are nevoie de ajutor.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openAppIntent(REQUEST_OPEN_APP))
            .setAutoCancel(true)
        if (lat != null && lon != null) {
            builder.addAction(0, "Deschide in Maps", activityIntent(Intents.openInMaps(lat, lon, "SOS $from"), REQUEST_LOCAL_SOS_MAP))
        }
        builder.addAction(0, "Suna la 112", activityIntent(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")), REQUEST_LOCAL_SOS_DIAL))
        post(ID_LOCAL_SOS, builder.build())
    }

    fun cancelLocalSos() = manager.cancel(ID_LOCAL_SOS)

    private fun activityIntent(intent: Intent, requestCode: Int): PendingIntent = PendingIntent.getActivity(
        context,
        requestCode,
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun openAppIntent(requestCode: Int): PendingIntent = PendingIntent.getActivity(
        context,
        requestCode,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val CHANNEL_TRACKING = "tracking"
        const val CHANNEL_WATCH = "watch"
        const val CHANNEL_WATCH_SOS = "watch_sos"
        const val CHANNEL_LOCAL = "local_group"
        const val CHANNEL_RETURN = "return_to_start"
        const val CHANNEL_LOCAL_SOS = "local_sos"

        const val ID_TRACKING = 1
        const val ID_WATCH_REPLY = 2
        const val ID_WATCH_SOS = 3
        const val ID_LOCAL_MESSAGE = 4
        const val ID_LOCAL_SOS = 5
        const val ID_BACK_AT_START = 6

        private const val REQUEST_OPEN_APP = 100
        private const val REQUEST_PAUSE = 101
        private const val REQUEST_RESUME = 102
        private const val REQUEST_STOP = 103
        private const val REQUEST_DIAL = 104
        private const val REQUEST_SHARE_LOCATION = 105
        private const val REQUEST_LOCAL_SOS_MAP = 106
        private const val REQUEST_LOCAL_SOS_DIAL = 107
        private const val REQUEST_GEOFENCE_STOP = 108
        private const val REQUEST_GEOFENCE_CONTINUE = 109

        fun createChannels(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val tracking = NotificationChannel(
                CHANNEL_TRACKING,
                context.getString(R.string.channel_tracking_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = context.getString(R.string.channel_tracking_description) }
            manager.createNotificationChannel(tracking)
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_WATCH,
                    context.getString(R.string.channel_watch_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_WATCH_SOS,
                    context.getString(R.string.channel_watch_sos_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply { enableVibration(true) },
            )
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_RETURN, context.getString(R.string.channel_return_name), NotificationManager.IMPORTANCE_HIGH),
            )
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_LOCAL, context.getString(R.string.channel_local_name), NotificationManager.IMPORTANCE_DEFAULT),
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_LOCAL_SOS,
                    context.getString(R.string.channel_local_sos_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply { enableVibration(true) },
            )
        }
    }
}
