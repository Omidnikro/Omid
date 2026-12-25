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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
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
import com.example.model.DnsProtocol
import com.example.model.RoutingScope
import com.example.ui.ArenaUiState
import com.example.ui.components.GlassCard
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
    onToggleAutoReconnect: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val installedCount = state.supercellApps.count { it.isInstalled }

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
                    text = "تنظیمات و راهنما",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "سفارشی‌سازی پروتکل DNS و نحوه عبور از تحریم",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Protocol Mode Section
        item {
            SectionTitle(title = "پروتکل انتقال DNS", icon = Icons.Rounded.Lock, tint = ElectricCyan)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

        // Split Tunneling / Routing Scope Section
        item {
            SectionTitle(title = "محدوده اعمال DNS", icon = ArenaIcons.Apps, tint = RoyalGold)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RoutingScope.entries.forEach { scope ->
                    val selected = state.settings.routingScope == scope
                    val extraNote = if (scope == RoutingScope.SUPERCELL_ONLY) {
                        if (installedCount > 0) "($installedCount بازی سوپرسل روی دستگاه شناسایی شد)"
                        else "(بازی سوپرسل نصب نیست؛ موقتاً روی کل دستگاه اعمال می‌شود)"
                    } else {
                        ""
                    }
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

        // Auto-Reconnect Toggle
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
                                text = "سوییچ هوشمند خودکار در زمان خطا",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "اگر سرور اصلی پاسخ ندهد، omidnikro خودکار به DNS بعدی و سرور جایگزین سوپرسل منتقل می‌شود.",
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

        // Troubleshooting FAQ Accordion
        item {
            SectionTitle(title = "راهنمای رفع اخطار نت کلش رویال", icon = ArenaIcons.Help, tint = ArenaEmerald)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FaqItem(
                    question = "چرا کلش رویال در ایران اخطار قرمز وای‌فای می‌دهد؟",
                    answer = "این خطا معمولاً به دلیل تحریم IP ایران توسط برخی سرورهای کمکی یا اختلال در ترجمه DNS اپراتور رخ می‌دهد. با تغییر DNS به الکترو، رادار گیم، شکن یا ۴۰۳ آنلاین، دامنه بازی بدون واسطه و با پینگ پایین باز می‌شود.",
                )
                FaqItem(
                    question = "سازگاری با اپراتورها (همراه اول، ایرانسل، رایتل و...)",
                    answer = "• همراه اول: الکترو و رادار گیم برای بازی، شکن و ۴۰۳ آنلاین برای سایر برنامه‌ها.\n• ایرانسل: رادار گیم و الکترو کمترین پینگ را دارند.\n• رایتل: شکن و شلتر سازگاری بسیار بالایی دارند و در صورت افت پاسخ UDP، برنامه خودکار از DoH استفاده می‌کند.\n• اینترنت ثابت (مخابرات، شاتل، آسیاتک، پارس‌آنلاین): ۴۰۳ آنلاین و شکن عالی عمل می‌کنند.",
                )
                FaqItem(
                    question = "تفاوت تحریم اینترنتی با فیلترینگ داخلی چیست؟",
                    answer = "omidnikro با DNS ضد تحریم، تمام خطاهای ۴۰۳ و تحریم بین‌المللی (کلش رویال، بازی‌های سوپرسل، ابزارهای برنامه‌نویسی، گوگل پلی و سرویس‌های تحریم‌شده) را بدون افت سرعت و با پینگ پایین رفع می‌کند. اما اگر سرویسی مستقیماً توسط فیلترینگ داخلی مسدود شده باشد، تنها با DNS باز نمی‌شود و به تونل پروکسی رمزنگاری‌شده خارجی نیاز دارد.",
                )
                FaqItem(
                    question = "کدام سرور برای اینترنت من بهترین عملکرد را دارد؟",
                    answer = "در صفحه «اتصال» حالت «همه برنامه‌ها» یا «مخصوص کلش رویال» را انتخاب کرده و روی «اتصال هوشمند» بزنید تا omidnikro بهترین سرور ضد تحریم را پیدا و متصل کند.",
                )
                FaqItem(
                    question = "تفاوت UDP مستقیم با DoH رمزنگاری‌شده چیست؟",
                    answer = "حالت UDP مستقیم کمترین تأخیر (پینگ) را دارد و برای مسابقات حساس کلش رویال ایده‌آل است. اگر اپراتور شما DNS را مسدود یا دستکاری کند، حالت DoH درخواست‌ها را به شکل HTTPS رمزنگاری‌شده ارسال می‌کند.",
                )
                FaqItem(
                    question = "اگر پس از تغییر DNS باز هم وارد بازی نشد چه کنم؟",
                    answer = "یک‌بار حالت پرواز را ۱۰ ثانیه روشن و خاموش کنید، سپس در تنظیمات گوشی تنها Cache (نه Data!) برنامه کلش رویال را پاک کنید تا تنظیمات DNS قبلی از حافظه موقت بازی حذف شود.",
                )
            }
        }

        // Privacy Transparency & Personal Branding Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = RoyalGold.copy(alpha = 0.45f),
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
                            text = "نسخه اختصاصی omidnikro",
                            style = MaterialTheme.typography.titleSmall,
                            color = RoyalGold,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "omidnikro فقط از سرویس محلی VpnService اندروید برای تغییر مسیر هوشمند درخواست‌های DNS روی دستگاه شما استفاده می‌کند. ترافیک واقعی بازی به هیچ سرور واسطه‌ای ارسال نمی‌شود تا هم پینگ پایین حفظ شود و هم حریم خصوصی شما محفوظ بماند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = ArenaIcons.Speed,
                                contentDescription = null,
                                tint = ArenaEmerald,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "ساخته شده اختصاصی برای omidnikro — نسخه ۱.۰",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArenaEmerald,
                            )
                        }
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
