package ro.pub.cs.systems.eim.trailbuddy.watch

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingService
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingStateHolder
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingUiState

data class WatchLinkState(

    val bluetoothState: Int = BluetoothLink.STATE_NONE,
    val deviceName: String? = null,
    val permissionMissing: Boolean = false,
    val adapterEnabled: Boolean = false,
    val error: String? = null,

    val lastSeen: Long? = null,
)

class WatchLinkManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val tracking: TrackingStateHolder,
) {
    private val _state = MutableStateFlow(WatchLinkState())
    val state: StateFlow<WatchLinkState> = _state.asStateFlow()

    private val handler = Handler(Looper.getMainLooper()) { msg ->
        when (msg.what) {
            BluetoothLink.MSG_STATE_CHANGE -> onBluetoothState(msg.arg1)
            BluetoothLink.MSG_DEVICE_NAME -> _state.update { it.copy(deviceName = msg.obj as? String) }
            BluetoothLink.MSG_READ -> (msg.obj as? WatchMessage)?.let { handle(it) }
            BluetoothLink.MSG_ERROR -> (msg.obj as? String)?.let { text -> _state.update { it.copy(error = text) } }
        }
        true
    }

    private val bluetooth = BluetoothLink(context, handler)

    private var pushJob: Job? = null

    @Synchronized
    fun start() {
        if (pushJob == null) {
            pushJob = scope.launch { pushStateToWatch() }
        }
        val permitted = BluetoothLink.hasConnectPermission(context)
        val adapter = BluetoothLink.adapter(context)
        _state.update { it.copy(permissionMissing = !permitted, adapterEnabled = adapter?.isEnabled == true) }
        if (!permitted) return
        if (adapter == null || !adapter.isEnabled) {
            _state.update { it.copy(error = "Bluetooth e oprit pe telefon.") }
            return
        }
        _state.update { it.copy(error = null) }
        if (bluetooth.linkState == BluetoothLink.STATE_NONE) bluetooth.startServer()
    }

    fun disconnect() = bluetooth.disconnect()

    private fun handle(message: WatchMessage) {
        _state.update { it.copy(lastSeen = System.currentTimeMillis()) }
        when (message) {
            is WatchMessage.Command -> runCommand(message.action)
            is WatchMessage.Ping -> send(tracking.state.value.toMessage())
            is WatchMessage.HikeState -> Unit
        }
    }

    private fun send(message: WatchMessage) {
        scope.launch(Dispatchers.IO) { bluetooth.send(message) }
    }

    private suspend fun pushStateToWatch() {
        tracking.state.map { it.toMessage() }
            .distinctUntilChanged()
            .conflate()
            .collect { message ->
                send(message)
                delay(PUSH_INTERVAL_MS)
            }
    }

    private fun onBluetoothState(btState: Int) {
        _state.update {
            it.copy(
                bluetoothState = btState,
                deviceName = if (btState == BluetoothLink.STATE_CONNECTED) it.deviceName else null,
                error = if (btState == BluetoothLink.STATE_CONNECTED) null else it.error,
            )
        }

        if (btState == BluetoothLink.STATE_CONNECTED) send(tracking.state.value.toMessage())
    }

    private fun runCommand(action: String) {
        try {
            when (action) {
                WatchMessage.Command.PAUSE -> TrackingService.pause(context)
                WatchMessage.Command.RESUME -> TrackingService.resume(context)
                WatchMessage.Command.STOP -> TrackingService.stop(context)
            }
        } catch (e: Exception) {
            Log.w(TAG, "comanda $action de la ceas a fost refuzata de sistem", e)
        }
    }

    private fun TrackingUiState.toMessage() = WatchMessage.HikeState(
        status = status.name,
        accumulatedMs = timer.accumulatedMs,
        runningSinceEpochMs = timer.runningSince,
        distanceMeters = distanceMeters,
        elevationGainMeters = elevationGainMeters,
    )

    private companion object {
        const val TAG = "WatchLink"
        const val PUSH_INTERVAL_MS = 2_000L
    }
}
