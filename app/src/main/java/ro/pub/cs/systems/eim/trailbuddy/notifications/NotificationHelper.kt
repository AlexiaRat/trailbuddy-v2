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
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ro.pub.cs.systems.eim.trailbuddy.R
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.HikeFormat
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingService
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingStatus
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingUiState
import ro.pub.cs.systems.eim.trailbuddy.ui.MainActivity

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

    private fun openAppIntent(requestCode: Int): PendingIntent = PendingIntent.getActivity(
        context,
        requestCode,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val CHANNEL_TRACKING = "tracking"

        const val ID_TRACKING = 1

        private const val REQUEST_OPEN_APP = 100
        private const val REQUEST_PAUSE = 101
        private const val REQUEST_RESUME = 102
        private const val REQUEST_STOP = 103

        fun createChannels(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val tracking = NotificationChannel(
                CHANNEL_TRACKING,
                context.getString(R.string.channel_tracking_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = context.getString(R.string.channel_tracking_description) }
            manager.createNotificationChannel(tracking)
        }
    }
}
