package com.chesssolver.app.analysis

import com.chesssolver.app.chess.Color
import com.chesssolver.app.chess.PieceType
import com.chesssolver.app.chess.Position
import com.chesssolver.app.chess.squareFile

/**
 * Classical static evaluation in centipawns:
 * material, piece-square tables, bishop pair and simple pawn structure.
 *
 * The tables are based on the widely published "simplified evaluation
 * function" by Tomasz Michniewski (public chess programming reference).
 */
object Evaluation {

    const val MATE_SCORE = 1_000_000

    fun pieceValue(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 100
        PieceType.KNIGHT -> 320
        PieceType.BISHOP -> 330
        PieceType.ROOK -> 500
        PieceType.QUEEN -> 900
        PieceType.KING -> 0
    }

    /** Build a 64-square table from rows written from rank 8 down to rank 1. */
    private fun table(vararg rows: IntArray): IntArray {
        require(rows.size == 8 && rows.all { it.size == 8 })
        val out = IntArray(64)
        for (rank in 0..7) {
            val row = rows[7 - rank]
            for (file in 0..7) {
                out[rank * 8 + file] = row[file]
            }
        }
        return out
    }

    private val PAWN_TABLE = table(
        intArrayOf(0, 0, 0, 0, 0, 0, 0, 0),
        intArrayOf(50, 50, 50, 50, 50, 50, 50, 50),
        intArrayOf(10, 10, 20, 30, 30, 20, 10, 10),
        intArrayOf(5, 5, 10, 25, 25, 10, 5, 5),
        intArrayOf(0, 0, 0, 20, 20, 0, 0, 0),
        intArrayOf(5, -5, -10, 0, 0, -10, -5, 5),
        intArrayOf(5, 10, 10, -20, -20, 10, 10, 5),
        intArrayOf(0, 0, 0, 0, 0, 0, 0, 0)
    )

    private val KNIGHT_TABLE = table(
        intArrayOf(-50, -40, -30, -30, -30, -30, -40, -50),
        intArrayOf(-40, -20, 0, 0, 0, 0, -20, -40),
        intArrayOf(-30, 0, 10, 15, 15, 10, 0, -30),
        intArrayOf(-30, 5, 15, 20, 20, 15, 5, -30),
        intArrayOf(-30, 0, 15, 20, 20, 15, 0, -30),
        intArrayOf(-30, 5, 10, 15, 15, 10, 5, -30),
        intArrayOf(-40, -20, 0, 5, 5, 0, -20, -40),
        intArrayOf(-50, -40, -30, -30, -30, -30, -40, -50)
    )

    private val BISHOP_TABLE = table(
        intArrayOf(-20, -10, -10, -10, -10, -10, -10, -20),
        intArrayOf(-10, 0, 0, 0, 0, 0, 0, -10),
        intArrayOf(-10, 0, 5, 10, 10, 5, 0, -10),
        intArrayOf(-10, 5, 5, 10, 10, 5, 5, -10),
        intArrayOf(-10, 0, 10, 10, 10, 10, 0, -10),
        intArrayOf(-10, 10, 10, 10, 10, 10, 10, -10),
        intArrayOf(-10, 5, 0, 0, 0, 0, 5, -10),
        intArrayOf(-20, -10, -10, -10, -10, -10, -10, -20)
    )

    private val ROOK_TABLE = table(
        intArrayOf(0, 0, 0, 0, 0, 0, 0, 0),
        intArrayOf(5, 10, 10, 10, 10, 10, 10, 5),
        intArrayOf(-5, 0, 0, 0, 0, 0, 0, -5),
        intArrayOf(-5, 0, 0, 0, 0, 0, 0, -5),
        intArrayOf(-5, 0, 0, 0, 0, 0, 0, -5),
        intArrayOf(-5, 0, 0, 0, 0, 0, 0, -5),
        intArrayOf(-5, 0, 0, 0, 0, 0, 0, -5),
        intArrayOf(0, 0, 0, 5, 5, 0, 0, 0)
    )

    private val QUEEN_TABLE = table(
        intArrayOf(-20, -10, -10, -5, -5, -10, -10, -20),
        intArrayOf(-10, 0, 0, 0, 0, 0, 0, -10),
        intArrayOf(-10, 0, 5, 5, 5, 5, 0, -10),
        intArrayOf(-5, 0, 5, 5, 5, 5, 0, -5),
        intArrayOf(0, 0, 5, 5, 5, 5, 0, -5),
        intArrayOf(-10, 5, 5, 5, 5, 5, 0, -10),
        intArrayOf(-10, 0, 5, 0, 0, 0, 0, -10),
        intArrayOf(-20, -10, -10, -5, -5, -10, -10, -20)
    )

    private val KING_MIDDLEGAME_TABLE = table(
        intArrayOf(-30, -40, -40, -50, -50, -40, -40, -30),
        intArrayOf(-30, -40, -40, -50, -50, -40, -40, -30),
        intArrayOf(-30, -40, -40, -50, -50, -40, -40, -30),
        intArrayOf(-30, -40, -40, -50, -50, -40, -40, -30),
        intArrayOf(-20, -30, -30, -40, -40, -30, -30, -20),
        intArrayOf(-10, -20, -20, -20, -20, -20, -20, -10),
        intArrayOf(20, 20, 0, 0, 0, 0, 20, 20),
        intArrayOf(20, 30, 10, 0, 0, 10, 30, 20)
    )

    private val KING_ENDGAME_TABLE = table(
        intArrayOf(-50, -40, -30, -20, -20, -30, -40, -50),
        intArrayOf(-30, -20, -10, 0, 0, -10, -20, -30),
        intArrayOf(-30, -10, 20, 30, 30, 20, -10, -30),
        intArrayOf(-30, -10, 30, 40, 40, 30, -10, -30),
        intArrayOf(-30, -10, 30, 40, 40, 30, -10, -30),
        intArrayOf(-30, -10, 20, 30, 30, 20, -10, -30),
        intArrayOf(-30, -30, 0, 0, 0, 0, -30, -30),
        intArrayOf(-50, -30, -30, -30, -30, -30, -30, -50)
    )

    /** Static score in centipawns from White's point of view. */
    fun whiteScore(position: Position): Int {
        val board = position.board
        var whiteScore = 0
        var nonPawnMaterial = 0
        val whitePawns = IntArray(8)
        val blackPawns = IntArray(8)
        var whiteBishops = 0
        var blackBishops = 0

        for (square in 0 until 64) {
            val piece = board[square] ?: continue
            if (piece.type != PieceType.PAWN && piece.type != PieceType.KING) {
                nonPawnMaterial += pieceValue(piece.type)
            }
            if (piece.type == PieceType.PAWN) {
                if (piece.color == Color.WHITE) whitePawns[squareFile(square)]++ else blackPawns[squareFile(square)]++
            }
            if (piece.type == PieceType.BISHOP) {
                if (piece.color == Color.WHITE) whiteBishops++ else blackBishops++
            }
        }

        val endgame = nonPawnMaterial <= 2600
        for (square in 0 until 64) {
            val piece = board[square] ?: continue
            val index = if (piece.color == Color.WHITE) square else square xor 56
            val pst = when (piece.type) {
                PieceType.PAWN -> PAWN_TABLE[index]
                PieceType.KNIGHT -> KNIGHT_TABLE[index]
                PieceType.BISHOP -> BISHOP_TABLE[index]
                PieceType.ROOK -> ROOK_TABLE[index]
                PieceType.QUEEN -> QUEEN_TABLE[index]
                PieceType.KING -> if (endgame) KING_ENDGAME_TABLE[index] else KING_MIDDLEGAME_TABLE[index]
            }
            val value = pieceValue(piece.type) + pst
            whiteScore += if (piece.color == Color.WHITE) value else -value
        }

        if (whiteBishops >= 2) whiteScore += 30
        if (blackBishops >= 2) whiteScore -= 30

        for (file in 0..7) {
            whiteScore += pawnStructure(whitePawns, file)
            whiteScore -= pawnStructure(blackPawns, file)
        }

        return whiteScore
    }

    /** Negative penalties for doubled and isolated pawns. */
    private fun pawnStructure(pawns: IntArray, file: Int): Int {
        val count = pawns[file]
        if (count == 0) return 0
        var score = 0
        if (count > 1) score -= (count - 1) * 12
        val left = if (file > 0) pawns[file - 1] else 0
        val right = if (file < 7) pawns[file + 1] else 0
        if (left == 0 && right == 0) score -= 15
        return score
    }

    /** Score in centipawns from the point of view of the side to move. */
    fun evaluate(position: Position): Int =
        whiteScore(position) * position.sideToMove.sign
}
