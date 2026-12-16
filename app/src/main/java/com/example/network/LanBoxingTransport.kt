package com.example.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.example.model.BoxingAction
import com.example.model.HeroAvatar
import com.example.model.HeroCostume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.Locale

data class DiscoveredLanRoom(
    val hostIp: String,
    val port: Int,
    val roomName: String,
    val hostHero: HeroAvatar,
    val hostCostume: HeroCostume,
    val lastSeenMs: Long
)

sealed class LanMatchEvent {
    data class PeerConnected(val peerHero: HeroAvatar, val peerCostume: HeroCostume, val isHost: Boolean) : LanMatchEvent()
    data class RemoteState(
        val x: Float,
        val z: Float,
        val yawDeg: Float,
        val hp: Int,
        val stamina: Float,
        val action: BoxingAction,
        val actionProgress: Float,
        val hitFlash: Float,
        val walkPhase: Float,
        val hero: HeroAvatar,
        val costume: HeroCostume
    ) : LanMatchEvent()

    data class RemoteHitOnLocal(
        val damage: Int,
        val isCritical: Boolean,
        val isBlocked: Boolean,
        val knockX: Float,
        val knockZ: Float
    ) : LanMatchEvent()

    data object RematchRequested : LanMatchEvent()
    data object PeerDisconnected : LanMatchEvent()
    data class Error(val message: String) : LanMatchEvent()
}

class LanBoxingTransport(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onEvent: (LanMatchEvent) -> Unit
) {
    companion object {
        const val DEFAULT_TCP_PORT = 38472
        const val DISCOVERY_UDP_PORT = 38473
        private const val BEACON_PREFIX = "YUSUF_SALIHA_BOX_V1"
        private const val NSD_TYPE = "_yusufsalihabox._tcp."
    }

    private val _discoveredRooms = MutableStateFlow<List<DiscoveredLanRoom>>(emptyList())
    val discoveredRooms: StateFlow<List<DiscoveredLanRoom>> = _discoveredRooms.asStateFlow()

    private val _isHosting = MutableStateFlow(false)
    val isHosting: StateFlow<Boolean> = _isHosting.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _localIp = MutableStateFlow(resolveLocalIpv4Address())
    val localIp: StateFlow<String> = _localIp.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var activeSocket: Socket? = null
    private var writer: BufferedWriter? = null
    private val writeLock = Any()

    private var hostAcceptJob: Job? = null
    private var hostBeaconJob: Job? = null
    private var discoveryJob: Job? = null
    private var readerJob: Job? = null

    private var nsdManager: NsdManager? = null
    private var nsdRegistrationListener: NsdManager.RegistrationListener? = null
    private var nsdDiscoveryListener: NsdManager.DiscoveryListener? = null

    fun refreshLocalIp(): String {
        val ip = resolveLocalIpv4Address()
        _localIp.value = ip
        return ip
    }

    fun startDiscovery() {
        refreshLocalIp()
        if (discoveryJob?.isActive == true) return
        discoveryJob = scope.launch(Dispatchers.IO) {
            val map = LinkedHashMap<String, DiscoveredLanRoom>()
            var udpSocket: DatagramSocket? = null
            try {
                udpSocket = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 1000
                    bind(InetSocketAddress(DISCOVERY_UDP_PORT))
                }
                val buf = ByteArray(512)
                while (isActive) {
                    val now = System.currentTimeMillis()
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        udpSocket.receive(packet)
                        val msg = String(packet.data, 0, packet.length, Charsets.UTF_8).trim()
                        val parts = msg.split("|")
                        if (parts.size >= 6 && parts[0] == BEACON_PREFIX) {
                            val senderIp = packet.address.hostAddress ?: continue
                            if (senderIp == _localIp.value) continue
                            val roomName = parts[1]
                            val hero = HeroAvatar.fromId(parts[2])
                            val costume = HeroCostume.fromId(parts[3])
                            val port = parts[4].toIntOrNull() ?: DEFAULT_TCP_PORT
                            val key = "$senderIp:$port"
                            map[key] = DiscoveredLanRoom(
                                hostIp = senderIp,
                                port = port,
                                roomName = roomName,
                                hostHero = hero,
                                hostCostume = costume,
                                lastSeenMs = now
                            )
                        }
                    } catch (_: Exception) {
                        // Socket timeout tick - prune stale rooms
                    }
                    val cutoff = now - 3500L
                    val iterator = map.entries.iterator()
                    while (iterator.hasNext()) {
                        if (iterator.next().value.lastSeenMs < cutoff) iterator.remove()
                    }
                    _discoveredRooms.value = map.values.toList()
                }
            } catch (_: Exception) {
                // UDP port unavailable, NSD + manual IP remain active
            } finally {
                runCatching { udpSocket?.close() }
            }
        }
        startNsdDiscovery()
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        stopNsdDiscovery()
        _discoveredRooms.value = emptyList()
    }

    fun startHosting(
        roomName: String,
        hostHero: HeroAvatar,
        hostCostume: HeroCostume
    ) {
        stopSession()
        refreshLocalIp()
        _isHosting.value = true

        hostAcceptJob = scope.launch(Dispatchers.IO) {
            try {
                val srv = try {
                    ServerSocket(DEFAULT_TCP_PORT)
                } catch (_: Exception) {
                    ServerSocket(0)
                }
                serverSocket = srv
                val tcpPort = srv.localPort

                registerNsdService(roomName, tcpPort)
                startHostBeacon(roomName, hostHero, hostCostume, tcpPort)

                val client = srv.accept()
                client.tcpNoDelay = true
                activeSocket = client
                hostBeaconJob?.cancel()
                unregisterNsdService()
                _isHosting.value = false
                _isConnected.value = true

                startSocketReader(client, hostHero, hostCostume, isHost = true)
            } catch (e: Exception) {
                if (isActive) {
                    _isHosting.value = false
                    onEvent(LanMatchEvent.Error(e.message ?: "Oda başlatılamadı"))
                }
            }
        }
    }

    fun connectToHost(
        hostIp: String,
        port: Int = DEFAULT_TCP_PORT,
        localHero: HeroAvatar,
        localCostume: HeroCostume
    ) {
        stopSession()
        scope.launch(Dispatchers.IO) {
            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(hostIp.trim(), port), 4500)
                socket.tcpNoDelay = true
                activeSocket = socket
                _isConnected.value = true
                startSocketReader(socket, localHero, localCostume, isHost = false)
            } catch (e: Exception) {
                _isConnected.value = false
                onEvent(LanMatchEvent.Error(e.message ?: "Odaya bağlanılamadı"))
            }
        }
    }

    private fun startHostBeacon(
        roomName: String,
        hero: HeroAvatar,
        costume: HeroCostume,
        tcpPort: Int
    ) {
        hostBeaconJob?.cancel()
        hostBeaconJob = scope.launch(Dispatchers.IO) {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket().apply { broadcast = true }
                val payload = "$BEACON_PREFIX|$roomName|${hero.id}|${costume.id}|$tcpPort|1"
                val bytes = payload.toByteArray(Charsets.UTF_8)
                val targets = collectBroadcastAddresses()
                while (isActive && !_isConnected.value) {
                    for (addr in targets) {
                        runCatching {
                            socket.send(DatagramPacket(bytes, bytes.size, addr, DISCOVERY_UDP_PORT))
                        }
                    }
                    delay(750L)
                }
            } catch (_: Exception) {
                // Ignore broadcast failure
            } finally {
                runCatching { socket?.close() }
            }
        }
    }

    private fun startSocketReader(
        socket: Socket,
        localHero: HeroAvatar,
        localCostume: HeroCostume,
        isHost: Boolean
    ) {
        writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
        sendLine("HELLO|${localHero.id}|${localCostume.id}")

        readerJob = scope.launch(Dispatchers.IO) {
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                var announcedPeer = false
                while (isActive) {
                    val line = reader.readLine() ?: break
                    val parts = line.split("|")
                    if (parts.isEmpty()) continue
                    when (parts[0]) {
                        "HELLO" -> {
                            if (parts.size >= 3 && !announcedPeer) {
                                announcedPeer = true
                                onEvent(
                                    LanMatchEvent.PeerConnected(
                                        peerHero = HeroAvatar.fromId(parts[1]),
                                        peerCostume = HeroCostume.fromId(parts[2]),
                                        isHost = isHost
                                    )
                                )
                            }
                        }
                        "STATE" -> {
                            if (parts.size >= 12) {
                                val action = runCatching { BoxingAction.valueOf(parts[6]) }.getOrDefault(BoxingAction.IDLE)
                                onEvent(
                                    LanMatchEvent.RemoteState(
                                        x = parts[1].toFloatOrNull() ?: 0f,
                                        z = parts[2].toFloatOrNull() ?: 0f,
                                        yawDeg = parts[3].toFloatOrNull() ?: 0f,
                                        hp = parts[4].toIntOrNull() ?: 100,
                                        stamina = parts[5].toFloatOrNull() ?: 1f,
                                        action = action,
                                        actionProgress = parts[7].toFloatOrNull() ?: 0f,
                                        hitFlash = parts[8].toFloatOrNull() ?: 0f,
                                        walkPhase = parts[9].toFloatOrNull() ?: 0f,
                                        hero = HeroAvatar.fromId(parts[10]),
                                        costume = HeroCostume.fromId(parts[11])
                                    )
                                )
                            }
                        }
                        "HIT" -> {
                            if (parts.size >= 6) {
                                onEvent(
                                    LanMatchEvent.RemoteHitOnLocal(
                                        damage = parts[1].toIntOrNull() ?: 10,
                                        isCritical = parts[2] == "1",
                                        isBlocked = parts[3] == "1",
                                        knockX = parts[4].toFloatOrNull() ?: 0f,
                                        knockZ = parts[5].toFloatOrNull() ?: 0f
                                    )
                                )
                            }
                        }
                        "REMATCH" -> onEvent(LanMatchEvent.RematchRequested)
                        "BYE" -> break
                    }
                }
            } catch (_: Exception) {
                // Socket closed
            } finally {
                val wasConnected = _isConnected.value
                _isConnected.value = false
                if (wasConnected) {
                    onEvent(LanMatchEvent.PeerDisconnected)
                }
            }
        }
    }

    fun sendState(
        x: Float,
        z: Float,
        yawDeg: Float,
        hp: Int,
        stamina: Float,
        action: BoxingAction,
        actionProgress: Float,
        hitFlash: Float,
        walkPhase: Float,
        hero: HeroAvatar,
        costume: HeroCostume
    ) {
        if (!_isConnected.value) return
        val msg = String.format(
            Locale.US,
            "STATE|%.3f|%.3f|%.1f|%d|%.2f|%s|%.2f|%.2f|%.2f|%s|%s",
            x, z, yawDeg, hp, stamina, action.name, actionProgress, hitFlash, walkPhase, hero.id, costume.id
        )
        sendLine(msg)
    }

    fun sendHit(
        damage: Int,
        isCritical: Boolean,
        isBlocked: Boolean,
        knockX: Float,
        knockZ: Float
    ) {
        if (!_isConnected.value) return
        val msg = String.format(
            Locale.US,
            "HIT|%d|%d|%d|%.2f|%.2f",
            damage,
            if (isCritical) 1 else 0,
            if (isBlocked) 1 else 0,
            knockX,
            knockZ
        )
        sendLine(msg)
    }

    fun sendRematch() {
        if (_isConnected.value) sendLine("REMATCH")
    }

    private fun sendLine(line: String) {
        val w = writer ?: return
        scope.launch(Dispatchers.IO) {
            synchronized(writeLock) {
                runCatching {
                    w.write(line)
                    w.newLine()
                    w.flush()
                }
            }
        }
    }

    fun stopSession() {
        _isHosting.value = false
        _isConnected.value = false
        hostBeaconJob?.cancel()
        hostBeaconJob = null
        hostAcceptJob?.cancel()
        hostAcceptJob = null
        readerJob?.cancel()
        readerJob = null
        unregisterNsdService()
        runCatching { writer?.close() }
        writer = null
        runCatching { activeSocket?.close() }
        activeSocket = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun registerNsdService(roomName: String, port: Int) {
        runCatching {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = mgr
            val info = NsdServiceInfo().apply {
                serviceName = "YSBox_$roomName"
                serviceType = NSD_TYPE
                setPort(port)
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(serviceInfo: NsdServiceInfo?) {}
                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {}
                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo?) {}
                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {}
            }
            nsdRegistrationListener = listener
            mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsdService() {
        val listener = nsdRegistrationListener ?: return
        runCatching { nsdManager?.unregisterService(listener) }
        nsdRegistrationListener = null
    }

    private fun startNsdDiscovery() {
        runCatching {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = mgr
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String?) {}
                override fun onServiceFound(serviceInfo: NsdServiceInfo?) {
                    val info = serviceInfo ?: return
                    if (info.serviceType?.contains("yusufsalihabox") == true) {
                        @Suppress("DEPRECATION")
                        mgr.resolveService(info, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(si: NsdServiceInfo?, errorCode: Int) {}
                            override fun onServiceResolved(resolved: NsdServiceInfo?) {
                                val r = resolved ?: return
                                @Suppress("DEPRECATION")
                                val hostAddr = r.host?.hostAddress ?: return
                                if (hostAddr == _localIp.value) return
                                val room = DiscoveredLanRoom(
                                    hostIp = hostAddr,
                                    port = r.port,
                                    roomName = r.serviceName.removePrefix("YSBox_"),
                                    hostHero = HeroAvatar.YUSUF,
                                    hostCostume = HeroCostume.ORIGINAL,
                                    lastSeenMs = System.currentTimeMillis()
                                )
                                val current = _discoveredRooms.value.filterNot { it.hostIp == hostAddr && it.port == r.port }
                                _discoveredRooms.value = current + room
                            }
                        })
                    }
                }
                override fun onServiceLost(serviceInfo: NsdServiceInfo?) {}
                override fun onDiscoveryStopped(serviceType: String?) {}
                override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {}
            }
            nsdDiscoveryListener = listener
            mgr.discoverServices(NSD_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun stopNsdDiscovery() {
        val listener = nsdDiscoveryListener ?: return
        runCatching { nsdManager?.stopServiceDiscovery(listener) }
        nsdDiscoveryListener = null
    }

    private fun collectBroadcastAddresses(): List<InetAddress> {
        val list = mutableListOf<InetAddress>()
        runCatching { list.add(InetAddress.getByName("255.255.255.255")) }
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (nif.isLoopback || !nif.isUp) continue
                for (ia in nif.interfaceAddresses) {
                    ia.broadcast?.let { list.add(it) }
                }
            }
        }
        return list.distinct()
    }

    private fun resolveLocalIpv4Address(): String {
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (nif.isLoopback || !nif.isUp) continue
                for (addr in nif.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress
                        if (!ip.isNullOrBlank()) return ip
                    }
                }
            }
        }
        return "0.0.0.0"
    }
}
