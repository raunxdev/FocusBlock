package com.focusblock.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import android.system.OsConstants
import com.focusblock.MainActivity
import com.focusblock.R
import com.focusblock.data.AdultDomains
import com.focusblock.data.AppCategories
import com.focusblock.data.BlockStore
import com.focusblock.data.FilterRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * A DNS-only local VPN.
 *
 * The tunnel owns 10.111.222.0/24 and advertises 10.111.222.2 as the DNS server.
 * Android therefore sends all app DNS lookups into the tunnel, while ordinary
 * traffic never enters it (no 0.0.0.0/0 route), so throughput and battery are
 * unaffected. Blocked domains are answered with NXDOMAIN on the device; every
 * other query is relayed to a public resolver and the answer is written back.
 *
 * No query is logged and nothing leaves the device except the DNS lookups the
 * phone would have made anyway.
 */
class SiteFilterVpnService : VpnService() {

    companion object {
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
        private const val BLOCKED_RCODE = 3 // NXDOMAIN
        private const val SERVFAIL_RCODE = 2
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var rules: FilterRules = FilterRules.NONE

    @Volatile
    private var pinProtected: Boolean = false

    @Volatile
    private var strictModeUntilMs: Long = 0L

    @Volatile
    private var latestVpnState: com.focusblock.data.BlockState? = null

    @Volatile
    private var running = false

    private var tun: ParcelFileDescriptor? = null
    private var pump: Thread? = null
    private var dnsPool: ExecutorService? = null
    private val writeLock = Any()
    private val pendingAdsBlocked = AtomicInteger(0)
    private val pendingTrackersBlocked = AtomicInteger(0)
    private val pendingAdApps = ConcurrentHashMap<String, AtomicInteger>()
    private val uidPackageCache = ConcurrentHashMap<Int, String>()
    private val connectivityManager by lazy { getSystemService(ConnectivityManager::class.java) }

    override fun onCreate() {
        super.onCreate()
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
            if (strictActive) return START_STICKY
            val verified = intent.getBooleanExtra(EXTRA_PIN_VERIFIED, false)
            if (!pinProtected || verified) stopFilter()
            return START_NOT_STICKY
        }
        startForegroundCompat()
        if (!running) startFilter()
        return START_STICKY
    }

    override fun onRevoke() {
        stopFilter()
        super.onRevoke()
    }

    override fun onDestroy() {
        running = false
        dnsPool?.shutdownNow()
        dnsPool = null
        runCatching { tun?.close() }
        tun = null
        scope.cancel()
        super.onDestroy()
    }

    // ---------------------------------------------------------------- tunnel

    private fun startFilter() {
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

        val fd = runCatching { builder.establish() }.getOrNull()
        if (fd == null) {
            stopSelf()
            return
        }

        tun = fd
        running = true
        val pool = Executors.newFixedThreadPool(8)
        dnsPool = pool
        writeFilterEnabled(true)
        pump = Thread({ pumpLoop(fd, pool) }, "focusblock-dns").also { it.start() }
    }

    private fun stopFilter() {
        running = false
        dnsPool?.shutdownNow()
        dnsPool = null
        runCatching { tun?.close() }
        tun = null
        pump = null
        flushPendingAdsAsync()
        writeFilterEnabled(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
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
                break
            }
            if (read <= 0) continue
            val copy = buffer.copyOf(read)
            runCatching {
                pool.execute { runCatching { handlePacket(copy, read, output) } }
            }
        }

        runCatching { input.close() }
        runCatching { output.close() }
    }

    // ---------------------------------------------------------------- packets

    private fun handlePacket(packet: ByteArray, length: Int, out: FileOutputStream) {
        if (length < 28) return
        when ((packet[0].toInt() shr 4) and 0x0F) {
            4 -> handleIpv4Packet(packet, length, out)
            6 -> handleIpv6Packet(packet, length, out)
        }
    }

    private fun handleIpv4Packet(packet: ByteArray, length: Int, out: FileOutputStream) {
        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8) return
        if (packet[9].toInt() != 17) return // UDP only

        val totalLength = u16(packet, 2)
        if (totalLength < ihl + 8 || totalLength > length) return

        val srcPort = u16(packet, ihl)
        val dstPort = u16(packet, ihl + 2)
        if (dstPort != 53) return

        val payloadLength = u16(packet, ihl + 4) - 8
        if (payloadLength <= 12 || ihl + 8 + payloadLength > length) return

        val clientIp = packet.copyOfRange(12, 16)
        val queriedIp = packet.copyOfRange(16, 20)
        val query = packet.copyOfRange(ihl + 8, ihl + 8 + payloadLength)
        val answer = resolveDns(query, clientIp, srcPort, queriedIp) ?: return

        val replyPacket = buildUdp(queriedIp, 53, clientIp, srcPort, answer)
        synchronized(writeLock) {
            if (running) out.write(replyPacket)
        }
    }

    private fun handleIpv6Packet(packet: ByteArray, length: Int, out: FileOutputStream) {
        if (length < 48) return
        if (packet[6].toInt() != 17) return // Next header = UDP

        val payloadLength = u16(packet, 4)
        if (payloadLength < 8 || 40 + payloadLength > length) return

        val srcPort = u16(packet, 40)
        val dstPort = u16(packet, 42)
        if (dstPort != 53) return

        val dnsLength = u16(packet, 44) - 8
        if (dnsLength <= 12 || 48 + dnsLength > length) return

        val clientIp = packet.copyOfRange(8, 24)
        val queriedIp = packet.copyOfRange(24, 40)
        val query = packet.copyOfRange(48, 48 + dnsLength)
        val answer = resolveDns(query, clientIp, srcPort, queriedIp) ?: return

        val replyPacket = buildUdpV6(queriedIp, 53, clientIp, srcPort, answer)
        synchronized(writeLock) {
            if (running) out.write(replyPacket)
        }
    }

    private fun resolveOwnerPackage(clientIp: ByteArray, srcPort: Int, queriedIp: ByteArray): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val cm = connectivityManager ?: return null
        val uid = runCatching {
            cm.getConnectionOwnerUid(
                OsConstants.IPPROTO_UDP,
                InetSocketAddress(InetAddress.getByAddress(clientIp), srcPort),
                InetSocketAddress(InetAddress.getByAddress(queriedIp), 53),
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
        val host = parseQueryName(query) ?: return null
        return when {
            rules.isTrackerBlocked(host) -> {
                pendingTrackersBlocked.incrementAndGet()
                resolveOwnerPackage(clientIp, srcPort, queriedIp)?.let { pkg ->
                    pendingAdApps.computeIfAbsent(pkg) { AtomicInteger(0) }.incrementAndGet()
                }
                errorResponse(query, BLOCKED_RCODE)
            }
            rules.isAdBlocked(host) -> {
                pendingAdsBlocked.incrementAndGet()
                resolveOwnerPackage(clientIp, srcPort, queriedIp)?.let { pkg ->
                    pendingAdApps.computeIfAbsent(pkg) { AtomicInteger(0) }.incrementAndGet()
                }
                errorResponse(query, BLOCKED_RCODE)
            }
            rules.isBlocked(host) -> errorResponse(query, BLOCKED_RCODE)
            else -> forward(query) ?: errorResponse(query, SERVFAIL_RCODE)
        }
    }

    private fun forward(query: ByteArray): ByteArray? {
        var socket: DatagramSocket? = null
        return try {
            socket = DatagramSocket()
            protect(socket)
            socket.soTimeout = 4000
            socket.send(DatagramPacket(query, query.size, UPSTREAM_ADDR, 53))

            val buffer = ByteArray(4096)
            val reply = DatagramPacket(buffer, buffer.size)
            socket.receive(reply)
            buffer.copyOf(reply.length)
        } catch (e: Exception) {
            null
        } finally {
            runCatching { socket?.close() }
        }
    }

    private fun buildUdp(
        srcIp: ByteArray,
        srcPort: Int,
        dstIp: ByteArray,
        dstPort: Int,
        payload: ByteArray,
    ): ByteArray {
        val size = 20 + 8 + payload.size
        val packet = ByteArray(size)

        packet[0] = 0x45
        packet[2] = ((size shr 8) and 0xFF).toByte()
        packet[3] = (size and 0xFF).toByte()
        packet[6] = 0x40 // don't fragment
        packet[8] = 64 // TTL
        packet[9] = 17 // UDP

        System.arraycopy(srcIp, 0, packet, 12, 4)
        System.arraycopy(dstIp, 0, packet, 16, 4)

        packet[20] = ((srcPort shr 8) and 0xFF).toByte()
        packet[21] = (srcPort and 0xFF).toByte()
        packet[22] = ((dstPort shr 8) and 0xFF).toByte()
        packet[23] = (dstPort and 0xFF).toByte()

        val udpLength = 8 + payload.size
        packet[24] = ((udpLength shr 8) and 0xFF).toByte()
        packet[25] = (udpLength and 0xFF).toByte()
        // A zero UDP checksum is legal for IPv4 and saves us a pseudo-header.
        packet[26] = 0
        packet[27] = 0

        System.arraycopy(payload, 0, packet, 28, payload.size)

        var sum = 0
        var i = 0
        while (i < 20) {
            sum += u16(packet, i)
            i += 2
        }
        while ((sum shr 16) != 0) sum = (sum and 0xFFFF) + (sum shr 16)
        val checksum = sum.inv() and 0xFFFF
        packet[10] = ((checksum shr 8) and 0xFF).toByte()
        packet[11] = (checksum and 0xFF).toByte()

        return packet
    }

    private fun buildUdpV6(
        srcIp: ByteArray,
        srcPort: Int,
        dstIp: ByteArray,
        dstPort: Int,
        payload: ByteArray,
    ): ByteArray {
        val udpLength = 8 + payload.size
        val size = 40 + udpLength
        val packet = ByteArray(size)

        packet[0] = 0x60 // IPv6 version
        packet[4] = ((udpLength shr 8) and 0xFF).toByte()
        packet[5] = (udpLength and 0xFF).toByte()
        packet[6] = 17 // Next header: UDP
        packet[7] = 64 // Hop limit

        System.arraycopy(srcIp, 0, packet, 8, 16)
        System.arraycopy(dstIp, 0, packet, 24, 16)

        packet[40] = ((srcPort shr 8) and 0xFF).toByte()
        packet[41] = (srcPort and 0xFF).toByte()
        packet[42] = ((dstPort shr 8) and 0xFF).toByte()
        packet[43] = (dstPort and 0xFF).toByte()
        packet[44] = ((udpLength shr 8) and 0xFF).toByte()
        packet[45] = (udpLength and 0xFF).toByte()
        System.arraycopy(payload, 0, packet, 48, payload.size)

        // IPv6 UDP checksum is mandatory and includes the 40-byte pseudo-header.
        var sum = 0
        for (i in 8 until 40 step 2) sum += u16(packet, i)
        sum += udpLength + 17
        var i = 40
        while (i + 1 < size) {
            sum += u16(packet, i)
            i += 2
        }
        if (i < size) sum += (packet[i].toInt() and 0xFF) shl 8
        while ((sum shr 16) != 0) sum = (sum and 0xFFFF) + (sum shr 16)
        val checksum = (sum.inv() and 0xFFFF).let { if (it == 0) 0xFFFF else it }
        packet[46] = ((checksum shr 8) and 0xFF).toByte()
        packet[47] = (checksum and 0xFF).toByte()

        return packet
    }

    // -------------------------------------------------------------------- DNS

    private fun parseQueryName(query: ByteArray): String? {
        if (query.size < 13) return null
        val name = StringBuilder()
        var i = 12
        while (i < query.size) {
            val labelLength = query[i].toInt() and 0xFF
            if (labelLength == 0) {
                return if (name.isEmpty()) null else name.toString().lowercase()
            }
            if ((labelLength and 0xC0) != 0) return null // compression or pointer
            if (i + 1 + labelLength > query.size) return null
            if (name.isNotEmpty()) name.append('.')
            name.append(String(query, i + 1, labelLength, Charsets.US_ASCII))
            i += 1 + labelLength
            if (name.length > 253) return null
        }
        return null
    }

    private fun questionEnd(query: ByteArray): Int? {
        var i = 12
        while (i < query.size) {
            val labelLength = query[i].toInt() and 0xFF
            if (labelLength == 0) {
                val end = i + 5 // zero byte + qtype (2) + qclass (2)
                return if (end <= query.size) end else null
            }
            if ((labelLength and 0xC0) != 0) return null
            i += 1 + labelLength
        }
        return null
    }

    /** Builds a header-only answer with no records and the given RCODE. */
    private fun errorResponse(query: ByteArray, rcode: Int): ByteArray? {
        val end = questionEnd(query) ?: return null
        val response = query.copyOf(end)

        response[2] = (response[2].toInt() or 0x80).toByte() // QR = response
        response[3] = (response[3].toInt() or 0x80).toByte() // RA = recursion available
        response[3] = ((response[3].toInt() and 0xF0) or (rcode and 0x0F)).toByte()

        for (i in 6..11) response[i] = 0 // no answer, authority or additional records
        return response
    }

    private fun u16(buffer: ByteArray, offset: Int): Int =
        ((buffer[offset].toInt() and 0xFF) shl 8) or (buffer[offset + 1].toInt() and 0xFF)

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
