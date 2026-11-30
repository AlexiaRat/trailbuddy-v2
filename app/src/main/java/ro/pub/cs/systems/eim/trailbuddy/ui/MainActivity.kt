package ro.pub.cs.systems.eim.trailbuddy.ui

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.ui.detail.HikeDetailActivity
import ro.pub.cs.systems.eim.trailbuddy.ui.settings.SettingsActivity
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TrailBuddyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate, stare salvata: ${savedInstanceState != null}")

        val container = (application as TrailBuddyApp).container
        setContent {
            TrailBuddyTheme {
                TrailBuddyRoot(
                    container = container,
                    onOpenHike = ::openHike,
                    onOpenSettings = { startActivity(SettingsActivity.newIntent(this)) },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()

        (application as TrailBuddyApp).container.watchLink.start()
    }

    private fun openHike(hikeId: String) {
        startActivity(HikeDetailActivity.newIntent(this, hikeId))
    }

    private companion object {
        const val TAG = "MainActivity"
    }
}
