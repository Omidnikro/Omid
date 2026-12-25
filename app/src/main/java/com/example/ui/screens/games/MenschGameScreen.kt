package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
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
fun MenschGameScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var state by remember { mutableStateOf(MenschUiState()) }

    fun colorFor(mc: MenschColor): Color = when (mc) {
        MenschColor.GREEN -> ArenaEmerald
        MenschColor.GOLD -> RoyalGold
        MenschColor.CYAN -> ElectricCyan
        MenschColor.CORAL -> DangerCoral
    }

    fun startMode(mode: MenschMode) {
        state = MenschUiState(
            mode = mode,
            pieces = MenschUiState.initialPieces(mode),
            statusTextFa = "نوبت ${mode.activeColors.first().titleFa} — تاس بریزید",
        )
    }

    fun triggerRoll() {
        if (state.winner != null || state.hasRolled || state.isRolling) return
        state = state.copy(isRolling = true, statusTextFa = "در حال انداختن تاس...")
    }

    // Handle quick dice roll reveal
    LaunchedEffect(state.isRolling) {
        if (state.isRolling) {
            delay(220L)
            val roll = MenschEngine.rollDice()
            state = MenschEngine.applyRoll(state, roll)
        }
    }

    // Auto-advance when a roll produced zero legal moves
    LaunchedEffect(state.hasRolled, state.movablePieceIds, state.winner) {
        if (state.winner == null && state.hasRolled && state.movablePieceIds.isEmpty()) {
            delay(650L)
            state = MenschEngine.advanceTurn(state)
        }
    }

    // Lightweight non-blocking AI turn driver
    LaunchedEffect(state.currentTurnIndex, state.hasRolled, state.isRolling, state.winner, state.mode) {
        if (state.winner != null || state.isCurrentHuman || state.isRolling) return@LaunchedEffect
        if (!state.hasRolled) {
            delay(450L)
            state = state.copy(isRolling = true, statusTextFa = "ربات ${state.currentColor.titleFa} تاس می‌اندازد...")
        } else if (state.movablePieceIds.isNotEmpty()) {
            delay(480L)
            val bestId = MenschEngine.pickBestAiMove(state)
            if (bestId != null) {
                state = MenschEngine.applyMove(state, bestId)
            }
        }
    }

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
                    modifier = Modifier.testTag("mensch_back_button"),
                ) {
                    Icon(
                        imageVector = ArenaIcons.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = "منچ کلاسیک",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                )
            }
            IconButton(
                onClick = { startMode(state.mode) },
                modifier = Modifier.testTag("mensch_restart_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "شروع دوباره",
                    tint = RoyalGold,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Mode Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MenschMode.entries) { mode ->
                val selected = state.mode == mode
                FilterChip(
                    selected = selected,
                    onClick = { startMode(mode) },
                    label = { Text(mode.titleFa, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ArenaEmerald.copy(alpha = 0.2f),
                        selectedLabelColor = ArenaEmerald,
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        // Status banner
        val turnAccent = colorFor(state.winner ?: state.currentColor)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = turnAccent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, turnAccent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = state.statusTextFa,
                style = MaterialTheme.typography.titleSmall,
                color = turnAccent,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }

        // 11x11 Classic Mensch Board on lightweight Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            val boardPieces = state.pieces
            val movableIds = state.movablePieceIds
            val canHumanTap = state.isCurrentHuman && state.hasRolled && state.winner == null

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceElevated)
                    .pointerInput(boardPieces, movableIds, canHumanTap) {
                        if (!canHumanTap) return@pointerInput
                        detectTapGestures { tap ->
                            val cell = size.width / 11f
                            val tappedCol = (tap.x / cell).toInt().coerceIn(0, 10)
                            val tappedRow = (tap.y / cell).toInt().coerceIn(0, 10)
                            val yardCounts = mutableMapOf<MenschColor, Int>()
                            val match = boardPieces.firstOrNull { p ->
                                val idx = if (p.step < 0) {
                                    val c = yardCounts.getOrDefault(p.color, 0)
                                    yardCounts[p.color] = c + 1
                                    c
                                } else 0
                                if (p.id !in movableIds) return@firstOrNull false
                                val (pc, pr) = MenschEngine.gridCoordForPiece(p, idx)
                                kotlin.math.abs(pc - tappedCol) <= 1 && kotlin.math.abs(pr - tappedRow) <= 1 &&
                                    pc == tappedCol && pr == tappedRow
                            } ?: boardPieces.firstOrNull { p ->
                                if (p.id !in movableIds) return@firstOrNull false
                                val idx = boardPieces.filter { it.color == p.color && it.step < 0 }.indexOf(p).coerceAtLeast(0)
                                val (pc, pr) = MenschEngine.gridCoordForPiece(p, idx)
                                val cx = (pc + 0.5f) * cell
                                val cy = (pr + 0.5f) * cell
                                kotlin.math.hypot(tap.x - cx, tap.y - cy) <= cell * 0.9f
                            }
                            if (match != null) {
                                state = MenschEngine.applyMove(state, match.id)
                            }
                        }
                    },
            ) {
                val cell = size.width / 11f
                val pad = cell * 0.08f
                val tileSize = Size(cell - pad * 2, cell - pad * 2)

                // Draw outer track tiles
                MenschEngine.LOOP_COORDS.forEachIndexed { idx, (col, row) ->
                    val startOwner = MenschColor.entries.firstOrNull { it.startOffset == idx }
                    val tileColor = startOwner?.let { colorFor(it).copy(alpha = 0.42f) }
                        ?: Color(0xFF23325A)
                    drawRoundRect(
                        color = tileColor,
                        topLeft = Offset(col * cell + pad, row * cell + pad),
                        size = tileSize,
                        cornerRadius = CornerRadius(cell * 0.2f, cell * 0.2f),
                    )
                    if (startOwner != null) {
                        drawRoundRect(
                            color = colorFor(startOwner),
                            topLeft = Offset(col * cell + pad, row * cell + pad),
                            size = tileSize,
                            cornerRadius = CornerRadius(cell * 0.2f, cell * 0.2f),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }

                // Draw finish lanes & yards
                MenschColor.entries.forEach { mc ->
                    val baseCol = colorFor(mc)
                    MenschEngine.FINISH_LANES.getValue(mc).forEach { (col, row) ->
                        drawRoundRect(
                            color = baseCol.copy(alpha = 0.26f),
                            topLeft = Offset(col * cell + pad, row * cell + pad),
                            size = tileSize,
                            cornerRadius = CornerRadius(cell * 0.2f, cell * 0.2f),
                        )
                        drawCircle(
                            color = baseCol.copy(alpha = 0.45f),
                            radius = cell * 0.14f,
                            center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell),
                        )
                    }
                    MenschEngine.HOME_YARDS.getValue(mc).forEach { (col, row) ->
                        drawCircle(
                            color = baseCol.copy(alpha = 0.22f),
                            radius = cell * 0.42f,
                            center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell),
                        )
                        drawCircle(
                            color = baseCol.copy(alpha = 0.55f),
                            radius = cell * 0.42f,
                            center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell),
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }
                }

                // Center diamond star
                drawCircle(
                    color = RoyalGold.copy(alpha = 0.22f),
                    radius = cell * 0.45f,
                    center = Offset(5.5f * cell, 5.5f * cell),
                )

                // Draw pieces
                val yardIndices = mutableMapOf<MenschColor, Int>()
                boardPieces.forEach { p ->
                    val yi = if (p.step < 0) {
                        val c = yardIndices.getOrDefault(p.color, 0)
                        yardIndices[p.color] = c + 1
                        c
                    } else 0
                    val (col, row) = MenschEngine.gridCoordForPiece(p, yi)
                    val center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell)
                    val pColor = colorFor(p.color)
                    val isMovable = p.id in movableIds && canHumanTap

                    if (isMovable) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.85f),
                            radius = cell * 0.46f,
                            center = center,
                            style = Stroke(width = 3.dp.toPx()),
                        )
                    }
                    // Shadow + token body + bright specular dot
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.35f),
                        radius = cell * 0.34f,
                        center = Offset(center.x, center.y + 2f),
                    )
                    drawCircle(
                        color = pColor,
                        radius = cell * 0.33f,
                        center = center,
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = cell * 0.33f,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.45f),
                        radius = cell * 0.1f,
                        center = Offset(center.x - cell * 0.08f, center.y - cell * 0.08f),
                    )
                }
            }
        }

        // Bottom Dice Bar
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = turnAccent.copy(alpha = 0.4f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                DiceFaceBox(value = state.diceValue, accent = turnAccent)

                Spacer(Modifier.width(12.dp))

                if (state.winner != null) {
                    Button(
                        onClick = { startMode(state.mode) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArenaEmerald,
                            contentColor = ObsidianBg,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mensch_play_again_button"),
                    ) {
                        Text("بازی مجدد", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = ::triggerRoll,
                        enabled = state.isCurrentHuman && !state.hasRolled && !state.isRolling,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = turnAccent,
                            contentColor = ObsidianBg,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mensch_roll_dice_button"),
                    ) {
                        Text(
                            text = when {
                                !state.isCurrentHuman -> "نوبت ربات..."
                                state.hasRolled && state.movablePieceIds.isNotEmpty() -> "مهره را انتخاب کنید"
                                state.isRolling -> "در حال چرخش..."
                                else -> "انداختن تاس"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiceFaceBox(value: Int?, accent: Color) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(2.dp, accent.copy(alpha = 0.7f)),
        modifier = Modifier.size(56.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (value == null) {
                Text(
                    text = "?",
                    style = MaterialTheme.typography.titleLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Canvas(modifier = Modifier.size(38.dp)) {
                    val w = size.width
                    val h = size.height
                    val r = w * 0.11f
                    val pts = when (value) {
                        1 -> listOf(0.5f to 0.5f)
                        2 -> listOf(0.25f to 0.25f, 0.75f to 0.75f)
                        3 -> listOf(0.25f to 0.25f, 0.5f to 0.5f, 0.75f to 0.75f)
                        4 -> listOf(0.25f to 0.25f, 0.75f to 0.25f, 0.25f to 0.75f, 0.75f to 0.75f)
                        5 -> listOf(0.25f to 0.25f, 0.75f to 0.25f, 0.5f to 0.5f, 0.25f to 0.75f, 0.75f to 0.75f)
                        else -> listOf(0.25f to 0.2f, 0.75f to 0.2f, 0.25f to 0.5f, 0.75f to 0.5f, 0.25f to 0.8f, 0.75f to 0.8f)
                    }
                    pts.forEach { (px, py) ->
                        drawCircle(color = accent, radius = r, center = Offset(w * px, h * py))
                    }
                }
            }
        }
    }
}
