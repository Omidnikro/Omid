package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlassCard
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaIcons
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SurfaceElevated
import kotlinx.coroutines.delay

@Composable
fun HokmGameScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var state by remember { mutableStateOf(HokmEngine.startNewRound(hakemSeat = 0)) }

    fun nextRound(keepScores: Boolean = true) {
        val nextHakem = if (keepScores && state.themTricks >= 7) {
            (state.hakemSeat + 1) % 4
        } else if (keepScores) {
            state.hakemSeat
        } else {
            0
        }
        state = HokmEngine.startNewRound(
            hakemSeat = nextHakem,
            usRounds = if (keepScores) state.usRounds else 0,
            themRounds = if (keepScores) state.themRounds else 0,
        )
    }

    // Drive AI turns cleanly without freezing UI
    LaunchedEffect(state.phase, state.currentSeat, state.trick.size) {
        when (state.phase) {
            HokmPhase.PLAYING -> {
                if (state.currentSeat != 0) {
                    delay(460L)
                    val card = HokmEngine.pickAiCard(state, state.currentSeat)
                    state = HokmEngine.playCard(state, state.currentSeat, card)
                }
            }
            HokmPhase.TRICK_DONE -> {
                delay(900L)
                state = HokmEngine.finishTrick(state)
            }
            else -> Unit
        }
    }

    val userHand = state.hands.getOrNull(0).orEmpty()
    val visibleUserCards = if (state.phase == HokmPhase.CHOOSE_TRUMP) userHand.take(5) else userHand
    val legalIds = if (state.isUserTurn) HokmEngine.legalCards(state, 0) else emptySet()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("hokm_back_button"),
                ) {
                    Icon(
                        imageVector = ArenaIcons.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = "پاسور حکم",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                )
            }
            IconButton(
                onClick = { nextRound(keepScores = false) },
                modifier = Modifier.testTag("hokm_restart_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "بازی جدید",
                    tint = RoyalGold,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Compact Score & Trump Bar
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = ArenaEmerald.copy(alpha = 0.35f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ما (دست / راند)", style = MaterialTheme.typography.labelSmall, color = ArenaEmerald)
                    Text(
                        text = "${state.usTricks} / ${state.usRounds}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ArenaEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = RoyalGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = state.trump?.let { "حکم: ${it.titleFa} ${it.symbol}" } ?: "انتخاب حکم",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("حریف (دست / راند)", style = MaterialTheme.typography.labelSmall, color = DangerCoral)
                    Text(
                        text = "${state.themTricks} / ${state.themRounds}",
                        style = MaterialTheme.typography.titleMedium,
                        color = DangerCoral,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Status line
        Text(
            text = state.statusTextFa,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        // Table Area (Trick cards or Trump picker)
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            borderColor = ElectricCyan.copy(alpha = 0.25f),
            backgroundColor = SurfaceElevated.copy(alpha = 0.7f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (state.phase) {
                    HokmPhase.CHOOSE_TRUMP -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "حکم این دست را انتخاب کنید",
                                style = MaterialTheme.typography.titleMedium,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                HokmSuit.entries.forEach { suit ->
                                    val suitColor = if (suit.isRed) DangerCoral else MaterialTheme.colorScheme.onSurface
                                    Surface(
                                        onClick = { state = HokmEngine.chooseTrump(state, suit) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.5.dp, suitColor.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .size(width = 74.dp, height = 78.dp)
                                            .testTag("hokm_trump_${suit.name.lowercase()}"),
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(text = suit.symbol, fontSize = 26.sp, color = suitColor)
                                            Text(
                                                text = suit.titleFa,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = suitColor,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HokmPhase.ROUND_OVER -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = state.roundMessageFa ?: "پایان راند",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (state.usTricks >= 7) ArenaEmerald else DangerCoral,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = { nextRound(keepScores = true) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ArenaEmerald,
                                    contentColor = ObsidianBg,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("hokm_next_round_button"),
                            ) {
                                Text("شروع راند بعدی", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    else -> {
                        val cardBySeat = state.trick.associate { it.seat to it.card }
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // Partner (seat 2)
                            TableSeatSlot(
                                label = "یار (${state.hands.getOrNull(2)?.size ?: 0})",
                                card = cardBySeat[2],
                                highlight = state.lastTrickWinner == 2 && state.phase == HokmPhase.TRICK_DONE,
                            )
                            // Opponents (seats 3 and 1)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TableSeatSlot(
                                    label = "حریف چپ (${state.hands.getOrNull(3)?.size ?: 0})",
                                    card = cardBySeat[3],
                                    highlight = state.lastTrickWinner == 3 && state.phase == HokmPhase.TRICK_DONE,
                                )
                                TableSeatSlot(
                                    label = "حریف راست (${state.hands.getOrNull(1)?.size ?: 0})",
                                    card = cardBySeat[1],
                                    highlight = state.lastTrickWinner == 1 && state.phase == HokmPhase.TRICK_DONE,
                                )
                            }
                            // User (seat 0)
                            TableSeatSlot(
                                label = "شما",
                                card = cardBySeat[0],
                                highlight = state.lastTrickWinner == 0 && state.phase == HokmPhase.TRICK_DONE,
                            )
                        }
                    }
                }
            }
        }

        // Player Hand Row
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (state.phase == HokmPhase.CHOOSE_TRUMP) "۵ کارت اول شما" else "کارت‌های شما (${visibleUserCards.size})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                items(visibleUserCards, key = { it.id }) { card ->
                    val playable = card.id in legalIds
                    PlayingCardView(
                        card = card,
                        enabled = playable,
                        isTrump = card.suit == state.trump,
                        onClick = {
                            if (playable) {
                                state = HokmEngine.playCard(state, 0, card)
                            }
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun TableSeatSlot(
    label: String,
    card: HokmCard?,
    highlight: Boolean,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) ArenaEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
        )
        if (card != null) {
            PlayingCardView(
                card = card,
                enabled = false,
                isTrump = false,
                highlighted = highlight,
                onClick = {},
            )
        } else {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.size(width = 58.dp, height = 78.dp),
            ) {}
        }
    }
}

@Composable
private fun PlayingCardView(
    card: HokmCard,
    enabled: Boolean,
    isTrump: Boolean,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val suitColor = if (card.suit.isRed) DangerCoral else Color(0xFF1A2238)
    val bgColor = if (enabled || highlighted) Color(0xFFF6F8FC) else Color(0xFFD5DCE8)
    val borderColor = when {
        highlighted -> ArenaEmerald
        enabled && isTrump -> RoyalGold
        enabled -> ElectricCyan
        else -> Color(0xFF8C9BB8)
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(if (highlighted || (enabled && isTrump)) 2.dp else 1.dp, borderColor),
        modifier = Modifier.size(width = 58.dp, height = 82.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                Text(
                    text = card.label,
                    fontSize = 14.sp,
                    color = suitColor,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = card.suit.symbol,
                fontSize = 24.sp,
                color = suitColor,
            )
            Spacer(Modifier.height(2.dp))
        }
    }
}
