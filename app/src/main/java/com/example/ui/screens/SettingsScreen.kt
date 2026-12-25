package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CarrierProfile
import com.example.model.DnsProtocol
import com.example.model.RoutingScope
import com.example.model.SmartTargetMode
import com.example.ui.ArenaUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.TelegramAccountCard
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaIcons
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalGold

@Composable
fun SettingsScreen(
    state: ArenaUiState,
    onSelectProtocol: (DnsProtocol) -> Unit,
    onSelectScope: (RoutingScope) -> Unit,
    onSelectCarrier: (CarrierProfile?) -> Unit,
    onSmartTargetModeChange: (SmartTargetMode) -> Unit,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onOpenTelegram: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val installedCount = state.supercellApps.count { it.isInstalled }
    var advancedExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = "تنظیمات و ارتباط",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "پشتیبانی تلگرام، سوالات پرتکرار و تنظیمات پیشرفته",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Prominent Clickable Telegram Card (@omidnikro)
        item {
            TelegramAccountCard(onClick = onOpenTelegram)
        }

        // Collapsible Advanced Settings to keep the app calm & simple
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { advancedExpanded = !advancedExpanded }
                    .testTag("advanced_settings_toggle"),
                borderColor = ElectricCyan.copy(alpha = 0.35f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "تنظیمات پیشرفته شبکه",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${state.carrierProfile.titleFa} • ${state.settings.protocol.titleFa}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Icon(
                        imageVector = if (advancedExpanded) ArenaIcons.ExpandLess else ArenaIcons.ExpandMore,
                        contentDescription = if (advancedExpanded) "بستن" else "باز کردن",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (advancedExpanded) {
            // Operator Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle(title = "اپراتور اینترنت", icon = ArenaIcons.Router, tint = ElectricCyan)
                    val carrierOptions: List<Pair<CarrierProfile?, String>> = listOf(
                        null to "خودکار",
                        CarrierProfile.IRANCELL to "ایرانسل",
                        CarrierProfile.RIGHTEL to "رایتل",
                        CarrierProfile.HAMRAH_AVAL to "همراه اول",
                        CarrierProfile.WIFI_FIXED to "ثابت",
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(carrierOptions) { (profile, label) ->
                            val isSelected = if (profile == null) {
                                state.settings.manualCarrierName == null
                            } else {
                                state.settings.manualCarrierName == profile.name
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectCarrier(profile) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = ElectricCyan,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("carrier_chip_${profile?.name?.lowercase() ?: "auto"}"),
                            )
                        }
                    }
                    Text(
                        text = state.carrierProfile.tipFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Smart Target Mode
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle(title = "اولویت اتصال هوشمند", icon = ArenaIcons.Sparkle, tint = RoyalGold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SmartTargetMode.entries.forEach { mode ->
                            val selected = state.smartTargetMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSmartTargetModeChange(mode) },
                                label = { Text(mode.titleFa, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ArenaEmerald.copy(alpha = 0.18f),
                                    selectedLabelColor = ArenaEmerald,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("smart_mode_${mode.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            // Protocol Mode Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(title = "پروتکل DNS", icon = Icons.Rounded.Lock, tint = ElectricCyan)
                    DnsProtocol.entries.forEach { protocol ->
                        val selected = state.settings.protocol == protocol
                        SelectableOptionCard(
                            title = protocol.titleFa,
                            subtitle = protocol.subtitleFa,
                            selected = selected,
                            accent = if (protocol == DnsProtocol.UDP) ArenaEmerald else ElectricCyan,
                            onClick = { onSelectProtocol(protocol) },
                            modifier = Modifier.testTag("protocol_option_${protocol.name.lowercase()}"),
                        )
                    }
                }
            }

            // Routing Scope Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(title = "محدوده اعمال DNS", icon = ArenaIcons.Apps, tint = RoyalGold)
                    RoutingScope.entries.forEach { scope ->
                        val selected = state.settings.routingScope == scope
                        val extraNote = if (scope == RoutingScope.SUPERCELL_ONLY) {
                            if (installedCount > 0) "($installedCount بازی سوپرسل شناسایی شد)"
                            else "(بازی سوپرسل نصب نیست)"
                        } else ""
                        SelectableOptionCard(
                            title = scope.titleFa,
                            subtitle = if (extraNote.isNotBlank()) "${scope.subtitleFa} $extraNote" else scope.subtitleFa,
                            selected = selected,
                            accent = RoyalGold,
                            onClick = { onSelectScope(scope) },
                            modifier = Modifier.testTag("scope_option_${scope.name.lowercase()}"),
                        )
                    }
                }
            }

            // Auto-Failover Switch
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = ArenaIcons.Sync,
                                contentDescription = null,
                                tint = ArenaEmerald,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "سوییچ خودکار در زمان خطا",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "در صورت قطع پاسخ سرور، خودکار روی سرور بعدی می‌رود.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = state.settings.autoReconnect,
                            onCheckedChange = onToggleAutoReconnect,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBg,
                                checkedTrackColor = ArenaEmerald,
                            ),
                            modifier = Modifier.testTag("auto_reconnect_switch"),
                        )
                    }
                }
            }
        }

        // Honest, Simple FAQ
        item {
            SectionTitle(title = "سوالات پرتکرار", icon = ArenaIcons.Help, tint = ArenaEmerald)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FaqItem(
                    question = "چرا کلش رویال باز می‌شود ولی اینستاگرام، تلگرام و یوتیوب نه؟",
                    answer = "کلش رویال به خاطر تحریم بین‌المللی (خطای ۴۰۳) بسته است و با تغییر DNS همین برنامه بدون افت سرعت باز می‌شود. اما تلگرام، اینستاگرام و یوتیوب در ایران توسط فیلترینگ داخلی مسدود شده‌اند و هیچ برنامه DNS تنها نمی‌تواند آن‌ها را باز کند (برای آن‌ها سرور VPN/پروکسی رمزنگاری‌شده خارجی لازم است).",
                )
                FaqItem(
                    question = "چرا موقع نصب، گوگل پلی پیام هشدار داد؟",
                    answer = "برنامه‌هایی که خارج از گوگل پلی نصب می‌شوند و مجوز VpnService دارند ممکن است با هشدار Play Protect روبه‌رو شوند. در نسخه ۱.۲ خروجی برنامه به شکل نسخه نهایی (Release) و فشرده با حداقل مجوز ساخته شده است و هیچ داده شخصی جمع‌آوری نمی‌کند.",
                )
                FaqItem(
                    question = "اگر بعد از اتصال باز هم بازی خطای نت داد چه کنم؟",
                    answer = "یک‌بار روی «اتصال هوشمند» بزنید تا سریع‌ترین سرور ضد تحریم روی اینترنت شما (ایرانسل، همراه اول، رایتل یا ثابت) پیدا شود. می‌توانید در همین صفحه بخش «تنظیمات پیشرفته» اپراتور را دستی انتخاب کنید.",
                )
            }
        }

        // Branding Footer Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = RoyalGold.copy(alpha = 0.4f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = ArenaIcons.Privacy,
                        contentDescription = null,
                        tint = ArenaEmerald,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "omidnikro — نسخه ۱.۲",
                            style = MaterialTheme.typography.titleSmall,
                            color = RoyalGold,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "این برنامه فقط از سرویس محلی VpnService اندروید برای تغییر DNS روی دستگاه شما استفاده می‌کند؛ بدون دسترسی به مخاطبین، عکس‌ها یا اطلاعات شخصی.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SelectableOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (selected) ArenaIcons.RadioChecked else ArenaIcons.RadioUnchecked,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FaqItem(
    question: String,
    answer: String,
) {
    var expanded by remember { mutableStateOf(false) }
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = question,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (expanded) ArenaIcons.ExpandLess else ArenaIcons.ExpandMore,
                    contentDescription = if (expanded) "بستن" else "باز کردن",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Text(
                    text = answer,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}
