package com.example.network

import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.InetAddress
import kotlin.random.Random

/**
 * Lightweight RFC 1035 DNS message & IPv4/UDP packet codec for local DNS-only VpnService routing.
 */
object DnsPacketCodec {

    data class ParsedIpv4Udp(
        val ipHeaderLength: Int,
        val srcIp: ByteArray,
        val dstIp: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        val payload: ByteArray,
        val payloadLength: Int,
    )

    data class ParsedDnsResponse(
        val rcode: Int,
        val rcodeName: String,
        val ipv4Answers: List<String>,
    )

    /**
     * Builds an RFC 1035 A-record UDP/DoH DNS query packet.
     */
    fun buildQueryPacket(domain: String, txId: Int = Random.nextInt(1, 0xFFFF)): ByteArray {
        val out = ByteArrayOutputStream(64)
        // Header (12 bytes)
        out.write((txId ushr 8) and 0xFF)
        out.write(txId and 0xFF)
        out.write(0x01) // Recursion desired (RD=1)
        out.write(0x00)
        out.write(0x00); out.write(0x01) // QDCOUNT = 1
        out.write(0x00); out.write(0x00) // ANCOUNT = 0
        out.write(0x00); out.write(0x00) // NSCOUNT = 0
        out.write(0x00); out.write(0x00) // ARCOUNT = 0

        // Question name labels
        val cleanDomain = domain.trim().trimEnd('.')
        for (label in cleanDomain.split('.')) {
            if (label.isEmpty()) continue
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size and 0x3F)
            out.write(bytes)
        }
        out.write(0x00) // Root terminator
        out.write(0x00); out.write(0x01) // QTYPE = A (IPv4)
        out.write(0x00); out.write(0x01) // QCLASS = IN
        return out.toByteArray()
    }

    /**
     * Extracts the first queried domain name from a raw DNS query packet.
     */
    fun extractQueryDomain(dnsData: ByteArray, length: Int = dnsData.size): String {
        if (length < 13) return "unknown"
        return runCatching {
            val sb = StringBuilder()
            var offset = 12
            var steps = 0
            while (offset < length && steps++ < 64) {
                val len = dnsData[offset].toInt() and 0xFF
                if (len == 0) break
                if ((len and 0xC0) == 0xC0) {
                    if (offset + 1 >= length) break
                    offset = ((len and 0x3F) shl 8) or (dnsData[offset + 1].toInt() and 0xFF)
                    continue
                }
                offset++
                if (offset + len > length) break
                if (sb.isNotEmpty()) sb.append('.')
                sb.append(String(dnsData, offset, len, Charsets.US_ASCII))
                offset += len
            }
            sb.toString().ifBlank { "unknown" }
        }.getOrDefault("unknown")
    }

    /**
     * Parses RCODE and A-record IPv4 answers from a raw DNS response packet.
     */
    fun parseDnsResponse(response: ByteArray, length: Int = response.size): ParsedDnsResponse {
        if (length < 12) {
            return ParsedDnsResponse(-1, "TRUNCATED", emptyList())
        }
        val rcode = response[3].toInt() and 0x0F
        val qdCount = readUInt16(response, 4)
        val anCount = readUInt16(response, 6)

        var offset = 12
        // Skip questions
        for (i in 0 until qdCount) {
            offset = skipDnsName(response, offset, length)
            if (offset < 0 || offset + 4 > length) {
                return ParsedDnsResponse(rcode, rcodeToName(rcode), emptyList())
            }
            offset += 4
        }

        val ips = mutableListOf<String>()
        for (i in 0 until anCount) {
            offset = skipDnsName(response, offset, length)
            if (offset < 0 || offset + 10 > length) break
            val type = readUInt16(response, offset)
            val dataLen = readUInt16(response, offset + 8)
            offset += 10
            if (offset + dataLen > length) break
            if (type == 1 && dataLen == 4) {
                val ip = "${response[offset].toInt() and 0xFF}." +
                    "${response[offset + 1].toInt() and 0xFF}." +
                    "${response[offset + 2].toInt() and 0xFF}." +
                    "${response[offset + 3].toInt() and 0xFF}"
                ips.add(ip)
            }
            offset += dataLen
        }

        return ParsedDnsResponse(rcode, rcodeToName(rcode), ips)
    }

    fun parseIpv4UdpPacket(packet: ByteArray, length: Int): ParsedIpv4Udp? {
        if (length < 28) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        if (version != 4) return null
        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8) return null
        val protocol = packet[9].toInt() and 0xFF
        if (protocol != 17) return null // UDP only

        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)
        val srcPort = readUInt16(packet, ihl)
        val dstPort = readUInt16(packet, ihl + 2)
        val udpLen = readUInt16(packet, ihl + 4)
        val payloadLen = udpLen - 8
        if (payloadLen <= 0 || ihl + 8 + payloadLen > length) return null

        val payload = packet.copyOfRange(ihl + 8, ihl + 8 + payloadLen)
        return ParsedIpv4Udp(
            ipHeaderLength = ihl,
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            payload = payload,
            payloadLength = payloadLen,
        )
    }

    /**
     * Builds a valid checksummed IPv4 + UDP response packet swapping src/dst from request.
     */
    fun buildIpv4UdpResponse(
        request: ParsedIpv4Udp,
        dnsResponsePayload: ByteArray,
    ): ByteArray {
        val ipHeaderLen = 20
        val udpHeaderLen = 8
        val udpTotalLen = udpHeaderLen + dnsResponsePayload.size
        val ipTotalLen = ipHeaderLen + udpTotalLen
        val packet = ByteArray(ipTotalLen)

        // IPv4 header
        packet[0] = 0x45.toByte() // Version 4, IHL 5 (20 bytes)
        packet[1] = 0x00
        writeUInt16(packet, 2, ipTotalLen)
        writeUInt16(packet, 4, Random.nextInt(1, 0xFFFF))
        packet[6] = 0x40.toByte() // Don't fragment
        packet[7] = 0x00
        packet[8] = 64.toByte() // TTL
        packet[9] = 17.toByte() // UDP
        // Checksum filled below
        System.arraycopy(request.dstIp, 0, packet, 12, 4)
        System.arraycopy(request.srcIp, 0, packet, 16, 4)

        val ipChecksum = computeChecksum(packet, 0, ipHeaderLen)
        writeUInt16(packet, 10, ipChecksum)

        // UDP header
        writeUInt16(packet, ipHeaderLen, request.dstPort)
        writeUInt16(packet, ipHeaderLen + 2, request.srcPort)
        writeUInt16(packet, ipHeaderLen + 4, udpTotalLen)
        writeUInt16(packet, ipHeaderLen + 6, 0) // Checksum optional for IPv4 UDP; computed below

        System.arraycopy(dnsResponsePayload, 0, packet, ipHeaderLen + udpHeaderLen, dnsResponsePayload.size)

        val udpChecksum = computeUdpChecksum(packet, ipHeaderLen, udpTotalLen)
        writeUInt16(packet, ipHeaderLen + 6, if (udpChecksum == 0) 0xFFFF else udpChecksum)

        return packet
    }

    fun isValidIpv4(ip: String): Boolean {
        val trimmed = ip.trim()
        val parts = trimmed.split('.')
        if (parts.size != 4) return false
        for (part in parts) {
            if (part.isEmpty() || part.length > 3) return false
            if (!part.all { it.isDigit() }) return false
            val num = part.toIntOrNull() ?: return false
            if (num !in 0..255) return false
        }
        return runCatching { InetAddress.getByName(trimmed) is Inet4Address }.getOrDefault(false)
    }

    private fun skipDnsName(buf: ByteArray, start: Int, limit: Int): Int {
        var offset = start
        var steps = 0
        while (offset < limit && steps++ < 128) {
            val len = buf[offset].toInt() and 0xFF
            if (len == 0) return offset + 1
            if ((len and 0xC0) == 0xC0) {
                return if (offset + 1 < limit) offset + 2 else -1
            }
            offset += 1 + len
        }
        return -1
    }

    private fun readUInt16(buf: ByteArray, offset: Int): Int =
        ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)

    private fun writeUInt16(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 1] = (value and 0xFF).toByte()
    }

    private fun computeChecksum(data: ByteArray, offset: Int, length: Int): Int {
        var sum = 0L
        var i = offset
        val end = offset + length
        while (i + 1 < end) {
            sum += ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
            i += 2
        }
        if (i < end) {
            sum += (data[i].toInt() and 0xFF) shl 8
        }
        while ((sum ushr 16) != 0L) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun computeUdpChecksum(packet: ByteArray, udpOffset: Int, udpLen: Int): Int {
        var sum = 0L
        // Pseudo-header: srcIp (4), dstIp (4), zero + proto (2), udpLen (2)
        for (i in 12..19 step 2) {
            sum += ((packet[i].toInt() and 0xFF) shl 8) or (packet[i + 1].toInt() and 0xFF)
        }
        sum += 17L // UDP protocol
        sum += udpLen.toLong()

        var i = udpOffset
        val end = udpOffset + udpLen
        while (i + 1 < end) {
            sum += ((packet[i].toInt() and 0xFF) shl 8) or (packet[i + 1].toInt() and 0xFF)
            i += 2
        }
        if (i < end) {
            sum += (packet[i].toInt() and 0xFF) shl 8
        }
        while ((sum ushr 16) != 0L) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun rcodeToName(rcode: Int): String = when (rcode) {
        0 -> "NOERROR"
        1 -> "FORMERR"
        2 -> "SERVFAIL"
        3 -> "NXDOMAIN"
        4 -> "NOTIMP"
        5 -> "REFUSED"
        else -> "CODE_$rcode"
    }
}
