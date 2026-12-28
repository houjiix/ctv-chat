package com.chesssolver.app.chess

/**
 * Legal move generation for standard chess: normal moves, captures, pawn
 * double pushes, en passant, castling and promotion.
 */
object MoveGenerator {

    private val KNIGHT_STEPS = intArrayOf(1, 2, 2, 1, 2, -1, 1, -2, -1, -2, -2, -1, -2, 1, -1, 2)
    private val KING_STEPS = intArrayOf(1, 1, 1, 0, 1, -1, 0, -1, -1, -1, -1, 0, -1, 1, 0, 1)
    private val BISHOP_DIRS = intArrayOf(1, 1, 1, -1, -1, -1, -1, 1)
    private val ROOK_DIRS = intArrayOf(1, 0, 0, 1, -1, 0, 0, -1)
    private val QUEEN_DIRS = intArrayOf(1, 1, 1, -1, -1, -1, -1, 1, 1, 0, 0, 1, -1, 0, 0, -1)
    private val PROMOTIONS = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

    fun legalMoves(position: Position): List<Move> {
        val side = position.sideToMove
        val opponent = side.opponent
        val result = ArrayList<Move>(48)
        for (move in pseudoLegalMoves(position)) {
            val next = MoveMaker.applyMove(position, move)
            val king = next.kingSquare(side)
            if (king >= 0 && !isSquareAttacked(next, king, opponent)) {
                result.add(move)
            }
        }
        return result
    }

    fun legalMovesFrom(position: Position, from: Int): List<Move> =
        legalMoves(position).filter { it.from == from }

    fun isInCheck(position: Position, color: Color): Boolean {
        val king = position.kingSquare(color)
        return king >= 0 && isSquareAttacked(position, king, color.opponent)
    }

    fun isSquareAttacked(position: Position, square: Int, by: Color): Boolean {
        val board = position.board
        val file = squareFile(square)
        val rank = squareRank(square)

        // Pawn attacks. A White pawn on square-9 or square-7 attacks the square.
        if (by == Color.WHITE) {
            if (rank > 0) {
                if (file > 0 && board[square - 9] == Piece(Color.WHITE, PieceType.PAWN)) return true
                if (file < 7 && board[square - 7] == Piece(Color.WHITE, PieceType.PAWN)) return true
            }
        } else {
            if (rank < 7) {
                if (file > 0 && board[square + 7] == Piece(Color.BLACK, PieceType.PAWN)) return true
                if (file < 7 && board[square + 9] == Piece(Color.BLACK, PieceType.PAWN)) return true
            }
        }

        // Knight attacks.
        for (i in KNIGHT_STEPS.indices step 2) {
            val nf = file + KNIGHT_STEPS[i]
            val nr = rank + KNIGHT_STEPS[i + 1]
            if (nf in 0..7 && nr in 0..7 && board[nr * 8 + nf] == Piece(by, PieceType.KNIGHT)) {
                return true
            }
        }

        // King attacks.
        for (i in KING_STEPS.indices step 2) {
            val nf = file + KING_STEPS[i]
            val nr = rank + KING_STEPS[i + 1]
            if (nf in 0..7 && nr in 0..7 && board[nr * 8 + nf] == Piece(by, PieceType.KING)) {
                return true
            }
        }

        // Sliding attacks.
        if (slidingAttack(board, file, rank, BISHOP_DIRS, by, PieceType.BISHOP)) return true
        if (slidingAttack(board, file, rank, ROOK_DIRS, by, PieceType.ROOK)) return true
        return false
    }

    private fun slidingAttack(
        board: List<Piece?>,
        file: Int,
        rank: Int,
        dirs: IntArray,
        by: Color,
        slider: PieceType
    ): Boolean {
        for (i in dirs.indices step 2) {
            var f = file + dirs[i]
            var r = rank + dirs[i + 1]
            while (f in 0..7 && r in 0..7) {
                val piece = board[r * 8 + f]
                if (piece != null) {
                    if (piece.color == by && (piece.type == slider || piece.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                f += dirs[i]
                r += dirs[i + 1]
            }
        }
        return false
    }

    private fun pseudoLegalMoves(position: Position): List<Move> {
        val moves = ArrayList<Move>(48)
        val board = position.board
        val side = position.sideToMove
        val opponent = side.opponent

        for (from in 0 until 64) {
            val piece = board[from] ?: continue
            if (piece.color != side) continue
            val file = squareFile(from)
            val rank = squareRank(from)

            when (piece.type) {
                PieceType.PAWN -> addPawnMoves(position, from, file, rank, moves)
                PieceType.KNIGHT -> addStepMoves(from, file, rank, KNIGHT_STEPS, side, board, moves)
                PieceType.KING -> addStepMoves(from, file, rank, KING_STEPS, side, board, moves)
                PieceType.BISHOP -> addSlidingMoves(from, file, rank, BISHOP_DIRS, side, board, moves)
                PieceType.ROOK -> addSlidingMoves(from, file, rank, ROOK_DIRS, side, board, moves)
                PieceType.QUEEN -> addSlidingMoves(from, file, rank, QUEEN_DIRS, side, board, moves)
            }
        }

        addCastlingMoves(position, moves)
        return moves
    }

    private fun addPawnMoves(
        position: Position,
        from: Int,
        file: Int,
        rank: Int,
        moves: MutableList<Move>
    ) {
        val board = position.board
        val side = position.sideToMove
        val opponent = side.opponent
        val direction = if (side == Color.WHITE) 1 else -1
        val startRank = if (side == Color.WHITE) 1 else 6
        val promotionRank = if (side == Color.WHITE) 7 else 0

        val oneRank = rank + direction
        if (oneRank in 0..7) {
            val one = (oneRank * 8) + file
            if (board[one] == null) {
                if (oneRank == promotionRank) {
                    for (promo in PROMOTIONS) moves.add(Move(from, one, promotion = promo))
                } else {
                    moves.add(Move(from, one))
                    if (rank == startRank) {
                        val two = ((rank + 2 * direction) * 8) + file
                        if (board[two] == null) {
                            moves.add(Move(from, two, isDoublePawnPush = true))
                        }
                    }
                }
            }

            for (df in intArrayOf(-1, 1)) {
                val nf = file + df
                if (nf !in 0..7) continue
                val to = oneRank * 8 + nf
                val target = board[to]
                if (target != null && target.color == opponent) {
                    if (oneRank == promotionRank) {
                        for (promo in PROMOTIONS) moves.add(Move(from, to, promotion = promo))
                    } else {
                        moves.add(Move(from, to))
                    }
                } else if (to == position.enPassant && target == null) {
                    val capturedSquare = to - direction * 8
                    if (capturedSquare in 0..63 && board[capturedSquare] == Piece(opponent, PieceType.PAWN)) {
                        moves.add(Move(from, to, isEnPassant = true))
                    }
                }
            }
        }
    }

    private fun addStepMoves(
        from: Int,
        file: Int,
        rank: Int,
        steps: IntArray,
        side: Color,
        board: List<Piece?>,
        moves: MutableList<Move>
    ) {
        for (i in steps.indices step 2) {
            val nf = file + steps[i]
            val nr = rank + steps[i + 1]
            if (nf !in 0..7 || nr !in 0..7) continue
            val to = nr * 8 + nf
            val target = board[to]
            if (target == null || target.color != side) {
                moves.add(Move(from, to))
            }
        }
    }

    private fun addSlidingMoves(
        from: Int,
        file: Int,
        rank: Int,
        dirs: IntArray,
        side: Color,
        board: List<Piece?>,
        moves: MutableList<Move>
    ) {
        for (i in dirs.indices step 2) {
            var nf = file + dirs[i]
            var nr = rank + dirs[i + 1]
            while (nf in 0..7 && nr in 0..7) {
                val to = nr * 8 + nf
                val target = board[to]
                if (target == null) {
                    moves.add(Move(from, to))
                } else {
                    if (target.color != side) moves.add(Move(from, to))
                    break
                }
                nf += dirs[i]
                nr += dirs[i + 1]
            }
        }
    }

    private fun addCastlingMoves(position: Position, moves: MutableList<Move>) {
        val board = position.board
        val side = position.sideToMove
        val rights = position.castlingRights
        if (side == Color.WHITE) {
            if (board[4] != Piece(Color.WHITE, PieceType.KING)) return
            if (rights and Position.WHITE_KINGSIDE != 0 &&
                board[7] == Piece(Color.WHITE, PieceType.ROOK) &&
                board[5] == null && board[6] == null &&
                !isSquareAttacked(position, 4, Color.BLACK) &&
                !isSquareAttacked(position, 5, Color.BLACK) &&
                !isSquareAttacked(position, 6, Color.BLACK)
            ) {
                moves.add(Move(4, 6, isCastle = true))
            }
            if (rights and Position.WHITE_QUEENSIDE != 0 &&
                board[0] == Piece(Color.WHITE, PieceType.ROOK) &&
                board[1] == null && board[2] == null && board[3] == null &&
                !isSquareAttacked(position, 4, Color.BLACK) &&
                !isSquareAttacked(position, 3, Color.BLACK) &&
                !isSquareAttacked(position, 2, Color.BLACK)
            ) {
                moves.add(Move(4, 2, isCastle = true))
            }
        } else {
            if (board[60] != Piece(Color.BLACK, PieceType.KING)) return
            if (rights and Position.BLACK_KINGSIDE != 0 &&
                board[63] == Piece(Color.BLACK, PieceType.ROOK) &&
                board[61] == null && board[62] == null &&
                !isSquareAttacked(position, 60, Color.WHITE) &&
                !isSquareAttacked(position, 61, Color.WHITE) &&
                !isSquareAttacked(position, 62, Color.WHITE)
            ) {
                moves.add(Move(60, 62, isCastle = true))
            }
            if (rights and Position.BLACK_QUEENSIDE != 0 &&
                board[56] == Piece(Color.BLACK, PieceType.ROOK) &&
                board[57] == null && board[58] == null && board[59] == null &&
                !isSquareAttacked(position, 60, Color.WHITE) &&
                !isSquareAttacked(position, 59, Color.WHITE) &&
                !isSquareAttacked(position, 58, Color.WHITE)
            ) {
                moves.add(Move(60, 58, isCastle = true))
            }
        }
    }
}

enum class PositionStatus {
    ONGOING,
    CHECK,
    CHECKMATE,
    STALEMATE
}

fun Position.status(): PositionStatus {
    val hasMoves = MoveGenerator.legalMoves(this).isNotEmpty()
    val inCheck = MoveGenerator.isInCheck(this, sideToMove)
    return when {
        hasMoves && inCheck -> PositionStatus.CHECK
        hasMoves -> PositionStatus.ONGOING
        inCheck -> PositionStatus.CHECKMATE
        else -> PositionStatus.STALEMATE
    }
}

/**
 * Result of the position for PGN export. Checkmate is only final for the side
 * that has no legal move; otherwise the result is unknown.
 */
fun Position.gameResult(): GameResult = when (status()) {
    PositionStatus.CHECKMATE -> if (sideToMove == Color.WHITE) GameResult.BLACK_WINS else GameResult.WHITE_WINS
    else -> GameResult.UNKNOWN
}
