package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.model.ConnectionStatus
import com.example.model.DnsServer
import com.example.network.SmartConnectPhase
import com.example.network.SmartConnectState
import com.example.ui.ArenaUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.LtrMonoText
import com.example.ui.components.PingBadge
import com.example.ui.components.TelegramBadgeButton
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
    onSmartAutoConnect: () -> Unit,
    onSelectRankedServer: (DnsServer) -> Unit,
    onLaunchClashRoyale: () -> Unit,
    onOpenServersTab: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenTelegram: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isConnected = state.vpn.status == ConnectionStatus.CONNECTED
    val isConnecting = state.vpn.status == ConnectionStatus.CONNECTING
    val isError = state.vpn.status == ConnectionStatus.ERROR

    val heroPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_backdrop_1798176767238)
    } else null
    val logoPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.arenaguard_icon_src_1798176765930)
    } else null

    Box(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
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
                    .alpha(if (isConnected) 0.52f else 0.34f),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.35f),
                                ObsidianBg.copy(alpha = 0.78f),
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
            // Simple Brand Header + Clickable Telegram Logo
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AsyncImage(
                            model = R.drawable.arenaguard_icon_src_1798176765930,
                            contentDescription = "لوگوی omidnikro",
                            placeholder = logoPainter,
                            error = logoPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Column {
                            Text(
                                text = "omidnikro",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "ضد تحریم کلش و بازی‌ها",
                                style = MaterialTheme.typography.bodySmall,
                                color = RoyalGold,
                            )
                        }
                    }

                    TelegramBadgeButton(onClick = onOpenTelegram)
                }
            }

            // Big Simple Connect Button
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PowerShieldButton(
                        status = state.vpn.status,
                        onClick = onToggleConnection,
                        modifier = Modifier.testTag("power_connect_button"),
                    )

                    Spacer(Modifier.height(14.dp))

                    val statusLabel = when (state.vpn.status) {
                        ConnectionStatus.CONNECTED -> "متصل • تحریم بازی‌ها باز شد"
                        ConnectionStatus.CONNECTING -> "در حال اتصال..."
                        ConnectionStatus.DISCONNECTING -> "در حال قطع..."
                        ConnectionStatus.ERROR -> "خطا در اتصال"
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
                        LtrMonoText(
                            text = formatDuration(state.elapsedSeconds),
                            color = ArenaEmerald,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        Text(
                            text = "برای اتصال سریع، دکمه بالا را لمس کنید",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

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

            // Two clear main actions: Smart Connect + Clash Royale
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
                            .heightIn(min = 48.dp)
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
                            .heightIn(min = 48.dp)
                            .testTag("launch_clash_royale_button"),
                    ) {
                        Icon(
                            imageVector = ArenaIcons.Gamepad,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "اجرای کلش",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (state.smartConnect.phase != SmartConnectPhase.IDLE) {
                item {
                    SmartConnectResultsCard(
                        smart = state.smartConnect,
                        selectedServerId = state.settings.selectedServerId,
                        onSelectRankedServer = onSelectRankedServer,
                    )
                }
            }

            // Compact Selected Server Card
            item {
                val server = state.selectedServer
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenServersTab() }
                        .testTag("selected_server_card"),
                    borderColor = if (isConnected) ArenaEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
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
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = server.nameFa,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = state.carrierProfile.titleFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        PingBadge(
                            pingMs = server.pingMs,
                            isPinging = server.isPinging,
                            pingFailed = server.pingFailed,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "تغییر سرور",
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Simple & Honest Coverage Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = ElectricCyan.copy(alpha = 0.28f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ArenaEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "کلش رویال، بازی‌ها و سایت‌های تحریمی: با همین برنامه باز می‌شود",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = ArenaIcons.Info,
                                contentDescription = null,
                                tint = RoyalGold,
                                modifier = Modifier.size(18.dp).padding(top = 2.dp),
                            )
                            Text(
                                text = "تلگرام، اینستاگرام و یوتیوب در ایران فیلتر داخلی هستند و با DNS تنها باز نمی‌شوند (نیاز به سرور تونل/پروکسی رمزنگاری‌شده دارند).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            onClick = onOpenDiagnostics,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("open_diagnostics_card"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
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
                                        text = "تست دسترسی واقعی سایت‌ها و DNS",
                                        style = MaterialTheme.typography.labelLarge,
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

            item { Spacer(Modifier.height(10.dp)) }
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

            drawCircle(
                color = coreColor.copy(alpha = if (isConnected) 0.35f else 0.18f),
                radius = maxRadius * 0.88f * (if (isConnected) (0.94f + (pulseScale - 0.88f) * 0.25f) else 1f),
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )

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

        Surface(
            modifier = Modifier
                .size(136.dp)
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
                Text(
                    text = "بهترین سرورها",
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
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

            smart.rankedCandidates.take(3).forEachIndexed { idx, candidate ->
                val isActive = candidate.server.id == selectedServerId
                Surface(
                    onClick = { onSelectRankedServer(candidate.server) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isActive) ArenaEmerald.copy(alpha = 0.14f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(
                        1.dp,
                        if (isActive) ArenaEmerald.copy(alpha = 0.5f) else Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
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
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (idx == 0) RoyalGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = candidate.server.nameFa,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                            )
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
