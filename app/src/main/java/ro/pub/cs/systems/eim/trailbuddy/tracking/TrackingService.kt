package ro.pub.cs.systems.eim.trailbuddy.tracking

import android.Manifest
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ro.pub.cs.systems.eim.trailbuddy.AppContainer
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.data.HikeRepository
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeStatus
import ro.pub.cs.systems.eim.trailbuddy.data.local.timer
import ro.pub.cs.systems.eim.trailbuddy.data.settings.AppSettings
import ro.pub.cs.systems.eim.trailbuddy.domain.geo.ReturnToStart
import ro.pub.cs.systems.eim.trailbuddy.domain.model.TrackPoint
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.ActiveTimer
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.AddResult
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.TrackAccumulator
import ro.pub.cs.systems.eim.trailbuddy.notifications.NotificationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TrackingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()
    private lateinit var container: AppContainer
    private lateinit var notifications: NotificationHelper

    private var hikeId: String? = null
    private var hikeName = ""
    private var accumulator = TrackAccumulator()
    private var timer = ActiveTimer()
    private var seq = 0
    private val path = ArrayList<TrackPoint>()
    private var lastFixElapsed = 0L
    private var settings = AppSettings()

    private var geofenceArmed = false

    private var locationJob: Job? = null
    private var tickerJob: Job? = null
    private var inForeground = false

    override fun onCreate() {
        super.onCreate()
        container = (application as TrailBuddyApp).container
        notifications = container.notifications
        isRunning = true
        Log.i(TAG, "onCreate, pid=${android.os.Process.myPid()}")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!enterForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_START, null -> scope.launch { begin(intent?.getStringExtra(EXTRA_NAME)) }
            ACTION_PAUSE -> scope.launch { pause() }
            ACTION_RESUME -> scope.launch { resume() }
            ACTION_STOP -> scope.launch { finish() }
        }
        return START_STICKY
    }

    private fun enterForeground(): Boolean {
        if (inForeground) return true
        if (!hasLocationPermission(this)) {
            Log.w(TAG, "fara permisiune de locatie, serviciul nu porneste")
            return false
        }
        return try {
            ServiceCompat.startForeground(
                this,
                NotificationHelper.ID_TRACKING,
                notifications.trackingNotification(container.trackingState.state.value),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
            inForeground = true
            true
        } catch (e: Exception) {
            Log.e(TAG, "startForeground a esuat", e)
            false
        }
    }

    private suspend fun begin(requestedName: String?) {
        val started = mutex.withLock {
            if (hikeId != null) return@withLock false
            settings = container.settingsRepository.current()
            val owner = container.authRepository.currentSession?.uid ?: HikeRepository.LOCAL_OWNER
            val repo = container.hikeRepository
            val hike = repo.getUnfinished(owner) ?: repo.startHike(
                ownerId = owner,
                name = requestedName?.takeIf { it.isNotBlank() } ?: defaultHikeName(),
                visibility = settings.defaultVisibility,
            )
            hikeId = hike.id
            hikeName = hike.name

            val points = repo.getPoints(hike.id)
            accumulator = TrackAccumulator()
            points.forEach { accumulator.add(it) }
            path.clear()
            path.addAll(points)
            seq = points.size

            val now = System.currentTimeMillis()

            val saved = hike.timer()
            val recovered = if (saved.isRunning) saved.pause(points.lastOrNull()?.timestamp ?: now) else saved
            timer = recovered.start(now)
            lastFixElapsed = SystemClock.elapsedRealtime()
            persist(HikeStatus.RECORDING)
            publish()
            Log.i(TAG, "inregistrare pornita: ${hike.id} (${points.size} puncte refacute)")
            true
        }
        if (started) {
            startLocationUpdates()
            startTicker()
        }
    }

    private suspend fun pause() {
        mutex.withLock {
            if (hikeId == null || !timer.isRunning) return
            timer = timer.pause(System.currentTimeMillis())
            persist(HikeStatus.PAUSED)
            publish()
            disarmGeofence()
        }

        locationJob?.cancel()
        refreshNotification()
    }

    private suspend fun resume() {
        val resumed = mutex.withLock {
            if (hikeId == null) return@withLock false
            settings = container.settingsRepository.current()
            timer = timer.start(System.currentTimeMillis())
            lastFixElapsed = SystemClock.elapsedRealtime()
            persist(HikeStatus.RECORDING)
            publish()
            true
        }
        if (resumed) {
            startLocationUpdates()
            refreshNotification()
        } else {
            begin(null)
        }
    }

    private suspend fun finish() {
        locationJob?.cancel()
        tickerJob?.cancel()

        val finishedId = mutex.withLock {
            val id = hikeId ?: return@withLock null
            val finished = container.hikeRepository.finishHike(id, accumulator.stats(), timer, path.size)
            hikeId = null
            path.clear()
            disarmGeofence()
            finished?.id
        }
        if (finishedId != null) container.appScope.launch { runCatching { container.hikePlaces.ensure(finishedId) } }
        container.trackingState.update { TrackingUiState(lastFinishedHikeId = finishedId) }
        Log.i(TAG, "inregistrare incheiata: $finishedId")
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private suspend fun onLocation(location: Location) {
        val point = TrackPoint(
            latitude = location.latitude,
            longitude = location.longitude,
            altitude = if (location.hasAltitude()) location.altitude else null,
            accuracy = if (location.hasAccuracy()) location.accuracy else null,
            timestamp = location.time,
        )
        mutex.withLock {
            val id = hikeId ?: return
            if (!timer.isRunning) return
            lastFixElapsed = SystemClock.elapsedRealtime()
            val result = accumulator.add(point)
            if (result == AddResult.ACCEPTED) {
                container.hikeRepository.appendPoint(id, seq++, point)
                path += point
                persist(HikeStatus.RECORDING)
                maybeArmGeofence(point)
            } else if (result != AddResult.JITTER) {
                Log.d(TAG, "punct ignorat: $result (precizie ${point.accuracy} m)")
            }
            container.trackingState.update {
                it.copy(
                    lastFix = point,
                    lastAccuracy = point.accuracy,
                    currentAltitude = point.altitude ?: it.currentAltitude,
                    gpsSignalLost = false,
                )
            }
            if (result == AddResult.ACCEPTED) publish()
        }
    }

    private fun maybeArmGeofence(current: TrackPoint) {
        if (!settings.returnToStartAlert) return
        val start = path.firstOrNull() ?: return
        if (!ReturnToStart.shouldArm(start.latitude, start.longitude, current.latitude, current.longitude, geofenceArmed)) return
        geofenceArmed = true
        scope.launch { container.returnToStartGeofence.add(start.latitude, start.longitude) }
    }

    private fun disarmGeofence() {
        if (!geofenceArmed) return
        geofenceArmed = false
        container.appScope.launch { container.returnToStartGeofence.remove() }
    }

    private fun startLocationUpdates() {
        locationJob?.cancel()
        val intervalSeconds = settings.gpsIntervalSeconds

        locationJob = scope.launch {
            container.locationClient.updates(intervalSeconds * 1000L, minDistanceMeters = 0f)
                .catch { e -> Log.e(TAG, "eroare la actualizarile de locatie", e) }
                .collect { onLocation(it) }
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            var tick = 0
            while (isActive) {
                delay(TICK_MS)
                val silentMs = SystemClock.elapsedRealtime() - lastFixElapsed
                val lostThreshold = maxOf(30_000L, settings.gpsIntervalSeconds * 6_000L)
                val recording = container.trackingState.state.value.status == TrackingStatus.RECORDING
                container.trackingState.update { it.copy(gpsSignalLost = recording && silentMs > lostThreshold) }
                if (tick++ % 3 == 0) refreshNotification()
            }
        }
    }

    private suspend fun persist(status: HikeStatus) {
        val id = hikeId ?: return
        container.hikeRepository.saveProgress(id, status, accumulator.stats(), timer, path.size)
    }

    private fun publish() {
        val stats = accumulator.stats()
        container.trackingState.update {
            it.copy(
                status = when {
                    hikeId == null -> TrackingStatus.IDLE
                    timer.isRunning -> TrackingStatus.RECORDING
                    else -> TrackingStatus.PAUSED
                },
                hikeId = hikeId,
                hikeName = hikeName,
                timer = timer,
                distanceMeters = stats.distanceMeters,
                movingTimeMs = stats.movingTimeMs,
                elevationGainMeters = stats.elevationGainMeters,
                path = ArrayList(path),
                lastFinishedHikeId = null,
            )
        }
    }

    private fun refreshNotification() {
        if (inForeground) notifications.updateTracking(container.trackingState.state.value)
    }

    private fun defaultHikeName(): String =
        "Drumetie " + SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("ro-RO")).format(Date())

    override fun onDestroy() {
        Log.i(TAG, "onDestroy")
        scope.cancel()
        isRunning = false
        super.onDestroy()
    }

    companion object {
        private const val TAG = "TrackingService"
        private const val TICK_MS = 5_000L

        const val ACTION_START = "ro.pub.cs.systems.eim.trailbuddy.tracking.START"
        const val ACTION_PAUSE = "ro.pub.cs.systems.eim.trailbuddy.tracking.PAUSE"
        const val ACTION_RESUME = "ro.pub.cs.systems.eim.trailbuddy.tracking.RESUME"
        const val ACTION_STOP = "ro.pub.cs.systems.eim.trailbuddy.tracking.STOP"
        const val EXTRA_NAME = "name"

        @Volatile
        var isRunning: Boolean = false
            private set

        private fun intent(context: Context, action: String) =
            Intent(context, TrackingService::class.java).setAction(action)

        private fun hasLocationPermission(context: Context) =
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        fun start(context: Context, name: String? = null) {
            if (!hasLocationPermission(context)) {
                Log.w(TAG, "start ignorat: lipseste permisiunea de locatie")
                return
            }
            ContextCompat.startForegroundService(context, intent(context, ACTION_START).putExtra(EXTRA_NAME, name))
        }

        private fun command(context: Context, action: String) {
            if (!isRunning) return
            context.startService(intent(context, action))
        }

        fun pause(context: Context) = command(context, ACTION_PAUSE)

        fun resume(context: Context) {
            if (isRunning) command(context, ACTION_RESUME) else start(context)
        }

        fun stop(context: Context) = command(context, ACTION_STOP)

        fun actionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent =
            PendingIntent.getService(
                context,
                requestCode,
                intent(context, action),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
    }
}
