package com.chesssolver.app.chess

/**
 * A chess move. UCI text (for example "e2e4" or "e7e8q") is available through [uci].
 */
data class Move(
    val from: Int,
    val to: Int,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastle: Boolean = false,
    val isDoublePawnPush: Boolean = false
) {
    val uci: String
        get() = buildString {
            append(squareName(from))
            append(squareName(to))
            promotion?.let { append(it.letter.lowercaseChar()) }
        }

    override fun toString(): String = uci
}

/**
 * Result of a game or position, in PGN notation.
 */
enum class GameResult(val pgn: String) {
    WHITE_WINS("1-0"),
    BLACK_WINS("0-1"),
    DRAW("1/2-1/2"),
    UNKNOWN("*")
}
