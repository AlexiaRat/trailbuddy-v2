package ro.pub.cs.systems.eim.trailbuddy

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import ro.pub.cs.systems.eim.trailbuddy.data.HikeRepository
import ro.pub.cs.systems.eim.trailbuddy.data.local.TrailBuddyDatabase
import ro.pub.cs.systems.eim.trailbuddy.data.remote.AuthRepository
import ro.pub.cs.systems.eim.trailbuddy.data.remote.FirebaseServices
import ro.pub.cs.systems.eim.trailbuddy.data.remote.ProfileRepository
import ro.pub.cs.systems.eim.trailbuddy.data.remote.RemoteHikeDataSource
import ro.pub.cs.systems.eim.trailbuddy.data.settings.SettingsRepository
import ro.pub.cs.systems.eim.trailbuddy.data.sync.SyncEngine
import ro.pub.cs.systems.eim.trailbuddy.data.sync.SyncScheduler
import ro.pub.cs.systems.eim.trailbuddy.data.weather.OpenMeteoApi
import ro.pub.cs.systems.eim.trailbuddy.data.weather.WeatherRepository
import ro.pub.cs.systems.eim.trailbuddy.data.places.HikePlaces
import ro.pub.cs.systems.eim.trailbuddy.data.places.PlaceResolver
import ro.pub.cs.systems.eim.trailbuddy.local.LocalGroupManager
import ro.pub.cs.systems.eim.trailbuddy.tracking.ReturnToStartGeofence
import ro.pub.cs.systems.eim.trailbuddy.notifications.NotificationHelper
import ro.pub.cs.systems.eim.trailbuddy.tracking.LocationClient
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingStateHolder
import ro.pub.cs.systems.eim.trailbuddy.util.NetworkStatus
import ro.pub.cs.systems.eim.trailbuddy.watch.WatchLinkManager

class AppContainer(private val app: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val firebase = FirebaseServices(app)

    val json = Json { ignoreUnknownKeys = true }

    val database: TrailBuddyDatabase by lazy { TrailBuddyDatabase.create(app) }

    val settingsRepository by lazy { SettingsRepository(app) }

    val hikeRepository by lazy {
        HikeRepository(database.hikeDao(), requestSync = { SyncScheduler.requestSync(app) })
    }

    val weatherRepository by lazy {
        WeatherRepository(OpenMeteoApi.create(json, BuildConfig.DEBUG), settingsRepository, json)
    }

    val locationClient by lazy { LocationClient(app) }

    val trackingState = TrackingStateHolder()

    val notifications by lazy { NotificationHelper(app) }

    val connectivity by lazy { NetworkStatus(app) }

    val profileRepository by lazy { ProfileRepository(firebase) }

    private val remoteHikes by lazy { RemoteHikeDataSource(firebase) }

    val syncEngine by lazy { SyncEngine(database.hikeDao(), remoteHikes) }

    val authRepository by lazy {
        AuthRepository(firebase, settingsRepository, profileRepository, hikeRepository, appScope) {
            SyncScheduler.requestSync(app)
        }
    }

    val hikePlaces by lazy { HikePlaces(hikeRepository, PlaceResolver(app)) }

    val returnToStartGeofence by lazy { ReturnToStartGeofence(app) }

    val watchLink by lazy { WatchLinkManager(app, appScope, trackingState, notifications) }

    val localGroup by lazy {
        LocalGroupManager(app, trackingState, notifications) { authRepository.currentSession?.displayName ?: "Drumet" }
    }
}
