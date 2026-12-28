package com.chesssolver.app.chess

class FenException(message: String) : IllegalArgumentException(message)

/**
 * Immutable chess position. Every move produces a new [Position].
 *
 * Squares are numbered 0 (a1) to 63 (h8). [castlingRights] is a bit mask of
 * [WHITE_KINGSIDE], [WHITE_QUEENSIDE], [BLACK_KINGSIDE] and [BLACK_QUEENSIDE].
 * [enPassant] is the target square of an en passant capture, or -1.
 */
data class Position(
    val board: List<Piece?>,
    val sideToMove: Color = Color.WHITE,
    val castlingRights: Int = ALL_CASTLING,
    val enPassant: Int = -1,
    val halfmoveClock: Int = 0,
    val fullmoveNumber: Int = 1
) {
    init {
        require(board.size == 64) { "A chess board has 64 squares." }
    }

    fun pieceAt(square: Int): Piece? = if (square in 0..63) board[square] else null

    fun kingSquare(color: Color): Int =
        board.indexOfFirst { it?.type == PieceType.KING && it.color == color }

    fun toFen(): String = buildString {
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val piece = board[rank * 8 + file]
                if (piece == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        append(empty)
                        empty = 0
                    }
                    append(piece.fenChar)
                }
            }
            if (empty > 0) append(empty)
            if (rank > 0) append('/')
        }
        append(' ')
        append(if (sideToMove == Color.WHITE) 'w' else 'b')
        append(' ')
        append(
            buildString {
                if (castlingRights and WHITE_KINGSIDE != 0) append('K')
                if (castlingRights and WHITE_QUEENSIDE != 0) append('Q')
                if (castlingRights and BLACK_KINGSIDE != 0) append('k')
                if (castlingRights and BLACK_QUEENSIDE != 0) append('q')
                if (isEmpty()) append('-')
            }
        )
        append(' ')
        append(if (enPassant in 0..63) squareName(enPassant) else "-")
        append(' ')
        append(halfmoveClock)
        append(' ')
        append(fullmoveNumber)
    }

    companion object {
        const val WHITE_KINGSIDE = 1
        const val WHITE_QUEENSIDE = 2
        const val BLACK_KINGSIDE = 4
        const val BLACK_QUEENSIDE = 8
        const val ALL_CASTLING = 15

        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun initial(): Position = fromFen(START_FEN)

        /**
         * Parse a FEN string. Four to six fields are accepted; the half-move
         * clock and full-move number default to 0 and 1.
         *
         * @throws FenException when the text is not a valid chess position.
         */
        fun fromFen(fen: String): Position {
            val fields = fen.trim().split(Regex("\\s+"))
            if (fields.size < 4 || fields.size > 6) {
                throw FenException("FEN must have 4 to 6 fields.")
            }

            val rows = fields[0].split('/')
            if (rows.size != 8) throw FenException("FEN board must have 8 ranks.")

            val board = arrayOfNulls<Piece>(64)
            for ((rowIndex, row) in rows.withIndex()) {
                val rank = 7 - rowIndex
                var file = 0
                for (ch in row) {
                    if (ch.isDigit()) {
                        val count = ch.digitToInt()
                        if (count !in 1..8) throw FenException("Invalid empty square count in FEN.")
                        file += count
                    } else {
                        val type = when (ch.uppercaseChar()) {
                            'P' -> PieceType.PAWN
                            'N' -> PieceType.KNIGHT
                            'B' -> PieceType.BISHOP
                            'R' -> PieceType.ROOK
                            'Q' -> PieceType.QUEEN
                            'K' -> PieceType.KING
                            else -> throw FenException("Unknown piece '$ch' in FEN.")
                        }
                        if (file > 7) throw FenException("Too many squares in FEN rank.")
                        val color = if (ch.isUpperCase()) Color.WHITE else Color.BLACK
                        board[rank * 8 + file] = Piece(color, type)
                        file++
                    }
                }
                if (file != 8) throw FenException("Each FEN rank must describe 8 squares.")
            }

            val sideToMove = when (fields[1]) {
                "w" -> Color.WHITE
                "b" -> Color.BLACK
                else -> throw FenException("Side to move must be 'w' or 'b'.")
            }

            val castlingField = fields[2]
            var castling = 0
            if (castlingField != "-") {
                for (ch in castlingField) {
                    castling = castling or when (ch) {
                        'K' -> WHITE_KINGSIDE
                        'Q' -> WHITE_QUEENSIDE
                        'k' -> BLACK_KINGSIDE
                        'q' -> BLACK_QUEENSIDE
                        else -> throw FenException("Invalid castling field '$castlingField'.")
                    }
                }
            }
            // Keep only castling rights that are consistent with the board.
            val whiteKingHome = board[4] == Piece(Color.WHITE, PieceType.KING)
            val blackKingHome = board[60] == Piece(Color.BLACK, PieceType.KING)
            if (!whiteKingHome || board[7] != Piece(Color.WHITE, PieceType.ROOK)) {
                castling = castling and WHITE_KINGSIDE.inv()
            }
            if (!whiteKingHome || board[0] != Piece(Color.WHITE, PieceType.ROOK)) {
                castling = castling and WHITE_QUEENSIDE.inv()
            }
            if (!blackKingHome || board[63] != Piece(Color.BLACK, PieceType.ROOK)) {
                castling = castling and BLACK_KINGSIDE.inv()
            }
            if (!blackKingHome || board[56] != Piece(Color.BLACK, PieceType.ROOK)) {
                castling = castling and BLACK_QUEENSIDE.inv()
            }

            val enPassant = if (fields[3] == "-") {
                -1
            } else {
                val sq = parseSquare(fields[3])
                    ?: throw FenException("Invalid en passant square '${fields[3]}'.")
                sq
            }

            val halfmove = fields.getOrNull(4)?.let {
                it.toIntOrNull()?.takeIf { value -> value >= 0 }
                    ?: throw FenException("Invalid half-move clock.")
            } ?: 0
            val fullmove = fields.getOrNull(5)?.let {
                it.toIntOrNull()?.takeIf { value -> value >= 1 }
                    ?: throw FenException("Invalid full-move number.")
            } ?: 1

            val whiteKings = board.count { it == Piece(Color.WHITE, PieceType.KING) }
            val blackKings = board.count { it == Piece(Color.BLACK, PieceType.KING) }
            if (whiteKings != 1 || blackKings != 1) {
                throw FenException("A position must contain exactly one king for each side.")
            }
            for (file in 0..7) {
                val whitePawn = board[file]
                val blackPawn = board[56 + file]
                if (whitePawn?.type == PieceType.PAWN && whitePawn.color == Color.WHITE) {
                    throw FenException("White pawns cannot stand on the first or eighth rank.")
                }
                if (blackPawn?.type == PieceType.PAWN && blackPawn.color == Color.BLACK) {
                    throw FenException("Black pawns cannot stand on the first or eighth rank.")
                }
            }

            return Position(
                board = board.toList(),
                sideToMove = sideToMove,
                castlingRights = castling,
                enPassant = enPassant,
                halfmoveClock = halfmove,
                fullmoveNumber = fullmove
            )
        }
    }
}

/**
 * Applies a move to a position without checking its legality.
 * Use [MoveGenerator.legalMoves] to obtain legal moves first.
 */
object MoveMaker {
    fun applyMove(position: Position, move: Move): Position {
        val board = position.board.toMutableList()
        val piece = board[move.from]
            ?: throw IllegalArgumentException("No piece on ${squareName(move.from)}.")
        val side = position.sideToMove

        var castling = position.castlingRights
        val captured = board[move.to]

        // En passant capture removes the pawn behind the target square.
        if (move.isEnPassant) {
            val capturedSquare = move.to - if (side == Color.WHITE) 8 else -8
            board[capturedSquare] = null
        }

        board[move.from] = null
        board[move.to] = if (move.promotion != null && piece.type == PieceType.PAWN) {
            Piece(piece.color, move.promotion)
        } else {
            piece
        }

        // Move the rook when the king castles.
        if (piece.type == PieceType.KING && kotlin.math.abs(move.to - move.from) == 2) {
            when {
                move.to == 6 -> {
                    board[5] = board[7]
                    board[7] = null
                }
                move.to == 2 -> {
                    board[3] = board[0]
                    board[0] = null
                }
                move.to == 62 -> {
                    board[61] = board[63]
                    board[63] = null
                }
                move.to == 58 -> {
                    board[59] = board[56]
                    board[56] = null
                }
            }
        }

        // Update castling rights.
        if (piece.type == PieceType.KING) {
            castling = when (piece.color) {
                Color.WHITE -> castling and (Position.WHITE_KINGSIDE or Position.WHITE_QUEENSIDE).inv()
                Color.BLACK -> castling and (Position.BLACK_KINGSIDE or Position.BLACK_QUEENSIDE).inv()
            }
        }
        when (move.from) {
            0 -> castling = castling and Position.WHITE_QUEENSIDE.inv()
            7 -> castling = castling and Position.WHITE_KINGSIDE.inv()
            56 -> castling = castling and Position.BLACK_QUEENSIDE.inv()
            63 -> castling = castling and Position.BLACK_KINGSIDE.inv()
        }
        when (move.to) {
            0 -> castling = castling and Position.WHITE_QUEENSIDE.inv()
            7 -> castling = castling and Position.WHITE_KINGSIDE.inv()
            56 -> castling = castling and Position.BLACK_QUEENSIDE.inv()
            63 -> castling = castling and Position.BLACK_KINGSIDE.inv()
        }

        val isCapture = captured != null || move.isEnPassant
        val enPassant = if (move.isDoublePawnPush) {
            (move.from + move.to) / 2
        } else {
            -1
        }
        val halfmoveClock = if (piece.type == PieceType.PAWN || isCapture) 0 else position.halfmoveClock + 1
        val fullmoveNumber = if (side == Color.BLACK) position.fullmoveNumber + 1 else position.fullmoveNumber

        return Position(
            board = board,
            sideToMove = side.opponent,
            castlingRights = castling,
            enPassant = enPassant,
            halfmoveClock = halfmoveClock,
            fullmoveNumber = fullmoveNumber
        )
    }
}
