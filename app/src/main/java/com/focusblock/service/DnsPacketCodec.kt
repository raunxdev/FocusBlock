package com.focusblock.service

import java.io.DataInputStream
import java.io.IOException
import java.io.InputStream
import java.util.Arrays

/**
 * Pure Kotlin (Android-free) DNS & IP/UDP/TCP packet codec.
 *
 * Isolates packet parsing, header/UDP checksum verification, IPv4 fragmentation
 * and IPv6 extension-header detection, DNS-over-TCP framing, upstream response
 * validation, and response construction so every branch is unit-testable.
 */
object DnsPacketCodec {

    const val IPPROTO_TCP = 6
    const val IPPROTO_UDP = 17
    const val DNS_PORT = 53
    const val RCODE_SERVFAIL = 2
    const val RCODE_NXDOMAIN = 3

    private const val IPV4_MIN_HEADER = 20
    private const val IPV6_HEADER = 40
    private const val UDP_HEADER = 8
    private const val DNS_HEADER = 12
    private const val MAX_TCP_DNS_LENGTH = 65_535

    // Common IPv6 extension headers (RFC 8200 / RFC 4302)
    private const val IPV6_EXT_HOP_BY_HOP = 0
    private const val IPV6_EXT_ROUTING = 43
    private const val IPV6_EXT_FRAGMENT = 44
    private const val IPV6_EXT_DEST_OPTIONS = 60

    sealed class PacketParseResult {
        data class UdpDns(
            val isIpv6: Boolean,
            val clientIp: ByteArray,
            val queriedIp: ByteArray,
            val srcPort: Int,
            val dstPort: Int,
            val dnsQuery: ByteArray,
        ) : PacketParseResult()

        /** Detected TCP packet targeting DNS port 53 (with raw TCP segment metadata). */
        data class TcpDns(
            val isIpv6: Boolean,
            val clientIp: ByteArray,
            val queriedIp: ByteArray,
            val srcPort: Int,
            val dstPort: Int,
            val tcpHeaderOffset: Int,
            val tcpPayloadOffset: Int,
            val tcpPayloadLength: Int,
        ) : PacketParseResult()

        data class Rejected(val reason: String) : PacketParseResult()
    }

    sealed class ValidationResult {
        object Valid : ValidationResult()
        data class Invalid(val reason: String) : ValidationResult()
    }

    // ---------------------------------------------------------------- parsing

    fun parsePacket(packet: ByteArray, length: Int = packet.size): PacketParseResult {
        if (length <= 0 || length > packet.size) {
            return PacketParseResult.Rejected("invalid_packet_length:$length")
        }
        val version = (packet[0].toInt() shr 4) and 0x0F
        return when (version) {
            4 -> parseIpv4Packet(packet, length)
            6 -> parseIpv6Packet(packet, length)
            else -> PacketParseResult.Rejected("unsupported_ip_version:$version")
        }
    }

    private fun parseIpv4Packet(packet: ByteArray, length: Int): PacketParseResult {
        if (length < IPV4_MIN_HEADER) {
            return PacketParseResult.Rejected("ipv4_too_short:$length")
        }
        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < IPV4_MIN_HEADER || length < ihl) {
            return PacketParseResult.Rejected("ipv4_invalid_ihl:$ihl")
        }
        val totalLength = u16(packet, 2)
        if (totalLength < ihl || totalLength > length) {
            return PacketParseResult.Rejected("ipv4_invalid_total_length:$totalLength/$length")
        }
        if (!isValidIpv4HeaderChecksum(packet, ihl)) {
            return PacketParseResult.Rejected("ipv4_bad_header_checksum")
        }

        // Check IPv4 fragmentation: MF flag (bit 13 = 0x2000) or fragment offset (bits 0..12 = 0x1FFF)
        val flagsAndOffset = u16(packet, 6)
        val moreFragments = (flagsAndOffset and 0x2000) != 0
        val fragmentOffset = flagsAndOffset and 0x1FFF
        if (moreFragments || fragmentOffset != 0) {
            return PacketParseResult.Rejected("ipv4_fragmented:mf=$moreFragments,offset=$fragmentOffset")
        }

        val protocol = packet[9].toInt() and 0xFF
        val clientIp = packet.copyOfRange(12, 16)
        val queriedIp = packet.copyOfRange(16, 20)

        return when (protocol) {
            IPPROTO_UDP -> parseUdpPayload(isIpv6 = false, packet, totalLength, ihl, clientIp, queriedIp)
            IPPROTO_TCP -> parseTcpMetadata(isIpv6 = false, packet, totalLength, ihl, clientIp, queriedIp)
            else -> PacketParseResult.Rejected("ipv4_unsupported_protocol:$protocol")
        }
    }

    private fun parseIpv6Packet(packet: ByteArray, length: Int): PacketParseResult {
        if (length < IPV6_HEADER) {
            return PacketParseResult.Rejected("ipv6_too_short:$length")
        }
        val payloadLength = u16(packet, 4)
        val packetEnd = IPV6_HEADER + payloadLength
        if (packetEnd > length) {
            return PacketParseResult.Rejected("ipv6_invalid_payload_length:$payloadLength/$length")
        }

        val clientIp = packet.copyOfRange(8, 24)
        val queriedIp = packet.copyOfRange(24, 40)

        var nextHeader = packet[6].toInt() and 0xFF
        var offset = IPV6_HEADER
        var extCount = 0
        while (extCount < 8 && nextHeader != IPPROTO_UDP && nextHeader != IPPROTO_TCP) {
            when (nextHeader) {
                IPV6_EXT_FRAGMENT -> {
                    return PacketParseResult.Rejected("ipv6_fragmented_extension_header")
                }
                IPV6_EXT_HOP_BY_HOP, IPV6_EXT_ROUTING, IPV6_EXT_DEST_OPTIONS -> {
                    if (offset + 2 > packetEnd) {
                        return PacketParseResult.Rejected("ipv6_truncated_ext_header:$nextHeader")
                    }
                    val next = packet[offset].toInt() and 0xFF
                    val hdrLen = ((packet[offset + 1].toInt() and 0xFF) + 1) * 8
                    if (offset + hdrLen > packetEnd) {
                        return PacketParseResult.Rejected("ipv6_ext_header_oob:$nextHeader/$hdrLen")
                    }
                    nextHeader = next
                    offset += hdrLen
                    extCount++
                }
                else -> {
                    return PacketParseResult.Rejected("ipv6_unsupported_next_header:$nextHeader")
                }
            }
        }
        if (nextHeader != IPPROTO_UDP && nextHeader != IPPROTO_TCP) {
            return PacketParseResult.Rejected("ipv6_too_many_ext_headers:$extCount")
        }

        return when (nextHeader) {
            IPPROTO_UDP -> parseUdpPayload(isIpv6 = true, packet, packetEnd, offset, clientIp, queriedIp)
            IPPROTO_TCP -> parseTcpMetadata(isIpv6 = true, packet, packetEnd, offset, clientIp, queriedIp)
            else -> PacketParseResult.Rejected("ipv6_unsupported_next_header:$nextHeader")
        }
    }

    private fun parseUdpPayload(
        isIpv6: Boolean,
        packet: ByteArray,
        packetEnd: Int,
        udpOffset: Int,
        clientIp: ByteArray,
        queriedIp: ByteArray,
    ): PacketParseResult {
        if (udpOffset + UDP_HEADER > packetEnd) {
            return PacketParseResult.Rejected("udp_header_truncated")
        }
        val srcPort = u16(packet, udpOffset)
        val dstPort = u16(packet, udpOffset + 2)
        val udpLength = u16(packet, udpOffset + 4)
        if (udpLength < UDP_HEADER || udpOffset + udpLength > packetEnd) {
            return PacketParseResult.Rejected("udp_invalid_length:$udpLength")
        }
        if (dstPort != DNS_PORT) {
            return PacketParseResult.Rejected("udp_non_dns_port:$dstPort")
        }

        if (isIpv6) {
            // RFC 8200: UDP checksum is mandatory in IPv6 (zero is invalid).
            val rawChecksum = u16(packet, udpOffset + 6)
            if (rawChecksum == 0 || !isValidIpv6UdpChecksum(clientIp, queriedIp, packet, udpOffset, udpLength)) {
                return PacketParseResult.Rejected("ipv6_bad_udp_checksum")
            }
        }

        val dnsLength = udpLength - UDP_HEADER
        if (dnsLength < DNS_HEADER + 1) {
            return PacketParseResult.Rejected("dns_query_too_short:$dnsLength")
        }

        val dnsQuery = packet.copyOfRange(udpOffset + UDP_HEADER, udpOffset + udpLength)
        return PacketParseResult.UdpDns(
            isIpv6 = isIpv6,
            clientIp = clientIp,
            queriedIp = queriedIp,
            srcPort = srcPort,
            dstPort = dstPort,
            dnsQuery = dnsQuery,
        )
    }

    private fun parseTcpMetadata(
        isIpv6: Boolean,
        packet: ByteArray,
        packetEnd: Int,
        tcpOffset: Int,
        clientIp: ByteArray,
        queriedIp: ByteArray,
    ): PacketParseResult {
        if (tcpOffset + 20 > packetEnd) {
            return PacketParseResult.Rejected("tcp_header_truncated")
        }
        val srcPort = u16(packet, tcpOffset)
        val dstPort = u16(packet, tcpOffset + 2)
        if (dstPort != DNS_PORT) {
            return PacketParseResult.Rejected("tcp_non_dns_port:$dstPort")
        }
        val dataOffsetBytes = ((packet[tcpOffset + 12].toInt() shr 4) and 0x0F) * 4
        if (dataOffsetBytes < 20 || tcpOffset + dataOffsetBytes > packetEnd) {
            return PacketParseResult.Rejected("tcp_invalid_data_offset:$dataOffsetBytes")
        }
        val payloadOffset = tcpOffset + dataOffsetBytes
        val payloadLength = packetEnd - payloadOffset
        return PacketParseResult.TcpDns(
            isIpv6 = isIpv6,
            clientIp = clientIp,
            queriedIp = queriedIp,
            srcPort = srcPort,
            dstPort = dstPort,
            tcpHeaderOffset = tcpOffset,
            tcpPayloadOffset = payloadOffset,
            tcpPayloadLength = payloadLength,
        )
    }

    // -------------------------------------------------------------- checksums

    fun computeIpv4HeaderChecksum(header: ByteArray, ihl: Int): Int {
        var sum = 0
        var i = 0
        while (i + 1 < ihl) {
            if (i != 10) { // skip existing checksum field
                sum += u16(header, i)
            }
            i += 2
        }
        if (i < ihl) sum += (header[i].toInt() and 0xFF) shl 8
        while ((sum shr 16) != 0) sum = (sum and 0xFFFF) + (sum shr 16)
        return sum.inv() and 0xFFFF
    }

    fun isValidIpv4HeaderChecksum(packet: ByteArray, ihl: Int): Boolean {
        if (ihl < IPV4_MIN_HEADER || ihl > packet.size) return false
        val stored = u16(packet, 10)
        return stored == computeIpv4HeaderChecksum(packet, ihl)
    }

    fun computeIpv6UdpChecksum(
        srcIp: ByteArray,
        dstIp: ByteArray,
        packet: ByteArray,
        udpOffset: Int,
        udpLength: Int,
    ): Int {
        var sum = 0
        for (i in 0 until 16 step 2) sum += u16(srcIp, i)
        for (i in 0 until 16 step 2) sum += u16(dstIp, i)
        sum += udpLength + IPPROTO_UDP

        val end = udpOffset + udpLength
        var i = udpOffset
        while (i + 1 < end) {
            if (i != udpOffset + 6) { // skip checksum field
                sum += u16(packet, i)
            }
            i += 2
        }
        if (i < end) sum += (packet[i].toInt() and 0xFF) shl 8
        while ((sum shr 16) != 0) sum = (sum and 0xFFFF) + (sum shr 16)
        val result = sum.inv() and 0xFFFF
        return if (result == 0) 0xFFFF else result
    }

    fun isValidIpv6UdpChecksum(
        srcIp: ByteArray,
        dstIp: ByteArray,
        packet: ByteArray,
        udpOffset: Int,
        udpLength: Int,
    ): Boolean {
        if (udpOffset + UDP_HEADER > packet.size || udpOffset + udpLength > packet.size) return false
        val stored = u16(packet, udpOffset + 6)
        if (stored == 0) return false
        return stored == computeIpv6UdpChecksum(srcIp, dstIp, packet, udpOffset, udpLength)
    }

    // --------------------------------------------------------------- builders

    fun buildUdpV4(
        srcIp: ByteArray,
        srcPort: Int,
        dstIp: ByteArray,
        dstPort: Int,
        payload: ByteArray,
    ): ByteArray {
        val size = IPV4_MIN_HEADER + UDP_HEADER + payload.size
        val packet = ByteArray(size)

        packet[0] = 0x45
        writeU16(packet, 2, size)
        packet[6] = 0x40 // Don't Fragment
        packet[8] = 64   // TTL
        packet[9] = IPPROTO_UDP.toByte()
        System.arraycopy(srcIp, 0, packet, 12, 4)
        System.arraycopy(dstIp, 0, packet, 16, 4)

        val udpLength = UDP_HEADER + payload.size
        writeU16(packet, 20, srcPort)
        writeU16(packet, 22, dstPort)
        writeU16(packet, 24, udpLength)
        writeU16(packet, 26, 0) // Zero UDP checksum is valid for IPv4 (RFC 768)
        System.arraycopy(payload, 0, packet, 28, payload.size)

        val checksum = computeIpv4HeaderChecksum(packet, IPV4_MIN_HEADER)
        writeU16(packet, 10, checksum)
        return packet
    }

    fun buildUdpV6(
        srcIp: ByteArray,
        srcPort: Int,
        dstIp: ByteArray,
        dstPort: Int,
        payload: ByteArray,
    ): ByteArray {
        val udpLength = UDP_HEADER + payload.size
        val size = IPV6_HEADER + udpLength
        val packet = ByteArray(size)

        packet[0] = 0x60 // IPv6 version
        writeU16(packet, 4, udpLength)
        packet[6] = IPPROTO_UDP.toByte()
        packet[7] = 64 // Hop limit
        System.arraycopy(srcIp, 0, packet, 8, 16)
        System.arraycopy(dstIp, 0, packet, 24, 16)

        writeU16(packet, 40, srcPort)
        writeU16(packet, 42, dstPort)
        writeU16(packet, 44, udpLength)
        writeU16(packet, 46, 0)
        System.arraycopy(payload, 0, packet, 48, payload.size)

        val checksum = computeIpv6UdpChecksum(srcIp, dstIp, packet, IPV6_HEADER, udpLength)
        writeU16(packet, 46, checksum)
        return packet
    }

    // -------------------------------------------------------------------- DNS

    fun parseQueryName(query: ByteArray): String? {
        if (query.size < DNS_HEADER + 1) return null
        val qdCount = u16(query, 4)
        if (qdCount < 1) return null

        val name = StringBuilder()
        var i = DNS_HEADER
        while (i < query.size) {
            val labelLength = query[i].toInt() and 0xFF
            if (labelLength == 0) {
                // Ensure qtype (2) + qclass (2) also exist
                if (i + 5 > query.size) return null
                return if (name.isEmpty()) null else name.toString().lowercase()
            }
            if ((labelLength and 0xC0) != 0) return null // compression pointer invalid in query
            if (labelLength > 63) return null
            if (i + 1 + labelLength > query.size) return null
            if (name.isNotEmpty()) name.append('.')
            name.append(String(query, i + 1, labelLength, Charsets.US_ASCII))
            i += 1 + labelLength
            if (name.length > 253) return null
        }
        return null
    }

    fun questionEnd(message: ByteArray): Int? {
        if (message.size < DNS_HEADER + 5) return null
        var i = DNS_HEADER
        while (i < message.size) {
            val labelLength = message[i].toInt() and 0xFF
            if (labelLength == 0) {
                val end = i + 5 // zero byte + qtype (2) + qclass (2)
                return if (end <= message.size) end else null
            }
            if ((labelLength and 0xC0) != 0) return null
            if (labelLength > 63) return null
            i += 1 + labelLength
        }
        return null
    }

    fun transactionId(message: ByteArray): Int? =
        if (message.size >= 2) u16(message, 0) else null

    /** Returns true if the DNS header TC (truncated) bit is set (byte 2, bit 1 = 0x02). */
    fun isTruncated(message: ByteArray): Boolean =
        message.size >= DNS_HEADER && (message[2].toInt() and 0x02) != 0

    /**
     * Validates an upstream DNS response against the original client query:
     * - Minimum 12-byte header
     * - Matching transaction ID
     * - QR flag set to 1 (response)
     * - Matching opcode (bits 1..4 of byte 2)
     * - Matching QDCOUNT (>= 1) and identical question bytes
     */
    fun validateUpstreamResponse(query: ByteArray, response: ByteArray): ValidationResult {
        if (query.size < DNS_HEADER + 5) return ValidationResult.Invalid("query_too_short")
        if (response.size < DNS_HEADER) return ValidationResult.Invalid("response_too_short")

        val queryTx = u16(query, 0)
        val respTx = u16(response, 0)
        if (queryTx != respTx) {
            return ValidationResult.Invalid("tx_id_mismatch:$queryTx!=$respTx")
        }

        val isResponse = (response[2].toInt() and 0x80) != 0
        if (!isResponse) {
            return ValidationResult.Invalid("missing_qr_response_flag")
        }

        val queryOpcode = (query[2].toInt() and 0x78)
        val respOpcode = (response[2].toInt() and 0x78)
        if (queryOpcode != respOpcode) {
            return ValidationResult.Invalid("opcode_mismatch:$queryOpcode!=$respOpcode")
        }

        val queryQd = u16(query, 4)
        val respQd = u16(response, 4)
        if (queryQd != respQd || respQd < 1) {
            return ValidationResult.Invalid("qdcount_mismatch:$queryQd!=$respQd")
        }

        val qEnd = questionEnd(query) ?: return ValidationResult.Invalid("invalid_query_question")
        val rEnd = questionEnd(response) ?: return ValidationResult.Invalid("invalid_response_question")
        if (qEnd != rEnd) {
            return ValidationResult.Invalid("question_length_mismatch:$qEnd!=$rEnd")
        }

        // Case-insensitive comparison of question bytes avoids rejecting valid 0x20-case-randomized responses
        for (i in DNS_HEADER until qEnd) {
            val qb = query[i].toInt() and 0xFF
            val rb = response[i].toInt() and 0xFF
            if (qb != rb) {
                val ql = if (qb in 65..90) qb + 32 else qb
                val rl = if (rb in 65..90) rb + 32 else rb
                if (ql != rl) {
                    return ValidationResult.Invalid("question_mismatch_at:$i")
                }
            }
        }
        return ValidationResult.Valid
    }

    /** Builds a header + question-only DNS response with the specified RCODE (e.g. NXDOMAIN or SERVFAIL). */
    fun errorResponse(query: ByteArray, rcode: Int): ByteArray? {
        val end = questionEnd(query) ?: return null
        val response = query.copyOf(end)
        response[2] = ((response[2].toInt() and 0x79) or 0x80).toByte() // QR=1, clear TC
        response[3] = ((response[3].toInt() and 0x70) or 0x80 or (rcode and 0x0F)).toByte() // RA=1, set RCODE
        Arrays.fill(response, 6, 12, 0.toByte()) // ANCOUNT, NSCOUNT, ARCOUNT = 0
        return response
    }

    // ------------------------------------------------------------- TCP framing

    /** Frames a DNS payload for DNS-over-TCP (RFC 1035 Section 4.2.2): 2-byte big-endian length prefix. */
    fun frameTcpDns(dnsMessage: ByteArray): ByteArray {
        require(dnsMessage.size in 1..MAX_TCP_DNS_LENGTH) {
            "DNS TCP message length out of bounds: ${dnsMessage.size}"
        }
        val framed = ByteArray(2 + dnsMessage.size)
        writeU16(framed, 0, dnsMessage.size)
        System.arraycopy(dnsMessage, 0, framed, 2, dnsMessage.size)
        return framed
    }

    /** Unframes a single complete DNS-over-TCP buffer, returning null if malformed or incomplete. */
    fun unframeTcpDns(framed: ByteArray): ByteArray? {
        if (framed.size < 2) return null
        val expectedLength = u16(framed, 0)
        if (expectedLength < DNS_HEADER || 2 + expectedLength != framed.size) return null
        return framed.copyOfRange(2, 2 + expectedLength)
    }

    /** Reads one length-prefixed DNS-over-TCP message from an [InputStream]. */
    @Throws(IOException::class)
    fun readTcpDnsMessage(input: InputStream): ByteArray {
        val dis = DataInputStream(input)
        val length = dis.readUnsignedShort()
        if (length < DNS_HEADER || length > MAX_TCP_DNS_LENGTH) {
            throw IOException("Invalid TCP DNS message length: $length")
        }
        val payload = ByteArray(length)
        dis.readFully(payload)
        return payload
    }

    // ---------------------------------------------------------------- helpers

    fun u16(buffer: ByteArray, offset: Int): Int =
        ((buffer[offset].toInt() and 0xFF) shl 8) or (buffer[offset + 1].toInt() and 0xFF)

    private fun writeU16(buffer: ByteArray, offset: Int, value: Int) {
        buffer[offset] = ((value shr 8) and 0xFF).toByte()
        buffer[offset + 1] = (value and 0xFF).toByte()
    }
}
