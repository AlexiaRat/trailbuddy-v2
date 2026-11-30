package ro.pub.cs.systems.eim.trailbuddy.wear

import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.watch.BluetoothLink
import ro.pub.cs.systems.eim.trailbuddy.watch.WatchMessage

class WatchLinkClient(
    private val context: Context,
    private val scope: CoroutineScope,
    private val state: WatchStateHolder,
) {
    private val handler = Handler(Looper.getMainLooper()) { msg ->
        when (msg.what) {
            BluetoothLink.MSG_STATE_CHANGE -> onBluetoothState(msg.arg1)
            BluetoothLink.MSG_DEVICE_NAME -> state.update { it.copy(phoneName = msg.obj as? String) }
            BluetoothLink.MSG_READ -> (msg.obj as? WatchMessage)?.let { onMessage(it) }
            BluetoothLink.MSG_ERROR -> (msg.obj as? String)?.let { text -> state.update { it.copy(lastError = text) } }
        }
        true
    }

    private val bluetooth = BluetoothLink(context, handler)

    @Volatile
    private var wanted = false
    private var retryJob: Job? = null

    fun connect() {
        wanted = true
        retryJob?.cancel()
        val permitted = BluetoothLink.hasConnectPermission(context)
        state.update { it.copy(permissionMissing = !permitted) }
        if (!permitted) return
        if (bluetooth.linkState != BluetoothLink.STATE_NONE) return
        val adapter = BluetoothLink.adapter(context)
        if (adapter == null || !adapter.isEnabled) {
            state.update { it.copy(lastError = "Bluetooth e oprit pe ceas.") }
            return
        }
        val phone = BluetoothLink.bondedPeer(adapter)
        if (phone == null) {
            state.update { it.copy(lastError = "Niciun telefon imperecheat.") }
            return
        }
        bluetooth.connect(phone)
    }

    fun disconnect() {
        wanted = false
        retryJob?.cancel()
        bluetooth.stop()
    }

    fun send(message: WatchMessage) {
        scope.launch(Dispatchers.IO) { bluetooth.send(message) }
    }

    private fun onBluetoothState(btState: Int) {
        state.update {
            it.copy(
                bluetoothState = btState,
                lastError = if (btState == BluetoothLink.STATE_CONNECTED) null else it.lastError,
            )
        }

        if (btState == BluetoothLink.STATE_CONNECTED) send(WatchMessage.Ping(System.currentTimeMillis()))

        if (btState == BluetoothLink.STATE_NONE && wanted) {
            retryJob?.cancel()
            retryJob = scope.launch {
                delay(RETRY_MS)
                if (wanted) connect()
            }
        }
    }

    private fun onMessage(message: WatchMessage) {
        if (message is WatchMessage.HikeState) state.update { it.copy(hike = message) }
    }

    private companion object {
        const val RETRY_MS = 5_000L
    }
}
