package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.model.ConnectionStatus
import com.example.model.DnsProtocol
import com.example.model.DnsQueryLog
import com.example.model.DnsServer
import com.example.model.QueryStatus
import com.example.model.RoutingScope
import com.example.network.DnsPacketCodec
import com.example.network.NetworkDiagnostics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.net.SocketFactory

data class VpnRuntimeSnapshot(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val connectedAtMs: Long? = null,
    val activeServerName: String? = null,
    val activePrimaryDns: String? = null,
    val activeProtocol: DnsProtocol = DnsProtocol.UDP,
    val activeScopeNotice: String? = null,
    val totalQueries: Long = 0L,
    val resolvedQueries: Long = 0L,
    val failedQueries: Long = 0L,
    val recentLogs: List<DnsQueryLog> = emptyList(),
    val lastError: String? = null,
    val failoverSignal: Long = 0L,
)

class ArenaDnsVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private var serviceScope: CoroutineScope? = null
    private val running = AtomicBoolean(false)
    private val writeLock = Any()
    private val logIdCounter = AtomicLong(0L)
    private val consecutiveFailures = AtomicLong(0L)

    private var currentPrimaryDns: String = "78.157.42.100"
    private var currentSecondaryDns: String = "78.157.42.101"
    private var currentDohUrl: String? = null
    private var currentServerName: String = "الکترو"
    private var currentProtocol: DnsProtocol = DnsProtocol.UDP
    private var currentAutoFailover: Boolean = true
    private var currentMtu: Int = 1400

    private val protectedDohClient: OkHttpClient by lazy {
        val dispatcher = okhttp3.Dispatcher().apply {
            maxRequests = 12
            maxRequestsPerHost = 6
        }
        OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectionPool(okhttp3.ConnectionPool(4, 2, TimeUnit.MINUTES))
            .socketFactory(ProtectedSocketFactory(this))
            .connectTimeout(3500, TimeUnit.MILLISECONDS)
            .readTimeout(3500, TimeUnit.MILLISECONDS)
            .writeTimeout(3500, TimeUnit.MILLISECONDS)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopVpnSession()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                currentServerName = intent.getStringExtra(EXTRA_SERVER_NAME) ?: "الکترو"
                currentPrimaryDns = intent.getStringExtra(EXTRA_PRIMARY_DNS) ?: "78.157.42.100"
                currentSecondaryDns = intent.getStringExtra(EXTRA_SECONDARY_DNS) ?: ""
                currentDohUrl = intent.getStringExtra(EXTRA_DOH_URL)?.takeIf { it.isNotBlank() }
                val protocolName = intent.getStringExtra(EXTRA_PROTOCOL) ?: DnsProtocol.UDP.name
                currentProtocol = runCatching { DnsProtocol.valueOf(protocolName) }.getOrDefault(DnsProtocol.UDP)
                currentAutoFailover = intent.getBooleanExtra(EXTRA_AUTO_FAILOVER, true)
                currentMtu = intent.getIntExtra(EXTRA_MTU, 1400).coerceIn(1280, 1500)
                val scopeName = intent.getStringExtra(EXTRA_SCOPE) ?: RoutingScope.ALL_APPS.name
                val routingScope = runCatching { RoutingScope.valueOf(scopeName) }.getOrDefault(RoutingScope.ALL_APPS)

                startForegroundSafe(buildNotification("در حال اتصال به $currentServerName..."))
                startVpnSession(routingScope)
                return START_STICKY
            }
            else -> return START_NOT_STICKY
        }
    }

    override fun onRevoke() {
        stopVpnSession()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopVpnSession()
        super.onDestroy()
    }

    private fun startVpnSession(requestedScope: RoutingScope) {
        stopVpnSession(stopSelfAfter = false)
        _runtimeState.update {
            VpnRuntimeSnapshot(
                status = ConnectionStatus.CONNECTING,
                activeServerName = currentServerName,
                activePrimaryDns = currentPrimaryDns,
                activeProtocol = currentProtocol,
            )
        }

        try {
            val builder = Builder()
                .setSession("omidnikro - $currentServerName")
                .setMtu(currentMtu)
                .addAddress(TUN_CLIENT_IP, 32)
                .addDnsServer(VIRTUAL_DNS_IP)
                .addRoute(VIRTUAL_DNS_IP, 32)
                .setBlocking(true)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                builder.setMetered(false)
            }

            var scopeNotice: String? = null
            if (requestedScope == RoutingScope.SUPERCELL_ONLY) {
                val installedSupercell = NetworkDiagnostics.getInstalledSupercellApps(this)
                    .filter { it.isInstalled }
                if (installedSupercell.isNotEmpty()) {
                    installedSupercell.forEach { app ->
                        runCatching { builder.addAllowedApplication(app.packageName) }
                    }
                    scopeNotice = "فقط ${installedSupercell.size} بازی سوپرسل"
                } else {
                    runCatching { builder.addDisallowedApplication(packageName) }
                    scopeNotice = "بازی سوپرسل یافت نشد؛ اعمال روی کل دستگاه"
                }
            } else {
                runCatching { builder.addDisallowedApplication(packageName) }
                scopeNotice = "کل دستگاه"
            }

            val pfd = builder.establish()
            if (pfd == null) {
                _runtimeState.update {
                    it.copy(
                        status = ConnectionStatus.ERROR,
                        lastError = "امکان ایجاد تونل DNS وجود ندارد. لطفاً مجوز VPN را بررسی کنید.",
                    )
                }
                stopForegroundSafe()
                stopSelf()
                return
            }

            vpnInterface = pfd
            running.set(true)
            consecutiveFailures.set(0L)

            val effectiveProtocol = if (currentProtocol == DnsProtocol.DOH && !currentDohUrl.isNullOrBlank()) {
                DnsProtocol.DOH
            } else {
                DnsProtocol.UDP
            }
            currentProtocol = effectiveProtocol

            _runtimeState.update {
                VpnRuntimeSnapshot(
                    status = ConnectionStatus.CONNECTED,
                    connectedAtMs = System.currentTimeMillis(),
                    activeServerName = currentServerName,
                    activePrimaryDns = currentPrimaryDns,
                    activeProtocol = effectiveProtocol,
                    activeScopeNotice = scopeNotice,
                )
            }

            val notificationText = "$currentServerName ($currentPrimaryDns) • ${effectiveProtocol.titleFa}"
            updateNotification(notificationText)

            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            serviceScope = scope
            scope.launch {
                runPacketLoop(pfd, scope)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to establish DNS VPN", e)
            _runtimeState.update {
                it.copy(
                    status = ConnectionStatus.ERROR,
                    lastError = "خطا در راه‌اندازی سرویس DNS: ${e.localizedMessage ?: "خطای ناشناخته"}",
                )
            }
            stopVpnSession(stopSelfAfter = true)
        }
    }

    private fun runPacketLoop(pfd: ParcelFileDescriptor, scope: CoroutineScope) {
        val input = FileInputStream(pfd.fileDescriptor)
        val output = FileOutputStream(pfd.fileDescriptor)
        val buffer = ByteArray(2048)

        while (running.get()) {
            val length = try {
                input.read(buffer)
            } catch (_: Exception) {
                break
            }
            if (length <= 0) continue

            val packetCopy = buffer.copyOf(length)
            val udpPacket = DnsPacketCodec.parseIpv4UdpPacket(packetCopy, length) ?: continue
            if (udpPacket.dstPort != 53) continue

            scope.launch {
                handleDnsQuery(udpPacket, output)
            }
        }
    }

    private fun handleDnsQuery(
        request: DnsPacketCodec.ParsedIpv4Udp,
        output: FileOutputStream,
    ) {
        val domain = DnsPacketCodec.extractQueryDomain(request.payload, request.payloadLength)
        val startNanos = System.nanoTime()

        var responseBytes: ByteArray? = null
        var usedServerLabel = currentPrimaryDns
        var queryStatus = QueryStatus.RESOLVED

        // Primary attempt: DoH if selected and available, else direct UDP
        if (currentProtocol == DnsProtocol.DOH && !currentDohUrl.isNullOrBlank()) {
            responseBytes = forwardViaDoh(currentDohUrl!!, request.payload)
            usedServerLabel = "DoH"
            if (responseBytes == null && currentAutoFailover) {
                responseBytes = forwardViaUdp(currentPrimaryDns, request.payload)
                usedServerLabel = currentPrimaryDns
                queryStatus = QueryStatus.FALLBACK
            }
        } else {
            responseBytes = forwardViaUdp(currentPrimaryDns, request.payload)
            usedServerLabel = currentPrimaryDns
            // Cross-protocol fallback: if carrier drops/blocks UDP-53, retry over encrypted DoH
            if (responseBytes == null && currentAutoFailover && !currentDohUrl.isNullOrBlank()) {
                responseBytes = forwardViaDoh(currentDohUrl!!, request.payload)
                usedServerLabel = "DoH"
                queryStatus = QueryStatus.FALLBACK
            }
        }

        // Secondary DNS failover (controlled by user setting)
        if (currentAutoFailover && responseBytes == null && currentSecondaryDns.isNotBlank()) {
            responseBytes = forwardViaUdp(currentSecondaryDns, request.payload)
            usedServerLabel = currentSecondaryDns
            queryStatus = QueryStatus.FALLBACK
        }

        val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)

        if (responseBytes != null && responseBytes.isNotEmpty()) {
            val parsed = DnsPacketCodec.parseDnsResponse(responseBytes)
            val firstIp = parsed.ipv4Answers.firstOrNull() ?: parsed.rcodeName
            val replyPacket = DnsPacketCodec.buildIpv4UdpResponse(request, responseBytes)
            synchronized(writeLock) {
                runCatching {
                    output.write(replyPacket)
                    output.flush()
                }
            }
            recordQuery(
                domain = domain,
                status = queryStatus,
                latencyMs = elapsedMs,
                resolvedIp = firstIp,
                usedServer = usedServerLabel,
            )
        } else {
            recordQuery(
                domain = domain,
                status = QueryStatus.FAILED,
                latencyMs = elapsedMs,
                resolvedIp = "بدون پاسخ",
                usedServer = usedServerLabel,
            )
        }
    }

    private fun forwardViaUdp(dnsServerIp: String, queryPayload: ByteArray): ByteArray? {
        return try {
            DatagramSocket().use { socket ->
                if (!protect(socket)) {
                    Log.w(TAG, "Failed to protect UDP socket for $dnsServerIp")
                }
                socket.soTimeout = 2200
                val address = InetAddress.getByName(dnsServerIp)
                socket.send(DatagramPacket(queryPayload, queryPayload.size, address, 53))
                val respBuffer = ByteArray(1500)
                val inPacket = DatagramPacket(respBuffer, respBuffer.size)
                socket.receive(inPacket)
                inPacket.data.copyOf(inPacket.length)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun forwardViaDoh(dohUrl: String, queryPayload: ByteArray): ByteArray? {
        return try {
            val request = Request.Builder()
                .url(dohUrl)
                .header("Accept", "application/dns-message")
                .post(queryPayload.toRequestBody(DNS_MESSAGE_MEDIA))
                .build()
            protectedDohClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body?.bytes() else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun recordQuery(
        domain: String,
        status: QueryStatus,
        latencyMs: Long,
        resolvedIp: String,
        usedServer: String,
    ) {
        val logEntry = DnsQueryLog(
            id = logIdCounter.incrementAndGet(),
            timestampMs = System.currentTimeMillis(),
            domain = domain,
            status = status,
            latencyMs = latencyMs,
            resolvedIp = resolvedIp,
            usedServer = usedServer,
        )
        val nextFailCount = if (status == QueryStatus.FAILED) {
            consecutiveFailures.incrementAndGet()
        } else {
            consecutiveFailures.set(0L)
            0L
        }
        val shouldTriggerFailover = currentAutoFailover && nextFailCount >= 3L
        if (shouldTriggerFailover) {
            consecutiveFailures.set(0L)
        }

        _runtimeState.update { state ->
            val updatedLogs = (listOf(logEntry) + state.recentLogs).take(MAX_RECENT_LOGS)
            state.copy(
                totalQueries = state.totalQueries + 1,
                resolvedQueries = state.resolvedQueries + if (status != QueryStatus.FAILED) 1 else 0,
                failedQueries = state.failedQueries + if (status == QueryStatus.FAILED) 1 else 0,
                recentLogs = updatedLogs,
                failoverSignal = if (shouldTriggerFailover) state.failoverSignal + 1L else state.failoverSignal,
            )
        }
    }

    private fun stopVpnSession(stopSelfAfter: Boolean = true) {
        running.set(false)
        serviceScope?.cancel()
        serviceScope = null
        runCatching { vpnInterface?.close() }
        vpnInterface = null

        if (stopSelfAfter) {
            _runtimeState.update {
                it.copy(
                    status = ConnectionStatus.DISCONNECTED,
                    connectedAtMs = null,
                    activeScopeNotice = null,
                )
            }
            stopForegroundSafe()
            stopSelf()
        }
    }

    private fun startForegroundSafe(notification: Notification) {
        ensureNotificationChannel()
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

    private fun stopForegroundSafe() {
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.vpn_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.vpn_notification_channel_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(contentText: String): Notification {
        ensureNotificationChannel()
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, ArenaDnsVpnService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.vpn_notification_title_connected))
            .setContentText(contentText)
            .setContentIntent(openPending)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.vpn_notification_action_disconnect),
                stopPending,
            )
            .build()
    }

    private fun updateNotification(contentText: String) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification(contentText))
    }

    private class ProtectedSocketFactory(private val vpnService: VpnService) : SocketFactory() {
        private val delegate: SocketFactory = getDefault()

        private fun protectAndReturn(socket: Socket): Socket {
            vpnService.protect(socket)
            return socket
        }

        override fun createSocket(): Socket = protectAndReturn(delegate.createSocket())
        override fun createSocket(host: String?, port: Int): Socket =
            protectAndReturn(delegate.createSocket(host, port))
        override fun createSocket(host: String?, port: Int, localHost: InetAddress?, localPort: Int): Socket =
            protectAndReturn(delegate.createSocket(host, port, localHost, localPort))
        override fun createSocket(host: InetAddress?, port: Int): Socket =
            protectAndReturn(delegate.createSocket(host, port))
        override fun createSocket(address: InetAddress?, port: Int, localAddress: InetAddress?, localPort: Int): Socket =
            protectAndReturn(delegate.createSocket(address, port, localAddress, localPort))
    }

    companion object {
        private const val TAG = "ArenaDnsVpnService"
        private const val CHANNEL_ID = "arena_guard_vpn_channel"
        private const val NOTIFICATION_ID = 1042
        private const val TUN_CLIENT_IP = "10.233.233.1"
        private const val VIRTUAL_DNS_IP = "10.233.233.2"
        private const val MAX_RECENT_LOGS = 25
        private val DNS_MESSAGE_MEDIA = "application/dns-message".toMediaType()

        const val ACTION_START = "com.example.vpn.ACTION_START"
        const val ACTION_STOP = "com.example.vpn.ACTION_STOP"
        const val EXTRA_SERVER_NAME = "extra_server_name"
        const val EXTRA_PRIMARY_DNS = "extra_primary_dns"
        const val EXTRA_SECONDARY_DNS = "extra_secondary_dns"
        const val EXTRA_DOH_URL = "extra_doh_url"
        const val EXTRA_PROTOCOL = "extra_protocol"
        const val EXTRA_SCOPE = "extra_scope"
        const val EXTRA_AUTO_FAILOVER = "extra_auto_failover"
        const val EXTRA_MTU = "extra_mtu"

        private val _runtimeState = MutableStateFlow(VpnRuntimeSnapshot())
        val runtimeState: StateFlow<VpnRuntimeSnapshot> = _runtimeState.asStateFlow()

        fun start(
            context: Context,
            server: DnsServer,
            protocol: DnsProtocol,
            scope: RoutingScope,
            autoFailover: Boolean = true,
            mtu: Int = 1400,
        ) {
            val intent = Intent(context, ArenaDnsVpnService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SERVER_NAME, server.nameFa)
                putExtra(EXTRA_PRIMARY_DNS, server.primaryDns)
                putExtra(EXTRA_SECONDARY_DNS, server.secondaryDns)
                putExtra(EXTRA_DOH_URL, server.dohUrl ?: "")
                putExtra(EXTRA_PROTOCOL, protocol.name)
                putExtra(EXTRA_SCOPE, scope.name)
                putExtra(EXTRA_AUTO_FAILOVER, autoFailover)
                putExtra(EXTRA_MTU, mtu)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, ArenaDnsVpnService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
