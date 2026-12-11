package ro.pub.cs.systems.eim.trailbuddy.local

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ro.pub.cs.systems.eim.trailbuddy.notifications.NotificationHelper
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingStateHolder
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

data class LocalPeer(val peerId: String, val name: String, val address: String)

data class LocalChatEntry(
    val id: Long,
    val mine: Boolean,
    val from: String,
    val text: String,
    val at: Long,
    val delivered: Boolean = false,
    // prin cate telefoane a trecut pana la noi (0 = direct de la autor)
    val hops: Int = 0,
)

data class IncomingSos(val origin: String, val from: String, val lat: Double?, val lon: Double?, val at: Long, val hops: Int)

data class LocalGroupState(
    val running: Boolean = false,
    val myAddresses: List<String> = emptyList(),
    val port: Int = LocalProtocol.PORT,
    val peers: List<LocalPeer> = emptyList(),
    val messages: List<LocalChatEntry> = emptyList(),
    val incomingSos: IncomingSos? = null,
    val mySosActive: Boolean = false,
    val error: String? = null,
)

/**
 * Grupul local (laboratoarele 6 si 9): fiecare telefon are un ServerSocket TCP pe un fir separat,
 * se anunta prin NSD si se conecteaza la telefoanele gasite. Merge fara internet, cu acelasi Wi-Fi,
 * un hotspot sau un grup Wi-Fi Direct (fara router). Mesajele trec din telefon in telefon (mesh),
 * deci ajung si la cine nu e in raza noastra, daca e cineva intre noi.
 * Pe emulator NSD si Wi-Fi Direct nu merg, de aceea exista si conectarea manuala dupa IP.
 */
class LocalGroupManager(
    private val context: Context,
    private val tracking: TrackingStateHolder,
    private val notifications: NotificationHelper,
    private val myName: () -> String,
) {
    private val _state = MutableStateFlow(LocalGroupState())
    val state: StateFlow<LocalGroupState> = _state.asStateFlow()

    private val myId = UUID.randomUUID().toString()
    private val links = CopyOnWriteArrayList<PeerLink>()
    private val nsd = NsdHelper(context) { host, port -> connectTo(host, port) }
    private val mesh = MeshRelay(myId)

    // in grupul Wi-Fi Direct proprietarul grupului are mereu IP-ul lui; ceilalti se conecteaza la el
    val wifiDirect = WifiDirectHelper(context) { isOwner, ownerIp ->
        if (!isOwner && ownerIp != null) connectTo(ownerIp)
    }

    @Volatile
    private var serverSocket: ServerSocket? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var lastId = 0L

    @Synchronized
    fun start() {
        if (serverSocket != null) return
        val server = try {
            ServerSocket(LocalProtocol.PORT).apply { reuseAddress = true }
        } catch (e: IOException) {
            Log.w(TAG, "nu pot deschide portul ${LocalProtocol.PORT}", e)
            _state.update { it.copy(error = "Nu pot asculta pe portul ${LocalProtocol.PORT}.") }
            return
        }
        serverSocket = server
        // firul serverului: accept() blocheaza, deci nu are voie sa ruleze pe main thread
        Thread({ acceptLoop(server) }, "tcp-accept").start()

        multicastLock = context.applicationContext.getSystemService(WifiManager::class.java)
            ?.createMulticastLock("trailbuddy-nsd")
            ?.apply { setReferenceCounted(false); acquire() }
        nsd.register(LocalProtocol.PORT, myName())
        nsd.discover()
        wifiDirect.start()

        _state.update { it.copy(running = true, myAddresses = localAddresses(), error = null) }
    }

    @Synchronized
    fun stop() {
        nsd.stop()
        wifiDirect.stop()
        multicastLock?.release()
        multicastLock = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        links.forEach { it.close() }
        links.clear()
        _state.update { it.copy(running = false, peers = emptyList()) }
    }

    // conectare manuala (pe emulator: emulatorul se conecteaza la IP-ul telefonului real)
    fun connectTo(host: String, port: Int = LocalProtocol.PORT) {
        if (links.any { it.address == host }) return
        Thread({
            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
                startLink(socket)
            } catch (e: IOException) {
                Log.w(TAG, "conectarea la $host:$port a esuat", e)
                _state.update { it.copy(error = "Nu m-am putut conecta la $host.") }
            }
        }, "tcp-connect").start()
    }

    fun sendChat(text: String): Boolean {
        val clean = LocalProtocol.cleanText(text) ?: return false
        if (links.isEmpty()) return false
        val now = System.currentTimeMillis()
        val id = nextId(now)
        addMessage(LocalChatEntry(id, mine = true, from = "Tu", text = clean, at = now))
        sendOwn(id, LocalMessage.Chat(id, clean, now, myId, myName()))
        return true
    }

    fun sendSos(): Boolean {
        if (links.isEmpty()) return false
        val fix = tracking.state.value.lastFix
        val now = System.currentTimeMillis()
        val id = nextId(now)
        sendOwn(id, LocalMessage.Sos(id, fix?.latitude, fix?.longitude, now, myId, myName()))
        addMessage(LocalChatEntry(id, mine = true, from = "Tu", text = "SOS trimis grupului", at = now))
        _state.update { it.copy(mySosActive = true) }
        return true
    }

    fun cancelSos() {
        val now = System.currentTimeMillis()
        val id = nextId(now)
        sendOwn(id, LocalMessage.SosCancel(id, now, myId, myName()))
        _state.update { it.copy(mySosActive = false) }
    }

    fun dismissIncomingSos() {
        _state.update { it.copy(incomingSos = null) }
        notifications.cancelLocalSos()
    }

    private fun acceptLoop(server: ServerSocket) {
        while (!server.isClosed) {
            val socket = try {
                server.accept()
            } catch (e: IOException) {
                break
            }
            startLink(socket)
        }
    }

    private fun startLink(socket: Socket) {
        val link = PeerLink(socket)
        links += link
        Thread({ link.readLoop() }, "tcp-read-${socket.inetAddress.hostAddress}").start()
        link.send(LocalMessage.Hello(myId, myName()))
    }

    // mesaj scris de noi: il tinem minte (ca sa nu-l primim inapoi) si il pastram pentru cine apare mai tarziu
    private fun sendOwn(id: Long, message: LocalMessage) {
        mesh.markSeen(myId, id)
        mesh.carry(message, System.currentTimeMillis())
        broadcast(message)
    }

    private fun broadcast(message: LocalMessage, except: PeerLink? = null) {
        // scrierea pe socket e blocanta: o facem pe un fir separat, nu pe main
        Thread({ links.forEach { if (it !== except) it.send(message) } }, "tcp-send").start()
    }

    // mesaj nou primit: il dam mai departe celorlalti (mai putin celui de la care a venit) si il pastram
    private fun relay(from: PeerLink, message: LocalMessage) {
        val copy = mesh.forwardCopy(message) ?: return
        broadcast(copy, except = from)
        mesh.carry(copy, System.currentTimeMillis())
    }

    private fun onMessage(link: PeerLink, message: LocalMessage) {
        when (message) {
            is LocalMessage.Hello -> {
                // doua conexiuni spre acelasi telefon (ne-am gasit reciproc prin NSD): o pastram pe prima
                if (message.peerId == myId || links.any { it !== link && it.peerId == message.peerId }) {
                    link.close()
                    return
                }
                link.peerId = message.peerId
                link.name = message.name
                publishPeers()
                // store-and-forward: noul venit primeste ce am adunat pana acum
                mesh.carried(System.currentTimeMillis()).forEach { link.send(it) }
            }
            is LocalMessage.Chat -> {
                link.send(LocalMessage.Ack(message.id))
                if (!mesh.accept(message.origin.ifEmpty { link.address }, message.id)) return
                val from = message.originName.ifEmpty { link.name ?: link.address }
                addMessage(
                    LocalChatEntry(message.id, mine = false, from = from, text = message.text, at = message.sentAt, hops = message.hops),
                )
                notifications.showLocalMessage(from, message.text)
                relay(link, message)
            }
            is LocalMessage.Ack -> _state.update { s ->
                s.copy(messages = s.messages.map { if (it.mine && it.id == message.id) it.copy(delivered = true) else it })
            }
            is LocalMessage.Sos -> {
                link.send(LocalMessage.Ack(message.id))
                val origin = message.origin.ifEmpty { link.address }
                if (!mesh.accept(origin, message.id)) return
                val from = message.originName.ifEmpty { link.name ?: link.address }
                _state.update {
                    it.copy(incomingSos = IncomingSos(origin, from, message.lat, message.lon, message.sentAt, message.hops))
                }
                addMessage(
                    LocalChatEntry(message.id, mine = false, from = from, text = "SOS! Are nevoie de ajutor", at = message.sentAt, hops = message.hops),
                )
                notifications.showLocalSos(from, message.lat, message.lon)
                relay(link, message)
            }
            is LocalMessage.SosCancel -> {
                val origin = message.origin.ifEmpty { link.address }
                if (!mesh.accept(origin, message.id)) return
                val from = message.originName.ifEmpty { link.name ?: link.address }
                if (_state.value.incomingSos?.origin == origin) dismissIncomingSos()
                addMessage(
                    LocalChatEntry(message.id, mine = false, from = from, text = "Sunt bine, alerta anulata", at = message.sentAt, hops = message.hops),
                )
                relay(link, message)
            }
        }
    }

    private fun onClosed(link: PeerLink) {
        links.remove(link)
        publishPeers()
    }

    private fun publishPeers() {
        _state.update { s ->
            s.copy(peers = links.mapNotNull { l -> l.peerId?.let { LocalPeer(it, l.name ?: l.address, l.address) } })
        }
    }

    private fun addMessage(entry: LocalChatEntry) {
        _state.update { it.copy(messages = (it.messages + entry).takeLast(MAX_MESSAGES)) }
    }

    @Synchronized
    private fun nextId(now: Long): Long {
        lastId = maxOf(now, lastId + 1)
        return lastId
    }

    private fun localAddresses(): List<String> = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .mapNotNull { it.hostAddress }
    }.getOrDefault(emptyList())

    // o conexiune TCP cu alt telefon: un fir citeste linii, scrierea e sincronizata
    private inner class PeerLink(private val socket: Socket) {
        val address: String = socket.inetAddress.hostAddress ?: "?"

        @Volatile
        var peerId: String? = null

        @Volatile
        var name: String? = null

        private val reader: BufferedReader = socket.getInputStream().bufferedReader(Charsets.UTF_8)
        private val writer: BufferedWriter = socket.getOutputStream().bufferedWriter(Charsets.UTF_8)

        fun readLoop() {
            try {
                while (true) {
                    val line = reader.readLine() ?: break
                    val message = LocalProtocol.decode(line) ?: continue
                    onMessage(this, message)
                }
            } catch (e: IOException) {
                Log.d(TAG, "conexiunea cu $address s-a inchis: ${e.message}")
            }
            close()
            onClosed(this)
        }

        fun send(message: LocalMessage) {
            try {
                synchronized(writer) {
                    writer.write(LocalProtocol.encode(message))
                    writer.write("\n")
                    writer.flush()
                }
            } catch (e: IOException) {
                Log.w(TAG, "trimiterea spre $address a esuat", e)
                close()
            }
        }

        fun close() {
            runCatching { socket.close() }
        }
    }

    private companion object {
        const val TAG = "LocalGroup"
        const val CONNECT_TIMEOUT_MS = 5_000
        const val MAX_MESSAGES = 100
    }
}
