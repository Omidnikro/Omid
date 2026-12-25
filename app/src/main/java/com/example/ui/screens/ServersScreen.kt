package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DnsCategory
import com.example.model.DnsServer
import com.example.network.DnsPacketCodec
import com.example.ui.ArenaUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.LtrMonoText
import com.example.ui.components.PingBadge
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaIcons
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalGold

@Composable
fun ServersScreen(
    state: ArenaUiState,
    onSelectCategory: (DnsCategory) -> Unit,
    onSelectServer: (DnsServer) -> Unit,
    onPingServer: (DnsServer) -> Unit,
    onPingAll: () -> Unit,
    onSaveCustomServer: (existingId: String?, nameFa: String, primaryDns: String, secondaryDns: String, dohUrl: String) -> Unit,
    onDeleteCustomServer: (DnsServer) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingServer by remember { mutableStateOf<DnsServer?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "سرورهای DNS",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "رفع تحریم ایران و بهینه‌سازی پینگ بازی",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = onPingAll,
                    enabled = !state.isBatchPinging,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArenaEmerald.copy(alpha = 0.16f),
                        contentColor = ArenaEmerald,
                    ),
                    border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ping_all_button"),
                ) {
                    if (state.isBatchPinging) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ArenaEmerald,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (state.isBatchPinging) "در حال تست" else "تست همه",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            // Category Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(DnsCategory.entries) { category ->
                    val selected = category == state.selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(category) },
                        label = {
                            Text(
                                text = category.titleFa,
                                style = MaterialTheme.typography.labelMedium,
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
                            .heightIn(min = 48.dp)
                            .testTag("filter_chip_${category.name.lowercase()}"),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            val servers = state.filteredServers
            if (servers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = ArenaIcons.Dns,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = "هنوز سرور دلخواهی اضافه نکرده‌اید",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "از دکمه + پایین صفحه برای افزودن آدرس DNS اختصاصی خود استفاده کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(servers, key = { it.id }) { server ->
                        val isSelected = server.id == state.settings.selectedServerId
                        DnsServerCard(
                            server = server,
                            isSelected = isSelected,
                            onClick = { onSelectServer(server) },
                            onPingClick = { onPingServer(server) },
                            onEditClick = if (server.isCustom) {
                                {
                                    editingServer = server
                                    showAddDialog = true
                                }
                            } else null,
                            onDeleteClick = if (server.isCustom) {
                                { onDeleteCustomServer(server) }
                            } else null,
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingServer = null
                showAddDialog = true
            },
            containerColor = ArenaEmerald,
            contentColor = ObsidianBg,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp)
                .testTag("add_custom_dns_fab"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "افزودن DNS دلخواه",
            )
        }
    }

    if (showAddDialog) {
        CustomDnsDialog(
            existing = editingServer,
            onDismiss = { showAddDialog = false },
            onSave = { name, primary, secondary, doh ->
                onSaveCustomServer(editingServer?.id, name, primary, secondary, doh)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun DnsServerCard(
    server: DnsServer,
    isSelected: Boolean,
    onClick: () -> Unit,
    onPingClick: () -> Unit,
    onEditClick: (() -> Unit)?,
    onDeleteClick: (() -> Unit)?,
) {
    val (catIcon, catColor) = when (server.category) {
        DnsCategory.GAMING -> ArenaIcons.Gamepad to RoyalGold
        DnsCategory.ANTI_SANCTION -> ArenaIcons.Shield to ArenaEmerald
        DnsCategory.GLOBAL -> ArenaIcons.Globe to ElectricCyan
        else -> ArenaIcons.Dns to ElectricCyan
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("dns_server_card_${server.id}"),
        borderColor = if (isSelected) ArenaEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
        backgroundColor = if (isSelected) ArenaEmerald.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(catColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = catIcon,
                        contentDescription = null,
                        tint = catColor,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = server.nameFa,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "انتخاب شده",
                                tint = ArenaEmerald,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    LtrMonoText(
                        text = server.primaryDns + if (server.secondaryDns.isNotBlank()) "  /  ${server.secondaryDns}" else "",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }

                // Tappable Ping badge with >=48dp touch area wrapper
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onPingClick)
                        .padding(horizontal = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PingBadge(
                        pingMs = server.pingMs,
                        isPinging = server.isPinging,
                        pingFailed = server.pingFailed,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (server.badgeFa.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = catColor.copy(alpha = 0.13f),
                        ) {
                            Text(
                                text = server.badgeFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = catColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (!server.dohUrl.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ElectricCyan.copy(alpha = 0.12f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(11.dp),
                                )
                                LtrMonoText(
                                    text = "DoH",
                                    color = ElectricCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                if (onEditClick != null || onDeleteClick != null) {
                    Row {
                        if (onEditClick != null) {
                            IconButton(
                                onClick = onEditClick,
                                modifier = Modifier.testTag("edit_custom_dns_${server.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "ویرایش سرور",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (onDeleteClick != null) {
                            IconButton(
                                onClick = onDeleteClick,
                                modifier = Modifier.testTag("delete_custom_dns_${server.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "حذف سرور",
                                    tint = DangerCoral,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomDnsDialog(
    existing: DnsServer?,
    onDismiss: () -> Unit,
    onSave: (name: String, primary: String, secondary: String, doh: String) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.nameFa ?: "") }
    var primary by remember { mutableStateOf(existing?.primaryDns ?: "") }
    var secondary by remember { mutableStateOf(existing?.secondaryDns ?: "") }
    var dohUrl by remember { mutableStateOf(existing?.dohUrl ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = {
            Text(
                text = if (existing == null) "افزودن DNS دلخواه" else "ویرایش DNS دلخواه",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("نام سرور (مثلاً سرور اختصاصی من)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_dns_name_input"),
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = primary,
                        onValueChange = { primary = it.trim(); errorMsg = null },
                        label = { Text("DNS اصلی (مثال: 78.157.42.100)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_dns_primary_input"),
                    )
                    OutlinedTextField(
                        value = secondary,
                        onValueChange = { secondary = it.trim(); errorMsg = null },
                        label = { Text("DNS ثانویه - اختیاری") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_dns_secondary_input"),
                    )
                    OutlinedTextField(
                        value = dohUrl,
                        onValueChange = { dohUrl = it.trim(); errorMsg = null },
                        label = { Text("آدرس DoH - اختیاری (https://...)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_dns_doh_input"),
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerCoral,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        name.isBlank() -> errorMsg = "لطفاً نام سرور را وارد کنید"
                        !DnsPacketCodec.isValidIpv4(primary) -> errorMsg = "آدرس DNS اصلی باید یک IPv4 معتبر باشد"
                        secondary.isNotBlank() && !DnsPacketCodec.isValidIpv4(secondary) -> errorMsg = "آدرس DNS ثانویه نامعتبر است"
                        dohUrl.isNotBlank() && !dohUrl.startsWith("https://") -> errorMsg = "آدرس DoH باید با https:// شروع شود"
                        else -> onSave(name, primary, secondary, dohUrl)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaEmerald,
                    contentColor = ObsidianBg,
                ),
                modifier = Modifier.testTag("custom_dns_save_button"),
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}
