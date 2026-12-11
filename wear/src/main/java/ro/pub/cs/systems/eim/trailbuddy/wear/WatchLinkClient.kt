package ro.pub.cs.systems.eim.trailbuddy.wear

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.watch.QuickReplyCode
import ro.pub.cs.systems.eim.trailbuddy.watch.WatchMessageLog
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
    private val log = WatchMessageLog()
    private var sosJob: Job? = null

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

    fun sendQuickReply(code: QuickReplyCode) {
        if (bluetooth.linkState != BluetoothLink.STATE_CONNECTED) return
        val now = System.currentTimeMillis()
        val id = log.nextId(now)
        log.outgoing(id, code.label, now)
        publishLog()
        send(WatchMessage.QuickReply(id, code.name, code.label, now))
    }

    // numaratoarea lasa timp de anulare daca SOS-ul a fost apasat din greseala
    fun startSos() {
        if (state.value.sos !is SosPhase.None) return
        sosJob = scope.launch {
            for (left in SOS_COUNTDOWN_S downTo 1) {
                state.update { it.copy(sos = SosPhase.Countdown(left)) }
                vibrate(150)
                delay(1_000)
            }
            sendSos()
        }
    }

    fun cancelSos() {
        sosJob?.cancel()
        sosJob = null
        val wasSent = state.value.sos is SosPhase.Sent
        state.update { it.copy(sos = SosPhase.None) }
        if (wasSent) send(WatchMessage.SosCancel)
    }

    private fun sendSos() {
        val connected = bluetooth.linkState == BluetoothLink.STATE_CONNECTED
        state.update { it.copy(sos = SosPhase.Sent(delivered = connected)) }
        vibrate(600)
        if (connected) send(WatchMessage.Sos(System.currentTimeMillis()))
    }

    private fun publishLog() = state.update { it.copy(messages = log.snapshot()) }

    @Suppress("DEPRECATION")
    private fun vibrate(ms: Long) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }
        vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private fun onBluetoothState(btState: Int) {
        state.update {
            it.copy(
                bluetoothState = btState,
                lastError = if (btState == BluetoothLink.STATE_CONNECTED) null else it.lastError,
            )
        }

        if (btState == BluetoothLink.STATE_CONNECTED) {
            send(WatchMessage.Ping(System.currentTimeMillis()))
            // SOS dat cat timp telefonul era departe: il trimitem acum
            val sos = state.value.sos
            if (sos is SosPhase.Sent && !sos.delivered) sendSos()
        }

        if (btState == BluetoothLink.STATE_NONE && wanted) {
            retryJob?.cancel()
            retryJob = scope.launch {
                delay(RETRY_MS)
                if (wanted) connect()
            }
        }
    }

    private fun onMessage(message: WatchMessage) {
        when (message) {
            is WatchMessage.HikeState -> state.update { it.copy(hike = message) }
            is WatchMessage.TextMessage -> {
                send(WatchMessage.Ack(message.id))
                if (log.incoming(message.id, message.text, message.sentAt) != null) {
                    publishLog()
                    vibrate(300)
                }
            }
            is WatchMessage.Ack -> if (log.markDelivered(message.id)) publishLog()
            else -> Unit
        }
    }

    private companion object {
        const val RETRY_MS = 5_000L
        const val SOS_COUNTDOWN_S = 10
    }
}
