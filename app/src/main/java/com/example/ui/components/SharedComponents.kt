package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaIcons
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoyalGold

@Composable
fun LtrMonoText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontSize: TextUnit = 13.sp,
    fontWeight: FontWeight = FontWeight.Medium,
    maxLines: Int = 1,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = text,
            modifier = modifier,
            color = color,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = fontWeight,
            fontSize = fontSize,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PingBadge(
    pingMs: Long?,
    isPinging: Boolean,
    pingFailed: Boolean,
    modifier: Modifier = Modifier,
) {
    val (bg, fg, label) = when {
        isPinging -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.tertiary,
            "..."
        )
        pingFailed -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            DangerCoral,
            "تایم‌اوت"
        )
        pingMs == null -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "تست نشده"
        )
        pingMs < 85L -> Triple(
            ArenaEmerald.copy(alpha = 0.14f),
            ArenaEmerald,
            "$pingMs ms"
        )
        pingMs < 170L -> Triple(
            RoyalGold.copy(alpha = 0.14f),
            RoyalGold,
            "$pingMs ms"
        )
        else -> Triple(
            DangerCoral.copy(alpha = 0.14f),
            DangerCoral,
            "$pingMs ms"
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (isPinging) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.8.dp,
                    color = fg,
                )
            } else if (pingMs != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(fg),
                )
            } else {
                Icon(
                    imageVector = ArenaIcons.Speed,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(12.dp),
                )
            }
            if (pingMs != null && !isPinging) {
                LtrMonoText(
                    text = label,
                    color = fg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Text(
                    text = label,
                    color = fg,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
    backgroundColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp,
    ) {
        content()
    }
}

@Composable
fun StatusPill(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(99.dp),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun VpnDisclosureDialog(
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ArenaEmerald.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ArenaIcons.Shield,
                    contentDescription = "مجوز سرویس DNS",
                    tint = ArenaEmerald,
                    modifier = Modifier.size(26.dp),
                )
            }
        },
        title = {
            Text(
                text = "مجوز ایجاد تونل محلی DNS",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "برنامه omidnikro برای تغییر هوشمند DNS، عبور از تحریم‌های اینترنتی و جلوگیری از اخطار شبکه در کلش رویال، از رابط VpnService اندروید استفاده می‌کند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.25f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "• هیچ ترافیکی از بازی روی سرور خارجی عبور نمی‌کند",
                            style = MaterialTheme.typography.bodySmall,
                            color = ArenaEmerald,
                        )
                        Text(
                            text = "• فقط درخواست‌های DNS به سرور انتخابی شما ارسال می‌شوند",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "• بدون جمع‌آوری یا ذخیره اطلاعات شخصی شما",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaEmerald,
                    contentColor = MaterialTheme.colorScheme.background,
                ),
                modifier = Modifier.testTag("vpn_disclosure_accept_button"),
            ) {
                Text("متوجه شدم، اتصال")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("vpn_disclosure_cancel_button"),
            ) {
                Spacer(Modifier.width(2.dp))
                Text("انصراف", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

fun formatDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%02d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

const val OMIDNIKRO_TELEGRAM_HANDLE = "omidnikro"

fun openTelegramAccount(context: android.content.Context, username: String = OMIDNIKRO_TELEGRAM_HANDLE): Boolean {
    val cleanUser = username.trim().removePrefix("@")
    val appIntent = android.content.Intent(
        android.content.Intent.ACTION_VIEW,
        android.net.Uri.parse("tg://resolve?domain=$cleanUser"),
    ).apply {
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(appIntent) }.isSuccess) {
        return true
    }
    val webIntent = android.content.Intent(
        android.content.Intent.ACTION_VIEW,
        android.net.Uri.parse("https://t.me/$cleanUser"),
    ).apply {
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching { context.startActivity(webIntent) }.isSuccess
}

@Composable
fun TelegramBadgeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(99.dp),
        color = com.example.ui.theme.TelegramBlue.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, com.example.ui.theme.TelegramBlue.copy(alpha = 0.55f)),
        modifier = modifier.testTag("telegram_header_button"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(com.example.ui.theme.TelegramBlue),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ArenaIcons.TelegramPlane,
                    contentDescription = "تلگرام @$OMIDNIKRO_TELEGRAM_HANDLE",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
            LtrMonoText(
                text = "@$OMIDNIKRO_TELEGRAM_HANDLE",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun TelegramAccountCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = com.example.ui.theme.TelegramBlue.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, com.example.ui.theme.TelegramBlue.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("telegram_account_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(com.example.ui.theme.TelegramBlue),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ArenaIcons.TelegramPlane,
                    contentDescription = "لوگوی تلگرام $OMIDNIKRO_TELEGRAM_HANDLE",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "تلگرام امیدنیکرو",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                LtrMonoText(
                    text = "@$OMIDNIKRO_TELEGRAM_HANDLE",
                    color = com.example.ui.theme.TelegramBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "روی لوگو بزنید تا مستقیم وارد حساب تلگرام شوید",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
