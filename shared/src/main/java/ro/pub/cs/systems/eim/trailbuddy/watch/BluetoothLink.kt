package ro.pub.cs.systems.eim.trailbuddy.watch

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.util.Log
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException

data class BluetoothPeer(val name: String, val address: String)

@SuppressLint("MissingPermission")
class BluetoothLink(private val context: Context, private val handler: Handler) {
    private val adapter: BluetoothAdapter? = adapter(context)

    @Volatile
    var linkState: Int = STATE_NONE
        private set

    private var acceptThread: AcceptThread? = null
    private var connectThread: ConnectThread? = null
    private var connectedThread: ConnectedThread? = null

    @Volatile
    private var serverMode = false

    @Volatile
    var peer: BluetoothPeer? = null
        private set

    @Synchronized
    fun startServer() {
        if (!hasConnectPermission(context)) {
            error("Permite Bluetooth pentru TrailBuddy.")
            return
        }
        if (adapter == null || !adapter.isEnabled) {
            error("Bluetooth e oprit.")
            return
        }
        serverMode = true
        connectThread?.cancel()
        connectThread = null
        if (linkState == STATE_CONNECTED) return
        if (acceptThread == null) {
            acceptThread = AcceptThread().also { it.start() }
        }
        setState(STATE_LISTEN)
    }

    @Synchronized
    fun connect(device: BluetoothDevice) {
        if (!hasConnectPermission(context)) {
            error("Permite Bluetooth pentru TrailBuddy.")
            return
        }
        serverMode = false
        if (linkState == STATE_CONNECTING) {
            connectThread?.cancel()
            connectThread = null
        }
        connectedThread?.cancel()
        connectedThread = null
        connectThread = ConnectThread(device).also { it.start() }
        setState(STATE_CONNECTING)
    }

    fun send(message: WatchMessage): Boolean {
        val thread = synchronized(this) {
            if (linkState != STATE_CONNECTED) return false
            connectedThread
        } ?: return false
        val ok = thread.write(WatchProtocol.encode(message))

        if (ok) handler.obtainMessage(MSG_WRITE, message).sendToTarget()
        return ok
    }

    fun disconnect() {
        val restart: Boolean
        synchronized(this) {
            restart = serverMode
            connectThread?.cancel()
            connectThread = null
            connectedThread?.cancel()
            connectedThread = null
            peer = null
            setState(STATE_NONE)
        }
        if (restart) startServer()
    }

    @Synchronized
    fun stop() {
        serverMode = false
        connectThread?.cancel()
        connectThread = null
        connectedThread?.cancel()
        connectedThread = null
        acceptThread?.cancel()
        acceptThread = null
        peer = null
        setState(STATE_NONE)
    }

    @Synchronized
    private fun connected(socket: BluetoothSocket, device: BluetoothDevice) {
        connectThread = null
        connectedThread?.cancel()

        acceptThread?.cancel()
        acceptThread = null

        connectedThread = ConnectedThread(socket).also { it.start() }
        val name = runCatching { device.name }.getOrNull() ?: device.address
        peer = BluetoothPeer(name, device.address)
        handler.obtainMessage(MSG_DEVICE_NAME, name).sendToTarget()
        handler.obtainMessage(MSG_DEVICE_INFO, peer).sendToTarget()
        setState(STATE_CONNECTED)
    }

    private fun connectionFailed() {
        error("Nu m-am putut conecta la celalalt dispozitiv.")
        synchronized(this) {
            connectThread = null
            setState(STATE_NONE)
        }
        if (serverMode) startServer()
    }

    private fun connectionLost() {
        error("Legatura Bluetooth s-a pierdut.")
        synchronized(this) {
            connectedThread = null
            peer = null
            setState(STATE_NONE)
        }
        if (serverMode) startServer()
    }

    @Synchronized
    private fun setState(state: Int) {
        if (linkState == state) return
        linkState = state
        Log.d(TAG, "stare: ${stateName(state)}")
        handler.obtainMessage(MSG_STATE_CHANGE, state, -1).sendToTarget()
    }

    private fun error(text: String) {
        Log.w(TAG, text)
        handler.obtainMessage(MSG_ERROR, text).sendToTarget()
    }

    private inner class AcceptThread : Thread("bt-accept") {
        private val serverSocket: BluetoothServerSocket? = try {
            adapter?.listenUsingRfcommWithServiceRecord(WatchProtocol.SERVICE_NAME, WatchProtocol.SERVICE_UUID)
        } catch (e: IOException) {
            Log.e(TAG, "listenUsingRfcomm a esuat", e)
            null
        } catch (e: SecurityException) {
            Log.e(TAG, "fara permisiune Bluetooth", e)
            null
        }

        override fun run() {
            val server = serverSocket
            while (server != null && this@BluetoothLink.linkState != STATE_CONNECTED) {
                val socket = try {
                    server.accept()
                } catch (e: IOException) {
                    break
                } ?: break
                val remote = socket.remoteDevice
                synchronized(this@BluetoothLink) {
                    when (this@BluetoothLink.linkState) {
                        STATE_LISTEN, STATE_CONNECTING -> connected(socket, remote)
                        else -> runCatching { socket.close() }
                    }
                }
            }

            synchronized(this@BluetoothLink) {
                if (acceptThread === this) {
                    acceptThread = null
                    runCatching { serverSocket?.close() }
                    if (this@BluetoothLink.linkState == STATE_LISTEN) setState(STATE_NONE)
                }
            }
        }

        fun cancel() {
            runCatching { serverSocket?.close() }
        }
    }

    private inner class ConnectThread(private val device: BluetoothDevice) : Thread("bt-connect") {
        private val socket: BluetoothSocket? = try {
            device.createRfcommSocketToServiceRecord(WatchProtocol.SERVICE_UUID)
        } catch (e: IOException) {
            null
        } catch (e: SecurityException) {
            null
        }

        override fun run() {
            val s = socket ?: return connectionFailed()
            try {
                s.connect()
            } catch (e: IOException) {
                runCatching { s.close() }
                connectionFailed()
                return
            } catch (e: SecurityException) {
                runCatching { s.close() }
                connectionFailed()
                return
            }
            connected(s, device)
        }

        fun cancel() {
            runCatching { socket?.close() }
        }
    }

    private inner class ConnectedThread(private val socket: BluetoothSocket) : Thread("bt-connected") {
        private val reader: BufferedReader? = runCatching { socket.inputStream.bufferedReader(Charsets.UTF_8) }.getOrNull()
        private val writer: BufferedWriter? = runCatching { socket.outputStream.bufferedWriter(Charsets.UTF_8) }.getOrNull()

        @Volatile
        private var cancelled = false

        override fun run() {
            val input = reader ?: return connectionLost()
            try {
                while (!cancelled) {
                    val line = input.readLine() ?: break
                    val message = WatchProtocol.decode(line) ?: continue
                    handler.obtainMessage(MSG_READ, message).sendToTarget()
                }
            } catch (e: IOException) {
                Log.d(TAG, "citirea s-a oprit: ${e.message}")
            }
            if (!cancelled) connectionLost()
        }

        fun write(line: String): Boolean {
            val out = writer ?: return false
            return try {
                synchronized(out) {
                    out.write(line)
                    out.write("\n")
                    out.flush()
                }
                true
            } catch (e: IOException) {
                Log.w(TAG, "scrierea a esuat", e)
                false
            }
        }

        fun cancel() {
            cancelled = true
            runCatching { socket.close() }
        }
    }

    companion object {
        private const val TAG = "BluetoothLink"

        const val STATE_NONE = 0
        const val STATE_LISTEN = 1
        const val STATE_CONNECTING = 2
        const val STATE_CONNECTED = 3

        const val MSG_STATE_CHANGE = 1
        const val MSG_READ = 2
        const val MSG_DEVICE_NAME = 3
        const val MSG_ERROR = 4
        const val MSG_WRITE = 5
        const val MSG_DEVICE_INFO = 6

        fun stateName(state: Int) = when (state) {
            STATE_LISTEN -> "LISTEN"
            STATE_CONNECTING -> "CONNECTING"
            STATE_CONNECTED -> "CONNECTED"
            else -> "NONE"
        }

        fun adapter(context: Context): BluetoothAdapter? =
            context.getSystemService(BluetoothManager::class.java)?.adapter

        fun hasConnectPermission(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

        @SuppressLint("MissingPermission")
        fun bondedPeer(adapter: BluetoothAdapter?, preferredAddress: String? = null): BluetoothDevice? {
            val bonded = runCatching { adapter?.bondedDevices?.toList() }.getOrNull().orEmpty()
            preferredAddress?.let { wanted ->
                bonded.firstOrNull { it.address.equals(wanted, ignoreCase = true) }?.let { return it }
            }
            return bonded.firstOrNull { it.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.PHONE }
                ?: bonded.firstOrNull()
        }
    }
}
