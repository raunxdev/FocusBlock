package com.focusblock

import com.focusblock.data.BlockReason
import com.focusblock.data.BlockState
import com.focusblock.data.BlockStore
import com.focusblock.data.FilterRules
import com.focusblock.service.DnsPacketCodec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.Calendar

class CoreLogicTest {

    @Test
    fun normalizeDomain_stripsProtocolWwwPathAndPort() {
        assertEquals("example.com", BlockStore.normalizeDomain("https://www.Example.com/some/path?a=1#frag"))
        assertEquals("sub.domain.org", BlockStore.normalizeDomain("http://sub.domain.org:8080/login"))
        assertEquals("reddit.com", BlockStore.normalizeDomain("  www.reddit.com  "))
    }

    @Test
    fun normalizeDomain_rejectsInvalidInputs() {
        assertNull(BlockStore.normalizeDomain(""))
        assertNull(BlockStore.normalizeDomain("   "))
        assertNull(BlockStore.normalizeDomain("localhost"))
        assertNull(BlockStore.normalizeDomain("not a domain.com"))
    }

    @Test
    fun filterRules_matchesExactSubdomainAndKeyword() {
        val rules = FilterRules(
            enabled = true,
            domains = setOf("reddit.com"),
            adDomains = setOf("doubleclick.net"),
            trackerDomains = setOf("analytics.example.org"),
            keywords = setOf("casino"),
        )

        assertTrue(rules.isBlocked("reddit.com"))
        assertTrue(rules.isBlocked("old.reddit.com"))
        assertTrue(rules.isAdBlocked("ad.doubleclick.net"))
        assertTrue(rules.isTrackerBlocked("analytics.example.org"))
        assertTrue(rules.isBlocked("best-casino-online.xyz"))
        assertFalse(rules.isBlocked("wikipedia.org"))

        val disabled = rules.copy(enabled = false)
        assertFalse(disabled.isBlocked("reddit.com"))
        assertFalse(disabled.isAdBlocked("doubleclick.net"))
        assertFalse(disabled.isTrackerBlocked("analytics.example.org"))
    }

    @Test
    fun filterRules_isBlockedUrlOrQuery_checksUrlsAndQueries() {
        val rules = FilterRules(
            enabled = true,
            domains = setOf("reddit.com"),
            keywords = setOf("gambling"),
        )

        assertTrue(rules.isBlockedUrlOrQuery("https://www.reddit.com/r/kotlin"))
        assertTrue(rules.isBlockedUrlOrQuery("online gambling tips"))
        assertFalse(rules.isBlockedUrlOrQuery("kotlin coroutines documentation"))
        assertFalse(rules.copy(enabled = false).isBlockedUrlOrQuery("https://reddit.com"))
    }

    @Test
    fun blockState_isPinActive_requiresHashAndEnabled() {
        assertFalse(BlockState(pinHash = null, pinEnabled = true).isPinActive)
        assertFalse(BlockState(pinHash = "salt:hash", pinEnabled = false).isPinActive)
        assertTrue(BlockState(pinHash = "salt:hash", pinEnabled = true).isPinActive)
    }

    @Test
    fun blockState_quotesForSelection_handlesCategoriesAndCustomQuotes() {
        val custom = listOf("Stay sharp.", "Keep building.")
        val myQuotes = BlockState.quotesForSelection(BlockState.QUOTE_CAT_CUSTOM, custom)
        assertEquals(listOf("Stay sharp." to "", "Keep building." to ""), myQuotes)

        val emptyCustomFallback = BlockState.quotesForSelection(BlockState.QUOTE_CAT_CUSTOM, emptyList())
        assertEquals(BlockState.MOTIVATIONAL_QUOTES, emptyCustomFallback)

        val stoicOnly = BlockState.quotesForSelection(BlockState.QUOTE_CAT_STOIC, custom)
        assertTrue(stoicOnly.isNotEmpty())
        assertFalse(stoicOnly.any { it.first == "Stay sharp." })

        val allWithCustom = BlockState.quotesForSelection(BlockState.QUOTE_CAT_ALL, custom)
        assertTrue(allWithCustom.any { it.first == "Stay sharp." })
    }

    @Test
    fun blockState_strictMode_checksExpiryAndFormatsRemaining() {
        val now = 1_000_000L
        assertFalse(BlockState(strictModeUntilMs = 0L).isStrictModeActive(now))
        assertFalse(BlockState(strictModeUntilMs = now).isStrictModeActive(now))

        val twoHoursTenMins = BlockState(strictModeUntilMs = now + (130L * 60_000L))
        assertTrue(twoHoursTenMins.isStrictModeActive(now))
        assertEquals("2h 10m left", twoHoursTenMins.strictModeRemainingLabel(now))

        val oneDayTwoHours = BlockState(strictModeUntilMs = now + (26L * 60L * 60_000L))
        assertEquals("1d 2h left", oneDayTwoHours.strictModeRemainingLabel(now))

        val lockoutActive = BlockState(
            strictModeUntilMs = now + 600_000L,
            strictLockoutUntilMs = now + 420_000L,
        )
        assertTrue(lockoutActive.isStrictLockoutActive(now))
        assertEquals(420, lockoutActive.strictLockoutRemainingSeconds(now))

        val lockoutWithoutStrict = BlockState(
            strictModeUntilMs = now - 1L,
            strictLockoutUntilMs = now + 420_000L,
        )
        assertFalse(lockoutWithoutStrict.isStrictLockoutActive(now))
        assertEquals(0, lockoutWithoutStrict.strictLockoutRemainingSeconds(now))
    }

    @Test
    fun filterRules_classifyUrlOrQuery_distinguishesAdultFromSocial() {
        val rules = FilterRules(
            enabled = true,
            domains = setOf("pornhub.com", "instagram.com", "news.ycombinator.com"),
            keywords = setOf("porn"),
            adultDomains = setOf("pornhub.com"),
            adultStems = setOf("porn"),
            socialDomains = setOf("instagram.com"),
        )
        assertEquals(BlockReason.ADULT, rules.classifyUrlOrQuery("https://www.pornhub.com"))
        assertEquals(BlockReason.ADULT, rules.classifyUrlOrQuery("free porn"))
        assertEquals(BlockReason.SOCIAL, rules.classifyUrlOrQuery("https://instagram.com/explore"))
        assertEquals(BlockReason.CUSTOM_SITE, rules.classifyUrlOrQuery("news.ycombinator.com"))
        assertEquals(BlockReason.NONE, rules.classifyUrlOrQuery("whatsapp.com"))
    }

    @Test
    fun filterRules_aggressiveAdHosts_blocksAdSubdomainsOnly() {
        val rules = FilterRules(
            enabled = true,
            domains = emptySet(),
            adDomains = FilterRules.POPUP_REDIRECT_DOMAINS,
            keywords = emptySet(),
            aggressiveAdHosts = true,
        )
        assertTrue(rules.isAdBlocked("popads.net"))
        assertTrue(rules.isAdBlocked("cdn.popads.net"))
        assertTrue(rules.isAdBlocked("ads.example.com"))
        assertTrue(rules.isAdBlocked("trk.somesite.org"))
        assertFalse(rules.isAdBlocked("adobe.com"))
        assertFalse(rules.isAdBlocked("wikipedia.org"))
    }

    @Test
    fun blockState_strictSchedule_handlesDaytimeAndOvernightWindows() {
        fun timeAt(hour: Int, minute: Int): Long = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 19, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val daytime = BlockState(
            strictScheduleEnabled = true,
            strictScheduleStartMin = 9 * 60,
            strictScheduleEndMin = 17 * 60,
        )
        assertTrue(daytime.isStrictModeActive(timeAt(10, 30)))
        assertFalse(daytime.isStrictModeActive(timeAt(17, 0)))
        assertFalse(daytime.isStrictModeActive(timeAt(8, 59)))

        val overnight = BlockState(
            strictScheduleEnabled = true,
            strictScheduleStartMin = 22 * 60,
            strictScheduleEndMin = 7 * 60,
        )
        assertTrue(overnight.isStrictModeActive(timeAt(23, 15)))
        assertTrue(overnight.isStrictModeActive(timeAt(6, 30)))
        assertFalse(overnight.isStrictModeActive(timeAt(7, 0)))
        assertFalse(overnight.isStrictModeActive(timeAt(14, 0)))

        assertEquals("9:00 AM", BlockState.formatMinutesOfDay(9 * 60))
        assertEquals("5:30 PM", BlockState.formatMinutesOfDay(17 * 60 + 30))
    }

    // --------------------------------------------------------- DNS codec tests

    private fun buildDnsQuery(
        domain: String,
        txId: Int = 0x1234,
        qtype: Int = 1,
        qclass: Int = 1,
        flags: Int = 0x0100,
    ): ByteArray {
        val labels = domain.split('.')
        val questionSize = labels.sumOf { 1 + it.length } + 1 + 4
        val buf = ByteArray(12 + questionSize)
        buf[0] = ((txId shr 8) and 0xFF).toByte()
        buf[1] = (txId and 0xFF).toByte()
        buf[2] = ((flags shr 8) and 0xFF).toByte()
        buf[3] = (flags and 0xFF).toByte()
        buf[4] = 0
        buf[5] = 1 // QDCOUNT = 1
        var off = 12
        for (label in labels) {
            buf[off++] = label.length.toByte()
            for (c in label) buf[off++] = c.code.toByte()
        }
        buf[off++] = 0
        buf[off++] = ((qtype shr 8) and 0xFF).toByte()
        buf[off++] = (qtype and 0xFF).toByte()
        buf[off++] = ((qclass shr 8) and 0xFF).toByte()
        buf[off] = (qclass and 0xFF).toByte()
        return buf
    }

    private fun buildDnsResponse(
        query: ByteArray,
        txId: Int = DnsPacketCodec.transactionId(query) ?: 0,
        qr: Boolean = true,
        truncated: Boolean = false,
        opcode: Int = 0,
        qdCount: Int = 1,
    ): ByteArray {
        val resp = query.copyOf()
        resp[0] = ((txId shr 8) and 0xFF).toByte()
        resp[1] = (txId and 0xFF).toByte()
        var b2 = (opcode and 0x0F) shl 3
        if (qr) b2 = b2 or 0x80
        if (truncated) b2 = b2 or 0x02
        resp[2] = b2.toByte()
        resp[3] = 0x80.toByte() // RA=1, NOERROR
        resp[4] = ((qdCount shr 8) and 0xFF).toByte()
        resp[5] = (qdCount and 0xFF).toByte()
        return resp
    }

    private fun v4Ip(a: Int, b: Int, c: Int, d: Int): ByteArray =
        byteArrayOf(a.toByte(), b.toByte(), c.toByte(), d.toByte())

    private fun v6Ip(lastByte: Int): ByteArray = ByteArray(16).apply {
        this[0] = 0xFD.toByte()
        this[15] = lastByte.toByte()
    }

    @Test
    fun dnsCodec_parsesValidIpv4DnsPacket() {
        val query = buildDnsQuery("Example.COM")
        val packet = DnsPacketCodec.buildUdpV4(v4Ip(10, 111, 222, 1), 54321, v4Ip(10, 111, 222, 2), 53, query)
        val result = DnsPacketCodec.parsePacket(packet)
        assertTrue(result is DnsPacketCodec.PacketParseResult.UdpDns)
        val udp = result as DnsPacketCodec.PacketParseResult.UdpDns
        assertFalse(udp.isIpv6)
        assertEquals(54321, udp.srcPort)
        assertEquals(53, udp.dstPort)
        assertEquals("example.com", DnsPacketCodec.parseQueryName(udp.dnsQuery))
    }

    @Test
    fun dnsCodec_parsesValidIpv6DnsPacket() {
        val query = buildDnsQuery("reddit.com")
        val packet = DnsPacketCodec.buildUdpV6(v6Ip(1), 40000, v6Ip(2), 53, query)
        val result = DnsPacketCodec.parsePacket(packet)
        assertTrue(result is DnsPacketCodec.PacketParseResult.UdpDns)
        val udp = result as DnsPacketCodec.PacketParseResult.UdpDns
        assertTrue(udp.isIpv6)
        assertEquals(40000, udp.srcPort)
        assertEquals("reddit.com", DnsPacketCodec.parseQueryName(udp.dnsQuery))
    }

    @Test
    fun dnsCodec_rejectsMalformedPacketLengths() {
        assertTrue(DnsPacketCodec.parsePacket(ByteArray(0)) is DnsPacketCodec.PacketParseResult.Rejected)
        assertTrue(DnsPacketCodec.parsePacket(ByteArray(10)) is DnsPacketCodec.PacketParseResult.Rejected)
        val shortV4 = DnsPacketCodec.buildUdpV4(v4Ip(10, 0, 0, 1), 1234, v4Ip(10, 0, 0, 2), 53, buildDnsQuery("a.com"))
        val truncated = shortV4.copyOf(shortV4.size - 4)
        assertTrue(DnsPacketCodec.parsePacket(truncated) is DnsPacketCodec.PacketParseResult.Rejected)
        assertTrue(DnsPacketCodec.parsePacket(shortV4, shortV4.size + 1) is DnsPacketCodec.PacketParseResult.Rejected)
        assertTrue(DnsPacketCodec.parsePacket(ByteArray(40).apply { this[0] = 0x60 }) is DnsPacketCodec.PacketParseResult.Rejected)
    }

    @Test
    fun dnsCodec_rejectsInvalidIpv4HeaderChecksum() {
        val packet = DnsPacketCodec.buildUdpV4(v4Ip(10, 111, 222, 1), 5000, v4Ip(10, 111, 222, 2), 53, buildDnsQuery("example.com"))
        packet[10] = (packet[10].toInt() xor 0xFF).toByte()
        val result = DnsPacketCodec.parsePacket(packet)
        assertTrue(result is DnsPacketCodec.PacketParseResult.Rejected)
        assertEquals("ipv4_bad_header_checksum", (result as DnsPacketCodec.PacketParseResult.Rejected).reason)
    }

    @Test
    fun dnsCodec_rejectsInvalidIpv6UdpChecksum() {
        val packet = DnsPacketCodec.buildUdpV6(v6Ip(1), 5000, v6Ip(2), 53, buildDnsQuery("example.com"))
        // Zero checksum is illegal for IPv6 UDP
        val zeroed = packet.copyOf().apply {
            this[46] = 0
            this[47] = 0
        }
        val zeroResult = DnsPacketCodec.parsePacket(zeroed)
        assertTrue(zeroResult is DnsPacketCodec.PacketParseResult.Rejected)
        assertEquals("ipv6_bad_udp_checksum", (zeroResult as DnsPacketCodec.PacketParseResult.Rejected).reason)

        // Corrupted checksum
        val corrupted = packet.copyOf().apply {
            this[46] = (this[46].toInt() xor 0x01).toByte()
        }
        val badResult = DnsPacketCodec.parsePacket(corrupted)
        assertTrue(badResult is DnsPacketCodec.PacketParseResult.Rejected)
        assertEquals("ipv6_bad_udp_checksum", (badResult as DnsPacketCodec.PacketParseResult.Rejected).reason)
    }

    @Test
    fun dnsCodec_rejectsInvalidDnsQuestionSections() {
        // Too short
        assertNull(DnsPacketCodec.parseQueryName(ByteArray(12)))
        // Compression pointer inside query name
        val compressed = ByteArray(18).apply {
            this[5] = 1
            this[12] = 0xC0.toByte()
            this[13] = 0x0C
        }
        assertNull(DnsPacketCodec.parseQueryName(compressed))
        // Label extends beyond buffer
        val overflow = ByteArray(16).apply {
            this[5] = 1
            this[12] = 10
        }
        assertNull(DnsPacketCodec.parseQueryName(overflow))
        // QDCOUNT = 0
        val zeroQd = buildDnsQuery("example.com").apply { this[5] = 0 }
        assertNull(DnsPacketCodec.parseQueryName(zeroQd))
    }

    @Test
    fun dnsCodec_validatesUpstreamTransactionIdAndResponseMismatches() {
        val query = buildDnsQuery("example.com", txId = 0xABCD)
        assertEquals(DnsPacketCodec.ValidationResult.Valid, DnsPacketCodec.validateUpstreamResponse(query, buildDnsResponse(query)))

        // 0x20 mixed-case response should still match
        val mixedCase = buildDnsResponse(buildDnsQuery("ExAmPlE.cOm", txId = 0xABCD))
        assertEquals(DnsPacketCodec.ValidationResult.Valid, DnsPacketCodec.validateUpstreamResponse(query, mixedCase))

        // Transaction ID mismatch
        val badTx = buildDnsResponse(query, txId = 0x0001)
        assertTrue(DnsPacketCodec.validateUpstreamResponse(query, badTx) is DnsPacketCodec.ValidationResult.Invalid)

        // Missing QR response flag
        val noQr = buildDnsResponse(query, qr = false)
        assertTrue(DnsPacketCodec.validateUpstreamResponse(query, noQr) is DnsPacketCodec.ValidationResult.Invalid)

        // Opcode mismatch
        val badOp = buildDnsResponse(query, opcode = 2)
        assertTrue(DnsPacketCodec.validateUpstreamResponse(query, badOp) is DnsPacketCodec.ValidationResult.Invalid)

        // QDCOUNT mismatch
        val badQd = buildDnsResponse(query, qdCount = 0)
        assertTrue(DnsPacketCodec.validateUpstreamResponse(query, badQd) is DnsPacketCodec.ValidationResult.Invalid)

        // Question domain mismatch
        val wrongDomain = buildDnsResponse(buildDnsQuery("other.com", txId = 0xABCD))
        assertTrue(DnsPacketCodec.validateUpstreamResponse(query, wrongDomain) is DnsPacketCodec.ValidationResult.Invalid)
    }

    @Test
    fun dnsCodec_buildsNxdomainAndServfailResponses() {
        val query = buildDnsQuery("blocked.example", txId = 0x4242)
        val nxdomain = DnsPacketCodec.errorResponse(query, DnsPacketCodec.RCODE_NXDOMAIN)
        assertNotNull(nxdomain)
        assertEquals(DnsPacketCodec.ValidationResult.Valid, DnsPacketCodec.validateUpstreamResponse(query, nxdomain!!))
        assertEquals(DnsPacketCodec.RCODE_NXDOMAIN, nxdomain[3].toInt() and 0x0F)
        assertTrue((nxdomain[2].toInt() and 0x80) != 0) // QR=1

        val servfail = DnsPacketCodec.errorResponse(query, DnsPacketCodec.RCODE_SERVFAIL)
        assertNotNull(servfail)
        assertEquals(DnsPacketCodec.ValidationResult.Valid, DnsPacketCodec.validateUpstreamResponse(query, servfail!!))
        assertEquals(DnsPacketCodec.RCODE_SERVFAIL, servfail[3].toInt() and 0x0F)
    }

    @Test
    fun dnsCodec_detectsTruncatedDnsResponse() {
        val query = buildDnsQuery("large.example")
        val normal = buildDnsResponse(query, truncated = false)
        val truncated = buildDnsResponse(query, truncated = true)
        assertFalse(DnsPacketCodec.isTruncated(normal))
        assertTrue(DnsPacketCodec.isTruncated(truncated))
    }

    @Test
    fun dnsCodec_handlesTcpDnsFraming() {
        val query = buildDnsQuery("tcp.example", txId = 0x7777)
        val framed = DnsPacketCodec.frameTcpDns(query)
        assertEquals(query.size + 2, framed.size)
        assertArrayEquals(query, DnsPacketCodec.unframeTcpDns(framed))
        assertArrayEquals(query, DnsPacketCodec.readTcpDnsMessage(ByteArrayInputStream(framed)))

        // Truncated/malformed TCP framing rejected
        assertNull(DnsPacketCodec.unframeTcpDns(framed.copyOf(framed.size - 1)))
        assertNull(DnsPacketCodec.unframeTcpDns(byteArrayOf(0)))

        var threw = false
        try {
            DnsPacketCodec.readTcpDnsMessage(ByteArrayInputStream(byteArrayOf(0x00, 0x05, 1, 2, 3, 4, 5)))
        } catch (_: IOException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun dnsCodec_rejectsIpv4FragmentationAndHandlesIpv6ExtensionHeaders() {
        // IPv4 fragmented packet (MF=1)
        val v4 = DnsPacketCodec.buildUdpV4(v4Ip(10, 0, 0, 1), 1234, v4Ip(10, 0, 0, 2), 53, buildDnsQuery("frag.example"))
        v4[6] = 0x20 // MF=1
        val csum = DnsPacketCodec.computeIpv4HeaderChecksum(v4, 20)
        v4[10] = ((csum shr 8) and 0xFF).toByte()
        v4[11] = (csum and 0xFF).toByte()
        val fragResult = DnsPacketCodec.parsePacket(v4)
        assertTrue(fragResult is DnsPacketCodec.PacketParseResult.Rejected)
        assertTrue((fragResult as DnsPacketCodec.PacketParseResult.Rejected).reason.startsWith("ipv4_fragmented"))

        // IPv6 with Fragment extension header (nextHeader = 44) -> explicitly rejected
        val v6Frag = ByteArray(48).apply {
            this[0] = 0x60
            this[5] = 8
            this[6] = 44 // Fragment header
        }
        val v6FragResult = DnsPacketCodec.parsePacket(v6Frag)
        assertTrue(v6FragResult is DnsPacketCodec.PacketParseResult.Rejected)
        assertEquals("ipv6_fragmented_extension_header", (v6FragResult as DnsPacketCodec.PacketParseResult.Rejected).reason)

        // IPv6 with Hop-by-Hop extension header (8 bytes) followed by valid UDP DNS
        val query = buildDnsQuery("ext.example")
        val udpLen = 8 + query.size
        val payloadLen = 8 + udpLen
        val v6Ext = ByteArray(40 + payloadLen)
        v6Ext[0] = 0x60
        v6Ext[4] = ((payloadLen shr 8) and 0xFF).toByte()
        v6Ext[5] = (payloadLen and 0xFF).toByte()
        v6Ext[6] = 0 // Hop-by-Hop
        v6Ext[7] = 64
        val src = v6Ip(1)
        val dst = v6Ip(2)
        System.arraycopy(src, 0, v6Ext, 8, 16)
        System.arraycopy(dst, 0, v6Ext, 24, 16)
        v6Ext[40] = 17 // Next header = UDP
        v6Ext[41] = 0  // hdrExtLen = 0 -> (0+1)*8 = 8 bytes
        v6Ext[48] = 0x9C.toByte()
        v6Ext[49] = 0x40
        v6Ext[50] = 0
        v6Ext[51] = 53
        v6Ext[52] = ((udpLen shr 8) and 0xFF).toByte()
        v6Ext[53] = (udpLen and 0xFF).toByte()
        System.arraycopy(query, 0, v6Ext, 56, query.size)
        val v6Csum = DnsPacketCodec.computeIpv6UdpChecksum(src, dst, v6Ext, 48, udpLen)
        v6Ext[54] = ((v6Csum shr 8) and 0xFF).toByte()
        v6Ext[55] = (v6Csum and 0xFF).toByte()
        val extResult = DnsPacketCodec.parsePacket(v6Ext)
        assertTrue(extResult is DnsPacketCodec.PacketParseResult.UdpDns)
        assertEquals("ext.example", DnsPacketCodec.parseQueryName((extResult as DnsPacketCodec.PacketParseResult.UdpDns).dnsQuery))
    }

    @Test
    fun dnsCodec_detectsTcpDnsPort53() {
        val size = 20 + 20 + 16
        val pkt = ByteArray(size)
        pkt[0] = 0x45
        pkt[2] = ((size shr 8) and 0xFF).toByte()
        pkt[3] = (size and 0xFF).toByte()
        pkt[9] = 6 // TCP
        val csum = DnsPacketCodec.computeIpv4HeaderChecksum(pkt, 20)
        pkt[10] = ((csum shr 8) and 0xFF).toByte()
        pkt[11] = (csum and 0xFF).toByte()
        pkt[20] = 0xC0.toByte(); pkt[21] = 0x00 // src port 49152
        pkt[22] = 0; pkt[23] = 53               // dst port 53
        pkt[32] = 0x50 // data offset = 5 (20 bytes)
        val result = DnsPacketCodec.parsePacket(pkt)
        assertTrue(result is DnsPacketCodec.PacketParseResult.TcpDns)
        assertEquals(16, (result as DnsPacketCodec.PacketParseResult.TcpDns).tcpPayloadLength)
    }

    @Test
    fun filterRules_aggressiveAdHostsDefaultsToOptInAndNoDoubleCounting() {
        // Default state must keep aggressive hostname-prefix blocking opt-in (false)
        assertFalse(BlockState().blockAggressiveAdHosts)

        // Ensure tracker & ad classification don't double-count when a host is in trackerDomains
        val trackerHost = "telemetry.example.org"
        val rules = FilterRules(
            enabled = true,
            domains = emptySet(),
            adDomains = setOf("doubleclick.net"), // trackerDomains removed in FilterRules.forState
            trackerDomains = setOf(trackerHost),
            keywords = emptySet(),
            aggressiveAdHosts = false,
        )
        assertTrue(rules.isTrackerBlocked(trackerHost))
        assertFalse(rules.isAdBlocked(trackerHost))
        assertFalse(rules.isAdBlocked("ads.example.com")) // off when opt-in is false
    }
}
