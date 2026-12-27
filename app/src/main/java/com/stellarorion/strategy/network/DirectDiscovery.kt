package com.stellarorion.strategy.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log

/** A directly-hosted Orion room found on the local network via NSD/mDNS. */
data class DiscoveredHost(
    val serviceName: String,
    val hostIp: String,
    val port: Int
)

object DirectNet {
    /** mDNS service type used for direct 2-device sessions (no relay server). */
    const val SERVICE_TYPE = "_orion4x._tcp."
    const val DEFAULT_ROOM_NAME = "Orion Direct"
}

/**
 * Registers the hosting device on the local network so other commanders can
 * discover this room without typing an IP address.
 */
class DirectGameAdvertiser(context: Context) {
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private var registrationListener: NsdManager.RegistrationListener? = null

    fun register(port: Int, roomName: String) {
        unregister()
        val sanitized = roomName.filter { it.isLetterOrDigit() || it == ' ' || it == '-' }
            .trim()
            .take(20)
            .ifBlank { DirectNet.DEFAULT_ROOM_NAME }

        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) {
                Log.i("OrionNSD", "Advertising room '${info.serviceName}' on port $port")
            }
            override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                Log.w("OrionNSD", "Registration failed: $errorCode")
            }
            override fun onServiceUnregistered(info: NsdServiceInfo) {}
            override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
        }
        registrationListener = listener

        val serviceInfo = NsdServiceInfo().apply {
            setServiceName(sanitized)
            setServiceType(DirectNet.SERVICE_TYPE)
            setPort(port)
        }
        runCatching {
            nsdManager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    fun unregister() {
        registrationListener?.let { listener ->
            runCatching { nsdManager.unregisterService(listener) }
            registrationListener = null
        }
    }
}

/**
 * Scans the local network for directly-hosted Orion rooms. Found hosts are
 * forwarded via [onFound] (duplicates suppressed by service name).
 */
class DirectGameDiscovery(context: Context) {
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private val known = mutableSetOf<String>()

    fun start(onFound: (DiscoveredHost) -> Unit, onLost: (String) -> Unit) {
        stop()
        synchronized(known) { known.clear() }

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {
                Log.i("OrionNSD", "Direct scan started")
            }
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w("OrionNSD", "Scan start failed: $errorCode")
                discoveryListener = null
            }
            override fun onServiceFound(info: NsdServiceInfo) {
                if (!info.serviceType.equals(DirectNet.SERVICE_TYPE, ignoreCase = true)) return
                nsdManager.resolveService(info, object : NsdManager.ResolveListener {
                    override fun onServiceResolved(resolved: NsdServiceInfo) {
                        val ip = resolved.host?.hostAddress ?: return
                        val host = DiscoveredHost(
                            serviceName = resolved.serviceName ?: "Orion Room",
                            hostIp = ip,
                            port = resolved.port
                        )
                        val fresh = synchronized(known) { known.add(host.serviceName) }
                        if (fresh) onFound(host)
                    }
                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                        Log.w("OrionNSD", "Resolve failed: $errorCode")
                    }
                })
            }
            override fun onServiceLost(info: NsdServiceInfo, errorCode: Int) {
                val removed = synchronized(known) { known.remove(info.serviceName) }
                if (removed) onLost(info.serviceName ?: "Orion Room")
            }
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }
        discoveryListener = listener
        runCatching {
            nsdManager.discoverServices(DirectNet.SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    fun stop() {
        discoveryListener?.let { listener ->
            runCatching { nsdManager.stopServiceDiscovery(listener) }
            discoveryListener = null
        }
    }
}
