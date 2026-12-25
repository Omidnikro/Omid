package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferencesRepository
import com.example.data.StoredSettings
import com.example.model.CarrierDetector
import com.example.model.CarrierProfile
import com.example.model.ConnectionStatus
import com.example.model.DiagnosticResult
import com.example.model.DnsCategory
import com.example.model.DnsProtocol
import com.example.model.DnsServer
import com.example.model.NetworkSummary
import com.example.model.PresetDnsServers
import com.example.model.RoutingScope
import com.example.model.SmartTargetMode
import com.example.model.SupercellAppInfo
import com.example.model.TcpCheckResult
import com.example.network.NetworkDiagnostics
import com.example.network.SmartConnectEngine
import com.example.network.SmartConnectPhase
import com.example.network.SmartConnectState
import com.example.vpn.ArenaDnsVpnService
import com.example.vpn.VpnRuntimeSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppTab(val titleFa: String) {
    HOME("اتصال"),
    SERVERS("سرورها"),
    GAMES("بازی‌ها"),
    SETTINGS("تنظیمات"),
}

data class ArenaUiState(
    val currentTab: AppTab = AppTab.HOME,
    val showDiagnostics: Boolean = false,
    val settings: StoredSettings = StoredSettings(),
    val servers: List<DnsServer> = PresetDnsServers.DEFAULT_SERVERS,
    val selectedCategory: DnsCategory = DnsCategory.ALL,
    val vpn: VpnRuntimeSnapshot = VpnRuntimeSnapshot(),
    val elapsedSeconds: Long = 0L,
    val isBatchPinging: Boolean = false,
    val isSmartFinding: Boolean = false,
    val networkSummary: NetworkSummary = NetworkSummary(true, "در حال بررسی...", false),
    val supercellApps: List<SupercellAppInfo> = emptyList(),
    val clashRoyaleInstalled: Boolean = false,
    val diagnosticDomain: String = "clashroyale.com",
    val isRunningDiagnostic: Boolean = false,
    val diagnosticResults: List<DiagnosticResult> = emptyList(),
    val tcpChecks: List<TcpCheckResult> = emptyList(),
    val isCheckingTcp: Boolean = false,
    val statusBannerMessage: String? = null,
    val showDisclosureDialog: Boolean = false,
    val smartConnect: SmartConnectState = SmartConnectState(),
    val smartTargetMode: SmartTargetMode = SmartTargetMode.ALL_SANCTIONED,
    val detectedCarrier: CarrierProfile = CarrierProfile.OTHER_CELLULAR,
    val carrierProfile: CarrierProfile = CarrierProfile.OTHER_CELLULAR,
    val pendingAutoConnectToken: Long = 0L,
) {
    val selectedServer: DnsServer
        get() = servers.firstOrNull { it.id == settings.selectedServerId }
            ?: servers.firstOrNull()
            ?: PresetDnsServers.DEFAULT_SERVERS.first()

    val filteredServers: List<DnsServer>
        get() = when (selectedCategory) {
            DnsCategory.ALL -> servers
            DnsCategory.CUSTOM -> servers.filter { it.isCustom }
            else -> servers.filter { it.category == selectedCategory }
        }
}

class ArenaGuardViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = AppPreferencesRepository(application)
    private val pingCache = mutableMapOf<String, Long?>()
    private val failedPingIds = mutableSetOf<String>()
    private val pingingIds = mutableSetOf<String>()
    private var smartConnectJob: Job? = null
    private var lastFailoverSignalSeen: Long = 0L
    private val connectivityManager: ConnectivityManager? =
        application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refreshNetworkSummary()
        }
        override fun onLost(network: Network) {
            refreshNetworkSummary()
        }
        override fun onCapabilitiesChanged(network: Network, caps: android.net.NetworkCapabilities) {
            refreshNetworkSummary()
        }
    }

    private val _uiState = MutableStateFlow(ArenaUiState())
    val uiState: StateFlow<ArenaUiState> = _uiState.asStateFlow()

    init {
        refreshEnvironmentInfo()
        runCatching {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        }

        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { stored ->
                val mergedServers = mergeServersWithPingState(stored.customServers)
                val overrideCarrier = stored.manualCarrierName?.let { name ->
                    runCatching { CarrierProfile.valueOf(name) }.getOrNull()
                }
                _uiState.update { state ->
                    state.copy(
                        settings = stored,
                        servers = mergedServers,
                        carrierProfile = overrideCarrier ?: state.detectedCarrier,
                    )
                }
            }
        }

        viewModelScope.launch {
            ArenaDnsVpnService.runtimeState.collect { snapshot ->
                _uiState.update { it.copy(vpn = snapshot) }
                refreshNetworkSummary()
                if (snapshot.failoverSignal > lastFailoverSignalSeen &&
                    snapshot.status == ConnectionStatus.CONNECTED &&
                    _uiState.value.settings.autoReconnect
                ) {
                    lastFailoverSignalSeen = snapshot.failoverSignal
                    rotateToNextBestServer()
                }
            }
        }

        viewModelScope.launch {
            while (true) {
                val connectedAt = _uiState.value.vpn.connectedAtMs
                val status = _uiState.value.vpn.status
                val elapsed = if (status == ConnectionStatus.CONNECTED && connectedAt != null) {
                    ((System.currentTimeMillis() - connectedAt) / 1000L).coerceAtLeast(0L)
                } else {
                    0L
                }
                _uiState.update { it.copy(elapsedSeconds = elapsed) }
                delay(1000L)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab, showDiagnostics = false) }
        if (tab == AppTab.HOME) {
            refreshEnvironmentInfo()
        }
    }

    fun setShowDiagnostics(show: Boolean) {
        _uiState.update { it.copy(showDiagnostics = show) }
        if (show) {
            refreshEnvironmentInfo()
        }
    }

    fun notifyMessage(message: String) {
        showBanner(message)
    }

    fun selectCategory(category: DnsCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectServer(server: DnsServer) {
        viewModelScope.launch {
            prefsRepo.setSelectedServer(server.id)
            if (_uiState.value.vpn.status == ConnectionStatus.CONNECTED) {
                ArenaDnsVpnService.start(
                    context = getApplication(),
                    server = server,
                    protocol = _uiState.value.settings.protocol,
                    scope = _uiState.value.settings.routingScope,
                    autoFailover = _uiState.value.settings.autoReconnect,
                    mtu = _uiState.value.carrierProfile.recommendedMtu,
                )
                showBanner("سرور فعال به ${server.nameFa} تغییر یافت")
            }
        }
    }

    fun setProtocol(protocol: DnsProtocol) {
        viewModelScope.launch {
            prefsRepo.setProtocol(protocol)
            if (_uiState.value.vpn.status == ConnectionStatus.CONNECTED) {
                val server = _uiState.value.selectedServer
                if (protocol == DnsProtocol.DOH && server.dohUrl.isNullOrBlank()) {
                    showBanner("این سرور از DoH پشتیبانی نمی‌کند؛ موقتاً روی UDP اجرا می‌شود")
                }
                ArenaDnsVpnService.start(
                    context = getApplication(),
                    server = server,
                    protocol = protocol,
                    scope = _uiState.value.settings.routingScope,
                    autoFailover = _uiState.value.settings.autoReconnect,
                    mtu = _uiState.value.carrierProfile.recommendedMtu,
                )
            }
        }
    }

    fun setRoutingScope(scope: RoutingScope) {
        viewModelScope.launch {
            prefsRepo.setRoutingScope(scope)
            if (_uiState.value.vpn.status == ConnectionStatus.CONNECTED) {
                ArenaDnsVpnService.start(
                    context = getApplication(),
                    server = _uiState.value.selectedServer,
                    protocol = _uiState.value.settings.protocol,
                    scope = scope,
                    autoFailover = _uiState.value.settings.autoReconnect,
                    mtu = _uiState.value.carrierProfile.recommendedMtu,
                )
            }
        }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAutoReconnect(enabled)
            if (_uiState.value.vpn.status == ConnectionStatus.CONNECTED) {
                ArenaDnsVpnService.start(
                    context = getApplication(),
                    server = _uiState.value.selectedServer,
                    protocol = _uiState.value.settings.protocol,
                    scope = _uiState.value.settings.routingScope,
                    autoFailover = enabled,
                    mtu = _uiState.value.carrierProfile.recommendedMtu,
                )
            }
        }
    }

    fun setManualCarrier(profile: CarrierProfile?) {
        viewModelScope.launch {
            prefsRepo.setManualCarrierName(profile?.name)
            val effective = profile ?: _uiState.value.detectedCarrier
            _uiState.update { it.copy(carrierProfile = effective) }
            showBanner(
                if (profile == null) "تشخیص اپراتور روی حالت خودکار (${effective.titleFa}) قرار گرفت"
                else "تنظیمات اپراتور روی ${profile.titleFa} (MTU ${profile.recommendedMtu}) فعال شد"
            )
            if (_uiState.value.vpn.status == ConnectionStatus.CONNECTED) {
                ArenaDnsVpnService.start(
                    context = getApplication(),
                    server = _uiState.value.selectedServer,
                    protocol = _uiState.value.settings.protocol,
                    scope = _uiState.value.settings.routingScope,
                    autoFailover = _uiState.value.settings.autoReconnect,
                    mtu = effective.recommendedMtu,
                )
            }
        }
    }

    fun showDisclosureDialog(show: Boolean) {
        _uiState.update { it.copy(showDisclosureDialog = show) }
    }

    fun acceptDisclosure() {
        viewModelScope.launch {
            prefsRepo.setVpnDisclosureAccepted(true)
            _uiState.update { it.copy(showDisclosureDialog = false) }
        }
    }

    fun startVpnConnection() {
        val state = _uiState.value
        ArenaDnsVpnService.start(
            context = getApplication(),
            server = state.selectedServer,
            protocol = state.settings.protocol,
            scope = state.settings.routingScope,
            autoFailover = state.settings.autoReconnect,
            mtu = state.carrierProfile.recommendedMtu,
        )
    }

    fun stopVpnConnection() {
        ArenaDnsVpnService.stop(getApplication())
    }

    fun saveCustomServer(
        existingId: String?,
        nameFa: String,
        primaryDns: String,
        secondaryDns: String,
        dohUrl: String,
    ) {
        val server = DnsServer(
            id = existingId ?: "custom_${UUID.randomUUID().toString().take(8)}",
            nameFa = nameFa.trim(),
            subtitle = "Custom DNS",
            primaryDns = primaryDns.trim(),
            secondaryDns = secondaryDns.trim(),
            dohUrl = dohUrl.trim().ifBlank { null },
            category = DnsCategory.CUSTOM,
            isCustom = true,
            badgeFa = "سرور دلخواه",
        )
        viewModelScope.launch {
            prefsRepo.saveCustomServer(server)
            prefsRepo.setSelectedServer(server.id)
            showBanner("سرور «${server.nameFa}» ذخیره و انتخاب شد")
            pingSingleServer(server)
        }
    }

    fun deleteCustomServer(server: DnsServer) {
        viewModelScope.launch {
            pingCache.remove(server.id)
            failedPingIds.remove(server.id)
            prefsRepo.deleteCustomServer(server.id)
            showBanner("سرور «${server.nameFa}» حذف شد")
        }
    }

    fun pingSingleServer(server: DnsServer) {
        viewModelScope.launch {
            pingingIds.add(server.id)
            emitServersUpdate()
            val ms = NetworkDiagnostics.pingDnsServer(server)
            pingingIds.remove(server.id)
            if (ms != null) {
                pingCache[server.id] = ms
                failedPingIds.remove(server.id)
            } else {
                pingCache.remove(server.id)
                failedPingIds.add(server.id)
            }
            emitServersUpdate()
        }
    }

    fun pingAllServers(autoSelectBest: Boolean = false) {
        if (_uiState.value.isBatchPinging) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBatchPinging = true,
                    isSmartFinding = autoSelectBest,
                )
            }
            val list = _uiState.value.servers
            list.forEach { pingingIds.add(it.id) }
            emitServersUpdate()

            val results = list.map { server ->
                async {
                    val ms = NetworkDiagnostics.pingDnsServer(server)
                    pingingIds.remove(server.id)
                    if (ms != null) {
                        pingCache[server.id] = ms
                        failedPingIds.remove(server.id)
                    } else {
                        pingCache.remove(server.id)
                        failedPingIds.add(server.id)
                    }
                    emitServersUpdate()
                    server to ms
                }
            }.awaitAll()

            if (autoSelectBest) {
                val bestAntiSanction = results
                    .filter { (s, ms) -> ms != null && (s.category == DnsCategory.GAMING || s.category == DnsCategory.ANTI_SANCTION) }
                    .minByOrNull { it.second!! }
                val fallbackBest = results
                    .filter { it.second != null }
                    .minByOrNull { it.second!! }
                val winner = bestAntiSanction ?: fallbackBest
                if (winner != null) {
                    val (bestServer, bestMs) = winner
                    prefsRepo.setSelectedServer(bestServer.id)
                    showBanner("بهترین سرور: ${bestServer.nameFa} ($bestMs ms)")
                    if (_uiState.value.vpn.status == ConnectionStatus.CONNECTED) {
                        ArenaDnsVpnService.start(
                            context = getApplication(),
                            server = bestServer,
                            protocol = _uiState.value.settings.protocol,
                            scope = _uiState.value.settings.routingScope,
                            autoFailover = _uiState.value.settings.autoReconnect,
                            mtu = _uiState.value.carrierProfile.recommendedMtu,
                        )
                    }
                } else {
                    showBanner("پاسخی از سرورهای DNS دریافت نشد؛ اتصال اینترنت را بررسی کنید")
                }
            }

            _uiState.update {
                it.copy(
                    isBatchPinging = false,
                    isSmartFinding = false,
                )
            }
        }
    }

    fun setSmartTargetMode(mode: SmartTargetMode) {
        _uiState.update { it.copy(smartTargetMode = mode) }
    }

    /**
     * Multi-stage Smart Auto-Connect: scans & ranks all anti-sanction DNS/DoH servers
     * for either all sanctioned apps or Clash Royale gaming, selects the winner, and emits auto-connect trigger.
     */
    fun runSmartAutoConnect() {
        if (_uiState.value.smartConnect.phase == SmartConnectPhase.SCANNING) return
        smartConnectJob?.cancel()
        smartConnectJob = viewModelScope.launch {
            val allServers = _uiState.value.servers
            val preferredProtocol = _uiState.value.settings.protocol
            val targetMode = _uiState.value.smartTargetMode

            SmartConnectEngine.scanAndRank(
                servers = allServers,
                preferredProtocol = preferredProtocol,
                targetMode = targetMode,
                carrierProfile = _uiState.value.carrierProfile,
            ).collect { progress ->
                // Sync ping badges from ranked candidates so Servers tab stays fresh
                progress.rankedCandidates.forEach { c ->
                    pingCache[c.server.id] = c.latencyMs
                    failedPingIds.remove(c.server.id)
                }
                _uiState.update { state ->
                    state.copy(
                        smartConnect = progress,
                        isSmartFinding = progress.phase == SmartConnectPhase.SCANNING,
                        servers = mergeServersWithPingState(state.settings.customServers),
                    )
                }

                if (progress.phase == SmartConnectPhase.SELECTING && progress.bestCandidate != null) {
                    val winner = progress.bestCandidate
                    prefsRepo.setSelectedServer(winner.server.id)
                    _uiState.update { state ->
                        state.copy(
                            smartConnect = progress.copy(
                                phase = SmartConnectPhase.CONNECTED,
                                statusMessageFa = "متصل شد به بهترین سرور: ${winner.server.nameFa} (${winner.latencyMs} ms)",
                            ),
                            isSmartFinding = false,
                            pendingAutoConnectToken = state.pendingAutoConnectToken + 1L,
                        )
                    }
                    showBanner("اتصال هوشمند به ${winner.server.nameFa} (${winner.latencyMs} ms)")
                }
            }
        }
    }

    fun consumePendingAutoConnect() {
        _uiState.update { it.copy(pendingAutoConnectToken = 0L) }
    }

    private fun rotateToNextBestServer() {
        val currentId = _uiState.value.settings.selectedServerId
        val ranked = _uiState.value.smartConnect.rankedCandidates
        val nextServer = ranked.firstOrNull { it.server.id != currentId }?.server
            ?: _uiState.value.servers
                .filter { it.id != currentId && !it.pingFailed && (it.category == DnsCategory.GAMING || it.category == DnsCategory.ANTI_SANCTION) }
                .minByOrNull { it.pingMs ?: Long.MAX_VALUE }
            ?: return

        viewModelScope.launch {
            prefsRepo.setSelectedServer(nextServer.id)
            ArenaDnsVpnService.start(
                context = getApplication(),
                server = nextServer,
                protocol = _uiState.value.settings.protocol,
                scope = _uiState.value.settings.routingScope,
                autoFailover = _uiState.value.settings.autoReconnect,
                mtu = _uiState.value.carrierProfile.recommendedMtu,
            )
            showBanner("سوییچ هوشمند خودکار به ${nextServer.nameFa} انجام شد")
        }
    }

    fun updateDiagnosticDomain(domain: String) {
        _uiState.update { it.copy(diagnosticDomain = domain) }
    }

    fun runDnsDiagnostic(domainOverride: String? = null) {
        val domain = (domainOverride ?: _uiState.value.diagnosticDomain).trim().ifBlank { "clashroyale.com" }
        _uiState.update {
            it.copy(
                diagnosticDomain = domain,
                isRunningDiagnostic = true,
            )
        }
        viewModelScope.launch {
            val selected = _uiState.value.selectedServer
            val comparisonServers = buildList {
                add(selected)
                _uiState.value.servers
                    .filter { it.id != selected.id && (it.id == "electro" || it.id == "shecan" || it.id == "radar" || it.id == "cloudflare") }
                    .take(3)
                    .forEach { add(it) }
            }.distinctBy { it.id }

            val protocol = _uiState.value.settings.protocol
            val results = comparisonServers.map { server ->
                async {
                    NetworkDiagnostics.queryDns(
                        server = server,
                        domain = domain,
                        protocol = if (protocol == DnsProtocol.DOH && !server.dohUrl.isNullOrBlank()) DnsProtocol.DOH else DnsProtocol.UDP,
                    )
                }
            }.awaitAll()

            _uiState.update {
                it.copy(
                    isRunningDiagnostic = false,
                    diagnosticResults = results,
                )
            }
        }
    }

    fun runTcpHealthChecks() {
        if (_uiState.value.isCheckingTcp) return
        _uiState.update { it.copy(isCheckingTcp = true) }
        viewModelScope.launch {
            val targets = listOf(
                "clashroyale.com" to "کلش رویال (تحریمی)",
                "supercell.com" to "درگاه سوپرسل (تحریمی)",
                "github.com" to "گیت‌هاب (تحریمی)",
                "telegram.org" to "تلگرام (نیازمند تونل)",
                "instagram.com" to "اینستاگرام (نیازمند تونل)",
                "youtube.com" to "یوتیوب (نیازمند تونل)",
            )
            val checks = targets.map { (host, label) ->
                async { NetworkDiagnostics.checkTcpEndpoint(host, label) }
            }.awaitAll()
            _uiState.update {
                it.copy(
                    isCheckingTcp = false,
                    tcpChecks = checks,
                )
            }
        }
    }

    fun launchClashRoyale(): Boolean {
        val app = getApplication<Application>()
        val launchIntent = app.packageManager.getLaunchIntentForPackage("com.supercell.clashroyale")
        return if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(launchIntent)
            true
        } else {
            showBanner("بازی کلش رویال روی این دستگاه نصب نیست")
            false
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun refreshEnvironmentInfo() {
        val apps = NetworkDiagnostics.getInstalledSupercellApps(getApplication())
        val crInstalled = apps.any { it.packageName == "com.supercell.clashroyale" && it.isInstalled }
        val (summary, carrier) = CarrierDetector.detect(getApplication())
        val overrideCarrier = _uiState.value.settings.manualCarrierName?.let { name ->
            runCatching { CarrierProfile.valueOf(name) }.getOrNull()
        }
        _uiState.update {
            it.copy(
                networkSummary = summary,
                detectedCarrier = carrier,
                carrierProfile = overrideCarrier ?: carrier,
                supercellApps = apps,
                clashRoyaleInstalled = crInstalled,
            )
        }
    }

    private fun refreshNetworkSummary() {
        val (summary, carrier) = CarrierDetector.detect(getApplication())
        val overrideCarrier = _uiState.value.settings.manualCarrierName?.let { name ->
            runCatching { CarrierProfile.valueOf(name) }.getOrNull()
        }
        _uiState.update {
            it.copy(
                networkSummary = summary,
                detectedCarrier = carrier,
                carrierProfile = overrideCarrier ?: carrier,
            )
        }
    }

    override fun onCleared() {
        runCatching {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        }
        super.onCleared()
    }

    private fun mergeServersWithPingState(customServers: List<DnsServer>): List<DnsServer> {
        return (PresetDnsServers.DEFAULT_SERVERS + customServers).map { server ->
            server.copy(
                pingMs = pingCache[server.id],
                isPinging = pingingIds.contains(server.id),
                pingFailed = failedPingIds.contains(server.id),
            )
        }
    }

    private fun emitServersUpdate() {
        val custom = _uiState.value.settings.customServers
        _uiState.update { it.copy(servers = mergeServersWithPingState(custom)) }
    }

    private fun showBanner(message: String) {
        _uiState.update { it.copy(statusBannerMessage = message) }
    }
}
