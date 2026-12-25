package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CarrierProfile
import com.example.model.ConnectionStatus
import com.example.model.DnsServer
import com.example.model.SmartTargetMode
import com.example.network.SmartConnectPhase
import com.example.network.SmartConnectState
import com.example.ui.ArenaUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.LtrMonoText
import com.example.ui.components.PingBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDuration
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaIcons
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalGold

@Composable
fun HomeScreen(
    state: ArenaUiState,
    onToggleConnection: () -> Unit,
    onSmartTargetModeChange: (SmartTargetMode) -> Unit,
    onSelectCarrier: (CarrierProfile?) -> Unit,
    onSmartAutoConnect: () -> Unit,
    onSelectRankedServer: (DnsServer) -> Unit,
    onLaunchClashRoyale: () -> Unit,
    onOpenServersTab: () -> Unit,
    onOpenDiagnosticsTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isConnected = state.vpn.status == ConnectionStatus.CONNECTED
    val isConnecting = state.vpn.status == ConnectionStatus.CONNECTING
    val isError = state.vpn.status == ConnectionStatus.ERROR

    val heroPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_backdrop_1798176767238)
    } else {
        null
    }
    val logoPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.arenaguard_icon_src_1798176765930)
    } else {
        null
    }

    Box(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        // Subtle atmospheric hero arena backdrop pinned at top
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .align(Alignment.TopCenter),
        ) {
            AsyncImage(
                model = R.drawable.img_hero_backdrop_1798176767238,
                contentDescription = null,
                placeholder = heroPainter,
                error = heroPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (isConnected) 0.58f else 0.38f),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.35f),
                                ObsidianBg.copy(alpha = 0.72f),
                                ObsidianBg,
                            )
                        )
                    ),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Brand Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AsyncImage(
                            model = R.drawable.arenaguard_icon_src_1798176765930,
                            contentDescription = "لوگوی omidnikro",
                            placeholder = logoPainter,
                            error = logoPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp)),
                        )
                        Column {
                            Text(
                                text = "omidnikro",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "ضد تحریم هوشمند • همه برنامه‌ها و کلش رویال",
                                style = MaterialTheme.typography.bodySmall,
                                color = RoyalGold,
                            )
                        }
                    }

                    StatusPill(
                        text = state.networkSummary.transportLabelFa,
                        accentColor = if (state.networkSummary.isOnline) ElectricCyan else DangerCoral,
                    )
                }
            }

            // Hero Animated Power Button Centerpiece
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PowerShieldButton(
                        status = state.vpn.status,
                        onClick = onToggleConnection,
                        modifier = Modifier.testTag("power_connect_button"),
                    )

                    Spacer(Modifier.height(14.dp))

                    val statusLabel = when (state.vpn.status) {
                        ConnectionStatus.CONNECTED -> "محافظت فعال • بدون اخطار نت"
                        ConnectionStatus.CONNECTING -> "در حال برقراری تونل محلی DNS..."
                        ConnectionStatus.DISCONNECTING -> "در حال قطع اتصال..."
                        ConnectionStatus.ERROR -> "خطا در برقراری اتصال"
                        ConnectionStatus.DISCONNECTED -> "آماده اتصال"
                    }
                    val statusColor = when {
                        isConnected -> ArenaEmerald
                        isConnecting -> RoyalGold
                        isError -> DangerCoral
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(6.dp))

                    if (isConnected) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LtrMonoText(
                                text = formatDuration(state.elapsedSeconds),
                                color = ArenaEmerald,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "•",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = state.vpn.activeProtocol.titleFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalGold,
                            )
                        }
                        if (!state.vpn.activeScopeNotice.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "محدوده فعال: ${state.vpn.activeScopeNotice}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Text(
                            text = "برای تغییر DNS بدون افت سرعت بازی، دکمه را لمس کنید",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Error notice if VPN failed
            if (isError && !state.vpn.lastError.isNullOrBlank()) {
                item {
                    GlassCard(
                        borderColor = DangerCoral.copy(alpha = 0.5f),
                        backgroundColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = ArenaIcons.Error,
                                contentDescription = "خطا",
                                tint = DangerCoral,
                            )
                            Text(
                                text = state.vpn.lastError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Smart Target Mode selector (All Sanctioned Apps vs Clash Royale)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SmartTargetMode.entries.forEach { mode ->
                            val selected = state.smartTargetMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSmartTargetModeChange(mode) },
                                label = {
                                    Text(
                                        text = mode.titleFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ArenaEmerald.copy(alpha = 0.18f),
                                    selectedLabelColor = ArenaEmerald,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    selectedBorderColor = ArenaEmerald.copy(alpha = 0.55f),
                                    borderColor = MaterialTheme.colorScheme.outline,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("smart_mode_${mode.name.lowercase()}"),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = state.carrierProfile.tipFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val carrierOptions: List<Pair<CarrierProfile?, String>> = listOf(
                                null to "خودکار",
                                CarrierProfile.IRANCELL to "ایرانسل",
                                CarrierProfile.RIGHTEL to "رایتل",
                                CarrierProfile.HAMRAH_AVAL to "همراه اول",
                                CarrierProfile.WIFI_FIXED to "ثابت",
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(carrierOptions) { (profile, label) ->
                                    val isSelected = if (profile == null) {
                                        state.settings.manualCarrierName == null
                                    } else {
                                        state.settings.manualCarrierName == profile.name
                                    }
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { onSelectCarrier(profile) },
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                            selectedLabelColor = ElectricCyan,
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("carrier_chip_${profile?.name?.lowercase() ?: "auto"}"),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Smart Actions Row: Smart Auto-Connect + Launch Clash Royale
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = onSmartAutoConnect,
                        enabled = state.smartConnect.phase != SmartConnectPhase.SCANNING,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold.copy(alpha = 0.18f),
                            contentColor = RoyalGold,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("smart_find_dns_button"),
                    ) {
                        if (state.smartConnect.phase == SmartConnectPhase.SCANNING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = RoyalGold,
                            )
                        } else {
                            Icon(
                                imageVector = ArenaIcons.Sparkle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (state.smartConnect.phase == SmartConnectPhase.SCANNING) "در حال اسکن..." else "اتصال هوشمند",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }

                    OutlinedButton(
                        onClick = onLaunchClashRoyale,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ArenaEmerald.copy(alpha = 0.10f),
                            contentColor = ArenaEmerald,
                        ),
                        border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("launch_clash_royale_button"),
                    ) {
                        Icon(
                            imageVector = ArenaIcons.Gamepad,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "اجرای کلش رویال",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Smart Auto-Connect Live Progress & Ranked Results Card
            if (state.smartConnect.phase != SmartConnectPhase.IDLE) {
                item {
                    SmartConnectResultsCard(
                        smart = state.smartConnect,
                        selectedServerId = state.settings.selectedServerId,
                        onSelectRankedServer = onSelectRankedServer,
                    )
                }
            }

            // Active Server Spotlight Card
            item {
                val server = state.selectedServer
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenServersTab() }
                        .testTag("selected_server_card"),
                    borderColor = if (isConnected) ArenaEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isConnected) ArenaEmerald.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = ArenaIcons.Dns,
                                contentDescription = "سرور انتخاب‌شده",
                                tint = if (isConnected) ArenaEmerald else RoyalGold,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = server.nameFa,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (server.badgeFa.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = RoyalGold.copy(alpha = 0.14f),
                                    ) {
                                        Text(
                                            text = server.badgeFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoyalGold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            LtrMonoText(
                                text = server.primaryDns + if (server.secondaryDns.isNotBlank()) "  •  ${server.secondaryDns}" else "",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            PingBadge(
                                pingMs = server.pingMs,
                                isPinging = server.isPinging,
                                pingFailed = server.pingFailed,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "تغییر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "تغییر سرور",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Live DNS Telemetry Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TelemetryTile(
                        title = "کل پرس‌وجوها",
                        value = state.vpn.totalQueries.toString(),
                        accent = ElectricCyan,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryTile(
                        title = "پاسخ موفق",
                        value = state.vpn.resolvedQueries.toString(),
                        accent = ArenaEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryTile(
                        title = "خطا / تایم‌اوت",
                        value = state.vpn.failedQueries.toString(),
                        accent = if (state.vpn.failedQueries > 0) DangerCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Supercell Games Status & Quick Diagnostic Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = ArenaIcons.Shield,
                                    contentDescription = null,
                                    tint = RoyalGold,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "وضعیت بازی‌های سوپرسل",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = state.settings.routingScope.titleFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.supercellApps) { app ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (app.isInstalled) ArenaEmerald.copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (app.isInstalled) ArenaEmerald.copy(alpha = 0.4f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (app.isInstalled) Icons.Rounded.CheckCircle else ArenaIcons.Wifi,
                                            contentDescription = null,
                                            tint = if (app.isInstalled) ArenaEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = app.nameFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (app.isInstalled) ArenaEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = true) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenDiagnosticsTab() }
                                    .testTag("open_diagnostics_card"),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = ArenaIcons.NetworkCheck,
                                            contentDescription = null,
                                            tint = ElectricCyan,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "بررسی سلامت اتصال و پینگ سرورهای کلش رویال",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun PowerShieldButton(
    status: ConnectionStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isConnected = status == ConnectionStatus.CONNECTED
    val isConnecting = status == ConnectionStatus.CONNECTING
    val isError = status == ConnectionStatus.ERROR

    val coreColor by animateColorAsState(
        targetValue = when {
            isConnected -> ArenaEmerald
            isConnecting -> RoyalGold
            isError -> DangerCoral
            else -> ElectricCyan
        },
        animationSpec = tween(400),
        label = "coreColor",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "powerPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseScale",
    )
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "spinAngle",
    )

    Box(
        modifier = modifier.size(214.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Outer ambient pulse rings drawn on Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = if (isConnected) 0.28f else 0.14f),
                        coreColor.copy(alpha = 0.04f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = maxRadius * pulseScale.coerceAtMost(1.0f),
                ),
                radius = maxRadius,
                center = center,
            )

            // Outer ring
            drawCircle(
                color = coreColor.copy(alpha = if (isConnected) 0.35f else 0.18f),
                radius = maxRadius * 0.88f * (if (isConnected) (0.94f + (pulseScale - 0.88f) * 0.25f) else 1f),
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )

            // Rotating arc while connecting or subtle orbit ring when connected
            if (isConnecting || isConnected) {
                val arcRadius = maxRadius * 0.76f
                drawArc(
                    color = coreColor.copy(alpha = if (isConnecting) 0.95f else 0.65f),
                    startAngle = rotationAngle,
                    sweepAngle = if (isConnecting) 95f else 55f,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        // Tactile circular power button
        Surface(
            modifier = Modifier
                .size(134.dp)
                .scale(if (isConnected) 1.02f else 1f)
                .clip(CircleShape)
                .clickable(onClick = onClick),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (isConnected) 3.dp else 2.dp,
                color = coreColor.copy(alpha = if (isConnected) 0.95f else 0.55f),
            ),
            shadowElevation = if (isConnected) 14.dp else 4.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                coreColor.copy(alpha = if (isConnected) 0.24f else 0.10f),
                                MaterialTheme.colorScheme.surface,
                            )
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(44.dp),
                            color = coreColor,
                            strokeWidth = 3.5.dp,
                        )
                    } else {
                        Icon(
                            imageVector = ArenaIcons.Power,
                            contentDescription = if (isConnected) "قطع اتصال" else "اتصال",
                            tint = coreColor,
                            modifier = Modifier.size(50.dp),
                        )
                    }
                    Text(
                        text = if (isConnected) "فعال" else if (isConnecting) "صبر..." else "اتصال",
                        style = MaterialTheme.typography.labelLarge,
                        color = coreColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryTile(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier,
        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LtrMonoText(
                text = value,
                color = accent,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SmartConnectResultsCard(
    smart: SmartConnectState,
    selectedServerId: String,
    onSelectRankedServer: (DnsServer) -> Unit,
) {
    val accent = when (smart.phase) {
        SmartConnectPhase.SCANNING -> RoyalGold
        SmartConnectPhase.CONNECTED, SmartConnectPhase.SELECTING -> ArenaEmerald
        SmartConnectPhase.FAILED -> DangerCoral
        SmartConnectPhase.IDLE -> ElectricCyan
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_connect_results_card"),
        borderColor = accent.copy(alpha = 0.5f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = ArenaIcons.Sparkle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "تحلیل اتصال هوشمند omidnikro",
                        style = MaterialTheme.typography.titleSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (smart.totalCount > 0) {
                    LtrMonoText(
                        text = "${smart.scannedCount}/${smart.totalCount}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Text(
                text = smart.statusMessageFa,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (smart.phase == SmartConnectPhase.SCANNING && smart.totalCount > 0) {
                LinearProgressIndicator(
                    progress = { smart.scannedCount.toFloat() / smart.totalCount.toFloat() },
                    color = RoyalGold,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp)),
                )
            }

            if (smart.rankedCandidates.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    smart.rankedCandidates.take(3).forEachIndexed { idx, candidate ->
                        val isActive = candidate.server.id == selectedServerId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectRankedServer(candidate.server) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isActive) ArenaEmerald.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (isActive) ArenaEmerald.copy(alpha = 0.5f)
                                else Color.Transparent,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (idx == 0) RoyalGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Column {
                                        Text(
                                            text = candidate.server.nameFa,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = candidate.reasonFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                LtrMonoText(
                                    text = "${candidate.latencyMs} ms",
                                    color = if (candidate.latencyMs < 85L) ArenaEmerald else RoyalGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
