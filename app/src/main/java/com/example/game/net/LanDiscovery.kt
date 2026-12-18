package com.example.game.net

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

class LanRoomBroadcaster(private val context: Context) {
    private val running = AtomicBoolean(false)
    private var thread: Thread? = null
    private var nsdManager: NsdManager? = null
    private var regListener: NsdManager.RegistrationListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    @Volatile
    private var currentBeaconProvider: (() -> JSONObject)? = null

    fun start(tcpPort: Int, roomName: String, beaconProvider: () -> JSONObject) {
        stop()
        currentBeaconProvider = beaconProvider
        running.set(true)
        multicastLock = LanNetworkUtils.acquireMulticastLock(context)

        try {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
            if (mgr != null) {
                nsdManager = mgr
                val info = NsdServiceInfo().apply {
                    serviceName = roomName.take(28).ifBlank { "HalfLife10" }
                    serviceType = LAN_NSD_SERVICE_TYPE
                    port = tcpPort
                }
                val listener = object : NsdManager.RegistrationListener {
                    override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {}
                    override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
                    override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                }
                regListener = listener
                mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
            }
        } catch (_: Throwable) {
        }

        thread = Thread({
            var sock: DatagramSocket? = null
            try {
                sock = DatagramSocket().apply { broadcast = true }
                while (running.get()) {
                    try {
                        val json = currentBeaconProvider?.invoke() ?: continue
                        val data = json.toString().toByteArray(Charsets.UTF_8)
                        val targets = LanNetworkUtils.getBroadcastAddresses()
                        for (addr in targets) {
                            val packet = DatagramPacket(data, data.size, addr, LAN_UDP_PORT)
                            sock.send(packet)
                        }
                    } catch (_: Throwable) {
                    }
                    Thread.sleep(900L)
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    sock?.close()
                } catch (_: Throwable) {
                }
            }
        }, "LanBeaconThread").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running.set(false)
        thread?.interrupt()
        thread = null
        try {
            val mgr = nsdManager
            val listener = regListener
            if (mgr != null && listener != null) {
                mgr.unregisterService(listener)
            }
        } catch (_: Throwable) {
        }
        regListener = null
        nsdManager = null
        LanNetworkUtils.releaseMulticastLock(multicastLock)
        multicastLock = null
    }
}

class LanRoomScanner(
    private val context: Context,
    private val onRoomsUpdated: (List<DiscoveredLanRoom>) -> Unit
) {
    private val running = AtomicBoolean(false)
    private val rooms = ConcurrentHashMap<String, DiscoveredLanRoom>()
    private var udpThread: Thread? = null
    private var udpSocket: DatagramSocket? = null
    private var nsdManager: NsdManager? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    fun start() {
        stop()
        running.set(true)
        rooms.clear()
        multicastLock = LanNetworkUtils.acquireMulticastLock(context)

        // Start UDP broadcast listener on 27016
        udpThread = Thread({
            try {
                val sock = DatagramSocket(null).apply {
                    reuseAddress = true
                    soTimeout = 1000
                    bind(InetSocketAddress(LAN_UDP_PORT))
                }
                udpSocket = sock
                val buf = ByteArray(2048)
                while (running.get()) {
                    try {
                        val pkt = DatagramPacket(buf, buf.size)
                        sock.receive(pkt)
                        val text = String(pkt.data, pkt.offset, pkt.length, Charsets.UTF_8)
                        val obj = JSONObject(text)
                        if (obj.optString("game") == "HALF_LIFE_1_0") {
                            val senderIp = pkt.address?.hostAddress ?: obj.optString("hostIp")
                            val tcpPort = obj.optInt("tcpPort", LAN_TCP_PORT)
                            val roomId = "$senderIp:$tcpPort"
                            val room = DiscoveredLanRoom(
                                roomId = roomId,
                                roomName = obj.optString("roomName", "Phòng Wi-Fi"),
                                hostIp = senderIp,
                                tcpPort = tcpPort,
                                map = runCatching { GameMap.valueOf(obj.optString("map")) }.getOrDefault(GameMap.CS_ITALY),
                                mode = runCatching { GameMode.valueOf(obj.optString("mode")) }.getOrDefault(GameMode.CLASSIC_RESCUE),
                                playerCount = obj.optInt("players", 1),
                                maxPlayers = obj.optInt("maxPlayers", 10),
                                lastSeenMs = System.currentTimeMillis()
                            )
                            rooms[roomId] = room
                            emitRooms()
                        }
                    } catch (_: java.net.SocketTimeoutException) {
                        pruneStaleRooms()
                    } catch (_: Throwable) {
                        if (!running.get()) break
                    }
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    udpSocket?.close()
                } catch (_: Throwable) {
                }
                udpSocket = null
            }
        }, "LanScannerUdpThread").apply {
            isDaemon = true
            start()
        }

        // Start NsdManager discovery as complementary mDNS channel
        try {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
            if (mgr != null) {
                nsdManager = mgr
                val listener = object : NsdManager.DiscoveryListener {
                    override fun onDiscoveryStarted(regType: String) {}
                    override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                        if (!running.get()) return
                        try {
                            @Suppress("DEPRECATION")
                            mgr.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                                override fun onResolveFailed(si: NsdServiceInfo, errorCode: Int) {}
                                override fun onServiceResolved(resolved: NsdServiceInfo) {
                                    @Suppress("DEPRECATION")
                                    val ip = resolved.host?.hostAddress ?: return
                                    val port = resolved.port.takeIf { it > 0 } ?: LAN_TCP_PORT
                                    val roomId = "$ip:$port"
                                    val existing = rooms[roomId]
                                    rooms[roomId] = existing?.copy(lastSeenMs = System.currentTimeMillis()) ?: DiscoveredLanRoom(
                                        roomId = roomId,
                                        roomName = resolved.serviceName.ifBlank { "Phòng Wi-Fi" },
                                        hostIp = ip,
                                        tcpPort = port,
                                        map = GameMap.CS_ITALY,
                                        mode = GameMode.CLASSIC_RESCUE,
                                        playerCount = 1,
                                        lastSeenMs = System.currentTimeMillis()
                                    )
                                    emitRooms()
                                }
                            })
                        } catch (_: Throwable) {
                        }
                    }

                    override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
                    override fun onDiscoveryStopped(serviceType: String) {}
                    override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                    override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                }
                discoveryListener = listener
                mgr.discoverServices(LAN_NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
            }
        } catch (_: Throwable) {
        }
    }

    private fun pruneStaleRooms() {
        val now = System.currentTimeMillis()
        var changed = false
        val it = rooms.entries.iterator()
        while (it.hasNext()) {
            val entry = it.next()
            if (now - entry.value.lastSeenMs > 4800L) {
                it.remove()
                changed = true
            }
        }
        if (changed) emitRooms()
    }

    private fun emitRooms() {
        val sorted = rooms.values.sortedBy { it.roomName }
        onRoomsUpdated(sorted)
    }

    fun stop() {
        running.set(false)
        try {
            udpSocket?.close()
        } catch (_: Throwable) {
        }
        udpThread?.interrupt()
        udpThread = null
        try {
            val mgr = nsdManager
            val listener = discoveryListener
            if (mgr != null && listener != null) {
                mgr.stopServiceDiscovery(listener)
            }
        } catch (_: Throwable) {
        }
        discoveryListener = null
        nsdManager = null
        LanNetworkUtils.releaseMulticastLock(multicastLock)
        multicastLock = null
    }
}
