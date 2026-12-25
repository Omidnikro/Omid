package com.example.ui.screens.games

/**
 * Pure Kotlin rules engine & lightweight AI for authentic 4-player Iranian Hokm (Court Piece).
 * Seats: 0 = You (South), 1 = Opponent Right (East), 2 = Partner (North), 3 = Opponent Left (West).
 * Teams: Team US = (0, 2), Team THEM = (1, 3).
 */
enum class HokmSuit(val symbol: String, val titleFa: String, val isRed: Boolean) {
    SPADES("♠", "پیک", false),
    HEARTS("♥", "دل", true),
    DIAMONDS("♦", "خشت", true),
    CLUBS("♣", "گشنیز", false),
}

data class HokmCard(
    val suit: HokmSuit,
    val rank: Int, // 2..14 (11=J, 12=Q, 13=K, 14=A)
) {
    val label: String
        get() = when (rank) {
            14 -> "A"
            13 -> "K"
            12 -> "Q"
            11 -> "J"
            else -> rank.toString()
        }

    val id: String get() = "${suit.name}_$rank"
}

data class PlayedCard(
    val seat: Int,
    val card: HokmCard,
)

enum class HokmPhase {
    CHOOSE_TRUMP,
    PLAYING,
    TRICK_DONE,
    ROUND_OVER,
}

data class HokmUiState(
    val phase: HokmPhase = HokmPhase.CHOOSE_TRUMP,
    val hands: List<List<HokmCard>> = emptyList(),
    val trump: HokmSuit? = null,
    val hakemSeat: Int = 0,
    val currentSeat: Int = 0,
    val trick: List<PlayedCard> = emptyList(),
    val usTricks: Int = 0,
    val themTricks: Int = 0,
    val usRounds: Int = 0,
    val themRounds: Int = 0,
    val lastTrickWinner: Int? = null,
    val statusTextFa: String = "۵ کارت اول را ببینید و حکم را انتخاب کنید",
    val roundMessageFa: String? = null,
) {
    val isUserTurn: Boolean get() = phase == HokmPhase.PLAYING && currentSeat == 0
    val leadSuit: HokmSuit? get() = trick.firstOrNull()?.card?.suit
}

object HokmEngine {

    private fun buildDeck(): List<HokmCard> {
        return HokmSuit.entries.flatMap { suit ->
            (2..14).map { rank -> HokmCard(suit, rank) }
        }.shuffled()
    }

    private fun sortHand(cards: List<HokmCard>): List<HokmCard> {
        return cards.sortedWith(compareBy<HokmCard> { it.suit.ordinal }.thenByDescending { it.rank })
    }

    fun startNewRound(
        hakemSeat: Int = 0,
        usRounds: Int = 0,
        themRounds: Int = 0,
    ): HokmUiState {
        val deck = buildDeck()
        val hands = List(4) { seat ->
            sortHand(deck.subList(seat * 13, (seat + 1) * 13))
        }
        return if (hakemSeat == 0) {
            HokmUiState(
                phase = HokmPhase.CHOOSE_TRUMP,
                hands = hands,
                trump = null,
                hakemSeat = 0,
                currentSeat = 0,
                usRounds = usRounds,
                themRounds = themRounds,
                statusTextFa = "شما حاکم هستید! از روی ۵ کارت اول، حکم را انتخاب کنید",
            )
        } else {
            val aiTrump = chooseAiTrump(hands[hakemSeat].take(5))
            HokmUiState(
                phase = HokmPhase.PLAYING,
                hands = hands,
                trump = aiTrump,
                hakemSeat = hakemSeat,
                currentSeat = hakemSeat,
                usRounds = usRounds,
                themRounds = themRounds,
                statusTextFa = "${seatNameFa(hakemSeat)} حاکم شد — حکم: ${aiTrump.titleFa} ${aiTrump.symbol}",
            )
        }
    }

    fun seatNameFa(seat: Int): String = when (seat) {
        0 -> "شما"
        1 -> "حریف راست"
        2 -> "یار شما"
        else -> "حریف چپ"
    }

    fun chooseTrump(state: HokmUiState, suit: HokmSuit): HokmUiState {
        if (state.phase != HokmPhase.CHOOSE_TRUMP) return state
        return state.copy(
            phase = HokmPhase.PLAYING,
            trump = suit,
            currentSeat = state.hakemSeat,
            statusTextFa = "حکم انتخاب شد: ${suit.titleFa} ${suit.symbol} — یک کارت بازی کنید",
        )
    }

    private fun chooseAiTrump(firstFive: List<HokmCard>): HokmSuit {
        return HokmSuit.entries.maxByOrNull { suit ->
            val matching = firstFive.filter { it.suit == suit }
            matching.size * 15 + matching.sumOf { it.rank }
        } ?: HokmSuit.SPADES
    }

    fun legalCards(state: HokmUiState, seat: Int): Set<String> {
        val hand = state.hands.getOrNull(seat).orEmpty()
        val lead = state.leadSuit ?: return hand.map { it.id }.toSet()
        val matching = hand.filter { it.suit == lead }
        return (if (matching.isNotEmpty()) matching else hand).map { it.id }.toSet()
    }

    fun determineTrickWinner(trick: List<PlayedCard>, trump: HokmSuit?): Int {
        if (trick.isEmpty()) return 0
        val lead = trick.first().card.suit
        var best = trick.first()
        for (i in 1 until trick.size) {
            val candidate = trick[i]
            val cTrump = candidate.card.suit == trump
            val bTrump = best.card.suit == trump
            val beats = when {
                cTrump && !bTrump -> true
                !cTrump && bTrump -> false
                candidate.card.suit == best.card.suit -> candidate.card.rank > best.card.rank
                candidate.card.suit == lead && best.card.suit != lead -> true
                else -> false
            }
            if (beats) best = candidate
        }
        return best.seat
    }

    fun playCard(state: HokmUiState, seat: Int, card: HokmCard): HokmUiState {
        if (state.phase != HokmPhase.PLAYING || state.currentSeat != seat) return state
        if (card.id !in legalCards(state, seat)) return state

        val newHands = state.hands.mapIndexed { idx, hand ->
            if (idx == seat) hand.filterNot { it.id == card.id } else hand
        }
        val newTrick = state.trick + PlayedCard(seat, card)

        if (newTrick.size < 4) {
            val nextSeat = (seat + 1) % 4
            return state.copy(
                hands = newHands,
                trick = newTrick,
                currentSeat = nextSeat,
                statusTextFa = if (nextSeat == 0) "نوبت شماست — کارت مناسب را لمس کنید" else "نوبت ${seatNameFa(nextSeat)}...",
            )
        }

        val winner = determineTrickWinner(newTrick, state.trump)
        val usWonTrick = winner % 2 == 0
        val nextUs = state.usTricks + if (usWonTrick) 1 else 0
        val nextThem = state.themTricks + if (!usWonTrick) 1 else 0

        return state.copy(
            phase = HokmPhase.TRICK_DONE,
            hands = newHands,
            trick = newTrick,
            usTricks = nextUs,
            themTricks = nextThem,
            lastTrickWinner = winner,
            statusTextFa = "${seatNameFa(winner)} این دست را برد!",
        )
    }

    fun finishTrick(state: HokmUiState): HokmUiState {
        if (state.phase != HokmPhase.TRICK_DONE) return state
        val winner = state.lastTrickWinner ?: 0

        if (state.usTricks >= 7 || state.themTricks >= 7) {
            val usWon = state.usTricks >= 7
            val isKot = (usWon && state.themTricks == 0) || (!usWon && state.usTricks == 0)
            val points = if (isKot) 2 else 1
            val msg = when {
                usWon && isKot -> "ما بُردیم! کُت کردید 🔥 (+۲ امتیاز)"
                usWon -> "تیم ما برنده این راند شد! (+۱ امتیاز)"
                isKot -> "حریف کُت کرد! (+۲ امتیاز برای حریف)"
                else -> "تیم حریف برنده این راند شد"
            }
            return state.copy(
                phase = HokmPhase.ROUND_OVER,
                usRounds = state.usRounds + if (usWon) points else 0,
                themRounds = state.themRounds + if (!usWon) points else 0,
                roundMessageFa = msg,
                statusTextFa = msg,
            )
        }

        return state.copy(
            phase = HokmPhase.PLAYING,
            trick = emptyList(),
            currentSeat = winner,
            statusTextFa = if (winner == 0) "نوبت شروع با شماست" else "شروع دست جدید با ${seatNameFa(winner)}...",
        )
    }

    fun pickAiCard(state: HokmUiState, seat: Int): HokmCard {
        val hand = state.hands[seat]
        val legal = hand.filter { it.id in legalCards(state, seat) }
        val trump = state.trump

        if (state.trick.isEmpty()) {
            // Lead with non-trump Ace/high card if available, else lowest card
            return legal.firstOrNull { it.suit != trump && it.rank == 14 }
                ?: legal.filter { it.suit != trump }.minByOrNull { it.rank }
                ?: legal.minByOrNull { it.rank }!!
        }

        val currentWinner = determineTrickWinner(state.trick, trump)
        val partnerWinning = (currentWinner % 2) == (seat % 2)
        if (partnerWinning) {
            // Don't waste high cards when partner is already winning
            return legal.filter { it.suit != trump }.minByOrNull { it.rank }
                ?: legal.minByOrNull { it.rank }!!
        }

        // Try to beat current trick cheaply
        val winningOptions = legal.filter { c ->
            determineTrickWinner(state.trick + PlayedCard(seat, c), trump) == seat
        }
        return winningOptions.filter { it.suit != trump }.minByOrNull { it.rank }
            ?: winningOptions.minByOrNull { it.rank }
            ?: legal.filter { it.suit != trump }.minByOrNull { it.rank }
            ?: legal.minByOrNull { it.rank }!!
    }
}
