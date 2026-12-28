package com.chesssolver.app.chess

/**
 * Standard Algebraic Notation (SAN) formatting and parsing.
 */
object San {

    /** Format a legal move in SAN, including check/checkmate suffixes. */
    fun toSan(position: Position, move: Move): String {
        val piece = position.pieceAt(move.from)
            ?: throw IllegalArgumentException("No piece on ${squareName(move.from)}.")
        val base = when {
            move.isCastle -> if (squareFile(move.to) == 6) "O-O" else "O-O-O"
            piece.type == PieceType.PAWN -> buildString {
                val captures = position.pieceAt(move.to) != null || move.isEnPassant
                if (captures) {
                    append(FILES[squareFile(move.from)])
                    append('x')
                }
                append(squareName(move.to))
                move.promotion?.let { append('=').append(it.letter) }
            }
            else -> buildString {
                append(piece.type.letter)
                val alternatives = MoveGenerator.legalMoves(position).filter {
                    it.from != move.from &&
                        it.to == move.to &&
                        position.pieceAt(it.from)?.type == piece.type
                }
                if (alternatives.isNotEmpty()) {
                    val sameFile = alternatives.any { squareFile(it.from) == squareFile(move.from) }
                    val sameRank = alternatives.any { squareRank(it.from) == squareRank(move.from) }
                    when {
                        !sameFile -> append(FILES[squareFile(move.from)])
                        !sameRank -> append(squareRank(move.from) + 1)
                        else -> {
                            append(FILES[squareFile(move.from)])
                            append(squareRank(move.from) + 1)
                        }
                    }
                }
                if (position.pieceAt(move.to) != null) append('x')
                append(squareName(move.to))
            }
        }

        val next = MoveMaker.applyMove(position, move)
        val suffix = when {
            !MoveGenerator.isInCheck(next, next.sideToMove) -> ""
            MoveGenerator.legalMoves(next).isEmpty() -> "#"
            else -> "+"
        }
        return base + suffix
    }

    /**
     * Parse a SAN move in the given position.
     * Returns null when the text is not a legal SAN move.
     */
    fun parse(position: Position, text: String): Move? {
        var token = text.trim()
        if (token.isEmpty()) return null
        token = token.replace("e.p.", "", ignoreCase = true)
            .replace("e.p", "", ignoreCase = true)
            .trim()
        token = token.trimEnd('!', '?', '+', '#')
        token = token.replace('0', 'O')
        if (token.isEmpty()) return null

        val legal = MoveGenerator.legalMoves(position)
        if (token == "O-O" || token == "O-O-O") {
            val targetFile = if (token == "O-O") 6 else 2
            return legal.firstOrNull { it.isCastle && squareFile(it.to) == targetFile }
        }

        for (move in legal) {
            val san = toSan(position, move).trimEnd('!', '?', '+', '#')
            if (san == token) return move
            if (san.replace("=", "") == token.replace("=", "")) return move
        }
        return null
    }
}
