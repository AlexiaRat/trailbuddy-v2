package ro.pub.cs.systems.eim.trailbuddy.local

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log

/**
 * Descoperirea telefoanelor din acelasi Wi-Fi prin NSD (mDNS / DNS-SD), ca la laboratorul 9:
 * fiecare telefon isi anunta serviciul _trailbuddy._tcp cu portul ServerSocket-ului, iar cand
 * gasim alt serviciu il rezolvam (IP + port) si ne conectam la el prin TCP.
 */
class NsdHelper(context: Context, private val onPeerFound: (host: String, port: Int) -> Unit) {
    private val nsd = context.applicationContext.getSystemService(NsdManager::class.java)

    private var myServiceName: String? = null
    private var registration: NsdManager.RegistrationListener? = null
    private var discovery: NsdManager.DiscoveryListener? = null

    fun register(port: Int, displayName: String) {
        if (registration != null) return
        val info = NsdServiceInfo().apply {
            serviceName = "TrailBuddy-" + displayName.filter { it.isLetterOrDigit() }.take(20)
            serviceType = LocalProtocol.SERVICE_TYPE
            setPort(port)
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) {
                // sistemul poate schimba numele daca e deja folosit in retea
                myServiceName = info.serviceName
                Log.d(TAG, "anuntat ca ${info.serviceName}")
            }

            override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                Log.w(TAG, "anuntarea a esuat: $errorCode")
            }

            override fun onServiceUnregistered(info: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) = Unit
        }
        registration = listener
        runCatching { nsd?.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    fun discover() {
        if (discovery != null) return
        val listener = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(info: NsdServiceInfo) {
                if (info.serviceName == myServiceName) return
                resolve(info)
            }

            override fun onDiscoveryStarted(serviceType: String) = Unit
            override fun onServiceLost(info: NsdServiceInfo) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(TAG, "cautarea nu a pornit: $errorCode")
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        discovery = listener
        runCatching { nsd?.discoverServices(LocalProtocol.SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    @Suppress("DEPRECATION")
    private fun resolve(info: NsdServiceInfo) {
        runCatching {
            nsd?.resolveService(info, object : NsdManager.ResolveListener {
                override fun onServiceResolved(resolved: NsdServiceInfo) {
                    val host = resolved.host?.hostAddress ?: return
                    Log.d(TAG, "gasit ${resolved.serviceName} la $host:${resolved.port}")
                    onPeerFound(host, resolved.port)
                }

                override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                    Log.d(TAG, "nu am putut rezolva ${info.serviceName}: $errorCode")
                }
            })
        }
    }

    fun stop() {
        registration?.let { runCatching { nsd?.unregisterService(it) } }
        discovery?.let { runCatching { nsd?.stopServiceDiscovery(it) } }
        registration = null
        discovery = null
        myServiceName = null
    }

    private companion object {
        const val TAG = "LocalNsd"
    }
}
