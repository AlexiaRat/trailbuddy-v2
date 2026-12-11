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
import ro.pub.cs.systems.eim.trailbuddy.notifications.NotificationHelper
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
    val messages: List<ChatEntry> = emptyList(),
    // momentul in care ceasul a trimis SOS; null daca nu e nicio alerta activa
    val sosAt: Long? = null,
)

class WatchLinkManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val tracking: TrackingStateHolder,
    private val notifications: NotificationHelper,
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

    private val log = WatchMessageLog()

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

    // mesaj de pe telefon pe ceas; false daca textul e gol sau ceasul nu e conectat
    fun sendText(text: String): Boolean {
        val clean = WatchTexts.sanitize(text) ?: return false
        if (bluetooth.linkState != BluetoothLink.STATE_CONNECTED) return false
        val now = System.currentTimeMillis()
        val id = log.nextId(now)
        log.outgoing(id, clean, now)
        publishLog()
        send(WatchMessage.TextMessage(id, clean, now))
        return true
    }

    fun dismissSos() {
        _state.update { it.copy(sosAt = null) }
        notifications.cancelWatchSos()
    }

    private fun handle(message: WatchMessage) {
        _state.update { it.copy(lastSeen = System.currentTimeMillis()) }
        when (message) {
            is WatchMessage.Command -> runCommand(message.action)
            is WatchMessage.Ping -> send(tracking.state.value.toMessage())
            is WatchMessage.QuickReply -> onQuickReply(message)
            is WatchMessage.Ack -> if (log.markDelivered(message.id)) publishLog()
            is WatchMessage.Sos -> onSos(message)
            WatchMessage.SosCancel -> onSosCancel()
            is WatchMessage.HikeState, is WatchMessage.TextMessage -> Unit
        }
    }

    private fun onQuickReply(reply: WatchMessage.QuickReply) {
        // confirmam mereu, si pentru un duplicat, ca ceasul sa nu-l mai retrimita
        send(WatchMessage.Ack(reply.id))
        val text = QuickReplyCode.fromCode(reply.code)?.label ?: reply.text
        log.incoming(reply.id, text, reply.sentAt) ?: return
        publishLog()
        notifications.showWatchReply(_state.value.deviceName ?: "Ceasul", text)
    }

    private fun onSos(sos: WatchMessage.Sos) {
        _state.update { it.copy(sosAt = sos.sentAt) }
        notifications.showWatchSos(tracking.state.value.lastFix)
    }

    private fun onSosCancel() {
        _state.update { it.copy(sosAt = null) }
        notifications.cancelWatchSos()
        notifications.showWatchReply(_state.value.deviceName ?: "Ceasul", "Alerta SOS a fost anulata")
    }

    private fun publishLog() = _state.update { it.copy(messages = log.snapshot()) }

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
