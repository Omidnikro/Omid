package com.example.ui.screens.games

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlassCard
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaIcons
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalGold

enum class MiniGame {
    MENSCH,
    HOKM,
    RETRO_JUMP,
}

@Composable
fun GamesHubScreen(
    modifier: Modifier = Modifier,
) {
    var activeGame by remember { mutableStateOf<MiniGame?>(null) }

    BackHandler(enabled = activeGame != null) {
        activeGame = null
    }

    when (activeGame) {
        MiniGame.MENSCH -> MenschGameScreen(
            onBack = { activeGame = null },
            modifier = modifier,
        )
        MiniGame.HOKM -> HokmGameScreen(
            onBack = { activeGame = null },
            modifier = modifier,
        )
        MiniGame.RETRO_JUMP -> RetroJumpGameScreen(
            onBack = { activeGame = null },
            modifier = modifier,
        )
        null -> {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .background(ObsidianBg),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "بازی‌های سبک آفلاین",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "بدون اینترنت، فوق‌العاده کم‌حجم و روان برای گوشی‌های ضعیف",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item {
                    GameCard(
                        symbol = "🎲",
                        title = "منچ کلاسیک",
                        subtitle = "تک‌نفره با ربات هوشمند یا ۲ تا ۴ نفره روی یک گوشی",
                        tag = "بوردگیم سبک",
                        accent = ArenaEmerald,
                        onClick = { activeGame = MiniGame.MENSCH },
                        modifier = Modifier.testTag("game_card_mensch"),
                    )
                }

                item {
                    GameCard(
                        symbol = "♠",
                        title = "پاسور حکم",
                        subtitle = "۴ نفره با یار هوشمند، انتخاب حکم و ثبت امتیاز راندها",
                        tag = "آفلاین و روان",
                        accent = RoyalGold,
                        onClick = { activeGame = MiniGame.HOKM },
                        modifier = Modifier.testTag("game_card_hokm"),
                    )
                }

                item {
                    GameCard(
                        symbol = "▲",
                        title = "جهش رترو (سبک نوکیا)",
                        subtitle = "پرش و سکه‌گیری کلاسیک با دکمه‌های ساده و ثبت رکورد",
                        tag = "فوق سبک ۶۰ فریم",
                        accent = ElectricCyan,
                        onClick = { activeGame = MiniGame.RETRO_JUMP },
                        modifier = Modifier.testTag("game_card_retro"),
                    )
                }

                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = DangerCoral.copy(alpha = 0.25f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = ArenaIcons.Speed,
                                contentDescription = null,
                                tint = ArenaEmerald,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "تمام بازی‌ها فقط با کد خالص ساخته شده‌اند (بدون فایل سنگین یا گرافیک اضافی) تا حافظه و رم گوشی شما آزاد بماند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(10.dp)) }
            }
        }
    }
}

@Composable
private fun GameCard(
    symbol: String,
    title: String,
    subtitle: String,
    tag: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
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
                    .size(54.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = symbol,
                    fontSize = 24.sp,
                    color = accent,
                    fontWeight = FontWeight.Bold,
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
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "شروع بازی",
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
