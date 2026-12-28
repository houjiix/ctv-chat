package com.chesssolver.app.chess

/**
 * Side to move on a chess board.
 */
enum class Color {
    WHITE,
    BLACK;

    val opponent: Color get() = if (this == WHITE) BLACK else WHITE
    val sign: Int get() = if (this == WHITE) 1 else -1
}

enum class PieceType(val letter: Char) {
    PAWN('P'),
    KNIGHT('N'),
    BISHOP('B'),
    ROOK('R'),
    QUEEN('Q'),
    KING('K')
}

data class Piece(val color: Color, val type: PieceType) {
    /** FEN character for this piece, upper case for White and lower case for Black. */
    val fenChar: Char
        get() = if (color == Color.WHITE) type.letter else type.letter.lowercaseChar()
}

const val FILES = "abcdefgh"

/** Square numbers run from 0 (a1) to 63 (h8). */
fun squareName(square: Int): String {
    if (square !in 0..63) return "??"
    return "${FILES[square and 7]}${(square ushr 3) + 1}"
}

fun squareFile(square: Int): Int = square and 7

fun squareRank(square: Int): Int = square ushr 3

fun square(file: Int, rank: Int): Int = rank * 8 + file

fun parseSquare(name: String): Int? {
    if (name.length != 2) return null
    val file = FILES.indexOf(name[0].lowercaseChar())
    val rank = name[1].digitToIntOrNull()?.minus(1) ?: return null
    if (file !in 0..7 || rank !in 0..7) return null
    return square(file, rank)
}

fun parsePieceType(letter: Char): PieceType? = when (letter.uppercaseChar()) {
    'P' -> PieceType.PAWN
    'N' -> PieceType.KNIGHT
    'B' -> PieceType.BISHOP
    'R' -> PieceType.ROOK
    'Q' -> PieceType.QUEEN
    'K' -> PieceType.KING
    else -> null
}
