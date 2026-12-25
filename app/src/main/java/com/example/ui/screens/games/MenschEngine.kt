package com.example.ui.screens.games

import kotlin.random.Random

/**
 * Pure Kotlin state & rules engine for classic 4-color Mensch (Ludo).
 * Lightweight, allocation-minimal, zero Android framework dependencies.
 */
enum class MenschColor(val titleFa: String, val startOffset: Int) {
    GREEN("سبز", 0),     // Human player by default
    GOLD("طلایی", 10),
    CYAN("آبی", 20),
    CORAL("قرمز", 30),
}

enum class MenschMode(val titleFa: String, val humanCount: Int, val activeColors: List<MenschColor>) {
    VS_AI_2("۱ به ۱ با ربات", 1, listOf(MenschColor.GREEN, MenschColor.CYAN)),
    VS_AI_4("۴ نفره با ربات", 1, listOf(MenschColor.GREEN, MenschColor.GOLD, MenschColor.CYAN, MenschColor.CORAL)),
    LOCAL_2("۲ نفره روی گوشی", 2, listOf(MenschColor.GREEN, MenschColor.CYAN)),
    LOCAL_4("۴ نفره روی گوشی", 4, listOf(MenschColor.GREEN, MenschColor.GOLD, MenschColor.CYAN, MenschColor.CORAL)),
}

/**
 * Position encoding for a piece:
 * -1 = home yard (needs 6 to exit)
 * 0..39 = steps travelled on the main 40-square outer loop (converted to global index by (startOffset + pos) % 40)
 * 40..43 = private home finish lane (4 safe slots, 0..3)
 */
data class MenschPiece(
    val id: Int,
    val color: MenschColor,
    val step: Int = -1,
)

data class MenschUiState(
    val mode: MenschMode = MenschMode.VS_AI_2,
    val pieces: List<MenschPiece> = initialPieces(MenschMode.VS_AI_2),
    val currentTurnIndex: Int = 0,
    val diceValue: Int? = null,
    val hasRolled: Boolean = false,
    val isRolling: Boolean = false,
    val movablePieceIds: Set<Int> = emptySet(),
    val consecutiveSixes: Int = 0,
    val winner: MenschColor? = null,
    val statusTextFa: String = "نوبت سبز — تاس بریزید",
) {
    val activeColors: List<MenschColor> get() = mode.activeColors
    val currentColor: MenschColor get() = activeColors[currentTurnIndex % activeColors.size]
    val isCurrentHuman: Boolean get() = currentTurnIndex < mode.humanCount

    companion object {
        const val TRACK_LEN = 40
        const val FINISH_LEN = 4
        const val MAX_STEP = TRACK_LEN + FINISH_LEN - 1 // 43

        fun initialPieces(mode: MenschMode): List<MenschPiece> {
            var nextId = 0
            return mode.activeColors.flatMap { color ->
                List(4) { MenschPiece(id = nextId++, color = color, step = -1) }
            }
        }
    }
}

object MenschEngine {

    /**
     * Canonical 40-tile cross loop coordinates on an 11x11 grid (0..10).
     * Mirrors classic wooden Iranian Mensch board layout.
     */
    val LOOP_COORDS: List<Pair<Int, Int>> = listOf(
        // Green start at (4, 10) going up-left around the cross clockwise
        4 to 10, 4 to 9, 4 to 8, 4 to 7, 4 to 6,
        3 to 6, 2 to 6, 1 to 6, 0 to 6, 0 to 5,
        // Gold start at (0, 4)
        0 to 4, 1 to 4, 2 to 4, 3 to 4, 4 to 4,
        4 to 3, 4 to 2, 4 to 1, 4 to 0, 5 to 0,
        // Cyan start at (6, 0)
        6 to 0, 6 to 1, 6 to 2, 6 to 3, 6 to 4,
        7 to 4, 8 to 4, 9 to 4, 10 to 4, 10 to 5,
        // Coral start at (10, 6)
        10 to 6, 9 to 6, 8 to 6, 7 to 6, 6 to 6,
        6 to 7, 6 to 8, 6 to 9, 6 to 10, 5 to 10,
    )

    val HOME_YARDS: Map<MenschColor, List<Pair<Int, Int>>> = mapOf(
        MenschColor.GREEN to listOf(1 to 8, 2 to 8, 1 to 9, 2 to 9),
        MenschColor.GOLD to listOf(1 to 1, 2 to 1, 1 to 2, 2 to 2),
        MenschColor.CYAN to listOf(8 to 1, 9 to 1, 8 to 2, 9 to 2),
        MenschColor.CORAL to listOf(8 to 8, 9 to 8, 8 to 9, 9 to 9),
    )

    val FINISH_LANES: Map<MenschColor, List<Pair<Int, Int>>> = mapOf(
        MenschColor.GREEN to listOf(5 to 9, 5 to 8, 5 to 7, 5 to 6),
        MenschColor.GOLD to listOf(1 to 5, 2 to 5, 3 to 5, 4 to 5),
        MenschColor.CYAN to listOf(5 to 1, 5 to 2, 5 to 3, 5 to 4),
        MenschColor.CORAL to listOf(9 to 5, 8 to 5, 7 to 5, 6 to 5),
    )

    fun gridCoordForPiece(piece: MenschPiece, yardIndex: Int): Pair<Int, Int> {
        return when {
            piece.step < 0 -> HOME_YARDS.getValue(piece.color)[yardIndex.coerceIn(0, 3)]
            piece.step < MenschUiState.TRACK_LEN -> {
                val globalIdx = (piece.color.startOffset + piece.step) % MenschUiState.TRACK_LEN
                LOOP_COORDS[globalIdx]
            }
            else -> {
                val laneIdx = (piece.step - MenschUiState.TRACK_LEN).coerceIn(0, MenschUiState.FINISH_LEN - 1)
                FINISH_LANES.getValue(piece.color)[laneIdx]
            }
        }
    }

    fun globalTrackIndex(piece: MenschPiece): Int? {
        if (piece.step < 0 || piece.step >= MenschUiState.TRACK_LEN) return null
        return (piece.color.startOffset + piece.step) % MenschUiState.TRACK_LEN
    }

    fun computeMovablePieceIds(state: MenschUiState, dice: Int): Set<Int> {
        val color = state.currentColor
        val myPieces = state.pieces.filter { it.color == color }
        val occupiedOwnFinish = myPieces.filter { it.step >= MenschUiState.TRACK_LEN }.map { it.step }.toSet()
        val occupiedOwnLoop = myPieces.filter { it.step in 0 until MenschUiState.TRACK_LEN }.map { it.step }.toSet()

        return myPieces.filter { piece ->
            when {
                piece.step < 0 -> {
                    dice == 6 && !occupiedOwnLoop.contains(0)
                }
                else -> {
                    val target = piece.step + dice
                    if (target > MenschUiState.MAX_STEP) {
                        false
                    } else if (target < MenschUiState.TRACK_LEN) {
                        !occupiedOwnLoop.contains(target)
                    } else {
                        !occupiedOwnFinish.contains(target)
                    }
                }
            }
        }.map { it.id }.toSet()
    }

    fun rollDice(): Int = Random.nextInt(1, 7)

    fun applyRoll(state: MenschUiState, dice: Int): MenschUiState {
        if (state.winner != null) return state
        val movable = computeMovablePieceIds(state, dice)
        val extraSixCount = if (dice == 6) state.consecutiveSixes + 1 else 0
        if (extraSixCount >= 3) {
            return advanceTurn(
                state.copy(
                    diceValue = dice,
                    hasRolled = false,
                    isRolling = false,
                    movablePieceIds = emptySet(),
                    consecutiveSixes = 0,
                ),
                prefixFa = "سه ۶ پشت سر هم! نوبت ${state.currentColor.titleFa} سوخت.",
            )
        }

        if (movable.isEmpty()) {
            return state.copy(
                diceValue = dice,
                hasRolled = true,
                isRolling = false,
                movablePieceIds = emptySet(),
                consecutiveSixes = extraSixCount,
                statusTextFa = "حرکتی برای ${state.currentColor.titleFa} نیست (تاس: $dice)",
            )
        }

        return state.copy(
            diceValue = dice,
            hasRolled = true,
            isRolling = false,
            movablePieceIds = movable,
            consecutiveSixes = extraSixCount,
            statusTextFa = "مهره روشن را لمس کنید (${state.currentColor.titleFa} • تاس: $dice)",
        )
    }

    fun applyMove(state: MenschUiState, pieceId: Int): MenschUiState {
        val dice = state.diceValue ?: return state
        if (pieceId !in state.movablePieceIds || state.winner != null) return state

        val moving = state.pieces.firstOrNull { it.id == pieceId } ?: return state
        val newStep = if (moving.step < 0) 0 else moving.step + dice
        val movedPiece = moving.copy(step = newStep)
        val newGlobalIdx = globalTrackIndex(movedPiece)

        var capturedText = ""
        val updatedPieces = state.pieces.map { p ->
            when {
                p.id == pieceId -> movedPiece
                newGlobalIdx != null && p.color != movedPiece.color && globalTrackIndex(p) == newGlobalIdx -> {
                    capturedText = " • مهره ${p.color.titleFa} زده شد!"
                    p.copy(step = -1)
                }
                else -> p
            }
        }

        val myFinishedCount = updatedPieces.count { it.color == moving.color && it.step >= MenschUiState.TRACK_LEN }
        if (myFinishedCount == 4) {
            return state.copy(
                pieces = updatedPieces,
                hasRolled = false,
                movablePieceIds = emptySet(),
                winner = moving.color,
                statusTextFa = "تبریک! تیم ${moving.color.titleFa} برنده بازی شد 🎉",
            )
        }

        val extraTurn = dice == 6
        return if (extraTurn) {
            state.copy(
                pieces = updatedPieces,
                hasRolled = false,
                movablePieceIds = emptySet(),
                statusTextFa = "جایزه ۶! دوباره تاس بریزید (${moving.color.titleFa})$capturedText",
            )
        } else {
            advanceTurn(
                state.copy(
                    pieces = updatedPieces,
                    hasRolled = false,
                    movablePieceIds = emptySet(),
                    consecutiveSixes = 0,
                ),
                prefixFa = capturedText.removePrefix(" • "),
            )
        }
    }

    fun advanceTurn(state: MenschUiState, prefixFa: String = ""): MenschUiState {
        val nextIndex = (state.currentTurnIndex + 1) % state.activeColors.size
        val nextColor = state.activeColors[nextIndex]
        val base = "نوبت ${nextColor.titleFa}"
        return state.copy(
            currentTurnIndex = nextIndex,
            hasRolled = false,
            isRolling = false,
            movablePieceIds = emptySet(),
            consecutiveSixes = 0,
            statusTextFa = if (prefixFa.isNotBlank()) "$prefixFa • $base" else "$base — تاس بریزید",
        )
    }

    /** Smart greedy AI picker: prioritizes captures, exiting home on 6, finishing lane, and advancing furthest piece. */
    fun pickBestAiMove(state: MenschUiState): Int? {
        val dice = state.diceValue ?: return null
        val candidates = state.pieces.filter { it.id in state.movablePieceIds }
        if (candidates.isEmpty()) return null

        return candidates.maxByOrNull { piece ->
            val newStep = if (piece.step < 0) 0 else piece.step + dice
            val targetGlobal = if (newStep < MenschUiState.TRACK_LEN) {
                (piece.color.startOffset + newStep) % MenschUiState.TRACK_LEN
            } else null

            val capturesOpponent = targetGlobal != null && state.pieces.any {
                it.color != piece.color && globalTrackIndex(it) == targetGlobal
            }
            val entersHome = newStep >= MenschUiState.TRACK_LEN && piece.step < MenschUiState.TRACK_LEN
            val exitsYard = piece.step < 0

            var score = newStep * 2
            if (capturesOpponent) score += 100
            if (entersHome) score += 60
            if (exitsYard) score += 45
            score
        }?.id
    }
}
