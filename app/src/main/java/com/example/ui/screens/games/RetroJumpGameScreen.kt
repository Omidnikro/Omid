package com.example.ui.screens.games

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LtrMonoText
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaIcons
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalGold
import kotlin.random.Random

/**
 * Ultra-lightweight retro LCD/Nokia-inspired side-scrolling platformer.
 * Virtual coordinate space: 16 units wide x 10 units tall. Runs strictly when visible.
 */
private const val WORLD_H = 10f
private const val GROUND_Y = 8.4f
private const val HERO_W = 0.72f
private const val HERO_H = 0.88f
private const val GRAVITY = 28f
private const val JUMP_VEL = -12.4f
private const val MOVE_SPEED = 5.6f

private class RetroObstacle(
    var x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val isPipe: Boolean,
)

private class RetroCoin(
    var x: Float,
    val y: Float,
    var collected: Boolean = false,
)

private class RetroEnemy(
    var x: Float,
    val y: Float,
    var dir: Float = -1f,
    var minX: Float,
    var maxX: Float,
    var alive: Boolean = true,
)

private class RetroWorld {
    var heroX = 2.0f
    var heroY = GROUND_Y - HERO_H
    var heroVy = 0f
    var onGround = true
    var facingRight = true
    var cameraX = 0f
    var score = 0
    var coinsCollected = 0
    var gameOver = false
    var nextChunkX = 9.0f
    var walkTick = 0f

    val obstacles = ArrayList<RetroObstacle>(16)
    val coins = ArrayList<RetroCoin>(24)
    val enemies = ArrayList<RetroEnemy>(10)

    init {
        reset()
    }

    fun reset() {
        heroX = 2.0f
        heroY = GROUND_Y - HERO_H
        heroVy = 0f
        onGround = true
        facingRight = true
        cameraX = 0f
        score = 0
        coinsCollected = 0
        gameOver = false
        nextChunkX = 8.5f
        walkTick = 0f
        obstacles.clear()
        coins.clear()
        enemies.clear()
        ensureChunksAhead()
    }

    fun ensureChunksAhead() {
        while (nextChunkX < cameraX + 26f) {
            val pattern = Random.nextInt(3)
            when (pattern) {
                0 -> {
                    // Classic green pipe + coin arc
                    val pipeH = if (Random.nextBoolean()) 1.5f else 1.9f
                    obstacles.add(RetroObstacle(nextChunkX, GROUND_Y - pipeH, 1.15f, pipeH, isPipe = true))
                    coins.add(RetroCoin(nextChunkX - 0.6f, GROUND_Y - pipeH - 0.9f))
                    coins.add(RetroCoin(nextChunkX + 0.55f, GROUND_Y - pipeH - 1.35f))
                    coins.add(RetroCoin(nextChunkX + 1.7f, GROUND_Y - pipeH - 0.9f))
                    nextChunkX += 5.4f
                }
                1 -> {
                    // Floating brick ledge + enemy underneath
                    val blockY = GROUND_Y - 2.3f
                    obstacles.add(RetroObstacle(nextChunkX, blockY, 2.8f, 0.55f, isPipe = false))
                    coins.add(RetroCoin(nextChunkX + 0.6f, blockY - 0.85f))
                    coins.add(RetroCoin(nextChunkX + 1.4f, blockY - 0.85f))
                    coins.add(RetroCoin(nextChunkX + 2.2f, blockY - 0.85f))
                    enemies.add(
                        RetroEnemy(
                            x = nextChunkX + 1.6f,
                            y = GROUND_Y - 0.62f,
                            minX = nextChunkX - 0.6f,
                            maxX = nextChunkX + 3.4f,
                        )
                    )
                    nextChunkX += 6.2f
                }
                else -> {
                    // Low pipe + patrolling bug
                    obstacles.add(RetroObstacle(nextChunkX, GROUND_Y - 1.35f, 1.05f, 1.35f, isPipe = true))
                    enemies.add(
                        RetroEnemy(
                            x = nextChunkX + 2.9f,
                            y = GROUND_Y - 0.62f,
                            minX = nextChunkX + 1.25f,
                            maxX = nextChunkX + 4.8f,
                        )
                    )
                    coins.add(RetroCoin(nextChunkX + 2.6f, GROUND_Y - 1.65f))
                    coins.add(RetroCoin(nextChunkX + 3.4f, GROUND_Y - 1.65f))
                    nextChunkX += 6.0f
                }
            }
        }
        // Trim entities scrolled far behind to keep memory flat
        val cullX = cameraX - 5f
        obstacles.removeAll { it.x + it.w < cullX }
        coins.removeAll { it.collected || it.x < cullX }
        enemies.removeAll { !it.alive || it.x < cullX }
    }

    fun step(dt: Float, leftPressed: Boolean, rightPressed: Boolean, jumpPressed: Boolean) {
        if (gameOver) return

        val vx = when {
            rightPressed && !leftPressed -> {
                facingRight = true
                MOVE_SPEED
            }
            leftPressed && !rightPressed -> {
                facingRight = false
                -MOVE_SPEED
            }
            else -> 0f
        }
        if (vx != 0f && onGround) walkTick += dt * 12f

        // Horizontal motion + obstacle collision
        val prevX = heroX
        heroX = (heroX + vx * dt).coerceAtLeast(cameraX + 0.35f)
        for (o in obstacles) {
            if (overlaps(heroX, heroY, HERO_W, HERO_H, o.x, o.y, o.w, o.h)) {
                heroX = prevX
                break
            }
        }

        // Jump
        if (jumpPressed && onGround) {
            heroVy = JUMP_VEL
            onGround = false
        }

        // Vertical motion + ground/platform landing
        heroVy += GRAVITY * dt
        val prevBottom = heroY + HERO_H
        heroY += heroVy * dt
        onGround = false

        for (o in obstacles) {
            if (overlaps(heroX, heroY, HERO_W, HERO_H, o.x, o.y, o.w, o.h)) {
                if (heroVy >= 0f && prevBottom <= o.y + 0.32f) {
                    heroY = o.y - HERO_H
                    heroVy = 0f
                    onGround = true
                } else if (heroVy < 0f && heroY >= o.y + o.h - 0.32f) {
                    heroY = o.y + o.h
                    heroVy = 0f
                }
            }
        }

        if (heroY + HERO_H >= GROUND_Y) {
            heroY = GROUND_Y - HERO_H
            heroVy = 0f
            onGround = true
        }

        // Coins
        for (c in coins) {
            if (!c.collected && overlaps(heroX, heroY, HERO_W, HERO_H, c.x - 0.3f, c.y - 0.3f, 0.6f, 0.6f)) {
                c.collected = true
                coinsCollected++
                score += 10
            }
        }

        // Enemies
        for (e in enemies) {
            if (!e.alive) continue
            e.x += e.dir * 1.9f * dt
            if (e.x < e.minX) e.dir = 1f
            if (e.x > e.maxX) e.dir = -1f

            if (overlaps(heroX, heroY, HERO_W, HERO_H, e.x, e.y, 0.68f, 0.62f)) {
                val stomping = heroVy > 0.5f && prevBottom <= e.y + 0.36f
                if (stomping) {
                    e.alive = false
                    heroVy = JUMP_VEL * 0.68f
                    score += 25
                } else {
                    gameOver = true
                }
            }
        }

        // Camera forward scrolling & distance score
        val desiredCam = heroX - 4.2f
        if (desiredCam > cameraX) {
            val delta = desiredCam - cameraX
            cameraX = desiredCam
            score += (delta * 2f).toInt()
        }

        ensureChunksAhead()
    }

    private fun overlaps(
        ax: Float, ay: Float, aw: Float, ah: Float,
        bx: Float, by: Float, bw: Float, bh: Float,
    ): Boolean {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by
    }
}

@Composable
fun RetroJumpGameScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("omidnikro_games", Context.MODE_PRIVATE) }
    var bestScore by remember { mutableIntStateOf(prefs.getInt("retro_best_score", 0)) }

    val world = remember { RetroWorld() }
    var frameTick by remember { mutableIntStateOf(0) }
    var leftHeld by remember { mutableStateOf(false) }
    var rightHeld by remember { mutableStateOf(false) }
    var jumpHeld by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }

    fun restart() {
        world.reset()
        leftHeld = false
        rightHeld = false
        jumpHeld = false
        isGameOver = false
        frameTick++
    }

    // Runs ONLY while game screen is mounted and active
    LaunchedEffect(isGameOver) {
        if (isGameOver) return@LaunchedEffect
        var lastNanos = 0L
        while (!world.gameOver) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = now
                world.step(dt, leftHeld, rightHeld, jumpHeld)
                if (world.score > bestScore) {
                    bestScore = world.score
                    prefs.edit().putInt("retro_best_score", bestScore).apply()
                }
                if (world.gameOver) {
                    isGameOver = true
                }
                frameTick++
            }
        }
    }

    // Classic Nokia monochrome-green LCD palette accents mixed with crisp contrast
    val lcdBg = Color(0xFF9BBB86)
    val lcdDark = Color(0xFF1E2D1A)
    val lcdMid = Color(0xFF476339)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    modifier = Modifier.testTag("retro_back_button"),
                ) {
                    Icon(
                        imageVector = ArenaIcons.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "جهش رترو",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "سبک نوکیای کلاسیک قدیمی",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoyalGold,
                    )
                }
            }
            IconButton(
                onClick = ::restart,
                modifier = Modifier.testTag("retro_restart_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "شروع دوباره",
                    tint = RoyalGold,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Score strip
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                LtrMonoText(
                    text = "SCORE: ${world.score}",
                    color = ArenaEmerald,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                LtrMonoText(
                    text = "BEST: $bestScore",
                    color = RoyalGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Retro LCD Screen Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(lcdDark)
                .padding(6.dp)
                .clip(RoundedCornerShape(12.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Depend on frameTick so only this Canvas redraws at 60fps
                val tick = frameTick
                val unit = size.height / WORLD_H
                val camX = world.cameraX

                // Background sky
                drawRect(color = lcdBg)

                // Subtle pixel clouds
                val cloudBase = -(camX * 0.25f) % 8f
                for (i in -1..4) {
                    val cx = (cloudBase + i * 5.2f) * unit
                    drawRoundRect(
                        color = lcdMid.copy(alpha = 0.16f),
                        topLeft = Offset(cx, 1.3f * unit),
                        size = Size(2.2f * unit, 0.5f * unit),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                    drawRoundRect(
                        color = lcdMid.copy(alpha = 0.16f),
                        topLeft = Offset(cx + 0.5f * unit, 0.95f * unit),
                        size = Size(1.1f * unit, 0.45f * unit),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                }

                // Ground strip with retro brick ticks
                drawRect(
                    color = lcdDark,
                    topLeft = Offset(0f, GROUND_Y * unit),
                    size = Size(size.width, size.height - GROUND_Y * unit),
                )
                val brickStep = 1.0f * unit
                val brickOffset = -(camX * unit) % brickStep
                var bx = brickOffset - brickStep
                while (bx < size.width) {
                    drawRect(
                        color = lcdMid,
                        topLeft = Offset(bx + 2f, GROUND_Y * unit + 4f),
                        size = Size(brickStep - 6f, 0.55f * unit),
                    )
                    bx += brickStep
                }

                // Obstacles (pipes and floating brick blocks)
                for (o in world.obstacles) {
                    val sx = (o.x - camX) * unit
                    val sy = o.y * unit
                    val sw = o.w * unit
                    val sh = o.h * unit
                    if (sx + sw < 0f || sx > size.width) continue

                    if (o.isPipe) {
                        drawRect(color = lcdMid, topLeft = Offset(sx + sw * 0.08f, sy + 0.35f * unit), size = Size(sw * 0.84f, sh))
                        drawRect(color = lcdDark, topLeft = Offset(sx, sy), size = Size(sw, 0.38f * unit))
                        drawRect(color = lcdBg.copy(alpha = 0.35f), topLeft = Offset(sx + sw * 0.2f, sy + 0.4f * unit), size = Size(sw * 0.12f, sh - 0.4f * unit))
                    } else {
                        drawRect(color = lcdDark, topLeft = Offset(sx, sy), size = Size(sw, sh))
                        drawRect(color = lcdMid, topLeft = Offset(sx + 3f, sy + 3f), size = Size(sw - 6f, sh - 6f))
                    }
                }

                // Coins
                val pulse = if ((tick / 12) % 2 == 0) 0.26f else 0.18f
                for (c in world.coins) {
                    if (c.collected) continue
                    val cx = (c.x - camX) * unit
                    val cy = c.y * unit
                    if (cx < -unit || cx > size.width + unit) continue
                    drawRoundRect(
                        color = lcdDark,
                        topLeft = Offset(cx - pulse * unit, cy - 0.28f * unit),
                        size = Size(pulse * 2f * unit, 0.56f * unit),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                }

                // Enemies
                for (e in world.enemies) {
                    if (!e.alive) continue
                    val ex = (e.x - camX) * unit
                    val ey = e.y * unit
                    if (ex < -unit || ex > size.width + unit) continue
                    drawRoundRect(
                        color = lcdDark,
                        topLeft = Offset(ex, ey),
                        size = Size(0.68f * unit, 0.5f * unit),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                    drawRect(color = lcdBg, topLeft = Offset(ex + 0.14f * unit, ey + 0.16f * unit), size = Size(0.11f * unit, 0.11f * unit))
                    drawRect(color = lcdBg, topLeft = Offset(ex + 0.43f * unit, ey + 0.16f * unit), size = Size(0.11f * unit, 0.11f * unit))
                    val footOff = if ((tick / 8) % 2 == 0) 0f else 0.08f * unit
                    drawRect(color = lcdDark, topLeft = Offset(ex + 0.06f * unit, ey + 0.48f * unit), size = Size(0.2f * unit, 0.14f * unit - footOff * 0.3f))
                    drawRect(color = lcdDark, topLeft = Offset(ex + 0.42f * unit, ey + 0.48f * unit), size = Size(0.2f * unit, 0.14f * unit + footOff * 0.3f))
                }

                // Pixel Hero
                val hx = (world.heroX - camX) * unit
                val hy = world.heroY * unit
                val hw = HERO_W * unit
                val hh = HERO_H * unit
                // Cap + head
                drawRect(color = lcdDark, topLeft = Offset(hx + hw * 0.06f, hy), size = Size(hw * 0.88f, hh * 0.22f))
                drawRect(color = lcdMid, topLeft = Offset(hx + hw * 0.12f, hy + hh * 0.22f), size = Size(hw * 0.76f, hh * 0.26f))
                // Eye
                val eyeX = if (world.facingRight) hx + hw * 0.62f else hx + hw * 0.24f
                drawRect(color = lcdDark, topLeft = Offset(eyeX, hy + hh * 0.28f), size = Size(hw * 0.14f, hh * 0.12f))
                // Torso
                drawRect(color = lcdDark, topLeft = Offset(hx + hw * 0.14f, hy + hh * 0.48f), size = Size(hw * 0.72f, hh * 0.32f))
                // Legs with simple walk bob
                val stride = if (world.onGround && (leftHeld || rightHeld) && (world.walkTick.toInt() % 2 == 0)) 0.09f * hw else 0f
                drawRect(color = lcdDark, topLeft = Offset(hx + hw * 0.14f + stride, hy + hh * 0.8f), size = Size(hw * 0.26f, hh * 0.2f))
                drawRect(color = lcdDark, topLeft = Offset(hx + hw * 0.60f - stride, hy + hh * 0.8f), size = Size(hw * 0.26f, hh * 0.2f))
            }

            if (isGameOver) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "پایان بازی!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = DangerCoral,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "امتیاز شما: ${world.score}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Button(
                            onClick = ::restart,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArenaEmerald,
                                contentColor = ObsidianBg,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("retro_play_again_button"),
                        ) {
                            Text("شروع مجدد", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Big, easy Nokia-style thumb controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HoldButton(
                    label = "◄",
                    active = leftHeld,
                    accent = RoyalGold,
                    onHoldChange = { leftHeld = it },
                    modifier = Modifier.testTag("retro_left_button"),
                )
                HoldButton(
                    label = "►",
                    active = rightHeld,
                    accent = RoyalGold,
                    onHoldChange = { rightHeld = it },
                    modifier = Modifier.testTag("retro_right_button"),
                )
            }
            HoldButton(
                label = "پرش ▲",
                active = jumpHeld,
                accent = ArenaEmerald,
                widthDp = 124,
                onHoldChange = { jumpHeld = it },
                modifier = Modifier.testTag("retro_jump_button"),
            )
        }
    }
}

@Composable
private fun HoldButton(
    label: String,
    active: Boolean,
    accent: Color,
    widthDp: Int = 78,
    onHoldChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (active) accent.copy(alpha = 0.34f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, if (active) accent else accent.copy(alpha = 0.45f)),
        modifier = modifier
            .size(width = widthDp.dp, height = 68.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onHoldChange(true)
                    waitForUpOrCancellation()
                    onHoldChange(false)
                }
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (active) Color.White else accent,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
