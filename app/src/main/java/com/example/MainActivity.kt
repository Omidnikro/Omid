package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.ConnectionStatus
import com.example.ui.AppTab
import com.example.ui.ArenaGuardViewModel
import com.example.ui.components.VpnDisclosureDialog
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.games.GamesHubScreen
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaGuardTheme
import com.example.ui.theme.ArenaIcons
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceDark

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(SurfaceDark.toArgb()),
        )
        setContent {
            ArenaGuardTheme {
                ArenaGuardApp()
            }
        }
    }
}

@Composable
private fun ArenaGuardApp(vm: ArenaGuardViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            vm.startVpnConnection()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            vm.startVpnConnection()
        }
    }

    fun proceedWithVpnStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            vm.startVpnConnection()
        }
    }

    fun handleToggleConnection() {
        if (state.vpn.status == ConnectionStatus.CONNECTED || state.vpn.status == ConnectionStatus.CONNECTING) {
            vm.stopVpnConnection()
        } else if (!state.settings.vpnDisclosureAccepted) {
            vm.showDisclosureDialog(true)
        } else {
            proceedWithVpnStart()
        }
    }

    LaunchedEffect(state.pendingAutoConnectToken) {
        if (state.pendingAutoConnectToken > 0L) {
            vm.consumePendingAutoConnect()
            if (!state.settings.vpnDisclosureAccepted) {
                vm.showDisclosureDialog(true)
            } else {
                proceedWithVpnStart()
            }
        }
    }

    LaunchedEffect(state.statusBannerMessage) {
        val msg = state.statusBannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.dismissBanner()
    }

    BackHandler(enabled = state.showDiagnostics || state.currentTab != AppTab.HOME) {
        if (state.showDiagnostics) {
            vm.setShowDiagnostics(false)
        } else {
            vm.selectTab(AppTab.HOME)
        }
    }

    fun handleOpenTelegram() {
        if (!com.example.ui.components.openTelegramAccount(context)) {
            vm.notifyMessage("تلگرام یا مرورگر برای باز کردن @omidnikro یافت نشد")
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        val isExpanded = maxWidth >= 600.dp

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                NavigationRail(
                    containerColor = SurfaceDark,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = !state.showDiagnostics && state.currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { vm.selectTab(tab) },
                            icon = { TabIcon(tab, selected) },
                            label = { Text(tab.titleFa, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ArenaEmerald,
                                selectedTextColor = ArenaEmerald,
                                indicatorColor = ArenaEmerald.copy(alpha = 0.16f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
                        )
                    }
                }
                Scaffold(
                    containerColor = ObsidianBg,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier.weight(1f),
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(modifier = Modifier.widthIn(max = 720.dp)) {
                            TabContent(
                                state = state,
                                vm = vm,
                                onToggleConnection = ::handleToggleConnection,
                                onSmartAutoConnect = vm::runSmartAutoConnect,
                                onOpenTelegram = ::handleOpenTelegram,
                                onSelectRankedServer = { server ->
                                    vm.selectServer(server)
                                    if (!state.settings.vpnDisclosureAccepted) {
                                        vm.showDisclosureDialog(true)
                                    } else {
                                        proceedWithVpnStart()
                                    }
                                },
                            )
                        }
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = ObsidianBg,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!state.showDiagnostics) {
                        NavigationBar(
                            containerColor = SurfaceDark,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = state.currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { vm.selectTab(tab) },
                                    icon = { TabIcon(tab, selected) },
                                    label = {
                                        Text(
                                            text = tab.titleFa,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ArenaEmerald,
                                        selectedTextColor = ArenaEmerald,
                                        indicatorColor = ArenaEmerald.copy(alpha = 0.16f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_bar_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    TabContent(
                        state = state,
                        vm = vm,
                        onToggleConnection = ::handleToggleConnection,
                        onSmartAutoConnect = vm::runSmartAutoConnect,
                        onOpenTelegram = ::handleOpenTelegram,
                        onSelectRankedServer = { server ->
                            vm.selectServer(server)
                            if (!state.settings.vpnDisclosureAccepted) {
                                vm.showDisclosureDialog(true)
                            } else {
                                proceedWithVpnStart()
                            }
                        },
                    )
                }
            }
        }
    }

    if (state.showDisclosureDialog) {
        VpnDisclosureDialog(
            onAccept = {
                vm.acceptDisclosure()
                proceedWithVpnStart()
            },
            onDismiss = { vm.showDisclosureDialog(false) },
        )
    }
}

@Composable
private fun TabContent(
    state: com.example.ui.ArenaUiState,
    vm: ArenaGuardViewModel,
    onToggleConnection: () -> Unit,
    onSmartAutoConnect: () -> Unit,
    onOpenTelegram: () -> Unit,
    onSelectRankedServer: (com.example.model.DnsServer) -> Unit,
) {
    if (state.showDiagnostics) {
        DiagnosticsScreen(
            state = state,
            onDomainChange = vm::updateDiagnosticDomain,
            onRunDnsTest = vm::runDnsDiagnostic,
            onRunTcpCheck = vm::runTcpHealthChecks,
            onBack = { vm.setShowDiagnostics(false) },
        )
        return
    }

    when (state.currentTab) {
        AppTab.HOME -> HomeScreen(
            state = state,
            onToggleConnection = onToggleConnection,
            onSmartAutoConnect = onSmartAutoConnect,
            onSelectRankedServer = onSelectRankedServer,
            onLaunchClashRoyale = { vm.launchClashRoyale() },
            onOpenServersTab = { vm.selectTab(AppTab.SERVERS) },
            onOpenDiagnostics = { vm.setShowDiagnostics(true) },
            onOpenTelegram = onOpenTelegram,
        )
        AppTab.SERVERS -> ServersScreen(
            state = state,
            onSelectCategory = vm::selectCategory,
            onSelectServer = vm::selectServer,
            onPingServer = vm::pingSingleServer,
            onPingAll = { vm.pingAllServers(autoSelectBest = false) },
            onSaveCustomServer = vm::saveCustomServer,
            onDeleteCustomServer = vm::deleteCustomServer,
        )
        AppTab.GAMES -> GamesHubScreen()
        AppTab.SETTINGS -> SettingsScreen(
            state = state,
            onSelectProtocol = vm::setProtocol,
            onSelectScope = vm::setRoutingScope,
            onSelectCarrier = vm::setManualCarrier,
            onSmartTargetModeChange = vm::setSmartTargetMode,
            onToggleAutoReconnect = vm::setAutoReconnect,
            onOpenTelegram = onOpenTelegram,
        )
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean) {
    val icon = when (tab) {
        AppTab.HOME -> if (selected) ArenaIcons.Shield else ArenaIcons.ShieldOutlined
        AppTab.SERVERS -> if (selected) ArenaIcons.Dns else ArenaIcons.DnsOutlined
        AppTab.GAMES -> ArenaIcons.Gamepad
        AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
    }
    Icon(imageVector = icon, contentDescription = tab.titleFa)
}
