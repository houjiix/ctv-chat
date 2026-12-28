package com.chesssolver.app.analysis

import com.chesssolver.app.chess.Color
import com.chesssolver.app.chess.Move
import com.chesssolver.app.chess.MoveGenerator
import com.chesssolver.app.chess.MoveMaker
import com.chesssolver.app.chess.Piece
import com.chesssolver.app.chess.PieceType
import com.chesssolver.app.chess.Position
import com.chesssolver.app.chess.PositionStatus
import com.chesssolver.app.chess.squareFile
import com.chesssolver.app.chess.squareName
import com.chesssolver.app.chess.squareRank

/**
 * What a move or a position teaches. The interface turns each fact into a
 * sentence in the user's language.
 */
enum class ExplanationKind {
    CHECK,
    CHECKMATE,
    STALEMATE,
    CAPTURE,
    EN_PASSANT,
    CASTLE_KINGSIDE,
    CASTLE_QUEENSIDE,
    PROMOTION,
    FORK,
    CENTER_CONTROL,
    DEVELOPMENT,
    ENGINE_CHOICE,
    EVAL_WHITE_EDGE,
    EVAL_BLACK_EDGE,
    EVAL_BALANCED,
    MATE_WHITE,
    MATE_BLACK,
    TERMINAL_CHECKMATE,
    TERMINAL_STALEMATE
}

data class MoveExplanation(
    val kind: ExplanationKind,
    val piece: PieceType? = null,
    val captured: PieceType? = null,
    val square: String? = null,
    val fromSquare: String? = null,
    val promotion: PieceType? = null,
    val count: Int = 0,
    val side: Color? = null
)

/**
 * Builds factual explanations for moves. Every fact comes from the rules
 * layer (captures, checks, castling, promotion, attacked pieces); no text is
 * invented and no hidden analysis is claimed.
 */
object MoveExplainer {

    private val KNIGHT_STEPS = intArrayOf(1, 2, 2, 1, 2, -1, 1, -2, -1, -2, -2, -1, -2, 1, -1, 2)
    private val KING_STEPS = intArrayOf(1, 1, 1, 0, 1, -1, 0, -1, -1, -1, -1, 0, -1, 1, 0, 1)
    private val BISHOP_DIRS = intArrayOf(1, 1, 1, -1, -1, -1, -1, 1)
    private val ROOK_DIRS = intArrayOf(1, 0, 0, 1, -1, 0, 0, -1)
    private val QUEEN_DIRS = intArrayOf(1, 1, 1, -1, -1, -1, -1, 1, 1, 0, 0, 1, -1, 0, 0, -1)

    fun explain(positionBefore: Position, move: Move): List<MoveExplanation> {
        val piece = positionBefore.pieceAt(move.from) ?: return emptyList()
        val captured = positionBefore.pieceAt(move.to)
            ?: if (move.isEnPassant) Piece(piece.color.opponent, PieceType.PAWN) else null
        val after = MoveMaker.applyMove(positionBefore, move)
        val facts = ArrayList<MoveExplanation>()

        when {
            move.isCastle -> facts += MoveExplanation(
                kind = if (squareFile(move.to) == 6) ExplanationKind.CASTLE_KINGSIDE else ExplanationKind.CASTLE_QUEENSIDE,
                piece = piece.type,
                fromSquare = squareName(move.from),
                square = squareName(move.to)
            )
            move.isEnPassant -> facts += MoveExplanation(
                kind = ExplanationKind.EN_PASSANT,
                piece = piece.type,
                captured = PieceType.PAWN,
                square = squareName(move.to)
            )
            captured != null -> facts += MoveExplanation(
                kind = ExplanationKind.CAPTURE,
                piece = piece.type,
                captured = captured.type,
                fromSquare = squareName(move.from),
                square = squareName(move.to)
            )
        }

        if (move.promotion != null) {
            facts += MoveExplanation(
                kind = ExplanationKind.PROMOTION,
                piece = PieceType.PAWN,
                promotion = move.promotion,
                square = squareName(move.to)
            )
        }

        val opponentInCheck = MoveGenerator.isInCheck(after, after.sideToMove)
        if (opponentInCheck) {
            val noReply = MoveGenerator.legalMoves(after).isEmpty()
            facts += MoveExplanation(kind = if (noReply) ExplanationKind.CHECKMATE else ExplanationKind.CHECK)
        }

        val quiet = !move.isCastle && captured == null && move.promotion == null
        if (quiet && piece.type != PieceType.KING) {
            if (isCenterSquare(move.to)) {
                facts += MoveExplanation(
                    kind = ExplanationKind.CENTER_CONTROL,
                    piece = piece.type,
                    square = squareName(move.to)
                )
            }
            val homeRank = if (piece.color == Color.WHITE) 0 else 7
            if ((piece.type == PieceType.KNIGHT || piece.type == PieceType.BISHOP) && squareRank(move.from) == homeRank) {
                facts += MoveExplanation(
                    kind = ExplanationKind.DEVELOPMENT,
                    piece = piece.type,
                    fromSquare = squareName(move.from),
                    square = squareName(move.to)
                )
            }
        }

        if (piece.type != PieceType.KING) {
            val movedPiece = after.pieceAt(move.to)
            if (movedPiece != null) {
                val victims = attackedSquares(after, move.to)
                    .mapNotNull { after.pieceAt(it) }
                    .filter { it.color == movedPiece.color.opponent && it.type != PieceType.PAWN }
                if (victims.size >= 2) {
                    facts += MoveExplanation(
                        kind = ExplanationKind.FORK,
                        piece = movedPiece.type,
                        square = squareName(move.to),
                        count = victims.size
                    )
                }
            }
        }

        if (facts.isEmpty()) {
            facts += MoveExplanation(
                kind = ExplanationKind.ENGINE_CHOICE,
                piece = piece.type,
                fromSquare = squareName(move.from),
                square = squareName(move.to)
            )
        }
        return facts
    }

    /** Facts that describe a position and its evaluation. */
    fun describePosition(result: AnalysisResult): List<MoveExplanation> {
        val facts = ArrayList<MoveExplanation>()
        when (result.status) {
            PositionStatus.CHECKMATE -> facts += MoveExplanation(ExplanationKind.TERMINAL_CHECKMATE)
            PositionStatus.STALEMATE -> facts += MoveExplanation(ExplanationKind.TERMINAL_STALEMATE)
            else -> Unit
        }
        val mateIn = result.mateIn
        facts += when {
            mateIn != null && mateIn > 0 -> MoveExplanation(ExplanationKind.MATE_WHITE, count = mateIn)
            mateIn != null && mateIn < 0 -> MoveExplanation(ExplanationKind.MATE_BLACK, count = -mateIn)
            (result.centipawns ?: 0) >= 50 -> MoveExplanation(ExplanationKind.EVAL_WHITE_EDGE, side = Color.WHITE)
            (result.centipawns ?: 0) <= -50 -> MoveExplanation(ExplanationKind.EVAL_BLACK_EDGE, side = Color.BLACK)
            else -> MoveExplanation(ExplanationKind.EVAL_BALANCED)
        }
        return facts
    }

    private fun isCenterSquare(square: Int): Boolean {
        val file = squareFile(square)
        val rank = squareRank(square)
        return file in 3..4 && rank in 3..4
    }

    /** Squares attacked by the piece that stands on [from], ignoring pins. */
    private fun attackedSquares(position: Position, from: Int): List<Int> {
        val piece = position.pieceAt(from) ?: return emptyList()
        val board = position.board
        val file = squareFile(from)
        val rank = squareRank(from)
        val targets = ArrayList<Int>()
        when (piece.type) {
            PieceType.PAWN -> {
                val direction = if (piece.color == Color.WHITE) 1 else -1
                for (df in intArrayOf(-1, 1)) {
                    val nf = file + df
                    val nr = rank + direction
                    if (nf in 0..7 && nr in 0..7) targets += nr * 8 + nf
                }
            }
            PieceType.KNIGHT -> addSteps(file, rank, KNIGHT_STEPS, targets)
            PieceType.KING -> addSteps(file, rank, KING_STEPS, targets)
            PieceType.BISHOP -> addRays(board, file, rank, BISHOP_DIRS, targets)
            PieceType.ROOK -> addRays(board, file, rank, ROOK_DIRS, targets)
            PieceType.QUEEN -> addRays(board, file, rank, QUEEN_DIRS, targets)
        }
        return targets
    }

    private fun addSteps(file: Int, rank: Int, steps: IntArray, out: MutableList<Int>) {
        for (i in steps.indices step 2) {
            val nf = file + steps[i]
            val nr = rank + steps[i + 1]
            if (nf in 0..7 && nr in 0..7) out += nr * 8 + nf
        }
    }

    private fun addRays(board: List<Piece?>, file: Int, rank: Int, dirs: IntArray, out: MutableList<Int>) {
        for (i in dirs.indices step 2) {
            var nf = file + dirs[i]
            var nr = rank + dirs[i + 1]
            while (nf in 0..7 && nr in 0..7) {
                val square = nr * 8 + nf
                out += square
                if (board[square] != null) break
                nf += dirs[i]
                nr += dirs[i + 1]
            }
        }
    }
}
