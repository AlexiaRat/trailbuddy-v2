package ro.pub.cs.systems.eim.trailbuddy.ui.detail

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TrailBuddyTheme

class HikeDetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val hikeId = intent.getStringExtra(EXTRA_HIKE_ID)
        if (hikeId.isNullOrBlank()) {
            Log.w(TAG, "pornita fara $EXTRA_HIKE_ID, inchid activitatea")
            finish()
            return
        }

        setContent {
            TrailBuddyTheme {
                HikeDetailScreen(onBack = { finish() })
            }
        }
    }

    companion object {
        private const val TAG = "HikeDetailActivity"
        const val EXTRA_HIKE_ID = "hike_id"

        fun newIntent(context: Context, hikeId: String): Intent =
            Intent(context, HikeDetailActivity::class.java).putExtra(EXTRA_HIKE_ID, hikeId)
    }
}
