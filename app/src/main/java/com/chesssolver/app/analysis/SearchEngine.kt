package com.chesssolver.app.analysis

import com.chesssolver.app.chess.Color
import com.chesssolver.app.chess.Move
import com.chesssolver.app.chess.MoveGenerator
import com.chesssolver.app.chess.MoveMaker
import com.chesssolver.app.chess.PieceType
import com.chesssolver.app.chess.Position
import com.chesssolver.app.chess.PositionStatus
import com.chesssolver.app.chess.San
import com.chesssolver.app.chess.status
import kotlin.math.abs

/** Internal signal used to stop a search when the time budget is used up. */
private class SearchTimeout : RuntimeException(null, null, false, false)

data class ScoredMove(
    val move: Move,
    val san: String,
    val whiteCentipawns: Int?,
    val whiteMateIn: Int?,
    val lineSan: List<String>
)

data class RawAnalysis(
    val depth: Int,
    val nodes: Long,
    val timeMs: Long,
    val truncatedByTime: Boolean,
    val status: PositionStatus,
    val scored: List<ScoredMove>
)

/**
 * Negamax search with alpha-beta pruning, iterative deepening, move ordering
 * (MVV-LVA for captures, promotions first) and a quiescence search for
 * captures. This is an original, self-contained engine written for
 * ChessSolver. It is not Stockfish and does not aim to play at that level.
 */
object SearchEngine {

    private const val INF = 2_000_000
    private const val MAX_PLY = 64

    private class Counter {
        var nodes: Long = 0L
    }

    /**
     * Analyse [position] for at most [timeMs] milliseconds and at most
     * [maxDepth] plies. Every legal root move is searched with a full window,
     * so candidate scores are exact at the reported depth.
     */
    fun analyse(
        position: Position,
        maxDepth: Int,
        timeMs: Long,
        candidateLines: Int = 3,
        linePlies: Int = 4
    ): RawAnalysis {
        val started = System.nanoTime()
        val deadline = started + timeMs.coerceAtLeast(50L) * 1_000_000L
        val counter = Counter()
        val legal = MoveGenerator.legalMoves(position)
        val status = position.status()

        fun elapsedMs() = (System.nanoTime() - started) / 1_000_000L

        if (legal.isEmpty()) {
            return RawAnalysis(
                depth = 0,
                nodes = 0,
                timeMs = elapsedMs(),
                truncatedByTime = false,
                status = status,
                scored = emptyList()
            )
        }

        val depthLimit = maxDepth.coerceIn(1, 5)
        var completedDepth = 0
        var truncated = false
        var rootScores = IntArray(legal.size)
        var order = legal.indices.toList()

        try {
            for (depth in 1..depthLimit) {
                if (System.nanoTime() > deadline) {
                    truncated = completedDepth > 0
                    break
                }
                val iteration = IntArray(legal.size)
                var bestIndex = -1
                var bestScore = -INF
                for (index in order) {
                    val child = MoveMaker.applyMove(position, legal[index])
                    val score = -negamax(child, depth - 1, -INF, INF, 1, deadline, counter)
                    iteration[index] = score
                    if (score > bestScore) {
                        bestScore = score
                        bestIndex = index
                    }
                }
                rootScores = iteration
                completedDepth = depth
                if (bestIndex >= 0) {
                    val others = order.filter { it != bestIndex }
                        .sortedByDescending { iteration[it] }
                    order = listOf(bestIndex) + others
                }
            }
        } catch (_: SearchTimeout) {
            truncated = true
        }

        if (completedDepth == 0) {
            // Time ran out during the first iteration. Fall back to a static
            // score for each legal move instead of failing the analysis.
            rootScores = IntArray(legal.size) { index ->
                Evaluation.evaluate(MoveMaker.applyMove(position, legal[index]))
            }
            truncated = true
        }

        val rootSide = position.sideToMove
        val ranked = legal.indices.sortedWith(
            compareByDescending<Int> { rootScores[it] }
        )
        val scored = ranked.mapIndexed { rank, index ->
            val move = legal[index]
            val moverScore = rootScores[index]
            val whiteScore = moverScore * rootSide.sign
            val mateIn = mateInFor(whiteScore)
            val centipawns = if (mateIn == null) whiteScore else null
            var line = emptyList<String>()
            if (rank < candidateLines && System.nanoTime() < deadline) {
                line = try {
                    extractLine(position, move, linePlies, deadline, counter)
                } catch (_: SearchTimeout) {
                    emptyList()
                }
            }
            ScoredMove(
                move = move,
                san = San.toSan(position, move),
                whiteCentipawns = centipawns,
                whiteMateIn = mateIn,
                lineSan = line
            )
        }

        return RawAnalysis(
            depth = completedDepth.coerceAtLeast(1),
            nodes = counter.nodes,
            timeMs = elapsedMs(),
            truncatedByTime = truncated,
            status = status,
            scored = scored
        )
    }

    /** Mate distance in full moves from White's point of view, or null. */
    private fun mateInFor(whiteScore: Int): Int? {
        if (abs(whiteScore) < Evaluation.MATE_SCORE - 1_000) return null
        val plies = Evaluation.MATE_SCORE - abs(whiteScore)
        val moves = (plies + 1) / 2
        return if (whiteScore > 0) moves else -moves
    }

    private fun negamax(
        position: Position,
        depth: Int,
        alpha: Int,
        beta: Int,
        ply: Int,
        deadline: Long,
        counter: Counter
    ): Int {
        counter.nodes++
        if (counter.nodes and 1023L == 0L && System.nanoTime() > deadline) throw SearchTimeout()
        if (ply >= MAX_PLY) return Evaluation.evaluate(position)

        val inCheck = MoveGenerator.isInCheck(position, position.sideToMove)
        if (depth <= 0) {
            if (!inCheck) return quiescence(position, alpha, beta, ply, deadline, counter, 0)
            if (ply >= 32) return Evaluation.evaluate(position)
        }

        val legal = MoveGenerator.legalMoves(position)
        if (legal.isEmpty()) {
            return if (inCheck) -Evaluation.MATE_SCORE + ply else 0
        }

        val nextDepth = (if (depth <= 0) 1 else depth) - 1
        var best = -INF
        var windowStart = alpha
        for (move in orderMoves(position, legal)) {
            val child = MoveMaker.applyMove(position, move)
            val score = -negamax(child, nextDepth, -beta, -windowStart, ply + 1, deadline, counter)
            if (score > best) best = score
            if (score > windowStart) windowStart = score
            if (windowStart >= beta) break
        }
        return best
    }

    private fun quiescence(
        position: Position,
        alpha: Int,
        beta: Int,
        ply: Int,
        deadline: Long,
        counter: Counter,
        qdepth: Int
    ): Int {
        counter.nodes++
        if (counter.nodes and 1023L == 0L && System.nanoTime() > deadline) throw SearchTimeout()
        if (ply >= MAX_PLY) return Evaluation.evaluate(position)

        val inCheck = MoveGenerator.isInCheck(position, position.sideToMove)
        var best = if (inCheck) -INF else Evaluation.evaluate(position)
        var windowStart = alpha
        if (!inCheck) {
            if (best >= beta) return beta
            if (best > windowStart) windowStart = best
        }
        if (qdepth >= 6) return best

        val candidates = MoveGenerator.legalMoves(position).filter { isTactical(position, it) }
        if (candidates.isEmpty()) return if (inCheck) {
            if (MoveGenerator.legalMoves(position).isEmpty()) -Evaluation.MATE_SCORE + ply else best
        } else {
            best
        }
        for (move in orderMoves(position, candidates)) {
            val child = MoveMaker.applyMove(position, move)
            val score = -quiescence(child, -beta, -windowStart, ply + 1, deadline, counter, qdepth + 1)
            if (score > best) best = score
            if (score > windowStart) windowStart = score
            if (windowStart >= beta) break
        }
        return best
    }

    private fun isTactical(position: Position, move: Move): Boolean =
        position.pieceAt(move.to) != null || move.isEnPassant || move.promotion != null

    private fun orderMoves(position: Position, moves: List<Move>): List<Move> {
        if (moves.size <= 1) return moves
        return moves.sortedByDescending { move -> moveOrderingScore(position, move) }
    }

    private fun moveOrderingScore(position: Position, move: Move): Int {
        var score = 0
        val victim = position.pieceAt(move.to)
        if (victim != null) {
            score += 100_000 + Evaluation.pieceValue(victim.type) * 10 - Evaluation.pieceValue(
                position.pieceAt(move.from)?.type ?: PieceType.PAWN
            )
        } else if (move.isEnPassant) {
            score += 100_000 + Evaluation.pieceValue(PieceType.PAWN) * 10 - Evaluation.pieceValue(PieceType.PAWN)
        }
        if (move.promotion != null) {
            score += 90_000 + Evaluation.pieceValue(move.promotion)
        }
        if (move.isCastle) score += 500
        return score
    }

    /**
     * Build a short variation for a candidate move by repeatedly choosing the
     * best reply at the given horizon.
     */
    private fun extractLine(
        position: Position,
        firstMove: Move,
        maxPlies: Int,
        deadline: Long,
        counter: Counter
    ): List<String> {
        val line = ArrayList<String>(maxPlies)
        line.add(San.toSan(position, firstMove))
        var current = MoveMaker.applyMove(position, firstMove)
        for (i in 1 until maxPlies) {
            val legal = MoveGenerator.legalMoves(current)
            if (legal.isEmpty()) break
            var bestMove = legal[0]
            var bestScore = -INF
            for (move in legal) {
                val child = MoveMaker.applyMove(current, move)
                val score = -negamax(child, 0, -INF, INF, 1, deadline, counter)
                if (score > bestScore) {
                    bestScore = score
                    bestMove = move
                }
            }
            line.add(San.toSan(current, bestMove))
            current = MoveMaker.applyMove(current, bestMove)
        }
        return line
    }

    @Suppress("unused")
    private fun colorSign(color: Color): Int = color.sign
}
