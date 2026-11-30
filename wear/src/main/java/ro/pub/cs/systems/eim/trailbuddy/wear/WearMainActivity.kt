package ro.pub.cs.systems.eim.trailbuddy.wear

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.wear.ui.WearRoot

class WearMainActivity : ComponentActivity() {
    private val app get() = application as WearApp

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WearRoot(app) }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                app.watchState.state
                    .map { it.hike?.status == "RECORDING" || it.hike?.status == "PAUSED" }
                    .distinctUntilChanged()
                    .collect { active ->
                        if (active) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        app.link.connect()
    }

    override fun onDestroy() {
        if (isFinishing) app.link.disconnect()
        super.onDestroy()
    }
}
