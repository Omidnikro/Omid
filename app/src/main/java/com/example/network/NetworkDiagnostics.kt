package com.example.network

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.example.model.DiagnosticResult
import com.example.model.DnsProtocol
import com.example.model.DnsServer
import com.example.model.NetworkSummary
import com.example.model.PresetDnsServers
import com.example.model.SupercellAppInfo
import com.example.model.TcpCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

object NetworkDiagnostics {

    private val DNS_MESSAGE_MEDIA = "application/dns-message".toMediaType()

    private val sharedHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(okhttp3.ConnectionPool(4, 1, TimeUnit.MINUTES))
            .connectTimeout(3500, TimeUnit.MILLISECONDS)
            .readTimeout(3500, TimeUnit.MILLISECONDS)
            .writeTimeout(3500, TimeUnit.MILLISECONDS)
            .build()
    }

    suspend fun queryDns(
        server: DnsServer,
        domain: String,
        protocol: DnsProtocol,
        timeoutMs: Int = 2500,
    ): DiagnosticResult = withContext(Dispatchers.IO) {
        val cleanDomain = domain.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore('/')
        if (protocol == DnsProtocol.DOH && !server.dohUrl.isNullOrBlank()) {
            queryDoh(server, cleanDomain)
        } else {
            queryUdp(server, cleanDomain, timeoutMs)
        }
    }

    private fun queryUdp(server: DnsServer, domain: String, timeoutMs: Int): DiagnosticResult {
        val queryBytes = DnsPacketCodec.buildQueryPacket(domain)
        val startNanos = System.nanoTime()
        return try {
            DatagramSocket().use { socket ->
                socket.soTimeout = timeoutMs
                val address = InetAddress.getByName(server.primaryDns)
                val outPacket = DatagramPacket(queryBytes, queryBytes.size, address, 53)
                socket.send(outPacket)

                val receiveBuffer = ByteArray(1500)
                val inPacket = DatagramPacket(receiveBuffer, receiveBuffer.size)
                socket.receive(inPacket)
                val rttMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
                val parsed = DnsPacketCodec.parseDnsResponse(inPacket.data, inPacket.length)

                DiagnosticResult(
                    targetDomain = domain,
                    serverName = server.nameFa,
                    serverIp = server.primaryDns,
                    protocol = DnsProtocol.UDP,
                    latencyMs = rttMs,
                    resolvedIps = parsed.ipv4Answers,
                    rcodeName = parsed.rcodeName,
                    success = parsed.rcode == 0 && parsed.ipv4Answers.isNotEmpty(),
                    errorMessage = if (parsed.rcode != 0) "پاسخ سرور: ${parsed.rcodeName}" else null,
                )
            }
        } catch (e: Exception) {
            DiagnosticResult(
                targetDomain = domain,
                serverName = server.nameFa,
                serverIp = server.primaryDns,
                protocol = DnsProtocol.UDP,
                latencyMs = null,
                resolvedIps = emptyList(),
                rcodeName = "TIMEOUT",
                success = false,
                errorMessage = "عدم پاسخ در زمان مجاز یا اختلال شبکه",
            )
        }
    }

    private fun queryDoh(server: DnsServer, domain: String): DiagnosticResult {
        val dohUrl = server.dohUrl ?: return queryUdp(server, domain, 2500)
        val queryBytes = DnsPacketCodec.buildQueryPacket(domain)
        val startNanos = System.nanoTime()
        return try {
            val request = Request.Builder()
                .url(dohUrl)
                .header("Accept", "application/dns-message")
                .post(queryBytes.toRequestBody(DNS_MESSAGE_MEDIA))
                .build()
            sharedHttpClient.newCall(request).execute().use { response ->
                val rttMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
                if (!response.isSuccessful) {
                    return DiagnosticResult(
                        targetDomain = domain,
                        serverName = server.nameFa,
                        serverIp = server.primaryDns,
                        protocol = DnsProtocol.DOH,
                        latencyMs = rttMs,
                        resolvedIps = emptyList(),
                        rcodeName = "HTTP_${response.code}",
                        success = false,
                        errorMessage = "خطای سرور DoH: کد ${response.code}",
                    )
                }
                val bytes = response.body?.bytes() ?: ByteArray(0)
                val parsed = DnsPacketCodec.parseDnsResponse(bytes, bytes.size)
                DiagnosticResult(
                    targetDomain = domain,
                    serverName = server.nameFa,
                    serverIp = server.primaryDns,
                    protocol = DnsProtocol.DOH,
                    latencyMs = rttMs,
                    resolvedIps = parsed.ipv4Answers,
                    rcodeName = parsed.rcodeName,
                    success = parsed.rcode == 0 && parsed.ipv4Answers.isNotEmpty(),
                    errorMessage = if (parsed.rcode != 0) "پاسخ DoH: ${parsed.rcodeName}" else null,
                )
            }
        } catch (e: Exception) {
            DiagnosticResult(
                targetDomain = domain,
                serverName = server.nameFa,
                serverIp = server.primaryDns,
                protocol = DnsProtocol.DOH,
                latencyMs = null,
                resolvedIps = emptyList(),
                rcodeName = "FAILED",
                success = false,
                errorMessage = "برقراری ارتباط HTTPS با DoH ناموفق بود",
            )
        }
    }

    suspend fun pingDnsServer(server: DnsServer, probeDomain: String = "clashroyale.com"): Long? {
        val result = queryDns(server, probeDomain, DnsProtocol.UDP, timeoutMs = 1800)
        return if (result.latencyMs != null && (result.success || result.rcodeName == "NXDOMAIN" || result.rcodeName == "NOERROR")) {
            result.latencyMs
        } else {
            null
        }
    }

    suspend fun checkTcpEndpoint(
        host: String,
        labelFa: String,
        port: Int = 443,
        timeoutMs: Int = 2500,
    ): TcpCheckResult = withContext(Dispatchers.IO) {
        val startNanos = System.nanoTime()
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                val rttMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
                TcpCheckResult(
                    host = host,
                    labelFa = labelFa,
                    latencyMs = rttMs,
                    reachable = true,
                )
            }
        } catch (e: Exception) {
            TcpCheckResult(
                host = host,
                labelFa = labelFa,
                latencyMs = null,
                reachable = false,
                error = "اتصال TCP برقرار نشد",
            )
        }
    }

    fun getNetworkSummary(context: Context): NetworkSummary {
        return com.example.model.CarrierDetector.detect(context).first
    }

    fun getInstalledSupercellApps(context: Context): List<SupercellAppInfo> {
        val pm = context.packageManager
        return PresetDnsServers.SUPERCELL_PACKAGES.map { (pkg, nameFa) ->
            val installed = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
            SupercellAppInfo(
                packageName = pkg,
                nameFa = nameFa,
                isInstalled = installed,
            )
        }
    }
}
