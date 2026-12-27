package com.focusblock.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import android.system.OsConstants
import android.util.Log
import com.focusblock.MainActivity
import com.focusblock.R
import com.focusblock.data.BlockState
import com.focusblock.data.BlockStore
import com.focusblock.data.FilterRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * A DNS-only local VPN.
 *
 * The tunnel owns 10.111.222.0/24 (and fd00:1:fd00::/64) and advertises
 * 10.111.222.2 (and fd00:1:fd00::2) as the DNS server. Android sends standard
 * app DNS lookups into the tunnel, while ordinary traffic never enters it
 * (no 0.0.0.0/0 route), preserving throughput and battery life.
 *
 * Blocked domains are answered with NXDOMAIN on the device. Allowed queries
 * are relayed to 1.1.1.1 (with validation and DNS-over-TCP retry on truncated
 * responses). No query is logged for storage or sent anywhere except the
 * upstream DNS lookup itself.
 *
 * Note: hardcoded DNS resolvers, DoH (DNS-over-HTTPS), and DoT (DNS-over-TLS)
 * traffic that bypasses the system DNS server may bypass this DNS-only tunnel.
 */
class SiteFilterVpnService : VpnService() {

    companion object {
        private const val TAG = "SiteFilterVpn"

        const val ACTION_START = "com.focusblock.action.START_FILTER"
        const val ACTION_STOP = "com.focusblock.action.STOP_FILTER"
        const val EXTRA_PIN_VERIFIED = "com.focusblock.extra.PIN_VERIFIED"

        private const val CHANNEL_ID = "site_filter"
        private const val NOTIFICATION_ID = 42
        private const val VPN_ADDRESS = "10.111.222.1"
        private const val DNS_ADDRESS = "10.111.222.2"
        private const val TUNNEL_ROUTE = "10.111.222.0"
        private const val VPN_ADDRESS_V6 = "fd00:1:fd00::1"
        private const val DNS_ADDRESS_V6 = "fd00:1:fd00::2"
        private const val TUNNEL_ROUTE_V6 = "fd00:1:fd00::"
        private val UPSTREAM_ADDR: InetAddress = InetAddress.getByAddress(byteArrayOf(1, 1, 1, 1))
        private const val MTU = 1500
        private const val UDP_TIMEOUT_MS = 4000
        private const val TCP_CONNECT_TIMEOUT_MS = 4000
        private const val TCP_READ_TIMEOUT_MS = 4000
        private const val DNS_POOL_THREADS = 8
        private const val DNS_POOL_QUEUE_CAPACITY = 64
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var rules: FilterRules = FilterRules.NONE

    @Volatile
    private var pinProtected: Boolean = false

    @Volatile
    private var strictModeUntilMs: Long = 0L

    @Volatile
    private var latestVpnState: BlockState? = null

    @Volatile
    private var running = false

    private val lifecycleLock = Any()
    private var tun: ParcelFileDescriptor? = null
    private var pump: Thread? = null
    private var dnsPool: ExecutorService? = null
    private val writeLock = Any()
    private val pendingAdsBlocked = AtomicInteger(0)
    private val pendingTrackersBlocked = AtomicInteger(0)
    private val pendingAdApps = ConcurrentHashMap<String, AtomicInteger>()
    private val uidPackageCache = ConcurrentHashMap<Int, String>()
    private val rejectedPackets = AtomicLong(0L)
    private val upstreamFailures = AtomicLong(0L)
    private val tcpRetries = AtomicLong(0L)
    private val connectivityManager by lazy { getSystemService(ConnectivityManager::class.java) }
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCreate() {
        super.onCreate()
        registerNetworkCallback()
        scope.launch {
            BlockStore.get(this@SiteFilterVpnService).state.collectLatest { state ->
                val prevPin = pinProtected
                pinProtected = state.isPinActive
                strictModeUntilMs = state.strictModeUntilMs
                latestVpnState = state
                rules = FilterRules.forState(
                    context = this@SiteFilterVpnService,
                    state = state,
                    enabled = state.siteFilterEnabled,
                    includeDohDomains = true,
                    includeAdDomains = true,
                )
                if (running && prevPin != pinProtected) {
                    getSystemService(NotificationManager::class.java)
                        ?.notify(NOTIFICATION_ID, buildNotification())
                }
            }
        }
        scope.launch {
            while (isActive) {
                delay(2000L)
                flushPendingAds()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            val now = System.currentTimeMillis()
            val strictActive = latestVpnState?.isStrictModeActive(now) ?: (now < strictModeUntilMs)
            if (strictActive) {
                Log.d(TAG, "Ignoring STOP request while Strict Mode is active")
                return START_STICKY
            }
            val verified = intent.getBooleanExtra(EXTRA_PIN_VERIFIED, false)
            if (!pinProtected || verified) {
                stopFilter()
            } else {
                Log.d(TAG, "Ignoring unverified STOP request while PIN is active")
            }
            return START_NOT_STICKY
        }
        startForegroundCompat()
        startFilter()
        return START_STICKY
    }

    override fun onRevoke() {
        Log.d(TAG, "VPN permission revoked by system/user; stopping filter")
        stopFilter()
        super.onRevoke()
    }

    override fun onDestroy() {
        unregisterNetworkCallback()
        stopFilterInternal(stopService = false)
        scope.cancel()
        super.onDestroy()
    }

    // --------------------------------------------------------- network watch

    private fun registerNetworkCallback() {
        val cm = connectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                uidPackageCache.clear()
                Log.d(TAG, "Underlying network available; cleared UID cache")
            }

            override fun onLost(network: Network) {
                uidPackageCache.clear()
                Log.d(TAG, "Underlying network lost; cleared UID cache")
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        runCatching {
            cm.registerNetworkCallback(request, callback)
            networkCallback = callback
        }.onFailure { err ->
            Log.d(TAG, "Failed to register network callback: ${err.message}")
        }
    }

    private fun unregisterNetworkCallback() {
        val cb = networkCallback ?: return
        networkCallback = null
        runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
    }

    // ---------------------------------------------------------------- tunnel

    private fun startFilter() {
        synchronized(lifecycleLock) {
            if (running && tun != null) return

            val builder = Builder()
                .setSession("FocusBlock")
                .setMtu(MTU)
                .addAddress(VPN_ADDRESS, 24)
                .addDnsServer(DNS_ADDRESS)
                .addRoute(TUNNEL_ROUTE, 24)
                .addAddress(VPN_ADDRESS_V6, 64)
                .addDnsServer(DNS_ADDRESS_V6)
                .addRoute(TUNNEL_ROUTE_V6, 64)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                builder.setMetered(false)
            }

            val fd = runCatching { builder.establish() }
                .onFailure { Log.w(TAG, "VPN establish() failed: ${it.message}") }
                .getOrNull()
            if (fd == null) {
                stopSelf()
                return
            }

            tun = fd
            running = true
            val pool = ThreadPoolExecutor(
                DNS_POOL_THREADS,
                DNS_POOL_THREADS,
                30L,
                TimeUnit.SECONDS,
                ArrayBlockingQueue(DNS_POOL_QUEUE_CAPACITY),
                { runnable -> Thread(runnable, "focusblock-dns-worker").apply { isDaemon = true } },
                ThreadPoolExecutor.DiscardPolicy(),
            )
            dnsPool = pool
            writeFilterEnabled(true)
            pump = Thread({ pumpLoop(fd, pool) }, "focusblock-dns").also { it.start() }
            Log.d(TAG, "DNS filter tunnel started (MTU=$MTU)")
        }
    }

    private fun stopFilter() {
        stopFilterInternal(stopService = true)
    }

    private fun stopFilterInternal(stopService: Boolean) {
        val oldTun: ParcelFileDescriptor?
        val oldPool: ExecutorService?
        val oldPump: Thread?
        synchronized(lifecycleLock) {
            if (!running && tun == null && dnsPool == null && pump == null) {
                if (stopService) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
                return
            }
            running = false
            oldTun = tun
            oldPool = dnsPool
            oldPump = pump
            tun = null
            dnsPool = null
            pump = null
        }

        oldPool?.shutdownNow()
        runCatching { oldTun?.close() }
        if (oldPump != null && oldPump !== Thread.currentThread()) {
            oldPump.interrupt()
            runCatching { oldPump.join(500L) }
        }
        oldPool?.let {
            runCatching { it.awaitTermination(500L, TimeUnit.MILLISECONDS) }
        }

        flushPendingAdsAsync()
        writeFilterEnabled(false)
        Log.d(
            TAG,
            "DNS filter stopped (rejected=${rejectedPackets.get()}, upstreamFailures=${upstreamFailures.get()}, tcpRetries=${tcpRetries.get()})",
        )
        if (stopService) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun drainAdApps(): Map<String, Int> {
        if (pendingAdApps.isEmpty()) return emptyMap()
        val out = HashMap<String, Int>()
        for ((pkg, counter) in pendingAdApps) {
            val v = counter.getAndSet(0)
            if (v > 0) out[pkg] = v
        }
        return out
    }

    private suspend fun flushPendingAds() {
        val ads = pendingAdsBlocked.getAndSet(0)
        val trackers = pendingTrackersBlocked.getAndSet(0)
        val perApp = drainAdApps()
        if (ads > 0 || trackers > 0 || perApp.isNotEmpty()) {
            runCatching { BlockStore.get(applicationContext).addDnsBlocked(ads, trackers, perApp) }
        }
    }

    private fun flushPendingAdsAsync() {
        val ads = pendingAdsBlocked.getAndSet(0)
        val trackers = pendingTrackersBlocked.getAndSet(0)
        val perApp = drainAdApps()
        if (ads > 0 || trackers > 0 || perApp.isNotEmpty()) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { BlockStore.get(applicationContext).addDnsBlocked(ads, trackers, perApp) }
            }
        }
    }

    /** Fire-and-forget write so it survives the service scope being cancelled. */
    private fun writeFilterEnabled(enabled: Boolean) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { BlockStore.get(applicationContext).setSiteFilterEnabled(enabled) }
        }
    }

    private fun pumpLoop(fd: ParcelFileDescriptor, pool: ExecutorService) {
        val input = FileInputStream(fd.fileDescriptor)
        val output = FileOutputStream(fd.fileDescriptor)
        val buffer = ByteArray(32767)

        while (running) {
            val read = try {
                input.read(buffer)
            } catch (e: IOException) {
                if (running) Log.d(TAG, "TUN read ended: ${e.message}")
                break
            }
            if (read <= 0) continue
            val copy = buffer.copyOf(read)
            runCatching {
                pool.execute {
                    runCatching { handlePacket(copy, read, output) }
                        .onFailure { Log.d(TAG, "Packet worker error: ${it.message}") }
                }
            }.onFailure {
                val count = rejectedPackets.incrementAndGet()
                if (count <= 20 || count % 100 == 0L) {
                    Log.d(TAG, "DNS pool rejected packet (#$count): ${it.message}")
                }
            }
        }

        runCatching { input.close() }
        runCatching { output.close() }
    }

    // ---------------------------------------------------------------- packets

    private fun handlePacket(packet: ByteArray, length: Int, out: FileOutputStream) {
        when (val parsed = DnsPacketCodec.parsePacket(packet, length)) {
            is DnsPacketCodec.PacketParseResult.UdpDns -> handleUdpDns(parsed, out)
            is DnsPacketCodec.PacketParseResult.TcpDns -> {
                // Full stateful userspace TCP termination is not implemented in this DNS-only TUN.
                // Explicitly log and count instead of silently dropping.
                recordRejection("tcp_dns_unsupported_in_tun:${parsed.srcPort}->${parsed.dstPort},payload=${parsed.tcpPayloadLength}")
            }
            is DnsPacketCodec.PacketParseResult.Rejected -> recordRejection(parsed.reason)
        }
    }

    private fun recordRejection(reason: String) {
        val count = rejectedPackets.incrementAndGet()
        if (count <= 20 || count % 100 == 0L) {
            Log.d(TAG, "Rejected packet (#$count): $reason")
        }
    }

    private fun handleUdpDns(parsed: DnsPacketCodec.PacketParseResult.UdpDns, out: FileOutputStream) {
        val answer = resolveDns(parsed.dnsQuery, parsed.clientIp, parsed.srcPort, parsed.queriedIp) ?: return
        val replyPacket = if (parsed.isIpv6) {
            DnsPacketCodec.buildUdpV6(parsed.queriedIp, DnsPacketCodec.DNS_PORT, parsed.clientIp, parsed.srcPort, answer)
        } else {
            DnsPacketCodec.buildUdpV4(parsed.queriedIp, DnsPacketCodec.DNS_PORT, parsed.clientIp, parsed.srcPort, answer)
        }
        synchronized(writeLock) {
            if (running) {
                runCatching { out.write(replyPacket) }
                    .onFailure { Log.d(TAG, "TUN write failed: ${it.message}") }
            }
        }
    }

    private fun resolveOwnerPackage(clientIp: ByteArray, srcPort: Int, queriedIp: ByteArray): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val cm = connectivityManager ?: return null
        val uid = runCatching {
            cm.getConnectionOwnerUid(
                OsConstants.IPPROTO_UDP,
                InetSocketAddress(InetAddress.getByAddress(clientIp), srcPort),
                InetSocketAddress(InetAddress.getByAddress(queriedIp), DnsPacketCodec.DNS_PORT),
            )
        }.getOrDefault(Process.INVALID_UID)
        if (uid <= Process.SYSTEM_UID) return null
        uidPackageCache[uid]?.let { cached -> return cached.ifEmpty { null } }
        val pkg = runCatching { packageManager.getPackagesForUid(uid)?.firstOrNull() }.getOrNull() ?: ""
        val valid = if (pkg.isNotEmpty() && pkg != packageName) pkg else ""
        uidPackageCache[uid] = valid
        return valid.ifEmpty { null }
    }

    private fun resolveDns(
        query: ByteArray,
        clientIp: ByteArray,
        srcPort: Int,
        queriedIp: ByteArray,
    ): ByteArray? {
        val host = DnsPacketCodec.parseQueryName(query) ?: run {
            recordRejection("dns_invalid_question_name")
            return null
        }
        return when {
            rules.isTrackerBlocked(host) -> {
                pendingTrackersBlocked.incrementAndGet()
                resolveOwnerPackage(clientIp, srcPort, queriedIp)?.let { pkg ->
                    pendingAdApps.computeIfAbsent(pkg) { AtomicInteger(0) }.incrementAndGet()
                }
                DnsPacketCodec.errorResponse(query, DnsPacketCodec.RCODE_NXDOMAIN)
            }
            rules.isAdBlocked(host) -> {
                pendingAdsBlocked.incrementAndGet()
                resolveOwnerPackage(clientIp, srcPort, queriedIp)?.let { pkg ->
                    pendingAdApps.computeIfAbsent(pkg) { AtomicInteger(0) }.incrementAndGet()
                }
                DnsPacketCodec.errorResponse(query, DnsPacketCodec.RCODE_NXDOMAIN)
            }
            rules.isBlocked(host) -> DnsPacketCodec.errorResponse(query, DnsPacketCodec.RCODE_NXDOMAIN)
            else -> forward(query) ?: DnsPacketCodec.errorResponse(query, DnsPacketCodec.RCODE_SERVFAIL)
        }
    }

    private fun forward(query: ByteArray): ByteArray? {
        val udpResponse = forwardUdp(query)
        if (udpResponse != null) {
            when (val check = DnsPacketCodec.validateUpstreamResponse(query, udpResponse)) {
                is DnsPacketCodec.ValidationResult.Valid -> {
                    if (!DnsPacketCodec.isTruncated(udpResponse)) {
                        return udpResponse
                    }
                    // TC=1: retry upstream using DNS-over-TCP (RFC 1035 Section 4.2.2)
                    tcpRetries.incrementAndGet()
                    Log.d(TAG, "Upstream UDP response truncated (TC=1); retrying over TCP")
                    val tcpResponse = forwardTcp(query)
                    if (tcpResponse != null) {
                        when (val tcpCheck = DnsPacketCodec.validateUpstreamResponse(query, tcpResponse)) {
                            is DnsPacketCodec.ValidationResult.Valid -> return tcpResponse
                            is DnsPacketCodec.ValidationResult.Invalid -> {
                                Log.d(TAG, "Rejected invalid upstream TCP response: ${tcpCheck.reason}")
                            }
                        }
                    }
                    // Fall back to the valid truncated UDP answer so the client can decide
                    return udpResponse
                }
                is DnsPacketCodec.ValidationResult.Invalid -> {
                    upstreamFailures.incrementAndGet()
                    Log.d(TAG, "Rejected invalid upstream UDP response: ${check.reason}")
                    return null
                }
            }
        }
        return null
    }

    private fun forwardUdp(query: ByteArray): ByteArray? {
        var socket: DatagramSocket? = null
        return try {
            socket = DatagramSocket()
            protect(socket)
            socket.soTimeout = UDP_TIMEOUT_MS
            socket.send(DatagramPacket(query, query.size, UPSTREAM_ADDR, DnsPacketCodec.DNS_PORT))

            val buffer = ByteArray(4096)
            val reply = DatagramPacket(buffer, buffer.size)
            socket.receive(reply)
            buffer.copyOf(reply.length)
        } catch (e: Exception) {
            upstreamFailures.incrementAndGet()
            Log.d(TAG, "Upstream UDP failed: ${e.message}")
            null
        } finally {
            runCatching { socket?.close() }
        }
    }

    private fun forwardTcp(query: ByteArray): ByteArray? {
        var socket: Socket? = null
        return try {
            socket = Socket()
            protect(socket)
            socket.soTimeout = TCP_READ_TIMEOUT_MS
            socket.connect(InetSocketAddress(UPSTREAM_ADDR, DnsPacketCodec.DNS_PORT), TCP_CONNECT_TIMEOUT_MS)
            val out = socket.getOutputStream()
            out.write(DnsPacketCodec.frameTcpDns(query))
            out.flush()
            DnsPacketCodec.readTcpDnsMessage(socket.getInputStream())
        } catch (e: Exception) {
            upstreamFailures.incrementAndGet()
            Log.d(TAG, "Upstream TCP failed: ${e.message}")
            null
        } finally {
            runCatching { socket?.close() }
        }
    }

    // ----------------------------------------------------------- notification

    private fun startForegroundCompat() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Website filter", NotificationManager.IMPORTANCE_LOW)
            )
        }

        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, SiteFilterVpnService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIcon = Icon.createWithResource(this, R.drawable.ic_shield)

        val builder = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Website filter on")
            .setContentText("Blocking filtered domains on this device")
            .setSmallIcon(R.drawable.ic_shield)
            .setOngoing(true)
            .setContentIntent(open)
        if (!pinProtected) {
            builder.addAction(Notification.Action.Builder(stopIcon, "Stop", stop).build())
        }
        return builder.build()
    }
}
