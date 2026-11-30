package ro.pub.cs.systems.eim.trailbuddy.wear

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ro.pub.cs.systems.eim.trailbuddy.watch.BluetoothLink
import ro.pub.cs.systems.eim.trailbuddy.watch.WatchMessage

data class WatchUiState(

    val bluetoothState: Int = BluetoothLink.STATE_NONE,
    val phoneName: String? = null,

    val hike: WatchMessage.HikeState? = null,
    val permissionMissing: Boolean = false,
    val lastError: String? = null,
)

class WatchStateHolder {
    private val _state = MutableStateFlow(WatchUiState())
    val state: StateFlow<WatchUiState> = _state.asStateFlow()
    val value: WatchUiState get() = _state.value

    fun update(transform: (WatchUiState) -> WatchUiState) = _state.update(transform)
}

class WearApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val watchState = WatchStateHolder()
    val link: WatchLinkClient by lazy { WatchLinkClient(this, appScope, watchState) }
}
