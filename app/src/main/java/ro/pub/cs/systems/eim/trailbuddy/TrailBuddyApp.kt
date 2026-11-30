package ro.pub.cs.systems.eim.trailbuddy

import android.app.Application
import android.util.Log
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.data.sync.SyncScheduler
import ro.pub.cs.systems.eim.trailbuddy.notifications.NotificationHelper

class TrailBuddyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        NotificationHelper.createChannels(this)
        container.connectivity.register()

        container.appScope.launch { startBackgroundServices() }
        Log.i(TAG, "pornit, Firebase=${container.firebase.available}")
    }

    private fun startBackgroundServices() {
        step("autentificare") { container.authRepository.start() }
        step("legatura cu ceasul") { container.watchLink.start() }
        step("sincronizare") { SyncScheduler.schedulePeriodic(this) }
    }

    private inline fun step(name: String, block: () -> Unit) {
        runCatching(block).onFailure { Log.e(TAG, "nu am putut porni: $name", it) }
    }

    private companion object {
        const val TAG = "TrailBuddyApp"
    }
}
