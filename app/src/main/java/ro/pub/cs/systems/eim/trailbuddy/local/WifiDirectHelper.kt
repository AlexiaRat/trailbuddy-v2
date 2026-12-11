package ro.pub.cs.systems.eim.trailbuddy.local

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class P2pDevice(val name: String, val address: String, val status: Int)

data class WifiDirectState(
    val supported: Boolean = true,
    val enabled: Boolean = false,
    val searching: Boolean = false,
    val devices: List<P2pDevice> = emptyList(),
    // null = nu suntem intr-un grup; true = noi suntem proprietarul grupului
    val isOwner: Boolean? = null,
    val error: String? = null,
)

/**
 * Wi-Fi Direct: telefoanele formeaza o retea intre ele, fara router si fara internet. Unul devine
 * proprietarul grupului (IP 192.168.49.1), ceilalti se conecteaza la el; peste retea rulam aceleasi
 * socketuri TCP. Starea vine prin broadcast-urile sistemului WIFI_P2P_*.
 */
@SuppressLint("MissingPermission") // verificat cu hasPermission() inainte de cautare si conectare
class WifiDirectHelper(
    private val context: Context,
    private val onGroupReady: (isOwner: Boolean, ownerIp: String?) -> Unit,
) {
    private val manager: WifiP2pManager? = context.applicationContext.getSystemService(WifiP2pManager::class.java)
    private val channel: WifiP2pManager.Channel? = manager?.initialize(context.applicationContext, context.mainLooper, null)

    private val _state = MutableStateFlow(WifiDirectState(supported = manager != null && channel != null))
    val state: StateFlow<WifiDirectState> = _state.asStateFlow()

    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                    val on = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1) == WifiP2pManager.WIFI_P2P_STATE_ENABLED
                    _state.update { it.copy(enabled = on) }
                }
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> requestPeers()
                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> requestConnectionInfo()
            }
        }
    }

    fun start() {
        if (registered || !_state.value.supported) return
        val filter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
        }
        // broadcast-uri de sistem protejate: doar sistemul le poate trimite
        ContextCompat.registerReceiver(context.applicationContext, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        registered = true
    }

    fun stop() {
        if (registered) runCatching { context.applicationContext.unregisterReceiver(receiver) }
        registered = false
    }

    fun hasPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.NEARBY_WIFI_DEVICES
        } else {
            Manifest.permission.ACCESS_FINE_LOCATION
        }
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun discover() {
        val m = manager ?: return
        if (!hasPermission()) return
        m.discoverPeers(channel, listener("cautarea") { _state.update { it.copy(searching = true, error = null) } })
    }

    fun connect(address: String) {
        val m = manager ?: return
        if (!hasPermission()) return
        val config = WifiP2pConfig().apply { deviceAddress = address }
        m.connect(channel, config, listener("conectarea") { _state.update { it.copy(error = null) } })
    }

    fun leave() {
        manager?.removeGroup(channel, listener("iesirea din grup") { _state.update { it.copy(isOwner = null) } })
    }

    private fun requestPeers() {
        val m = manager ?: return
        if (!hasPermission()) return
        m.requestPeers(channel) { list ->
            val devices = list.deviceList.map { P2pDevice(it.deviceName.ifBlank { it.deviceAddress }, it.deviceAddress, it.status) }
            _state.update { it.copy(devices = devices) }
        }
    }

    private fun requestConnectionInfo() {
        manager?.requestConnectionInfo(channel) { info ->
            if (info != null && info.groupFormed) {
                _state.update { it.copy(isOwner = info.isGroupOwner, searching = false) }
                Log.d(TAG, "grup format, proprietar: ${info.isGroupOwner}, IP: ${info.groupOwnerAddress?.hostAddress}")
                onGroupReady(info.isGroupOwner, info.groupOwnerAddress?.hostAddress)
            } else {
                _state.update { it.copy(isOwner = null) }
            }
        }
    }

    private fun listener(what: String, onOk: () -> Unit) = object : WifiP2pManager.ActionListener {
        override fun onSuccess() = onOk()

        override fun onFailure(reason: Int) {
            val text = when (reason) {
                WifiP2pManager.P2P_UNSUPPORTED -> "Telefonul nu are Wi-Fi Direct."
                WifiP2pManager.BUSY -> "Wi-Fi Direct e ocupat, mai incearca o data."
                else -> "Wi-Fi Direct: $what a esuat. Verifica daca Wi-Fi e pornit."
            }
            Log.w(TAG, "$what a esuat: $reason")
            _state.update { it.copy(error = text, searching = false) }
        }
    }

    companion object {
        private const val TAG = "WifiDirect"

        fun statusText(status: Int): String = when (status) {
            WifiP2pDevice.CONNECTED -> "conectat"
            WifiP2pDevice.INVITED -> "invitat, asteapta acceptul"
            WifiP2pDevice.FAILED -> "conectarea a esuat"
            WifiP2pDevice.AVAILABLE -> "disponibil"
            else -> "indisponibil"
        }
    }
}
